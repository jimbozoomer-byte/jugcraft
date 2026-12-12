package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** A small stone choir suspended in the nave. The enormous machinery is local scenery. */
final class WorkshopRoom {
    private final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
    private void put(int x,int y,int z,Block block){
        blocks.put(Workshop.CENTER.offset(x,y,z),block.defaultBlockState());
    }
    private void candles(int x,int y,int z,int n){
        blocks.put(Workshop.CENTER.offset(x,y,z),Blocks.CANDLE.defaultBlockState().setValue(CANDLES,n).setValue(LIT,true));
    }
    private void prop(int x,int y,int z,String id,Direction face){
        blocks.put(Workshop.CENTER.offset(x,y,z),Clockwork.BLOCKS.get(id).defaultBlockState()
                .setValue(FacingDecorationBlock.FACING,face));
    }
    static Map<BlockPos,BlockState> plan(){
        var room=new WorkshopRoom();
        room.floor();
        return room.blocks;
    }
    private void floor(){
        for(int z=-5;z<=12;z++)for(int x=-8;x<=8;x++){
            int dx=Math.abs(x);
            double r=Math.hypot(x,z-1);
            if(r>7.3 && !(z>0&&dx<=3))continue;
            boolean rim=r>6.35&&(z<1||dx>=3);
            Block stone=rim?Blocks.POLISHED_BLACKSTONE:Blocks.DEEPSLATE_TILES;
            if(r<4.5||z>=5&&dx<=1)stone=Blocks.POLISHED_BLACKSTONE_BRICKS;
            put(x,0,z,stone);
            if(rim||dx==3&&z>=6)put(x,-1,z,Blocks.CHISELED_DEEPSLATE);
        }
        prop(0,1,10,"dial",Direction.NORTH);
        for(int i=-1;i<=1;i++){
            put(i,0,0,Blocks.CHISELED_POLISHED_BLACKSTONE);
            prop(i,1,0,Hours.KEYS.get(i+1),Direction.SOUTH);
        }
        for(int s:new int[]{-1,1}){
            candles(s*2,1,0,3);
            candles(s*2,1,-1,1);
            for(int z=7;z<=12;z+=3){
                put(s*3,1,z,Blocks.POLISHED_BLACKSTONE_BRICKS);
                candles(s*3,2,z,4);
            }
            for(int j=0;j<2;j++){
                int z=2-j*4;
                put(s*5,1,z,Blocks.CHISELED_POLISHED_BLACKSTONE);
                prop(s*5,2,z,Workshop.GIFTS.get((s+1)+j),s<0?Direction.EAST:Direction.WEST);
                candles(s*5,1,z+1,2);
                candles(s*5,1,z-1,4);
            }
            // Warm pools at the perimeter frame the darker paving and the little assembly keys.
            for(int j=0;j<3;j++){
                // Keep this row behind both rear exhibits and their flanking candles.
                put(s*(3+j),1,-4,Blocks.POLISHED_BLACKSTONE_BRICKS);
                candles(s*(3+j),2,-4,2+j);
            }
        }
    }
}
