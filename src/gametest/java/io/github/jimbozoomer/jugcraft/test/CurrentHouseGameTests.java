package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.JugcraftConcordance;
import io.github.jimbozoomer.jugcraft.concordance.LeyPylonBlockEntity;
import io.github.jimbozoomer.jugcraft.concordance.PublicWorkshop;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CurrentHouseGameTests {
    @GameTest public void privatePublicAndAlreadyLit(GameTestHelper h) {
        var l=h.getLevel();
        var at=h.absolutePos(new BlockPos(2,1,2));
        var lamp=at.above();
        l.setBlockAndUpdate(at,JugcraftConcordance.LEY_PYLON.defaultBlockState());
        l.setBlockAndUpdate(lamp,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("works_lamp")).defaultBlockState());
        var p=(LeyPylonBlockEntity)l.getBlockEntity(at);
        var who=h.makeMockServerPlayerInLevel();
        who.setGameMode(GameType.SURVIVAL);
        who.setShiftKeyDown(true);
        Runnable use=()->l.getBlockState(lamp).useWithoutItem(l,who,new BlockHitResult(Vec3.atCenterOf(lamp),Direction.SOUTH,lamp,false));
        p.setLey(l,2);
        p.setOwner(UUID.randomUUID());
        use.run();
        h.assertTrue(p.ley()==2 && !l.getBlockState(lamp).getValue(BlockStateProperties.LIT),"Private charge spent");
        // Simulate a lamp broken a few ticks before its previous charge expired.
        l.scheduleTick(lamp,l.getBlockState(lamp).getBlock(),3);
        l.removeBlock(lamp,false);
        l.setBlockAndUpdate(lamp,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("works_lamp")).defaultBlockState());
        p.setOwner(who.getUUID());
        use.run();
        use.run();
        h.assertTrue(p.ley()==1 && l.getBlockState(lamp).getValue(BlockStateProperties.LIT),"Repeat use spent extra");
        h.assertTrue(l.getBlockTicks().hasScheduledTick(lamp,l.getBlockState(lamp).getBlock()),"No expiry scheduled");
        h.runAfterDelay(6,()->{
            h.assertTrue(l.getBlockState(lamp).getValue(BlockStateProperties.LIT),"An old timer spent the new charge");
            l.getBlockState(lamp).tick(l,lamp,l.getRandom());
            h.assertTrue(!l.getBlockState(lamp).getValue(BlockStateProperties.LIT),"Lamp stayed on");
            h.succeed();
        });
    }

    @GameTest(maxTicks=70) public void meterTracksRemovalAndFullCharge(GameTestHelper h) {
        var l=h.getLevel();
        var at=h.absolutePos(new BlockPos(2,1,2));
        var m=at.east();
        l.setBlockAndUpdate(at,JugcraftConcordance.LEY_PYLON.defaultBlockState());
        l.setBlockAndUpdate(m,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("works_meter")).defaultBlockState()
                .setValue(PublicWorkshop.Meter.FACING,Direction.EAST));
        ((LeyPylonBlockEntity)l.getBlockEntity(at)).setLey(l,LeyPylonBlockEntity.CAPACITY);
        h.runAfterDelay(23,()->{
            h.assertTrue(l.getBlockState(m).getAnalogOutputSignal(l,m,Direction.SOUTH)==15,"Full scale");
            l.removeBlock(at,false);
            h.runAfterDelay(23,()->{
                h.assertTrue(l.getBlockState(m).getAnalogOutputSignal(l,m,Direction.SOUTH)==0,"Stale reading");
                h.succeed();
            });
        });
    }
}
