package io.github.jimbozoomer.jugcraft.juganism;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Persist only the selected mode. A loaded plant owns the reading, including when manually stopped. */
public final class ReactorLogic extends Block implements EntityBlock {
    public enum Mode implements StringRepresentable {
        STOP, ACTIVATION, DISABLED, DEPLETED, THRESHOLD;

        public boolean output() { return this == DEPLETED || this == THRESHOLD; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    static final EnumProperty<Mode> MODE = EnumProperty.create("logic", Mode.class);
    private final boolean fusion;

    ReactorLogic(Properties properties, boolean fusion) {
        super(properties.isRedstoneConductor((state, level, pos) -> false));
        this.fusion = fusion;
        registerDefaultState(defaultBlockState().setValue(MODE, Mode.STOP));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MODE);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Node(pos, state); }

    private void invalidate(ServerLevel world) {
        if (fusion) FusionPlant.invalidate(world);
        else FissionPlant.invalidate(world);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel world && old != state) invalidate(world);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
        invalidate(world);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof Node node)) return InteractionResult.FAIL;
        if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
        if (!player.isShiftKeyDown()) {
            ReactorLogicMenu.open(server, node, fusion);
            return InteractionResult.SUCCESS;
        }
        state = state.cycle(MODE);
        node.select(server.level(), state.getValue(MODE));
        Mode mode = state.getValue(MODE);
        String label = switch (mode) {
            case STOP -> "Stop when powered";
            case ACTIVATION -> "Activation • requires power and Start";
            case DISABLED -> "Disabled • ignores redstone";
            case DEPLETED -> "Insufficient fuel";
            case THRESHOLD -> fusion ? "Ready for ignition" : "Critical waste • 90%";
        };
        server.sendOverlayMessage(Component.literal(label + "   Use to open settings"));
        return InteractionResult.SUCCESS;
    }

    // Dust should connect to input panels too. Only monitors can emit a signal.
    @Override protected boolean isSignalSource(BlockState state) { return state.getValue(MODE) != Mode.DISABLED; }
    @Override protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        // Vanilla passes the direction from the receiver back to the source. Never power an adjacent panel.
        return state.getValue(MODE).output() && level instanceof ServerLevel server && server.hasChunkAt(pos)
                && server.getBlockEntity(pos) instanceof Node node
                && node.face == side.getOpposite() && !node.isRemoved() ? 15 : 0;
    }

    /** No ticker or saved output. The port/controller updates all its monitors together. */
    static final class Node extends BlockEntity {
        private @Nullable Group group;
        private @Nullable Direction face;

        Node(BlockPos pos, BlockState state) { super(Juganism.logicType, pos, state); }

        void select(ServerLevel server, Mode mode) {
            var state = getBlockState();
            if (mode == state.getValue(MODE)) return;
            reset();
            server.setBlockAndUpdate(worldPosition, state.setValue(MODE, mode));
            ((ReactorLogic)state.getBlock()).invalidate(server);
        }

        int reading(ServerLevel server) {
            var mode = getBlockState().getValue(MODE);
            if (mode == Mode.DISABLED) return -1;
            if (mode.output()) return group == null ? -1 : face == null ? 0 : 15;
            return loaded(server, worldPosition) ? server.getBestNeighborSignal(worldPosition) : -1;
        }

        private void send(ServerLevel server, @Nullable Direction next) {
            if (face == next) return;
            var previous = face;
            face = next;
            if (previous != null) notifyReceiver(server, previous);
            if (next != null) notifyReceiver(server, next);
        }
        private void notifyReceiver(ServerLevel server, Direction side) {
            var receiver = worldPosition.relative(side);
            if (server.hasChunkAt(receiver)) server.neighborChanged(receiver, getBlockState().getBlock(), null);
        }
        private void release(ServerLevel server) {
            group = null;
            send(server, null);
        }
        private void reset() {
            group = null;
            face = null;
        }
        @Override public void setRemoved() {
            reset();
            super.setRemoved();
        }
        @Override public void clearRemoved() {
            super.clearRemoved();
            // A monitor can return in a different chunk from its idle owner.
            if (level instanceof ServerLevel server && getBlockState().getValue(MODE).output())
                ((ReactorLogic)getBlockState().getBlock()).invalidate(server);
        }
    }

    private static boolean loaded(ServerLevel world, BlockPos at) {
        return world.hasChunksAt(at.offset(-1, 0, -1), at.offset(1, 0, 1));
    }

    /** Built once per validated layout. Poll only inputs while running. Send only threshold transitions. */
    static final class Group {
        private record Panel(BlockPos pos, Direction outside, Mode mode) {}
        private final List<Panel> controls = new ArrayList<>();
        private final List<Panel> monitors = new ArrayList<>();
        private int previous = -1;

        void add(BlockPos pos, Direction outside, BlockState state) {
            var mode = state.getValue(MODE);
            if (mode == Mode.DISABLED) return;
            (mode.output() ? monitors : controls).add(new Panel(pos.immutable(), outside, mode));
        }
        boolean monitoring() { return !monitors.isEmpty(); }

        boolean paused(ServerLevel server) {
            for (var input : controls) {
                if (!loaded(server, input.pos)
                        || server.hasNeighborSignal(input.pos) != (input.mode == Mode.ACTIVATION)) return true;
            }
            return false;
        }

        void publish(ServerLevel server, boolean depleted, boolean threshold) {
            int flags = (depleted ? 1 : 0) | (threshold ? 2 : 0);
            if (flags == previous) return;
            previous = flags;
            for (var panel : monitors) {
                if (!server.hasChunkAt(panel.pos) || !(server.getBlockEntity(panel.pos) instanceof Node node)
                        || node.isRemoved() || node.getBlockState().getValue(MODE) != panel.mode) continue;
                node.group = this;
                boolean high = panel.mode == Mode.DEPLETED ? depleted : threshold;
                node.send(server, high ? panel.outside : null);
            }
        }

        void clear(ServerLevel server) {
            if (previous == -1) return;
            previous = -1;
            for (var panel : monitors) {
                if (server.hasChunkAt(panel.pos) && server.getBlockEntity(panel.pos) instanceof Node node
                        && node.group == this) node.release(server);
            }
        }
    }
}
