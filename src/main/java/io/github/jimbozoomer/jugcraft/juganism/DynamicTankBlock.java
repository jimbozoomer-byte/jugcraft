package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Plain frame and window blocks. Only the valves have block entities, and none require a ticker. */
public class DynamicTankBlock extends Block {
    DynamicTankBlock(Properties properties) { super(properties); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!(level instanceof ServerLevel server) || previous.is(this)) return;
        DynamicTankEntity.invalidate(server);
        if (this == Juganism.structuralGlass) {
            EvaporationEntity.invalidate(server);
            InductionPortEntity.invalidate(server);
            SteamPlant.invalidate(server);
            FissionPlant.invalidate(server);
            SpsPlant.invalidate(server);
        }
        if (this instanceof Valve) FluidNetworks.invalidate(level);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        DynamicTankEntity.invalidate(level);
        if (this == Juganism.structuralGlass) {
            EvaporationEntity.invalidate(level);
            InductionPortEntity.invalidate(level);
            SteamPlant.invalidate(level);
            FissionPlant.invalidate(level);
            SpsPlant.invalidate(level);
        }
        if (this instanceof Valve) FluidNetworks.invalidate(level);
    }

    @Override protected boolean skipRendering(BlockState state, BlockState neighbor, Direction face) {
        return neighbor.is(this) || super.skipRendering(state, neighbor, face);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server)
            server.sendOverlayMessage(Component.literal("Build a hollow tank at least 3 x 3 x 3. Put a valve on a flat face."));
        return InteractionResult.SUCCESS;
    }

    public static final class Valve extends DynamicTankBlock implements EntityBlock, FluidConnectable {
        Valve(Properties properties) { super(properties); }

        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new DynamicTankEntity(pos, state);
        }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
            if (level instanceof ServerLevel && !Juganism.canModify(player, level, pos, hit.getDirection(), stack))
                return InteractionResult.FAIL;
            if (level.getBlockEntity(pos) instanceof DynamicTankEntity valve
                    && FluidStorageUtil.interactWithFluidStorage(valve.port, player, hand)) return InteractionResult.SUCCESS;
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                             Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof DynamicTankEntity valve)
                server.sendOverlayMessage(valve.description());
            return InteractionResult.SUCCESS;
        }
    }

    static final class PortableValve extends BlockItem {
        PortableValve(Valve block, Item.Properties properties) {
            super(block, properties.useBlockDescriptionPrefix());
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tip, TooltipFlag flag) {
            var contents = stack.get(JugcraftFluids.STORED_FLUID);
            if (contents != null) tip.accept(contents.describe());
            tip.accept(Component.literal("Mount in a tank face. Keep Dynamic Tank blocks on the edges."));
        }
    }
}
