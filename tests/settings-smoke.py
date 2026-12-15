"""Runs against the disposable Android emulator, replacing only its test save near the end."""
import subprocess,xml.etree.ElementTree as ET,re,json,time,io
from pathlib import Path
import os
import shutil
from PIL import Image
sdk = os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT")
sdk = Path(sdk) if sdk else Path.home() / "AppData/Local/Android/Sdk"
ADB = shutil.which("adb") or str(sdk / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb"))
PKG='ca.pburke.sudokuzero'
def run(*args):return subprocess.check_output([ADB,*args],text=True,encoding='utf-8',timeout=30)
def nodes():
 run('shell','uiautomator','dump','/sdcard/feature-test.xml')
 return list(ET.fromstring(run('shell','cat','/sdcard/feature-test.xml')).iter('node'))
def tap_node(n):
 x1,y1,x2,y2=map(int,re.findall(r'\d+',n.attrib['bounds']))
 run('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.25)
def tap(label):
 tap_node(next(n for n in nodes() if ((n.get('text','').splitlines() or [''])[0].casefold()==label.casefold() or n.get('content-desc','').casefold()==label.casefold()) and (not label.isdigit() or n.get('class')=='android.widget.Button')))
def cell(index):
 prefix=f'Row {index//9+1}, column {index%9+1},'
 return next(n for n in nodes() if n.get('content-desc','').startswith(prefix))
def data():
 return json.loads(ET.fromstring(run('shell','run-as',PKG,'cat','shared_prefs/game.xml')).find('string').text)
def screen(name):
 raw=subprocess.check_output([ADB,'exec-out','screencap','-p'],timeout=30)
 Path(name).write_bytes(raw);return Image.open(io.BytesIO(raw))
def start():run('shell','am','start','-W','-n',PKG+'/.MainActivity')
start()
if any(n.get('content-desc')=='Pencil on' for n in nodes()):tap('Pencil on')
tap('Settings')
ns=nodes();dark=next(n for n in ns if n.get('text')=='Dark mode')
if dark.get('checked')!='true':tap_node(dark)
ns=nodes();auto=next(n for n in ns if n.get('text','').startswith('Auto entry'))
if auto.get('checked')=='true':tap_node(auto)
tap('Done')
im=screen('store/screenshot-dark.png');assert im.getpixel((20,350))[0]<50,'dark theme background'
print('PASS: dark theme and settings dialog',flush=True)
g=data();idx=next(i for i in range(81) if g['board'][i]==0);correct=g['solution'][idx];wrong=correct%9+1
tap_node(cell(idx));wrong_button=next(n for n in nodes() if n.get('text','').startswith(str(wrong)) and n.get('class')=='android.widget.Button')
record=subprocess.Popen([ADB,'shell','screenrecord','--size','540x1200','--time-limit','5','/sdcard/wrong-entry.mp4'],stdout=subprocess.DEVNULL)
time.sleep(.7);tap_node(wrong_button);record.wait(timeout=15)
run('pull','/sdcard/wrong-entry.mp4','tests/build/wrong-entry.mp4')
frames=subprocess.check_output(['ffmpeg','-v','error','-i','tests/build/wrong-entry.mp4','-vf','fps=20,crop=2:2:10:100','-f','rawvideo','-pix_fmt','rgb24','-'],timeout=30)
bright=[frames[i]>45 for i in range(0,len(frames),12)]
pulses=sum(v and (i==0 or not bright[i-1]) for i,v in enumerate(bright))
assert pulses==3,f'Expected three screen flashes, saw {pulses}'
assert data()['board'][idx]==0,'wrong value cleared'
print('PASS: three recorded screen flashes and incorrect cell cleared',flush=True)
tap('Settings');tap_node(next(n for n in nodes() if n.get('text','').startswith('Auto entry')));tap('Done')
tap(str(correct));assert data()['board'][idx]==0,'auto digit selection must not enter in old cell'
tap_node(cell(idx));assert data()['board'][idx]==correct,'auto cell entry'
run('shell','input','keyevent','KEYCODE_HOME');time.sleep(.5);run('shell','am','force-stop',PKG);start()
tap('Settings');ns=nodes()
assert next(n for n in ns if n.get('text')=='Dark mode').get('checked')=='true'
assert next(n for n in ns if n.get('text','').startswith('Auto entry')).get('checked')=='true'
tap_node(next(n for n in ns if n.get('text','').startswith('Auto entry')));tap('Done')
g=data();other=next(i for i in range(81) if g['board'][i]==0);tap_node(cell(other));assert data()['board'][other]==0,'auto off'
print('PASS: auto selection/entry, disabled mode and settings persistence',flush=True)
# Fixture: eight instances of a digit, two editable holes, valid original clues.
g=data();holes=[i for i in range(81) if g['clues'][i]==0];a=holes[0];b=next(i for i in holes if g['solution'][i]!=g['solution'][a]);digit=g['solution'][a]
g['board']=g['solution'].copy();g['board'][a]=0;g['board'][b]=0;g['notes']=[0]*81;g['selected']=-1;g['pencil']=False;g['completed']=False
root=ET.Element('map');ET.SubElement(root,'string',name='saved').text=json.dumps(g)
Path('tests/build/fixture.xml').write_bytes(ET.tostring(root,encoding='utf-8',xml_declaration=True))
run('shell','am','force-stop',PKG);run('push','tests/build/fixture.xml','/data/local/tmp/sudoku-fixture.xml');run('shell','run-as',PKG,'cp','/data/local/tmp/sudoku-fixture.xml','shared_prefs/game.xml');start()
tap_node(cell(a));tap(str(digit));ns=nodes();button=next(n for n in ns if n.get('text','').startswith(str(digit)) and n.get('class')=='android.widget.Button')
assert button.get('enabled')=='false','ninth number disabled'
assert '9 of 9 placed' in button.get('content-desc','')
screen('tests/build/completed-digit.png')
tap('Undo');button=next(n for n in nodes() if n.get('text','').startswith(str(digit)) and n.get('class')=='android.widget.Button');assert button.get('enabled')=='true','undo re-enables number'
tap('Settings');tap('Dark mode');tap('Done');im=screen('store/screenshot-light.png');assert im.getpixel((20,350))[0]>200,'light theme restored'
print('PASS: exhausted digit disabled, undo re-enables it, light theme restored',flush=True)
Path('tests/settings-results.txt').write_text('PASS: theme switching, saved preferences, three flashes verified from video, wrong cell cleared, auto selection and entry, auto off, nine-of-nine disabled and undo re-enables. Android 16.1 emulator.\n',encoding='utf-8')
