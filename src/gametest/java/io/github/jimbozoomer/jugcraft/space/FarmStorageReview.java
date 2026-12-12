package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.space.Creamery.*;
import static io.github.jimbozoomer.jugcraft.space.FieldPlates.*;
import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.check;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;

/** Run with -Dcanal.farm=true in the three closed copies used by
 * MarsBoundaryReview. No player tickets keep the lunar batch ticking. */
final class FarmStorageReview {
    private static final BlockPos BAG=new BlockPos(13002,168,13002);
    private static final BlockPos NEST=BAG.east(2);
    private static Creamery cloth(ServerLevel w){
        if(w.getBlockEntity(BAG) instanceof Creamery bag)return bag;
        throw new AssertionError("Lost the hanging cloth");
    }
    static void prepare(ServerLevel w){
        w.getChunkAt(BAG);
        w.setBlockAndUpdate(BAG.above(),Blocks.STONE.defaultBlockState());
        w.setBlockAndUpdate(BAG,CLOTH.defaultBlockState());
        var bag=cloth(w);
        bag.setItem(INPUT,new ItemStack(BUNDLE));
        for(int i=0;i<37;i++)bag.advance(w);
        w.setBlockAndUpdate(NEST.below(),LunarTimber.WILLOW.leaves.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true));
        w.setBlockAndUpdate(NEST,ROOST.defaultBlockState().setValue(SILK,1));
        check(bag.remaining()==23,"Partial batch");
        System.out.println("[farm] 23 seconds left and one cocoon");
    }
    static void inspect(ServerLevel w,boolean resume){
        w.getChunkAt(BAG);
        var bag=cloth(w);
        var nest=w.getBlockState(NEST);
        if(!resume){
            check(bag.remaining()==23 && bag.getItem(INPUT).is(BUNDLE.asItem())
                    && bag.getItem(OUT).isEmpty(),"Restart retained only the unfinished curds");
            check(w.getBlockState(BAG).getValue(VIEW)==2 && nest.getValue(SILK)==1,"Preserve both appearances");
            for(int i=0;i<23;i++)bag.advance(w);
            nest.randomTick(w,NEST,w.getRandom());
        }
        check(w.getBlockState(NEST).getValue(SILK)==2,"Second cocoon");
        check(w.getBlockState(BAG).getValue(VIEW)==3 && bag.getItem(INPUT).isEmpty()
                && bag.getItem(OUT).is(CLOUD.asItem()) && bag.getItem(OUT).getCount()==1,"One finished cheese");
        if(resume){
            check(bag.removeItem(OUT,1).is(CLOUD.asItem()) && bag.removeItem(OUT,1).isEmpty(),"Collect exactly once");
        }
        System.out.println("[farm] "+(resume?"reopened and collected once":"resumed both batches to completion"));
    }
}
