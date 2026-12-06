package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;

/** A physical drag lift. A grip identifies its line from the direction of each overhead hanger. */
public final class GoblinRopeTow {
    public static Block DRIVE_WHEEL, STOP_LEVER, HANDLE, SUMMIT_HANDLE;
    public static final IntegerProperty NUMBER = IntegerProperty.create("number", 1, 12);
    private static final int SPAN = 12;
    private static final int MAX_HANGERS = 64;
    private static final double CABLE_SPEED = .18;
    // Server-thread only. The grip belongs to this live mount and driver, never to a saved entity UUID.
    private static final WeakHashMap<HillSled, Ride> RIDES = new WeakHashMap<>();

    private GoblinRopeTow() {}

    public static void register() {
        DRIVE_WHEEL = block("tow_drive_wheel", DriveWheel::new);
        STOP_LEVER = block("tow_stop_lever", StopLever::new);
        HANDLE = block("tow_handle", Hanger::new);
        SUMMIT_HANDLE = block("tow_summit_handle", Hanger::new);
    }

    private static Block block(String name, Function<Properties, Block> factory) {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(name));
        var block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(
                Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(2.5F).noOcclusion().setId(key)));
        var itemKey = ResourceKey.create(Registries.ITEM, Jugcraft.id(name));
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block,
                new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(out -> out.accept(item));
        return block;
    }

    private static final class DriveWheel extends FacingDecorationBlock {
        DriveWheel(Properties p) {
            super(p.lightLevel(s -> s.getValue(POWERED) ? 5 : 0), new double[]{0,0,1,16,16,15});
            registerDefaultState(defaultBlockState().setValue(POWERED, true));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(POWERED);
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        }
    }

    private static final class StopLever extends FacingDecorationBlock {
        StopLever(Properties p) {
            super(p, new double[]{2,0,3,14,15,13});
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server && !player.isSpectator()) {
                BlockPos wheel = null;
                for (Direction d : Direction.values()) {
                    var neighbor = pos.relative(d);
                    if (!loaded(server, neighbor) || !server.getBlockState(neighbor).is(DRIVE_WHEEL)) continue;
                    if (wheel != null) {
                        hint(player, "link");
                        return InteractionResult.SUCCESS;
                    }
                    wheel = neighbor;
                }
                if (wheel == null) {
                    hint(player, "link");
                } else {
                    if (!LandRegistry.mayBuild(player, server, wheel)) return InteractionResult.FAIL;
                    var current = server.getBlockState(wheel);
                    boolean start = !current.getValue(POWERED);
                    server.setBlock(wheel, current.setValue(POWERED, start), Block.UPDATE_ALL);
                    if (!start) {
                        var iterator = RIDES.entrySet().iterator();
                        while (iterator.hasNext()) {
                            var entry = iterator.next();
                            var sled = entry.getKey();
                            if (sled != null && sled.level() == server && entry.getValue().wheel.equals(wheel)) {
                                sled.setDeltaMovement(Vec3.ZERO);
                                if (sled.getFirstPassenger() instanceof Player rider) hint(rider, "stopped");
                                iterator.remove();
                            }
                        }
                    }
                    server.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .8F, start ? .8F : .5F);
                    hint(player, start ? "started" : "stopped");
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Hanger extends FacingDecorationBlock {
        Hanger(Properties p) {
            super(p.noCollision(), new double[]{1,1,4,15,16,12});
            registerDefaultState(defaultBlockState().setValue(NUMBER, 1));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(NUMBER);
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                Player player, BlockHitResult hit) {
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer driver)) {
                return InteractionResult.SUCCESS;
            }
            if (driver.isSpectator() || !driver.isAlive()) return InteractionResult.PASS;
            if (!driver.isPassenger() && driver.isSecondaryUseActive() && Authority.mayChange(server, driver, pos)) {
                server.setBlock(pos, state.cycle(NUMBER), Block.UPDATE_ALL);
                server.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, .5F, 1.4F);
                return InteractionResult.SUCCESS;
            }
            if (!(driver.getVehicle() instanceof HillSled sled) || sled.getFirstPassenger() != driver) {
                hint(driver, "driver");
            } else if (RIDES.remove(sled) != null) {
                hint(driver, "release");
            } else if (state.is(SUMMIT_HANDLE)) {
                hint(driver, "summit");
            } else if (runnerPoint(pos).distanceToSqr(sled.position()) > 3.1 * 3.1) {
                hint(driver, "nearer");
            } else {
                var wheel = findWheel(server, pos);
                var next = outgoing(server, pos);
                if (wheel == null || next == null) hint(driver, "broken");
                else if (!server.getBlockState(wheel).getValue(POWERED)) hint(driver, "stopped");
                else if (anotherGripNear(server, wheel, sled)) hint(driver, "spacing");
                else {
                    var ride = new Ride(wheel, driver.getUUID(), pos, driver.getLastClientInput().jump());
                    RIDES.put(sled, ride);
                    server.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, .65F, .8F);
                    driver.sendOverlayMessage(Component.translatable("hint.jugcraft.tow.attached", Component.keybind("key.jump")));
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static boolean anotherGripNear(ServerLevel world, BlockPos wheel, HillSled candidate) {
        for (var entry : RIDES.entrySet()) {
            var other = entry.getKey();
            if (other != null && !other.isRemoved() && other.isVehicle() && other.level() == world
                    && entry.getValue().wheel.equals(wheel) && other.distanceToSqr(candidate) < 9) return true;
        }
        return false;
    }

    private static final class Ride {
        final BlockPos wheel;
        final UUID driver;
        final Set<BlockPos> visited = new HashSet<>();
        BlockPos target;
        boolean jumpDown;
        double speed;

        Ride(BlockPos wheel, UUID driver, BlockPos boarding, boolean jumpDown) {
            this.wheel = wheel.immutable();
            this.driver = driver;
            target = boarding.immutable();
            visited.add(target);
            this.jumpDown = jumpDown;
        }
    }

    public static boolean isAttached(HillSled sled) {
        return RIDES.containsKey(sled);
    }

    /** Return true while the cable owns this tick's movement. Unloaded or disconnected lines let go. */
    public static boolean tick(HillSled sled, ServerLevel world, @Nullable Player rider) {
        var ride = RIDES.get(sled);
        if (ride == null) return false;
        if (!(rider instanceof ServerPlayer driver) || !driver.isAlive() || !driver.getUUID().equals(ride.driver)
                || driver.getVehicle() != sled || sled.getFirstPassenger() != driver || sled.isRemoved()) {
            RIDES.remove(sled);
            return false;
        }

        boolean jump = driver.getLastClientInput().jump();
        if (jump && !ride.jumpDown) return release(sled, driver, "release");
        ride.jumpDown = jump;
        if (!loaded(world, ride.wheel) || !loaded(world, ride.target)) return release(sled, driver, "broken");
        var wheel = world.getBlockState(ride.wheel);
        if (!wheel.is(DRIVE_WHEEL) || !wheel.getValue(POWERED)) return release(sled, driver, "stopped");
        var targetState = world.getBlockState(ride.target);
        if (!hanger(targetState)) return release(sled, driver, "broken");

        var target = runnerPoint(ride.target);
        var delta = target.subtract(sled.position());
        if (delta.horizontalDistance() <= .12) {
            if (Math.abs(delta.y) > 1.1) return release(sled, driver, "blocked");
            if (targetState.is(SUMMIT_HANDLE)) {
                world.playSound(null, ride.target, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, .6F, 1.35F);
                return release(sled, driver, "summit");
            }
            var next = outgoing(world, ride.target);
            if (next == null || ride.visited.size() >= MAX_HANGERS || !ride.visited.add(next))
                return release(sled, driver, "broken");
            ride.target = next;
            delta = runnerPoint(next).subtract(sled.position());
        }

        ride.speed = Math.min(CABLE_SPEED, ride.speed + .014);
        double step = Math.min(1, ride.speed / Math.max(.001, delta.horizontalDistance()));
        if (!sled.pullTow(sled.position().add(delta.scale(step)))) return release(sled, driver, "blocked");
        return true;
    }

    private static boolean release(HillSled sled, Player player, String reason) {
        RIDES.remove(sled);
        if (!reason.equals("release")) sled.setDeltaMovement(Vec3.ZERO);
        hint(player, reason);
        return true;
    }

    private static void hint(Player rider, String reason) {
        if (rider instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("hint.jugcraft.tow." + reason));
    }

    private static Vec3 runnerPoint(BlockPos hanger) {
        return new Vec3(hanger.getX() + .5, hanger.getY() - 1, hanger.getZ() + .5);
    }

    private static boolean loaded(ServerLevel world, BlockPos pos) {
        return !world.isOutsideBuildHeight(pos) && world.hasChunkAt(pos);
    }

    private static boolean hanger(BlockState state) {
        return state.is(HANDLE) || state.is(SUMMIT_HANDLE);
    }

    /** Each hanger points along a cardinal span. All links are local and checked without loading chunks. */
    private static @Nullable BlockPos outgoing(ServerLevel world, BlockPos from) {
        Direction to = world.getBlockState(from).getValue(FACING);
        for (int gap = 1; gap <= SPAN; gap++) {
            BlockPos column = from.relative(to, gap);
            if (!loaded(world, column)) return null;
            for (int rise = -1; rise <= gap / 2 + 1; rise++) {
                var pos = column.above(rise);
                if (hanger(world.getBlockState(pos))) return pos;
            }
        }
        return null;
    }

    /** Walk backwards at boarding so a rider who released at the middle landing can join the same lift again. */
    private static @Nullable BlockPos findWheel(ServerLevel world, BlockPos boarding) {
        var current = boarding;
        Set<BlockPos> visited = new HashSet<>();
        while (visited.size() < MAX_HANGERS && visited.add(current)) {
            for (var direction : Direction.Plane.HORIZONTAL) {
                for (int gap = 1; gap <= 3; gap++) {
                    var column = current.relative(direction, gap);
                    if (!loaded(world, column)) break;
                    for (int rise = -1; rise <= 1; rise++) {
                        var pos = column.above(rise);
                        var state = world.getBlockState(pos);
                        if (state.is(DRIVE_WHEEL) && state.getValue(FACING) == direction.getOpposite()) return pos;
                    }
                }
            }

            BlockPos previous = null;
            for (var direction : Direction.Plane.HORIZONTAL) {
                for (int gap = 1; gap <= SPAN; gap++) {
                    var column = current.relative(direction, gap);
                    if (!loaded(world, column)) break;
                    for (int rise = -gap / 2 - 1; rise <= 1; rise++) {
                        var pos = column.above(rise);
                        var state = world.getBlockState(pos);
                        if (!state.is(HANDLE) || state.getValue(FACING) != direction.getOpposite()) continue;
                        if (!current.equals(outgoing(world, pos))) continue;
                        if (previous != null) return null;
                        previous = pos;
                    }
                }
            }
            if (previous == null) return null;
            current = previous;
        }
        return null;
    }
}
