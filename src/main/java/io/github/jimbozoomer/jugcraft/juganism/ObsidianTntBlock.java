package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.jimtafacts.network.SpatialReservation;
import io.github.jimbozoomer.jugcraft.mixin.ObsidianTntAccessor;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/** ADDITIONS uses a regular primed TNT entity, so existing explosion protections still run. */
final class ObsidianTntBlock extends Block implements SimpleWaterloggedBlock {
    private static final int FUSE = 100;
    private static final VoxelShape SHAPE = shape();

    static Block register() {
        var block = Juganism.register("obsidian_tnt", new ObsidianTntBlock());
        DispenserBlock.registerBehavior(block.asItem(), new OptionalDispenseItemBehavior() {
            @Override protected ItemStack execute(BlockSource source, ItemStack stack) {
                Direction face = source.state().getValue(DispenserBlock.FACING);
                var out = source.pos().relative(face);
                var world = source.level();
                setSuccess(world.hasChunkAt(out) && world.isEmptyBlock(out) && block.allowed(world, source.pos())
                        && block.spawn(world, out, null, FUSE));
                if (isSuccess()) stack.shrink(1);
                return stack;
            }
        });
        return block;
    }

    private ObsidianTntBlock() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.TNT).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
                .setId(Juganism.blockKey("obsidian_tnt")));
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false).setValue(TntBlock.UNSTABLE, false));
    }

    private static VoxelShape shape() {
        var rails = Shapes.or(box(0, 0, 0, 16, 3, 16), box(0, 8, 0, 16, 11, 16));
        for (int x = 1; x <= 11; x += 5) for (int z = 1; z <= 11; z += 5) {
            double top = (x == 6) != (z == 6) ? 13.5 : 13.8;
            rails = Shapes.or(rails, box(x, 0, z, x + 4, 12, z + 4),
                    box(x + 1.5, 12, z + 1.5, x + 2.5, top, z + 2.5));
        }
        return rails.optimize();
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, TntBlock.UNSTABLE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbor, BlockState adjacent, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, side, neighbor, adjacent, random);
    }

    private boolean allowed(ServerLevel level, BlockPos pos) {
        return JugcraftConfig.isFeatureEnabled("machines") && level.getGameRules().get(GameRules.TNT_EXPLODES)
                && level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
                && !LandRegistry.isClaimed(level, pos) && !TownProtection.shieldsBlock(level, pos)
                && !SpatialReservation.blocked(level, pos);
    }

    private boolean spawn(ServerLevel level, BlockPos pos, @Nullable LivingEntity player, int fuse) {
        if (!allowed(level, pos)) return false;
        var primed = new PrimedTnt(level, pos.getX() + .5, pos.getY(), pos.getZ() + .5, player);
        primed.setBlockState(defaultBlockState());
        primed.setFuse(fuse);
        ((ObsidianTntAccessor) primed).jugcraft$setPower(12F);
        if (!level.addFreshEntity(primed)) return false;
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
        level.gameEvent(player, GameEvent.PRIME_FUSE, pos);
        return true;
    }

    private boolean prime(ServerLevel level, BlockPos pos, @Nullable LivingEntity source) {
        if (!level.getBlockState(pos).is(this)) return false;
        if (!spawn(level, pos, source, FUSE)) return false;
        level.removeBlock(pos, false);
        return true;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel world && !old.is(this) && world.hasNeighborSignal(pos)) prime(world, pos, null);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                              @Nullable Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel world && world.hasNeighborSignal(pos)) prime(world, pos, null);
    }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (state.getValue(TntBlock.UNSTABLE) && !player.isCreative() && level instanceof ServerLevel world
                && Juganism.canModify(player, world, pos, Direction.UP, player.getMainHandItem())) {
            spawn(world, pos, player, FUSE);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(Items.FLINT_AND_STEEL) && !held.is(Items.FIRE_CHARGE)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel world) {
            if (!Juganism.canModify(player, world, pos, hit.getDirection(), held)
                    || !prime(world, pos, player)) return InteractionResult.FAIL;
            if (held.is(Items.FLINT_AND_STEEL)) held.hurtAndBreak(1, player, hand.asEquipmentSlot());
            else held.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel world && projectile.isOnFire() && projectile.mayInteract(world, hit.getBlockPos())) {
            if (projectile.getOwner() instanceof Player player && !Juganism.canModify(player, world, hit.getBlockPos(),
                    hit.getDirection(), player.getMainHandItem())) return;
            prime(world, hit.getBlockPos(), projectile.getOwner() instanceof LivingEntity owner ? owner : null);
        }
    }

    @Override public boolean dropFromExplosion(Explosion explosion) { return false; }

    @Override public void wasExploded(ServerLevel world, BlockPos pos, Explosion explosion) {
        spawn(world, pos, explosion.getIndirectSourceEntity(), PrimedTnt.getRandomShortFuse(FUSE, world.getRandom()));
    }
}
