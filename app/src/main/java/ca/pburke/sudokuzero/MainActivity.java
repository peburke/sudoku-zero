package ca.pburke.sudokuzero;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private int INK, TEAL, MUTED, PAPER, BUTTON, SELECTED, CELL, PEER, MATCH, ERROR;
    private boolean darkMode, autoMode, flashing;
    private View flashOverlay;
    private int flashStep;
    private final Button[] numberButtons=new Button[10];
    private final Runnable flashPulse=new Runnable() {
        public void run() {
            if(flashStep>=6){stopFlash();return;}
            flashOverlay.setAlpha(flashStep%2==0?.20f:0f);
            flashStep++;
            handler.postDelayed(this,300);
        }
    };
    private static final String[] LEVELS={"Easy", "Medium", "Hard"};
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Game game;
    private TextView time, subtitle, progress, status;
    private Button notesButton, fastButton, undoButton;
    private TextView pencilBadge, fastBadge;
    private BoardView boardView;
    private boolean active, generating;
    private long lastTick;
    private int generation;
    private final Runnable tick=new Runnable() {
        public void run() {
            if(active && game!=null && !game.completed && !generating) {
                long now=SystemClock.elapsedRealtime();
                long elapsed=(now-lastTick)/1000;
                if(elapsed>0) {game.seconds+=elapsed;lastTick+=elapsed*1000;time.setText(clock(game.seconds));}
            } else lastTick=SystemClock.elapsedRealtime();
            handler.postDelayed(this,250);
        }
    };
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        loadSettings();
        buildUi();
        restore();
        handler.post(tick);
        if(game==null) newGame(0); else refresh();
    }
    private int dp(float n) {return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private TextView label(String s,int size,int color) {
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;
    }
    private Button button(String s,Runnable action) {
        Button b=new Button(this);b.setText(s);b.setTextSize(13);b.setAllCaps(false);b.setTextColor(TEAL);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(3),dp(4),dp(3),dp(4));
        b.setBackground(shape(BUTTON,12));b.setOnClickListener(v->action.run());return b;
    }
    private void addSpace(LinearLayout parent,int height) {View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(height)));}
    private void rowButton(LinearLayout row,Button b) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(50),1);lp.setMargins(dp(3),0,dp(3),0);row.addView(b,lp);
    }
    private Button tool(LinearLayout row, String caption, int icon, Runnable action) {
        Button b=button(caption,action);
        b.setBackgroundResource(android.R.color.transparent);
        b.setTextColor(darkMode?MUTED:TEAL);
        b.setTextSize(11);
        b.setPadding(0,dp(4),0,dp(4));
        b.setGravity(Gravity.CENTER);
        b.setCompoundDrawablePadding(dp(3));
        b.setCompoundDrawablesWithIntrinsicBounds(0,icon,0,0);
        b.getCompoundDrawables()[1].mutate().setTint(darkMode?MUTED:TEAL);
        row.addView(b,new LinearLayout.LayoutParams(0,dp(68),1));
        return b;
    }
    private void fastPencil() {
        if(game==null || generating || flashing || game.completed)return;
        game.toggleFastPencil();
        refresh();
        save();
    }
    private TextView addBadge(LinearLayout row,Button button) {
        row.removeView(button);
        FrameLayout group=new FrameLayout(this);
        group.addView(button,new FrameLayout.LayoutParams(-1,-1));
        TextView badge=label("OFF",9,Color.WHITE);
        badge.setElevation(dp(12));
        badge.setPadding(dp(4),0,dp(4),0);
        badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        group.addView(badge,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END));
        row.addView(group,new LinearLayout.LayoutParams(0,dp(68),1));
        return badge;
    }
    private void updatePencil(Button button,TextView badge,boolean enabled) {
        badge.setText(enabled?"ON":"OFF");
        badge.setBackground(shape(enabled?(darkMode?0xff265c99:TEAL):0xff50585e,9));
        button.setContentDescription(button.getText()+(enabled?" on":" off"));
        button.setSelected(enabled);
        button.setBackground(shape(enabled?SELECTED:Color.TRANSPARENT,12));
    }
    private void buildUi() {
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(PAPER);
        LinearLayout outer=new LinearLayout(this);outer.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);outer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(outer);
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(20),dp(20),dp(20),dp(24));
        outer.addView(content,new LinearLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,dp(560)), -2));
        if(Build.VERSION.SDK_INT>=30) scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        // Use the compatible insets API on Android 8–10.
        if(Build.VERSION.SDK_INT<30) scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        TextView eyebrow=label("ZERO ADS. ZERO TRACKING.",11,TEAL);eyebrow.setLetterSpacing(.18f);content.addView(eyebrow);
        addSpace(content,7);
        LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=label(getString(R.string.app_name),32,INK);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        ImageButton settings=new ImageButton(this);
        settings.setImageResource(R.drawable.ic_settings);
        settings.setColorFilter(darkMode?MUTED:TEAL);
        settings.setBackground(shape(BUTTON,14));
        settings.setContentDescription("Settings");
        settings.setOnClickListener(v->showSettings());
        heading.addView(settings,new LinearLayout.LayoutParams(dp(48),dp(48)));content.addView(heading);
        addSpace(content,18);
        LinearLayout meta=new LinearLayout(this);meta.setGravity(Gravity.CENTER_VERTICAL);
        subtitle=label("Preparing your puzzle",15,MUTED);meta.addView(subtitle,new LinearLayout.LayoutParams(0,-2,1));
        time=label("00:00",22,INK);time.setTypeface(Typeface.MONOSPACE);time.setContentDescription("Elapsed time");meta.addView(time);content.addView(meta);
        addSpace(content,14);
        boardView=new BoardView();content.addView(boardView,new LinearLayout.LayoutParams(-1,-2));
        addSpace(content,12);
        progress=label("",13,MUTED);content.addView(progress);
        status=label("Select a square to begin.",14,TEAL);status.setMinHeight(dp(44));status.setGravity(Gravity.CENTER_VERTICAL);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);content.addView(status);
        LinearLayout actions=new LinearLayout(this);
        undoButton=tool(actions,"Undo",R.drawable.ic_undo,()->{
            if(game!=null && !generating && !flashing){game.undo();refresh();save();}
        });
        tool(actions,"Erase",R.drawable.ic_erase,()->enter(0));
        fastButton=tool(actions,"Fast Pencil",R.drawable.ic_fast,this::fastPencil);
        fastBadge=addBadge(actions,fastButton);
        notesButton=tool(actions,"Pencil",R.drawable.ic_pencil,()->{
            if(game!=null && !generating && !flashing){game.togglePencil();refresh();save();}
        });
        pencilBadge=addBadge(actions,notesButton);
        tool(actions,"Smart Hint",R.drawable.ic_hint,this::hint);
        content.addView(actions);
        addSpace(content,12);
        LinearLayout numbers=new LinearLayout(this);
        for(int n=1;n<=9;n++){
            final int value=n;
            Button key=button(""+n,()->selectNumber(value));
            numberButtons[n]=key;
            key.setPadding(0,0,0,0);
            key.setTextSize(23);
            key.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,dp(62),1);
            size.setMargins(dp(2),0,dp(2),0);
            numbers.addView(key,size);
        }
        content.addView(numbers);
        addSpace(content,20);
        Button fresh=button("New puzzle  +",this::chooseLevel);fresh.setTextColor(Color.WHITE);fresh.setBackground(shape(darkMode?0xff265c99:0xff176b60,14));content.addView(fresh,new LinearLayout.LayoutParams(-1,dp(52)));
        addSpace(content,12);
        LinearLayout footer=new LinearLayout(this);rowButton(footer,button("Your progress",this::showStats));rowButton(footer,button("Help",this::showHelp));rowButton(footer,button("Privacy",this::showPrivacy));content.addView(footer);
        FrameLayout screen=new FrameLayout(this);
        screen.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        flashOverlay=new View(this);flashOverlay.setBackgroundColor(0xffdf655b);
        flashOverlay.setVisibility(View.GONE);flashOverlay.setClickable(true);
        flashOverlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        screen.addView(flashOverlay,new FrameLayout.LayoutParams(-1,-1));
        setContentView(screen);
        int flags=darkMode?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if(Build.VERSION.SDK_INT>=27 && !darkMode)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(PAPER);getWindow().setNavigationBarColor(PAPER);
    }
    private String clock(long s) {return s>=3600?String.format(java.util.Locale.US,"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(java.util.Locale.US,"%02d:%02d",s/60,s%60);}
    private void loadSettings() {
        android.content.SharedPreferences p=getSharedPreferences("settings",0);
        darkMode=p.getBoolean("dark",false);autoMode=p.getBoolean("auto",false);
        setTheme(darkMode?R.style.AppThemeDark:R.style.AppTheme);
        INK=darkMode?0xffc2cdd9:0xff203b37;TEAL=darkMode?0xff579cee:0xff176b60;
        MUTED=darkMode?0xff9ba4ad:0xff6b7c75;PAPER=darkMode?0xff15181a:0xfff6f5f0;
        BUTTON=darkMode?0xff24282b:0xffe5eee7;SELECTED=darkMode?0xff285685:0xffb9d9ca;
        CELL=darkMode?0xff1e2124:Color.WHITE;PEER=darkMode?0xff29323c:0xffeff3ee;
        MATCH=darkMode?0xff354d68:0xffdceadf;ERROR=darkMode?0xff69413b:0xfff8ddd5;
    }
    private void showSettings() {
        new AlertDialog.Builder(this).setTitle("Settings")
            .setMultiChoiceItems(new String[]{"Dark mode", "Auto entry · choose a number from keypad or board"},new boolean[]{darkMode,autoMode},(d,which,checked)->{
                getSharedPreferences("settings",0).edit().putBoolean(which==0?"dark":"auto",checked).apply();
                if(which==0){d.dismiss();loadSettings();buildUi();if(game!=null)refresh();showSettings();}
                else {autoMode=checked;if(game!=null)refresh();}
            }).setPositiveButton("Done",null).show();
    }
    private void selectNumber(int n) {
        if(game==null || generating || flashing)return;
        Game.Entry result=game.selectNumber(n,autoMode);
        handleEntry(result);
        if(!autoMode && !game.editable() && !game.completed)status.setText("Number selected. Choose an editable square first.");
    }
    private void enter(int n) {
        if(game==null || generating || flashing)return;
        handleEntry(game.enter(n));
    }
    private void handleEntry(Game.Entry result) {
        afterMove();
        if(result==Game.Entry.INCORRECT){
            status.setText("That number does not belong here. The square has been cleared.");
            flashing=true;flashStep=0;flashOverlay.setVisibility(View.VISIBLE);flashPulse.run();
        }
    }
    private void stopFlash() {
        handler.removeCallbacks(flashPulse);flashing=false;
        if(flashOverlay!=null){flashOverlay.setAlpha(0);flashOverlay.setVisibility(View.GONE);}
    }
    private void hint() {
        if(game==null || generating || flashing || game.completed) return;
        new AlertDialog.Builder(this).setTitle("A small nudge?").setMessage("Reveal the correct number in the selected square, or the next unfinished square. Hints are recorded with your result.")
            .setNegativeButton("Keep thinking",null).setPositiveButton("Reveal",(d,w)->{game.hint();afterMove();}).show();
    }
    private void afterMove() {
        game.advanceCompletedNumber(autoMode);
        if(game.solved() && !game.completed) {
            game.completed=true;
            android.content.SharedPreferences prefs=getSharedPreferences("stats",0);
            int wins=prefs.getInt("wins",0)+1;
            android.content.SharedPreferences.Editor edit=prefs.edit().putInt("wins",wins);
            if(game.hints==0) {
                String key="best"+game.level;long best=prefs.getLong(key,Long.MAX_VALUE);
                if(game.seconds<best) edit.putLong(key,game.seconds);
            }
            edit.apply();
            new AlertDialog.Builder(this).setTitle("Beautifully done.").setMessage("You finished in "+clock(game.seconds)+" with "+game.hints+" hints. Take a breath, or start something new.")
                .setPositiveButton("New puzzle",(d,w)->chooseLevel()).setNegativeButton("Enjoy the moment",null).show();
        }
        refresh();save();
    }
    private void refresh() {
        if(game==null) return;
        subtitle.setText(LEVELS[game.level]+"  /  "+(game.completed?"Complete":"Find your focus"));
        time.setText(clock(game.seconds));
        int filled=0,conflicts=0;for(int i=0;i<81;i++){if(game.board[i]!=0)filled++;if(game.conflict(i))conflicts++;}
        progress.setText(filled+" of 81 filled     ·     "+game.hints+" hints used");
        status.setText(game.completed?"Beautifully done. Every number in its place.":conflicts>0?"Repeated numbers are marked in coral.":game.pencil?"Notes on · tap a number to toggle a pencil mark.":autoMode?(game.available(game.lastNumber)?"Auto entry · tap a square to place "+game.lastNumber+".":"Auto entry · select a number, then tap a square."):"One square at a time. You’ve got this.");
        updatePencil(notesButton,pencilBadge,game.pencil);
        updatePencil(fastButton,fastBadge,game.fastPencilOn);
        undoButton.setEnabled(game.canUndo());undoButton.setAlpha(game.canUndo()?1f:.45f);
        for(int n=1;n<=9;n++) {
            Button button=numberButtons[n];boolean available=game.available(n) && !game.completed;
            android.text.SpannableString keyText=new android.text.SpannableString(n+"\n"+(9-game.count(n)));
            keyText.setSpan(new android.text.style.RelativeSizeSpan(.5f),2,3,0);
            keyText.setSpan(new android.text.style.ForegroundColorSpan(INK),2,3,0);
            button.setText(keyText);
            button.setEnabled(available);button.setAlpha(available?1f:.42f);
            button.setTextColor(available?TEAL:MUTED);
            boolean selected=available && game.lastNumber==n;
            button.setSelected(selected);button.setBackground(shape(selected?SELECTED:BUTTON,12));
            button.setContentDescription(n+", "+game.count(n)+" of 9 placed"+(available?"":", unavailable")+(selected?", selected":""));
        }
        boardView.render();
    }
    private void chooseLevel() {
        if(generating || flashing)return;
        new AlertDialog.Builder(this).setTitle("Make a little time for yourself")
            .setItems(new String[]{"Easy · more starting clues","Medium · fewer starting clues","Hard · fewest starting clues"},(d,w)->{
                if(game!=null && !game.completed) new AlertDialog.Builder(this).setTitle("Start a new puzzle?").setMessage("This replaces your saved puzzle.").setNegativeButton("Keep playing",null).setPositiveButton("Start new",(dialog,which)->newGame(w)).show();
                else newGame(w);
            }).setNegativeButton("Cancel",null).show();
    }
    private void newGame(int level) {
        generating=true;int token=++generation;status.setText("Creating a puzzle with one unique solution…");
        boardView.setAlpha(.4f);
        worker.execute(()->{
            Sudoku.Puzzle puzzle=Sudoku.generate(level,System.nanoTime());
            handler.post(()->{
                if(isDestroyed() || token!=generation)return;
                game=new Game(puzzle,level);generating=false;lastTick=SystemClock.elapsedRealtime();boardView.setAlpha(1);refresh();save();
            });
        });
    }
    private void showHelp() {
        new AlertDialog.Builder(this).setTitle("A quiet kind of challenge").setMessage("Fill each row, column and 3 × 3 box with the numbers 1 through 9, once each. Starting clues cannot be changed.\n\nTap a square, then a number. Tap Fast Pencil to show all legal candidates as you play. Tap it again or switch to Pencil to clear all notes, including manual marks. Pencil adds individual marks; tap a note again to remove it. Erase clears the selected square. Undo reverses your last move during this session.\n\nIncorrect answers clear the square and pulse the screen three times. Pencil notes are not checked. Enable Auto entry in Settings to choose a number from the keypad or a filled board square, then tap empty squares to place it. Numbers become unavailable once all nine are placed; Auto entry then selects the next unfinished digit, wrapping from 9 to 1. The selected digit is highlighted across the board. Erase or undo makes completed numbers available again. Settings also switches between light and dark themes. Smart Hint reveals a correct number. Difficulty describes starting clue density; puzzles are not graded by solving technique.\n\nYour puzzle saves automatically. The timer pauses when you leave the app.").setPositiveButton("Let’s play",null).show();
    }
    private void showPrivacy() {
        new AlertDialog.Builder(this).setTitle("Your time. Your privacy.").setMessage("Sudoku Zero works entirely offline. No accounts, advertising, analytics, tracking, or data collection.\n\nYour puzzle, settings and completion statistics are stored only in this app’s private storage on your device. Android backup is disabled. Clear the app’s storage or uninstall it to delete this data.").setPositiveButton("Close",null).show();
    }
    private void showStats() {
        android.content.SharedPreferences p=getSharedPreferences("stats",0);
        StringBuilder s=new StringBuilder("Puzzles completed: "+p.getInt("wins",0)+"\n\nBest times without hints\n");
        for(int i=0;i<3;i++){long b=p.getLong("best"+i,-1);s.append(LEVELS[i]).append(": ").append(b<0?"—":clock(b)).append("\n");}
        new AlertDialog.Builder(this).setTitle("Your small victories").setMessage(s).setPositiveButton("Lovely",null).show();
    }
    private void save() {
        if(game==null)return;
        try {
            JSONObject j=new JSONObject();j.put("clues",new JSONArray(game.clues));j.put("solution",new JSONArray(game.solution));j.put("board",new JSONArray(game.board));j.put("notes",new JSONArray(game.notes));
            j.put("level",game.level);j.put("seconds",game.seconds);j.put("hints",game.hints);j.put("completed",game.completed);j.put("selected",game.selected);j.put("pencil",game.pencil);j.put("fastPencil",game.fastPencilOn);j.put("lastNumber",game.lastNumber);
            getSharedPreferences("game",0).edit().putString("saved",j.toString()).apply();
        } catch(JSONException e) {status.setText("Could not save this puzzle.");}
    }
    private int[] array(JSONObject j,String key,int max) throws JSONException {
        JSONArray a=j.getJSONArray(key);if(a.length()!=81)throw new JSONException("Invalid board");
        int[] values=new int[81];for(int i=0;i<81;i++){values[i]=a.getInt(i);if(values[i]<0 || values[i]>max)throw new JSONException("Invalid value");}return values;
    }
    private void restore() {
        String saved=getSharedPreferences("game",0).getString("saved",null);if(saved==null)return;
        try {
            JSONObject j=new JSONObject(saved);int[] clues=array(j,"clues",9),solution=array(j,"solution",9);
            if(!Sudoku.valid(solution))return;
            int level=j.getInt("level");if(level<0 || level>2)return;
            Game loaded=new Game(new Sudoku.Puzzle(clues,solution),level);loaded.board=array(j,"board",9);loaded.notes=array(j,"notes",1023);
            for(int i=0;i<81;i++)if(clues[i]!=0 && (clues[i]!=solution[i] || loaded.board[i]!=clues[i]))return;
            loaded.seconds=Math.max(0,j.getLong("seconds"));loaded.hints=Math.max(0,j.getInt("hints"));loaded.completed=loaded.solved();
            loaded.selected=Math.max(-1,Math.min(80,j.optInt("selected",-1)));loaded.fastPencilOn=j.optBoolean("fastPencil",false);loaded.pencil=!loaded.fastPencilOn && j.optBoolean("pencil",false);loaded.lastNumber=Math.max(0,Math.min(9,j.optInt("lastNumber",0)));game=loaded;
        }catch(JSONException ignored){game=null;}
    }
    @Override protected void onResume(){super.onResume();active=true;lastTick=SystemClock.elapsedRealtime();}
    @Override protected void onPause(){active=false;stopFlash();save();super.onPause();}
    @Override protected void onDestroy(){generation++;handler.removeCallbacks(tick);stopFlash();worker.shutdownNow();super.onDestroy();}

    private final class BoardView extends android.view.ViewGroup {
        private final TextView[] cells=new TextView[81];
        BoardView(){
            super(MainActivity.this);setBackgroundColor(darkMode?0xff535b61:INK);setPadding(dp(2),dp(2),dp(2),dp(2));
            for(int i=0;i<81;i++){
                final int index=i;TextView cell=label("",24,INK);cell.setGravity(Gravity.CENTER);cell.setIncludeFontPadding(false);cell.setFocusable(true);cell.setClickable(true);
                cell.setOnClickListener(v->{if(game!=null && !generating && !flashing){handleEntry(game.selectCell(index,autoMode));}});
                cells[i]=cell;addView(cell);
            }
        }
        @Override protected void onMeasure(int w,int h){int size=MeasureSpec.getSize(w);setMeasuredDimension(size,size);int cell=(size-dp(4))/9;for(TextView v:cells)v.measure(MeasureSpec.makeMeasureSpec(cell,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(cell,MeasureSpec.EXACTLY));}
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            float unit=(getWidth()-dp(4))/9f;
            for(int i=0;i<81;i++){int row=i/9,col=i%9;int left=dp(2)+Math.round(col*unit),top=dp(2)+Math.round(row*unit);
                int right=dp(2)+Math.round((col+1)*unit),bottom=dp(2)+Math.round((row+1)*unit);
                cells[i].layout(left,top,right-dp(col==2 || col==5?2:0.5f),bottom-dp(row==2 || row==5?2:.5f));}
        }
        @Override protected void dispatchDraw(android.graphics.Canvas canvas) {
            super.dispatchDraw(canvas);
            if(!darkMode)return;
            android.graphics.Paint grid=new android.graphics.Paint();
            grid.setColor(0xff778289);
            grid.setStrokeWidth(dp(2));
            float edge=dp(2)/2f;
            for(int k=0;k<=3;k++) {
                float x=k==0?edge:k==3?getWidth()-edge:dp(2)+(getWidth()-dp(4))*k/3f-edge;
                canvas.drawLine(x,0,x,getHeight(),grid);
                canvas.drawLine(0,x,getWidth(),x,grid);
            }
        }
        void render(){
            for(int i=0;i<81;i++){
                TextView v=cells[i];int n=game.board[i],selected=game.selected;
                int bg=CELL;
                if(selected>=0 && Game.peer(i,selected)) bg=PEER;
                if(n!=0 && n==game.highlightedNumber())bg=MATCH;
                if(i==selected)bg=SELECTED;
                if(game.conflict(i))bg=ERROR;
                v.setBackgroundColor(bg);v.setTextColor(game.clues[i]!=0?INK:TEAL);
                v.setTypeface(Typeface.create(n==0?"monospace":game.clues[i]!=0 && !darkMode?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
                int marks=game.visibleNotes(i);
                String text;
                if(n!=0){text=""+n;v.setTextSize(24);}
                else if(marks!=0){StringBuilder s=new StringBuilder();for(int k=1;k<=9;k++){s.append((marks&(1<<k))!=0?String.valueOf(k):" ");if(k%3==0 && k!=9)s.append('\n');else if(k%3!=0)s.append(' ');}text=s.toString();v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,Math.min(dp(10),(getMeasuredWidth()>0?getMeasuredWidth()/9f:dp(34))*.245f));}
                else {text="";v.setTextSize(24);}
                v.setText(text);v.setSelected(i==selected);
                StringBuilder description=new StringBuilder("Row "+(i/9+1)+", column "+(i%9+1)+", "+(n==0?"empty":n)+(game.clues[i]!=0?", starting clue":""));
                if(n==0 && marks!=0){description.append(", notes");for(int k=1;k<=9;k++)if((marks&(1<<k))!=0)description.append(" ").append(k);}
                if(game.conflict(i))description.append(", repeated number");v.setContentDescription(description);
            }
        }
    }
}
