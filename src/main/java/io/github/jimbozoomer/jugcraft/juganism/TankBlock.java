package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidTankBlock;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.function.Consumer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Standalone reservoirs. CORE and MM volumes and output rates in mB. Multiply as longs for large reservoirs. */
public class TankBlock extends BaseEntityBlock implements FluidConnectable {
    enum Size {
        LIQUID(1, new int[]{32_000, 64_000, 128_000, 256_000}, new int[]{1_000, 4_000, 16_000, 64_000}),
        GAS(1, new int[]{64_000, 256_000, 1_024_000, 8_192_000}, new int[]{1_000, 16_000, 128_000, 512_000}),
        MID(2, new int[]{160_000, 640_000, 2_560_000, 20_480_000}, new int[]{2_500, 40_000, 320_000, 1_280_000}),
        MAX(3, new int[]{256_000, 1_024_000, 4_096_000, 32_768_000}, new int[]{4_000, 64_000, 512_000, 2_048_000});

        final int height;
        final int[] volume, output;

        Size(int height, int[] volume, int[] output) {
            this.height = height;
            this.volume = volume;
            this.output = output;
        }

        List<TankBlock> tiers() {
            return switch (this) {
                case LIQUID -> Juganism.FLUID_TANKS;
                case GAS -> Juganism.CHEMICAL_TANKS;
                case MID -> Juganism.MID_TANKS;
                case MAX -> Juganism.MAX_TANKS;
            };
        }
    }
    private static final VoxelShape TANK = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape CYLINDER = Block.box(3, 0, 3, 13, 16, 13);
    final Size size;
    final boolean gas;
    final int tier;
    final long capacity, rate;

    TankBlock(Properties properties, int tier, Size size) {
        super(properties);
        this.tier = tier;
        this.size = size;
        gas = size != Size.LIQUID;
        capacity = size.volume[tier - 1] * FluidNetworks.DROPLETS_PER_MB;
        rate = size.output[tier - 1] * FluidNetworks.DROPLETS_PER_MB;
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                           BlockPos pos, CollisionContext context) {
        return gas ? CYLINDER : TANK;
    }

    BlockPos controller(BlockState state, BlockPos at) { return at; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TankEntity(pos, state); }
    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction face) {
        if (!(level.getBlockEntity(pos) instanceof TankEntity tank) || tank.storage.amount <= 0) return 0;
        return 1 + (int) (tank.storage.amount * 14 / capacity);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        var base = controller(state, pos);
        if (level instanceof ServerLevel && !io.github.jimbozoomer.jugcraft.finance.ClaimTransfers.allowed(level, pos, base))
            return InteractionResult.FAIL;
        pos = base;
        if (!level.getBlockState(pos).is(this)) return InteractionResult.FAIL;
        if (stack.getItem() instanceof TierInstaller installer)
            return installer.install(stack, player, level, pos, hit.getDirection());
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (stack.getItem() instanceof WorkshopGear.Pack || stack.getItem() instanceof Flamethrower
                || stack.getItem() instanceof io.github.jimbozoomer.jugcraft.gear.ScubaTankItem)
            return InteractionResult.PASS;
        if (level instanceof ServerLevel && !Juganism.canModify(player, level, pos, hit.getDirection(), stack))
            return InteractionResult.FAIL;
        if (level.getBlockEntity(pos) instanceof TankEntity tank
                && FluidStorageUtil.interactWithFluidStorage(tank.storage, player, hand)) return InteractionResult.SUCCESS;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                        Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        var base = controller(state, pos);
        if (!io.github.jimbozoomer.jugcraft.finance.ClaimTransfers.allowed(level, pos, base)) return InteractionResult.FAIL;
        pos = base;
        state = level.getBlockState(pos);
        if (!state.is(this)) return InteractionResult.FAIL;
        if (!(level.getBlockEntity(pos) instanceof TankEntity tank)) return InteractionResult.FAIL;
        boolean output = state.getValue(LIT);
        if (player.isShiftKeyDown()) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            output = !output;
            level.setBlock(pos, state.setValue(LIT, output), Block.UPDATE_CLIENTS);
            if (output) tank.changed();
        }
        server.sendOverlayMessage(FluidTankBlock.describe(tank.storage).copy()
                .append(output ? "   Output below" : "   Output off"));
        return InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && level.getBlockEntity(pos) instanceof TankEntity tank) tank.sendDown(level);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this)) {
            FluidNetworks.invalidate(level);
            if (state.getValue(LIT)) level.scheduleTick(pos, this, 5);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        FluidNetworks.invalidate(level);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    static final class Portable extends BlockItem {
        private static final String BUCKET_MODE = "jugcraft_bucket_mode";
        private final TankBlock tank;
        Portable(TankBlock block, Item.Properties properties) {
            super(block, properties.useBlockDescriptionPrefix().stacksTo(1));
            tank = block;
        }

        private boolean bucketMode(ItemStack stack) {
            return !tank.gas && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                    .copyTag().getBooleanOr(BUCKET_MODE, false);
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            // Like a vanilla bucket, let use() raycast the liquid in front of the clicked seabed.
            return bucketMode(context.getItemInHand()) ? InteractionResult.PASS : super.useOn(context);
        }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            boolean active = bucketMode(stack);
            boolean sneak = player.isShiftKeyDown();
            if (tank.gas || !active && !sneak) return super.use(level, player, hand);
            if (!JugcraftConfig.isFeatureEnabled("machines") || !player.isAlive() || player.isSpectator()
                    || !stack.is(this) || stack.getCount() != 1) return InteractionResult.FAIL;
            var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
            if (hit.getType() == HitResult.Type.MISS) {
                if (!sneak) return InteractionResult.PASS;
                if (player instanceof ServerPlayer server) {
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                        if (active) tag.remove(BUCKET_MODE);
                        else tag.putBoolean(BUCKET_MODE, true);
                    });
                    server.sendOverlayMessage(Component.literal(active ? "Bucket mode off. Place the tank normally."
                            : "Bucket mode on. Use a source to fill or sneak-use a block to pour."));
                }
                return InteractionResult.SUCCESS;
            }
            if (!active) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
            var world = server.level();
            var pos = hit.getBlockPos();
            var side = hit.getDirection();
            if (!world.hasChunkAt(pos) || !Juganism.canModify(server, world, pos, side, stack))
                return InteractionResult.FAIL;
            var contents = stack.get(JugcraftFluids.STORED_FLUID);
            if (contents != null && (contents.amount() <= 0 || contents.amount() > tank.capacity))
                return InteractionResult.FAIL;
            var state = world.getBlockState(pos);
            if (!sneak) {
                if (!(state.is(Blocks.WATER) || state.is(Blocks.LAVA)) || !state.getFluidState().isSource())
                    return refuse(server, "Aim at a water or lava source.");
                var liquid = FluidVariant.of(state.getFluidState().getType());
                long amount = contents == null ? 0 : contents.amount();
                if (contents != null && !contents.variant().equals(liquid))
                    return refuse(server, "The tank holds a different fluid.");
                if (amount > tank.capacity - FluidConstants.BUCKET)
                    return refuse(server, "Leave room for a full bucket.");
                if (!Authority.mayChange(world, server, pos) || world.getBlockState(pos) != state
                        || !world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())) return InteractionResult.FAIL;
                stack.set(JugcraftFluids.STORED_FLUID, new StoredFluid(liquid, amount + FluidConstants.BUCKET));
                world.playSound(null, pos, state.is(Blocks.LAVA) ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL,
                        SoundSource.PLAYERS, 1, 1);
                world.gameEvent(server, GameEvent.FLUID_PICKUP, pos);
            } else {
                if (contents == null || contents.amount() < FluidConstants.BUCKET)
                    return refuse(server, "Pouring needs at least 1,000 mB.");
                boolean water = contents.variant().equals(FluidVariant.of(Fluids.WATER));
                if (!water && !contents.variant().equals(FluidVariant.of(Fluids.LAVA)))
                    return refuse(server, "Only water and lava can be poured.");
                var target = pos.relative(side);
                if (!world.hasChunkAt(target) || !Juganism.canModify(server, world, target, side, stack)
                        || !Authority.mayChange(world, server, target)) return InteractionResult.FAIL;
                if (!state.getFluidState().isEmpty() || !world.isEmptyBlock(target))
                    return refuse(server, "Aim at a dry block face with empty space beside it.");
                if (water && world.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, target))
                    return refuse(server, "Water would evaporate here.");
                // A null hit prevents a vanilla bucket from retrying in an unchecked neighboring cell.
                var bucket = water ? Items.WATER_BUCKET : Items.LAVA_BUCKET;
                if (!(bucket instanceof BucketItem item) || !item.emptyContents(server, world, target, null))
                    return InteractionResult.FAIL;
                long left = contents.amount() - FluidConstants.BUCKET;
                if (left == 0) stack.remove(JugcraftFluids.STORED_FLUID);
                else stack.set(JugcraftFluids.STORED_FLUID, new StoredFluid(contents.variant(), left));
            }
            var remaining = stack.get(JugcraftFluids.STORED_FLUID);
            server.sendOverlayMessage(remaining == null ? Component.literal("Tank empty") : remaining.describe());
            return InteractionResult.SUCCESS;
        }

        private static InteractionResult refuse(ServerPlayer player, String reason) {
            player.sendOverlayMessage(Component.literal(reason));
            return InteractionResult.FAIL;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            var contents = stack.get(JugcraftFluids.STORED_FLUID);
            tooltip.accept(contents == null ? Component.literal(String.format(Locale.ROOT, "%,d mB", tank.capacity
                    / FluidNetworks.DROPLETS_PER_MB)) : FluidTankBlock.describe(contents.variant(), contents.amount(), tank.capacity));
            if (tank.size.height > 1)
                tooltip.accept(Component.literal(tank.size.height + " blocks tall. Use any section."));
            tooltip.accept(Component.literal(tank.gas ? "Gas only. Connect a Pressurized Tube." :
                    "Liquid only. Connect a Mechanical Pipe."));
            tooltip.accept(Component.literal("Sneak with an empty hand to toggle output below."));
            if (!tank.gas) {
                tooltip.accept(Component.literal(bucketMode(stack) ? "Bucket mode on. Sneak-use air to return to placement."
                        : "Sneak-use air to turn on bucket mode."));
                if (bucketMode(stack)) tooltip.accept(Component.literal("Use a water or lava source to fill. Sneak-use a block to pour."));
            }
        }
    }
}
