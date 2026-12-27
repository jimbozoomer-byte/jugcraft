package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.List;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** MM solar trough. Water pays per conversion tick, coolant pays only for whole mB of heat removed. */
public final class SolarHeatEntity extends BaseContainerBlockEntity
        implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    public static final int TANK = 24_000_000, BUFFER = LargeGeneratorEntity.BUFFER;
    public static final int TARGET = 1_400, RATED = 242_820, WEAR = 50_000, WATER = 100;
    private static final int AMBIENT = 300, CAPACITY = 10_000, ENTHALPY = SteamPlant.HEAT_PER_SODIUM;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final int[] MIRRORS = {0, 1, 2, 3}, NONE = {};
    public enum Status { HEATING, GENERATING, FULL, PAUSED, SHADE, NIGHT, ADD_WATER, ADD_SODIUM, DRAIN, PANELS, DISABLED }

    record Contents(long water, long cold, long hot, double temperature, double wear) {
        private static final Codec<Long> AMOUNT = Codec.LONG.validate(n -> n >= 0 && n <= TANK * MB
                ? com.mojang.serialization.DataResult.success(n)
                : com.mojang.serialization.DataResult.error(() -> "Invalid solar reservoir"));
        static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                AMOUNT.fieldOf("water").forGetter(Contents::water),
                AMOUNT.fieldOf("cold").forGetter(Contents::cold),
                AMOUNT.fieldOf("hot").forGetter(Contents::hot),
                Codec.doubleRange(AMBIENT, 400_000).fieldOf("temperature").forGetter(Contents::temperature),
                Codec.doubleRange(0, 1).fieldOf("wear").forGetter(Contents::wear)
        ).apply(i, Contents::new));
        static final Contents EMPTY = new Contents(0, 0, 0, AMBIENT, 0);
    }

    final class Tank extends SingleFluidStorage {
        private final FluidVariant resource;
        private final boolean outlet;

        Tank(FluidVariant resource, boolean outlet) {
            this.resource = resource;
            this.outlet = outlet;
        }
        @Override public boolean supportsInsertion() { return !outlet && enabled() && !isRemoved(); }
        @Override protected boolean canInsert(FluidVariant key) { return supportsInsertion() && resource.equals(key); }
        @Override public boolean supportsExtraction() { return outlet && !isRemoved(); }
        @Override protected boolean canExtract(FluidVariant key) { return supportsExtraction() && resource.equals(key); }
        @Override protected long getCapacity(FluidVariant key) { return TANK * MB; }
        @Override protected void onFinalCommit() { setChanged(); }
        int millibuckets() { return (int)(amount / MB); }
        void store(long droplets) {
            amount = droplets;
            variant = amount == 0 ? FluidVariant.blank() : resource;
        }
    }

    final Tank water = new Tank(FluidVariant.of(Fluids.WATER), false);
    final Tank cold = new Tank(FluidVariant.of(PetroFluids.GASES.get("sodium").fluid()), false);
    final Tank hot = new Tank(FluidVariant.of(PetroFluids.GASES.get("superheated_sodium").fluid()), true);
    final CombinedStorage<FluidVariant, Tank> manual = new CombinedStorage<>(List.of(water, cold, hot));
    final SimpleEnergyStorage energy = new SimpleEnergyStorage(BUFFER, 0, BUFFER, this::setChanged);
    private NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    private int mask;
    private double wear;
    private boolean sampled;
    double temperature = AMBIENT, light;
    int generation, sent, converted, visible;
    Status status = Status.PANELS;

    SolarHeatEntity(BlockPos pos, BlockState state) { super(Juganism.solarHeatType, pos, state); }

    static boolean enabled() {
        return JugcraftConfig.isFeatureEnabled("machines") && JugcraftConfig.isFeatureEnabled("salt")
                && JugcraftConfig.isFeatureEnabled("silver");
    }

    public int panelMask() { return mask; }
    public static float tilt(Direction front, long time) {
        if (front.getAxis() != Direction.Axis.X) return 0;
        long day = Math.floorMod(time, 24_000);
        // Follow the sun across the sky and return slowly through the night.
        return (front == Direction.EAST ? 1 : -1) * (30 - Math.min(day, 24_000 - day) / 200F);
    }

    private void sample(ServerLevel world, Direction front) {
        sampled = true;
        visible = 0;
        light = 0;
        if (!world.dimensionType().hasSkyLight() || !world.isBrightOutside()) return;
        BlockPos top = worldPosition.above(6);
        for (var cell : BlockPos.betweenClosed(top.offset(-2, 0, -2), top.offset(2, 0, 2)))
            if (SolarGeneratorEntity.exposed(world, cell)) visible++;
        double sun = Math.max(0, Math.sin(Math.PI * Math.floorMod(world.getOverworldClockTime(), 24000) / 12000));
        light = visible / 25.0 * sun * (front.getAxis() == Direction.Axis.X ? sun : .12);
        if (world.isRaining()) light *= world.isThundering() ? .2 : .5;
    }

    private void panels(ServerLevel world, BlockState state) {
        int next = 0;
        for (int slot : MIRRORS) if (getItem(slot).is(Juganism.reflector)) next |= 1 << slot;
        if (next != mask) {
            if (mask == 0) sampled = false;
            mask = next;
            world.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private void age(ServerLevel world) {
        if (mask == 0 || temperature <= WEAR) return;
        wear += (temperature - WEAR) * 5e-7;
        if (wear < 1) return;
        wear -= 1;
        for (int slot : MIRRORS) {
            var stack = getItem(slot);
            if (stack.is(Juganism.reflector)) stack.hurtAndBreak(1, world, null, item -> {});
        }
        setChanged();
    }

    // Form the complete order before touching a tank. No partial mB, voided coolant or rounding up.
    private Status convert() {
        if (temperature <= TARGET) {
            if (mask == 0) return Status.PANELS;
            if (light > 0) return Status.HEATING;
            return visible == 0 && level != null && level.isBrightOutside() ? Status.SHADE : Status.NIGHT;
        }
        if (water.millibuckets() < WATER) return Status.ADD_WATER;
        if (cold.millibuckets() == 0) return Status.ADD_SODIUM;
        int capacity = (int)((TANK * MB - hot.amount) / MB);
        if (capacity == 0) return Status.DRAIN;
        double excess = temperature - TARGET;
        double rate = ENTHALPY * WATER * (5.0 / 3) * excess / (RATED - TARGET);
        int volume = (int)Math.min(cold.millibuckets(), Math.min(capacity,
                Math.min(excess * CAPACITY / ENTHALPY, (BUFFER - energy.getAmount()) / rate)));
        if (volume == 0) return energy.getAmount() > BUFFER - rate ? Status.FULL : Status.HEATING;
        int power = (int)(volume * rate);
        if (power <= 0) return Status.HEATING;
        water.store(water.amount - WATER * MB);
        cold.store(cold.amount - volume * MB);
        hot.store(hot.amount + volume * MB);
        temperature -= volume * (double)ENTHALPY / CAPACITY;
        energy.setAmount(energy.getAmount() + power);
        converted = volume;
        generation = power;
        return Status.GENERATING;
    }

    void tick(ServerLevel world, BlockState state) {
        generation = sent = converted = 0;
        var block = (SolarHeatBlock)state.getBlock();
        boolean active = false;
        panels(world, state);
        if (!enabled()) status = Status.DISABLED;
        else {
            if (energy.getAmount() > 0) {
                var tool = getItem(4);
                if (!tool.isEmpty()) {
                    sent = (int)Chargeable.charge(tool, energy.getAmount());
                    if (sent > 0) {
                        energy.setAmount(energy.getAmount() - sent);
                        setChanged();
                    }
                }
                if (energy.getAmount() > 0) sent += block.export(world, this, state, BUFFER - sent);
            }
            if (mask != 0 && (!sampled || (world.getGameTime() + worldPosition.asLong()) % 20 == 0))
                sample(world, state.getValue(HORIZONTAL_FACING));
            boolean paused = world.hasNeighborSignal(worldPosition);
            int mirrors = Integer.bitCount(mask);
            double before = temperature;
            active = !paused && energy.getAmount() < BUFFER && mirrors > 0 && light > 0;
            if (active) temperature += 15 * mirrors * light;
            // Two conductive sides. The MM shell adds 100 insulation and 5 inverse conduction.
            temperature -= 2 * (temperature - AMBIENT) / 10105;
            if (temperature < AMBIENT + .001) temperature = AMBIENT;
            status = paused ? Status.PAUSED : energy.getAmount() >= BUFFER ? Status.FULL : convert();
            if (temperature != before) world.blockEntityChanged(worldPosition);
            age(world);
            active |= generation > 0;
        }
        if (state.getValue(LIT) != active) {
            world.setBlock(worldPosition, state.setValue(LIT, active), Block.UPDATE_CLIENTS);
            block.light(world, worldPosition, state, active);
        }
    }

    @Override public int[] getSlotsForFace(@Nullable Direction side) { return side == Direction.DOWN ? NONE : MIRRORS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && slot < 4 && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 4 ? stack.getItem() instanceof Chargeable && stack.getCount() == 1
                : slot >= 0 && slot < 4 && stack.is(Juganism.reflector);
    }
    @Override public int getContainerSize() { return 5; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return Juganism.solarHeat.getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public boolean stillValid(Player actor) {
        return super.stillValid(actor) && Juganism.canModify(actor, actor.level(), worldPosition, Direction.UP, ItemStack.EMPTY);
    }
    @Override protected @Nullable AbstractContainerMenu createMenu(int sync, Inventory inventory) {
        return stillValid(inventory.player) ? new SolarHeatMenu(sync, inventory, this) : null;
    }

    private Contents contents() { return new Contents(water.amount, cold.amount, hot.amount, temperature, wear); }
    private void restore(Contents state) {
        water.store(state.water);
        cold.store(state.cold);
        hot.store(state.hot);
        temperature = state.temperature;
        wear = state.wear;
        sampled = false;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putLong("je", energy.getAmount());
        out.store("reservoir", Contents.CODEC, contents());
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        mask = in.getIntOr("panels", 0) & 15;
        items = NonNullList.withSize(5, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        energy.setAmount(in.getLongOr("je", 0));
        restore(in.read("reservoir", Contents.CODEC).orElse(Contents.EMPTY));
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        var stored = contents();
        if (!stored.equals(Contents.EMPTY)) builder.set(Juganism.solarHeatContents, stored);
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        restore(components.getOrDefault(Juganism.solarHeatContents, Contents.EMPTY));
        // Only a newly crafted unit carries a container. On break, installed mirrors drop separately.
        var fitted = components.get(DataComponents.CONTAINER);
        if (fitted != null) fitted.copyInto(items);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putInt("panels", mask);
        return tag;
    }
}
