package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.juganism.QioScreen;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismQioReview implements FabricClientGameTest {
    private static final BlockPos ARRAY = new BlockPos(8, 81, 8);

    private static void pressIcon(QioScreen screen, int index) {
        var icons = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getMessage().getString().isEmpty()).toList();
        if (icons.size() != 2) throw new AssertionError("Expected focus and direction icons");
        icons.get(index).onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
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
                for (var kind : Kind.values()) {
                    var pos = ARRAY.east(kind.ordinal());
                    if (kind == Kind.IMPORT || kind == Kind.EXPORT) level.setBlockAndUpdate(pos.north(), Blocks.BARREL.defaultBlockState());
                    var block = Juganism.QIO.get(kind);
                    level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(FACING, Direction.SOUTH));
                    var machine = (QioEntity)level.getBlockEntity(pos);
                    if (!machine.assign(player)) throw new AssertionError("No QIO owner");
                    if (kind == Kind.ARRAY) {
                        if (!machine.install(0, JuganismQioGameTests.drive("base"))) throw new AssertionError("Missing drive");
                        var store = QioStorage.get(level).open(machine.channel());
                        int n = 10;
                        for (var item : List.of(Items.AMETHYST_SHARD, Items.APPLE, Items.CARROT, Items.COAL, Items.COPPER_INGOT,
                                Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.IRON_INGOT, Items.LAPIS_LAZULI,
                                Items.OAK_LOG, Items.QUARTZ, Items.REDSTONE, Items.WHEAT, Items.STICK, Items.STONE,
                                Items.STONE_BRICKS, Items.BRICK, Items.ENDER_PEARL, Items.LEATHER, Items.RAW_IRON, Items.GRAVEL,
                                Items.BONE, Items.BLAZE_ROD, Items.MELON, Items.COBBLESTONE, Items.CHERRY_PLANKS)) {
                            store.insert(ItemVariant.of(item), n);
                            n += 19;
                        }
                        machine.install(1, JuganismQioGameTests.drive("base"));
                    } else if (kind != Kind.DASHBOARD) {
                        machine.copyFilter(Items.IRON_INGOT.getDefaultInstance());
                        machine.threshold(128);
                    }
                }
                var pos = ARRAY.west();
                level.setBlockAndUpdate(pos, Juganism.QIO.get(Kind.ARRAY).defaultBlockState().setValue(FACING, Direction.NORTH));
                var example = (QioEntity)level.getBlockEntity(pos);
                if (!example.assign(player)) throw new AssertionError("Example owner");
                example.tune(1);
                for (int slot : new int[]{0, 1, 2, 5, 7, 8, 10, 11}) example.install(slot, JuganismQioGameTests.drive("base"));
                QioStorage.get(level).open(example.channel()).insert(ItemVariant.of(Items.COPPER_INGOT), 56_000);
                player.getInventory().setItem(9, JuganismQioGameTests.drive("base"));
                player.getInventory().setItem(10, Items.GOLD_INGOT.getDefaultInstance().copyWithCount(32));
                player.getInventory().setItem(11, Items.IRON_INGOT.getDefaultInstance().copyWithCount(16));
            });
            context.waitTicks(35);
            context.runOnClient(mc -> { mc.gui.toastManager().clear(); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(4);
            context.takeScreenshot("qio_workshop");
            server.runCommand("tp @p 7.86 80 10.26 177 4");
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var example = (QioEntity)mc.level.getBlockEntity(ARRAY.west());
                if (example == null || (example.bayLights() & 7) != 4 || (example.bayLights() >>> 33) != 2)
                    throw new AssertionError("Expected full and empty drive indicators");
            });
            context.takeScreenshot("qio_bays");
            server.runCommand("tp @p 9.25 80 10.85 -158 1");
            context.waitTicks(9);
            context.takeScreenshot("qio_close");
            for (var kind : Kind.values()) {
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    var pos = ARRAY.east(kind.ordinal());
                    player.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.south(2).below()));
                    player.openMenu((QioEntity)s.overworld().getBlockEntity(pos));
                });
                context.waitTicks(14);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof QioScreen screen) || screen.getMenu().kind != kind)
                        throw new AssertionError("Missing QIO screen " + kind);
                    var menu = screen.getMenu();
                    if (menu.drives() < 2 || menu.used() != (kind == Kind.ARRAY || kind == Kind.DASHBOARD ? 6939 : 6907))
                        throw new AssertionError("QIO " + kind + " drives=" + menu.drives() + ", used=" + menu.used());
                    if (kind == Kind.ARRAY || kind == Kind.DASHBOARD) {
                        int index = menu.icons + (kind == Kind.ARRAY ? 0 : 1);
                        mc.gameMode.handleContainerInput(menu.containerId, index, 0, ContainerInput.QUICK_MOVE, mc.player);
                    }
                });
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    var menu = (QioMenu)mc.player.containerMenu;
                    if (menu.drives() != 3) throw new AssertionError("Insert drive from inventory");
                    if (kind == Kind.DASHBOARD && menu.pages() != 2) throw new AssertionError("Paginated catalog");
                });
                context.takeScreenshot("qio_" + kind.name().toLowerCase(java.util.Locale.ROOT));
                if (kind == Kind.DASHBOARD) {
                    context.clickScreenButton("Name");
                    context.waitTicks(8);
                    context.runOnClient(mc -> {
                        var screen = (QioScreen)mc.gui.screen();
                        var menu = screen.getMenu();
                        if (menu.sort() != QioMenu.Sort.COUNT || !menu.descending() || menu.amount(0) != 504)
                            throw new AssertionError("Most stored across both pages");
                        pressIcon(screen, 1);
                    });
                    context.waitTicks(8);
                    context.runOnClient(mc -> {
                        var screen = (QioScreen)mc.gui.screen();
                        if (screen.getMenu().descending() || screen.getMenu().amount(0) != 10)
                            throw new AssertionError("Least stored");
                        pressIcon(screen, 0);
                    });
                    context.runOnClient(mc -> ClientPlayNetworking.send(new QioMenu.Search(mc.player.containerMenu.containerId, "gold")));
                    context.waitTicks(10);
                    context.runOnClient(mc -> {
                        var menu = (QioMenu)mc.player.containerMenu;
                        if (!menu.getSlot(0).getItem().is(Items.GOLD_INGOT) || menu.amount(0) != 175 || menu.pages() != 1)
                            throw new AssertionError("Search or deposit");
                        mc.gameMode.handleContainerInput(menu.containerId, 0, 0, ContainerInput.QUICK_MOVE, mc.player);
                    });
                    context.waitTicks(10);
                    context.runOnClient(mc -> {
                        var menu = (QioMenu)mc.player.containerMenu;
                        if (menu.amount(0) != 111) throw new AssertionError("Shift-click withdrawal");
                    });
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(5);
            }
            server.runCommand("tp @p -1 80 17 210 4");
            context.waitTicks(10);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
                player.setItemInHand(hand, new ItemStack(Juganism.portableDashboard));
                Juganism.portableDashboard.use(s.overworld(), player, hand);
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (!(mc.player.containerMenu instanceof QioMenu menu) || menu.drives() == 0 || menu.used() <= 0)
                    throw new AssertionError("No portable dashboard");
            });
            context.takeScreenshot("qio_remote");
            context.runOnClient(mc -> {
                var screen = (QioScreen)mc.gui.screen();
                if (!(screen.getFocused() instanceof EditBox field) || !field.isFocused())
                    throw new AssertionError("Portable inherits auto-focus");
                field.setValue("@minecraft iron or");
                screen.keyPressed(new KeyEvent(InputConstants.KEY_E, InputConstants.KEYCODE_E, 0));
                screen.charTyped(new CharacterEvent('e'));
                if (mc.gui.screen() != screen || !field.getValue().equals("@minecraft iron ore"))
                    throw new AssertionError("E must type in the search field");
                field.setValue("#minecraft:logs");
            });
            context.waitTicks(14);
            context.runOnClient(mc -> {
                var screen = (QioScreen)mc.gui.screen();
                var menu = screen.getMenu();
                if (!menu.getSlot(0).getItem().is(Items.OAK_LOG) || menu.getSlot(1).hasItem() || menu.pages() != 1)
                    throw new AssertionError("Portable tag search");
                pressIcon(screen, 0);
            });
            context.takeScreenshot("qio_tag_search");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(5);

            // Use the same frequency and iron the player just saw. Replace the
            // wall barrel with a T and two recipients, then run normal bus ticks.
            var outlet = ARRAY.east(Kind.EXPORT.ordinal());
            var pipe = outlet.north();
            server.runCommand("tp @p 11.5 80 11 180 5");
            server.runCommand("gamemode survival @p");
            context.waitTicks(10);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var level = s.overworld();
                level.setBlockAndUpdate(ARRAY.east(Kind.SENSOR.ordinal()), Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(pipe.west(), Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(pipe.east(), Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(pipe, Juganism.TRANSPORTERS.getLast().defaultBlockState());
                player.openMenu((QioEntity)level.getBlockEntity(outlet));
            });
            context.waitTicks(12);
            context.clickScreenButton("Round robin off");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = ((QioScreen)mc.gui.screen()).getMenu();
                if (menu.kind != Kind.EXPORT || !menu.roundRobin() || menu.toggled() || menu.amount(0) != 162)
                    throw new AssertionError("Rotation setting must sync while paused");
                mc.gui.toastManager().clear();
            });
            context.takeScreenshot("qio_export_rotation");
            context.clickScreenButton("Start transfers");
            context.waitTicks(42);
            context.runOnClient(mc -> {
                var menu = ((QioScreen)mc.gui.screen()).getMenu();
                if (!menu.toggled() || !menu.roundRobin() || menu.amount(0) != 0)
                    throw new AssertionError("Three scheduled pipe exports should empty only the iron selection");
                mc.gui.screen().onClose();
            });
            server.runOnServer(s -> {
                var level = s.overworld();
                int a = ((Container)level.getBlockEntity(pipe.west())).countItem(Items.IRON_INGOT);
                int b = ((Container)level.getBlockEntity(pipe.east())).countItem(Items.IRON_INGOT);
                var exporter = (QioEntity)level.getBlockEntity(outlet);
                if (Math.min(a, b) != 64 || a + b != 162 || QioStorage.get(level).open(exporter.channel()).used() != 6745)
                    throw new AssertionError("Expected 64 + 98 in the receiving barrels, got " + a + " + " + b);
            });
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
