package ca.pburke.sudokuzero;

import java.util.*;

/** Dependency-free generator. Every removed clue is checked for a unique solution. */
public final class Sudoku {
    public record Puzzle(int[] clues, int[] solution) {}
    public static Puzzle generate(int level, long seed) {
        Random random = new Random(seed);
        int[] solution = new int[81];
        fill(solution, random);
        int[] clues = solution.clone();
        List<Integer> positions = new ArrayList<>();
        for (int i=0;i<81;i++) positions.add(i);
        Collections.shuffle(positions, random);
        int target = new int[]{42,34,28}[Math.max(0, Math.min(2, level))], remaining=81;
        for (int i : positions) {
            int old=clues[i]; clues[i]=0;
            if (countSolutions(clues, 2)!=1) clues[i]=old;
            else remaining--;
            if (remaining<=target) break;
        }
        return new Puzzle(clues, solution);
    }
    public static int candidates(int[] board, int index) {
        int mask=0x3fe, r=index/9, c=index%9;
        for(int j=0;j<9;j++) {
            mask &= ~(1<<board[r*9+j]);
            mask &= ~(1<<board[j*9+c]);
            mask &= ~(1<<board[(r/3*3+j/3)*9+c/3*3+j%3]);
        }
        return mask;
    }
    private static boolean fill(int[] board, Random random) {
        int index=-1, mask=0, best=10;
        for(int i=0;i<81;i++) if(board[i]==0) {
            int m=candidates(board,i), n=Integer.bitCount(m);
            if(n==0) return false;
            if(n<best) { index=i; mask=m; best=n; }
        }
        if(index<0) return true;
        List<Integer> values=new ArrayList<>();
        for(int n=1;n<=9;n++) if((mask&(1<<n))!=0) values.add(n);
        Collections.shuffle(values,random);
        for(int n:values) { board[index]=n; if(fill(board,random)) return true; }
        board[index]=0; return false;
    }
    public static int countSolutions(int[] source, int limit) { return count(source.clone(),limit); }
    private static int count(int[] b,int limit) {
        int index=-1,mask=0,best=10;
        for(int i=0;i<81;i++) if(b[i]==0) {
            int m=candidates(b,i),n=Integer.bitCount(m);
            if(n==0) return 0;
            if(n<best) {index=i;mask=m;best=n;}
        }
        if(index<0) return valid(b)?1:0;
        int total=0;
        for(int n=1;n<=9 && total<limit;n++) if((mask&(1<<n))!=0) {
            b[index]=n; total+=count(b,limit-total);
        }
        b[index]=0; return total;
    }
    public static boolean valid(int[] b) {
        if(b.length!=81) return false;
        for(int i=0;i<81;i++) {
            int n=b[i]; if(n<1 || n>9) return false;
            b[i]=0; boolean ok=(candidates(b,i)&(1<<n))!=0; b[i]=n;
            if(!ok) return false;
        }
        return true;
    }
}
