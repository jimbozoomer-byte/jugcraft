package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import static io.github.jimbozoomer.jugcraft.space.GlassCut.*;

public final class MarsCutGameTests {
    @GameTest public void separateSkirts(GameTestHelper h){
        var plan=CutPlan.get();
        // Bound the extreme north and south rows, including the special
        // first port. Every intervening spacing only increases the gap.
        for(int spacing:new int[]{12,13,14,24,64}){
            var grid=new CanalSites(1,true,spacing);
            var c=nearest(grid,BlockPos.ZERO);
            h.assertTrue(nearest(grid,landing(c)).equals(c),"Chart points into its own cell");
            for(int seed=0;seed<64;seed++){
                for(int i=-1;i<=0;i++)for(int j=-1;j<=0;j++){
                    var port=grid.center(seed,i,j);
                    int gap=port.getZ()-c.getZ();
                    h.assertTrue(gap>=93 || gap<=-85,"Town skirt crossed the Cut "+gap);
                }
            }
            var zero=ZeroSites.nearest(grid,c);
            h.assertTrue(Math.abs(c.getX()-zero.getX())>110,"Studio skirts overlap");
        }
        for(int k=0;k<3;k++)for(int x=-80;x<=76;x++){
            var town=CanalPlan.get(k);
            h.assertTrue(town.weight(x,61)==0 && town.weight(x,-70)==0,"Check actual city limits");
        }
        h.assertTrue(plan.weight(0,24)==0 && plan.weight(59,0)==0,"Narrow terrace remains inside bounds");
        h.succeed();
    }

    @GameTest public void bothRoutes(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var c=MarsDestination.CUT.find(w,BlockPos.ZERO,null);
        var next=MarsDestination.CUT.find(w,BlockPos.ZERO,c);
        h.assertTrue(c!=null && next!=null && !next.equals(c),"A second chart can skip the first site");
        int checked=0;
        for(int x=-54;x<=54;x++)for(int z=-19;z<=19;z++){
            var column=CutPlan.get().column(x,z);
            if(column==null)continue;
            for(var cell:column.entrySet()){
                var q=c.offset(x,cell.getKey(),z);
                var actual=w.getBlockState(q);
                if(!actual.is(cell.getValue().getBlock()))
                    throw new AssertionError("Cut at "+q.subtract(c)+" expected "+cell.getValue()+" got "+actual);
                checked++;
            }
        }
        MarketWalk.walk(h,w,c.offset(0,0,-6),landing(c).below(),c.offset(30,0,-10),
                c.offset(-42,-7,-6),c.offset(-18,-5,10),c.offset(18,-5,10),c.offset(-20,-17,-3),
                RedArchive.hall(c).below(),RedArchive.voice(RedArchive.hall(c)).south().below());
        h.assertTrue(w.getBlockState(shop(c).below()).is(Mars.SUN),"Shop survives generation");
        h.assertTrue(Martian.stock(false).stream().anyMatch(o->o.getResult().is(CHART)),"Buy route from quay");
        h.assertTrue(wares().stream().anyMatch(o->o.getResult().is(GLASS.asItem())),"Bulk pressure glass");
        var p=TestPlayers.survivor(h);
        var home=p.level();
        var back=p.blockPosition();
        try{
            var tree=c.offset(-35,-6,-13);
            p.teleportTo(w,tree.getX()+1,tree.getY(),tree.getZ()+1,java.util.Set.of(),0,0,true);
            for(int i=0;i<2;i++)MarsGameTests.touch(p,tree);
            h.assertTrue(p.getInventory().countItem(WindPalm.DATE.asItem())==3,"Harvest only once at low tide");
            var gate=c.offset(-33,-7,-12);
            MarsGameTests.touch(p,gate);
            MarsGameTests.touch(p,tree.above());
            h.assertTrue(w.getBlockState(tree.above(2)).equals(WindPalm.part(WindPalm.FRUIT)),"New fruit on flood");
            MarsGameTests.touch(p,tree);
            h.assertTrue(p.getInventory().countItem(WindPalm.DATE.asItem())==3,"No second crop while flooded");
            MarsGameTests.touch(p,gate);
            MarsGameTests.touch(p,tree.above(2));
            h.assertTrue(p.getInventory().countItem(WindPalm.DATE.asItem())==6,"Harvest again after draining");
            w.setBlockAndUpdate(tree,WindPalm.part(WindPalm.SHOOT));
            w.removeBlock(tree.above(2),false);
            w.setBlockAndUpdate(tree.above(),Blocks.GLASS.defaultBlockState());
            MarsGameTests.touch(p,gate);
            MarsGameTests.touch(p,tree);
            h.assertTrue(w.getBlockState(tree.above()).is(Blocks.GLASS),"Cannot grow through an obstruction");
            w.removeBlock(tree.above(),false);
            MarsGameTests.touch(p,tree);
            h.assertTrue(w.getBlockState(tree.above(2)).equals(WindPalm.part(WindPalm.FRUIT)),"Shoot unfurls with space");
            var bed=c.offset(-20,-16,0);
            p.teleportTo(w,bed.getX()-1,bed.getY(),bed.getZ()-1,java.util.Set.of(),0,0,true);
            MarsGameTests.touch(p,bed.west().below());
            MarsGameTests.touch(p,bed.west().below());
            h.assertTrue(w.getEntity(MirrorBeetle.id(bed)) instanceof MirrorBeetle,"Generated nursery sends a live pollinator");
        }finally{p.teleportTo(home,back.getX(),back.getY(),back.getZ(),java.util.Set.of(),0,0,true);}
        System.out.println("Glass crossing matched "+checked+" planned cells. Both walking routes passed.");
        h.succeed();
    }

    static void use(ServerPlayer p,Sailback a,ItemStack stack,boolean sneak){
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        p.setShiftKeyDown(sneak);
        try{a.mobInteract(p,InteractionHand.MAIN_HAND);}
        finally{p.setShiftKeyDown(false);}
    }

    @GameTest public void twoDrovers(GameTestHelper h){
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var q=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(1,2,1));
        var a=Sailback.TYPE.create(w,EntitySpawnReason.COMMAND);
        a.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
        w.addFreshEntity(a);
        for(var who:new ServerPlayer[]{p,q})who.teleportTo(a.getX(),a.getY(),a.getZ()+1);
        use(p,a,new ItemStack(MirrorBasin.FRUIT,2),false);
        h.assertTrue(p.getMainHandItem().getCount()==1,"One Glass Fig bonds an adult");
        use(p,a,new ItemStack(Items.CHEST),false);
        h.assertTrue(p.getMainHandItem().isEmpty() && a.packed(),"A real chest supplies the baskets");
        use(p,a,ItemStack.EMPTY,true);
        h.assertTrue(a.follows(p) && !a.follows(q),"Only trail the keeper");
        use(p,a,ItemStack.EMPTY,false);
        h.assertTrue(p.containerMenu instanceof ChestMenu,"Keeper can open panniers");
        var bag=p.containerMenu.getSlot(0).container;
        h.assertTrue(a.cargoLevel()==0,"Empty baskets show the lining");
        bag.setItem(19,new ItemStack(Items.EMERALD,7));
        h.assertTrue(a.cargoLevel()==1,"Show a wrapped roll for a light load");
        for(int i=0;i<13;i++)bag.setItem(i,new ItemStack(Items.APPLE));
        h.assertTrue(a.cargoLevel()==2,"Add a parcel at fourteen occupied slots");
        for(int i=0;i<13;i++)bag.removeItem(i,1);
        h.assertTrue(a.cargoLevel()==1,"Unloading hides the parcel");
        p.closeContainer();
        use(q,a,ItemStack.EMPTY,false);
        h.assertTrue(!(q.containerMenu instanceof ChestMenu) && !bag.stillValid(q),"Second visitor cannot access freight");
        use(p,a,new ItemStack(Items.SHEARS),true);
        h.assertTrue(a.packed() && bag.stillValid(p),"Cannot release a loaded pack animal");
        p.teleportTo(a.getX()+10,a.getY(),a.getZ());
        h.assertTrue(!bag.stillValid(p),"Moving away invalidates menu");
        p.teleportTo(a.getX(),a.getY(),a.getZ()+1);
        bag.removeItemNoUpdate(19);
        h.assertTrue(a.cargoLevel()==0,"Taking the last stack clears the rolls");
        use(p,a,new ItemStack(Items.SHEARS),true);
        h.assertTrue(!a.packed() && !a.follows(p) && p.getInventory().countItem(Items.CHEST)==1,"Return one empty chest");
        use(q,a,new ItemStack(MirrorBasin.FRUIT),false);
        use(q,a,new ItemStack(Items.CHEST),false);
        h.assertTrue(bag.stillValid(q) && !bag.stillValid(p),"Can change keeper after release");
        var young=a.getBreedOffspring(w,a);
        h.assertTrue(young!=null && !young.packed() && a.isFood(new ItemStack(CanalFarm.FIG)),"Calf cannot inherit cargo");
        bag.setItem(26,new ItemStack(Items.EMERALD,7));
        a.kill(w);
        int count=w.getEntitiesOfClass(ItemEntity.class,a.getBoundingBox().inflate(3)).stream()
                .map(ItemEntity::getItem).filter(i->i.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(count==7 && bag.isEmpty() && !bag.stillValid(q),"Freight drops once on death");
        h.succeed();
    }

    @GameTest(maxTicks=100) public void shyFamily(GameTestHelper h){
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(1,2,1));
        p.teleportTo(at.getX()+1,at.getY(),at.getZ()+1);
        var den=(ShellDen)ShellDen.DEN;
        w.setBlockAndUpdate(at,den.defaultBlockState());
        MarsGameTests.touch(p,at);
        h.assertTrue(w.getBlockState(at).getValue(ShellDen.PHASE)==ShellDen.LOOKING,"Tap wakes family");
        p.setShiftKeyDown(true);
        den.stepOn(w,at,w.getBlockState(at),p);
        p.setShiftKeyDown(false);
        h.runAfterDelay(40,()->{
            var out=w.getBlockState(at);
            h.assertTrue(out.getValue(ShellDen.PHASE)==ShellDen.OUT,"Wait quietly for the parent");
            var grain=new ItemStack(CanalFarm.GRAIN,3);
            p.setItemInHand(InteractionHand.MAIN_HAND,grain);
            for(int i=0;i<2;i++)den.useItemOn(grain,out,w,at,p,InteractionHand.MAIN_HAND,null);
            h.assertTrue(grain.getCount()==2 && p.getInventory().countItem(MirrorBasin.POD)==1,
                    "Stale interaction cannot take a second pod");
            h.assertTrue(w.getBlockState(at).getValue(ShellDen.PHASE)==ShellDen.RESTING,"Retreat");
            var next=at.east();
            w.setBlockAndUpdate(next,out);
            den.stepOn(w,next,out,p);
            h.assertTrue(w.getBlockState(next).getValue(ShellDen.PHASE)==ShellDen.HIDING,"Noisy footstep");
            h.succeed();
        });
    }

    @GameTest public void redstonePipes(GameTestHelper h){
        var w=h.getLevel();
        var q=h.absolutePos(new BlockPos(1,2,1));
        w.setBlockAndUpdate(q,PIPE.defaultBlockState().setValue(ReedCarillon.NOTE,5));
        w.setBlockAndUpdate(q.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        var s=w.getBlockState(q);
        var on=net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;
        h.assertTrue(s.getValue(on) && s.getAnalogOutputSignal(w,q,Direction.NORTH)==6,"Powered pipe retains its tuning");
        w.removeBlock(q.east(),false);
        h.assertTrue(!w.getBlockState(q).getValue(on),"Ready for another pulse");
        h.succeed();
    }
}
