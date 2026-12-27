package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Moving a controller and upgrading it are explicit operations. Ordinary breaking still drops cargo once. */
final class PackedMiner extends BlockItem {
    PackedMiner(DigitalMinerBlock block, Properties properties) { super(block, properties.useBlockDescriptionPrefix()); }
    @Override public boolean canFitInsideContainerItems() { return false; }

    static boolean safe(ServerPlayer player, DigitalMinerEntity miner) {
        if (!miner.remote(player) || !(miner.getLevel() instanceof ServerLevel world)) return false;
        var shape = DigitalMinerBlock.SHELL.shape();
        var base = miner.getBlockPos();
        var state = miner.getBlockState();
        var facing = state.getValue(HORIZONTAL_FACING);
        for (int i = 0; i < shape.size(); i++) {
            var pos = shape.partPos(base, facing, i);
            if (!ClaimTransfers.allowed(world, base, pos) || !Authority.mayChange(world, player, pos)) return false;
            var cell = world.getBlockState(pos);
            if (!cell.is(state.getBlock()) || cell.getValue(DigitalMinerBlock.PART) != i
                    || cell.getValue(HORIZONTAL_FACING) != facing) return false;
        }
        return true;
    }

    static InteractionResult pack(ServerPlayer player, DigitalMinerEntity miner) {
        if (miner.enabled || !player.getMainHandItem().isEmpty() || !safe(player, miner)) {
            player.sendOverlayMessage(Component.literal("Stop the miner and check access to all 18 blocks."));
            return InteractionResult.FAIL;
        }
        var stack = new ItemStack(miner.getBlockState().getBlock());
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(Juganism.personalOwner, player.getUUID());
        stack.set(Juganism.minerPlan, MinerPlan.from(miner));
        if (!miner.visits.isEmpty()) stack.set(Juganism.minerVisits, miner.visits);
        if (miner.hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, miner.getName());
        Chargeable.setEnergy(stack, miner.energy().getAmount());
        var contents = miner.getItems();
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
        miner.setItems(NonNullList.withSize(miner.getContainerSize(), ItemStack.EMPTY));
        if (!player.level().removeBlock(miner.getBlockPos(), false)) {
            miner.setItems(contents);
            return InteractionResult.FAIL;
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return InteractionResult.SUCCESS;
    }

    static void unpack(ServerPlayer player, ServerLevel world, DigitalMinerEntity miner, ItemStack stack) {
        miner.assign(player);
        miner.visits = stack.getOrDefault(Juganism.minerVisits, java.util.List.of());
        var plan = stack.get(Juganism.minerPlan);
        if (plan != null) miner.install(world, plan);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(miner.getItems());
        miner.energy().setAmount(Chargeable.energy(stack));
        miner.setChanged();
    }

    static boolean accepts(CraftingInput input) {
        if (input.size() != 9) return false;
        var donor = input.getItem(4);
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            var part = input.getItem(i);
            if (Chargeable.energy(part) != 0 || part.has(DataComponents.CONTAINER) || part.has(Juganism.personalOwner)) return false;
        }
        return donor.is(Juganism.energyTablet) || donor.is(Juganism.digitalMiner.asItem());
    }

    static ItemStack upgrade(CraftingInput input, ItemStack result) {
        if (!accepts(input)) return ItemStack.EMPTY;
        var donor = input.getItem(4);
        result.copyFrom(DataComponents.CUSTOM_NAME, donor);
        result.copyFrom(JugcraftTools.ENERGY, donor);
        if (donor.is(Juganism.digitalMiner.asItem())) {
            result.copyFrom(Juganism.personalOwner, donor);
            result.copyFrom(Juganism.minerPlan, donor);
            result.copyFrom(DataComponents.CONTAINER, donor);
            if (donor.has(DataComponents.CONTAINER)) result.set(DataComponents.MAX_STACK_SIZE, 1);
        }
        return result;
    }
}
