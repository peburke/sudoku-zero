package ca.pburke.sudokuzero;

import java.util.*;

public final class Game {
    public int[] clues, solution, board, notes=new int[81];
    public int level, selected=-1, hints, lastNumber;
    public enum Entry { IGNORED, CHANGED, INCORRECT }
    public long seconds;
    public boolean pencil, completed;
    private final Deque<int[][]> history=new ArrayDeque<>();
    public Game(Sudoku.Puzzle puzzle,int level) {
        clues=puzzle.clues().clone(); solution=puzzle.solution().clone(); board=clues.clone(); this.level=level;
    }
    private void snapshot() {
        history.push(new int[][]{board.clone(),notes.clone()});
        if(history.size()>100) history.removeLast();
    }
    public boolean editable() { return !completed && selected>=0 && clues[selected]==0; }
    public int count(int number) {
        int count=0;for(int value:board)if(value==number)count++;return count;
    }
    public boolean available(int number) {return number>=1 && number<=9 && count(number)<9;}
    /** Advance in numeric order, wrapping after 9 and skipping finished digits. */
    public void advanceCompletedNumber(boolean auto) {
        if(!auto || lastNumber==0 || available(lastNumber))return;
        selected=-1; // Remove the completed digit's cell and peer highlighting.
        for(int offset=1;offset<=9;offset++) {
            int next=(lastNumber-1+offset)%9+1;
            if(available(next)){lastNumber=next;return;}
        }
        lastNumber=0;
    }
    public int highlightedNumber() {
        return lastNumber!=0?lastNumber:(selected>=0?board[selected]:0);
    }
    public Entry selectNumber(int number, boolean auto) {
        if(completed || !available(number))return Entry.IGNORED;
        lastNumber=number;
        return auto?Entry.IGNORED:enter(number);
    }
    public Entry selectCell(int index, boolean auto) {
        if(index<0 || index>=81)return Entry.IGNORED;
        selected=index;
        if(auto && board[index]!=0) {
            if(!completed && available(board[index]))lastNumber=board[index];
            return Entry.IGNORED;
        }
        return auto && available(lastNumber)?enter(lastNumber):Entry.IGNORED;
    }
    public Entry enter(int n) {
        if(!editable() || n<0 || n>9 || (n>0 && !available(n))) return Entry.IGNORED;
        if(n>0 && pencil && board[selected]!=0)return Entry.IGNORED;
        snapshot();
        if(n==0) {board[selected]=0;notes[selected]=0;}
        else if(pencil) notes[selected]^=1<<n;
        else if(n!=solution[selected]) {
            board[selected]=0;notes[selected]=0;
            return Entry.INCORRECT;
        } else {
            board[selected]=n; notes[selected]=0;
            for(int i=0;i<81;i++) if(peer(i,selected)) notes[i]&=~(1<<n);
        }
        return Entry.CHANGED;
    }
    public boolean fastPencilOn;
    public void toggleFastPencil() {
        if(completed)return;
        if(fastPencilOn) {
            fastPencilOn=false;
            Arrays.fill(notes,0);
        } else {
            fastPencilOn=true;
            pencil=false;
        }
    }
    public void togglePencil() {
        if(completed)return;
        if(fastPencilOn)toggleFastPencil();
        pencil=!pencil;
    }
    // Compute automatic marks from the current board, keeping manual notes separate.
    public int visibleNotes(int index) {
        if(board[index]!=0)return 0;
        return fastPencilOn?Sudoku.candidates(board,index):notes[index];
    }
    public boolean canUndo() {return !history.isEmpty() && !completed;}
    public void undo() {if(canUndo()) {int[][] s=history.pop();board=s[0];notes=s[1];}}
    public void hint() {
        if(completed) return;
        int i=selected;
        if(i<0 || board[i]==solution[i]) {i=0;while(i<81 && board[i]==solution[i]) i++;}
        if(i==81) return;
        selected=i; snapshot();board[i]=solution[i];notes[i]=0;hints++;
        for(int j=0;j<81;j++) if(peer(i,j)) notes[j]&=~(1<<board[i]);
    }
    public boolean solved() {return Arrays.equals(board,solution);}
    public static boolean peer(int a,int b) {return a/9==b/9 || a%9==b%9 || (a/27==b/27 && a%9/3==b%9/3);}
    public boolean conflict(int i) {
        if(board[i]==0) return false;
        for(int j=0;j<81;j++) if(j!=i && peer(i,j) && board[j]==board[i]) return true;
        return false;
    }
}
