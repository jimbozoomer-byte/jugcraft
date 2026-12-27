package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.juganism.GeneratorFuel.Fuel;
import io.github.jimbozoomer.jugcraft.juganism.LargeGeneratorBlock.Kind;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/** Scale throughput with the tank level, keeping the energy in each mB constant. */
final class LargeGeneratorFuel extends SingleFluidStorage {
    static final long MB = FluidNetworks.DROPLETS_PER_MB;
    static final int HEAT_PER_MB = 100;
    private static final int MAX_SOLID = 32_767;
    static final int MAX_CREDIT = MAX_SOLID * HEAT_PER_MB;
    private static final FluidVariant LAVA = FluidVariant.of(Fluids.LAVA);
    private final LargeGeneratorEntity owner;
    private final Kind kind;
    int credit;
    int creditRate;
    boolean blocked;

    LargeGeneratorFuel(LargeGeneratorEntity owner, Kind kind) {
        this.owner = owner;
        this.kind = kind;
    }

    static Fuel gas(FluidVariant fluid) {
        return GeneratorFuel.fuel(Juganism.Station.GAS, fluid);
    }

    private static boolean accepts(Kind kind, FluidVariant variant) {
        return kind == Kind.GAS ? gas(variant) != Fuel.NONE : kind == Kind.HEAT && variant.equals(LAVA);
    }

    static boolean accepts(Kind kind, ItemStack stack) {
        StoredFluid stored = stack.get(JugcraftFluids.STORED_FLUID);
        if (stored != null)
            return Block.byItem(stack.getItem()) instanceof TankBlock tank && stored.amount() > 0
                    && stored.amount() <= tank.capacity && accepts(kind, stored.variant());
        return kind == Kind.HEAT && (stack.is(Items.LAVA_BUCKET) || WorkshopEntity.acceptsFuel(stack));
    }

    @Override protected boolean canInsert(FluidVariant offered) { return accepts(kind, offered); }
    @Override protected long getCapacity(FluidVariant offered) { return kind.volume * MB; }
    @Override protected void onFinalCommit() { owner.setChanged(); }

    int millibuckets() { return (int)(amount / MB); }
    int powerLimit() {
        if (amount < MB) return creditRate;
        double fill = (double)amount / getCapacity();
        if (kind == Kind.HEAT) return lavaRate(fill);
        return gasRate(fill, gas(variant).rate);
    }

    static int lavaRate(double fill) { return 1_000 * (int)Math.pow(10, 2 * fill); }

    static int gasRate(double fill, int rate) {
        int ticks = (int)Math.ceil(GeneratorFuel.MAX_BURN * fill);
        int boosted = (int)(ticks * (1 + 63 * fill * fill * fill));
        return boosted * rate;
    }

    /** Transfer one container, leaving surplus in the returned tank. Solids never turn into extractable lava. */
    void refuel(ServerLevel world) {
        blocked = false;
        var stack = owner.getItem(0);
        if (stack.isEmpty() || amount == getCapacity() || !accepts(kind, stack)) return;
        StoredFluid stored = stack.get(JugcraftFluids.STORED_FLUID);
        if (stored != null || stack.is(Items.LAVA_BUCKET)) {
            var incoming = stored == null ? LAVA : stored.variant();
            if (amount > 0 && !variant.equals(incoming)) {
                blocked = true;
                return;
            }
            long available = stored == null ? 1_000 * MB : stored.amount();
            long take = Math.min(available, getCapacity() - amount);
            if (stored == null && take != available) return;
            ItemStack result = stored == null ? new ItemStack(Items.BUCKET) : stack.copyWithCount(1);
            if (take == available) result.remove(JugcraftFluids.STORED_FLUID);
            else result.set(JugcraftFluids.STORED_FLUID, new StoredFluid(incoming, available - take));
            if (!consume(stack, result)) return;
            amount += take;
            variant = incoming;
        } else if (amount < MB && credit == 0) {
            int units = ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime,
                    owner.fuelContext(world), 0) / 20;
            var rest = stack.getItem().getCraftingRemainder();
            if (units <= 0 || !consume(stack, rest == null ? ItemStack.EMPTY : rest.create())) return;
            credit = Math.min(units, MAX_SOLID) * HEAT_PER_MB;
            creditRate = 1_000;
        }
    }

    private boolean consume(ItemStack input, ItemStack rest) {
        if (!rest.isEmpty()) {
            var slot = owner.getItem(1);
            if (!slot.isEmpty() && (!ItemStack.isSameItemSameComponents(slot, rest)
                    || slot.getCount() + rest.getCount() > owner.getMaxStackSize(slot))) {
                blocked = true;
                return false;
            }
            if (slot.isEmpty()) owner.setItem(1, rest);
            else slot.grow(rest.getCount());
        }
        input.shrink(1);
        owner.setChanged();
        return true;
    }

    int burn(int room) {
        if (room <= 0) return 0;
        int rate = kind == Kind.HEAT ? 1_000 : gas(variant).rate;
        int limit = Math.min(room, credit > 0 && rate != creditRate ? creditRate : powerLimit());
        if (amount >= MB && limit > credit && (credit == 0 || rate == creditRate)) {
            int unit = kind == Kind.HEAT ? HEAT_PER_MB : gas(variant).energy;
            int used = Math.min(millibuckets(), Math.ceilDiv(limit - credit, unit));
            amount -= used * MB;
            if (amount == 0) variant = FluidVariant.blank();
            credit += used * unit;
            creditRate = rate;
        }
        int delivered = Math.min(credit, limit);
        credit -= delivered;
        if (credit == 0) creditRate = 0;
        return delivered;
    }

    void save(ValueOutput out) {
        writeValue(out);
        out.putInt("paid", credit);
        out.putInt("paid_rate", creditRate);
    }

    void load(ValueInput in) {
        readValue(in);
        amount = canInsert(variant) ? Math.clamp(amount, 0L, getCapacity()) : 0;
        if (amount == 0) variant = FluidVariant.blank();
        credit = Math.clamp(in.getIntOr("paid", 0), 0, MAX_CREDIT);
        creditRate = credit == 0 ? 0 : Math.clamp(in.getIntOr("paid_rate", 1), 1, 1_000);
    }
}
