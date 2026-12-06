package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

final class CoquetteDecor {
    private CoquetteDecor() {}

    enum Mount { WALL, BRANCH, SURFACE }

    static void register() {
        var wool = Blocks.WOOL.pink();
        var wood = Blocks.SPRUCE_PLANKS;
        WinterMasonry.register();
        MarketStudies.register();
        MerchantFittings.register();
        LookingGlass.register();
        BlackpineAtlas.register();
        CarolGlobe.register();
        registerShops();
        // The Hollow souvenirs share placement, support and light behavior with the holiday collection.
        ChristmasFurnishings.register("krampus_toll_bell", wood, p -> new Chimes(p,2,1,2,14,16,14));
        ChristmasFurnishings.register("krampus_wreath", wood, p -> new Piece(p.noCollision(),Mount.WALL,2,0,12,14,16,16));
        souvenir("rose_cloche",false,2,0,2,14,15,14);
        souvenir("vanity",true,1,0,4,15,15,12);
        souvenir("slippers",false,1,0,1,15,6,15);
        souvenir("toy_stage",true,0,0,3,16,16,12);
        souvenir("harp",false,1,0,2,14,15,14);
        souvenir("opera_cake",false,1,0,1,15,16,15);
        souvenir("parade_clock",false,1,0,4,15,16,11);
        souvenir("drum",false,2,0,2,14,12,14);
        souvenir("turnkey",false,2,0,3,14,15,13);
        souvenir("toy_train",true,0,0,4,16,11,12);
        souvenir("toy_fort",true,0,0,3,16,16,13);
        souvenir("rocker",false,1,0,5,15,14,11);
        souvenir("vigil",true,2,0,2,14,15,14);
        souvenir("lantern",true,3,0,3,13,16,13);
        souvenir("dipper",false,1,0,4,15,14,12);
        souvenir("organ",false,0,0,4,16,15,12);
        souvenir("toy_abbey",true,1,0,3,15,16,13);
        souvenir("skull",true,3,0,3,13,16,13);
        souvenir("trap",false,3,0,2,13,13,14);
        souvenir("sorter",false,0,0,3,16,12,12);
        souvenir("chimney",false,2,0,3,14,15,13);
        souvenir("deer",true,2,0,5,16,15,11);
        souvenir("toy_depot",true,0,0,0,16,13,13);
        souvenir("stampdesk",false,1,0,3,15,7,13);
        for (var crew:io.github.jimbozoomer.jugcraft.krampus.ElfCrew.values())
            souvenir(crew.standard(),false,0,0,4,16,16,12);
        souvenir("diva_figure",false,1,0,3,15,15,13);
        souvenir("regent_figure",false,3,0,3,13,16,13);
        souvenir("miser_figure",true,3,0,3,13,16,13);
        souvenir("claus_figure",false,3,0,3,13,15,13);
        souvenir("throne",true,1,0,2,15,16,14);
        souvenir("purse",false,2,0,1,15,9,14);
        souvenir("standard",false,2,0,5,15,16,11);
        souvenir("pack",false,2,0,4,14,13,12);
        souvenir("fire",true,2,0,2,14,16,14);
        souvenir("scales",true,0,0,4,16,15,12);
        souvenir("soup",false,0,0,1,16,13,15);
        souvenir("bedroll",false,2,0,0,14,3,16);
        souvenir("sled",false,1,0,4,15,9,12);
        souvenir("post_slot",false,1,0,3,15,14,12);
        souvenir("loom",false,1,0,5,15,12,11);
        souvenir("bell_rack",false,1,0,5,15,14,11);
        souvenir("letterbox",false,3,0,2,13,14,13);
        souvenir("ledger",false,1,0,2,15,11,14);
        souvenir("raven",false,3,0,2,13,13,14);
        souvenir("spindle",false,1,0,3,15,13,13);
        souvenir("imp",false,3,0,3,13,15,11);
        souvenir("bent_fir",true,1,0,2,15,16,15);
        souvenir("tower",true,2,0,2,14,16,14);
        souvenir("candelabrum",true,1,0,4,15,15,12);
        souvenir("king",false,3,0,3,13,16,13);
        souvenir("sleigh",false,0,0,4,16,11,12);
        souvenir("coal_sack",false,2,0,2,14,14,14);
        piece("bluebell_theatre", wood, Mount.SURFACE, 0,0,4,16,16,12);
        piece("bluebell_ballerina", wood, Mount.SURFACE, 3,0,3,13,16,13);
        piece("bluebell_carriage", wood, Mount.SURFACE, 1,0,2,15,16,14);
        piece("bluebell_polar_bear", wood, Mount.SURFACE, 2,0,3,14,15,13);
        piece("bluebell_seal_pup", wood, Mount.SURFACE, 1,0,1,15,12,16);
        piece("bluebell_piano", wood, Mount.SURFACE, 1,0,4,15,14,13);
        piece("bluebell_macaron_stand", wood, Mount.SURFACE, 2,0,2,14,15,14);
        piece("bluebell_cocoa_tray", wood, Mount.SURFACE, 1,0,1,15,8,15);
        lamp("bluebell_porcelain_fir", Mount.SURFACE, 2,0,2,14,16,14);
        lamp("bluebell_moon", Mount.BRANCH, 2,0,5,14,16,9);
        piece("bluebell_snow_mobile", wood, Mount.BRANCH, 0,0,3,16,16,13);
        lamp("bluebell_bells", Mount.BRANCH, 1,0,5,15,16,11);
        piece("bluebell_stockings", wood, Mount.WALL, 1,0,12,15,16,17);
        piece("bluebell_bunny_wreath", wood, Mount.WALL, 1,0,10,15,15,16);
        piece("bluebell_cuckoo_chalet", wood, Mount.WALL, 2,0,11,14,16,16);
        lamp("bluebell_toy_train", Mount.SURFACE, 1,0,4,15,14,11);
        piece("velvet_tree_bow", wool, Mount.WALL, 1, 1, 10, 15, 15, 16);
        piece("pearl_swag", wool, Mount.WALL, 0, 0, 10, 16, 14, 16);
        piece("ballet_stocking", wool, Mount.WALL, 1, 1, 10, 14, 16, 16);
        piece("bottlebrush_tree", wood, Mount.SURFACE, 3, 0, 3, 13, 15, 13);
        ChristmasFurnishings.register("coquette_lace_tree_skirt", wool, Skirt::new);
        piece("rosebud_baubles", Blocks.GLASS, Mount.BRANCH, 2, 1, 5, 15, 16, 12);
        piece("fairy_topper", wool, Mount.SURFACE, 1, 0, 6, 15, 15, 10);
        piece("velvet_wreath", wool, Mount.WALL, 1, 1, 10, 15, 16, 16);
        piece("porcelain_swan", Blocks.CLAY, Mount.SURFACE, 2, 0, 5, 14, 9, 11);
        piece("slipper_globe", Blocks.GLASS, Mount.SURFACE, 3, 0, 3, 13, 11, 13);
        ChristmasFurnishings.register("coquette_ribbon_music_box", wood, MusicBox::new);
        candle("bow_candlesticks", Blocks.CLAY, SoundType.LANTERN, 2.8, 0, 4.5, 12.9, 11.5, 11.6);
        candle("teacup_candle", Blocks.CLAY, SoundType.DECORATED_POT, 2, 0, 3, 14, 7, 13);
        piece("heart_locket", Blocks.CLAY, Mount.BRANCH, 2, 2, 5, 14, 16, 11);
        piece("hatbox_gifts", wool, Mount.SURFACE, 2.6, 0, 3.4, 14.7, 11.2, 13.6);
        piece("mistletoe", wool, Mount.BRANCH, 1, 0, 5, 16, 16, 11);
        ChristmasFurnishings.register("coquette_velvet_runner", wool, Runner::new);
        ChristmasFurnishings.register("coquette_angel_chimes", Blocks.CLAY, Chimes::new);
        piece("bonbon_tray", Blocks.CLAY, Mount.SURFACE, 1.8, 0, 2.5, 14.2, 9, 13.5);
        piece("fireside_cushion", wool, Mount.SURFACE, 1.3, 0, 2.6, 14.7, 4.5, 13.7);

        ChristmasFurnishings.register("coquette_pink_christmas_tree", wood, BlushFir.Parlor::new);
        ChristmasFurnishings.register("coquette_grand_pink_christmas_tree", wood, BlushFir.Grand::new);
        piece("rocking_horse", wood, Mount.SURFACE, 0,0,5,16,13,11);
        piece("porcelain_fawn", Blocks.CLAY, Mount.SURFACE, 3,0,4,14,15,10);
        piece("ribbon_teddy", wool, Mount.SURFACE, 3,0,4,13,13,11);
        piece("sugarplum_dancer", Blocks.CLAY, Mount.SURFACE, 3,0,3,13,16,13);
        ChristmasFurnishings.register("coquette_winter_carousel", wood, p -> new MusicBox(p, true));
        piece("pink_poinsettia", Blocks.CLAY, Mount.SURFACE, 2,0,2,14,11,14);
        piece("macaron_tree", Blocks.CLAY, Mount.SURFACE, 2,0,2,14,13,14);
        piece("strawberry_showcake", Blocks.CLAY, Mount.SURFACE, 2,0,2,14,9,14);
        piece("gift_sleigh", wood, Mount.SURFACE, 0,0,3,15,10,12);
        piece("heart_wreath", wool, Mount.WALL, 1,1,11,15,15,16);
        piece("ribbon_festoon", wool, Mount.WALL, 0,4,12,16,15,16);
        piece("bow_mirror", Blocks.GLASS, Mount.WALL, 2,1,12,14,16,16);
        piece("heart_mittens", wool, Mount.WALL, 2,1,13,14,16,16);
        piece("ribbon_skates", wool, Mount.WALL, 0,1,13,16,16,16);
        piece("gilt_star", Blocks.CLAY, Mount.BRANCH, 3,1,6,13,16,9);
        ChristmasFurnishings.register("coquette_sleigh_bells", Blocks.CLAY,
                p -> new Chimes(p, 2.6,2.6,5,13.4,16,11));
        piece("crystal_icicles", Blocks.GLASS, Mount.BRANCH, 4,0,3,12,16,12);
        lamp("snow_cottage", Mount.SURFACE, 2,0,2,14,11,14);
        lamp("peppermint_lantern", Mount.SURFACE, 4,0,4,12,15,12);
        lamp("pearl_chandelier", Mount.BRANCH, 1,1,1,15,16,15);
    }

    private static void registerShops() {
        shop("chocolate_shop_counter", Mount.SURFACE, false, 0,0,0,16,16,16);
        shop("chocolate_shop_case", Mount.SURFACE, false, 0,0,0,16,16,16);
        ChristmasFurnishings.register("chocolate_shop_chair", Blocks.SPRUCE_PLANKS, p -> new HomeInteriors.Chair(
                p, 10, new double[]{1,0,2,15,10,14}, new double[]{1,10,12,15,15,15}));
        shop("chocolate_shop_heart_box", Mount.SURFACE, false, 1,0,2,15,10,13);
        shop("chocolate_shop_fountain", Mount.SURFACE, false, 1,0,1,15,16,15);
        shop("chocolate_shop_bowl", Mount.SURFACE, false, 1,0,2,15,14,14);
        shop("chocolate_shop_scales", Mount.SURFACE, false, 0,0,5,16,16,11);
        shop("chocolate_shop_tins", Mount.SURFACE, false, 1,0,4,15,13,13);
        shop("chocolate_shop_wafers", Mount.SURFACE, false, 3,0,3,13,15,13);
        shop("chocolate_shop_fondue", Mount.SURFACE, false, 0,0,2,16,13,14);
        shop("chocolate_shop_bars", Mount.SURFACE, false, 1,0,3,15,3,13);
        shop("chocolate_shop_sign", Mount.WALL, false, 6,1,2,10,16,16);
        shop("chocolate_shop_awning", Mount.WALL, false, 0,5,0,16,15,16);
        shop("chocolate_shop_pendant", Mount.BRANCH, true, 3,1,3,13,16,13);
        shop("chocolate_shop_till", Mount.SURFACE, true, 1,0,2,15,15,13);
        shop("bluebell_counter", Mount.SURFACE, false, 0,0,0,16,16,16);
        ChristmasFurnishings.register("bluebell_chair", Blocks.SPRUCE_PLANKS, p -> new HomeInteriors.Chair(
                p, 10, new double[]{1,0,2,15,10,14}, new double[]{1,10,12,15,15,15}));
        shop("bluebell_drummer", Mount.SURFACE, false, 3,0,3,13,16,13);
        shop("bluebell_swan", Mount.SURFACE, false, 0,0,4,16,15,12);
        shop("bluebell_dollhouse", Mount.SURFACE, true, 1,0,3,15,16,13);
        shop("bluebell_globe", Mount.SURFACE, true, 1,0,3,15,16,13);
        shop("bluebell_letters", Mount.SURFACE, false, 1,0,3,15,12,13);
        shop("bluebell_parcels", Mount.SURFACE, false, 1,0,2,15,14,14);
        shop("bluebell_crest", Mount.WALL, true, 3,1,11,13,14,16);
        shop("bluebell_rail", Mount.WALL, false, 0,4,11,16,14,16);
        shop("bluebell_reel", Mount.SURFACE, false, 0,0,2,16,9,12);
        shop("bluebell_awning", Mount.WALL, false, 0,5,0,16,15,16);

        for (String sign : new String[]{"lagoon_board", "citrus_board", "comet_board", "left", "right"})
            shop("ice_race_" + sign, Mount.SURFACE, false, 0,0,5,16,15,11);
        for (String metal : new String[]{"gold", "silver", "bronze"})
            shop("ice_race_" + metal + "_cup", Mount.SURFACE, false, 2,0,4,14,14,12);
        shop("ice_race_flag", Mount.SURFACE, false, 1,0,5,15,16,11);
        shop("ice_race_signal", Mount.SURFACE, true, 1,0,5,15,16,11);
    }

    private static void shop(String name, Mount mount, boolean lamp, double... bounds) {
        ChristmasFurnishings.register(name, Blocks.SPRUCE_PLANKS, p -> {
            if (mount != Mount.SURFACE) p.noCollision();
            return lamp ? new Lamp(p,mount,bounds) : new Piece(p,mount,bounds);
        });
    }

    private static void souvenir(String id, boolean lamp, double... bounds) {
        shop("krampus_" + id, Mount.SURFACE, lamp, bounds);
    }

    private static void lamp(String name, Mount mount, double... bounds) {
        ChristmasFurnishings.register("coquette_" + name, Blocks.GLASS,
                p -> new Lamp(mount == Mount.SURFACE ? p : p.noCollision(), mount, bounds));
    }

    private static void piece(String name, Block material, Mount mount, double... bounds) {
        ChristmasFurnishings.register("coquette_" + name, material,
                p -> new Piece(mount == Mount.SURFACE ? p : p.noCollision(), mount, bounds));
    }

    private static void candle(String name, Block material, SoundType sound, double... bounds) {
        ChristmasFurnishings.register("coquette_" + name, material,
                p -> new Wick(p.sound(sound).lightLevel(CandleCenterpieceBlock::light), bounds));
    }

    static class Piece extends FacingDecorationBlock {
        private final Mount mount;

        Piece(Properties properties, Mount mount, double... bounds) {
            this(properties,mount,new double[][] {bounds});
        }

        Piece(Properties properties, Mount mount, double[][] bounds) {
            super(properties, bounds);
            this.mount = mount;
        }

        private Direction support(BlockState state) {
            return switch (mount) {
                case WALL -> state.getValue(FACING).getOpposite();
                case BRANCH -> Direction.UP;
                case SURFACE -> Direction.DOWN;
            };
        }

        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            Direction toward = support(state);
            BlockPos anchor = pos.relative(toward);
            BlockState backing = level.getBlockState(anchor);
            return backing.is(BlockTags.LEAVES) || backing.isFaceSturdy(level, anchor, toward.getOpposite(), SupportType.CENTER);
        }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var state = super.getStateForPlacement(ctx);
            if (mount == Mount.WALL) {
                Direction clicked = ctx.getClickedFace();
                if (clicked.getAxis().isHorizontal()) {
                    var direct = defaultBlockState().setValue(FACING, clicked);
                    if (direct.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return direct;
                }
                for (Direction dir : ctx.getNearestLookingDirections()) {
                    if (!dir.getAxis().isHorizontal()) continue;
                    var candidate = defaultBlockState().setValue(FACING, dir.getOpposite());
                    if (candidate.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return candidate;
                }
                return null;
            }
            return state != null && state.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? state : null;
        }

        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
            if (side == support(state) && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
            return super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
        }
    }

    private static final class Lamp extends Piece {
        private static final BooleanProperty LIT = BlockStateProperties.LIT;

        Lamp(Properties props, Mount mount, double[] bounds) {
            super(props.sound(SoundType.LANTERN).lightLevel(s -> s.getValue(LIT) ? 12 : 0), mount, bounds);
            registerDefaultState(defaultBlockState().setValue(LIT, true));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.mayBuild() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                if (!level.setBlockAndUpdate(pos, state.cycle(LIT))) return InteractionResult.FAIL;
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .32F, state.getValue(LIT) ? .8F : 1.2F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Wick extends Piece {
        Wick(Properties props, double[] bounds) {
            super(props, Mount.SURFACE, bounds);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(BlockStateProperties.LIT);
        }

        @Override protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (!player.mayBuild()) return InteractionResult.PASS;
            var result = CandleLighting.light(held, state, level, pos, player, hand, BlockStateProperties.LIT);
            return !held.isEmpty() && result == InteractionResult.TRY_WITH_EMPTY_HAND ? InteractionResult.PASS : result;
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.mayBuild() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            return CandleLighting.snuff(state, level, pos, player, BlockStateProperties.LIT);
        }
    }

    private static final class Runner extends Piece {
        static final BooleanProperty FRONT = BooleanProperty.create("front");
        static final BooleanProperty BACK = BooleanProperty.create("back");

        Runner(Properties props) {
            super(props, Mount.SURFACE, 1, 0, 0, 15, .5, 16);
            registerDefaultState(defaultBlockState().setValue(FRONT, false).setValue(BACK, false));
        }

        private BlockState join(BlockState state, BlockState adjacent, Direction facing, Direction toward) {
            boolean joins = adjacent.is(this) && adjacent.getValue(FACING).getAxis() == facing.getAxis();
            return state.setValue(toward == facing ? FRONT : BACK, joins);
        }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockState state = super.getStateForPlacement(ctx);
            if (state == null) return null;
            Direction facing = state.getValue(FACING);
            for (var d : new Direction[]{facing, facing.getOpposite()}) {
                state = join(state, ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d)), facing, d);
            }
            return state;
        }

        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
            Direction facing = state.getValue(FACING);
            if (side.getAxis() == facing.getAxis()) return join(state, neighbor, facing, side);
            return super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FRONT, BACK);
        }
    }

    enum Center implements StringRepresentable {
        EMPTY, TREE, TRUNK;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final class Skirt extends Piece {
        static final EnumProperty<Center> CENTER = EnumProperty.create("center", Center.class);
        private static final VoxelShape TRUNK = Shapes.or(Block.box(0, 0, 0, 16, .5, 16), Block.box(1, 0, 1, 15, 16, 15));
        private static final VoxelShape TREE = Shapes.or(Block.box(0, 0, 0, 16, .5, 16), Block.box(3, .5, 3, 13, 15.5, 13));

        Skirt(Properties props) {
            super(props, Mount.SURFACE, 0, 0, 0, 16, .5, 16);
            registerDefaultState(defaultBlockState().setValue(CENTER, Center.EMPTY));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(CENTER);
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(CENTER)) {
                case TRUNK -> TRUNK;
                case TREE -> TREE;
                case EMPTY -> super.getShape(state, level, pos, context);
            };
        }

        private Block tree() {
            return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("coquette_bottlebrush_tree"));
        }

        @Override protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (held.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
            // The skirt stores an ordinary centerpiece in its block state. Custom stacks keep their item data.
            if (!player.mayBuild() || state.getValue(CENTER) != Center.EMPTY || !held.getComponentsPatch().isEmpty())
                return InteractionResult.PASS;
            Center next;
            if (held.is(Items.SPRUCE_LOG)) next = Center.TRUNK;
            else if (held.is(tree().asItem())) next = Center.TREE;
            else return InteractionResult.PASS;
            if (!level.isClientSide()) {
                var filled = state.setValue(CENTER, next);
                if (!level.isUnobstructed(filled, pos, CollisionContext.empty()) || !level.setBlockAndUpdate(pos, filled))
                    return InteractionResult.FAIL;
                held.consume(1, player);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, .55F, 1.15F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return InteractionResult.SUCCESS;
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            var center = state.getValue(CENTER);
            if (!player.mayBuild() || !player.getMainHandItem().isEmpty() || center == Center.EMPTY) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                if (!level.setBlockAndUpdate(pos, state.setValue(CENTER, Center.EMPTY))) return InteractionResult.FAIL;
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(center == Center.TREE ? tree() : Blocks.SPRUCE_LOG));
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class MusicBox extends Piece {
        private static final int[] NOTES = {0, 4, 7, 11, 9, 4, 7, 0};
        private static final int[] BEATS = {5, 5, 8, 5, 5, 8, 6};
        private static final IntegerProperty NOTE = IntegerProperty.create("note", 0, NOTES.length - 1);

        // Opening phrase of Deck the Halls. Both melodies use the same eight note states.
        private static final int[] CAROL = {7, 5, 4, 2, 0, 2, 4, 0};
        private static final int[] RHYTHM = {9, 3, 6, 6, 6, 6, 6};
        private final boolean carousel;

        MusicBox(Properties props) { this(props, false); }

        MusicBox(Properties props, boolean carousel) {
            super(props, Mount.SURFACE, carousel ? new double[]{1,0,1,15,16,15} : new double[]{2.5,0,3.5,15.5,9,13});
            this.carousel = carousel;
            registerDefaultState(defaultBlockState().setValue(NOTE, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(NOTE);
        }

        private void play(BlockState state, ServerLevel level, BlockPos pos, int index) {
            float pitch = (float) Math.pow(2, (carousel ? CAROL : NOTES)[index] / 12.0);
            level.playSound(null, pos, (carousel ? SoundEvents.NOTE_BLOCK_CHIME : SoundEvents.NOTE_BLOCK_HARP).value(), SoundSource.BLOCKS, .6F, pitch);
            int next = (index + 1) % NOTES.length;
            level.setBlock(pos, state.setValue(NOTE, next), Block.UPDATE_CLIENTS);
            if (next != 0) level.scheduleTick(pos, this, (carousel ? RHYTHM : BEATS)[index]);
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (level instanceof ServerLevel server && state.getValue(NOTE) == 0) play(state, server, pos, 0);
            return InteractionResult.SUCCESS;
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int index = state.getValue(NOTE);
            if (index != 0) play(state, level, pos, index);
        }
    }

    private static final class Chimes extends Piece {
        Chimes(Properties props) { this(props, 4.5, 1.7, 5.8, 11.5, 16, 10.3); }

        Chimes(Properties props, double... bounds) {
            super(props.noCollision().sound(SoundType.LANTERN), Mount.BRANCH, bounds);
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, .55F, 1.18F);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, .28F, 1.77F);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
