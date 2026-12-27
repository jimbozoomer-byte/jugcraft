package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceEffects;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.mixin.OwnerItemTargetAccess;
import io.github.jimbozoomer.jugcraft.tools.EquipmentSettings;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import static io.github.jimbozoomer.jugcraft.juganism.WorkshopGear.Pack;

/** Short, server-directed pulses. Keep unattended collections and buildings safe in every mode. */
final class Flamethrower extends Item {
    enum Mode {
        COMBAT("Combat"), HEAT("Heat"), INFERNO("Inferno");
        final String label;
        Mode(String label) { this.label = label; }
    }
    private static final Mode[] MODES = Mode.values();
    private static final int RANGE = 8, PERIOD = 5;
    Flamethrower(Properties properties) { super(properties.stacksTo(1)); }

    static Mode mode(ItemStack stack) {
        return MODES[Math.floorMod(EquipmentSettings.number(stack, "flame_mode", 0), MODES.length)];
    }
    @Override public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide() && !(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof TankBlock))
            return InteractionResult.PASS;
        return WorkshopGear.refill(ctx, false);
    }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!JugcraftConfig.isFeatureEnabled("machines") || player.isSpectator()) return InteractionResult.FAIL;
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer server) {
                EquipmentSettings.setNumber(stack, "flame_mode", (mode(stack).ordinal() + 1) % MODES.length);
                server.sendOverlayMessage(Component.literal("Flamethrower · " + mode(stack).label));
            }
            return InteractionResult.SUCCESS;
        }
        if (Pack.fuel(stack) <= 0 && !player.hasInfiniteMaterials()) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.literal("Use on a hydrogen tank to refill"));
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72_000; }
    @Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer player)) return;
        if (player.isSpectator() || !player.isAlive() || !JugcraftConfig.isFeatureEnabled("machines")) {
            player.stopUsingItem();
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            int fuel = Pack.fuel(stack);
            if (fuel <= 0) { player.stopUsingItem(); return; }
            Pack.fill(stack, fuel - 1);
        }
        int elapsed = getUseDuration(stack, user) - remaining;
        if (elapsed % PERIOD == 0) pulse(player, stack);
        if (elapsed % 15 == 0)
            level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, .45F, 1.35F);
    }

    private void pulse(ServerPlayer player, ItemStack stack) {
        var world = player.level();
        var mode = mode(stack);
        var start = player.getEyePosition();
        var direction = player.getLookAngle();
        var end = start;
        for (int i = 1; i <= RANGE; i++) {
            var next = start.add(direction.scale(i));
            if (!world.hasChunkAt(BlockPos.containing(next))) break;
            end = next;
        }
        if (start.equals(end)) return;
        var hit = world.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        end = hit.getLocation();
        var entity = ProjectileUtil.getEntityHitResult(player, start, end, new AABB(start, end).inflate(.6),
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && (mode == Mode.HEAT ? e instanceof ItemEntity : e instanceof LivingEntity),
                start.distanceToSqr(end));
        if (entity != null) {
            end = entity.getLocation();
            var target = entity.getEntity();
            if (target instanceof ItemEntity drop) heatDrop(player, stack, drop);
            else if (target instanceof LivingEntity victim && !victim.fireImmune()
                    && Authority.mayStrike(player, victim) && ConcordanceEffects.mayHarm(player, victim)
                    && Authority.mayChange(world, player, victim.blockPosition())
                    && victim.hurtServer(world, world.damageSources().playerAttack(player), 4.0F))
                victim.igniteForSeconds(3);
        } else if (hit.getType() == HitResult.Type.BLOCK && mode != Mode.COMBAT) {
            heatBlock(player, stack, hit, mode);
        }
        double side = player.getMainHandItem() == stack ? .28 : -.28;
        if (player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT) side = -side;
        var first = start.add(direction.scale(Math.min(1.55, start.distanceTo(end))))
                .add(-direction.z * side, -.25, direction.x * side);
        var step = end.subtract(first).scale(.125);
        for (int i = 0; i < 8; i++) {
            var point = first.add(step.scale(i));
            world.sendParticles(mode == Mode.HEAT ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME,
                    point.x, point.y, point.z, 2, .065, .065, .065, .015);
        }
    }

    private static ItemStack smelt(ServerLevel world, ItemStack input) {
        var probe = new SingleRecipeInput(input.copyWithCount(1));
        return world.getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, probe, world)
                .map(recipe -> recipe.value().assemble(probe)).orElse(ItemStack.EMPTY);
    }
    static void heatDrop(ServerPlayer player, ItemStack tool, ItemEntity drop) {
        var world = player.level();
        var pos = drop.blockPosition();
        var target = ((OwnerItemTargetAccess)drop).jugcraft$pickupTarget();
        var input = drop.getItem();
        if (!drop.isAlive() || drop.level() != world || !RobitSmelter.accepts(input)
                || drop.getOwner() != null && drop.getOwner() != player
                || target != null && !target.equals(player.getUUID())
                || !ClaimTransfers.allowed(world, player.blockPosition(), pos)
                || !Juganism.canModify(player, world, pos, net.minecraft.core.Direction.UP, tool)
                || !Authority.mayChange(world, player, pos)) return;
        var output = smelt(world, input);
        if (output.isEmpty() || !PersonalStorageMenu.accepts(output)) return;
        if (input.getCount() == 1) drop.setItem(output);
        else {
            var result = new ItemEntity(world, drop.getX(), drop.getY(), drop.getZ(), output);
            result.setDeltaMovement(drop.getDeltaMovement());
            result.setTarget(player.getUUID());
            if (world.addFreshEntity(result)) drop.setItem(input.copyWithCount(input.getCount() - 1));
        }
    }

    static void heatBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit, Mode mode) {
        var world = player.level();
        var pos = hit.getBlockPos();
        if (!world.hasChunkAt(pos) || !Juganism.canModify(player, world, pos, hit.getDirection(), stack)
                || !Authority.mayChange(world, player, pos)) return;
        var state = world.getBlockState(pos);
        if (mode == Mode.INFERNO && (CampfireBlock.canLight(state) || CandleBlock.canLight(state))) {
            world.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, true));
        } else if (mode == Mode.HEAT && (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)
                || state.is(Blocks.CLAY) || state.is(Blocks.COBBLESTONE))) {
            var result = smelt(world, new ItemStack(state.getBlock()));
            if (result.getCount() == 1 && result.getItem() instanceof BlockItem block
                    && (block.getBlock() == Blocks.GLASS || block.getBlock() == Blocks.TERRACOTTA
                    || block.getBlock() == Blocks.STONE)) world.setBlockAndUpdate(pos, block.getBlock().defaultBlockState());
        }
    }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13F * Pack.fuel(stack) / Pack.CAPACITY); }
    @Override public int getBarColor(ItemStack stack) { return 0xff9542; }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal(String.format(Locale.ROOT, "%,d / %,d mB hydrogen", Pack.fuel(stack), Pack.CAPACITY)));
        tooltip.accept(Component.literal(mode(stack).label + " · Sneak and use in air to switch"));
    }
}
