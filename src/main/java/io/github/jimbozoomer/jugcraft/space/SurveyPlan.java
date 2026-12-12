package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.Mars.STEP;

/** Immutable after construction. A plan owns columns only inside its level terrace. */
abstract class SurveyPlan {
    private final Map<Long,TreeMap<Integer,BlockState>> columns=new HashMap<>();
    private static long key(int x,int z){return ((long)x<<32) | (z&0xffffffffL);}
    TreeMap<Integer,BlockState> column(int x,int z){return columns.get(key(x,z));}

    abstract double weight(int x,int z);
    void put(int x,int y,int z,BlockState state){
        if(weight(x,z)!=1)throw new IllegalArgumentException("Plan outside terrace "+x+","+z);
        columns.computeIfAbsent(key(x,z),k->new TreeMap<>()).put(y,state);
    }
    void put(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
    void fill(int x,int y,int z,int u,int v,int w,Block b){
        for(int i=x;i<=u;i++)for(int k=z;k<=w;k++)for(int j=y;j<=v;j++)put(i,j,k,b);
    }
    void stair(int x,int y,int z,Direction d){put(x,y,z,STEP.defaultBlockState().setValue(StairBlock.FACING,d));}
}
