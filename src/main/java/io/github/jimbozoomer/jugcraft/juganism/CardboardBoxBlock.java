package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.CHEST_TYPE;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;

/** Move an ordinary block or one self-contained store. Never deserialize arbitrary block-entity NBT. */
public final class CardboardBoxBlock extends BaseEntityBlock {
    static final BooleanProperty STORAGE = BooleanProperty.create("storage");
    private static final TagKey<Block> FIXED = TagKey.create(Registries.BLOCK, Identifier.parse("c:relocation_not_supported"));

    record Parcel(BlockState state, ItemContainerContents items, Optional<Component> name) {
        static final Codec<Parcel> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("state").forGetter(Parcel::state),
                ItemContainerContents.CODEC.optionalFieldOf("items", ItemContainerContents.EMPTY).forGetter(Parcel::items),
                ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(Parcel::name)
        ).apply(i, Parcel::new));
    }

    CardboardBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STORAGE, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STORAGE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(STORAGE, context.getItemInHand().has(Juganism.packedBlock));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Cell(pos, state); }

    private static boolean storage(BlockState state) {
        return state.is(Blocks.BARREL) && !state.getValue(OPEN)
                || state.is(Blocks.CHEST) && state.getValue(CHEST_TYPE) == ChestType.SINGLE;
    }

    private static boolean safeBlock(BlockState state) {
        if (!state.getFluidState().isEmpty() || state.isAir()
                || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace()
                        .equals("minecraft")) return false;
        if (storage(state)) return true;
        if (state.hasBlockEntity() || state.getBlock().asItem() == net.minecraft.world.item.Items.AIR) return false;
        return state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS) || state.is(BlockTags.WOOL)
                || state.is(BlockTags.TERRACOTTA) || state.getBlock() instanceof RotatedPillarBlock
                || state.getBlock().getClass() == Block.class || state.is(Blocks.GLASS)
                || state.getBlock() instanceof net.minecraft.world.level.block.StainedGlassBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.GlazedTerracottaBlock;
    }

    private static @Nullable Parcel readParcel(ServerLevel world, BlockPos pos) {
        var state = world.getBlockState(pos);
        if (!safeBlock(state) || state.is(FIXED) || state.getDestroySpeed(world, pos) < 0) return null;
        if (!storage(state)) return new Parcel(state, ItemContainerContents.EMPTY, Optional.empty());
        if (!(world.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity store)
                || store.getLootTable() != null || !store.getEntitiesWithContainerOpen().isEmpty()
                || store.collectComponents().has(DataComponents.LOCK)) return null;
        var contents = NonNullList.withSize(store.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < contents.size(); i++) {
            var item = store.getItem(i);
            if (!item.isEmpty() && (!item.getItem().canFitInsideContainerItems()
                    || item.has(DataComponents.CONTAINER) || item.has(DataComponents.BUNDLE_CONTENTS))) return null;
            contents.set(i, item.copy());
        }
        return new Parcel(state, ItemContainerContents.fromItems(contents), Optional.ofNullable(store.getCustomName()));
    }

    private static boolean allowed(ServerPlayer player, ServerLevel world, BlockPos pos, Direction face, ItemStack held) {
        return Juganism.canModify(player, world, pos, face, held) && Authority.mayChange(world, player, pos);
    }

    boolean pack(ServerLevel world, BlockPos pos, ServerPlayer player, Direction face, ItemStack held) {
        if (!held.is(asItem()) || held.has(Juganism.packedBlock) || !allowed(player, world, pos, face, held)) return false;
        Parcel parcel = readParcel(world, pos);
        if (parcel == null) return false;
        var box = defaultBlockState().setValue(STORAGE, true);
        // As for a piston move, skip the previous container's drop hook.
        if (!world.setBlock(pos, box, UPDATE_ALL | UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS)) return false;
        var cell = (Cell)world.getBlockEntity(pos);
        cell.parcel = parcel;
        cell.setChanged();
        held.consume(1, player);
        return true;
    }

    boolean unpack(ServerLevel world, BlockPos pos, ServerPlayer player, Direction face) {
        if (!allowed(player, world, pos, face, ItemStack.EMPTY)
                || !(world.getBlockEntity(pos) instanceof Cell cell) || cell.parcel == null) return false;
        Parcel parcel = cell.parcel;
        BlockState state = parcel.state;
        if (!safeBlock(state) || !state.canSurvive(world, pos) || !world.setBlockAndUpdate(pos, state)) return false;
        if (storage(state)) {
            var store = (RandomizableContainerBlockEntity)world.getBlockEntity(pos);
            parcel.name.ifPresent(name -> {
                var label = new ItemStack(state.getBlock());
                label.set(DataComponents.CUSTOM_NAME, name);
                store.applyComponentsFromItemStack(label);
            });
            var stacks = NonNullList.withSize(store.getContainerSize(), ItemStack.EMPTY);
            parcel.items.copyInto(stacks);
            for (int i = 0; i < stacks.size(); i++) store.setItem(i, stacks.get(i));

            store.setChanged();
            world.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        if (!player.hasInfiniteMaterials()) player.getInventory().placeItemBackInInventory(
                new ItemStack(this), net.minecraft.util.Prediction.SERVER_ONLY);
        return true;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (!state.getValue(STORAGE)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Cell cell && cell.parcel != null) {
            if (player.isShiftKeyDown()) {
                if (!unpack((ServerLevel)level, pos, server, hit.getDirection())) return InteractionResult.FAIL;
            } else {
                server.sendOverlayMessage(Component.literal("Packed ").append(cell.parcel.state.getBlock().getName()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    static final class Box extends BlockItem {
        Box(Block block, Properties properties) { super(block, properties.useBlockDescriptionPrefix()); }
        @Override public boolean canFitInsideContainerItems() { return false; }

        @Override public InteractionResult useOn(UseOnContext context) {
            if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown()
                    || context.getItemInHand().has(Juganism.packedBlock)) return super.useOn(context);
            if (context.getPlayer() instanceof ServerPlayer player && !Juganism.cardboardBox.pack(
                    (ServerLevel)context.getLevel(), context.getClickedPos(), player, context.getClickedFace(),
                    context.getItemInHand())) {
                player.sendOverlayMessage(Component.literal("Cannot pack that block here."));
                return InteractionResult.FAIL;
            }
            return InteractionResult.SUCCESS;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            var packed = stack.get(Juganism.packedBlock);
            if (packed == null) {
                tooltip.accept(Component.literal("Sneak-use on a building block, single chest or barrel."));
            } else {
                tooltip.accept(Component.literal("Packed ").append(packed.state.getBlock().getName()));
                tooltip.accept(Component.literal("Place and sneak-use with an empty hand to unpack."));
            }
        }
    }

    static final class Cell extends BlockEntity {
        private @Nullable Parcel parcel;
        Cell(BlockPos pos, BlockState state) { super(Juganism.cardboardBoxType, pos, state); }

        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            if (parcel != null) output.store("parcel", Parcel.CODEC, parcel);
        }
        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            parcel = input.read("parcel", Parcel.CODEC).orElse(null);
        }
        @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
            super.collectImplicitComponents(builder);
            if (parcel != null) {
                builder.set(Juganism.packedBlock, parcel);
                builder.set(DataComponents.MAX_STACK_SIZE, 1);
            }
        }
        @Override protected void applyImplicitComponents(DataComponentGetter components) {
            super.applyImplicitComponents(components);
            parcel = components.get(Juganism.packedBlock);
        }
    }
}
