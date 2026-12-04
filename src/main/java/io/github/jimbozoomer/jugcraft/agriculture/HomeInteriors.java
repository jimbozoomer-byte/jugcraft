package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.academy.AcademySecrets;
import io.github.jimbozoomer.jugcraft.academy.AcademyNight;
import io.github.jimbozoomer.jugcraft.academy.AcademyWind;
import io.github.jimbozoomer.jugcraft.nuclear.MultiFurnitureBlock;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import java.util.ArrayList;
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
        loft();
        office();
        ChristmasFurnishings.register("brass_reading_sconce", Blocks.OAK_PLANKS,
                p -> new WallDecorationBlock(p.noCollision().lightLevel(s -> 13),15,1,15));
        piece("hall_book_cubby", Blocks.OAK_PLANKS, 0,0,0,16,16,16);
        piece("hall_flower_cubby", Blocks.OAK_PLANKS, 0,0,0,16,16,16);
        piece("gallery_lattice", Blocks.OAK_PLANKS, 0,0,6,16,16,16);
        hang("framed_pinboard", Blocks.OAK_PLANKS,1.5,0,16);
        hang("sunflower_wall_basket", Blocks.OAK_PLANKS,9,0,16);
    }

    private static void office() {
        ChristmasFurnishings.register("oak_computer_desk",Blocks.OAK_PLANKS,p -> new FacingDecorationBlock(p,
                new double[][]{{0,14.4,0,16,16,16},{0,12.7,14.3,16,14.4,15.8},
                        {.84,0,.84,2.14,14.4,2.14},{.84,0,12.7,2.14,14.4,14},
                        {13.86,0,.84,15.16,14.4,2.14},{13.86,0,12.7,15.16,14.4,14}}));
        for (String name : new String[]{"desktop_keyboard_station","desktop_mouse_station"}) {
            switched(name,6,0,0,1,16,13.8,14.2);
        }
        piece("monitor_input_mat",Blocks.OAK_PLANKS,.57,0,1,15.43,1.35,8.8);
        ChristmasFurnishings.register("padded_recliner",Blocks.OAK_PLANKS,p -> new Chair(p,7.86,
                new double[]{1,0,2,15,7.86,14.2},new double[]{2.5,7.86,11.6,13.5,12,15.6},
                new double[]{2.5,12,13,13.5,17.5,17.4}));
        piece("twin_bell_clock",Blocks.TERRACOTTA,4.3,0,6.5,11.7,8.7,9.5);
        piece("slatted_book_cubby",Blocks.OAK_PLANKS,0,0,6,16,11.11,16);
        pantry("oak_file_drawers",Blocks.OAK_PLANKS);
        pantry("ebony_file_drawers",Blocks.DARK_OAK_PLANKS);
        cabinet("cream_office_drawers",Blocks.BIRCH_PLANKS);
        college();
        piece("desk_globe",Blocks.TERRACOTTA,3.9,0,3.9,12.1,10.54,12.1);
        piece("office_sprout",Blocks.OAK_PLANKS,4,0,5,12,12.5,11);
        ChristmasFurnishings.register("walnut_coat_tree",Blocks.DARK_OAK_PLANKS,p -> new Upright(p,
                new double[]{3.4,0,3.4,12.6,16,12.6},new double[]{4,0,4,12,13.65,12}));
        piece("pink_skateboard",Blocks.OAK_PLANKS,5.1,0,5,10.9,15.1,10.3);
        piece("grille_amplifier",Blocks.OAK_PLANKS,1,0,1.5,15,13.52,14);
        ChristmasFurnishings.register("striped_floor_case",Blocks.OAK_PLANKS,p -> new ShapedCabinet(p,
                new double[]{.71,0,1.93,15.29,7.31,14.07}));
        ((FabricBlockEntityType) JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(block("striped_floor_case"));
        piece("colorful_floor_books",Blocks.OAK_PLANKS,2,0,2.7,13,7.32,11.8);
        piece("moss_stripe_runner",Blocks.CARPET.green(),0,0,0,16,.55,16);
        hang("botanical_wall_scroll",Blocks.OAK_PLANKS,.83,.33,15.67);
        ChristmasFurnishings.register("open_oak_treads",Blocks.OAK_PLANKS,p -> new FacingDecorationBlock(p,
                new double[][]{{0,6.07,0,16,8,8},{0,14.07,8,16,16,16},{0,0,0,1.36,6.07,8},
                        {0,0,8,1.36,14.07,16}}));
    }

    private static void loft() {
        pantry("birch_wardrobe",Blocks.BIRCH_PLANKS);
        pantry("birch_drawer_bookcase",Blocks.BIRCH_PLANKS);
        ChristmasFurnishings.register("lemon_guitar",Blocks.OAK_PLANKS,p -> new Upright(p,
                new double[]{3.5,0,6.4,12.5,16,11},new double[]{6.5,0,7,9,10.6,8.7}));
        piece("wooden_toy_engine",Blocks.OAK_PLANKS,.9,0,4.5,15.1,8,11.5);
        piece("mint_shelf_doll",Blocks.TERRACOTTA,5,0,5,11,9.4,11);
        piece("potted_split_leaf",Blocks.OAK_PLANKS,2,0,3,14,15.6,13);
        piece("birch_display_shelf",Blocks.BIRCH_PLANKS,0,0,3,16,16,16);
        cabinet("birch_writing_desk",Blocks.BIRCH_PLANKS);
        ChristmasFurnishings.register("birch_desk_extension",Blocks.BIRCH_PLANKS,p -> new FacingDecorationBlock(p,
                new double[][]{{0,13,0,16,16,16},{.5,0,1,1.85,13,2.4},{.5,0,13,1.85,13,14.5}}));
        ChristmasFurnishings.register("steel_school_chair",Blocks.IRON_BLOCK,p -> new Chair(p,8.27,
                new double[]{2,0,2,14,8.27,13},new double[]{2,8.27,12.1,14,15.82,13.84}));
        switched("open_laptop",5,1.8,0,3.1,14.2,9.3,14.5);
        switched("white_study_lamp",13,4.7,0,4.7,11.3,11.8,11.3);
        piece("blue_desk_clock",Blocks.TERRACOTTA,4.8,0,6.5,11.2,7.2,9.3);
        piece("hardback_stack",Blocks.OAK_PLANKS,3,0,4.4,12.8,5.3,11.9);
        ChristmasFurnishings.register("oatmeal_round_rug",Blocks.CARPET.white(),RoundRug::new);
        ChristmasFurnishings.register("teal_quilt_bed",Blocks.BED.cyan(),p -> new BedBlock(DyeColor.CYAN,p));
        piece("white_loft_rail",Blocks.IRON_BARS,0,0,7,16,16,9);
        var slope = new double[8][];
        for (int i=0;i<8;i++) slope[i] = new double[]{5.5,i*2,i*2-3,10.5,i*2+5,i*2+2};
        ChristmasFurnishings.register("sloping_oak_rafter",Blocks.DARK_OAK_PLANKS,p -> new FacingDecorationBlock(p,slope));
        piece("honey_timber_plaster",Blocks.OAK_PLANKS,0,0,0,16,16,16);
        piece("attic_casement",Blocks.GLASS,0,0,6,16,16,9);
    }

    static void cabinet(String name, Block material) {
        ChristmasFurnishings.register(name,material,KitchenCabinetBlock::new);
        ((FabricBlockEntityType) JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(block(name));
    }

    static void marketDisplay(String name, Block material, MarketDisplay.Style style) {
        ChristmasFurnishings.register(name,material,p -> new MarketDisplay(p.dynamicShape(),style));
        ((FabricBlockEntityType) JugcraftAgriculture.FOOD_DISPLAY_ENTITY).addValidBlock(block(name));
    }

    private static void switched(String name,int light,double... bounds) {
        ChristmasFurnishings.register(name,Blocks.OAK_PLANKS,p -> new ToggleLight(
                p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? light : 0),true,bounds));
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
        switched("wood_cased_tv",7,1,0,.9,15,11.7,13.8);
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
        ChristmasFurnishings.register("open_wicker_hamper", Blocks.OAK_PLANKS, p -> new ShapedCabinet(p,
                new double[]{2.3,0,2.4,13.7,10,13.6},new double[]{2.6,10,12.3,13.4,16,15.6}));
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

    private static void college() {
        MiddenFurnishings.register();
        PracticalFurnishings.register();
        StableFurnishings.register();
        OrielFurnishings.register();
        DomeFurnishings.register();
        MarketFurnishings.register();
        WorksFurnishings.register();
        VesperFurnishings.register();
        KettleFurnishings.register();
        io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters.register();
        Block oak=Blocks.DARK_OAK_PLANKS;
        for (String name:new String[]{"college_balustrade","college_ivory_rail"})
            ChristmasFurnishings.register(name,Blocks.IRON_BARS,net.minecraft.world.level.block.FenceBlock::new);
        ChristmasFurnishings.register("college_post_light",Blocks.LANTERN,p ->
                new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3.5,0,3.5,12.5,13.6,12.5}));
        for (String mark:new String[]{"breath","feather","bell"})
            ChristmasFurnishings.register("college_wind_"+mark,Blocks.STONE_BRICKS,p -> new AcademyWind.Beacon(p,mark));
        ChristmasFurnishings.register("college_augur_font",Blocks.STONE,p -> new AcademyWind.Beacon(p,"font"));
        ChristmasFurnishings.register("college_wind_folio",oak,p -> new AcademyWind.Reading(p,false));
        ChristmasFurnishings.register("college_ice_pipes",Blocks.IRON_BLOCK,p -> new AcademyWind.Reading(p,true));
        ChristmasFurnishings.register("college_wind_vane",Blocks.IRON_BLOCK,p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,15,13}));
        ChristmasFurnishings.register("college_drift_light",Blocks.IRON_BLOCK,p -> new FacingDecorationBlock(p.lightLevel(s -> 14),new double[]{3,0,3,13,15,13}));
        ChristmasFurnishings.register("college_choir_prism",Blocks.STONE,p -> new FacingDecorationBlock(p,new double[]{3,0,3,13,16,13}));
        ChristmasFurnishings.register("college_still_pool",Blocks.STONE,p -> new FacingDecorationBlock(p,new double[]{0,0,0,16,2.2,16}));
        ChristmasFurnishings.register("college_shell",oak,p -> new FacingDecorationBlock(p,new double[]{2,0,3,14,13,13}));
        ChristmasFurnishings.register("college_votives",Blocks.IRON_BLOCK,p -> new FacingDecorationBlock(p.lightLevel(s -> 11),new double[]{2,0,2,14,11,14}));
        ChristmasFurnishings.register("college_memory_loom",oak,p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,15,13}));
        for (String sign:AcademyNight.SIGNS) {
            ChristmasFurnishings.register("college_inlay_"+sign,Blocks.STONE_BRICKS,p -> new AcademyNight.Inlay(p,sign));
            ChristmasFurnishings.register("college_glass_"+sign,Blocks.STONE_BRICKS,p -> new AcademyNight.NightLight(p,"sign_"+sign));
        }
        ChristmasFurnishings.register("college_star_flower",Blocks.BRICKS,p -> new AcademyNight.NightLight(p,"flowers"));
        ChristmasFurnishings.register("college_garden_sight",Blocks.IRON_BLOCK,p -> new AcademyNight.Dial(p,true));
        ChristmasFurnishings.register("college_sky_plate",Blocks.IRON_BLOCK,p -> new AcademyNight.Dial(p,false));
        ChristmasFurnishings.register("college_sky_ledger",oak,p -> new AcademySecrets.Story(p,new double[]{1,0,2,15,2,14},"almanac"));
        ChristmasFurnishings.register("college_moon_mister",Blocks.IRON_BLOCK,p -> new FacingDecorationBlock(p,new double[]{1,0,4,15,12,12}));
        ChristmasFurnishings.register("college_seed_chest",oak,p -> new FacingDecorationBlock(p,new double[]{1.5,0,3.5,14.5,9,12.5}));
        ChristmasFurnishings.register("college_meteor",Blocks.STONE,p -> new FacingDecorationBlock(p,new double[]{2,0,2,14,10,14}));
        ChristmasFurnishings.register("college_zenith",Blocks.IRON_BLOCK,p -> new FacingDecorationBlock(p,new double[]{1,0,3,15,15,13}));
        ChristmasFurnishings.register("college_night_mobile",Blocks.IRON_BLOCK,p -> new FacingDecorationBlock(p.noCollision(),new double[]{0,1,6,16,16,10}));
        ChristmasFurnishings.register("college_draught",oak,AcademySecrets.DraughtCandle::new);
        ChristmasFurnishings.register("college_score",oak,AcademySecrets.Score::new);
        for (String half:new String[]{"sky","hem"})
            ChristmasFurnishings.register("college_curtain_"+half,Blocks.WOOL.purple(),
                    p -> new AcademySecrets.Story(p.noCollision(),new double[]{0,0,13.6,16,16,16},"curtain"));
        ChristmasFurnishings.register("college_diary",oak,
                p -> new AcademySecrets.Story(p,new double[]{3,0,.5,13,2.2,15},"diary"));
        ChristmasFurnishings.register("college_vacant",oak,
                p -> new AcademySecrets.Story(p,new double[]{0,0,.5,16,15,15.5},"desk"));
        ChristmasFurnishings.register("college_notes",oak,
                p -> new AcademySecrets.Story(p,new double[]{1,0,2,15,2.5,14},"lab"));
        for (String key:new String[]{"moth","sewing","spectacles","satchel","prism","samples","glassworks"}) {
            double[] box=switch(key) {
                case "moth" -> new double[]{1,0,5,15,13.2,11};
                case "sewing","samples" -> new double[]{1,0,3,15,8,13};
                case "spectacles" -> new double[]{1,0,4.5,15,3.2,13.5};
                case "satchel" -> new double[]{1.5,0,2,14.5,12,12.5};
                case "prism" -> new double[]{2,0,2,14,12.2,14};
                case "glassworks" -> new double[]{1,0,3,15,11,13};
                default -> throw new IllegalStateException(key);
            };
            ChristmasFurnishings.register("college_"+key,key.equals("prism")?Blocks.STONE:oak,
                    p -> new FacingDecorationBlock(p,box));
        }
        for (String finger : new String[]{"thumb","little","finger","knuckle"})
            ChristmasFurnishings.register("college_relic_"+finger,Blocks.DIORITE,
                    p -> new FacingDecorationBlock(p,new double[]{finger.equals("thumb")?0:2,0,2,14,finger.equals("finger") || finger.equals("knuckle")?16:10,14}));
        for (String page : new String[]{"flight","vespers","lock","winter"})
            ChristmasFurnishings.register("college_folio_"+page,oak,p -> new AcademySecrets.Book(p,page));
        for (String symbol : new String[]{"bell","key","wing","seed","wave","sun","leaf","moon","tide","pine","ember","snow"})
            ChristmasFurnishings.register("college_seal_"+symbol,AcademySecrets.chime(symbol)?oak:Blocks.STONE_BRICKS,p -> new AcademySecrets.Seal(
                    p.lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?12:0),symbol));
        ChristmasFurnishings.register("college_sliding_stack",oak,AcademySecrets.Shelf::new);
        for (var teacher:io.github.jimbozoomer.jugcraft.academy.AcademyFaculty.ALL) {
            double[] bounds=switch (teacher) {
                case STUDENT -> new double[]{.5,0,1.5,15.5,9,14.5};
                case VERDANCE -> new double[]{1,0,2,15,15.5,14};
                case KITCHEN -> new double[]{1,0,3,15,11,13};
                case ARCHIVE -> new double[]{1,0,2,15,8,14};
                case TEMPEST -> new double[]{.5,0,1,15.5,13,15};
                case MAGISTER -> new double[]{2,0,2,14,15,14};
            };
            ChristmasFurnishings.register(teacher.marker,oak,p -> new FacingDecorationBlock(p,bounds) {
                @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                                      Player player, BlockHitResult hit) {
                    if (player instanceof net.minecraft.server.level.ServerPlayer visitor) teacher.prompt(visitor,pos);
                    return InteractionResult.SUCCESS;
                }
            });
        }
        cabinet("college_pantry",oak);
        cabinet("college_towel_locker",oak);
        ChristmasFurnishings.register("college_bath_stool",oak,p -> new Chair(p,8,
                new double[]{.5,0,1.4,15.5,8,14.6}));
        for (String k:new String[]{"hearth_light","spa_lamp"})
            ChristmasFurnishings.register("college_"+k,Blocks.IRON_BLOCK,p -> new ToggleLight(
                    p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0),true,4,0,4,12,13,12));
        piece("college_butcher_table",oak,0,0,0,16,16,16);
        piece("college_plate_rack",oak,1,0,3,15,10,13);
        piece("college_baking_board",oak,.5,0,2.5,15.5,2.7,13.5);
        piece("college_pepper_mill",oak,4,0,3.4,13.6,13.5,12);
        piece("college_pan_stand",Blocks.IRON_BLOCK,1.7,0,3.7,14.7,4.3,12.3);
        piece("college_preserves",oak,1,0,4.5,15,7.4,11.5);
        piece("college_flour_bin",Blocks.IRON_BLOCK,3.8,0,4.2,12.2,10.3,11.8);
        piece("college_herb_rail",oak,.8,0,4.5,15.2,12,11.5);
        piece("college_stockpot",Blocks.IRON_BLOCK,1,0,2.8,15,8.6,13.2);
        piece("college_bread_basket",oak,2.5,0,2.5,13.5,6,13.5);
        piece("college_towels",oak,3,0,3.3,13,9.3,12.5);
        piece("college_towel_horse",oak,.7,0,4,15.3,14.5,12);
        piece("college_bath_pail",oak,3.2,0,4,14.6,7.5,12);
        piece("college_soap_dish",oak,4,0,5.5,12,2.5,10.5);
        piece("college_dressing_glass",oak,2,0,5,14,15.6,11);
        piece("college_scent_tray",oak,2,0,4,14,7.8,12);
        piece("college_reed_screen",oak,0,0,7.2,16,16,8.8);
        piece("college_foot_basin",Blocks.IRON_BLOCK,2,0,2,14,3.4,14);
        piece("college_bath_salts",oak,1,0,4.5,15,7.9,11.5);
        cabinet("college_map_drawers",oak);
        switched("college_moon_lamp",12,2,0,3,14,14,13);
        ChristmasFurnishings.register("college_candelabrum",Blocks.IRON_BLOCK,p -> new ToggleLight(
                p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0),true,1.5,0,3,14.5,15.5,13));
        piece("college_armillary",Blocks.IRON_BLOCK,1.8,0,3,14.2,15.6,13);
        piece("college_atlas_globe",oak,1.8,0,3,14.2,15.6,13);
        piece("college_star_chart",oak,1,0,2,15,1.8,14);
        piece("college_sandglass",oak,3.5,0,3.5,12.5,13,12.5);
        piece("college_transit",Blocks.IRON_BLOCK,3.4,0,1,12.6,14,14);
        piece("college_folio_stack",oak,2,0,4,14,4.4,12);
        piece("college_book_trolley",oak,.5,0,3.5,15.5,14,12.5);
        piece("college_catalogue",oak,1,0,3,15,1.6,13);
        piece("college_binding_press",oak,1,0,3,15,13.7,13);
        piece("college_wax_seals",oak,2.5,0,4,13.5,5,12);
        piece("college_lecture_slate",oak,.5,0,5,15.5,14,11);
        piece("college_chalk_tray",oak,2.5,0,6,13.5,2,10);
        piece("college_scholar_bust",Blocks.CALCITE,3,0,3,13,14,13);
        piece("college_tea_service",oak,.5,0,3,15.5,6,13);
        piece("college_pressed_fern",oak,.5,0,5,15.5,14,11);
        piece("college_cloche",oak,3,0,3,13,11.5,13);
        piece("college_violet_urn",oak,3,0,3,13,15,13);
        piece("college_writing_desk",oak,0,0,0,16,16,16);
        ChristmasFurnishings.register("college_reading_chair",oak,p -> new Chair(p,8,
                new double[]{1,0,1.5,15,8,14.5},new double[]{1,8,11.5,15,16,15}));
        switched("college_reading_lamp",13,3,0,4,13,12.5,12);
        switched("college_rune_lamp",11,3,0,3,13,15,13);
        ChristmasFurnishings.register("college_brazier",Blocks.STONE_BRICKS,p -> new ToggleLight(
                p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0),true,1,0,1,15,11,15));
        for (String k:new String[]{"archive_drawers","herb_drawers","dorm_trunk"}) cabinet("college_"+k,oak);
        piece("college_quill_set",oak,2,0,2,14,13,14);
        piece("college_illuminated_book",oak,1.5,0,1,14.5,1.5,13);
        piece("college_scroll_rack",oak,1,0,1,15,10.5,14);
        piece("college_book_cradle",oak,1,0,2,15,8,14);
        piece("college_specimen_case",oak,1.5,0,2.5,14.5,12.5,13.5);
        piece("college_field_lens",oak,2,0,2.5,14,7,13.5);
        piece("college_herb_press",oak,1,0,1,15,5.5,13);
        piece("college_cuttings",oak,1,0,4,15,14.5,12);
        piece("college_balance",Blocks.GOLD_BLOCK,.4,0,4,15.6,15,12);
        piece("college_mortar",Blocks.CALCITE,3,0,3,13,12.5,13);
        piece("college_vials",oak,1,0,5,15,10,11);
        piece("college_folded_robes",oak,2,0,3,14,6.6,13);
        piece("college_slippers",oak,3,0,3.5,13,3.6,12.5);
        piece("college_washstand",oak,0,0,0,16,16,16);
        piece("college_porridge",oak,.5,0,2.5,15.5,4.8,13.5);
        piece("college_chess_study",oak,1.5,0,1.5,14.5,5,14.5);
    }

    private static void piece(String name, Block material, double... bounds) {
        ChristmasFurnishings.register(name, material, p -> new FacingDecorationBlock(p, bounds));
    }

    private static void solid(String name, Block material) {
        ChristmasFurnishings.register(name, material, Block::new);
    }

    /** Match the placement preview to the actual floor, clearance and orientation checks. */
    private static class FloorPiece extends MultiFurnitureBlock {
        private final int count;
        private final boolean upright;

        FloorPiece(Properties p,int width,int depth,boolean upright) {
            super(p,width,depth,upright);
            this.count = width*depth;
            this.upright = upright;
        }

        private Direction facing(BlockPlaceContext ctx) {
            return upright ? ctx.getHorizontalDirection().getOpposite() : ctx.getHorizontalDirection();
        }

        private boolean clear(BlockPlaceContext ctx,BlockPos pos,int index) {
            var level = ctx.getLevel();
            return !level.isOutsideBuildHeight(pos) && level.getWorldBorder().isWithinBounds(pos)
                    && (upright && index>0 || level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP))
                    && level.getFluidState(pos).isEmpty()
                    && (ctx.getPlayer()==null || ctx.getPlayer().mayUseItemAt(pos,Direction.UP,ctx.getItemInHand()))
                    && (index==origin() ? ctx.canPlace() : level.getBlockState(pos).canBeReplaced(ctx));
        }

        @Override
        public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Direction d = facing(ctx);
            for (int i=0;i<count;i++) {
                if (!clear(ctx,ctx.getClickedPos().offset(offset(d,i)),i)) return null;
            }
            return defaultBlockState().setValue(FACING,d);
        }

        @Override
        public StructureGhost ghost(BlockPlaceContext ctx) {
            Direction d = facing(ctx);
            var state = defaultBlockState().setValue(FACING,d);
            var cells = new ArrayList<StructureGhost.Cell>();
            var blocked = new ArrayList<BlockPos>();
            for (int i=0;i<count;i++) {
                var pos = ctx.getClickedPos().offset(offset(d,i));
                cells.add(new StructureGhost.Cell(pos,state.setValue(partProperty(),i)));
                if (!clear(ctx,pos,i)) blocked.add(pos);
            }
            return new StructureGhost(cells,blocked);
        }
    }

    /** One inventory item and one drop for the entire vertical piece, even when broken at the top. */
    private static class Upright extends FloorPiece {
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
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes.get(state.getValue(FACING))[state.getValue(partProperty())];
        }
    }

    private static final class ShapedCabinet extends KitchenCabinetBlock {
        private final Map<Direction,VoxelShape> shapes = new EnumMap<>(Direction.class);

        ShapedCabinet(Properties p,double[]... boxes) {
            super(p);
            for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d,LongDecorationBlock.shape(boxes,d));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes.get(state.getValue(FACING));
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

    static final class Chair extends FacingDecorationBlock implements Seat.Sittable {
        private final double height;

        Chair(Properties p, double height, double[]... boxes) {
            super(p,boxes);
            this.height = height/16;
        }

        @Override
        public double seatHeight(BlockState state) { return height; }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return sit(state,level,pos,player);
        }
    }

    private static final class RoundRug extends FloorPiece {
        private final Map<Direction,VoxelShape[]> shapes = new EnumMap<>(Direction.class);

        RoundRug(Properties p) {
            super(p,2,2,false);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                var cells = new VoxelShape[4];
                for (int i=0;i<4;i++) {
                    var strips = new double[16][];
                    for (int z=0;z<16;z++) {
                        double dz = z+(i/2)*16-15.5;
                        double span = Math.round(Math.sqrt(256-dz*dz));
                        strips[z] = new double[]{i%2==0 ? 16-span : 0,0,z,i%2==0 ? 16 : span,.55,z+1};
                    }
                    cells[i] = LongDecorationBlock.shape(strips,d);
                }
                shapes.put(d,cells);
            }
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes.get(state.getValue(FACING))[state.getValue(partProperty())];
        }
    }

    private static final class Settee extends FloorPiece implements Seat.Sittable {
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
