package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.CrafterScreen;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismCrafterReview implements FabricClientGameTest {
    private static final BlockPos ARRAY = new BlockPos(8, 81, 8);

    private static final BlockPos UNIT = ARRAY.east();
    private static void click(ClientGameTestContext context, int x, int y) {
        context.runOnClient(mc -> {
            var screen = (CrafterScreen)mc.gui.screen();
            screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent((screen.width - 292) / 2 + x,
                    (screen.height - 230) / 2 + y, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
        });
        context.waitTicks(4);
    }

    private static void type(ClientGameTestContext context, int x, int y, String value) {
        click(context, x, y);
        context.runOnClient(mc -> {
            if (!(mc.gui.screen().getFocused() instanceof EditBox field)) throw new AssertionError("No edit focus " + mc.gui.screen().getFocused() + " " + mc.gui.screen().width + "x" + mc.gui.screen().height);
            field.setValue(value);
        });
        context.waitTicks(8);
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
            server.runCommand("fill -2 79 3 18 79 18 minecraft:stone_bricks");
            server.runCommand("fill -2 80 7 18 86 7 minecraft:polished_andesite");
            server.runCommand("fill -2 83 7 18 83 7 minecraft:cut_copper");
            server.runCommand("fill 5 80 8 13 80 8 minecraft:polished_deepslate");
            server.runCommand("tp @p 10 80 13.5 180 2");
            context.waitTicks(15);
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                level.setBlockAndUpdate(ARRAY, Juganism.QIO.get(Kind.ARRAY).defaultBlockState().setValue(FACING, Direction.SOUTH));
                var rack = (QioEntity)level.getBlockEntity(ARRAY);
                if (!rack.assign(player)) throw new AssertionError("QIO owner");
                rack.tune(3);
                if (!rack.install(0, JuganismQioGameTests.drive("base"))) throw new AssertionError("QIO drive");
                var store = QioStorage.get(level).open(rack.channel());
                store.insert(ItemVariant.of(Items.OAK_LOG), 200);
                store.insert(ItemVariant.of(Items.STICK), 2);
                level.setBlockAndUpdate(UNIT, Juganism.crafter.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                var machine = (CrafterEntity)level.getBlockEntity(UNIT);
                if (!machine.assign(player)) throw new AssertionError("Crafter owner");
                player.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(UNIT.south(2).below()));
                machine.equipment.setItem(1, new ItemStack(Juganism.energyUpgrade, 4));
                machine.energy.setAmount(25_000_000);
                player.openMenu(machine);
            });
            context.waitTicks(12);
            context.takeScreenshot("crafter_link");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(5);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var level = s.overworld();
                var machine = (CrafterEntity)level.getBlockEntity(UNIT);
                var dashboard = new ItemStack(Juganism.portableDashboard);
                dashboard.set(Juganism.qioFrequency, 3);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dashboard);
                var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(UNIT), Direction.SOUTH, UNIT, false);
                Juganism.crafter.useItemOn(dashboard, machine.getBlockState(), level, UNIT, player,
                        net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                if (machine.frequency != 3) throw new AssertionError("Link frequency");
                player.openMenu(machine);
            });
            context.waitTicks(130);
            context.runOnClient(mc -> {
                var menu = ((CrafterScreen)mc.gui.screen()).getMenu();
                if (menu.catalog().length < 400 || menu.frequency() != 3 || menu.energy() != 25_000_000)
                    throw new AssertionError("Server catalog and JE sync " + menu.catalog().length + " " + menu.frequency());
            });
            context.takeScreenshot("crafter_recipes");
            type(context, 29, 28, "diamond pickaxe");
            click(context, 16, 47);
            context.waitTicks(23);
            context.runOnClient(mc -> {
                var menu = (CrafterMenu)mc.player.containerMenu;
                var d = menu.details();
                if (d.previewState() != CrafterMenu.SHORT || d.deficits().size() != 1
                        || d.deficits().getFirst().item() != Items.DIAMOND || d.deficits().getFirst().amount() != 3)
                    throw new AssertionError("Diamond shortage " + d);
            });
            click(context, 185, 27);
            click(context, 180, 120);
            context.runOnClient(mc -> {
                if (mc.gui.screen().children().stream().noneMatch(c -> c instanceof net.minecraft.client.gui.components.Button b
                        && b.getMessage().getString().equals("Queue (0)"))) throw new AssertionError("Open missing list");
            });
            context.takeScreenshot("crafter_missing");
            type(context, 29, 28, "wooden pickaxe");
            click(context, 16, 47);
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var d = ((CrafterMenu)mc.player.containerMenu).details();
                if (d.previewState() != CrafterMenu.POSSIBLE || d.ticks() != 29)
                    throw new AssertionError("Preview from a log and two stored sticks " + d);
            });
            context.clickScreenButton("Craft");
            context.waitTicks(50);
            server.runOnServer(s -> {
                var level = s.overworld();
                var rack = (QioEntity)level.getBlockEntity(ARRAY);
                var view = QioStorage.get(level).open(rack.channel());
                if (view.amount(ItemVariant.of(Items.WOODEN_PICKAXE)) != 1
                        || view.amount(ItemVariant.of(Items.OAK_LOG)) != 199)
                    throw new AssertionError("Crafted one pick and used one log");
            });
            type(context, 30, 28, "pickaxe");
            type(context, 19, 122, "64");
            context.clickScreenButton("Craft");
            context.waitTicks(35);
            context.runOnClient(mc -> {
                var m = (CrafterMenu)mc.player.containerMenu;
                if (m.details().orders().size() != 2 || m.total() <= 0 || m.paid() == 0)
                    throw new AssertionError("Second job running");
            });
            context.takeScreenshot("crafter_jobs");
            context.clickScreenButton("Cancel");
            context.waitTicks(10);
            context.clickScreenButton("Clear done");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var m = (CrafterMenu)mc.player.containerMenu;
                if (!m.details().orders().isEmpty()) throw new AssertionError("Queue clear");
                mc.gui.screen().onClose();
            });
            server.runOnServer(s -> {
                var actor = s.getPlayerList().getPlayers().getFirst();
                var machine = (CrafterEntity)s.overworld().getBlockEntity(UNIT);
                if (!machine.enqueue(actor, Items.OAK_PLANKS, 512)) throw new AssertionError("Queue from owner");
            });
            server.runCommand("tp @p 11 80 11.1 142 6");
            context.waitTicks(20);
            context.takeScreenshot("crafter_active");
        }
    }
}
