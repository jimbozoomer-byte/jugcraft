package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ProcessFactoryScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.LiquifierScreen;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluids;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.*;

public final class JuganismProcessReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(5, 80, 8);

    private static SlurryEntity place(ServerLevel level, SlurryBlock root, int offset) {
        var machine = factory(root, 4);
        var pos = RIG.east(offset);
        var state = machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlockAndUpdate(pos, state);
        var unit = (SlurryEntity)level.getBlockEntity(pos);
        unit.energy().setAmount(machine.baseCapacity());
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
            server.runCommand("fill 4 80 6 10 80 6 minecraft:grass_block");
            server.runCommand("fill 4 81 6 10 81 6 minecraft:cornflower");
            server.runCommand("tp @p 9.2 80 12.55 160 13");
            context.waitTicks(14);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var level = s.overworld();
                var dissolver = place(level, Juganism.dissolution, 0);
                insert(dissolver.gauge(0), gas("sulfuric_acid_vapor"), 90_000);
                dissolver.setItem(2, new ItemStack(Items.IRON_ORE, 45));
                var washer = place(level, Juganism.washer, 1);
                insert(washer.gauge(0), gas("dirty_iron_slurry"), 90_000);
                insert(washer.gauge(2), FluidVariant.of(Fluids.WATER), 90_000);
                var crystals = place(level, Juganism.crystallizer, 2);
                insert(crystals.gauge(0), gas("clean_iron_slurry"), 70_000);
                var paint = place(level, Juganism.paintingMachine, 3);
                insert(paint.gauge(0), gas("pigment_black"), 75_000);
                for (int i = 0; i < 9; i++) {
                    paint.setItem(2 + 2 * i, new ItemStack(Items.WOOL.white(), 8));
                    paint.setItem(3 + 2 * i, new ItemStack(Items.WOOL.black()));
                }
                place(level, Juganism.reactionChamber, 4);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(32);
            context.takeScreenshot("process_line");
            for (int offset = 0; offset < 5; offset++) {
                int index = offset;
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (SlurryEntity)s.overworld().getBlockEntity(RIG.east(index))));
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof ProcessFactoryScreen screen)) throw new AssertionError("Missing menu");
                    var menu = screen.getMenu();
                    int rate = new int[]{3600, 1800, 3600, 900, 0}[index];
                    if (index < 4 && (menu.running() != 9 || menu.amount(0) < 65_536) || menu.draw() != rate)
                        throw new AssertionError(index + " lanes " + menu.running() + " JE " + menu.draw() + " mB " + menu.amount(0));
                });
                context.takeScreenshot(new String[]{"acid_split", "slurry_wash", "crystals", "paint", "reactor"}[offset]);
                if (index == 0) {
                    context.clickScreenButton("Split on");
                    context.waitTicks(5);
                    context.runOnClient(mc -> {
                        if (((ProcessFactoryScreen)mc.gui.screen()).getMenu().autoSort()) throw new AssertionError("Split toggle");
                    });
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(4);
            }
            server.runCommand("fill 4 80 8 10 81 8 minecraft:air");
            server.runCommand("tp @p 9.2 80 12.55 157 7");
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 5; i++) {
                    if (i == 2) continue;
                    var column = JuganismColumnGameTests.place(player, RIG.east(i),
                            Juganism.CENTRIFUGES.get(i < 2 ? i + 1 : i));
                    column.energy().setAmount(300_000);
                    JuganismColumnGameTests.feed(column, "uranium_hexafluoride", 90_000);
                }
                var machine = Juganism.LIQUIFIERS.getLast();
                var pos = RIG.east(2);
                level.setBlockAndUpdate(pos, machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                var blender = (LiquifierEntity)level.getBlockEntity(pos);
                blender.energy().setAmount(360_000);
                var foods = new net.minecraft.world.item.Item[]{Items.BREAD, Items.CARROT, Items.MUSHROOM_STEW,
                        Items.APPLE, Items.HONEY_BOTTLE, Items.POTATO, Items.MELON_SLICE, Items.COOKED_BEEF, Items.COOKIE};
                for (int i = 0; i < 9; i++) blender.setItem(machine.input(i), new ItemStack(foods[i]));
            });
            context.waitTicks(24);
            context.takeScreenshot("centrifuge_line");
            for (int index : new int[]{2, 4}) {
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (FluidWorkshopEntity)s.overworld().getBlockEntity(RIG.east(index))));
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    if (index == 2) {
                        var menu = ((LiquifierScreen)mc.gui.screen()).getMenu();
                        if (menu.running() != 9 || menu.progress(8) == 0 || !menu.autoSort())
                            throw new AssertionError("Food lanes " + menu.running());
                    } else {
                        var menu = ((GasProcessScreen)mc.gui.screen()).getMenu();
                        if (menu.amount(0) <= 65_535 || menu.amount(0) + menu.amount(1) != 90_000 || menu.cycles() != 9)
                            throw new AssertionError("Centrifuge " + menu.amount(0) + " / " + menu.amount(1));
                    }
                });
                context.takeScreenshot(index == 2 ? "food_factory" : "centrifuge");
                if (index == 2) {
                    context.clickScreenButton("Split on");
                    context.waitTicks(5);
                    context.runOnClient(mc -> {
                        if (((LiquifierScreen)mc.gui.screen()).getMenu().autoSort()) throw new AssertionError("Food toggle");
                    });
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(4);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
