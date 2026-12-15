package ca.pburke.sudokuzero;
import java.util.Arrays;
public class EngineTest {
    static int checks;
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        for(int level=0;level<3;level++)for(int seed=0;seed<35;seed++){
            Sudoku.Puzzle p=Sudoku.generate(level,seed);
            check(Sudoku.valid(p.solution()),"Valid solved grid");
            check(Sudoku.countSolutions(p.clues(),2)==1,"Unique solution");
            check(Arrays.equals(p.clues(),Sudoku.generate(level,seed).clues()),"Reproducible seed");
            for(int i=0;i<81;i++)check(p.clues()[i]==0 || p.clues()[i]==p.solution()[i],"Clue agrees with solution");
        }
        Game g=new Game(Sudoku.generate(0,99),0);
        int empty=0;while(g.clues[empty]!=0)empty++;
        int fixed=0;while(g.clues[fixed]==0)fixed++;
        g.selected=fixed;int original=g.board[fixed];g.enter(0);check(g.board[fixed]==original,"Fixed clue cannot be erased");
        g.selected=empty;g.pencil=true;g.enter(3);check(g.notes[empty]==8 && g.board[empty]==0,"Pencil marks");
        g.enter(3);check(g.notes[empty]==0,"Toggle note");g.undo();check(g.notes[empty]==8,"Undo note");
        g.pencil=false;g.enter(g.solution[empty]);check(g.board[empty]==g.solution[empty] && g.notes[empty]==0,"Enter value clears notes");
        g.undo();check(g.board[empty]==0 && g.notes[empty]==8,"Undo restores notes");
        g.hint();check(g.board[empty]==g.solution[empty] && g.hints==1,"Hint correct");
        g.undo();check(g.board[empty]==0 && g.hints==1,"Undo keeps hint count");
        g.board=g.solution.clone();check(g.solved(),"Completion detection");
        g.completed=true;g.enter(0);check(g.solved(),"Completed board immutable");
        int[] bad=g.solution.clone();bad[0]=bad[1];check(!Sudoku.valid(bad),"Reject invalid solution");
        check(Sudoku.countSolutions(bad,2)==0,"Reject full invalid board");
        Game entry=new Game(Sudoku.generate(0,99),0);
        entry.selected=empty;
        int correct=entry.solution[empty],wrong=correct%9+1;
        entry.notes[empty]=1<<wrong;
        int neighbor=-1;
        for(int i=0;i<81;i++)if(i!=empty && entry.board[i]==0 && Game.peer(i,empty)){neighbor=i;break;}
        entry.notes[neighbor]=1<<wrong;
        check(entry.enter(wrong)==Game.Entry.INCORRECT,"Wrong value is rejected against solution");
        check(entry.board[empty]==0 && entry.notes[empty]==0,"Wrong entry clears cell and its notes");
        check(entry.notes[neighbor]==(1<<wrong),"Wrong entry does not remove peer notes");
        entry.undo();check(entry.notes[empty]==(1<<wrong),"Undo restores state before rejection");
        entry.pencil=true;check(entry.enter(wrong)==Game.Entry.CHANGED,"Pencil candidates are not treated as wrong answers");
        entry.pencil=false;entry.selected=-1;
        check(entry.selectNumber(correct,true)==Game.Entry.IGNORED && entry.lastNumber==correct,"Auto number selection does not write a cell");
        check(entry.selectCell(empty,true)==Game.Entry.CHANGED && entry.board[empty]==correct,"Auto tap enters last chosen number");
        entry.enter(0);entry.selectCell(empty,false);check(entry.board[empty]==0,"Turning auto off makes cell tap selection-only");
        entry.selectNumber(correct,false);check(entry.board[empty]==correct,"Manual number entry still works");
        entry.selected=fixed;check(entry.selectCell(fixed,true)==Game.Entry.IGNORED && entry.board[fixed]==entry.clues[fixed],"Auto preserves given clues");
        Game full=new Game(new Sudoku.Puzzle(new int[81],entry.solution),0);
        for(int i=0;i<81;i++)if(full.solution[i]==correct)full.board[i]=correct;
        check(full.count(correct)==9 && !full.available(correct),"Nine placed numbers disable digit");
        check(full.selectNumber(correct,true)==Game.Entry.IGNORED && full.lastNumber==0,"Disabled number cannot be selected");
        full.lastNumber=correct;
        check(full.selectCell(empty,true)==Game.Entry.IGNORED,"Auto cannot reuse an exhausted number");
        full.selected=empty;full.enter(0);check(full.available(correct),"Erase re-enables a digit");
        full.enter(correct);check(!full.available(correct),"Ninth entry disables digit again");
        full.undo();check(full.available(correct),"Undo of ninth entry re-enables digit");
        full.pencil=true;full.notes[empty]=1<<correct;check(full.count(correct)==8,"Notes do not count as placements");
        int[] sourceClues=new int[81];sourceClues[fixed]=entry.solution[fixed];
        Game fromBoard=new Game(new Sudoku.Puzzle(sourceClues,entry.solution),0);
        fromBoard.lastNumber=sourceClues[fixed]%9+1;
        check(fromBoard.selectCell(fixed,true)==Game.Entry.IGNORED && fromBoard.lastNumber==sourceClues[fixed],"Auto selects a starting clue's number");
        check(!fromBoard.canUndo(),"Selecting a board number does not create an undo move");
        int target=0;while(target==fixed || fromBoard.solution[target]!=sourceClues[fixed])target++;
        check(fromBoard.selectCell(target,true)==Game.Entry.CHANGED && fromBoard.board[target]==sourceClues[fixed],"Board-selected digit enters an empty square");
        fromBoard.lastNumber=sourceClues[fixed]%9+1;
        int[] before=fromBoard.board.clone();
        check(fromBoard.selectCell(target,true)==Game.Entry.IGNORED && fromBoard.lastNumber==sourceClues[fixed],"Auto selects a player-entered number");
        check(Arrays.equals(before,fromBoard.board),"Selecting a filled cell never overwrites or clears it");
        fromBoard.lastNumber=sourceClues[fixed]%9+1;int previousNumber=fromBoard.lastNumber;
        fromBoard.selectCell(target,false);check(fromBoard.lastNumber==previousNumber,"Manual cell selection does not change chosen digit");
        fromBoard.pencil=true;fromBoard.selectCell(target,true);
        check(fromBoard.lastNumber==sourceClues[fixed] && Arrays.equals(before,fromBoard.board),"Board digit selection also works in notes mode");
        fromBoard.undo();check(fromBoard.board[target]==0,"Selection leaves the preceding move available to undo");
        for(int i=0;i<81;i++)if(fromBoard.solution[i]==sourceClues[fixed])fromBoard.board[i]=sourceClues[fixed];
        fromBoard.lastNumber=previousNumber;fromBoard.selectCell(fixed,true);
        check(fromBoard.lastNumber==previousNumber,"Exhausted board digits remain unselectable");
        Game advance=new Game(new Sudoku.Puzzle(new int[81],entry.solution),0);
        for(int i=0;i<81;i++)if(advance.solution[i]==3 || advance.solution[i]==4)advance.board[i]=advance.solution[i];
        advance.selected=fixed;advance.lastNumber=3;advance.advanceCompletedNumber(false);
        check(advance.lastNumber==3 && advance.selected==fixed,"Manual mode retains number and cell selection");
        advance.advanceCompletedNumber(true);check(advance.lastNumber==5 && advance.selected==-1,"Auto advances and clears the previous cell selection");
        advance.selected=fixed;
        advance.advanceCompletedNumber(true);check(advance.lastNumber==5 && advance.selected==fixed,"Unfinished selected digit retains cell selection");
        for(int i=0;i<81;i++)if(advance.solution[i]==9 || advance.solution[i]==1)advance.board[i]=advance.solution[i];
        advance.lastNumber=9;advance.advanceCompletedNumber(true);check(advance.lastNumber==2,"Auto wraps from nine to first unfinished digit");
        advance.selected=fixed;advance.selectNumber(6,true);
        check(advance.highlightedNumber()==6,"Keypad selection drives highlighting independently of selected cell");
        advance.selectNumber(7,true);check(advance.highlightedNumber()==7,"Changing keypad number changes highlights");
        advance.selected=-1;check(advance.highlightedNumber()==7,"Keypad selection highlights even without a selected cell");
        advance.board=advance.solution.clone();advance.lastNumber=9;advance.advanceCompletedNumber(true);
        check(advance.lastNumber==0 && advance.selected==-1 && advance.highlightedNumber()==0,"Completed puzzle clears all number and cell highlighting");
        Game ninth=new Game(new Sudoku.Puzzle(new int[81],entry.solution),0);
        int hole=0;while(ninth.solution[hole]!=8)hole++;
        for(int i=0;i<81;i++)if(ninth.solution[i]==8 && i!=hole)ninth.board[i]=8;
        ninth.selectNumber(8,true);ninth.selectCell(hole,true);ninth.advanceCompletedNumber(true);
        check(ninth.lastNumber==9 && ninth.count(8)==9 && ninth.selected==-1 && ninth.highlightedNumber()==9,"Ninth auto-entry highlights only the next digit, without a stale cell selection");
        ninth.undo();check(ninth.available(8) && ninth.lastNumber==9,"Undo restores digit availability without shifting chosen number");
        ninth.lastNumber=8;ninth.selected=hole;ninth.hint();ninth.advanceCompletedNumber(true);
        check(ninth.lastNumber==9 && ninth.selected==-1,"Hint completion advances and clears the old cell selection");
        Game fast=new Game(Sudoku.generate(1,123),1);
        int open=0;while(fast.board[open]!=0)open++;
        fast.notes[open]=1<<fast.solution[open];
        int[] initial=fast.board.clone();
        fast.togglePencil();fast.toggleFastPencil();
        check(fast.fastPencilOn && !fast.pencil,"Fast Pencil switches to automatic notes");
        for(int i=0;i<81;i++){
            int expected=0;
            if(initial[i]==0)for(int d=1;d<=9;d++){
                boolean legal=true;
                for(int j=0;j<81;j++)if(initial[j]==d && Game.peer(i,j))legal=false;
                if(legal)expected|=1<<d;
            }
            check(fast.visibleNotes(i)==expected,"Only legal candidates at cell "+i);
        }
        check(Arrays.equals(initial,fast.board) && fast.hints==0,"Fast Pencil preserves entries and hints");
        fast.toggleFastPencil();
        check(!fast.fastPencilOn && Arrays.equals(new int[81],fast.notes) && !fast.canUndo(),"Off clears all stored notes");
        check(Arrays.equals(initial,fast.board) && fast.visibleNotes(open)==0,"Off preserves numbers and hides candidates");
        fast.notes[open]=1<<fast.solution[open];
        fast.toggleFastPencil();
        fast.selected=open;
        fast.enter(fast.solution[open]);
        check(fast.visibleNotes(open)==0,"Filled squares hide automatic notes");
        for(int i=0;i<81;i++)if(i!=open && Game.peer(open,i))
            check((fast.visibleNotes(i)&(1<<fast.solution[open]))==0,"Updated peer candidates");
        fast.undo();
        check(fast.fastPencilOn && fast.visibleNotes(open)==Sudoku.candidates(initial,open),"Undo refreshes automatic notes");
        fast.togglePencil();
        check(!fast.fastPencilOn && fast.pencil && fast.visibleNotes(open)==0 && Arrays.equals(fast.notes,new int[81]),"Switching to manual Pencil clears all notes");
        fast.completed=true;fast.toggleFastPencil();check(!fast.fastPencilOn,"Completed board ignores Fast Pencil");
        System.out.println("PASS: "+checks+" checks across 105 generated puzzles and game actions.");
    }
}
