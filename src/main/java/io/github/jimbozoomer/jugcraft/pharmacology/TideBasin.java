package io.github.jimbozoomer.jugcraft.pharmacology;

import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** The tide is a reading of the Overworld clock. Never change water or wake sleeping chunks. */
public final class TideBasin {
    private TideBasin() {}
    public static final List<String> GUIDES=List.of("ray","whale","jelly","nautilus","horse","turtle");
    public static final List<Block> BEDS=List.of(Blocks.SAND,Blocks.DRIED_KELP_BLOCK,Blocks.AMETHYST_BLOCK,
            Blocks.PRISMARINE,Blocks.CLAY,Blocks.MOSS_BLOCK);
    public static final int CROWN=6, NO_WATER=-1, NO_BED=-2, PARTIAL=-3;
    public static Block basin;
    public static Block prize(int n) {
        return DreamWorkshop.blocks.get(n==CROWN?"tide_crown":GUIDES.get(n)+"_mosaic");
    }
    static void register() {
        basin=DreamWorkshop.block("tide_basin",Blocks.PRISMARINE,6,
                p->new DreamWorkshop.Station(p,new double[]{1,0,1,15,9,15},ReverieScene.TIDE,-1));
        for (int i=0;i<=CROWN;i++) {
            int plate=i;
            DreamWorkshop.block(i==CROWN?"tide_crown":GUIDES.get(i)+"_mosaic",Blocks.PRISMARINE,i==CROWN?13:0,
                    p->new DreamWorkshop.Station(p,plate==CROWN?new double[]{2,0,2,14,14,14}:new double[]{0,0,0,16,16,16},
                            ReverieScene.TIDE,plate));
        }
    }
    public static boolean open(long time) {
        int clock=Math.floorMod(time,12000);
        return clock>=4000 && clock<8000;
    }
    public static String remaining(long time) {
        int clock=Math.floorMod(time,12000);
        int ticks=(clock<4000?4000:clock<8000?8000:16000)-clock;
        int seconds=(ticks+19)/20;
        return String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
    }
    private static int tile(Level level,BlockPos pos) {
        if (!level.hasChunkAt(pos)) return -1;
        Block block=level.getBlockState(pos).getBlock();
        for (int n=0;n<CROWN;n++) if (block==prize(n)) return n;
        return -1;
    }
    public static int read(Level level,BlockPos origin,Direction front) {
        var at=origin.relative(front.getOpposite());
        if (!level.hasChunkAt(at)) return NO_WATER;
        if (level.getFluidState(at).isSourceOfType(Fluids.WATER)) {
            int n=BEDS.indexOf(level.getBlockState(origin.below()).getBlock());
            return n<0?NO_BED:n;
        }
        if (tile(level,at)<0) return NO_WATER;
        // Six-cell windows must contain the tile behind the bowl. Permit a longer frieze
        // and repeated tiles outside the matching window. No search along unrelated walls.
        var right=front.getCounterClockWise();
        int[] row=new int[2*CROWN-1];
        for (int i=0;i<row.length;i++) row[i]=tile(level,at.relative(right,i-CROWN+1));
        for (int first=0;first<CROWN;first++) {
            int mask=0;
            for (int i=first;i<first+CROWN;i++) if (row[i]>=0) mask|=1<<row[i];
            if (mask==(1<<CROWN)-1) return CROWN;
        }
        return PARTIAL;
    }
}
