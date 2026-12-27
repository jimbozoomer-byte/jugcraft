package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class SolarGeneratorEntity extends BlockEntity {
    private static final List<Direction> SIDES = List.of(Direction.values());
    private final SimpleEnergyStorage energy;
    private final boolean advanced, wind;
    private boolean restoringWind;
    private int potential = -1;
    String status = "Checking sky";
    int generation;

    SolarGeneratorEntity(BlockPos pos, BlockState state) {
        super(SolarGeneratorBlock.wind(state) ? Juganism.windType : Juganism.solarType, pos, state);
        wind = SolarGeneratorBlock.wind(state);
        advanced = !wind && state.hasProperty(SolarGeneratorBlock.PART);
        energy = wind ? new SimpleEnergyStorage(2_000_000, 0, 800, this::setChanged, this::windCapacity)
                : new SimpleEnergyStorage(advanced ? 200_000 : 96_000, 0, 800, this::setChanged);
    }

    public SimpleEnergyStorage energy() { return energy; }

    // Two charged crafting tablets can exceed the generator buffer. Export their
    // surplus first. No new power is produced above the normal 200,000 JE ceiling.
    private long windCapacity() {
        return restoringWind ? 2_000_000 : Math.max(200_000, energy.getAmount());
    }

    private void restore(long amount) {
        restoringWind = wind;
        energy.setAmount(amount);
        restoringWind = false;
    }

    @Override protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter components) {
        super.applyImplicitComponents(components);
        if (wind) restore(components.getOrDefault(io.github.jimbozoomer.jugcraft.tools.JugcraftTools.ENERGY, 0L));
    }

    public static boolean hasWind(net.minecraft.world.level.Level level, BlockPos foot) {
        var top = foot.above(4);
        return level.dimensionType().hasSkyLight()
                && !io.github.jimbozoomer.jugcraft.space.Spaceflight.vacuum(level)
                && level.getBlockState(top).is(Juganism.wind) && level.getFluidState(top).isEmpty()
                && (level instanceof ServerLevel server ? exposed(server, top) : level.canSeeSky(top));
    }

    public static int windOutput(net.minecraft.world.level.Level level, int hubY) {
        int bottom = Math.max(24, level.getMinY());
        int top = Math.min(level.getMaxY(), level.getMinY() + level.dimensionType().logicalHeight() - 1);
        if (top <= bottom) return 60;
        return 60 + 420 * (Math.clamp(hubY, bottom, top) - bottom) / (top - bottom);
    }

    // The chunk updates its vertical skylight sources synchronously with block changes.
    // The propagated sky brightness can lag a new roof for several server ticks.
    static boolean exposed(ServerLevel level, BlockPos cell) {
        int x = cell.getX(), z = cell.getZ();
        var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        return chunk != null && chunk.getSkyLightSources().getLowestSourceY(x & 15, z & 15) <= cell.getY() + 1;
    }

    void tick(ServerLevel level, BlockState state) {
        if (!JugcraftConfig.isFeatureEnabled("machines")) {
            generation = 0;
            status = "Disabled";
            return;
        }
        if (energy.getAmount() != 0) EnergyNetworks.pushToNeighbors(level, worldPosition, energy, 800, SIDES);
        // Sample each wing separately once per second. Never preload terrain for an array.
        if (potential < 0 || (level.getGameTime() + worldPosition.asLong()) % 20L == 0) {
            potential = 0;
            if (wind) {
                if (hasWind(level, worldPosition)) potential = windOutput(level, worldPosition.getY() + 4);
                status = potential == 0 ? "No wind" : "Wind";
            } else if (!level.dimensionType().hasSkyLight() || !level.isBrightOutside()) status = "No daylight";
            else {
                if (!advanced) {
                    if (exposed(level, worldPosition)) potential = 50;
                } else {
                    var facing = state.getValue(HORIZONTAL_FACING);
                    var parts = SolarGeneratorBlock.ARRAY;
                    for (int i = 3; i < parts.size(); i++) {
                        var offset = parts.offsets().get(i);
                        if (offset.getX() == 0) continue;
                        var cell = parts.partPos(worldPosition, facing, i);
                        if (exposed(level, cell) && level.getBlockState(cell) == state.setValue(SolarGeneratorBlock.PART, i))
                            potential += 50;
                    }
                }
                if (level.isRaining()) potential /= 2;
                status = potential == 0 ? "Shaded" : level.isRaining() ? "Rain" : "Daylight";
            }
        }
        generation = (int) Math.min(potential, energy.getCapacity() - energy.getAmount());
        if (generation > 0) {
            energy.setAmount(energy.getAmount() + generation);
            level.blockEntityChanged(worldPosition);
        }
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("je", energy.getAmount());
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        restore(input.getLongOr("je", 0));
        potential = -1;
    }
}
