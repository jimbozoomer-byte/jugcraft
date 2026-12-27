package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Only a requested fitting schedules work. Empty or unpowered benches cost no server ticks. */
public final class ModificationStation extends FluidWorkshopBlock {
    static final Upgrade[] UNITS = Upgrade.values();
    public static final int CAPACITY = 40_000, DURATION = 10, DRAW = 400;
    ModificationStation(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Bench(pos, state);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Bench bench) bench.advance(level);
    }

    public static final class Bench extends FluidWorkshopEntity {
        private int operation = -1;
        private int elapsed;

        Bench(BlockPos pos, BlockState state) {
            super(Juganism.modificationType, pos, state, CAPACITY, DRAW, 2);
        }

        private final ContainerData data = new ContainerData() {
            @Override public int getCount() { return 3; }
            @Override public void set(int index, int value) {}
            @Override public int get(int index) {
                return switch (index) {
                    case 0 -> (int)energy.getAmount();
                    case 1 -> operation + 1;
                    default -> elapsed;
                };
            }
        };

        @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
            return new ModificationMenu(id, player, this, data);
        }

        boolean running() { return operation >= 0; }

        boolean start(int button) {
            if (running() || button < 0 || button >= 2 * UNITS.length || !(level instanceof ServerLevel server)
                    || energy.getAmount() < DRAW * DURATION || !valid(button)) return false;
            operation = button;
            elapsed = 0;
            setChanged();
            server.setBlock(worldPosition, getBlockState().setValue(LIT, true), Block.UPDATE_CLIENTS);
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
            return true;
        }

        private boolean valid(int button) {
            return ModificationMenu.problem(getItem(0), getItem(1), UNITS[button % UNITS.length],
                    button < UNITS.length).isEmpty();
        }

        void advance(ServerLevel server) {
            if (running() && valid(operation) && energy.getAmount() >= DRAW) {
                energy.setAmount(energy.getAmount() - DRAW);
                if (++elapsed < DURATION) {
                    setChanged();
                    server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
                    return;
                }
                var type = UNITS[operation % UNITS.length];
                boolean install = operation < UNITS.length;
                // Commit both stacks together, only after the server has rechecked the destination.
                var equipped = getItem(0).copy();
                if (type.change(server, equipped, install)) {
                    var loose = getItem(1).copy();
                    if (install) loose.shrink(1);
                    else if (loose.isEmpty()) loose = new ItemStack(type.item());
                    else loose.grow(1);
                    setItem(0, equipped);
                    setItem(1, loose);
                }
            }
            operation = -1;
            elapsed = 0;
            setChanged();
            if (getBlockState().getValue(LIT))
                server.setBlock(worldPosition, getBlockState().setValue(LIT, false), Block.UPDATE_CLIENTS);
        }

        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            if (running()) {
                output.putString("unit", UNITS[operation % UNITS.length].name());
                output.putBoolean("install", operation < UNITS.length);
                output.putInt("elapsed", elapsed);
            }
        }

        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            operation = -1;
            String unit = input.getStringOr("unit", "");
            for (var type : UNITS) if (type.name().equals(unit)) {
                operation = ModificationMenu.action(type, input.getBooleanOr("install", true));
                break;
            }
            elapsed = running() ? Math.clamp(input.getIntOr("elapsed", 0), 0, DURATION - 1) : 0;
        }
    }
}
