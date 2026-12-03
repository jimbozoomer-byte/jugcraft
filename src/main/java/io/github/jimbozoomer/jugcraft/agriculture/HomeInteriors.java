package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.nuclear.MultiFurnitureBlock;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Furniture from the December home references. Share the game's record, cabinet and seat systems. */
public final class HomeInteriors {
    private HomeInteriors() {}

    public static void register() {
        ChristmasFurnishings.register("parlor_gramophone", Blocks.JUKEBOX, Gramophone::new);
        ((FabricBlockEntityType) BlockEntityTypes.JUKEBOX).addValidBlock(block("parlor_gramophone"));
        ChristmasFurnishings.register("woven_fireside_pouf", Blocks.OAK_PLANKS, p -> new Chair(p,7.5,new double[]{.4,0,.4,15.6,7.5,15.6}));
        ChristmasFurnishings.register("brick_firebox", Blocks.BRICKS, p ->
                new ToggleLight(p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0),false,0,0,0,16,5.2,16));
        piece("iron_scroll_screen", Blocks.IRON_BARS, 0,0,11.7,16,16,16);
        piece("oak_countertop", Blocks.OAK_PLANKS, 0,0,0,16,2,16);
        for (String name : new String[]{"cream_base_cabinet", "cream_kitchen_drawers"}) {
            ChristmasFurnishings.register(name, Blocks.OAK_PLANKS, KitchenCabinetBlock::new);
            ((FabricBlockEntityType) JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(block(name));
        }
        ChristmasFurnishings.register("coral_dot_rug", Blocks.CARPET.red(), p -> new WoolCarpetBlock(DyeColor.RED, p));
        solid("grouted_terracotta", Blocks.TERRACOTTA);
        entryway();
        kitchen();
        lounge();
        ChristmasFurnishings.register("brass_reading_sconce", Blocks.OAK_PLANKS,
                p -> new WallDecorationBlock(p.noCollision().lightLevel(s -> 13),15,1,15));
        piece("hall_book_cubby", Blocks.OAK_PLANKS, 0,0,0,16,16,16);
        piece("hall_flower_cubby", Blocks.OAK_PLANKS, 0,0,0,16,16,16);
        piece("gallery_lattice", Blocks.OAK_PLANKS, 0,0,6,16,16,16);
        hang("framed_pinboard", Blocks.OAK_PLANKS,1.5,0,16);
        hang("sunflower_wall_basket", Blocks.OAK_PLANKS,9,0,16);
    }

    private static void lounge() {
        ChristmasFurnishings.register("gingham_settee", Blocks.OAK_PLANKS, Settee::new);
        for (String name : new String[]{"painted_dining_table","striped_runner_table","draped_runner_table","pink_check_side_table"}) {
            piece(name,Blocks.OAK_PLANKS,0,0,0,16,16,16);
        }
        piece("divided_tray",Blocks.TERRACOTTA,2,0,4,14,2,12);
        piece("lemon_saucer",Blocks.TERRACOTTA,4.5,0,4.5,11.5,1.32,11.5);
        for (String name : new String[]{"window_bench","red_window_seat","ochre_window_seat"}) {
            double h = name.equals("window_bench") ? 7.52 : 9.86;
            ChristmasFurnishings.register(name,Blocks.OAK_PLANKS,p -> new Chair(p,h,new double[]{0,0,1.76,16,h,16}));
        }
        textile("gathered_side_curtain",0,.1,13.9,16,16,16);
        textile("gold_window_fringe",0,1.8,14.6,16,16,16);
        textile("red_curtain_pull",6.6,.14,13,9.4,16,14.62);
        piece("floral_plate_ledge",Blocks.OAK_PLANKS,0,0,8,16,8.8,16);
        piece("tea_tin_ledge",Blocks.OAK_PLANKS,0,0,8,16,7.4,16);
        piece("narrow_bookcase",Blocks.DARK_OAK_PLANKS,0,0,1,16,16,16);
        piece("willow_knitting_basket",Blocks.OAK_PLANKS,2,0,2,14,13,14);
        hang("walnut_wall_telephone",Blocks.OAK_PLANKS,9,.2,15.4);
        ChristmasFurnishings.register("parlor_tree",Blocks.OAK_PLANKS,p -> new Upright(p,
                new double[]{2.6,0,2.6,13.4,16,13.4},new double[]{1,0,1,15,14.6,15}));
        ChristmasFurnishings.register("butterfly_vitrine",Blocks.GLASS,p -> new Upright(p.lightLevel(s -> 9),
                new double[]{.5,0,.5,15.5,16,15.5},new double[]{1,0,1,15,15,15}));
        ChristmasFurnishings.register("wood_cased_tv",Blocks.OAK_PLANKS,p -> new ToggleLight(
                p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 7 : 0), true,1,0,.9,15,11.7,13.8));
        piece("floor_speaker",Blocks.OAK_PLANKS,3,0,3.4,13,15.7,12);
        hang("framed_cassettes",Blocks.OAK_PLANKS,1.1,1,15);
        piece("pantry_book_shelf",Blocks.OAK_PLANKS,0,0,6,16,16,16);
        piece("gold_sunflower_vase",Blocks.TERRACOTTA,.5,0,4,15.5,15.9,12);
        piece("wicker_gift_basket",Blocks.OAK_PLANKS,.8,0,.8,15.2,11.3,15.2);
    }

    private static void textile(String name,double... bounds) {
        ChristmasFurnishings.register(name,Blocks.OAK_PLANKS,p -> new FacingDecorationBlock(p.noCollision(),bounds));
    }

    private static void kitchen() {
        ChristmasFurnishings.register("wheel_chandelier", Blocks.OAK_PLANKS,
                p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{-2,1.3,-2,18,16,18}));
        piece("market_kitchen_shelf", Blocks.OAK_PLANKS, 0,0,5,16,10.7,16);
        hang("kitchen_cutlery_board", Blocks.DARK_OAK_PLANKS,2.4,.3,15.7);
        for (String name : new String[]{"berry_preserve_jars","citrus_preserve_jars"}) {
            piece(name, Blocks.GLASS, 3.8,0,5.4,12.1,4.9,10.5);
        }
        piece("crockery_shelf", Blocks.OAK_PLANKS, 0,0,4,16,16,16);
        piece("blue_rim_plates", Blocks.TERRACOTTA, 3.6,0,3.6,12.4,3.1,12.4);
        ChristmasFurnishings.register("tasseled_swag", Blocks.OAK_PLANKS,
                p -> new FacingDecorationBlock(p.noCollision(),new double[]{0,6.5,13.4,16,16,16}));
        pantry("paneled_larder",Blocks.DARK_OAK_PLANKS);
        pantry("red_enamel_fridge",Blocks.IRON_BLOCK);
        ChristmasFurnishings.register("glazed_counter_cabinet", Blocks.OAK_PLANKS, KitchenCabinetBlock::new);
        ChristmasFurnishings.register("open_wicker_hamper", Blocks.OAK_PLANKS, Hamper::new);
        for (String name : new String[]{"glazed_counter_cabinet","open_wicker_hamper"}) {
            ((FabricBlockEntityType) JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(block(name));
        }
        piece("slotted_dish_rack", Blocks.OAK_PLANKS, .8,0,3.6,15.2,9.4,12.4);
        ChristmasFurnishings.register("plaid_counter_cloth", Blocks.OAK_PLANKS,
                p -> new FacingDecorationBlock(p.noCollision(),new double[]{0,0,0,16,.3,16}));
        piece("slatted_carrot_crate", Blocks.OAK_PLANKS, .8,0,1.7,15.2,8.5,14.3);
        ChristmasFurnishings.register("arched_stained_glass", Blocks.GLASS, p -> new Upright(p,
                new double[]{0,0,7.37,16,16,16}, new double[]{0,0,8.33,16,16,16}));
        piece("floating_oak_shelf", Blocks.OAK_PLANKS, 0,14,5,16,16,16);
    }

    private static void pantry(String name, Block material) {
        ChristmasFurnishings.register(name,material,Pantry::new);
        ((FabricBlockEntityType) JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(block(name));
    }

    private static void entryway() {
        ChristmasFurnishings.register("basket_ribbon_fir", Blocks.SPRUCE_PLANKS, p -> new Upright(p,
                new double[]{0,0,0,16,16,16}, new double[]{0,0,0,16,16,16}, new double[]{3,0,3,13,16,13}));
        for (String name : new String[]{"divided_light_door","paneled_entry_door","ivory_filigree_door","brass_lever_door"}) {
            ChristmasFurnishings.register(name, Blocks.OAK_DOOR, p -> new DoorBlock(BlockSetType.OAK,p));
        }
        solid("herringbone_parquet", Blocks.OAK_PLANKS);
        for (String name : new String[]{"cream_wall_panel","cream_door_casing","carved_mantel"}) {
            piece(name, Blocks.OAK_PLANKS, 0,0,0,16,16,16);
        }
        ChristmasFurnishings.register("gingham_valance", Blocks.OAK_PLANKS,
                p -> new FacingDecorationBlock(p.noCollision(),new double[]{0,5.4,13.3,16,16,16}));
        hang("woven_diamond_hanging", Blocks.OAK_PLANKS, 1.2,.6,16);
        hang("gilt_hall_clock", Blocks.OAK_PLANKS, 3,.5,15.5);
        piece("white_iron_radiator", Blocks.IRON_BLOCK, 0,0,11.5,16,14.7,16);
        piece("mantel_houses", Blocks.OAK_PLANKS, .6,0,5.7,15.4,7.75,10.3);
        piece("mantel_tower", Blocks.DARK_OAK_PLANKS, 5,0,5,11,15.2,11);
        piece("trailing_jade_vase", Blocks.TERRACOTTA, 4,0,4,12,13,12);
        piece("potted_topiary", Blocks.OAK_PLANKS, 4,0,4,12,15.7,12);
        piece("potted_hall_shrub", Blocks.OAK_PLANKS, 2.5,0,2.5,13.5,16,13.5);
    }

    private static void hang(String name, Block material, double depth, double lo, double hi) {
        ChristmasFurnishings.register(name,material,p -> new WallDecorationBlock(p.noCollision(),depth,lo,hi));
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
    }

    private static void piece(String name, Block material, double... bounds) {
        ChristmasFurnishings.register(name, material, p -> new FacingDecorationBlock(p, bounds));
    }

    private static void solid(String name, Block material) {
        ChristmasFurnishings.register(name, material, Block::new);
    }

    /** One inventory item and one drop for the entire vertical piece, even when broken at the top. */
    private static class Upright extends MultiFurnitureBlock {
        private final Map<Direction,VoxelShape[]> shapes = new EnumMap<>(Direction.class);

        Upright(Properties p, double[]... bounds) {
            super(p,1,bounds.length,true);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                var cells = new VoxelShape[bounds.length];
                for (int i=0; i<cells.length; i++) cells[i] = LongDecorationBlock.shape(new double[][]{bounds[i]},d);
                shapes.put(d,cells);
            }
        }

        @Override
        public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var level = ctx.getLevel();
            var base = ctx.getClickedPos();
            if (!level.getBlockState(base.below()).isFaceSturdy(level,base.below(),Direction.UP)) return null;
            for (int i=0; i<rows; i++) {
                var pos = base.above(i);
                if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.getFluidState(pos).isEmpty()
                        || ctx.getPlayer()!=null && !ctx.getPlayer().mayUseItemAt(pos,Direction.UP,ctx.getItemInHand())) return null;
            }
            var state = super.getStateForPlacement(ctx);
            return state==null ? null : state.setValue(FACING,ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes.get(state.getValue(FACING))[state.getValue(partProperty())];
        }
    }

    private static final class Hamper extends KitchenCabinetBlock {
        private static final Map<Direction,VoxelShape> SHAPES = new EnumMap<>(Direction.class);
        static {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                SHAPES.put(d,LongDecorationBlock.shape(new double[][]{{2.3,0,2.4,13.7,10,13.6},
                        {2.6,10,12.3,13.4,16,15.6}},d));
            }
        }
        Hamper(Properties p) { super(p); }
        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPES.get(state.getValue(FACING));
        }
    }

    /** Both doors open the same cabinet. Only the base owns an inventory, including when the top is broken. */
    private static final class Pantry extends Upright implements EntityBlock {
        Pantry(Properties p) {
            super(p,new double[]{0,0,0,16,16,16},new double[]{0,0,0,16,16,16});
            registerDefaultState(defaultBlockState().setValue(KitchenCabinetBlock.OPEN,false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(KitchenCabinetBlock.OPEN);
        }

        @Override
        public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(partProperty())==0 ? new KitchenCabinetBlockEntity(pos,state) : null;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            var base = pos.below(state.getValue(partProperty()));
            if (!level.isClientSide() && level.getBlockEntity(base) instanceof KitchenCabinetBlockEntity cabinet) {
                player.openMenu(cabinet);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (level.getBlockEntity(pos) instanceof KitchenCabinetBlockEntity cabinet) cabinet.recheckOpen();
        }
    }

    private static final class Gramophone extends JukeboxBlock {
        private static final Map<Direction,VoxelShape> SHAPES = new EnumMap<>(Direction.class);
        static {
            double[][] parts = {{.6,0,1.6,15.4,4,15.4},{7,4,11,14,9,14},
                    {5,6,7,11,12,12},{1.4,5,1,14.6,17.75,8}};
            for (Direction d : Direction.Plane.HORIZONTAL) SHAPES.put(d, LongDecorationBlock.shape(parts,d));
        }

        // Vanilla's item insertion helper checks the exact vanilla block ID. Hand the disc
        // to the same song player here so ticking, ejection, saves and comparators stay vanilla.
        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (state.getValue(HAS_RECORD) || !stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity box) || !box.getTheItem().isEmpty()) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                box.setTheItem(stack.consumeAndReturn(1, player));
                player.awardStat(Stats.PLAY_RECORD);
            }
            return InteractionResult.SUCCESS;
        }

        Gramophone(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(HorizontalDirectionalBlock.FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPES.get(state.getValue(HorizontalDirectionalBlock.FACING));
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(HorizontalDirectionalBlock.FACING, rotation.rotate(state.getValue(HorizontalDirectionalBlock.FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(HorizontalDirectionalBlock.FACING)));
        }
    }

    private static InteractionResult sit(BlockState state, Level level, BlockPos pos, Player player) {
        if (player.isSecondaryUseActive() || !level.getBlockState(pos.above()).getCollisionShape(level,pos.above()).isEmpty()) {
            return InteractionResult.PASS;
        }
        return level instanceof ServerLevel server && !Seat.sit(server,pos,state,player)
                ? InteractionResult.PASS : InteractionResult.SUCCESS;
    }

    private static final class Chair extends FacingDecorationBlock implements Seat.Sittable {
        private final double height;

        Chair(Properties p, double height, double[] box) {
            super(p,box);
            this.height = height/16;
        }

        @Override
        public double seatHeight(BlockState state) { return height; }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return sit(state,level,pos,player);
        }
    }

    private static final class Settee extends MultiFurnitureBlock implements Seat.Sittable {
        private final Map<Direction,VoxelShape[]> shapes = new EnumMap<>(Direction.class);

        Settee(Properties p) {
            super(p,2,1,false);
            // The two cells run left to right along the placement direction.
            // Turn the cushions toward the player, with an arm at each outside end.
            for (Direction d : Direction.Plane.HORIZONTAL) {
                var cells = new VoxelShape[2];
                for (int i=0; i<2; i++) {
                    int x = i==0 ? 13 : 0;
                    cells[i] = LongDecorationBlock.shape(new double[][]{
                            {0,0,1,16,7.23,15.4},{0,7.23,11.16,16,14.13,15.4},{x,7.23,1,x+3,10.6,11.16}
                    },d.getOpposite());
                }
                shapes.put(d,cells);
            }
        }

        @Override
        public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var level = ctx.getLevel();
            for (int i=0; i<2; i++) {
                var pos = ctx.getClickedPos().offset(offset(ctx.getHorizontalDirection(),i));
                if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.getFluidState(pos).isEmpty()
                        || !level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                        || ctx.getPlayer()!=null && !ctx.getPlayer().mayUseItemAt(pos,Direction.UP,ctx.getItemInHand())) return null;
            }
            return super.getStateForPlacement(ctx);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes.get(state.getValue(FACING))[state.getValue(partProperty())];
        }

        @Override
        public double seatHeight(BlockState state) { return 7.23/16; }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return sit(state,level,pos,player);
        }
    }

    private static final class ToggleLight extends FacingDecorationBlock {
        private final boolean electric;

        ToggleLight(Properties p, boolean electric, double... bounds) {
            super(p,bounds);
            this.electric = electric;
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(BlockStateProperties.LIT);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.mayBuild()) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                level.setBlock(pos, state.cycle(BlockStateProperties.LIT), Block.UPDATE_ALL);
                level.playSound(null, pos, electric ? SoundEvents.LEVER_CLICK : state.getValue(BlockStateProperties.LIT)
                        ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, .45F, 1.1F);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
