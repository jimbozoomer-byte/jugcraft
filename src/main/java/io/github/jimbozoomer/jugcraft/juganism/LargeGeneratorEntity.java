package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.juganism.LargeGeneratorBlock.Kind;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class LargeGeneratorEntity extends BaseContainerBlockEntity
        implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    public static final int BUFFER = 256_600_000;
    private static final int[] FEED = {0}, RETURN = {1}, NONE = {};
    public enum Status { WAITING, GENERATING, FULL, PAUSED, BLOCKED, PARTIAL, DISABLED }
    final LargeGeneratorBlock machine;
    final LargeGeneratorFuel tank;
    final SimpleEnergyStorage energy;
    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    int passive = -1;
    WindTowerBlock.Wind wind = WindTowerBlock.Wind.CLEAR;
    int generation, sent;
    Status status = Status.WAITING;

    LargeGeneratorEntity(BlockPos pos, BlockState state) {
        super(state.getBlock() instanceof WindTowerBlock ? Juganism.windTowerType : Juganism.largeGeneratorType, pos, state);
        machine = (LargeGeneratorBlock)state.getBlock();
        tank = new LargeGeneratorFuel(this, machine.kind);
        energy = new SimpleEnergyStorage(BUFFER, 0, machine.kind.rate, this::setChanged);
    }

    LootContext fuelContext(ServerLevel level) { return getLootContext(level); }

    // Only the 54 touching faces count. Scan loaded neighbours once per second, staggered by position.
    private int ambient(ServerLevel world) {
        int heat = world.dimension().equals(Level.NETHER) ? 750 : 0;
        var probe = new BlockPos.MutableBlockPos();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int distance = Math.abs(x) == 2 ? 1 : 0;
            if (Math.abs(z) == 2) distance++;
            if (distance > 1) continue;
            for (int y = -1; y <= 3; y++) {
                if ((y == -1 || y == 3) != (distance == 0)) continue;
                probe.setWithOffset(worldPosition, x, y, z);
                if (world.hasChunkAt(probe) && world.getFluidState(probe).is(FluidTags.LAVA)) heat += 350;
            }
        }
        return heat;
    }

    void tick(ServerLevel world, BlockState state) {
        generation = sent = 0;
        if (!JugcraftConfig.isFeatureEnabled("machines")) status = Status.DISABLED;
        else {
            if (energy.getAmount() > 0) {
                var dock = getItem(2);
                if (!dock.isEmpty()) {
                    sent = (int)Chargeable.charge(dock, Math.min(energy.getAmount(), machine.kind.rate));
                    if (sent != 0) {
                        energy.setAmount(energy.getAmount() - sent);
                        setChanged();
                    }
                }
                if (energy.getAmount() > 0) sent += (int)machine.export(world, this, state, machine.kind.rate - sent);
            }
            if (passive < 0 || (world.getGameTime() + worldPosition.asLong()) % 20 == 0) {
                if (machine instanceof WindTowerBlock tower) {
                    wind = tower.sample(world, worldPosition, state);
                    passive = wind == WindTowerBlock.Wind.CLEAR ? WindTowerBlock.output(world, worldPosition) : 0;
                } else passive = machine.kind == Kind.HEAT ? ambient(world) : 0;
            }
            if (world.hasNeighborSignal(worldPosition)) status = Status.PAUSED;
            else if (energy.getAmount() >= BUFFER) status = Status.FULL;
            else {
                int room = BUFFER - (int)energy.getAmount();
                generation = Math.min(passive, room);
                if (machine.kind != Kind.WIND && generation < room) {
                    tank.refuel(world);
                    generation += tank.burn(room - generation);
                }
                if (generation != 0) {
                    energy.setAmount(energy.getAmount() + generation);
                    world.blockEntityChanged(worldPosition);
                    status = Status.GENERATING;
                } else status = tank.blocked ? Status.BLOCKED : tank.amount > 0 ? Status.PARTIAL : Status.WAITING;
            }
        }
        boolean lit = generation > 0;
        if (state.getValue(LIT) != lit) {
            world.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
            machine.light(world, worldPosition, state, lit);
        }
    }

    @Override public int[] getSlotsForFace(@Nullable Direction side) {
        return machine.kind.volume == 0 ? NONE : side == Direction.DOWN ? RETURN : FEED;
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == 0 && side != Direction.DOWN && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 1 && side == Direction.DOWN;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 ? LargeGeneratorFuel.accepts(machine.kind, stack)
                : slot == 2 && stack.getItem() instanceof Chargeable && stack.getCount() == 1;
    }
    @Override public int getContainerSize() { return 3; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return machine.getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public boolean stillValid(Player actor) {
        return super.stillValid(actor) && Juganism.canModify(actor, actor.level(), worldPosition, Direction.UP, ItemStack.EMPTY);
    }
    @Override protected @Nullable AbstractContainerMenu createMenu(int sync, Inventory inventory) {
        return stillValid(inventory.player) ? new LargeGeneratorMenu(sync, inventory, this) : null;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putLong("je", energy.getAmount());
        tank.save(out);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        energy.setAmount(in.getLongOr("je", 0));
        tank.load(in);
        passive = -1;
    }

    // The slots spill normally. Only the controller drop carries the stored fuel and paid JE.
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        long charge = energy.getAmount() + tank.credit;
        if (charge > 0) builder.set(JugcraftTools.ENERGY, charge);
        var stored = StoredFluid.of(tank);
        if (stored != null) builder.set(JugcraftFluids.STORED_FLUID, stored);
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        long total = components.getOrDefault(JugcraftTools.ENERGY, 0L);
        energy.setAmount(total);
        if (total > BUFFER && machine.kind != Kind.WIND) {
            tank.credit = Math.clamp(total - BUFFER, 0, LargeGeneratorFuel.MAX_CREDIT);
            tank.creditRate = 1_000;
        }
        var stored = components.get(JugcraftFluids.STORED_FLUID);
        if (stored != null && stored.amount() > 0 && tank.canInsert(stored.variant())) stored.restore(tank);
    }
}
