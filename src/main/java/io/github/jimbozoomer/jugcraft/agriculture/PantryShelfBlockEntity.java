package io.github.jimbozoomer.jugcraft.agriculture;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Six fixed positions, in model order. Older saves have a shorter, packed list of jars. */
public class PantryShelfBlockEntity extends BlockEntity {
	public static final int SLOTS = 6;
	private final List<ItemStack> items = new ArrayList<>(java.util.Collections.nCopies(SLOTS, ItemStack.EMPTY));

	public PantryShelfBlockEntity(BlockPos pos, BlockState state) {
		super(JugcraftAgriculture.PANTRY_SHELF_ENTITY, pos, state);
	}

	public List<ItemStack> contents() {
		return List.copyOf(items);
	}

	public int count() {
		int count = 0;
		for (var item : items) if (!item.isEmpty()) count++;
		return count;
	}

	// Repeated clicks fill nearby spaces along the same board first. Removing one never
	// shifts the other objects. A click in a gap can still reach the nearest displayed item.
	private int nearest(int aimed, boolean empty) {
		int best = -1, distance = Integer.MAX_VALUE;
		for (int i = 0; i < SLOTS; i++) {
			if (items.get(i).isEmpty() != empty) continue;
			int dx = i % 3 - aimed % 3, dy = i / 3 - aimed / 3;
			int d = dx * dx + 5 * dy * dy;
			if (d < distance) {
				best = i;
				distance = d;
			}
		}
		return best;
	}

	public boolean store(ItemStack stack) {
		return store(stack, 0);
	}

	public boolean store(ItemStack stack, int aimed) {
		int slot = nearest(aimed, true);
		if (slot < 0 || stack.isEmpty()) return false;
		items.set(slot, stack.copyWithCount(1));
		changed();
		return true;
	}

	public ItemStack take(int aimed) {
		int slot = nearest(aimed, false);
		if (slot < 0) return ItemStack.EMPTY;
		ItemStack result = items.set(slot, ItemStack.EMPTY);
		changed();
		return result;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null) {
			for (ItemStack jar : items) {
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), jar);
			}
			java.util.Collections.fill(items, ItemStack.EMPTY);
		}
	}

	private void changed() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		java.util.Collections.fill(items, ItemStack.EMPTY);
		input.read("jars", ItemStack.OPTIONAL_CODEC.listOf()).ifPresent(list -> {
			for (int i = 0; i < Math.min(SLOTS, list.size()); i++) items.set(i, list.get(i));
		});
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("jars", ItemStack.OPTIONAL_CODEC.listOf(), items);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveCustomOnly(registries);
	}
}
