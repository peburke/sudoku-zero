"""Current emulator checks. Uses disposable emulator data; see settings-smoke.py."""
from pathlib import Path
import runpy
runpy.run_path(str(Path(__file__).with_name('settings-smoke.py')), run_name='__main__')
