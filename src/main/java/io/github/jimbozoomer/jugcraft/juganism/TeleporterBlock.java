package io.github.jimbozoomer.jugcraft.juganism;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class TeleporterBlock extends BaseEntityBlock implements EnergyConnectable {
    TeleporterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HORIZONTAL_AXIS, Direction.Axis.X).setValue(LIT, false).setValue(MufflingUpgrade.LEVEL, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_AXIS, LIT, MufflingUpgrade.LEVEL);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TeleporterEntity(pos, state); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (previous.is(this)) return;
        EnergyNetworks.invalidate(level);
        if (level instanceof ServerLevel world) world.scheduleTick(pos, this, 4);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        MufflingUpgrade.drop(state, level, pos);
        EnergyNetworks.invalidate(level);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof TeleporterEntity gate)
            gate.assign(player);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof TeleporterEntity gate)) return;
        gate.showPortal(level);
        level.scheduleTick(pos, this, 20);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Juganism.mufflingUpgrade)) return MufflingUpgrade.change(level, pos, player, stack);
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (state.getValue(MufflingUpgrade.LEVEL) > 0 && player.isShiftKeyDown() && player.getMainHandItem().isEmpty())
            return MufflingUpgrade.change(level, pos, player, ItemStack.EMPTY);
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof TeleporterEntity gate) {
            if (gate.assign(server)) server.openMenu(gate);
            else server.sendOverlayMessage(Component.literal("This teleporter is private."));
        }
        return InteractionResult.SUCCESS;
    }

    static final class Remote extends Item implements Chargeable {
        Remote(Item.Properties properties) { super(properties.stacksTo(1)); }
        @Override public long baseCapacity() { return 1_000_000; }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!JugcraftConfig.isFeatureEnabled("machines") || player.isSpectator()) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) {
                int mode = hand == InteractionHand.MAIN_HAND ? 1 : 2;
                server.openMenu(new ExtendedMenuProvider<Integer>() {
                    @Override public Component getDisplayName() { return getName(player.getItemInHand(hand)); }
                    @Override public Integer getScreenOpeningData(ServerPlayer p) { return mode; }
                    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                        return new TeleporterMenu(id, inventory, null, mode);
                    }
                });
            }
            return InteractionResult.SUCCESS;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> lines, TooltipFlag flag) {
            lines.accept(Component.literal(String.format(Locale.ROOT, "F%d   %,d / %,d JE",
                    1 + stack.getOrDefault(Juganism.teleporterFrequency, 0), Chargeable.energy(stack), Chargeable.capacity(stack))));
            lines.accept(Component.literal("Use to travel to your nearest loaded gate on this frequency."));
        }
    }
}
