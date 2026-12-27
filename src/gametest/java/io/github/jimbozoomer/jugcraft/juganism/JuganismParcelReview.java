package io.github.jimbozoomer.jugcraft.juganism;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class JuganismParcelReview implements FabricClientGameTest {
    private static final BlockPos SOURCE = new BlockPos(6, 80, 9);
    private static final BlockPos TARGET = SOURCE.east();

    private static void click(ServerPlayer player, BlockPos pos, boolean shift) {
        player.setShiftKeyDown(shift);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        var hand = InteractionHand.MAIN_HAND;
        var result = player.gameMode.useItemOn(player, player.level(), player.getItemInHand(hand), hand, hit);
        player.setShiftKeyDown(false);
        if (!result.consumesAction()) throw new AssertionError("No interaction at " + pos + " " + result);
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
            server.runCommand("fill 4 79 8 10 79 10 minecraft:smooth_stone");
            server.runCommand("tp @p 8.7 80.5 12.5 152 26");
            context.waitTicks(12);
            server.runCommand("gamemode survival @p");
            context.waitTicks(8);
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                level.setBlockAndUpdate(SOURCE, Blocks.BARREL.defaultBlockState());
                ((BarrelBlockEntity)level.getBlockEntity(SOURCE)).setItem(23, new ItemStack(Items.LAPIS_LAZULI, 44));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Juganism.cardboardBox));
                click(player, SOURCE, true);
                var state = level.getBlockState(SOURCE);
                var stack = Block.getDrops(state, level, SOURCE, level.getBlockEntity(SOURCE), player, ItemStack.EMPTY).getFirst();
                if (!stack.has(Juganism.packedBlock)) throw new AssertionError("No parcel data");
                level.removeBlock(SOURCE, false);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            });
            context.waitTicks(14);
            context.runOnClient(mc -> {
                var stack = mc.player.getMainHandItem();
                if (!stack.has(Juganism.packedBlock) || stack.getMaxStackSize() != 1) throw new AssertionError("Network parcel");
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                click(player, TARGET.below(), false);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Juganism.cardboardBox));
                click(player, SOURCE.below(), false);
            });
            context.waitTicks(15);
            context.takeScreenshot("packing");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                click(player, TARGET, true);
                if (!(s.overworld().getBlockEntity(TARGET) instanceof BarrelBlockEntity barrel)
                        || barrel.getItem(23).getCount() != 44 || !barrel.getItem(23).is(Items.LAPIS_LAZULI))
                    throw new AssertionError("Missing barrel contents");
            });
            context.waitTicks(10);
            context.takeScreenshot("unpacked");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var tool = new ItemStack(Juganism.atomicDisassembler);
                io.github.jimbozoomer.jugcraft.tools.Chargeable.charge(tool, 785_000);
                player.setItemInHand(InteractionHand.MAIN_HAND, tool);
            });
            context.runOnClient(mc -> {
                mc.gui.hud.getChat().clearMessages(false);
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
            context.waitTicks(52);
            context.takeScreenshot("disassembler");
            var camera = context.computeOnClient(mc -> mc.options.getCameraType());
            var fov = context.computeOnClient(mc -> mc.options.fov().get());
            try {
                server.runCommand("tp @p 8.5 80 11.5 0 0");
                context.runOnClient(mc -> {
                    mc.options.fov().set(43);
                    mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                    mc.gui.hud.toggle();
                });
                context.waitTicks(15);
                context.takeScreenshot("disassembler_fit");
            } finally {
                context.runOnClient(mc -> {
                    mc.options.fov().set(fov);
                    mc.options.setCameraType(camera);
                    if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                });
            }
            server.runCommand("tp @p 8.5 80 11.5 180 7");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var pos = new BlockPos(8, 80, 8);
                var desk = Juganism.securityDesk;
                var state = desk.defaultBlockState().setValue(
                        net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                s.overworld().setBlockAndUpdate(pos, state);
                desk.setPlacedBy(s.overworld(), pos, state, p, new ItemStack(desk));
                StorageTrust.get(s.overworld()).add(p.getUUID(), new StorageTrust.Guest(java.util.UUID.randomUUID(), "WorkshopGuest"));
            });
            context.waitTicks(18);
            context.takeScreenshot("security_desk");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                p.openMenu(new SecurityMenu.Session(p, new BlockPos(8, 80, 8)));
            });
            context.waitTicks(12);
            context.clickScreenButton("Enable sharing");
            context.waitTicks(6);
            context.takeScreenshot("security_sharing");
            context.clickScreenButton("Remove");
            context.waitTicks(6);
            context.runOnClient(mc -> {
                var screen = (io.github.jimbozoomer.jugcraft.client.juganism.SecurityScreen)mc.gui.screen();
                if (screen.getMenu().count() != 0 || screen.getMenu().sharing())
                    throw new AssertionError("Sharing stays enabled after last guest");
                screen.onClose();
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var pos = new BlockPos(9, 80, 8);
                s.overworld().setBlockAndUpdate(pos, Juganism.oredictionificator.defaultBlockState());
                var unit = (OredictionificatorEntity)s.overworld().getBlockEntity(pos);
                unit.setItem(0, new ItemStack(Items.DEEPSLATE_IRON_ORE, 23));
                p.openMenu(unit);
            });
            context.waitTicks(12);
            context.clickScreenButton(">");
            context.waitTicks(6);
            context.takeScreenshot("ore_filter");
            context.clickScreenButton("Save");
            context.waitTicks(9);
            context.runOnClient(mc -> {
                var screen = (io.github.jimbozoomer.jugcraft.client.juganism.OredictionificatorScreen)mc.gui.screen();
                var menu = screen.getMenu();
                if (!menu.filter(0).is(Items.IRON_ORE) || !menu.getSlot(1).getItem().is(Items.IRON_ORE)
                        || menu.getSlot(1).getItem().getCount() != 23 || menu.getSlot(0).hasItem())
                    throw new AssertionError("Preferred output did not synchronize");
            });
            context.takeScreenshot("ore_conversion");
            context.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
