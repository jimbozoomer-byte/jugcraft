package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.ArrayList;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Both heaters use a 100 HU/K reservoir. The short transfer interval amortizes path checks. */
public final class HeaterEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    public static final int MAX_RATE = 100_000;
    private static final int[] INPUT = {0}, OUTPUT = {1}, BOTH = {0,1};
    private static final int INTERVAL = 5;
    private final boolean electric;
    private final HeatConductor.Network network = new HeatConductor.Network();
    private final ArrayList<HeatSink> served = new ArrayList<>();
    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int setting = 100, burn, duration, used, delivered, targets;
    private double ambient = 300, temperature = 300;
    private boolean restoring, paused;
    private long sampleAt, scanAt;
    private final SimpleEnergyStorage energy = new SimpleEnergyStorage(MAX_RATE * 400L, MAX_RATE * 400L, 0,
            this::setChanged, this::capacity);

    HeaterEntity(BlockPos pos, BlockState state) {
        super(Juganism.heaterType, pos, state);
        electric = state.getBlock() instanceof HeaterBlock.Resistive;
    }

    public boolean electric() { return electric; }
    public SimpleEnergyStorage energy() { return energy; }
    public double temperature() { return temperature; }
    public int setting() { return setting; }
    public int burn() { return burn; }
    int duration() { return duration; }
    public int used() { return used; }
    public int delivered() { return delivered; }
    public int targets() { return targets; }
    boolean paused() { return paused; }

    private long capacity() { return restoring ? Long.MAX_VALUE : Math.max(energy.getAmount(), setting * 400L); }

    void setRate(int amount) {
        if (!electric) return;
        setting = Math.clamp(amount, 0, MAX_RATE);
        setChanged();
    }

    private void feedTablet() {
        var stack = getItem(0);
        if (!(stack.getItem() instanceof EnergyItems.Tablet)) return;
        long before = energy.getAmount();
        long accepted = Math.min(Chargeable.energy(stack), energy.getCapacity() - before);
        if (accepted > 0 && Chargeable.drain(stack, accepted)) {
            energy.setAmount(before + accepted);
            setChanged();
        }
    }

    private void ignite(ServerLevel level) {
        var stack = getItem(0);
        if (!WorkshopEntity.acceptsFuel(stack)) return;
        int ticks = ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime,
                getLootContext(level), 0);
        if (ticks <= 0) return;
        var remainder = stack.getItem().getCraftingRemainder();
        if (remainder != null) {
            if (!getItem(1).isEmpty()) return;
            setItem(1, remainder.create());
        }
        stack.shrink(1);
        duration = burn = ticks;
        setChanged();
    }

    private void exchange(ServerLevel server) {
        served.clear();
        double spent = 0, received = 0;
        for (var route : network.routes(server, worldPosition)) {
            var tower = route.resolve(server);
            if (tower == null || served.contains(tower)) continue;
            served.add(tower);
            double difference = temperature - tower.temperature();
            if (difference <= 0) continue;
            double offer = difference * 100 * INTERVAL / route.resistance();
            double moved = tower.addHeat(offer * route.efficiency());
            temperature -= moved / route.efficiency() / 100;
            received += moved;
            spent += moved / route.efficiency();
        }
        targets = served.size();
        served.clear();
        delivered = (int)Math.round(received / INTERVAL);
        if (spent > 0) setChanged();
    }

    void tick(ServerLevel server, BlockState state) {
        long now = server.getGameTime();
        // Evaporation valves enforce their own salt switch. Boilers can run on wood alone.
        boolean enabled = JugcraftConfig.isFeatureEnabled("machines")
                && (!electric || JugcraftConfig.isFeatureEnabled("tin"));
        boolean active = state.getValue(LIT);
        if (now >= sampleAt) {
            sampleAt = now + 100;
            ambient = 300 + (server.getBiome(worldPosition).value().getBaseTemperature() - .8F) * 25;
        }
        used = 0;
        paused = !enabled || server.hasNeighborSignal(worldPosition);
        if (paused) {
            delivered = targets = 0;
            scanAt = 0;
        } else {
            if (electric) feedTablet();
            if (now >= scanAt) {
                exchange(server);
                scanAt = now + (targets == 0 ? 20 : INTERVAL);
            }
            // Keep the last few ticks of a fuel item when a tank runs dry.
            if (targets > 0 && temperature < 3000) {
                if (electric) {
                    used = (int)Math.min(setting, Math.min(energy.getAmount(),
                            Math.ceil((3000 - temperature) * 100 / .6)));
                    if (used > 0) {
                        energy.setAmount(energy.getAmount() - used);
                        temperature += .6 * used / 100;
                    }
                } else {
                    if (burn == 0 && !getItem(0).isEmpty()) ignite(server);
                    if (burn > 0) {
                        burn--;
                        used = 1;
                        temperature += 4;
                    }
                }
            }
        }
        temperature -= (temperature - ambient) * 6 / 10015;
        if (used > 0 || (now % 100 == 0 && Math.abs(temperature - ambient) > .01)) setChanged();
        if (active != (used > 0))
            server.setBlock(worldPosition, state.setValue(LIT, used > 0), Block.UPDATE_CLIENTS);
    }

    @Override public int[] getSlotsForFace(@Nullable Direction side) {
        return side == Direction.DOWN ? OUTPUT : side == Direction.UP ? INPUT : BOTH;
    }
    static boolean accepts(boolean electric, ItemStack stack) {
        return electric ? stack.getItem() instanceof EnergyItems.Tablet && Chargeable.energy(stack) > 0
                : WorkshopEntity.acceptsFuel(stack);
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && accepts(electric, stack); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 1 || (electric && Chargeable.energy(stack) == 0);
    }
    @Override public int getContainerSize() { return 2; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override protected HeaterMenu createMenu(int sync, Inventory inventory) {
        return new HeaterMenu(sync, inventory, this, electric);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        setting = Math.clamp(input.getIntOr("rate", 100), 0, MAX_RATE);
        duration = Math.max(0, input.getIntOr("duration", 0));
        burn = Math.clamp(input.getIntOr("burn", 0), 0, duration);
        temperature = input.getDoubleOr("kelvin", 300);
        if (!Double.isFinite(temperature) || temperature < 0 || temperature > 3004) temperature = 300;
        restoring = true;
        try { energy.setAmount(input.getLongOr("je", 0)); }
        finally { restoring = false; }
        scanAt = sampleAt = 0;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putLong("je", energy.getAmount());
        output.putInt("rate", setting);
        output.putInt("duration", duration);
        output.putInt("burn", burn);
        output.putDouble("kelvin", temperature);
    }
}
