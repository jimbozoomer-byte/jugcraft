package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Shared equipment and private ownership of the two three-block MM antennas. */
abstract class AntennaEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    final SimpleEnergyStorage energy;
    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    @Nullable UUID owner;
    private long lastPulse = Long.MIN_VALUE;

    AntennaEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int maxExtract) {
        super(type, pos, state);
        energy = new SimpleEnergyStorage(capacity, capacity, maxExtract, this::wake);
    }

    final void pulse(ServerLevel world) {
        if (lastPulse == world.getGameTime()) return;
        lastPulse = world.getGameTime();
        transfer(world);
    }

    abstract void transfer(ServerLevel world);

    boolean assign(ServerPlayer player) {
        if (!Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
        if (owner == null) {
            owner = player.getUUID();
            wake();
        }
        return owner.equals(player.getUUID());
    }

    @Override public boolean stillValid(Player player) {
        return player.getUUID().equals(owner) && level == player.level() && Container.stillValidBlockEntity(this, player)
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }

    final boolean permitted(ServerLevel world) {
        return owner != null && !isRemoved() && world.getBlockEntity(worldPosition) == this
                && JugcraftConfig.isFeatureEnabled("machines") && LandRegistry.mayBuildFor(owner, world, worldPosition)
                && !TownProtection.shieldsBlock(world, worldPosition);
    }

    final void wake() {
        setChanged();
        if (level instanceof ServerLevel world && !isRemoved())
            world.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    @Override public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, stack);
        wake();
    }

    final boolean readyToSupply() {
        return energy.getAmount() < energy.getCapacity() && Chargeable.energy(getItem(0)) > 0;
    }
    final void feed(int rate) {
        if (!readyToSupply()) return;
        var source = getItem(0);
        long input = Math.min(Math.min(rate, Chargeable.energy(source)), energy.getCapacity() - energy.getAmount());
        if (input > 0 && Chargeable.drain(source, input)) {
            energy.setAmount(energy.getAmount() + input);
            setChanged();
        }
    }

    @Override public int getContainerSize() { return 2; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        energy.setAmount(input.getLongOr("je", 0));
        items = NonNullList.withSize(2, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
        output.putLong("je", energy.getAmount());
        ContainerHelper.saveAllItems(output, items);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (energy.getAmount() != 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
    }
}
