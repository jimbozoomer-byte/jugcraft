package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

public final class JuganismMachiningReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(5, 80, 8);

    private static WorkshopEntity place(ServerLevel level, Station station, int tier, int offset) {
        var pos = RIG.east(offset);
        var machine = station.tier(tier);
        var state = machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlockAndUpdate(pos, state);
        machine.setPlacedBy(level, pos, state, null, new ItemStack(machine));
        var unit = (WorkshopEntity)level.getBlockEntity(pos);
        unit.energy().setAmount(20_000 * machine.lanes);
        return unit;
    }

    @Override public void runTest(ClientGameTestContext context) {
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
            server.runCommand("fill 4 80 6 10 80 6 minecraft:polished_andesite");
            server.runCommand("fill 4 81 6 10 81 6 minecraft:iron_bars");
            server.runCommand("tp @p 10.2 80 13.6 164 11");
            context.waitTicks(14);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var level = s.overworld();
                var lathe = place(level, Station.LATHE, 0, 0);
                lathe.setItem(0, item("steel_ingot").copyWithCount(8));
                var rolling = place(level, Station.ROLLING_MILL, 0, 1);
                rolling.setItem(0, new ItemStack(Items.COPPER_INGOT, 18));
                var stamper = place(level, Station.STAMPER, 0, 2);
                stamper.setItem(0, new ItemStack(Items.IRON_INGOT, 12));
                stamper.setItem(2, item("plate_die"));
                var press = place(level, Station.PRESSER, 0, 3);
                press.setItem(0, new ItemStack(Items.GLASS_PANE, 12));
                press.setItem(2, item("silver_ingot").copyWithCount(12));
                press.setItem(3, item("hdpe_sheet").copyWithCount(12));
                var factory = place(level, Station.PRESSER, 4, 5);
                factory.setItem(2, item("advanced_circuit").copyWithCount(25));
                factory.setItem(3, new ItemStack(Items.GOLD_INGOT, 36));
                for (int i = 0; i < 9; i++) factory.setItem(factory.inputSlot(i), item("microchip").copyWithCount(8));
                var plates = place(level, Station.STAMPER, 4, 6);
                plates.setItem(2, item("plate_die"));
                for (int i = 0; i < 9; i++) plates.setItem(plates.inputSlot(i), new ItemStack(
                        i % 2 == 0 ? Items.COPPER_INGOT : Items.IRON_INGOT, 4));
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(24);
            context.takeScreenshot("machining_line");
            for (int offset : new int[]{2, 3, 5, 6}) {
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (WorkshopEntity)s.overworld().getBlockEntity(RIG.east(offset))));
                context.waitTicks(9);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof WorkshopScreen screen)) throw new AssertionError("Workshop");
                    var menu = screen.getMenu();
                    if ((offset >= 5 ? menu.progress(8) : menu.progress()) <= 0 || menu.getSlot(2).getItem().isEmpty()
                            || (offset == 3 || offset == 5) && menu.getSlot(3).getItem().isEmpty())
                        throw new AssertionError("Progress " + offset + " " + menu.status());
                });
                context.takeScreenshot(switch (offset) {
                    case 2 -> "stamper";
                    case 3 -> "reflector";
                    case 5 -> "pressing_factory";
                    default -> "stamping_factory";
                });
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(4);
            }
            server.runCommand("setblock 7 81 8 jugcraft:author_doll[facing=south]");
            server.runCommand("setblock 8 81 8 jugcraft:modeler_doll[facing=south]");
            server.runCommand("tp @p 7.7 80 10.8 175 6");
            context.waitTicks(15);
            context.takeScreenshot("mm_dolls");
            server.runOnServer(s -> {
                var cell = place(s.overworld(), Station.COMPRESSOR, 0, 3);
                cell.setItem(0, item("uu_matter").copyWithCount(64));
                JuganismPlantingGameTests.insert(cell.inlet, net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        io.github.jimbozoomer.jugcraft.chemistry.PetroFluids.GASES.get("antimatter").fluid()), 200);
                s.getPlayerList().getPlayers().getFirst().openMenu(cell);
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof WorkshopScreen screen)
                        || screen.getMenu().material() != Infusion.ANTIMATTER || screen.getMenu().progress() <= 0)
                    throw new AssertionError("Compressor gas");
            });
            context.takeScreenshot("mm_compressor");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
