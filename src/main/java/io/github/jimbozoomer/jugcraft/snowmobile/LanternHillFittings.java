package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.WesternDistrict;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

final class LanternHillFittings {
    private LanternHillFittings() {}

    static void register() {
        LanternHillFlags.register();
        var phase = Jugcraft.id("sled_rack");
        UseBlockCallback.EVENT.addPhaseOrdering(Jugcraft.id("rental_interiors"), phase);
        UseBlockCallback.EVENT.addPhaseOrdering(phase, Jugcraft.id("public_sled_launch"));
        UseBlockCallback.EVENT.addPhaseOrdering(phase, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(phase, LanternHillFittings::useRack);
        fitting("groomed_snow_slab", Blocks.SNOW_BLOCK, SlabBlock::new, CreativeModeTabs.BUILDING_BLOCKS);
        fitting("lantern_hill_start_gate", Blocks.SPRUCE_FENCE_GATE, Gate::new, CreativeModeTabs.FUNCTIONAL_BLOCKS);
        fitting("lantern_hill_record_board", Blocks.DARK_OAK_PLANKS, Board::new, CreativeModeTabs.FUNCTIONAL_BLOCKS);
    }

    private static InteractionResult useRack(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (!state.is(Blocks.SPRUCE_SHELF) || !(level instanceof ServerLevel server)) return InteractionResult.PASS;
        var origin = WesternDistrict.lanternHillOrigin(server);
        if (origin == null || !LanternHillCourse.INSTANCE.shelves.contains(pos.subtract(origin))) return InteractionResult.PASS;
        if (player.isSpectator() || !player.isAlive() || hand != InteractionHand.MAIN_HAND
                || !LandRegistry.mayBuild(player, level, pos) || state.getValue(ShelfBlock.POWERED)
                || !(level.getBlockEntity(pos) instanceof ShelfBlockEntity shelf)) return InteractionResult.FAIL;
        var held = player.getItemInHand(hand);
        if (!kitOrEmpty(held) || !shelf.getItems().stream().allMatch(LanternHillFittings::kitOrEmpty)) return InteractionResult.FAIL;
        return state.useItemOn(held, level, player, hand, hit);
    }

    private static boolean kitOrEmpty(ItemStack stack) {
        return stack.isEmpty() || stack.is(HillSleds.RUNNER_ITEM) || stack.is(HillSleds.TOBOGGAN_ITEM) || stack.is(HillSleds.KICKSLED_ITEM);
    }

    static void fitting(String id, Block like, Function<BlockBehaviour.Properties, Block> create, ResourceKey<CreativeModeTab> tab) {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(id));
        var block = Registry.register(BuiltInRegistries.BLOCK, key, create.apply(BlockBehaviour.Properties.ofFullCopy(like).noOcclusion().setId(key)));
        var itemKey = ResourceKey.create(Registries.ITEM, Jugcraft.id(id));
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(tab).register(out -> out.accept(item));
    }

    private static final class Board extends FacingDecorationBlock {
        Board(Properties p) { super(p, new double[]{0,0,5,16,16,11}); }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos at, Player who, BlockHitResult hit) {
            if (who instanceof ServerPlayer player) LanternHillRaces.readBoard(player);
            return InteractionResult.SUCCESS;
        }
    }

    static void openGate(ServerLevel level, BlockPos at) {
        if (!level.hasChunkAt(at)) return;
        var state = level.getBlockState(at);
        if (state.getBlock() instanceof Gate && !state.getValue(BlockStateProperties.OPEN)) {
            level.setBlockAndUpdate(at, state.setValue(BlockStateProperties.OPEN, true));
            level.playSound(null, at, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, .55F, 1.1F);
            level.scheduleTick(at, state.getBlock(), 38);
        }
    }

    private static final class Gate extends FacingDecorationBlock {
        Gate(Properties p) {
            super(p, new double[]{1,0,4,7,16,12});
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.OPEN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(BlockStateProperties.OPEN);
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos at, RandomSource random) {
            if (state.getValue(BlockStateProperties.OPEN)) level.setBlockAndUpdate(at, state.setValue(BlockStateProperties.OPEN, false));
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos at, Player who, BlockHitResult hit) {
            if (level instanceof ServerLevel server) openGate(server, at);
            return InteractionResult.SUCCESS;
        }
    }
}

