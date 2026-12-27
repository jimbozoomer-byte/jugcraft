package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Frame and internal parts have no ticking block entities. Only the ports hold state. */
public class FissionBlock extends Block {
    FissionBlock(Properties properties) { super(properties); }

    public enum Mode implements StringRepresentable {
        FUEL("Fuel", true), WATER("Water", true), STEAM("Steam", false), WASTE("Waste", false);
        public final String title;
        public final boolean input;
        Mode(String title, boolean input) { this.title = title; this.input = input; }
        public String title(boolean sodium) {
            if (sodium && this == WATER) return "Sodium";
            if (sodium && this == STEAM) return "Hot Na";
            return title;
        }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    static final Mode[] MODES = Mode.values();
    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);

    private void changed(ServerLevel server) {
        FissionPlant.invalidate(server);
        if (this instanceof Port) FluidNetworks.invalidate(server);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server && !old.is(this)) changed(server);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        changed(level);
    }

    static final class Port extends FissionBlock implements EntityBlock, FluidConnectable {
        Port(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(MODE, Mode.FUEL));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(MODE);
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new FissionPlant(pos, state);
        }
        @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            if (!(level instanceof ServerLevel server) || type != Juganism.fissionType) return null;
            return (world, pos, block, entity) -> ((FissionPlant)entity).tick(server);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                                        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level instanceof ServerLevel && !Juganism.canModify(player, level, pos, hit.getDirection(), stack))
                return InteractionResult.FAIL;
            if (level.getBlockEntity(pos) instanceof FissionPlant plant
                    && FluidStorageUtil.interactWithFluidStorage(plant.port, player, hand)) return InteractionResult.SUCCESS;
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                             Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof FissionPlant plant) {
                if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
                if (player.isShiftKeyDown()) {
                    plant.changeMode(server);
                    server.sendOverlayMessage(Component.literal("Port set to " + plant.portTitle()));
                } else plant.inspect(server);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
