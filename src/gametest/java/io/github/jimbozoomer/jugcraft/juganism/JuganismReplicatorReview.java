package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

public final class JuganismReplicatorReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        var at = new BlockPos(5, 81, 8);
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 4 24 87 4 minecraft:stone_bricks");
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 4 79 7 10 79 9 minecraft:smooth_stone");
            server.runCommand("tp @p 8.85 81.25 12.6 154 21");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var level = s.overworld();
                var gas = FluidVariant.of(PetroFluids.UU_MATTER.fluid());
                for (int i = 0; i < 4; i++) {
                    var block = switch (i) {
                        case 0 -> Station.REPLICATOR.block;
                        case 1 -> Station.REPLICATOR.tier(4);
                        case 2 -> Juganism.fluidReplicator;
                        default -> Juganism.chemicalReplicator;
                    };
                    var pos = at.east(i);
                    level.setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
                    level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                    if (level.getBlockEntity(pos) instanceof WorkshopEntity cell) {
                        cell.energy().setAmount(cell.energy().getCapacity());
                        cell.setItem(2, item("uu_matter").copyWithCount(5));
                        int lane = 0;
                        for (var sample : new net.minecraft.world.item.Item[]{Items.IRON_INGOT, Items.GOLD_INGOT, Items.OAK_LOG,
                                Items.SPRUCE_PLANKS, Items.COPPER_INGOT, Items.STONE, Items.DIAMOND_ORE, Items.MANGROVE_LOG, Items.BIRCH_LOG}) {
                            cell.setItem(cell.inputSlot(lane), new ItemStack(sample));
                            if (i == 0 || ++lane == 9) break;
                        }
                        for (int k = 0; k < 212; k++) cell.tick(level, cell.getBlockState());
                    } else {
                        var cell = (SlurryEntity)level.getBlockEntity(pos);
                        cell.energy().setAmount(102_400_000);
                        insert(cell.gauge(0), gas, 6_000);
                        insert(cell.gauge(2), FluidVariant.of(i == 2 ? net.minecraft.world.level.material.Fluids.LAVA
                                : PetroFluids.GASES.get("antimatter").fluid()), 1_000);
                        for (int k = 0; k < 210; k++) cell.tick(level, cell.getBlockState());
                    }
                }
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(24);
            context.takeScreenshot("replication_line");
            for (int index = 0; index < 4; index++) {
                int i = index;
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (net.minecraft.world.MenuProvider)s.overworld().getBlockEntity(at.east(i))));
                context.waitTicks(9);
                context.runOnClient(mc -> {
                    if (i < 2) {
                        if (!(mc.gui.screen() instanceof WorkshopScreen screen) || screen.getMenu().status() != WorkshopEntity.Status.RUNNING
                                || screen.getMenu().stored(Infusion.UU) == 0 || screen.getMenu().energy() < 1_000_000)
                            throw new AssertionError("Replicator " + i);
                    } else if (!(mc.gui.screen() instanceof SlurryScreen screen)
                            || screen.getMenu().status() != SlurryEntity.Status.RUNNING || screen.getMenu().amount(2) != (i == 2 ? 1000 : 1))
                        throw new AssertionError("Sample gauge " + i);
                });
                context.takeScreenshot(new String[]{"replicator", "replicating_factory", "fluid_replicator", "chemical_replicator"}[i]);
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(5);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
