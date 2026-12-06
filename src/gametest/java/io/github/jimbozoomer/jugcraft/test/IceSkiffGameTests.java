package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.snowmobile.IceSkiff;
import java.util.LinkedHashMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class IceSkiffGameTests {
    @GameTest public void racingClassesAndBrakes(GameTestHelper h) {
        var level = h.getLevel();
        var start = h.absolutePos(new BlockPos(2,18,2));
        var old = new LinkedHashMap<BlockPos,BlockState>();

        var hand = InteractionHand.MAIN_HAND;
        try {
            for (var cell : BlockPos.betweenClosed(start.offset(-2,0,-2),start.offset(2,0,4))) {
                old.put(cell.immutable(),level.getBlockState(cell));
                level.setBlock(cell,Blocks.PACKED_ICE.defaultBlockState(),2);
            }
            Vec3 pos = Vec3.atBottomCenterOf(start.above());
            for (var r : IceSkiff.Race.values()) {
                var player = h.makeMockServerPlayerInLevel();
                player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                player.snapTo(pos.x+2,pos.y,pos.z,0,0);
                player.setShiftKeyDown(false);
                player.setItemInHand(hand,new ItemStack(r.item()));
                var hit = new BlockHitResult(pos,Direction.UP,start,false);
                h.assertTrue(r.item().useOn(new UseOnContext(player,hand,hit)).consumesAction(),"Deploy "+r);
                h.assertTrue(player.getMainHandItem().isEmpty(),"Spend one boat");
                var boat = level.getEntitiesOfClass(IceSkiff.class,new AABB(start).inflate(2)).getFirst();
                h.assertTrue(boat.race()==r,"Correct livery");
                var boarded = boat.interact(player,hand,Vec3.ZERO);
                h.assertTrue(boat.hasPassenger(player),"Board "+r+" "+boarded);
                player.setLastClientInput(new Input(true,false,false,false,false,false,false));
                // Reuse the same short strip of packed ice while preserving the accumulated momentum.
                for (int tick=0;tick<110;tick++) {
                    boat.setPos(pos);
                    boat.tick();
                    h.assertTrue(boat.getDeltaMovement().horizontalDistance()*20 <= r.blocksPerSecond+.001,"Speed cap "+r);
                }
                h.assertTrue(boat.getDeltaMovement().z*20 > r.blocksPerSecond-.01,"Attain rated pace "+r);
                player.setLastClientInput(new Input(false,false,false,true,true,false,false));
                for (int tick=0;tick<15;tick++) { boat.setPos(pos); boat.tick(); }
                h.assertTrue(boat.getYRot()>5 && boat.getDeltaMovement().horizontalDistance()<.03,"Turn and brake "+r);
                player.stopRiding();
                boat.setPos(pos);
                player.setShiftKeyDown(true);
                boat.interact(player,hand,Vec3.ZERO);
                h.assertTrue(boat.isRemoved() && player.getInventory().contains(new ItemStack(r.item())),"Recover exact class "+r);
                player.snapTo(pos.x+5,pos.y,pos.z,0,0);
            }
        } finally {
            old.forEach((p,state)->level.setBlock(p,state,2));
        }
        h.succeed();
    }
}
