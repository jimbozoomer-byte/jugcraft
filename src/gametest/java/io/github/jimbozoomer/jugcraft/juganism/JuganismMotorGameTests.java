package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class JuganismMotorGameTests {
    @GameTest(structure = "jugcraft-test:arms_arena")
    public void mufflingIsRecoveredExactlyOnceAcrossTierInstallation(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(5, 3, 5));
        var hand = InteractionHand.MAIN_HAND;
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        player.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        player.getInventory().clearContent();
        var motor = (WorkshopMotor)Juganism.Station.CRUSHER.block;
        world.setBlockAndUpdate(pos, motor.defaultBlockState());
        var stack = new ItemStack(Juganism.mufflingUpgrade, 5);
        player.setItemInHand(hand, stack);
        for (int i = 0; i < 4; i++) {
            h.assertTrue(motor.useItemOn(stack, world.getBlockState(pos), world, pos, player, hand, hit).consumesAction()
                    && WorkshopMotor.volume(world.getBlockState(pos)) == (3 - i) / 4f, "Quieter by one step");
        }
        h.assertTrue(!motor.useItemOn(stack, world.getBlockState(pos), world, pos, player, hand, hit).consumesAction()
                && stack.getCount() == 1, "Fully muted machine rejects a fifth upgrade");
        var kit = new ItemStack(Juganism.INSTALLERS.getFirst());
        player.setItemInHand(hand, kit);
        h.assertTrue(kit.useOn(new UseOnContext(player, hand, hit)).consumesAction() && kit.isEmpty(), "Install factory");
        var factory = (WorkshopMotor)world.getBlockState(pos).getBlock();
        h.assertTrue(factory.loop == motor.loop && factory.tier == 1 && WorkshopMotor.volume(world.getBlockState(pos)) == 0,
                "Silent factory kept all four and uses the same event");
        player.setShiftKeyDown(true);
        factory.useWithoutItem(world.getBlockState(pos), world, pos, player, hit);
        h.assertTrue(player.getInventory().countItem(Juganism.mufflingUpgrade) == 1
                && WorkshopMotor.volume(world.getBlockState(pos)) == 0.25F, "Recover one upgrade");
        world.destroyBlock(pos, true);
        int dropped = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
                .map(ItemEntity::getItem).filter(item -> item.is(Juganism.mufflingUpgrade)).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(dropped == 3, "Breaking returns remaining upgrades once, got " + dropped);
        h.succeed();
    }
}
