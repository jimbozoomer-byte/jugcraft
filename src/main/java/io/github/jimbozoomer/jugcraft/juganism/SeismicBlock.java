package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.agriculture.TallDecorationBlock;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class SeismicBlock extends TallDecorationBlock implements EnergyConnectable, EntityBlock {
    SeismicBlock(Properties properties) {
        super(properties, Shapes.block(), Shapes.block());
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getPlayer() instanceof ServerPlayer player && !Juganism.canModify(player, context.getLevel(),
                context.getClickedPos().above(), Direction.UP, context.getItemInHand())) return null;
        return super.getStateForPlacement(context);
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new SeismicEntity(pos, state) : null;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (previous.is(this) || state.getValue(HALF) == DoubleBlockHalf.UPPER) return;
        EnergyNetworks.invalidate(level);
        if (level instanceof ServerLevel world) world.scheduleTick(pos, this, 1);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        EnergyNetworks.invalidate(level);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof SeismicEntity base) base.pulse(level);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) pos = pos.below();
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof SeismicEntity base) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            server.sendOverlayMessage(Component.literal(String.format(Locale.ROOT, "%s   %,d / %,d JE   •   50 JE/t",
                    base.running() ? "Signal active in this chunk" : "Connect power at the base",
                    base.energy().getAmount(), SeismicEntity.CAPACITY)));
        }
        return InteractionResult.SUCCESS;
    }

    static final class Reader extends Item implements Chargeable {
        static final int COST = 250;

        Reader(Item.Properties properties) { super(properties.stacksTo(1)); }
        @Override public long baseCapacity() { return 12_000; }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!JugcraftConfig.isFeatureEnabled("machines") || player.isSpectator()) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
            var stack = player.getItemInHand(hand);
            BlockPos origin = player.blockPosition();
            if (!SeismicEntity.hasSignal(server, origin)) {
                server.sendOverlayMessage(Component.literal("No signal. Stand in the same chunk as a powered Seismic Vibrator."));
            } else if (!player.isCreative() && Chargeable.energy(stack) < COST) {
                server.sendOverlayMessage(Component.literal("Charge the reader at an Energy Cube. A scan needs 250 JE."));
            } else {
                var opened = server.openMenu(new ExtendedMenuProvider<BlockPos>() {
                    @Override public Component getDisplayName() { return getName(stack); }
                    @Override public BlockPos getScreenOpeningData(ServerPlayer p) { return origin; }
                    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
                        return new SeismicMenu(id, inv, origin);
                    }
                });
                if (opened.isPresent() && !player.isCreative()) Chargeable.drain(stack, COST);
            }
            return InteractionResult.SUCCESS;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> lines, TooltipFlag flag) {
            lines.accept(Component.literal(String.format(Locale.ROOT, "%,d / %,d JE   •   %,d scans",
                    Chargeable.energy(stack), Chargeable.capacity(stack), Chargeable.energy(stack) / COST)));
            lines.accept(Component.literal("Scan beneath your feet in a powered Seismic Vibrator's chunk."));
        }
    }
}
