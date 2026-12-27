package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;
import static io.github.jimbozoomer.jugcraft.juganism.ModificationMenu.*;

public final class JuganismToolAreaGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static ModificationStation.Bench station(GameTestHelper h, ServerPlayer player) {
        var pos = h.absolutePos(new BlockPos(5, 2, 5));
        h.getLevel().setBlockAndUpdate(pos, Juganism.modificationStation.defaultBlockState());
        player.snapTo(Vec3.atBottomCenterOf(pos.above()));
        return (ModificationStation.Bench)h.getLevel().getBlockEntity(pos);
    }

    private static ItemStack equipped(GameTestHelper h, int count) {
        var tool = new ItemStack(MekaEquipment.tool);
        for (int i = 0; i < count; i++) {
            h.assertTrue(BLASTING.change(h.getLevel(), tool, true) && FARMING.change(h.getLevel(), tool, true),
                    "Fit both units");
        }
        Chargeable.charge(tool, 2_000);
        return tool;
    }

    @GameTest(structure = ROOM)
    public void storedAreasAreIndependentAndFree(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var bench = station(h, player);
        var menu = (ModificationMenu)bench.createMenu(1, player.getInventory());
        bench.setItem(0, equipped(h, 4));
        bench.setItem(1, new ItemStack(SILK.item()));
        h.assertTrue(BLASTING.area(menu.equipment()).equals("9x9") && FARMING.radius(menu.equipment()) == 4,
                "Old tools without settings must use the full fitted tier");
        h.assertTrue(menu.clickMenuButton(player, BLAST_AREA) && menu.clickMenuButton(player, FARM_AREA)
                && menu.clickMenuButton(player, FARM_AREA) && menu.clickMenuButton(player, FARM_AREA),
                "Set Blast Off and Farm 5x5 without power");
        var reg = h.getLevel().registryAccess();
        var saved = bench.saveWithoutMetadata(reg);
        bench.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        var tool = menu.equipment();
        h.assertTrue(BLASTING.radius(tool) == 0 && FARMING.radius(tool) == 2 && BLASTING.count(tool) == 4
                && FARMING.count(tool) == 4 && Chargeable.energy(tool) == 2_000 && menu.unit().is(SILK.item())
                && !menu.busy() && menu.energy() == 0, "Keep both sizes, modules, charge and loose unit on load");
        for (int i = 1; i <= 4; i++) h.assertTrue(menu.clickMenuButton(player, BLAST_AREA)
                && BLASTING.radius(menu.equipment()) == i && FARMING.radius(menu.equipment()) == 2,
                "Re-enable one blast tier at a time without changing farming");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void stationGuardsAndTierChanges(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var bench = station(h, player);
        var menu = (ModificationMenu)bench.createMenu(1, player.getInventory());
        bench.setItem(0, new ItemStack(MekaEquipment.helmet));
        h.assertTrue(!menu.clickMenuButton(player, BLAST_AREA), "Reject a different gear type");
        bench.setItem(0, new ItemStack(MekaEquipment.tool));
        h.assertTrue(!menu.clickMenuButton(player, FARM_AREA), "Reject a missing unit");
        bench.setItem(0, equipped(h, 3));
        menu.setCarried(new ItemStack(Items.STICK));
        h.assertTrue(!menu.clickMenuButton(player, BLAST_AREA), "No accidental changes while carrying a stack");
        menu.setCarried(ItemStack.EMPTY);
        for (int i = 0; i < 3; i++) h.assertTrue(menu.clickMenuButton(player, BLAST_AREA), "Choose 5x5");
        h.assertTrue(menu.clickMenuButton(player, FARM_AREA), "Turn off Farming");
        bench.energy().setAmount(40_000);
        for (int left = 2; left >= 0; left--) {
            h.assertTrue(menu.clickMenuButton(player, action(BLASTING, false))
                    && !menu.clickMenuButton(player, FARM_AREA), "Reject changes during unit recovery");
            for (int tick = 0; tick < ModificationStation.DURATION; tick++) bench.advance(h.getLevel());
            h.assertTrue(BLASTING.radius(menu.equipment()) == left && BLASTING.count(menu.equipment()) == left
                    && FARMING.radius(menu.equipment()) == 0, "Clamp selected area to recovered tier");
        }
        h.assertTrue(!menu.clickMenuButton(player, BLAST_AREA) && menu.unit().getCount() == 3,
                "No control remains after the last recovery");
        h.assertTrue(menu.clickMenuButton(player, action(BLASTING, true)), "Refit one unit");
        for (int tick = 0; tick < ModificationStation.DURATION; tick++) bench.advance(h.getLevel());
        h.assertTrue(BLASTING.radius(menu.equipment()) == 1 && FARMING.radius(menu.equipment()) == 0
                && menu.energy() == 24_000 && menu.unit().getCount() == 2, "Only real jobs charge the station");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void restrictedAreaAndOffLimitActualWork(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var tool = equipped(h, 3);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        var center = h.absolutePos(new BlockPos(5, 3, 5));
        player.snapTo(center.getX()+.5, center.getY()-1, center.getZ()-2.5, 0, 0);
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++)
            world.setBlockAndUpdate(center.offset(x, y, 0), Blocks.STONE.defaultBlockState());
        BLASTING.cycleArea(tool);
        h.assertTrue(player.gameMode.destroyBlock(center) && world.getBlockState(center.east()).is(Blocks.STONE)
                && Chargeable.energy(tool) == 1960, "Blast Off must still mine the targeted block");
        world.setBlockAndUpdate(center, Blocks.STONE.defaultBlockState());
        BLASTING.cycleArea(tool);
        h.assertTrue(player.gameMode.destroyBlock(center) && world.isEmptyBlock(center.west().above())
                && world.getBlockState(center.east(2)).is(Blocks.STONE) && Chargeable.energy(tool) == 1600,
                "Charge only for nine blocks in the selected 3x3");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            world.setBlockAndUpdate(center.offset(x, 1, z), Blocks.AIR.defaultBlockState());
            world.setBlockAndUpdate(center.offset(x, 0, z), Blocks.DIRT.defaultBlockState());
        }
        player.snapTo(center.getX()+.5, center.getY()+1, center.getZ()-1.5, 0, 0);
        var use = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(center), Direction.UP, center, false));
        FARMING.cycleArea(tool);
        h.assertTrue(tool.useOn(use) == InteractionResult.PASS && world.getBlockState(center).is(Blocks.DIRT)
                && Chargeable.energy(tool) == 1600, "Farm Off must leave soil untouched");
        FARMING.cycleArea(tool);
        tool.useOn(use);
        h.assertTrue(world.getBlockState(center.east().north()).is(Blocks.FARMLAND)
                && world.getBlockState(center.east(2)).is(Blocks.DIRT) && Chargeable.energy(tool) == 1510,
                "Till only the selected 3x3, paying 10 JE for each block");
        h.succeed();
    }
}
