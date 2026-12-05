package io.github.jimbozoomer.jugcraft.pharmacology;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Three base-three digits in viewing order. The numbers also index the permanent folio marks. */
public final class ShadowTheatre {
    private ShadowTheatre() {}
    public static final List<String> CAST=List.of("fox","hare","heron","moth","whale","house","comet","fern","key");
    public static final int PLAYS=27;
    public static Block stage;

    public static int actor(int play,int slot) {
        return 3*slot+play/(slot==0?9:slot==1?3:1)%3;
    }
    public static String role(int play,int slot) {
        return CAST.get(actor(play,slot));
    }
    public static Block puppet(int n) { return DreamWorkshop.blocks.get(CAST.get(n)+"_puppet"); }
    private static String lamp(int n) { return role(n,0)+"_"+role(n,1)+"_"+role(n,2)+"_silk"; }
    public static Block lantern(int n) { return DreamWorkshop.blocks.get(lamp(n)); }

    private static final class Puppet extends FacingDecorationBlock {
        Puppet(Properties p) {
            super(p,new double[][]{{4,0,5,12,2,11},{7,2,7,9,5,9},{2,4,7,14,15,9}});
        }
    }

    static void register() {
        stage=DreamWorkshop.block("shadow_theatre",Blocks.SPRUCE_PLANKS,8,
                p->new DreamWorkshop.Station(p,new double[]{0,0,2,16,15,14},ReverieScene.THEATRE,-1));
        for (var name:CAST) DreamWorkshop.block(name+"_puppet",Blocks.SPRUCE_PLANKS,0,
                Puppet::new);
        for (int i=0;i<PLAYS;i++) {
            int play=i;
            DreamWorkshop.block(lamp(i),Blocks.SPRUCE_PLANKS,14,
                    p->new DreamWorkshop.Station(p,new double[]{2,0,2,14,14,14},ReverieScene.THEATRE,play));
        }
    }

    public static int read(Level level,BlockPos origin,Direction front) {
        int play=0;
        for (int slot=0;slot<3;slot++) {
            BlockPos pos=origin.relative(front.getOpposite()).relative(front.getCounterClockWise(),slot-1);
            if (!level.hasChunkAt(pos)) return -1;
            var state=level.getBlockState(pos);
            int digit=0;
            while (digit<3 && !state.is(puppet(slot*3+digit))) digit++;
            if (digit==3) return -1;
            play=3*play+digit;
        }
        return play;
    }
}
