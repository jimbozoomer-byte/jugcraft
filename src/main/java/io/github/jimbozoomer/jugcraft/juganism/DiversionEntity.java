package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Six independent gates. Neighbor changes already invalidate the pipe cache. No block entity ticker. */
public final class DiversionEntity extends BlockEntity {
    private final int[] modes = new int[6];

    DiversionEntity(BlockPos pos, BlockState state) {
        super(Juganism.diversionType, pos, state);
    }

    public boolean open(Level level, Direction side) {
        int mode = modes[side.ordinal()];
        return mode == 0 || level.hasNeighborSignal(worldPosition) == (mode == 1);
    }

    java.util.List<Integer> settings() { return java.util.Arrays.stream(modes).boxed().toList(); }

    boolean applySettings(java.util.List<Integer> values) {
        if (values.size() != modes.length || values.stream().anyMatch(n -> n < 0 || n > 2)) return false;
        for (int i = 0; i < modes.length; i++) modes[i] = values.get(i);
        if (level != null) ItemNetworks.invalidate(level);
        setChanged();
        return true;
    }

    String cycle(Direction side) {
        int next = (modes[side.ordinal()] + 1) % 3;
        modes[side.ordinal()] = next;
        if (level != null) ItemNetworks.invalidate(level);
        setChanged();
        return switch (next) {
            case 1 -> "Open when powered";
            case 2 -> "Open when unpowered";
            default -> "Always open";
        };
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        for (Direction side : Direction.values()) out.putInt(side.getSerializedName(), modes[side.ordinal()]);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        for (Direction side : Direction.values()) {
            modes[side.ordinal()] = Math.clamp(in.getIntOr(side.getSerializedName(), 0), 0, 2);
        }
        if (level != null) ItemNetworks.invalidate(level);
    }
}
