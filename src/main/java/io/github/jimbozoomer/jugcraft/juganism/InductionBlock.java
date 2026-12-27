package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The LED marks the output ports. Cells retain their JE independently, even in an unfinished build. */
public class InductionBlock extends Block {
    InductionBlock(Properties properties) { super(properties); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!(level instanceof ServerLevel server) || previous.is(this)) return;
        InductionPortEntity.invalidate(server);
        if (this instanceof Port) EnergyNetworks.invalidate(server);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel server, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, server, pos, moved);
        InductionPortEntity.invalidate(server);
        if (this instanceof Port) EnergyNetworks.invalidate(server);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            if (level.getBlockEntity(pos) instanceof InductionPortEntity port) server.sendOverlayMessage(port.describe());
            else if (level.getBlockEntity(pos) instanceof InductionCellEntity cell) server.sendOverlayMessage(cell.describe());
            else if (this instanceof Provider provider) server.sendOverlayMessage(Component.literal(
                    String.format(java.util.Locale.ROOT, "Provider  %,d JE/t", provider.rate)));
            else server.sendOverlayMessage(Component.literal("Enclose a Cell and a Provider. Put ports in the walls."));
        }
        return InteractionResult.SUCCESS;
    }

    public static final class Cell extends InductionBlock implements EntityBlock {
        private static final long[] CAPACITY = {0, 8_000_000_000L, 64_000_000_000L, 512_000_000_000L, 4_000_000_000_000L};
        public final long capacity;

        Cell(Properties properties, int tier) {
            super(properties);
            capacity = CAPACITY[tier];
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new InductionCellEntity(pos, state);
        }
    }

    public static final class Provider extends InductionBlock {
        public final long rate;
        Provider(Properties properties, int tier) {
            super(properties);
            rate = 256_000L << (3 * (tier - 1));
        }
    }

    public static final class Port extends InductionBlock implements EntityBlock, EnergyConnectable {
        Port(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new InductionPortEntity(pos, state);
        }
        @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            if (!(level instanceof ServerLevel server) || type != Juganism.inductionPortType) return null;
            return (world, pos, block, cell) -> {
                if (block.getValue(LIT)) ((InductionPortEntity)cell).push(server);
            };
        }
    }
}
