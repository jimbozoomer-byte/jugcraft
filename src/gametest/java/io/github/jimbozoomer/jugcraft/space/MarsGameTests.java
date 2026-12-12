package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import net.minecraft.gametest.framework.GameTestHelper;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

public final class MarsGameTests {
    @GameTest public void surveysAndTerraces(GameTestHelper h){
        for(int k=0;k<3;k++)h.assertTrue(CanalPlan.get(k).column(0,0).get(0).is(SUN),"Survey plaza");
        for(int k=0;k<3;k++)for(int i=0;i<3;i++){
            var plan=CanalPlan.get(k);
            var pos=TideArchive.wall(BlockPos.ZERO,i);
            var mark=plan.column(pos.getX(),pos.getZ()).get(pos.getY());
            h.assertTrue(mark.is(TideArchive.TABLET) && mark.getValue(TideArchive.MARK)==TideArchive.clue(k,i),"Readable inscription "+k+"/"+i);
        }
        for(int spacing:new int[]{12,24,64}){
            var grid=new CanalSites(1,true,spacing);
            int step=spacing*16;
            for(int seed=0;seed<30;seed++)for(int i=-3;i<=3;i++)for(int j=-2;j<=2;j++){
                var c=grid.center(seed,i,j);
                for(int x:new int[]{-68,68})for(int z:new int[]{-68,68})
                    h.assertTrue(grid.nearest(seed,c.offset(x,0,z)).equals(c),"One site across the entire skirt");
                var p=new BlockPos(i*step+step/3,64,j*step-step/3);
                double distance=grid.nearest(seed,p).distSqr(p);
                for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++)
                    h.assertTrue(grid.center(seed,i+a,j+b).distSqr(p)>=distance,"Closest survey across negative boundaries");
            }
        }
        h.succeed();
    }
    @GameTest public void aFullSeasonAwayFromMars(GameTestHelper h){
        var w=h.getLevel();
        var at=h.absolutePos(BlockPos.ZERO).atY(208);
        var p=TestPlayers.survivor(h);
        p.teleportTo(at.getX()+.5,209,at.getZ()+2.5);
        var fig=(Crop)CACTUS;
        var reed=(Crop)REED;
        var a=at.east().north().above();
        var b=at.east().south().above();
        try{
            w.setBlockAndUpdate(at,GATE.defaultBlockState());
            w.setBlockAndUpdate(at.east(),CHANNEL.defaultBlockState());
            w.setBlockAndUpdate(at.east(2),CHANNEL.defaultBlockState());
            w.setBlockAndUpdate(at.east(2).south(),CHANNEL.defaultBlockState());
            w.setBlockAndUpdate(at.below(),CHALK.defaultBlockState());
            h.assertTrue(!operate(p,at),"No saltstone pumping off Mars");
            w.setBlockAndUpdate(at.below(),Blocks.WATER.defaultBlockState());
            w.setBlockAndUpdate(a.below(),CHALK.defaultBlockState());
            w.setBlockAndUpdate(b.below(),OCHRE.defaultBlockState());
            w.setBlockAndUpdate(a,fig.defaultBlockState());
            w.setBlockAndUpdate(b,reed.defaultBlockState());
            h.assertTrue(fig.advance(w,a,w.getBlockState(a)),"Cactus starts dry");
            h.assertTrue(!reed.advance(w,b,w.getBlockState(b)),"Reed waits for flood");
            h.assertTrue(operate(p,at) && w.getBlockState(at.east(2).south()).getValue(WET),"Flood reaches corner");
            h.assertTrue(fig.advance(w,a,w.getBlockState(a)),"Cactus flowers");
            h.assertTrue(reed.advance(w,b,w.getBlockState(b)) && reed.advance(w,b,w.getBlockState(b)),"Reed grows twice");
            h.assertTrue(!fig.advance(w,a,w.getBlockState(a)) && !reed.advance(w,b,w.getBlockState(b)),"Drain before picking");
            w.removeBlock(at.below(),false);
            h.assertTrue(operate(p,at),"Draining needs no source");
            h.assertTrue(fig.advance(w,a,w.getBlockState(a)) && reed.advance(w,b,w.getBlockState(b)),"Ripe after drain");
            var hit=new BlockHitResult(Vec3.atCenterOf(a),Direction.UP,a,false);
            var ripe=w.getBlockState(a);
            fig.useWithoutItem(ripe,w,a,p,hit);
            fig.useWithoutItem(ripe,w,a,p,hit);
            h.assertTrue(p.getInventory().countItem(FIG)==2 && w.getBlockState(a).getValue(AGE)==0,"One harvest for duplicate clicks");
            w.removeBlock(at.east(),false);
            h.assertTrue(!fig.advance(w,a,w.getBlockState(a)),"Bare soil is not an irrigated bed");
        }finally{
            for(int x=0;x<=2;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)w.removeBlock(at.offset(x,y,z),false);
        }
        h.succeed();
    }
    @GameTest(maxTicks=260)
    public void aFlockFollowsTheEbb(GameTestHelper h){
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var gate=h.absolutePos(BlockPos.ZERO).atY(184);
        var bank=gate.east();
        var target=bank.above();
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        p.teleportTo(gate.getX()+.5,185,gate.getZ()+3.5);
        for(int x=-3;x<=5;x++)for(int z=-3;z<=4;z++)w.setBlockAndUpdate(gate.offset(x,0,z),ADOBE.defaultBlockState());
        w.setBlockAndUpdate(gate,GATE.defaultBlockState());
        w.setBlockAndUpdate(gate.below(),Blocks.WATER.defaultBlockState());
        for(var dir:Direction.values())if(dir!=Direction.UP)w.setBlockAndUpdate(gate.below().relative(dir),ADOBE.defaultBlockState());
        w.setBlockAndUpdate(bank,CHANNEL.defaultBlockState());
        var bird=CanalChicken.TYPE.create(w,net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        bird.snapTo(target.getX()+.5,target.getY(),target.getZ()+.5,0,0);
        h.assertTrue(w.addFreshEntity(bird),"Adult in run");
        h.assertTrue(operate(p,gate) && operate(p,gate),"First ebb");
        h.runAfterDelay(25,()->{
            h.assertTrue(bird.pecking() && !bird.ready(),"Foraging takes time");
            h.assertTrue(operate(p,gate),"Flood interrupts foraging");
        });
        h.runAfterDelay(40,()->{
            h.assertTrue(!bird.pecking() && !bird.ready(),"No eggs on reflood");
            bird.snapTo(target.getX()+.5,target.getY(),target.getZ()+.5,0,0);
            h.assertTrue(operate(p,gate),"Second ebb");
        });
        h.runAfterDelay(160,()->{
            h.assertTrue(bird.ready(),"Four seconds of pecking");
            p.setItemInHand(hand,net.minecraft.world.item.ItemStack.EMPTY);
            bird.mobInteract(p,hand);
            bird.mobInteract(p,hand);
            h.assertTrue(!bird.ready() && p.getInventory().countItem(CanalChicken.EGG)==1,"One egg");
            var egg=p.getInventory().removeItem(p.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(CanalChicken.EGG)),1);
            p.setItemInHand(hand,egg);
            var floor=gate.west(2);
            var hit=new BlockHitResult(Vec3.atCenterOf(floor),Direction.UP,floor,false);
            var ctx=new net.minecraft.world.item.context.UseOnContext(p,hand,hit);
            w.setBlockAndUpdate(floor.above(),Blocks.STONE.defaultBlockState());
            CanalChicken.EGG.useOn(ctx);
            h.assertTrue(!egg.isEmpty(),"An obstructed nest keeps the egg");
            w.removeBlock(floor.above(),false);
            CanalChicken.EGG.useOn(ctx);
            var chicks=w.getEntitiesOfClass(CanalChicken.class,new net.minecraft.world.phys.AABB(floor.above()),CanalChicken::isBaby);
            h.assertTrue(egg.isEmpty() && chicks.size()==1 && chicks.getFirst().isFood(new net.minecraft.world.item.ItemStack(GRAIN)),"Hatch and feed");
            chicks.getFirst().discard();
            bird.discard();
            w.removeBlock(gate.below(),false);
            for(var dir:Direction.values())if(dir!=Direction.UP)w.removeBlock(gate.below().relative(dir),false);
            for(int x=-3;x<=5;x++)for(int z=-3;z<=4;z++)w.removeBlock(gate.offset(x,0,z),false);
            h.succeed();
        });
    }

    private static void shrine(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,BlockPos c){
        var w=p.level();
        var eye=TideArchive.seal(c);
        p.teleportTo(eye.getX()+.5,eye.getY()+1,eye.getZ()+1.5);
        h.assertTrue(!TideArchive.answer(p,eye),"The default dials cannot solve the temple");
        h.assertTrue(!TideArchive.collect(p,TideArchive.record(c)),"Burrowing cannot claim the unsolved gift");
        for(int i=0;i<3;i++){
            var source=w.getBlockState(TideArchive.wall(c,2-i));
            var at=TideArchive.dial(c,i);
            var block=(TideArchive.Glyph)TideArchive.DIAL;
            for(int j=0;j<source.getValue(TideArchive.MARK);j++)
                block.useWithoutItem(w.getBlockState(at),w,at,p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
        }
        var obstruction=TideArchive.door(c,2);
        w.setBlockAndUpdate(obstruction,Blocks.DIAMOND_BLOCK.defaultBlockState());
        h.assertTrue(!TideArchive.answer(p,eye) && w.getBlockState(obstruction).is(Blocks.DIAMOND_BLOCK)
                && w.getBlockState(TideArchive.door(c,0)).is(TideArchive.DOOR),"A foreign block stops the whole shutter");
        w.setBlockAndUpdate(obstruction,TideArchive.DOOR.defaultBlockState());
        h.assertTrue(TideArchive.answer(p,eye),"Correct upstream order");
        for(int i=0;i<3;i++)h.assertTrue(w.isEmptyBlock(TideArchive.door(c,i)),"Passage clear");
        int side=CanalSites.variant(w.getSeed(),c)==1 ? -1 : 1;
        for(int n=0;n<=11;n++)headroom(h,w,c.offset(0,7-n+(n==0 ? 0 : 1),-35-n));
        for(int x=1;x<=6;x++)headroom(h,w,c.offset(side*x,-4,-46));
        for(int z=-45;z<=-31;z++)headroom(h,w,c.offset(side*6,-4,z));
        var record=TideArchive.record(c);
        p.teleportTo(record.getX()+.5,record.getY(),record.getZ()+1.5);
        h.assertTrue(TideArchive.collect(p,record) && !TideArchive.collect(p,record),"Only one copy per site and visitor");
        for(var tile:TideArchive.MURAL)h.assertTrue(p.getInventory().countItem(tile.asItem())==1,"All six panels once");
        h.assertTrue(p.getInventory().countItem(TideArchive.RECORD.asItem())==1,"One memory stone");
    }
    private static void headroom(GameTestHelper h,net.minecraft.server.level.ServerLevel w,BlockPos floor){
        h.assertTrue(!w.getBlockState(floor).getCollisionShape(w,floor).isEmpty(),"Missing step "+floor);
        for(int y=1;y<=2;y++)h.assertTrue(w.isEmptyBlock(floor.above(y)),"Blocked headroom "+floor.above(y));
    }
    @GameTest public void lettersAndSharedMeals(GameTestHelper h){
        var milk=Lunaryan.stock(Lunaryan.Role.DAIRY,LunarDistricts.Kind.MILK);
        h.assertTrue(milk.stream().anyMatch(o->o.getResult().is(FarmLetters.ORCHARD)
                && o.getCostA().is(MoonDairy.CREAM.asItem()) && o.getCostA().getCount()==1),"Milkglass recipe exchange");
        h.assertTrue(Martian.stock(true).stream().anyMatch(o->o.getResult().is(FarmLetters.QUAY)
                && o.getCostA().is(GRAIN) && o.getCostA().getCount()==2),"Grower recipe exchange");
        var p=TestPlayers.survivor(h);
        var w=h.getLevel();
        var at=h.absolutePos(BlockPos.ZERO).atY(222);
        p.teleportTo(at.getX()+.5,222,at.getZ()+1.5);
        try{
            w.setBlockAndUpdate(at.below(),ASHLAR.defaultBlockState());
            for(var meal:new net.minecraft.world.level.block.Block[]{FarmLetters.FIGS,FarmLetters.GRATIN}){
                w.setBlockAndUpdate(at,meal.defaultBlockState());
                touch(p,at);
                touch(p,at);
                h.assertTrue(w.isEmptyBlock(at) && p.getInventory().countItem(meal.asItem())==1,"One serving when taken");
            }
        }finally{
            w.removeBlock(at,false);
            w.removeBlock(at.below(),false);
        }
        h.succeed();
    }
    @GameTest public void canalLimitIsAtomic(GameTestHelper h){
        var w=h.getLevel();
        var base=h.absolutePos(BlockPos.ZERO).atY(225);
        var p=TestPlayers.survivor(h);
        p.teleportTo(base.getX()+.5,226,base.getZ()+.5);
        var cells=new java.util.ArrayList<BlockPos>();
        try{
            w.setBlockAndUpdate(base.below(),Blocks.WATER.defaultBlockState());
            for(int n=0;n<=LIMIT;n++){
                var pos=base.offset(n%13,0,n/13);
                cells.add(pos);
                w.setBlockAndUpdate(pos,(n==0 ? GATE : CHANNEL).defaultBlockState());
            }
            h.assertTrue(!operate(p,base),"Reject an oversized field");
            for(var pos:cells)h.assertTrue(!w.getBlockState(pos).getValue(WET),"No partial flood");
            w.removeBlock(cells.removeLast(),false);
            h.assertTrue(operate(p,base),"Exactly the limit works");
            for(var pos:cells)h.assertTrue(w.getBlockState(pos).getValue(WET),"Whole run is wet");
        }finally{
            w.removeBlock(base.below(),false);
            for(var pos:cells)w.removeBlock(pos,false);
        }
        h.succeed();
    }
    static void touch(net.minecraft.server.level.ServerPlayer p,BlockPos at){
        var w=p.level();
        var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false);
        w.getBlockState(at).useWithoutItem(w,p,hit);
    }
    private static BlockPos readChart(net.minecraft.server.level.ServerPlayer p,boolean sneak){
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        p.setShiftKeyDown(sneak);
        var chart=p.getItemInHand(hand);
        try{
            chart.getItem().use(p.level(),p,hand);
            return BlockPos.of(chart.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA)
                    .copyTag().getLong("martian_plaza").orElseThrow());
        }finally{p.setShiftKeyDown(false);}
    }
    @GameTest public void regionalVoyage(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var grid=CanalSites.of(w);
        var c=grid.nearest(w.getSeed(),BlockPos.ZERO);
        var p=TestPlayers.survivor(h);
        var home=p.level();
        var back=p.position();
        try{
            for(int k=0;k<3;k++){
                p.teleportTo(w,c.getX()+.5,c.getY()+1,c.getZ()+.5,java.util.Set.of(),0,0,true);
                var dest=RiverMarket.find(grid,w.getSeed(),c,k);
                h.assertTrue(dest!=null && !dest.equals(c) && CanalSites.variant(w.getSeed(),dest)==k,"Regional destination");
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,RiverMarket.CHARTS[k].getDefaultInstance());
                boolean loaded=w.hasChunkAt(dest);
                h.assertTrue(readChart(p,false).equals(dest) && w.hasChunkAt(dest)==loaded,"Bind without loading remote town");
                p.teleportTo(dest.getX()+.5,dest.getY()+1,dest.getZ()+.5);
                h.assertTrue(readChart(p,false).equals(dest),"Arriving keeps the same pin");
                h.assertTrue(!readChart(p,true).equals(dest),"Deliberate replot");
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
                var plan=CanalPlan.get(k);
                for(int x=-80;x<=80;x++)for(int z=-52;z<=44;z++){
                    var column=plan.column(x,z);
                    if(column==null)continue;
                    for(var e:column.entrySet()){
                        var pos=dest.offset(x,e.getKey(),z);
                        var actual=w.getBlockState(pos);
                        if(!actual.is(e.getValue().getBlock()))
                            throw new AssertionError("Region "+k+" at "+pos+" expected "+e.getValue()+" got "+actual);
                    }
                }
                MarketWalk.visit(h,p,dest,k);
                if(k==0){
                    var eye=FaceMesa.eye(dest);
                    for(int n=0;n<=14;n++)headroom(h,w,eye.offset(n,-Math.max(0,n-2),0));
                    p.teleportTo(eye.getX()+1.5,eye.getY()+1,eye.getZ()+.5);
                    touch(p,eye);
                    touch(p,eye);
                    touch(p,eye);
                    h.assertTrue(w.getBlockState(eye).getValue(SunsetGlass.LIGHT)==2,"Visitors can replay sunset");
                    h.assertTrue(p.getInventory().countItem(SunsetGlass.PRINT.asItem())==1,"Only one print at this site");
                    p.setShiftKeyDown(true);
                    touch(p,eye);
                    p.setShiftKeyDown(false);
                    h.assertTrue(w.getBlockState(eye).getValue(SunsetGlass.LIGHT)==1,"Step back from sunset");
                }
                if(k==2){
                    int[] pitches={0,2,3,5,7,10,12};
                    for(int i=0;i<7;i++)for(int j=0;j<7-i;j++){
                        var segment=dest.offset(24+i*2,2+j,-28);
                        h.assertTrue(w.getBlockState(segment).is(WindString.STRING)
                                && WindString.tone(w,segment)==pitches[i],"Every segment plays its course");
                    }
                }
            }
        }finally{p.teleportTo(home,back.x,back.y,back.z,java.util.Set.of(),0,0,true);}
        h.succeed();
    }
    @GameTest public void generatedPort(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var grid=CanalSites.of(w);
        h.assertTrue(grid.enabled() && Spaceflight.vacuum(w) && Port.at(w)==Port.MARS,"Active Mars");
        var c=grid.nearest(w.getSeed(),BlockPos.ZERO);
        var landing=Port.MARS.approach(w,BlockPos.ZERO);
        if(landing==null){
            int y=w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,0,0);
            System.out.println("Mars column y="+y+" top="+w.getBlockState(new BlockPos(0,y-1,0))+" at 60="+w.getBlockState(new BlockPos(0,60,0))+" border="+w.getWorldBorder().isWithinBounds(BlockPos.ZERO));
        }
        var plan=CanalPlan.get(CanalSites.variant(w.getSeed(),c));
        int count=0;
        for(int x=-80;x<=80;x++)for(int z=-52;z<=44;z++){
            var column=plan.column(x,z);
            if(column==null)continue;
            for(var entry:column.entrySet()){
                var pos=c.offset(x,entry.getKey(),z);
                var state=w.getBlockState(pos);
                if(!state.is(entry.getValue().getBlock()))
                    throw new AssertionError("Expected "+entry.getValue()+" at "+pos+", got "+state);
                count++;
            }
        }
        h.assertTrue(landing!=null,"Natural landing site");
        var p=TestPlayers.survivor(h);
        var home=p.level();
        var returnTo=p.position();
        var gate=c.offset(0,-1,6);
        try{
            p.teleportTo(w,c.getX()+.5,c.getY()+1,c.getZ()+5.5,java.util.Set.of(),0,0,true);
            h.assertTrue(!Martian.open(w,c),"Starts dry");
            h.assertTrue(operate(p,gate) && Martian.open(w,c),"The plaza sluice restores the entire quay");
            var deck=RiverMarket.berth(c);
            p.teleportTo(deck.getX()+.5,deck.getY()+1,deck.getZ()+.5);
            touch(p,deck);
            h.assertTrue(p.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu,"Wet berth trades");
            p.closeContainer();
            h.assertTrue(!w.getBlockState(c.offset(13,0,8)).getValue(WET),"Field stays separate");
            h.assertTrue(operate(p,gate) && !Martian.open(w,c),"Market closes again");
            touch(p,deck);
            h.assertTrue(p.containerMenu==p.inventoryMenu,"Dry berth refuses trade");
            shrine(h,p,c);
        }finally{
            p.teleportTo(home,returnTo.x,returnTo.y,returnTo.z,java.util.Set.of(),0,0,true);
        }
        h.assertTrue(count>10000,"Complete city");
        System.out.println("Martian survey matched "+count+" planned blocks at "+c);
        h.succeed();
    }
}
