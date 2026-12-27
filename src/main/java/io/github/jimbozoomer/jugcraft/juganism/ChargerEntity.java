package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import eu.pb4.trinkets.api.TrinketsApi;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** A private sink for a shared frequency. Receiver transfers commit both ends or neither. */
public final class ChargerEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    private static final EquipmentSlot[] FIRST = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.OFFHAND, EquipmentSlot.MAINHAND};
    public enum Status { UNLINKED, STOPPED, NO_TARGET, EMPTY, READY, FEEDING, CHARGING, PROTECTED }
    final QuantumCharger machine;
    private UUID owner;
    final QuantumFlow.Connection connection = new QuantumFlow.Connection();
    void join() {
        connection.join(wireless ? link() : null, machine.pad() ? QuantumFlow.PAD : machine.tier);
    }
    private int frequency = -1, control;
    private boolean wireless;
    private long lastTime = Long.MIN_VALUE, lastAmount;
    final SimpleEnergyStorage reserve = new SimpleEnergyStorage(QuantumCharger.RESERVE, QuantumCharger.RESERVE,
            QuantumCharger.RESERVE, this::setChanged) {
        @Override public boolean supportsInsertion() {
            return machine.pad() && !wireless && level instanceof ServerLevel world && permitted(world);
        }
        @Override public long insert(long amount, TransactionContext tx) {
            return supportsInsertion() ? super.insert(amount, tx) : 0;
        }
        @Override public boolean supportsExtraction() { return !machine.pad(); }
        @Override public long extract(long amount, TransactionContext tx) {
            return supportsExtraction() ? super.extract(amount, tx) : 0;
        }
    };

    ChargerEntity(BlockPos pos, BlockState state) {
        super(Juganism.chargerType, pos, state);
        machine = (QuantumCharger)state.getBlock();
        wireless = !machine.pad();
    }

    boolean assign(ServerPlayer player) {
        if (!Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
        if (owner == null) {
            owner = player.getUUID();
            setChanged();
        }
        return owner.equals(player.getUUID());
    }

    boolean allows(Player player) {
        return player.getUUID().equals(owner) && level == player.level() && Container.stillValidBlockEntity(this, player)
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }

    private boolean permitted(ServerLevel world) {
        return owner != null && !isRemoved() && world.hasChunkAt(worldPosition) && world.getBlockEntity(worldPosition) == this
                && JugcraftConfig.isFeatureEnabled("machines") && LandRegistry.mayBuildFor(owner, world, worldPosition)
                && !TownProtection.shieldsBlock(world, worldPosition);
    }

    @Nullable EnergyStorage port(@Nullable Direction side) {
        return machine.pad() && !wireless && (side == Direction.DOWN || side == output()) ? reserve : null;
    }
    Direction output() { return getBlockState().getValue(machine.facing()).getOpposite(); }
    int frequency() { return frequency; }
    int control() { return control; }
    boolean wireless() { return wireless; }
    @Nullable QuantumStore.Link link() {
        return owner != null && frequency >= 0 && level instanceof ServerLevel world
                ? QuantumStore.get(world).link(new QuantumStore.Key(owner, frequency)) : null;
    }
    long recent(ServerLevel world) { return world.getGameTime() - 5 < lastTime ? lastAmount : 0; }

    void configure(int channel, boolean remote, int redstone, Direction out) {
        if (!(level instanceof ServerLevel world) || channel < -1 || channel > 15 || redstone < 0 || redstone > 2) return;
        frequency = channel;
        control = redstone;
        boolean changedMode = wireless != remote;
        wireless = !machine.pad() || remote;
        if (!machine.pad() && out != output())
            world.setBlock(worldPosition, getBlockState().setValue(machine.facing(), out.getOpposite()), Block.UPDATE_ALL);
        if (machine.pad() && changedMode) EnergyNetworks.invalidate(world);
        join();
        lastTime = Long.MIN_VALUE;
        setChanged();
        world.scheduleTick(worldPosition, machine, 1);
    }

    private boolean stopped(ServerLevel world) {
        return control != 0 && world.hasNeighborSignal(worldPosition) != (control == 1);
    }

    private @Nullable EnergyStorage target(ServerLevel world) {
        Direction side = output();
        BlockPos dest = worldPosition.relative(side);
        if (!world.hasChunkAt(dest) || !ClaimTransfers.allowed(world, worldPosition, dest)
                || !LandRegistry.mayBuildFor(owner, world, dest) || TownProtection.shieldsBlock(world, dest)) return null;
        var other = EnergyStorage.SIDED.find(world, dest, side.getOpposite());
        return other != null && other.supportsInsertion() ? other : null;
    }

    Status status(ServerLevel world) {
        if (!permitted(world)) return Status.PROTECTED;
        if (stopped(world)) return Status.STOPPED;
        var link = link();
        if (wireless && link == null) return Status.UNLINKED;
        if (!machine.pad() && target(world) == null) return Status.NO_TARGET;
        if (recent(world) > 0) return machine.pad() ? Status.CHARGING : Status.FEEDING;
        if (wireless ? link.power.getAmount() == 0 && (machine.pad() || reserve.getAmount() == 0)
                : reserve.getAmount() == 0) return Status.EMPTY;
        return Status.READY;
    }

    private long feed(ServerLevel world) {
        if (frequency < 0 || !permitted(world) || stopped(world)) return 0;
        var link = link();
        if (link == null || link.sending || (reserve.getAmount() == 0 && link.power.getAmount() == 0)) return 0;
        var target = target(world);
        if (target == null || target.transferIdentity() == link.power) return 0;
        // A charged crafting ingredient is spent first. Never make two deposits past a machine's per-call limit.
        var from = reserve.getAmount() > 0 ? reserve : link.power;
        link.sending = true;
        try {
            long amount = EnergyNetworks.move(from, target, machine.rate());
            if (from == link.power) link.flow.delivered(machine.tier, amount);
            return amount;
        } finally {
            link.sending = false;
        }
    }

    void pulse(ServerLevel world) {
        if (!machine.pad()) {
            long moved = feed(world);
            if (moved > 0) record(world, moved);
            if (frequency >= 0) world.scheduleTick(worldPosition, machine, moved > 0 ? 1 : 10);
        }
        boolean lit = recent(world) > 0;
        if (lit && machine.pad()) world.scheduleTick(worldPosition, machine, 5);
        if (getBlockState().getValue(LIT) != lit)
            world.setBlock(worldPosition, getBlockState().setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    private void record(ServerLevel world, long amount) {
        lastAmount = lastTime == world.getGameTime() ? lastAmount + amount : amount;
        lastTime = world.getGameTime();
    }

    private long available(ServerLevel world) {
        if (!machine.pad() || !permitted(world) || stopped(world)) return 0;
        if (!wireless) return reserve.getAmount();
        var link = link();
        return link == null || link.sending ? 0 : link.power.getAmount();
    }

    private void debit(ServerLevel world, long used) {
        if (wireless) link().pay(used);
        else {
            reserve.setAmount(reserve.getAmount() - used);
            setChanged();
        }
        record(world, used);
        if (!getBlockState().getValue(LIT)) {
            world.setBlock(worldPosition, getBlockState().setValue(LIT, true), Block.UPDATE_CLIENTS);
            world.scheduleTick(worldPosition, machine, 5);
        }
    }

    long dock(ServerLevel world, long requested) {
        long used = Math.min(requested, Math.min(QuantumCharger.PLAYER_LIMIT, available(world)));
        if (used <= 0) return 0;
        debit(world, used);
        return used;
    }

    long charge(ServerLevel world, ServerPlayer player, long maximum) {
        long budget = Math.min(QuantumCharger.PLAYER_LIMIT, Math.min(available(world), maximum));
        if (budget <= 0) return 0;
        long used = chargePlayer(player, budget, true, true, true);
        if (used > 0) debit(world, used);
        return used;
    }

    static long chargePlayer(ServerPlayer player, long budget, boolean armor, boolean bags, boolean accessories) {
        long used = 0;
        for (var slot : FIRST) {
            boolean hand = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
            if (hand ? !bags : !armor) continue;
            used += Chargeable.charge(player.getItemBySlot(slot), budget - used);
            if (used >= budget) break;
        }
        var inventory = player.getInventory();
        if (bags) {
            for (int i = 0; i < 36 && used < budget; i++)
                if (i != inventory.getSelectedSlot()) used += Chargeable.charge(inventory.getItem(i), budget - used);
        }
        if (accessories && used < budget) {
            long[] left = {budget - used};
            TrinketsApi.getAttachment(player).forEach((slot, stack) -> {
                if (left[0] > 0 && !slot.cosmetic() && slot.canApplyEffects())
                    left[0] -= Chargeable.charge(stack, left[0]);
            });
            used = budget - left[0];
        }
        if (used > 0) inventory.setChanged();
        return used;
    }

    @Override public Component getDisplayName() { return machine.getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return allows(player) ? new ChargerMenu(machine, id, inventory, this) : null;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
        output.putInt("channel", frequency);
        output.putInt("mode", mode());
        output.putLong("reserve", reserve.getAmount());
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        frequency = Math.clamp(input.getIntOr("channel", -1), -1, 15);
        restore(input.getIntOr("mode", 0), input.getLongOr("reserve", 0));
    }
    private int mode() { return control + (machine.pad() && wireless ? 3 : 0); }
    private void restore(int mode, long charge) {
        control = Math.clamp(mode, 0, 5) % 3;
        wireless = !machine.pad() || mode >= 3;
        reserve.setAmount(charge);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (mode() != 0) builder.set(Juganism.chargerMode, mode());
        if (reserve.getAmount() > 0) builder.set(JugcraftTools.ENERGY, reserve.getAmount());
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        restore(components.getOrDefault(Juganism.chargerMode, 0), components.getOrDefault(JugcraftTools.ENERGY, 0L));
    }
}
