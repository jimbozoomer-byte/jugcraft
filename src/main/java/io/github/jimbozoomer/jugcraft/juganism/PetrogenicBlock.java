package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.machine.MachineShell;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Both stone makers share one controller. The Plant routes each capability to its marked socket. */
public class PetrogenicBlock extends FacingWorkshopBlock implements WorldlyContainerHolder {
    public final boolean plant;
    public final int capacity, tank, lines, outputs;
    public ExtendedMenuType<PetrogenicMenu, BlockPos> menu;
    static final int WATER = 0, LAVA = 1, POWER = 2, SPEED = 3, ECONOMY = 4, MUFFLER = 5,
            HYDRO = 6, MAGMA = 7, ANCHOR = 8, FIRST = 9;

    PetrogenicBlock(Properties properties, boolean plant) {
        super(properties);
        this.plant = plant;
        capacity = plant ? 64_000_000 : 160_000;
        tank = plant ? 2_000_000 : 16_000;
        lines = plant ? 8 : 1;
        outputs = plant ? 36 : 1;
    }

    boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case POWER -> stack.getItem() instanceof EnergyItems.Reservoir && Chargeable.energy(stack) > 0;
            case SPEED -> stack.is(Juganism.speedUpgrade);
            case ECONOMY -> stack.is(Juganism.energyUpgrade);
            case MUFFLER -> stack.is(Juganism.mufflingUpgrade);
            case HYDRO -> plant && stack.is(Juganism.hydroCondenser);
            case MAGMA -> plant && stack.is(Juganism.magmaSynthesizer);
            case ANCHOR -> plant && stack.is(Juganism.anchorUpgrade);
            case WATER, LAVA -> stack.is(slot == WATER ? Items.WATER_BUCKET : Items.LAVA_BUCKET)
                    && stack.getComponentsPatch().isEmpty();
            default -> false;
        };
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return !plant || state.getValue(Plant.PART) == 0 ? new PetrogenicEntity(pos, state) : null;
    }

    static @Nullable PetrogenicEntity master(BlockState state, LevelAccessor level, BlockPos pos) {
        var facing = state.getValue(HORIZONTAL_FACING);
        var center = state.hasProperty(Plant.PART) ? Plant.SHELL.shape().masterPos(pos, facing, state.getValue(Plant.PART)) : pos;
        if (!level.hasChunkAt(center) || !(level.getBlockEntity(center) instanceof PetrogenicEntity unit)
                || unit.isRemoved() || !unit.getBlockState().is(state.getBlock())
                || unit.getBlockState().getValue(HORIZONTAL_FACING) != facing) return null;
        return unit;
    }

    /** Return the tank number, 2 for a dual inlet, or -1. Side always points away from the machine. */
    int inlet(BlockState state, @Nullable Direction side) {
        if (side == null) return -1;
        var facing = state.getValue(HORIZONTAL_FACING);
        if (!plant) return side.getAxis().isHorizontal() && side.getAxis() != facing.getAxis() ? 2 : -1;
        var at = Plant.SHELL.shape().offsets().get(state.getValue(Plant.PART));
        if (side != facing.getOpposite() || at.getY() != 0 || at.getZ() != 1 || at.getX() == 0) return -1;
        return at.getX() == 1 ? WATER : LAVA;
    }
    boolean poweredFace(BlockState state, @Nullable Direction side) {
        if (!plant) return true;
        var at = Plant.SHELL.shape().offsets().get(state.getValue(Plant.PART));
        return at.getY() == 0 && at.getX() == 0 && at.getZ() == 1
                && side == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    @Override public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        if (!plant) return master(state, level, pos);
        var at = Plant.SHELL.shape().offsets().get(state.getValue(Plant.PART));
        if (at.getY() != 0 || at.getZ() != -1 || at.getX() == 0) return null;
        var unit = master(state, level, pos);
        return unit == null ? null : unit.outlets[at.getX() == 1 ? 0 : 1];
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof PetrogenicEntity unit) unit.run(level);
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                             @Nullable Orientation orientation, boolean moved) {
        if (level.isClientSide()) return;
        var unit = master(state, level, pos);
        if (unit != null) unit.wake();
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            var unit = master(state, level, pos);
            if (unit == null || !unit.stillValid(server)
                    || !Juganism.canModify(server, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            server.openMenu(unit);
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        int bay = accepts(HYDRO, stack) ? HYDRO : accepts(MAGMA, stack) ? MAGMA : -1;
        if (bay < 0 || !player.isShiftKeyDown()) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (player instanceof ServerPlayer server) {
            var unit = master(state, level, pos);
            if (unit == null || !unit.stillValid(server) || !unit.canOpen(player)
                    || !Juganism.canModify(server, level, pos, hit.getDirection(), stack)) return InteractionResult.FAIL;
            ItemStack fitted = unit.getItem(bay);
            if (fitted.getCount() < 4 && (fitted.isEmpty() || ItemStack.isSameItemSameComponents(fitted, stack))) {
                unit.setItem(bay, stack.copyWithCount(fitted.getCount() + 1));
                stack.consume(1, player);
            }
            server.sendOverlayMessage(Component.literal(unit.getItem(bay).getHoverName().getString()
                    + "   " + unit.getItem(bay).getCount() + " / 4"));
        }
        return InteractionResult.SUCCESS;
    }

    static final class Portable extends BlockItem {
        Portable(PetrogenicBlock block, Properties props) { super(block, props.useBlockDescriptionPrefix().stacksTo(1)); }
        @Override public boolean canFitInsideContainerItems() { return false; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                               Consumer<Component> text, TooltipFlag flag) {
            text.accept(Component.literal(((PetrogenicBlock)getBlock()).plant ?
                "Eight lines. Place at the bottom center of a clear 3 x 3 x 3 space." :
                "Feed water and lava from the sides. Collect from the front."));
            if (stack.has(Juganism.petrogenicSettings)) text.accept(Component.literal("Saved products and tanks"));
        }
    }

    static final class Plant extends PetrogenicBlock implements StructureGhost.Source {
        static final MachineShell SHELL = MachineShell.read("petrogenic_synthesis_plant");
        static final IntegerProperty PART = SHELL.index(), LEVEL = IntegerProperty.create("level", 0, 4);
        Plant(Properties properties) {
            super(properties, true);
            registerDefaultState(defaultBlockState().setValue(PART, 0).setValue(LEVEL, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(PART, LEVEL);
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHELL.collision(state.getValue(PART), state.getValue(HORIZONTAL_FACING), false);
        }
        @Override public StructureGhost ghost(BlockPlaceContext ctx) {
            return EngineeringShell.preview(SHELL, super.getStateForPlacement(ctx), ctx);
        }
        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            return EngineeringShell.placement(ghost(context), context);
        }
        @Override public void setPlacedBy(Level level, BlockPos center, BlockState state, @Nullable LivingEntity player, ItemStack stack) {
            super.setPlacedBy(level, center, state, player, stack);
            if (!(level instanceof ServerLevel world)) return;
            EngineeringShell.place(SHELL, world, center, state);
            if (world.getBlockEntity(center) instanceof PetrogenicEntity controller) {
                if (player instanceof ServerPlayer owner) controller.owner = owner.getUUID();
                controller.setChanged();
            }
        }
        @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (level instanceof ServerLevel world && player.hasInfiniteMaterials() && state.getValue(PART) != 0) {
                var unit = master(state, world, pos);
                if (unit != null) world.removeBlock(unit.getBlockPos(), false);
            }
            return super.playerWillDestroy(level, pos, state, player);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            EngineeringShell.remove(SHELL, level, pos, state);
        }
    }
}
