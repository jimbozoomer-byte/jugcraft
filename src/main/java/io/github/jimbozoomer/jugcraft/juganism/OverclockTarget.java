package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/** Only explicitly supported production routines and plant state transitions run here. */
public final class OverclockTarget {
    private OverclockTarget() {}
    static final int PRICE = 100;
    public enum Reason {
        EMPTY("Empty"), OFF("Switched off"), SKIP("Unsupported or protected machine"), CLAIM("Outside your permitted land"),
        UNLOADED("Chunk unloaded"), SERVED("Already served by another clock"), LIMIT("Server limit reached"),
        WAIT("Waiting for inputs, light or space"), GROWN("Fully grown"), LOW("Not enough clock energy"),
        ACTIVE("Accelerated"), STOP("Stopped by redstone"), DISABLED("Disabled by server"), SEEK("Scanning the zone"),
        IDLE("Stopped"), FILTER("Add a filter or change mode"), FRAME("Check the 3 x 3 frame");

        public final String label;
        Reason(String label) { this.label = label; }
    }

    static boolean supports(Block block) {
        return block instanceof WorkshopBlock || block instanceof EngineeringForge
                || block instanceof GasProcessBlock && block != Juganism.activator
                || block instanceof SlurryBlock || block instanceof SeparatorBlock || block instanceof LiquifierBlock
                || block instanceof RefineryBlock part && part.part() != RefineryBlock.Part.GLASS
                || plant(block);
    }

    private static boolean plant(Block block) {
        return block == Blocks.WHEAT || block == Blocks.CARROTS || block == Blocks.POTATOES
                || block == Blocks.BEETROOTS || block == Blocks.NETHER_WART || block == Blocks.COCOA
                || block == Blocks.SWEET_BERRY_BUSH || block == Blocks.SUGAR_CANE || block == Blocks.CACTUS;
    }

    private static boolean allowed(ServerLevel world, OverclockEntity clock, BlockPos pos) {
        return world.getWorldBorder().isWithinBounds(pos) && world.hasChunkAt(pos)
                && ClaimTransfers.allowed(world, clock.getBlockPos(), pos)
                && LandRegistry.mayBuildFor(clock.owner, world, pos);
    }

    static Reason serve(ServerLevel world, OverclockEntity clock, BlockPos pos, BlockState state,
                        OverclockBudget pool, int speed) {
        if (state.isAir()) return Reason.EMPTY;
        var block = state.getBlock();
        if (!supports(block)) return Reason.SKIP;
        if (pool.probes <= 0 || pool.left == 0) return Reason.LIMIT;
        pool.probes--;
        if (!allowed(world, clock, pos)) return Reason.CLAIM;
        boolean column = block == Blocks.SUGAR_CANE || block == Blocks.CACTUS;
        if (column) {
            for (int i = 0; i < 2 && world.getBlockState(pos.below()).is(block); i++) pos = pos.below();
            if (!allowed(world, clock, pos)) return Reason.CLAIM;
        }
        OverclockWork machine = null;
        if (block instanceof RefineryBlock) {
            var unit = RefineryLayout.at(world, pos);
            if (unit == null || !unit.ready(world)) return Reason.WAIT;
            pos = unit.getBlockPos();
            if (!allowed(world, clock, pos) || !clock.owner.equals(unit.owner)) return Reason.CLAIM;
            machine = unit;
        } else if (!plant(block)) {
            if (!(world.getBlockEntity(pos) instanceof OverclockWork target)) return Reason.SKIP;
            machine = target;
        }
        var key = new OverclockBudget.Target(world.dimension(), pos.immutable());
        if (pool.served(key)) return Reason.SERVED;
        int wanted = speed - 1;
        int limit = (int)Math.min(Math.min(wanted, pool.left), clock.energy.getAmount() / PRICE);
        if (limit <= 0) return Reason.LOW;
        int used;
        if (machine != null) {
            used = machine.accelerate(world, limit);
        } else {
            int randomTicks = world.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
            if (randomTicks == 0) return Reason.WAIT;
            // Crop survival checks and neighbor updates may look across a chunk edge.
            if (!world.hasChunksAt(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) return Reason.UNLOADED;
            boolean instant = clock.tier == OverclockBlock.Tier.SUPRAQUANTUM || column && clock.tier.zone();
            if (instant && limit < wanted) return pool.left < wanted ? Reason.LIMIT : Reason.LOW;
            // A successful bonus growth event is a single step. Never run an arbitrary random ticker.
            if (column) {
                int high = 1;
                while (high < 3 && world.getBlockState(pos.above(high)).is(block)) high++;
                if (high >= 3) return Reason.GROWN;
                if (!instant) {
                    if (!pool.firstRoll(key)) return Reason.SERVED;
                    clock.growing = true;
                    if (!roll(world, randomTicks, limit)) return Reason.WAIT;
                }
                int placed = 0;
                for (int y = high; y < (instant ? 3 : high + 1); y++) {
                    var dest = pos.above(y);
                    if (clock.zone != null && dest.getY() > clock.getBlockPos().getY() + clock.zone.high) break;
                    var next = block.defaultBlockState();
                    if (world.isOutsideBuildHeight(dest) || !world.isEmptyBlock(dest) || !allowed(world, clock, dest)
                            || !next.canSurvive(world, dest) || !world.setBlockAndUpdate(dest, next)) break;
                    placed++;
                }
                if (placed == 0) return Reason.WAIT;
            } else {
                var age = block == Blocks.NETHER_WART ? NetherWartBlock.AGE
                        : block == Blocks.COCOA ? CocoaBlock.AGE : SweetBerryBushBlock.AGE;
                var crop = block instanceof CropBlock c ? c : null;
                int current = crop != null ? crop.getAge(state) : state.getValue(age);
                int max = crop != null ? crop.getMaxAge() : block == Blocks.COCOA ? 2 : 3;
                if (current >= max) return Reason.GROWN;
                if ((crop != null || block == Blocks.SWEET_BERRY_BUSH) && world.getRawBrightness(pos, 0) < 9)
                    return Reason.WAIT;
                if (!instant) {
                    if (!pool.firstRoll(key)) return Reason.SERVED;
                    clock.growing = true;
                    if (!roll(world, randomTicks, limit)) return Reason.WAIT;
                }
                int growth = instant ? max : current + 1;
                var next = crop != null ? crop.getStateForAge(growth) : state.setValue(age, growth);
                if (!next.canSurvive(world, pos) || !world.setBlockAndUpdate(pos, next)) return Reason.WAIT;
            }
            used = instant ? wanted : 1;
        }
        if (used <= 0) return Reason.WAIT;
        pool.charge(key, used);
        clock.energy.setAmount(clock.energy.getAmount() - (long)used * PRICE);
        clock.paid += used;
        return Reason.ACTIVE;
    }

    private static boolean roll(ServerLevel world, int randomTicks, int extra) {
        // The guide gives roughly 30 and 250 extra opportunities at the first and third settings.
        return world.getRandom().nextDouble() < randomTicks * (double)extra * Math.sqrt(extra + 1) / 8192.0;
    }
}
