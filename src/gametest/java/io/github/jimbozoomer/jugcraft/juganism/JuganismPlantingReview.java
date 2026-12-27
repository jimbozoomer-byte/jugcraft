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
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.supply;

public final class JuganismPlantingReview implements FabricClientGameTest {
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
            server.runCommand("fill 4 80 6 10 80 6 minecraft:grass_block");
            server.runCommand("fill 4 81 6 10 81 6 minecraft:cornflower");
            server.runCommand("tp @p 9.15 80 12.3 155 10");
            context.waitTicks(14);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var level = s.overworld();
                var single = place(level, Station.PLANTER, 0, 0);
                single.setItem(0, new ItemStack(Items.WHEAT_SEEDS, 9));
                var factory = place(level, Station.PLANTER, 4, 2);
                var crops = new net.minecraft.world.item.Item[]{Items.CARROT, Items.BAMBOO, Items.WHEAT_SEEDS,
                        Items.CACTUS, Items.KELP, Items.GLOW_BERRIES, Items.OAK_SAPLING, Items.MELON_SEEDS, Items.POTATO};
                for (int i = 0; i < crops.length; i++) factory.setItem(factory.inputSlot(i), new ItemStack(crops[i], 3));
                supply(factory, 1890);
                var recycle = place(level, Station.RECYCLER, 0, 4);
                recycle.setItem(0, new ItemStack(Items.STONE, 32));
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(25);
            context.takeScreenshot("planting_line");
            for (int offset : new int[]{0, 2, 4}) {
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (WorkshopEntity)s.overworld().getBlockEntity(RIG.east(offset))));
                context.waitTicks(9);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof WorkshopScreen screen)) throw new AssertionError("Workshop");
                    var menu = screen.getMenu();
                    if (offset == 0 && menu.status() != WorkshopEntity.Status.NEED_CHARGE
                            || offset == 2 && (menu.stored(Infusion.NUTRIENT) != 1890 || menu.progress(8) <= 0)
                            || offset == 4 && menu.progress() <= 0) throw new AssertionError("Progress " + menu.status());
                });
                context.takeScreenshot(offset == 0 ? "planting_empty" : offset == 2 ? "planting_factory" : "recycling");
                if (offset == 0) {
                    server.runOnServer(s -> supply((WorkshopEntity)s.overworld().getBlockEntity(RIG), 200));
                    context.waitTicks(20);
                    context.takeScreenshot("planting_active");
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(4);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
