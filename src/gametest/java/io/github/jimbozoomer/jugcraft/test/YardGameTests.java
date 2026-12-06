package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.CollisionContext;

public class YardGameTests {
    private static final BlockPos P=new BlockPos(2,2,2);
    private static Block block(String name) {
        Block b=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
        if (b==Blocks.AIR) throw new AssertionError(name);
        return b;
    }

    @GameTest
    public void portcullisLeavesStandingClearanceAndRespondsToPower(GameTestHelper h) {
        var level=h.getLevel();
        var p=h.absolutePos(P);
        var gate=(DoorBlock)block("citadel_gate");
        level.setBlockAndUpdate(p.below(),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p,gate.defaultBlockState());
        level.setBlockAndUpdate(p.above(),gate.defaultBlockState().setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        h.assertTrue(!level.getBlockState(p).getCollisionShape(level,p).isEmpty(),"Closed lane must block passage");
        level.setBlockAndUpdate(p.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        var lower=level.getBlockState(p);
        var upper=level.getBlockState(p.above());
        h.assertTrue(lower.getValue(DoorBlock.OPEN) && upper.getValue(DoorBlock.OPEN),"Both halves must lift");
        h.assertTrue(lower.getCollisionShape(level,p).isEmpty(),"Clear the lower half");
        var rail=upper.getCollisionShape(level,p.above());
        h.assertTrue(!rail.isEmpty() && rail.min(Direction.Axis.Y)>.80,"Leave a reachable overhead rail with adult clearance");
        level.removeBlock(p.east(),false);
        h.assertTrue(!level.getBlockState(p).getValue(DoorBlock.OPEN),"Power off lowers the gate");
        level.removeBlock(p.above(),false);
        h.assertTrue(level.getBlockState(p).isAir(),"No invisible half left behind");
        h.succeed();
    }

    @GameTest
    public void handLiftWorksFromEitherHalfAcrossAnOpening(GameTestHelper h) {
        var l=h.getLevel();
        var player=h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var p=h.absolutePos(P);
        var s=block("citadel_gate").defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH);
        for(int x=-1;x<=1;x++) {
            var a=p.east(x);
            l.setBlockAndUpdate(a.below(),Blocks.STONE.defaultBlockState());
            l.setBlockAndUpdate(a,s);
            l.setBlockAndUpdate(a.above(),s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
        for(var a:new BlockPos[]{p.above(),p.west()}) {
            boolean open=a.equals(p.above());
            var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(a),Direction.SOUTH,a,false);
            l.getBlockState(a).useWithoutItem(l,player,hit);
            for(int x=-1;x<=1;x++)for(int y=0;y<=1;y++)
                h.assertTrue(l.getBlockState(p.offset(x,y,0)).getValue(DoorBlock.OPEN)==open,"Whole gate should follow");
        }
        h.succeed();
    }

    @GameTest
    public void standardsExtendAndSplitByHouse(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P);
        var s=block("citadel_stag_banner").defaultBlockState();
        l.setBlockAndUpdate(p,s);
        l.setBlockAndUpdate(p.above(),s);
        l.setBlockAndUpdate(p.below(),s);
        h.assertTrue(l.getBlockState(p).getValue(BlockStateProperties.UP) &&
                l.getBlockState(p).getValue(BlockStateProperties.DOWN),"Middle panel");
        l.setBlockAndUpdate(p.above(),block("citadel_swan_banner").defaultBlockState());
        l.removeBlock(p.below(),false);
        h.assertTrue(l.getBlockState(p)==s,"Restore pole and fringe");
        h.succeed();
    }

    @GameTest
    public void tablesJoinOnTheCorrectSideAndSplit(GameTestHelper h) {
        var level=h.getLevel();
        var p=h.absolutePos(P);
        var table=block("citadel_table");
        for (Direction f:Direction.Plane.HORIZONTAL) {
            var s=table.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,f);
            var cw=(net.minecraft.world.level.block.state.properties.BooleanProperty)table.getStateDefinition().getProperty("clockwise");
            var ccw=(net.minecraft.world.level.block.state.properties.BooleanProperty)table.getStateDefinition().getProperty("counterclockwise");
            var left=p.relative(f.getClockWise());
            var right=p.relative(f.getCounterClockWise());
            level.setBlockAndUpdate(p,s);
            level.setBlockAndUpdate(left,s);
            var a=level.getBlockState(p);
            h.assertTrue(a.getValue(cw) && !a.getValue(ccw),"Left support should join, "+f);
            var m=a.mirror(Mirror.FRONT_BACK);
            h.assertTrue(!m.getValue(cw) && m.getValue(ccw),"Mirror swaps the ends");
            level.setBlockAndUpdate(right,s.setValue(BlockStateProperties.HORIZONTAL_FACING,f.getOpposite()));
            h.assertTrue(!level.getBlockState(p).getValue(ccw),"Opposite fronts stay separate");
            level.setBlockAndUpdate(right,s);
            h.assertTrue(level.getBlockState(p).getValue(ccw),"Second support joins");
            level.removeBlock(left,false);
            level.removeBlock(right,false);
            h.assertTrue(level.getBlockState(p)==s,"Restore both legs");
            level.removeBlock(p,false);
        }
        h.succeed();
    }

    @GameTest
    public void cofferStoresItemsAndHasTheRightOutline(GameTestHelper h) {
        h.setBlock(P,block("citadel_coffer"));
        var c=(Container)h.getLevel().getBlockEntity(h.absolutePos(P));
        h.assertTrue(c!=null && c.getContainerSize()==27,"Cabinet storage should be available");
        c.setItem(0,new ItemStack(Items.EMERALD,7));
        h.assertTrue(c.removeItem(0,3).getCount()==3 && c.getItem(0).getCount()==4,"Stored count");
        var s=h.getBlockState(P);
        h.assertTrue(s.getShape(h.getLevel(),h.absolutePos(P),CollisionContext.empty()).max(Direction.Axis.Y)<.8,"Closed lid is below one block");
        h.succeed();
    }

    @GameTest
    public void factoryWindowsLoseOnlySharedBorders(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P);
        var pane=block("millworks_sash");
        var facing=BlockStateProperties.HORIZONTAL_FACING;
        var up=BlockStateProperties.UP;
        var cw=(net.minecraft.world.level.block.state.properties.BooleanProperty)pane.getStateDefinition().getProperty("clockwise");
        var north=pane.defaultBlockState().setValue(facing,Direction.NORTH);
        l.setBlockAndUpdate(p,north);
        l.setBlockAndUpdate(p.east(),north.setValue(facing,Direction.SOUTH));
        l.setBlockAndUpdate(p.above(),north);
        h.assertTrue(l.getBlockState(p).getValue(cw) && l.getBlockState(p).getValue(up),"Join across both axes, including opposite placement");
        l.setBlockAndUpdate(p.east(),north.setValue(facing,Direction.EAST));
        l.setBlockAndUpdate(p.above(),block("millworks_cream").defaultBlockState());
        h.assertTrue(l.getBlockState(p)==north,"Restore the corner on change of angle or finish");
        h.succeed();
    }

    @GameTest
    public void shutterSpansTheOpeningAndClosesAgain(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P.above(2));
        var gate=block("millworks_shutter");
        var s=gate.defaultBlockState();
        l.setBlockAndUpdate(p.below(3),Blocks.STONE.defaultBlockState());
        l.setBlockAndUpdate(p,s);
        gate.setPlacedBy(l,p,s,null,new ItemStack(gate));
        h.assertTrue(l.getBlockState(p.below(2)).is(gate),"Column reaches floor");
        l.setBlockAndUpdate(p.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(l.getBlockState(p.below(2)).getCollisionShape(l,p.below(2)).isEmpty(),"Lift entire shutter");
        l.removeBlock(p.east(),false);
        h.assertTrue(!l.getBlockState(p.below(2)).getCollisionShape(l,p.below(2)).isEmpty(),"Close entire shutter");
        l.removeBlock(p,false);
        h.assertTrue(l.getBlockState(p.below(2)).isAir(),"No orphaned invisible blocks");
        h.succeed();
    }

    static long[] fillMeters(net.minecraft.server.level.ServerLevel l,BlockPos bank) {
        var power=io.github.jimbozoomer.jugcraft.energy.EnergyStorage.SIDED.find(l,bank,Direction.SOUTH);
        var tank=net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(l,bank.east(),Direction.SOUTH);
        var water=net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        var store=(Container)l.getBlockEntity(bank.east(2));
        for (int i=0;i<store.getContainerSize();i++) store.setItem(i,new ItemStack(Items.BRICK,64));
        long energy,fluid;
        try (var tx=net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            energy=power.insert(power.getCapacity(),tx);
            fluid=tank.insert(water,81000*5L,tx);
            tx.commit();
        }
        return new long[]{energy,fluid};
    }

    @GameTest(maxTicks=100)
    public void metersReadSuppliesWithoutTakingThemAndResetWhenRemoved(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P);
        String[] targets={"battery_box","fluid_tank","millworks_locker"};
        String[] meters={"energy","tank","stock"};
        for (int i=0;i<3;i++) {
            l.setBlockAndUpdate(p.east(i),block(targets[i]).defaultBlockState());
            l.setBlockAndUpdate(p.east(i).south(),block("millworks_"+meters[i]+"_meter").defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        }
        var amounts=fillMeters(l,p);
        h.assertTrue(amounts[0]>0 && amounts[1]>0,"Real sources were filled");
        h.runAfterDelay(24,()->{
            for (int i=0;i<3;i++) {
                var pos=p.east(i).south();
                var s=l.getBlockState(pos);
                int value=s.getAnalogOutputSignal(l,pos,Direction.SOUTH);
                h.assertTrue(value>0 && (i!=2 || value==15),"Comparator on "+meters[i]+" returned "+value);
            }
            var energy=io.github.jimbozoomer.jugcraft.energy.EnergyStorage.SIDED.find(l,p,Direction.SOUTH);
            var tank=net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(l,p.east(),Direction.SOUTH);
            h.assertTrue(energy.getAmount()==amounts[0],"No energy transfer");
            h.assertTrue(io.github.jimbozoomer.jugcraft.fluid.TankGaugeBlock.read(tank).amount()==amounts[1],"No fluid transfer");
            for (int i=0;i<3;i++) l.removeBlock(p.east(i),false);
        });
        h.runAfterDelay(50,()->{
            for (int i=0;i<3;i++) {
                var pos=p.east(i).south();
                var s=l.getBlockState(pos);
                h.assertTrue(s.getAnalogOutputSignal(l,pos,Direction.SOUTH)==0,"Disconnected output should clear");
                var reading=(net.minecraft.world.level.block.state.properties.IntegerProperty)s.getBlock().getStateDefinition().getProperty("reading");
                h.assertTrue(s.getValue(reading)==0,"Show the disconnected mark");
            }
            h.succeed();
        });
    }

    @GameTest
    public void beaconsAndBellFollowBothRedstoneEdges(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P);
        for (String k:new String[]{"red_beacon","green_beacon","amber_beacon","shift"}) {
            l.setBlockAndUpdate(p,block("millworks_"+k).defaultBlockState());
            l.setBlockAndUpdate(p.below(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.assertTrue(l.getBlockState(p).getValue(BlockStateProperties.LIT),"Rising edge on "+k);
            l.removeBlock(p.below(),false);
            h.assertTrue(!l.getBlockState(p).getValue(BlockStateProperties.LIT),"Falling edge on "+k);
        }
        h.succeed();
    }

    private static ItemStack ingredient(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)));
    }

    /** Exercise actual lookup against the whole pack, so an older matching recipe cannot quietly win. */
    @GameTest
    public void allYardPiecesCraftAtTheTable(GameTestHelper h) throws java.io.IOException {
        var l=h.getLevel();
        int count=0;
        var errors=new java.util.ArrayList<String>();
        for(var id:BuiltInRegistries.ITEM.keySet()) {
            if(!id.getNamespace().equals("jugcraft") ||
                    !(id.getPath().startsWith("citadel_") || id.getPath().startsWith("millworks_") || id.getPath().startsWith("patternshop_") || id.getPath().startsWith("sunline_")))continue;
            try(var in=YardGameTests.class.getResourceAsStream("/data/jugcraft/recipe/"+id.getPath()+".json")) {
                var obj=com.google.gson.JsonParser.parseString(new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                var stacks=new java.util.ArrayList<ItemStack>();
                int w=3;
                if(obj.has("pattern")) {
                    for(var row:obj.getAsJsonArray("pattern")) {
                        w=row.getAsString().length();
                        for(char ch:row.getAsString().toCharArray())
                            stacks.add(ch==' '?ItemStack.EMPTY:ingredient(obj.getAsJsonObject("key").get(String.valueOf(ch)).getAsString()));
                    }
                } else {
                    for(var item:obj.getAsJsonArray("ingredients")) stacks.add(ingredient(item.getAsString()));
                    while(stacks.size()%w!=0)stacks.add(ItemStack.EMPTY);
                }
                var grid=net.minecraft.world.item.crafting.CraftingInput.of(w,stacks.size()/w,stacks);
                var result=l.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,grid,l)
                        .map(r->r.value().assemble(grid)).orElse(ItemStack.EMPTY);
                if(!result.is(BuiltInRegistries.ITEM.getValue(id)) ||
                        result.getCount()!=obj.getAsJsonObject("result").get("count").getAsInt()) errors.add(id+" gave "+result);
                count++;
            }
        }
        h.assertTrue(count==284 && errors.isEmpty(),"Checked "+count+" recipes. "+errors);
        h.succeed();
    }

    @GameTest
    public void multiCellAndStackedDropsCountOnce(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(P);
        var gate=block("citadel_gate").defaultBlockState();
        h.assertTrue(Block.getDrops(gate,l,p,null).size()==1,"Recover the gate");
        h.assertTrue(Block.getDrops(gate.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),l,p.above(),null).isEmpty(),"No second gate");
        var slab=block("millworks_plate_slab").defaultBlockState().setValue(SlabBlock.TYPE,
                net.minecraft.world.level.block.state.properties.SlabType.DOUBLE);
        h.assertTrue(Block.getDrops(slab,l,p,null).getFirst().getCount()==2,"Recover both halves");
        h.succeed();
    }

    @GameTest
    public void masonryHasStraightAndDiagonalTools(GameTestHelper h) {
        int walls=0;
        for (var id:BuiltInRegistries.BLOCK.keySet()) {
            String name=id.getPath();
            if (!id.getNamespace().equals("jugcraft") || !(name.startsWith("citadel_") || name.startsWith("millworks_") || name.startsWith("patternshop_") || name.startsWith("sunline_"))) continue;
            var b=block(name);
            if (!(b instanceof WallBlock || b instanceof SlabBlock || b instanceof StairBlock)) continue;
            h.assertTrue(b.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),"Missing pickaxe on "+name);
            if (b instanceof WallBlock) {
                walls++;
                h.assertTrue(block("diagonal_"+name).defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),"Missing diagonal tool on "+name);
            }
        }
        h.assertTrue(walls>=4,"Missing ashlar walls");
        h.succeed();
    }
}
