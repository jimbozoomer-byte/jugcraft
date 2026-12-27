package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.LeafGarlandBlock;
import io.github.jimbozoomer.jugcraft.agriculture.Seat;
import io.github.jimbozoomer.jugcraft.agriculture.StarlightParcelFir;
import io.github.jimbozoomer.jugcraft.agriculture.StreetLampBlock;
import io.github.jimbozoomer.jugcraft.nuclear.MultiFurnitureBlock;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ChristmasFurnishingGameTests {
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
    }

    private static void craft(GameTestHelper h, String name, int count, String... rows) {
        var contents = new ArrayList<ItemStack>();
        int width = rows[0].split(" ").length;
        for (String row : rows) {
            for (String ingredient : row.split(" ")) {
                contents.add(ingredient.equals(".") ? ItemStack.EMPTY
                        : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(ingredient))));
            }
        }
        var input = CraftingInput.of(width, rows.length, contents);
        var recipe = h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        var result = recipe.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
        h.assertTrue(!result.isEmpty() && result.is(block(name).asItem()) && result.getCount() == count,
                "Survival crafting yields "+count+" "+name+", got "+result);
    }

    @GameTest public void cutPlaceRecoverAndRecombineCandyStripes(GameTestHelper h) {
        var level=h.getLevel();
        var at=h.absolutePos(new BlockPos(2,3,2));
        var p=player(h,at);
        var striped=block("cavern_candy_cane_block");
        var cutter=new StonecutterMenu(1,p.getInventory());
        cutter.getSlot(0).set(new ItemStack(striped));
        for(String color:List.of("red","white")){
            var solid=block("solid_"+color+"_candy_cane_block");
            boolean found=false;
            for(int i=0;i<cutter.getNumberOfVisibleRecipes();i++){
                cutter.clickMenuButton(p,i);
                var result=cutter.getSlot(1).getItem();
                if(result.is(solid.asItem()) && result.getCount()==1)found=true;
            }
            h.assertTrue(found,"Cut a single "+color+" block from one striped block");
            for(var face:List.of(Direction.UP,Direction.EAST,Direction.SOUTH)){
                var support=at.relative(face.getOpposite());
                level.setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
                place(p,solid,support,face);
                var state=level.getBlockState(at);
                h.assertTrue(state.is(solid) && state.getValue(BlockStateProperties.AXIS)==face.getAxis(),
                        color+" end swirl follows the clicked face "+face);
                h.assertTrue(state.isCollisionShapeFullBlock(level,at) && state.canOcclude(),"Solid candy wall");
                var drops=Block.getDrops(state,level,at,null,p,new ItemStack(Items.IRON_PICKAXE));
                h.assertTrue(drops.size()==1 && drops.getFirst().is(solid.asItem())
                        && drops.getFirst().getCount()==1,"Recover one finish without Silk Touch");
                level.removeBlock(at,false);
                level.removeBlock(support,false);
            }
        }
        craft(h,"cavern_candy_cane_block",2,"jugcraft:solid_white_candy_cane_block jugcraft:solid_red_candy_cane_block");
        h.succeed();
    }

    @GameTest public void allFourteenPiecesCraftFromTheirSurvivalPatterns(GameTestHelper h) {
        craft(h,"garland_boulevard_lamp",1,"spruce_leaves red_wool lantern",". stripped_spruce_log .","iron_ingot stripped_spruce_log iron_ingot");
        craft(h,"candy_cane_postbox",1,"gold_nugget red_wool gold_nugget","iron_nugget paper iron_nugget",". quartz .");
        craft(h,"evergreen_light_swag",3,"string . string","spruce_leaves glowstone_dust spruce_leaves",". sweet_berries .");
        craft(h,"starlight_parcel_fir",1,". gold_ingot .","spruce_leaves glowstone_dust spruce_leaves","paper red_wool paper");
        craft(h,"gingerbread_bench",1,". jugcraft:gingerbread_cookie .","spruce_planks sugar spruce_planks","spruce_fence . spruce_fence");
        craft(h,"top_hat_snowman",1,". black_carpet .","coal red_wool coal",". snow_block .");
        craft(h,"candy_cane_hedgerow",2,"quartz . red_dye","spruce_leaves glowstone_dust spruce_leaves");
        craft(h,"lantern_hedge_post",1,"lantern","spruce_fence","spruce_slab");
        craft(h,"ribboned_table_fir",1,". gold_nugget .",". spruce_sapling .","red_dye flower_pot red_dye");
        craft(h,"copper_chamberstick",1,"white_candle .","gold_nugget copper_ingot","copper_ingot .");
        craft(h,"iced_gingerbread_plate",1,"jugcraft:gingerbread_cookie sugar jugcraft:gingerbread_cookie",". bowl .");
        craft(h,"red_bow_panel_wreath",1,"spruce_leaves spruce_leaves spruce_leaves","spruce_leaves . spruce_leaves",". red_wool .");
        craft(h,"woven_yuletide_runner",3,"string yellow_dye string","red_carpet red_carpet red_carpet");
        craft(h,"ribboned_parcel_stack",1,". string yellow_dye","paper red_dye paper","paper spruce_planks paper");
        h.succeed();
    }

    @GameTest public void snowboundHarbourCraftsUseTheirSurvivalPatterns(GameTestHelper h) {
        craft(h,"cranberry_bead_chain",3,"sweet_berries string sweet_berries","spruce_leaves spruce_button spruce_leaves");
        craft(h,"harbour_window_star",1,". gold_nugget .","cyan_stained_glass_pane glowstone_dust cyan_stained_glass_pane",". gold_nugget .");
        craft(h,"hearth_candle_pyramid",1,". birch_trapdoor .","white_candle stick white_candle","spruce_planks gold_nugget spruce_planks");
        craft(h,"gatehouse_nutcracker",1,". black_wool .","gold_nugget red_wool gold_nugget","spruce_planks stick spruce_planks");
        craft(h,"snow_capped_bollard",2,". snowball .","string stripped_spruce_log string",". iron_nugget .");
        h.succeed();
    }

    @GameTest public void lightStrandsFollowTheClickedWallFromAnObliqueAngle(GameTestHelper h) {
        var level = h.getLevel();
        var support = foot(h);
        var visitor = player(h, support);
        var strand = block("holidayworks_yellow_string_lights");
        level.setBlockAndUpdate(support, Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (var side : Direction.Plane.HORIZONTAL) {
            visitor.setYRot(side.getClockWise().toYRot());
            place(visitor, strand, support, side);
            var state = level.getBlockState(support.relative(side));
            h.assertTrue(state.is(strand) && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == side.getCounterClockWise(),
                    "Cable must hug its clicked wall on the " + side + " side");
        }
        h.succeed();
    }

    @GameTest public void gatehouseNutcrackerJawResetsAndBothHalvesReturnOneItem(GameTestHelper h) {
        var level = h.getLevel();
        var at = foot(h);
        var p = player(h,at);
        var nutcracker = block("gatehouse_nutcracker");
        level.setBlockAndUpdate(at.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        place(p,nutcracker,at.below(),Direction.UP);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.gameMode.useItemOn(p,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,face(at.above(),Direction.NORTH));
        h.assertTrue(level.getBlockState(at).getValue(BlockStateProperties.OPEN)
                && level.getBlockState(at.above()).getValue(BlockStateProperties.OPEN),"The handle opens both halves");
        h.runAfterDelay(15,() -> {
            h.assertTrue(!level.getBlockState(at).getValue(BlockStateProperties.OPEN)
                    && !level.getBlockState(at.above()).getValue(BlockStateProperties.OPEN),"Jaw springs shut");
            p.gameMode.destroyBlock(at.above());
            countDrop(h,nutcracker,at);
            place(p,nutcracker,at.below(),Direction.UP);
            p.gameMode.destroyBlock(at);
            countDrop(h,nutcracker,at);
            h.assertTrue(level.isEmptyBlock(at.above()),"Breaking the base clears the head");
            h.succeed();
        });
    }

    private static BlockPos foot(GameTestHelper h) {
        return h.absolutePos(new BlockPos(3,2,3));
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos pos) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()-2.0);
        p.setYRot(Direction.SOUTH.toYRot());
        p.setXRot(0);
        return p;
    }

    private static BlockHitResult face(BlockPos pos, Direction side) {
        return new BlockHitResult(Vec3.atCenterOf(pos).relative(side,.5),side,pos,false);
    }

    private static void place(ServerPlayer p, Block block, BlockPos support, Direction face) {
        var stack = new ItemStack(block);
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        stack.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,face(support,face)));
    }

    private static void countDrop(GameTestHelper h, Block block, BlockPos pos) {
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3),
                entity -> entity.getItem().is(block.asItem()));
        h.assertTrue(drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum()==1,
                "Exactly one "+block+" drops");
        drops.forEach(ItemEntity::discard);
    }

    @GameTest public void shelfAndStreetPiecesPlaceAndReturnTheirItem(GameTestHelper h) {
        var level = h.getLevel();
        var at = foot(h);
        var p = player(h,at);
        level.setBlockAndUpdate(at.below(),Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (String id : List.of("candy_cane_postbox","candy_cane_hedgerow","lantern_hedge_post",
                "ribboned_table_fir","copper_chamberstick","iced_gingerbread_plate","woven_yuletide_runner",
                "ribboned_parcel_stack")) {
            var b = block(id);
            place(p,b,at.below(),Direction.UP);
            var state = level.getBlockState(at);
            h.assertTrue(state.is(b) && p.getMainHandItem().isEmpty() && !state.getShape(level,at).isEmpty(),
                    "Placed selectable "+id);
            if (id.equals("copper_chamberstick")) {
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
                p.gameMode.useItemOn(p,level,p.getMainHandItem(),InteractionHand.MAIN_HAND,face(at,Direction.UP));
                h.assertTrue(level.getBlockState(at).getLightEmission()==12,"The wick can be lit");
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.gameMode.useItemOn(p,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,face(at,Direction.UP));
                h.assertTrue(level.getBlockState(at).getLightEmission()==0,"An empty hand snuffs the wick");
            }
            level.destroyBlock(at,true);
            countDrop(h,b,at);
        }
        h.succeed();
    }

    @GameTest public void counterGarlandsJoinAndReleaseWhenBackingGoes(GameTestHelper h) {
        var level = h.getLevel();
        var at = foot(h);
        var p = player(h,at);
        var garland = block("evergreen_light_swag");
        for (var point : List.of(at,at.east(),at.west())) {
            level.setBlockAndUpdate(point.south(),Blocks.SPRUCE_PLANKS.defaultBlockState());
            place(p,garland,point.south(),Direction.NORTH);
            h.assertTrue(level.getBlockState(point).is(garland),"Garland hangs on counter face");
        }
        var middle = level.getBlockState(at);
        h.assertTrue(middle.getValue(LeafGarlandBlock.LEFT) && middle.getValue(LeafGarlandBlock.RIGHT)
                && middle.getLightEmission()==6,"Middle swag is lit and joined on both sides");
        level.destroyBlock(at.east(),true);
        countDrop(h,garland,at.east());
        h.assertTrue(!level.getBlockState(at).getValue(LeafGarlandBlock.RIGHT),"Eastern tie reappears");
        level.destroyBlock(at.south(),false);
        h.assertTrue(level.isEmptyBlock(at),"Swag comes down when its counter is removed");
        countDrop(h,garland,at);
        var wreath = block("red_bow_panel_wreath");
        level.setBlockAndUpdate(at.south(),Blocks.OAK_PLANKS.defaultBlockState());
        place(p,wreath,at.south(),Direction.NORTH);
        h.assertTrue(level.getBlockState(at).is(wreath),"Wreath hangs against a panel");
        level.destroyBlock(at.south(),false);
        h.assertTrue(level.isEmptyBlock(at),"Wreath releases with the panel");
        countDrop(h,wreath,at);
        h.succeed();
    }

    @GameTest public void snowmanRequiresSpaceAndDropsOnceFromEitherHalf(GameTestHelper h) {
        var level = h.getLevel();
        var at = foot(h);
        var p = player(h,at);
        level.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
        var snowman = block("top_hat_snowman");
        level.setBlockAndUpdate(at.above(),Blocks.GLASS.defaultBlockState());
        place(p,snowman,at.below(),Direction.UP);
        h.assertTrue(level.isEmptyBlock(at) && p.getMainHandItem().getCount()==1,"Blocked snowman spends nothing");
        level.removeBlock(at.above(),false);
        for (var destroy : List.of(at.above(),at)) {
            place(p,snowman,at.below(),Direction.UP);
            h.assertTrue(level.getBlockState(at.above()).is(snowman)
                    && level.getBlockState(at.above()).getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)==DoubleBlockHalf.UPPER,
                    "Snowman fills both floors");
            p.gameMode.destroyBlock(destroy);
            h.assertTrue(level.isEmptyBlock(at) && level.isEmptyBlock(at.above()),"Both halves come down");
            countDrop(h,snowman,at);
        }
        h.succeed();
    }

    @GameTest public void parcelFirFitsTheStreetAndCanBeReplantedFromAnOldSave(GameTestHelper h) {
        var level = h.getLevel();
        var at = foot(h);
        var player = player(h,at);
        var legacy = block("starlight_parcel_fir");
        var fir = (StarlightParcelFir)block("starlight_parcel_fir_display");
        level.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
        // Recreate the two serialized states that already-placed trees have in older saves.
        var lower = legacy.defaultBlockState();
        level.setBlock(at,lower,2);
        level.setBlockAndUpdate(at.above(),lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
        h.assertTrue(legacy.asItem()==fir.asItem() && fir.asItem()!=Items.AIR,"Both sizes map to the original item");
        player.gameMode.destroyBlock(at.above());
        countDrop(h,fir,at);
        int last = fir.cells().length-1;
        var top = at.above(4);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(facing.getOpposite().toYRot());
            var outer = fir.partPos(at,facing,1);
            for (var obstacle : List.of(outer,top)) {
                level.setBlockAndUpdate(obstacle,Blocks.GLASS.defaultBlockState());
                place(player,legacy,at.below(),Direction.UP);
                h.assertTrue(level.isEmptyBlock(at) && player.getMainHandItem().getCount()==1,"Blocked tree spends nothing");
                level.removeBlock(obstacle,false);
            }
            var besideStar = top.east();
            level.setBlockAndUpdate(besideStar,Blocks.GLASS.defaultBlockState());
            place(player,legacy,at.below(),Direction.UP);
            h.assertTrue(fir.partPos(at,facing,last).equals(top),"Star stands in the fifth block");
            for (int i=0; i<=last; i++) {
                var pos = fir.partPos(at,facing,i);
                var state = level.getBlockState(pos);
                h.assertTrue(state.is(fir) && fir.part(state)==i && fir.masterPos(pos,state).equals(at),
                        "Street tree part "+i+" belongs to its centered trunk");
                h.assertTrue(!state.getShape(level,pos).isEmpty(),"Every visible tree cell can be targeted");
            }
            player.gameMode.destroyBlock(switch (facing) { case NORTH -> top; case EAST -> at; default -> outer; });
            for (int i=0; i<=last; i++) h.assertTrue(level.isEmptyBlock(fir.partPos(at,facing,i)),"Whole tree recovered");
            countDrop(h,fir,at);
            h.assertTrue(level.getBlockState(besideStar).is(Blocks.GLASS),"Room beside the crown remains usable");
            level.removeBlock(besideStar,false);
        }
        place(player,legacy,at.below(),Direction.UP);
        level.destroyBlock(at.below(),false);
        h.assertTrue(level.isEmptyBlock(at) && level.isEmptyBlock(top),"Tree comes down when its footing is removed");
        countDrop(h,fir,at);
        h.succeed();
    }

    @GameTest public void oneHumanCanSitBesideTheGingerbreadFigure(GameTestHelper h) {
        var level = h.getLevel();
        var at = foot(h);
        var p = player(h,at);
        var bench = (MultiFurnitureBlock)block("gingerbread_bench");
        var figure = at.offset(bench.offset(Direction.SOUTH,0));
        level.setBlockAndUpdate(at.below(),Blocks.SPRUCE_PLANKS.defaultBlockState());
        place(p,bench,at.below(),Direction.UP);
        h.assertTrue(level.isEmptyBlock(at) && p.getMainHandItem().getCount()==1,"Both halves need solid footing");
        level.setBlockAndUpdate(figure.below(),Blocks.SPRUCE_PLANKS.defaultBlockState());
        place(p,bench,at.below(),Direction.UP);
        h.assertTrue(level.getBlockState(at).is(bench) && level.getBlockState(figure).is(bench),"Whole bench placed");
        p.gameMode.useItemOn(p,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,face(figure,Direction.UP));
        h.assertTrue(p.getVehicle() instanceof Seat && p.getVehicle().blockPosition().equals(at),
                "Clicking the figure seats the player in the empty space beside it");
        var visitor = player(h,at);
        visitor.gameMode.useItemOn(visitor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,face(at,Direction.UP));
        h.assertTrue(!visitor.isPassenger(),"One sitter fits next to the figure");
        p.stopRiding();
        level.destroyBlock(figure,true);
        h.assertTrue(level.isEmptyBlock(at) && level.isEmptyBlock(figure),"Breaking one end takes down the bench");
        countDrop(h,bench,at);
        h.succeed();
    }

    @GameTest public void garlandLampLeavesTheWalkClearAndSwitchesAsOne(GameTestHelper h) {
        var level = h.getLevel();
        var at = foot(h);
        var p = player(h,at);
        var lamp = (StreetLampBlock)block("garland_boulevard_lamp");
        level.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            p.setYRot(direction.getOpposite().toYRot());
            place(p,lamp,at.below(),Direction.UP);
            var lantern = lamp.partPos(at,direction,5);
            for (int i=0;i<7;i++) {
                var cell = lamp.partPos(at,direction,i);
                var state = level.getBlockState(cell);
                h.assertTrue(state.is(lamp) && lamp.part(state)==i && state.getLightEmission()==(i==5?15:0),
                        "Correct boulevard part and light at "+cell);
            }
            for (int dy=1;dy<=3;dy++) h.assertTrue(level.isEmptyBlock(lantern.below(dy)),"Passage below lantern");
            p.gameMode.useItemOn(p,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,face(lantern,Direction.DOWN));
            for (int i=0;i<7;i++) h.assertTrue(!level.getBlockState(lamp.partPos(at,direction,i)).getValue(StreetLampBlock.LIT),
                    "Whole garland switched off");
            level.destroyBlock(lantern,true);
            h.assertTrue(level.isEmptyBlock(at),"Lamp foot removed");
            countDrop(h,lamp,lantern);
        }
        h.succeed();
    }
}
