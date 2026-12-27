package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static io.github.jimbozoomer.jugcraft.space.WillowPost.*;
import static io.github.jimbozoomer.jugcraft.space.PostFixture.*;

public final class MarsPostGameTests {
    @GameTest public void alongArrowOnly(GameTestHelper h){
        var w=h.getLevel();
        var at=h.absolutePos(BlockPos.ZERO).atY(235);
        var next=at.east(48);
        var arrow=SKY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
        try{
            for(int i=0;i<=49;i+=8)w.getChunkAt(at.east(i));
            w.setBlockAndUpdate(at,arrow);
            w.setBlockAndUpdate(at.west(),arrow);
            w.setBlockAndUpdate(at.east(2),POST.defaultBlockState());
            w.setBlockAndUpdate(next.east(),arrow);
            var start=locker(w,at);
            check(PostBoat.find(w,start)==null,"Ignore the wrong direction, boat dock and 49th block");
            w.setBlockAndUpdate(next,arrow.rotate(Rotation.CLOCKWISE_180));
            check(PostBoat.find(w,start).end()==locker(w,next),"48 blocks inclusive");
            check(PostBoat.find(w,locker(w,next)).end()==start,"Opposed arrows work both ways");
            w.setBlockAndUpdate(at.east(8).above(),Blocks.GLASS.defaultBlockState());
            check(PostBoat.find(w,start)==null,"No flight through a window");
            w.removeBlock(at.east(8).above(),false);
            w.setBlockAndUpdate(at.east(6),arrow);
            locker(w,at.east(6)).stack=fruit();
            check(PostBoat.find(w,start).end()==locker(w,at.east(6)),"Never silently skip a full box");
            check(Martian.stock(false).stream().anyMatch(o->o.getResult().is(SKY.asItem())
                    && o.getResult().getCount()==2),"Trade includes a pair");
            locker(w,at.east(6)).stack=net.minecraft.world.item.ItemStack.EMPTY;
        }finally{
            for(var q:java.util.List.of(at,at.west(),at.east(2),next,next.east(),at.east(6),at.east(8).above()))w.removeBlock(q,false);
        }
        h.succeed();
    }
}
