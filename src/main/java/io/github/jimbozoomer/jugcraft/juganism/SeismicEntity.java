package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Only a paid pulse in the player's current chunk authorizes a reading. */
public final class SeismicEntity extends BlockEntity {
    static final int CAPACITY = 20_000, DRAW = 50;
    private final SimpleEnergyStorage power = new SimpleEnergyStorage(CAPACITY, CAPACITY, 0, this::wake);
    private long lastPulse = Long.MIN_VALUE;

    SeismicEntity(BlockPos pos, BlockState state) {
        super(Juganism.seismicType, pos, state);
    }

    public SimpleEnergyStorage energy() { return power; }

    private void wake() {
        setChanged();
        if (level instanceof ServerLevel world && !isRemoved() && !getBlockState().getValue(LIT)
                && power.getAmount() >= DRAW) world.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    void pulse(ServerLevel world) {
        long now = world.getGameTime();
        if (lastPulse == now) return;
        BlockState state = getBlockState();
        boolean active = power.getAmount() >= DRAW && JugcraftConfig.isFeatureEnabled("machines")
                && world.getBlockState(worldPosition.above()).is(state.getBlock());
        if (active) {
            power.setAmount(power.getAmount() - DRAW);
            lastPulse = now;
            setChanged();
            world.scheduleTick(worldPosition, state.getBlock(), 1);
        } else {
            lastPulse = Long.MIN_VALUE;
        }
        if (state.getValue(LIT) != active)
            world.setBlock(worldPosition, state.setValue(LIT, active), Block.UPDATE_CLIENTS);
    }

    boolean running() {
        return level != null && !isRemoved() && lastPulse >= level.getGameTime() - 1 && lastPulse <= level.getGameTime();
    }

    static boolean hasSignal(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        if (!player.blockPosition().equals(pos) || !Juganism.canModify(player, level, pos, Direction.UP, ItemStack.EMPTY))
            return false;
        // The player's chunk is already loaded. Inspect it only when a scan is requested.
        for (var entity : level.getChunkAt(pos).getBlockEntities().values()) {
            if (entity instanceof SeismicEntity rig && rig.running()
                    && Juganism.canModify(player, level, rig.getBlockPos(), Direction.UP, ItemStack.EMPTY)) return true;
        }
        return false;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("je", power.getAmount());
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        power.setAmount(in.getLongOr("je", 0));
    }
}
