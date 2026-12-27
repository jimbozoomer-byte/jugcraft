package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;

/** In-place production upgrades. The existing block remains the only source of contents. */
public final class TierInstaller extends Item {
    public final int tier;

    TierInstaller(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal("Use on a " + (tier == 1 ? "single machine" :
                Juganism.TIERS.get(tier - 1) + " factory") + " for " + (tier * 2 + 1) + " lanes."));
        if (tier > 1) tooltip.accept(Component.literal("Also upgrades a " + Juganism.TIERS.get(tier - 1) + " Energy Cube, Bin or Tank."));
        tooltip.accept(Component.literal("Keeps items, JE and work in progress."));
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        return install(context.getItemInHand(), context.getPlayer(), context.getLevel(),
                context.getClickedPos(), context.getClickedFace());
    }

    InteractionResult install(ItemStack stack, Player player, Level level, BlockPos pos, Direction face) {
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof TankBlock tank) {
            if (tank.tier + 1 != tier) return InteractionResult.FAIL;
            pos = tank.controller(state, pos);
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (!Juganism.canModify(player, level, pos, face, stack)
                    || tank instanceof LargeTankBlock tower && !tower.canUpgrade(server, pos, player, stack)
                    || !(server.getBlockEntity(pos) instanceof TankEntity from) || !from.getBlockState().is(tank)) return InteractionResult.FAIL;
            return upgrade(stack, player, server, pos, from,
                    tank.size.tiers().get(tier - 1));
        }
        if (state.getBlock() instanceof BinBlock bin) {
            if (bin.tier + 1 != tier) {
                if (player instanceof ServerPlayer server) server.sendOverlayMessage(Component.literal(
                        bin.tier == 4 ? "Already at Ultimate tier." :
                                "Use " + Juganism.INSTALLERS.get(bin.tier).getDefaultInstance().getHoverName().getString() + " next."));
                return InteractionResult.FAIL;
            }
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (!Juganism.canModify(player, level, pos, face, stack)
                    || !(server.getBlockEntity(pos) instanceof BinEntity from)) return InteractionResult.FAIL;
            return upgrade(stack, player, server, pos, from, Juganism.BINS.get(tier - 1));
        }
        if (state.getBlock() instanceof EnergyCubeBlock cube) {
            if (cube.tier + 1 != tier) {
                if (player instanceof ServerPlayer server) server.sendOverlayMessage(Component.literal(
                        cube.tier == 4 ? "Already at Ultimate tier." :
                                "Use " + Juganism.INSTALLERS.get(cube.tier).getDefaultInstance().getHoverName().getString() + " next."));
                return InteractionResult.FAIL;
            }
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (!Juganism.canModify(player, level, pos, face, stack)
                    || !(server.getBlockEntity(pos) instanceof EnergyCubeEntity from)) return InteractionResult.FAIL;
            return upgrade(stack, player, server, pos, from, Juganism.CUBES.get(tier - 1));
        }
        if (state.getBlock() instanceof ProcessColumn column && !column.solar) {
            if (tier != column.tier + 1) return InteractionResult.FAIL;
            var half = net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;
            var upper = net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;
            if (state.getValue(half) == upper) pos = pos.below();
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            var top = level.getBlockState(pos.above());
            if (!top.is(column) || top.getValue(half) != upper
                    || !Juganism.canModify(player, level, pos, face, stack)
                    || !Juganism.canModify(player, level, pos.above(), face, stack)
                    || !(server.getBlockEntity(pos) instanceof GasProcessEntity from)
                    || !from.getBlockState().is(column) || !from.canOpen(player) || !from.stillValid(player))
                return InteractionResult.FAIL;
            return upgrade(stack, player, server, pos, from, Juganism.CENTRIFUGES.get(tier));
        }
        if (state.getBlock() instanceof LiquifierBlock food) {
            if (tier != food.tier + 1) return InteractionResult.FAIL;
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (!Juganism.canModify(player, level, pos, face, stack)
                    || !(server.getBlockEntity(pos) instanceof LiquifierEntity from)
                    || !from.canOpen(player) || !from.stillValid(player)) return InteractionResult.FAIL;
            return upgrade(stack, player, server, pos, from, Juganism.LIQUIFIERS.get(tier));
        }
        if (state.getBlock() instanceof SlurryBlock machine) {
            var next = Juganism.processUpgrade(machine, tier);
            if (next == null) return InteractionResult.FAIL;
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (!Juganism.canModify(player, level, pos, face, stack)
                    || !(server.getBlockEntity(pos) instanceof SlurryEntity from) || !from.canOpen(player)
                    || !from.stillValid(player)) return InteractionResult.FAIL;
            return upgrade(stack, player, server, pos, from, next);
        }
        if (!(state.getBlock() instanceof WorkshopBlock before)) return InteractionResult.PASS;
        if (before.station.generator() || before.tier + 1 != tier) {
            if (player instanceof ServerPlayer server) {
                String hint = before.station.generator() ? "Generators supply factories." :
                        before.tier == 4 ? "Already at Ultimate tier." :
                        "Use " + Juganism.INSTALLERS.get(before.tier).getDefaultInstance().getHoverName().getString() + " next.";
                server.sendOverlayMessage(Component.literal(hint));
            }
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!Juganism.canModify(player, level, pos, face, stack)
                || !(server.getBlockEntity(pos) instanceof WorkshopEntity from) || !from.canOpen(player)
                || !from.stillValid(player)) return InteractionResult.FAIL;
        if (before instanceof PlantingBlock) {
            var top = server.getBlockState(pos.above());
            if (!top.is(before) || top.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)
                    != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
                    || !Juganism.canModify(player, level, pos.above(), face, stack)) return InteractionResult.FAIL;
        }
        return upgrade(stack, player, server, pos, from, before.station.tier(tier));
    }

    private InteractionResult upgrade(ItemStack stack, Player player, ServerLevel server, BlockPos pos,
                                      net.minecraft.world.level.block.entity.BlockEntity from, Block next) {
        var state = from.getBlockState();
        var saved = from.saveWithoutMetadata(server.registryAccess());
        // Defer neighbor notifications until the new container has all slots. Never scatter the old contents.
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
        if (!server.setBlock(pos, next.withPropertiesOf(state), flags)) return InteractionResult.FAIL;
        var after = server.getBlockEntity(pos);
        if (after == null || after == from || after.getType() != from.getType() || !after.getBlockState().is(next)
                || next instanceof LargeTankBlock tower && !((LargeTankBlock)state.getBlock()).upgradeShell(server, pos, tower, flags)
                || (next instanceof PlantingBlock || next instanceof ProcessColumn) && !server.setBlock(pos.above(),
                        next.withPropertiesOf(server.getBlockState(pos.above())), flags)) {
            server.setBlock(pos, state, flags);
            var original = server.getBlockEntity(pos);
            if (original != null && original.getType() == from.getType()) {
                original.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved));
                original.setChanged();
            }
            return InteractionResult.FAIL;
        }
        after.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved));
        after.setChanged();
        if (after instanceof BinEntity bin) bin.changed();
        if (after instanceof TankEntity tank) tank.changed();
        if (next instanceof PlantingBlock || next instanceof ProcessColumn) server.updateNeighborsAt(pos.above(), next);
        if (next instanceof LargeTankBlock tower)
            for (int i = 1; i < tower.size.height; i++) server.updateNeighborsAt(pos.above(i), next);
        server.updateNeighborsAt(pos, next);
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
