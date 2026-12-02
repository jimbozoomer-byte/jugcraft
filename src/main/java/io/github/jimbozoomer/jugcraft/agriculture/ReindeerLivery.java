package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public final class ReindeerLivery {
    public static BlockEntityType<NameplateEntity> NAMEPLATE_ENTITY;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 3);
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    private ReindeerLivery() {}

    public static void register() {
        Block gate = block("antler_stall_gate", Blocks.SPRUCE_FENCE_GATE, p -> new FenceGateBlock(WoodType.SPRUCE, p));
        Block plate = block("brass_stall_nameplate", Blocks.SPRUCE_PLANKS, Nameplate::new);
        Block feed = block("reindeer_feed_bin", Blocks.SPRUCE_PLANKS, FeedBin::new);
        Block hook = block("stable_harness_hook", Blocks.SPRUCE_PLANKS, HarnessHook::new);
        Block rug = block("red_drivers_rug", Blocks.CARPET.red(), p -> new WoolCarpetBlock(DyeColor.RED, p));
        NAMEPLATE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("brass_stall_nameplate"),
                FabricBlockEntityTypeBuilder.create(NameplateEntity::new, plate).build());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            for (Block piece : List.of(gate, plate, feed, hook, rug)) output.accept(piece);
        });
    }

    private static Block block(String path, Block material, Function<BlockBehaviour.Properties, Block> factory) {
        var id = Jugcraft.id(path);
        var key = ResourceKey.create(Registries.BLOCK, id);
        var block = Registry.register(BuiltInRegistries.BLOCK, key,
                factory.apply(BlockBehaviour.Properties.ofFullCopy(material).noOcclusion().setId(key)));
        var itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    private abstract static class WallFitting extends WallDecorationBlock {
        WallFitting(Properties properties, double depth, double low, double high) {
            super(properties, depth, low, high);
        }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            Direction face = context.getClickedFace();
            if (face.getAxis().isHorizontal()) {
                BlockState onFace = defaultBlockState().setValue(FACING, face);
                if (onFace.canSurvive(context.getLevel(), context.getClickedPos())) return onFace;
            }
            return super.getStateForPlacement(context);
        }

        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }
    }

    public static final class NameplateEntity extends SpookySignBlockEntity {
        public NameplateEntity(BlockPos pos, BlockState state) { super(NAMEPLATE_ENTITY, pos, state); }
    }

    private static final class Nameplate extends WallFitting implements EntityBlock {
        Nameplate(Properties properties) { super(properties.noCollision().strength(1F).sound(SoundType.COPPER), 2, 1, 15); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new NameplateEntity(pos, state); }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Items.NAME_TAG)) return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
            if (!Authority.mayChange(level, player, pos)) return InteractionResult.FAIL;
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof NameplateEntity sign) {
                Component name = stack.get(DataComponents.CUSTOM_NAME);
                if (name == null || name.getString().isBlank()) player.sendOverlayMessage(Component.translatable("message.jugcraft.livery.label"));
                else sign.paint(name.getString());
            }
            return InteractionResult.SUCCESS;
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof NameplateEntity sign)) return InteractionResult.PASS;
            if (player.isSecondaryUseActive()) {
                if (!Authority.mayChange(level, player, pos)) return InteractionResult.FAIL;
                if (!level.isClientSide()) sign.paint("");
            } else if (!level.isClientSide()) {
                player.sendOverlayMessage(sign.text().isEmpty() ? Component.translatable("message.jugcraft.livery.label")
                        : Component.literal(sign.text()));
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class FeedBin extends FacingDecorationBlock {
        FeedBin(Properties properties) {
            super(properties, new double[]{1, 0, 2, 15, 10, 14});
            registerDefaultState(defaultBlockState().setValue(LEVEL, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
            int portions = state.getValue(LEVEL);
            if (stack.isEmpty()) {
                return portions == 0 ? InteractionResult.PASS : exchange(level, pos, player, stack, Items.WHEAT,
                        state.setValue(LEVEL, portions - 1), SoundEvents.GRASS_HIT);
            }
            if (portions == 3 || !plain(stack, Items.WHEAT)) return InteractionResult.PASS;
            return exchange(level, pos, player, stack, Items.WHEAT, state.setValue(LEVEL, portions + 1), SoundEvents.GRASS_PLACE);
        }
    }

    private static final class HarnessHook extends WallFitting {
        HarnessHook(Properties properties) {
            super(properties.noCollision(), 7, 2, 14);
            registerDefaultState(defaultBlockState().setValue(OCCUPIED, false));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(OCCUPIED);
        }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
            boolean hung = state.getValue(OCCUPIED);
            if (hung ? !stack.isEmpty() : !plain(stack, Items.LEAD)) return InteractionResult.PASS;
            return exchange(level, pos, player, stack, Items.LEAD, state.setValue(OCCUPIED, !hung), hung ? SoundEvents.LEAD_UNTIED : SoundEvents.LEAD_TIED);
        }
    }

    private static boolean plain(ItemStack stack, Item item) {
        return stack.is(item) && ItemStack.isSameItemSameComponents(stack, item.getDefaultInstance());
    }

    private static InteractionResult exchange(Level level, BlockPos pos, Player player, ItemStack held, Item stored,
                                               BlockState updated, SoundEvent sound) {
        if (!Authority.mayChange(level, player, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide() && level.setBlock(pos, updated, Block.UPDATE_ALL)) {
            if (held.isEmpty()) {
                var taken = new ItemStack(stored);
                if (!player.getInventory().add(taken)) Block.popResource(level, pos, taken);
            } else held.consume(1, player);
            level.playSound(null, pos, sound, SoundSource.BLOCKS, .65F, 1F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
