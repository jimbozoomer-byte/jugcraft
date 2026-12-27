package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import org.jspecify.annotations.Nullable;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;


/** Receiver faces point away from the destination. Only the floor pad is a cable endpoint. */
public class QuantumCharger extends BaseEntityBlock {
    static final long RESERVE = 1_000_000_000L, PLAYER_LIMIT = 256_000_000L;
    private static final Map<Direction, VoxelShape> PLATES = Shapes.rotateAll(Block.box(0, 0, 13, 16, 16, 16));
    public ExtendedMenuType<ChargerMenu, BlockPos> menu;
    public final int tier;

    QuantumCharger(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(facing(), Direction.NORTH).setValue(LIT, false));
    }

    public static final class Pad extends QuantumCharger implements EnergyConnectable {
        Pad(Properties properties) { super(properties, 0); }
        @Override EnumProperty<Direction> facing() { return HORIZONTAL_FACING; }
    }
    EnumProperty<Direction> facing() { return FACING; }
    public boolean pad() { return tier == 0; }
    public long rate() { return pad() ? PLAYER_LIMIT : Juganism.CUBES.get(tier - 1).rate; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(facing(), LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(facing(), pad() ? context.getHorizontalDirection().getOpposite() : context.getClickedFace());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(facing(), rotation.rotate(state.getValue(facing())));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(facing())));
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ChargerEntity(pos, state); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (pad() ? ChargepadBlock.SHAPES : PLATES).get(state.getValue(facing()));
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this) && pad()) EnergyNetworks.invalidate(level);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (pad()) EnergyNetworks.invalidate(level);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof ChargerEntity device)
            device.assign(player);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof ChargerEntity device) device.pulse(level);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                        Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof ChargerEntity device) {
            if (device.assign(server)) server.openMenu(device);
            else server.sendOverlayMessage(Component.literal("Only the owner can change this frequency."));
        }
        return InteractionResult.SUCCESS;
    }

    static void chargeFeet(ServerLevel level, ServerPlayer player) {
        var box = player.getBoundingBox();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        long remaining = PLAYER_LIMIT;
        for (int x = (int)Math.floor(box.minX); x < box.maxX; x++)
            for (int z = (int)Math.floor(box.minZ); z < box.maxZ; z++) {
                pos.set(x, player.blockPosition().getY(), z);
                if (level.hasChunkAt(pos) && level.getBlockState(pos).getBlock() instanceof Pad
                        && level.getBlockEntity(pos) instanceof ChargerEntity charger) {
                    remaining -= charger.charge(level, player, remaining);
                    if (remaining == 0) return;
                }
            }
    }

    static long initialEnergy(CraftingInput input) {
        long stored = 0;
        for (ItemStack part : input.items()) {
            if (part.getItem() instanceof EnergyItems.Reservoir
                    || part.getItem() instanceof BlockItem item && item.getBlock() instanceof QuantumCharger)
                stored += Math.clamp(Chargeable.energy(part), 0L, RESERVE + 1);
        }
        return stored;
    }

    static ItemStack upgrade(CraftingInput input, ItemStack result) {
        long stored = initialEnergy(input);
        if (stored > RESERVE) return ItemStack.EMPTY;
        if (stored > 0) Chargeable.setEnergy(result, stored);
        for (ItemStack part : input.items())
            if (part.getItem() instanceof BlockItem item && item.getBlock() instanceof QuantumCharger)
                result.set(Juganism.chargerMode, part.getOrDefault(Juganism.chargerMode, 0) % 3);
        return result;
    }
}
