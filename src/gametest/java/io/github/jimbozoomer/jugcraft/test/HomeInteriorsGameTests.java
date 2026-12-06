package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.KitchenCabinetBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.Seat;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class HomeInteriorsGameTests {
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos at) {
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(h.absolutePos(at)));
        player.setYRot(180);
        return player;
    }

    private static void use(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        BlockPos absolute = h.absolutePos(pos);
        player.gameMode.useItemOn(player,h.getLevel(),player.getMainHandItem(),InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute),Direction.UP,absolute,false));
    }

    @GameTest
    public void collegeRailsConnectAndSeparate(GameTestHelper h) {
        var p=new BlockPos(2,2,2);
        var pair=p.east();
        var level=h.getLevel();
        h.setBlock(p,block("college_balustrade"));
        h.setBlock(pair,block("college_ivory_rail"));
        var pos=h.absolutePos(p);
        var state=level.getBlockState(pos);
        h.assertTrue(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST),
                "Iron rail joins the ivory section");
        h.assertTrue(state.getCollisionShape(level,pos).max(net.minecraft.core.Direction.Axis.Y)>=1.5,
                "Fence height collision");
        h.setBlock(pair,Blocks.AIR);
        h.assertTrue(!level.getBlockState(pos).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST),
                "Removal clears the arm");
        var diagonal=pair.north();
        h.setBlock(diagonal,block("college_ivory_rail"));
        h.assertTrue(io.github.jimbozoomer.jugcraft.diagonal.DiagonalConnections.mask(h.getBlockState(p))!=0
                && io.github.jimbozoomer.jugcraft.diagonal.DiagonalConnections.mask(h.getBlockState(diagonal))!=0,
                "Both styles join across an open diagonal");
        h.setBlock(diagonal,Blocks.AIR);
        h.assertTrue(io.github.jimbozoomer.jugcraft.diagonal.DiagonalConnections.mask(h.getBlockState(p))==0,
                "Removing the ivory post clears the diagonal");
        h.succeed();
    }

    @GameTest(maxTicks = 60)
    public void collegeStudyFurniture(GameTestHelper h) {
        BlockPos at = new BlockPos(2,2,2);
        var p = player(h,at.south(2));
        var abs = h.absolutePos(at);
        h.setBlock(at.below(),Blocks.OAK_PLANKS);
        int books = 0;
        for (String name : new String[]{"college_archive_drawers","college_herb_drawers","college_dorm_trunk","college_map_drawers","college_pantry","college_towel_locker"}) {
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(block(name)));
            use(h,p,at.below());
            var cabinet = (KitchenCabinetBlockEntity) h.getLevel().getBlockEntity(abs);
            h.assertTrue(cabinet!=null,name+" places with storage");
            cabinet.setItem(0,new ItemStack(Items.BOOK,2));
            use(h,p,at);
            h.assertTrue(h.getBlockState(at).getValue(BlockStateProperties.OPEN),name+" opens");
            p.closeContainer();
            h.assertTrue(!h.getBlockState(at).getValue(BlockStateProperties.OPEN),name+" closes");
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));
            p.gameMode.destroyBlock(abs);
            books += 2;
            var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(abs).inflate(2));
            h.assertTrue(drops.stream().filter(d -> d.getItem().is(Items.BOOK))
                    .mapToInt(d -> d.getItem().getCount()).sum()==books,name+" returns contents once");
            h.assertTrue(drops.stream().filter(d -> d.getItem().is(block(name).asItem()))
                    .mapToInt(d -> d.getItem().getCount()).sum()==1,name+" drops once");
        }
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        for (String name : new String[]{"college_reading_lamp","college_rune_lamp","college_brazier","college_moon_lamp","college_candelabrum","college_hearth_light","college_spa_lamp"}) {
            h.setBlock(at,block(name));
            int initial = h.getBlockState(at).getLightEmission();
            use(h,p,at);
            h.assertTrue((initial==0)!=(h.getBlockState(at).getLightEmission()==0),name+" toggles light");
            use(h,p,at);
            h.assertTrue(initial==h.getBlockState(at).getLightEmission(),name+" restores light");
        }
        h.setBlock(at,block("college_reading_chair"));
        use(h,p,at);
        h.assertTrue(p.getVehicle() instanceof Seat,"A reader can sit down");
        p.stopRiding();
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void gramophoneAcceptsAndEjectsARealDisc(GameTestHelper h) {
        BlockPos pos = new BlockPos(2,2,2);
        h.setBlock(pos.below(),Blocks.OAK_PLANKS);
        var p = player(h,pos.south(2));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(block("parlor_gramophone")));
        use(h,p,pos.below());
        h.assertTrue(h.getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.SOUTH,
                "The horn faces the listener");
        var box = (JukeboxBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.MUSIC_DISC_CAT));
        use(h,p,pos);
        h.assertTrue(p.getMainHandItem().isEmpty() && box.getTheItem().is(Items.MUSIC_DISC_CAT)
                && box.getSongPlayer().isPlaying() && h.getBlockState(pos).getValue(JukeboxBlock.HAS_RECORD),"One playing disc on the platter");
        use(h,p,pos);
        h.assertTrue(box.getTheItem().isEmpty() && !h.getBlockState(pos).getValue(JukeboxBlock.HAS_RECORD),
                "Using the horn again clears the platter");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void ribbonFirNeedsHeadroomAndBreaksAsOne(GameTestHelper h) {
        BlockPos base = new BlockPos(2,2,2);
        h.setBlock(base.below(),Blocks.OAK_PLANKS);
        h.setBlock(base.above(2),Blocks.GLASS);
        var p = player(h,base.south(2));
        Block fir = block("basket_ribbon_fir");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(fir));
        use(h,p,base.below());
        h.assertTrue(h.getBlockState(base).isAir() && p.getMainHandItem().is(fir.asItem()),"Low ceilings preserve the tree item");
        h.setBlock(base.above(2),Blocks.AIR);
        use(h,p,base.below());
        for (int row=0;row<3;row++) h.assertTrue(h.getBlockState(base.above(row)).is(fir),"Tree section "+row);
        p.gameMode.destroyBlock(h.absolutePos(base.above(2)));
        for (int row=0;row<3;row++) h.assertTrue(h.getBlockState(base.above(row)).isAir(),"No orphaned tree section "+row);
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(base)).inflate(4));
        h.assertTrue(drops.stream().filter(d -> d.getItem().is(fir.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==1,
                "Breaking the star drops exactly one tree");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void tallKitchenStorageSharesOneInventoryAndReturnsContents(GameTestHelper h) {
        int index = 0;
        for (String name : new String[]{"red_enamel_fridge","paneled_larder","birch_wardrobe","birch_drawer_bookcase","oak_file_drawers","ebony_file_drawers"}) {
            BlockPos base = new BlockPos(1+4*(index%3),2,1+4*(index++/3));
            h.setBlock(base.below(),Blocks.OAK_PLANKS);
            var p = player(h,base.south(2));
            Block pantry = block(name);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(pantry));
            use(h,p,base.below());
            var abs = h.absolutePos(base);
            var cabinet = (KitchenCabinetBlockEntity) h.getLevel().getBlockEntity(abs);
            h.assertTrue(cabinet!=null && h.getLevel().getBlockEntity(abs.above())==null,"Only the base stores items");
            cabinet.setItem(0,new ItemStack(Items.APPLE,7));
            for (BlockPos door : new BlockPos[]{base,base.above()}) {
                use(h,p,door);
                h.assertTrue(p.containerMenu instanceof net.minecraft.world.inventory.ChestMenu menu
                        && menu.getContainer()==cabinet && h.getBlockState(base).getValue(BlockStateProperties.OPEN),
                        name+" opens the shared inventory at "+door);
                p.closeContainer();
                h.assertTrue(!h.getBlockState(base).getValue(BlockStateProperties.OPEN),"Door closes after use");
            }
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(name.equals("red_enamel_fridge")
                    ? Items.IRON_PICKAXE : Items.IRON_AXE));
            p.gameMode.destroyBlock(h.absolutePos(base.above()));
            h.assertTrue(h.getBlockState(base).isAir(),"Top removal clears the base");
            var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(abs).inflate(1.8));
            h.assertTrue(drops.stream().filter(d -> d.getItem().is(Items.APPLE)).mapToInt(d -> d.getItem().getCount()).sum()==7,
                    "Breaking the upper door returns every apple once");
            h.assertTrue(drops.stream().filter(d -> d.getItem().is(pantry.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==1,
                    name+" returns one furniture item with its mining tool, got "+drops);
        }
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void loftRugFitsAllDirectionsAndBedReturnsOnce(GameTestHelper h) {
        BlockPos base = new BlockPos(4,2,4);
        var p = player(h,base.south(2));
        for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++) h.setBlock(base.offset(x,-1,z),Blocks.OAK_PLANKS);
        Block rug = block("oatmeal_round_rug");
        for (Direction d : Direction.Plane.HORIZONTAL) {
            p.setYRot(d.toYRot());
            var across = base.relative(d.getCounterClockWise());
            var far = across.relative(d);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(rug));
            use(h,p,base.below());
            for (BlockPos at : new BlockPos[]{base,across,base.relative(d),far}) {
                h.assertTrue(h.getBlockState(at).is(rug),"Full circular rug in "+d);
            }
            p.gameMode.destroyBlock(h.absolutePos(far));
            h.assertTrue(h.getBlockState(base).isAir() && h.getBlockState(across).isAir()
                    && h.getBlockState(base.relative(d)).isAir(),"All rug quarters lift together");
        }
        p.setYRot(180);
        Block bed = block("teal_quilt_bed");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(bed));
        use(h,p,base.below());
        h.assertTrue(h.getBlockState(base).is(net.minecraft.tags.BlockTags.BEDS)
                && h.getBlockState(base.north()).is(bed),"Place a tagged, two-part Minecraft bed");
        p.gameMode.destroyBlock(h.absolutePos(base));
        h.assertTrue(h.getBlockState(base.north()).isAir(),"Foot removal clears the head");
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(base)).inflate(3));
        h.assertTrue(drops.stream().filter(d -> d.getItem().is(rug.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==4,
                "One rug per placement");
        h.assertTrue(drops.stream().filter(d -> d.getItem().is(bed.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==1,
                "One bed even when broken at the foot");
        h.succeed();
    }

    @GameTest(maxTicks = 60)
    public void setteeNeedsBothSpacesSeatsTwoAndDropsOnce(GameTestHelper h) {
        Block seat = block("gingham_settee");
        BlockPos right = new BlockPos(4,2,3), left = right.west();
        var a = player(h,right.south(2));
        var b = player(h,left.south(2));
        h.setBlock(right.below(),Blocks.OAK_PLANKS);
        a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(seat));
        use(h,a,right.below());
        h.assertTrue(h.getBlockState(right).isAir(),"Both sides need a floor");
        h.setBlock(left.below(),Blocks.OAK_PLANKS);
        h.setBlock(left,Blocks.STONE);
        use(h,a,right.below());
        h.assertTrue(h.getBlockState(left).is(Blocks.STONE) && h.getBlockState(right).isAir(),"Preserve a blocked second cell");
        h.setBlock(left,Blocks.AIR);
        use(h,a,right.below());
        h.assertTrue(h.getBlockState(left).is(seat) && h.getBlockState(right).is(seat),"Place the pair together");
        use(h,a,right);
        use(h,b,left);
        h.assertTrue(a.getVehicle() instanceof Seat && b.getVehicle() instanceof Seat
                && a.getVehicle()!=b.getVehicle(),"Two neighbors sit independently");
        a.stopRiding();
        b.stopRiding();
        a.gameMode.destroyBlock(h.absolutePos(left));
        h.assertTrue(h.getBlockState(right).isAir(),"Breaking a side clears both");
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(left)).inflate(2));
        h.assertTrue(drops.stream().filter(d -> d.getItem().is(seat.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==1,
                "The pair returns one settee");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void officeChairsLightsAndOpenSteps(GameTestHelper h) {
        BlockPos pos = new BlockPos(3,2,3);
        var p = player(h,pos.south(2));
        for (String name : new String[]{"steel_school_chair","padded_recliner","window_bench","ochre_window_seat","red_window_seat"}) {
            h.setBlock(pos,block(name));
            use(h,p,pos);
            h.assertTrue(p.getVehicle() instanceof Seat,name+" has a usable seat");
            p.stopRiding();
            p.setPos(Vec3.atBottomCenterOf(h.absolutePos(pos.south(2))));
        }
        for (String name : new String[]{"desktop_keyboard_station","desktop_mouse_station","open_laptop","white_study_lamp"}) {
            h.setBlock(pos,block(name));
            use(h,p,pos);
            h.assertTrue(h.getBlockState(pos).getLightEmission()==0,name+" turns off");
            use(h,p,pos);
            h.assertTrue(h.getBlockState(pos).getLightEmission()>0,name+" turns on");
        }
        h.setBlock(pos,block("open_oak_treads"));
        var shape = h.getBlockState(pos).getCollisionShape(h.getLevel(),h.absolutePos(pos));
        // Probe the center line of each tread, independently of the axis-cycle order of VoxelShape.max.
        for (double z : new double[]{.25,.75}) {
            double height = shape.toAabbs().stream().filter(b -> b.minX<.5 && b.maxX>.5 && b.minZ<z && b.maxZ>z)
                    .mapToDouble(b -> b.maxY).max().orElse(0);
            h.assertTrue(height==(z<.5 ? .5 : 1),"Half-step height at z="+z+" was "+height);
        }
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void televisionSwitchesLightWithPicture(GameTestHelper h) {
        BlockPos pos = new BlockPos(2,2,2);
        var p = player(h,pos.south(2));
        h.setBlock(pos,block("wood_cased_tv"));
        use(h,p,pos);
        h.assertTrue(h.getBlockState(pos).getLightEmission()==0,"Switching off extinguishes the screen");
        use(h,p,pos);
        h.assertTrue(h.getBlockState(pos).getLightEmission()==7,"Switching on lights the screen");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void cabinetsStoreFoodAndTheHearthAndSeatWork(GameTestHelper h) {
        BlockPos pos = new BlockPos(2,2,2);
        var p = player(h,pos.south(2));
        for (String id : new String[]{"cream_base_cabinet","cream_kitchen_drawers","birch_writing_desk","cream_office_drawers","striped_floor_case","open_wicker_hamper","glazed_counter_cabinet"}) {
            h.setBlock(pos,block(id));
            var cupboard = (KitchenCabinetBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
            cupboard.setItem(0,new ItemStack(Items.COOKIE,3));
            h.assertTrue(cupboard.removeItem(0,3).getCount()==3,id+" stores food");
        }
        h.setBlock(pos,block("brick_firebox"));
        use(h,p,pos);
        h.assertTrue(!h.getBlockState(pos).getValue(BlockStateProperties.LIT),"Hearth goes out");
        use(h,p,pos);
        h.assertTrue(h.getBlockState(pos).getValue(BlockStateProperties.LIT),"Hearth relights");
        h.setBlock(pos,block("woven_fireside_pouf"));
        use(h,p,pos);
        h.assertTrue(p.getVehicle() instanceof Seat,"The pouf seats its owner");
        p.stopRiding();
        h.succeed();
    }
}
