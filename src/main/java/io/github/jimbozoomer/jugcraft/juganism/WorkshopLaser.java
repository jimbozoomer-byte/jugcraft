package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import io.github.jimbozoomer.jugcraft.mixin.OwnerItemTargetAccess;
import java.util.ArrayList;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

/** Loaded, claim-safe energy links. Relays accept light only and cannot feed a loop. */
public final class WorkshopLaser extends BaseEntityBlock implements EnergyConnectable {
    static final int CAPACITY = 2_000_000, RATE = 10_000, RANGE = 16;

    enum Kind {
        EMITTER(CAPACITY), AMPLIFIER(5_000_000_000L), TRACTOR(5_000_000_000L);
        final long capacity;
        Kind(long capacity) { this.capacity = capacity; }
    }
    final Kind kind;
    WorkshopLaser(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Cell(pos, state); }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) EnergyNetworks.invalidate(level);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        EnergyNetworks.invalidate(level);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Cell cell) cell.send(level);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Cell cell) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            if (player.isShiftKeyDown()) {
                state = state.setValue(FACING, hit.getDirection());
                level.setBlockAndUpdate(pos, state);
                EnergyNetworks.invalidate(level);
            }
            server.sendOverlayMessage(Component.literal(String.format(Locale.ROOT, "%,d JE   %s   %,d JE/t%s",
                    cell.energy.getAmount(), state.getValue(FACING).getSerializedName(), cell.lastRate,
                    kind == Kind.AMPLIFIER ? "   " + cell.setting() : "")));
        }
        return InteractionResult.SUCCESS;
    }

    static final class Portable extends BlockItem implements EnergyItems.Reservoir {
        Portable(WorkshopLaser block, Properties properties) {
            super(block, properties.useBlockDescriptionPrefix().stacksTo(1));
        }
        @Override public long baseCapacity() { return ((WorkshopLaser)getBlock()).kind.capacity; }
        @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
        @Override public int getBarWidth(ItemStack stack) { return width(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0x42E5B1; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            tooltip.accept(Component.literal("Send JE across open air. Sneak-use the output face to redirect."));
            tooltip.accept(Component.literal(switch (((WorkshopLaser)getBlock()).kind) {
                case EMITTER -> "Sneak-use an Energy Cube to empty before crafting a coil.";
                case AMPLIFIER -> "Feed with a Laser. Set pulse size with a Configurator.";
                case TRACTOR -> "Feed with a Laser. Collect drops into storage behind.";
            }));
        }
        @Override public InteractionResult useOn(UseOnContext context) {
            if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()
                    && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof EnergyCubeEntity)
                return EnergyCubeBlock.transfer(context.getLevel(), context.getClickedPos(), context.getPlayer(),
                        context.getClickedFace(), context.getItemInHand());
            return super.useOn(context);
        }
    }

    public static final class Cell extends BlockEntity {
        private static final int[] PULSES = {100_000, 1_000_000, 10_000_000, RATE};
        private static final int PICKUP = 250;
        final SimpleEnergyStorage energy;
        final Kind kind;
        private long nextPulse, until, lastRate, nextPickup;
        private long feedTick = -2, dualFeed = -2;
        private BlockPos firstFeed;

        private void received(long now, BlockPos source) {
            if (feedTick != now) {
                feedTick = now;
                firstFeed = source;
            } else if (!source.equals(firstFeed)) dualFeed = now;
        }
        private int length, preset, remaining;

        Cell(BlockPos pos, BlockState state) {
            super(Juganism.laserType, pos, state);
            kind = ((WorkshopLaser)state.getBlock()).kind;
            energy = new SimpleEnergyStorage(kind.capacity, kind.capacity, 0, this::wake);
        }
        String setting() {
            return String.format(Locale.ROOT, "Pulse %,d JE", PULSES[preset]);
        }
        void cycle() {
            preset = (preset + 1) % PULSES.length;
            remaining = 0;
            wake();
        }
        private void wake() {
            setChanged();
            if (energy.getAmount() > 0 && !isRemoved() && level instanceof ServerLevel server)
                server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
        void send(ServerLevel server) {
            lastRate = 0;
            if (isRemoved() || energy.getAmount() <= 0 || !JugcraftConfig.isFeatureEnabled("machines")) return;
            if (kind == Kind.AMPLIFIER && remaining == 0 && energy.getAmount() < PULSES[preset]) return;
            var face = getBlockState().getValue(FACING);
            if (!server.hasNeighborSignal(worldPosition)) {
                int clear = 0;
                for (int i = 1; i <= RANGE; i++) {
                    var dest = worldPosition.relative(face, i);
                    if (!server.hasChunkAt(dest) || !ClaimTransfers.allowed(server, worldPosition, dest)) break;
                    var state = server.getBlockState(dest);
                    if (state.isAir()) { clear = i; continue; }
                    if (kind != Kind.TRACTOR) transmit(server, face, dest, state, i);
                    break;
                }
                if (kind == Kind.TRACTOR && clear > 0 && energy.getAmount() >= PICKUP && nextPickup <= server.getGameTime()) {
                    nextPickup = server.getGameTime() + 10;
                    collect(server, face, clear);
                }
            }
            // Retry a blocked route twice a second. Empty transmitters stop completely.
            if (energy.getAmount() > 0 || lastRate > 0)
                server.scheduleTick(worldPosition, getBlockState().getBlock(), lastRate == 0 || kind == Kind.TRACTOR ? 10 : 1);
        }

        private void transmit(ServerLevel server, Direction face, BlockPos dest, BlockState state, int distance) {
            // A rear beam accelerates work. The forge still draws its own JE through cables or a battery.
            if (state.getBlock() instanceof EngineeringForge
                    && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) == face
                    && server.getBlockEntity(dest) instanceof ForgeEntity forge) {
                long now = server.getGameTime();
                int strength = kind == Kind.AMPLIFIER && dualFeed >= now - 1 ? 2 : 1;
                if (energy.getAmount() < RATE * strength) return;
                lastRate = (long)RATE * strength;
                forge.illuminate(now, strength);
                if (kind == Kind.AMPLIFIER)
                    remaining = Math.max(0, (remaining == 0 ? PULSES[preset] : remaining) - (int)lastRate);
                spend(server, distance, lastRate);
                return;
            }
            EnergyStorage receiver;
            if (state.getBlock() instanceof WorkshopLaser next) {
                // Only Laser -> Amplifier -> Tractor, or Laser -> Tractor. No backfeeding or cable input.
                if (kind.ordinal() >= next.kind.ordinal() || state.getValue(FACING) == face.getOpposite()
                        || !(server.getBlockEntity(dest) instanceof Cell other)) return;
                receiver = other.energy;
            } else if (state.is(Juganism.focusMatrix) && server.getBlockEntity(dest) instanceof FusionPlant matrix) {
                receiver = matrix.focus(face.getOpposite());
            } else {
                receiver = EnergyStorage.SIDED.find(server, dest, face.getOpposite());
            }
            if (receiver == null || !receiver.supportsInsertion()) return;
            int requested = kind == Kind.EMITTER ? RATE : remaining == 0 ? PULSES[preset] : remaining;
            try (var tx = Transaction.openOuter()) {
                long budget = Math.min(requested, energy.getAmount());
                long moved = receiver.insert(budget, tx);
                if (moved <= 0 || moved > budget) return;
                tx.commit();
                lastRate = moved;
            }
            if (state.is(Juganism.amplifier) && lastRate == RATE && server.getBlockEntity(dest) instanceof Cell target)
                target.received(server.getGameTime(), worldPosition);
            if (kind == Kind.AMPLIFIER) remaining = requested - (int)lastRate;
            spend(server, distance, lastRate);
        }

        /** Inspect only the open beam and one rear inventory, with no unattended player pickups. */
        private void collect(ServerLevel server, Direction face, int clear) {
            var back = worldPosition.relative(face.getOpposite());
            if (!server.hasChunkAt(back) || !ClaimTransfers.allowed(server, worldPosition, back)) return;
            var store = ItemStorage.SIDED.find(server, back, face);
            if (store == null || !store.supportsInsertion()) return;
            var area = new AABB(worldPosition.relative(face)).minmax(new AABB(worldPosition.relative(face, clear)));
            var candidates = new ArrayList<ItemEntity>(8);
            server.getEntities(EntityTypes.ITEM, area, drop -> drop.isAlive() && !drop.hasPickUpDelay()
                    && !drop.getItem().isEmpty() && drop.getOwner() == null
                    && ((OwnerItemTargetAccess)drop).jugcraft$pickupTarget() == null
                    && area.contains(drop.position()), candidates, 8);
            for (var drop : candidates) {
                if (!ClaimTransfers.allowed(server, worldPosition, drop.blockPosition())) continue;
                var stack = drop.getItem();
                int accepted;
                try (var tx = Transaction.openOuter()) {
                    long moved = store.insert(ItemVariant.of(stack), stack.getCount(), tx);
                    if (moved <= 0 || moved > stack.getCount()) continue;
                    accepted = (int)moved;
                    tx.commit();
                }
                if (accepted == stack.getCount()) drop.discard();
                else drop.setItem(stack.copyWithCount(stack.getCount() - accepted));
                spend(server, worldPosition.distManhattan(drop.blockPosition()), PICKUP);
                break;
            }
        }

        private void spend(ServerLevel server, int distance, long cost) {
            energy.setAmount(energy.getAmount() - cost);
            setChanged();
            if (nextPulse <= server.getGameTime()) {
                server.blockEvent(worldPosition, getBlockState().getBlock(), 1, distance);
                nextPulse = server.getGameTime() + 6;
            }
        }
        @Override public boolean triggerEvent(int id, int data) {
            if (id != 1 || data < 1 || data > RANGE) return super.triggerEvent(id, data);
            if (level != null && level.isClientSide()) {
                length = data;
                until = level.getGameTime() + 8;
            }
            return true;
        }
        public int length() { return level != null && level.getGameTime() < until ? length : 0; }
        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putLong("je", energy.getAmount());
            if (kind == Kind.AMPLIFIER) {
                output.putInt("pulse", preset);
                output.putInt("remaining", remaining);
            }
        }
        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            energy.setAmount(input.getLongOr("je", 0));
            preset = Math.clamp(input.getIntOr("pulse", 0), 0, PULSES.length - 1);
            remaining = Math.clamp(input.getIntOr("remaining", 0), 0, PULSES[preset]);
        }
        @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
            super.collectImplicitComponents(builder);
            if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
        }
        @Override protected void applyImplicitComponents(DataComponentGetter components) {
            super.applyImplicitComponents(components);
            energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
            wake();
        }
    }
}
