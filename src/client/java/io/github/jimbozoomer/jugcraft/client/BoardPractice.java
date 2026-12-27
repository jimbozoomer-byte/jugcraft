package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.boardgames.BoardPosition;
import io.github.jimbozoomer.jugcraft.boardgames.BoardPosition.Kind;
import io.github.jimbozoomer.jugcraft.boardgames.BoardPosition.Move;
import java.util.*;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static com.mojang.blaze3d.platform.InputConstants.*;

/** A local example, independent of the table, seats and accounts. Reuse the actual move rules. */
final class BoardPractice {
    enum Demo { PAWN, KNIGHT, CASTLE, JUMP, CROWN }
    private static final String[] PIECES={"Empty","Pawn","Knight","Bishop","Rook","Queen","King"};
    private final Demo demo;
    private final Deque<BoardPosition> history=new ArrayDeque<>();
    private BoardPosition board;
    private int selected,cursor,cell,left,top,side,mid;
    private List<Move> moves;
    private boolean keyboard;

    BoardPractice(Demo demo) {
        this.demo=demo;
        reset();
    }
    void reset(){
        board=new BoardPosition(demo==Demo.JUMP || demo==Demo.CROWN?Kind.CHECKERS:Kind.CHESS);
        Arrays.fill(board.squares,0);
        board.repetitions.clear();
        board.rights=0;
        history.clear();
        if(board.kind==Kind.CHESS){board.squares[4]=6;board.squares[60]=-6;}
        switch(demo){
            case PAWN -> {
                board.squares[12]=1;board.squares[11]=1;
                board.squares[21]=-1;board.squares[51]=-1;
                selected=12;
            }
            case KNIGHT -> {
                board.squares[28]=2;board.squares[36]=1;board.squares[43]=-4;
                board.squares[49]=-1;selected=28;
            }
            case CASTLE -> {
                board.rights=3;board.squares[0]=4;board.squares[7]=4;
                board.squares[48]=-1;board.squares[55]=-1;selected=4;
            }
            case JUMP -> {
                board.squares[17]=1;board.squares[26]=-1;board.squares[44]=-1;
                board.squares[56]=-1;selected=17;
            }
            case CROWN -> {
                board.squares[49]=1;board.squares[55]=-1;selected=49;
            }
        }
        cursor=selected;
        moves=board.legal();
    }
    void undo(){
        if(history.isEmpty())return;
        selected=cursor=board.lastFrom;
        board=history.removeLast();
        moves=board.legal();
    }
    private boolean target(int q){
        for(var move:moves)if(move.from()==selected && move.to()==q)return true;
        return false;
    }
    private int locate(int x,int y){
        if(x<left || x>=left+cell*8 || y<top || y>=top+cell*8)return -1;
        return (7-(y-top)/cell)*8+(x-left)/cell;
    }
    boolean click(int x,int y){
        int q=locate(x,y);
        if(q<0)return false;
        keyboard=false;
        pick(q);
        return true;
    }
    private void pick(int q){
        cursor=q;
        for(Move m:moves)if(m.from()==selected && m.to()==q && (m.promote()==0 || m.promote()==5)){
            if(history.size()==64)history.removeFirst();
            history.addLast(board.copy());
            board.move(m);
            moves=board.legal();
            selected=board.chain;
            return;
        }
        for(Move m:moves)if(m.from()==q){selected=q;return;}
    }
    boolean press(int key){
        switch(key){
            case KEY_UP -> cursor=(cursor+8)%64;
            case KEY_DOWN -> cursor=(cursor+56)%64;
            case KEY_LEFT -> cursor=cursor/8*8+(cursor+7)%8;
            case KEY_RIGHT -> cursor=cursor/8*8+(cursor+1)%8;
            case KEY_SPACE,KEY_RETURN -> pick(cursor);
            case KEY_R -> reset();
            case KEY_U -> undo();
            default -> {return false;}
        }
        keyboard=true;
        return true;
    }
    void resize(int x,int y,int w,int h) {
        cell=Math.min((h-11)/8,(w-119)/8);
        top=y+(h-cell*8)/2-3;
        left=x+(w-cell*8-117)/2;
        side=left+cell*8+65;
        mid=y+h/2;
    }
    private String piece(int q){
        if(q<0)return "Choose a piece";
        int v=Math.abs(board.squares[q]);
        if(v==0 || board.kind==Kind.CHESS)return PIECES[v];
        return v==2?"King":"Checker";
    }
    private static String square(int q){return ""+(char)('a'+q%8)+(1+q/8);}
    private String status(){
        if(!board.result.isEmpty())return board.result;
        return board.chain>=0?"Jump again":board.turn==1?"White to move":"Black to move";
    }
    String narration(){
        var s=new StringBuilder(status()).append(". ").append(square(cursor)).append(" ").append(piece(cursor));
        if(selected>=0){
            s.append(". ").append(piece(selected)).append(" on ").append(square(selected)).append(" can move to");
            for(Move m:moves)if(m.from()==selected && (m.promote()==0 || m.promote()==5))s.append(" ").append(square(m.to()));
        }
        return s.toString();
    }
    void draw(GuiGraphicsExtractor g,Font font,int mx,int my){
        int at=locate(mx,my);
        g.fill(left-2,top-2,left+8*cell+2,top+8*cell+2,0xff15202b);
        for(int q=0;q<64;q++){
            int col=q%8,row=7-q/8;
            int l=left+col*cell,t=top+row*cell;
            boolean light=(col+row)%2==(board.kind==Kind.CHESS?0:1);
            g.fill(l,t,l+cell,t+cell,light?0xffd9bc89:0xff805b45);
            if(q==board.lastFrom || q==board.lastTo)g.fill(l,t,l+cell,t+cell,0x8032c7b9);
            if(q==selected)g.fill(l,t,l+cell,t+cell,0xffeda43d);
            if(board.squares[q]!=0)BoardGameScreen.drawPiece(g,l,t,cell,board.squares[q],board.kind==Kind.CHECKERS);
            if(target(q)){
                if(board.squares[q]!=0){
                    g.outline(l,t,cell,cell,0xff7fffff);
                    g.outline(l+1,t+1,cell-2,cell-2,0xff1a6256);
                } else {
                    int u=l+cell/2,v=t+cell/2,r=Math.max(2,cell/6);
                    g.fill(u-r-1,v-r-1,u+r+1,v+r+1,0xff22434b);
                    g.fill(u-r,v-r,u+r,v+r,0xff68f8e3);
                }
            }
            if(q==at || keyboard && q==cursor)g.outline(l,t,cell,cell,0xffffffff);
            if(row==7)g.text(font,""+(char)('a'+col),l+cell/2-2,t+cell+1,0xffa3b7d1,false);
            if(col==0)g.text(font,""+(8-row),l-9,t+cell/2-4,0xffa3b7d1,false);
        }
        text(g,font,"Practice",mid-47,0xfffada8d);
        text(g,font,status(),mid-33,0xfff7f7fc);
        g.fill(side-48,mid-20,side+48,mid-19,0xff58748d);
        if(!board.result.isEmpty()) text(g,font,"Reset to play again",mid,0xffdbecff);
        else if(selected<0)text(g,font,"Choose a piece",mid-2,0xffdbecff);
        else {
            int p=board.squares[selected];
            BoardGameScreen.drawPiece(g,side-14,mid-18,28,p,board.kind==Kind.CHECKERS);
            text(g,font,piece(selected)+"  "+square(selected),mid+11,0xffffd080);
        }
        text(g,font,"Blue marks a move",mid+28,0xff8eeced);
        text(g,font,"Arrows + Enter",mid+40,0xffb9cde0);
    }
    private void text(GuiGraphicsExtractor g,Font f,String s,int y,int color){
        s=BookArt.fit(f,s,111);
        g.text(f,s,side-f.width(s)/2,y,color,true);
    }
}
