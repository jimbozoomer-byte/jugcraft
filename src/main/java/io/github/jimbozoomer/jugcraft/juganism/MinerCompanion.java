package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

final class MinerCompanion extends Item implements EnergyItems.Reservoir {
    static final long FARE = 80_000_000L;
    MinerCompanion(Properties properties) { super(properties.stacksTo(1)); }
    @Override public long baseCapacity() { return FARE * 3; }
    @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return width(stack); }
    @Override public int getBarColor(ItemStack stack) { return 0x42e5b1; }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                         Consumer<Component> tooltip, TooltipFlag flag) {
        stored(stack, tooltip);
        var at = stack.get(Juganism.minerTarget);
        if (at != null) tooltip.accept(Component.literal(at.dimension().identifier().getPath() + " " + at.pos().toShortString()));
        tooltip.accept(Component.literal("Sneak-use a miner to link, or a block to sample it."));
    }

    static void bind(ServerPlayer player, ItemStack stack, DigitalMinerEntity miner) {
        if (!stack.is(Juganism.minerCompanion) || !miner.remote(player)) return;
        stack.set(Juganism.minerTarget, GlobalPos.of(miner.getLevel().dimension(), miner.getBlockPos()));
        stack.set(Juganism.minerPlan, MinerPlan.from(miner));
        stack.set(Juganism.minerRevision, miner.revision);
        update(stack, miner);
        player.sendOverlayMessage(Component.literal("Linked miner at " + miner.getBlockPos().toShortString()));
    }

    static DigitalMinerEntity resolve(ServerPlayer player, ItemStack stack) {
        var at = stack.get(Juganism.minerTarget);
        if (at == null || !stack.is(Juganism.minerCompanion)) return null;
        var level = player.level().getServer().getLevel(at.dimension());
        if (level == null || !level.hasChunkAt(at.pos())) return null;
        return level.getBlockEntity(at.pos()) instanceof DigitalMinerEntity miner && miner.remote(player) ? miner : null;
    }

    static void update(ItemStack stack, DigitalMinerEntity miner) {
        int code = miner == null ? 0 : miner.survey.done() ? 40 :
                !miner.enabled && miner.survey.cursor() == 0 ? 10 :
                (miner.enabled ? 20 : 30) + Math.min(9, miner.survey.progress() / 100);
        var model = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (model == null || model.floats().isEmpty() || model.floats().getFirst() != code)
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float)code), List.of(), List.of(), List.of()));
    }

    @Override public void inventoryTick(ItemStack stack, ServerLevel world, Entity entity, @Nullable EquipmentSlot slot) {
        if (entity instanceof ServerPlayer player && slot != null && world.getGameTime() % 10 == 0
                && stack.has(Juganism.minerTarget)) update(stack, resolve(player, stack));
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || player.isSpectator() || !JugcraftConfig.isFeatureEnabled("machines")) return InteractionResult.PASS;
        var world = context.getLevel();
        var pos = context.getClickedPos();
        var stack = context.getItemInHand();
        var state = world.getBlockState(pos);
        if (!player.isShiftKeyDown()) {
            if (world.getBlockEntity(pos) instanceof EnergyCubeEntity)
                return EnergyCubeBlock.transfer(world, pos, player, context.getClickedFace(), stack);
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (state.getBlock() instanceof DigitalMinerBlock) {
            var miner = DigitalMinerBlock.master(state, world, pos);
            if (miner == null || !miner.permitted(server) || !miner.remote(server)) return InteractionResult.FAIL;
            bind(server, stack, miner);
        } else if (state.getBlock().asItem() instanceof BlockItem sample) {
            var plan = stack.getOrDefault(Juganism.minerPlan, MinerPlan.DEFAULT);
            var next = plan.append(new MinerPlan.Rule(sample, ""));
            stack.set(Juganism.minerPlan, next);
            server.sendOverlayMessage(Component.literal(next == plan ? "Already sampled or draft full" :
                    "Draft + " + sample.getDefaultInstance().getHoverName().getString()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) {
            var miner = resolve(server, server.getItemInHand(hand));
            if (miner == null) server.sendOverlayMessage(Component.literal("No accessible, loaded miner. Sneak-use your miner to link."));
            else open(server, miner, hand);
        }
        return InteractionResult.SUCCESS;
    }

    static void open(ServerPlayer player, DigitalMinerEntity miner, @Nullable InteractionHand hand) {
        if (hand == null ? !miner.stillValid(player) : resolve(player, player.getItemInHand(hand)) != miner) return;
        player.openMenu(new ExtendedMenuProvider<BlockPos>() {
            @Override public Component getDisplayName() {
                return Component.literal(hand == null ? "Miner configuration" : "Digital Miner Companion");
            }
            @Override public BlockPos getScreenOpeningData(ServerPlayer viewer) { return miner.getBlockPos(); }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player viewer) {
                return new CompanionMenu(id, inv, miner, hand);
            }
        });
    }
}
