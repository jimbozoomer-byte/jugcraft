package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.QioMenu.*;

public final class JuganismQioCraftingReview implements FabricClientGameTest {
    private static final BlockPos DRIVE = new BlockPos(10, 80, 10);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill 1 79 1 19 79 19 minecraft:polished_deepslate");
            server.runCommand("tp @p 10.5 80 12.5 180 12");
            context.waitTicks(14);
            var alloy = item("infused_alloy").getItem();
            var basic = item("basic_circuit").getItem();
            var advanced = item("advanced_circuit").getItem();
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var level = s.overworld();
                level.setBlockAndUpdate(DRIVE, Juganism.QIO.get(Kind.ARRAY).defaultBlockState());
                var array = (QioEntity)level.getBlockEntity(DRIVE);
                if (!array.assign(player) || !array.install(0, JuganismQioGameTests.drive("base")))
                    throw new AssertionError("Register QIO drive");
                var view = QioStorage.get(level).open(array.channel());
                int count = 17;
                for (var type : List.of(Items.AMETHYST_SHARD, Items.COAL, Items.COPPER_INGOT, Items.DIAMOND, Items.EMERALD,
                        Items.GOLD_INGOT, Items.IRON_INGOT, Items.LAPIS_LAZULI, Items.OAK_LOG, Items.QUARTZ, Items.REDSTONE,
                        Items.STICK, item("osmium_ingot").getItem(), item("steel_ingot").getItem(), Items.TINTED_GLASS))
                    view.insert(ItemVariant.of(type), count += 13);
                view.insert(ItemVariant.of(alloy), 8);
                view.insert(ItemVariant.of(basic), 4);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Juganism.portableDashboard));
                Juganism.portableDashboard.use(level, player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(10);
            put(context, alloy, 3);
            put(context, basic, 4);
            put(context, alloy, 5);
            context.clickScreenButton("Refill off");
            context.waitTicks(7);
            check(context, 0, advanced);
            context.clickScreenButton("2");
            context.waitTicks(7);
            put(context, Items.OAK_LOG, 0);
            check(context, 1, Items.OAK_PLANKS);
            context.clickScreenButton("1");
            context.waitTicks(7);
            check(context, 0, advanced);
            context.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
                if (!((QioMenu)mc.player.containerMenu).refill()) throw new AssertionError("Refill control");
            });
            context.waitTicks(4);
            context.takeScreenshot("qio_craft");
            context.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,
                    RESULT, 0, ContainerInput.QUICK_MOVE, mc.player));
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = (QioMenu)mc.player.containerMenu;
                if (menu.getSlot(RESULT).hasItem() || mc.player.getInventory().countItem(advanced) != 4)
                    throw new AssertionError("Four complete crafts including refills");
            });
            context.clickScreenButton("2");
            context.waitTicks(7);
            check(context, 1, Items.OAK_PLANKS);
            context.clickScreenButton("To QIO");
            context.waitTicks(7);
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("jei")) {
                for (boolean maximum : new boolean[]{false, true}) {
                    context.runOnClient(mc -> io.github.jimbozoomer.jugcraft.test.JeiStationClientGameTests.WithJei.transferQio(
                            (QioMenu)mc.player.containerMenu, net.minecraft.resources.Identifier.withDefaultNamespace("oak_planks"), maximum));
                    context.waitTicks(10);
                    check(context, 1, Items.OAK_PLANKS);
                    context.runOnClient(mc -> {
                        var menu = (QioMenu)mc.player.containerMenu;
                        int count = menu.getSlot(GRID).getItem().getCount();
                        if (count != (maximum ? 64 : 1)) throw new AssertionError("JEI transferred " + count);
                    });
                    context.clickScreenButton("To QIO");
                    context.waitTicks(7);
                }
            }
            put(context, Items.OAK_LOG, 8);
            context.clickScreenButton("Take back");
            context.waitTicks(7);
            context.runOnClient(mc -> {
                var container = mc.player.containerMenu;
                if (container.getSlot(RESULT).hasItem() || container.getSlot(GRID + 8).hasItem()
                        || mc.player.getInventory().countItem(Items.OAK_LOG) != 1)
                    throw new AssertionError("Returning one oak log to the inventory");
                for (int i = ((QioMenu)container).icons; i < GRID; i++)
                    if (container.getSlot(i).getItem().is(Items.OAK_LOG))
                        mc.gameMode.handleContainerInput(container.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
            });
            context.waitTicks(7);
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(8);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var array = (QioEntity)s.overworld().getBlockEntity(DRIVE);
                var view = QioStorage.get(s.overworld()).open(array.channel());
                if (player.getInventory().countItem(advanced) != 4 || view.amount(ItemVariant.of(basic)) != 0
                        || view.amount(ItemVariant.of(alloy)) != 0 || view.amount(ItemVariant.of(Items.OAK_LOG)) != 134
                        || player.getInventory().countItem(Items.OAK_LOG) != 0)
                    throw new AssertionError("Unexpected inventory or QIO stock");
            });
        }
    }

    private static void check(ClientGameTestContext context, int grid, Item item) {
        context.runOnClient(mc -> {
            var menu = (QioMenu)mc.player.containerMenu;
            if (menu.tab() != grid || !menu.getSlot(RESULT).getItem().is(item))
                throw new AssertionError("Grid " + menu.tab() + " shows " + menu.getSlot(RESULT).getItem() + ", expected " + item);
        });
    }

    private static void put(ClientGameTestContext context, Item item, int cell) {
        context.runOnClient(mc -> {
            var menu = (QioMenu)mc.player.containerMenu;
            for (int i = 0; i < menu.icons; i++) if (menu.getSlot(i).getItem().is(item)) {
                mc.gameMode.handleContainerInput(menu.containerId, i, 1, ContainerInput.PICKUP, mc.player);
                return;
            }
            throw new AssertionError("No display item " + item);
        });
        context.waitTicks(5);
        context.runOnClient(mc -> {
            var menu = (QioMenu)mc.player.containerMenu;
            if (!menu.getCarried().is(item)) throw new AssertionError("Failed to fetch " + item);
            mc.gameMode.handleContainerInput(menu.containerId, GRID + cell, 0, ContainerInput.PICKUP, mc.player);
        });
        context.waitTicks(5);
    }
}
