package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.ZeroWorks.*;
import static io.github.jimbozoomer.jugcraft.space.MarsGameTests.touch;

public final class MarsStudioGameTests {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static void use(ServerPlayer p,BlockPos at,ItemStack stack){
        p.setItemInHand(HAND,stack);
        p.gameMode.useItemOn(p,p.level(),stack,HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
    }
    private static void visit(ServerPlayer p,ServerLevel w,BlockPos at){
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+.5,java.util.Set.of(),0,0,true);
    }
    @GameTest public void separateSurveySites(GameTestHelper h){
        var plan=ZeroDepot.plan();
        for(int spacing:new int[]{12,13,24,64}){
            var grid=new CanalSites(1,true,spacing);
            var c=ZeroSites.nearest(grid,BlockPos.ZERO);
            h.assertTrue(ZeroSites.nearest(grid,ZeroSites.mast(c)).equals(c),"Mast resolves to own site");
            for(int seed=0;seed<18;seed++)for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
                var town=grid.center(seed,i,j);
                var zero=ZeroSites.nearest(grid,town);
                var city=CanalPlan.get(CanalSites.variant(seed,town));
                for(int x=-43;x<=43;x++)for(int z=-25;z<=25;z++){
                    int dx=x+zero.getX()-town.getX(),dz=z+zero.getZ()-town.getZ();
                    if(Math.abs(dx)>80 || Math.abs(dz)>70)continue;
                    if(plan.weight(x,z)>0 && city.weight(dx,dz)>0)throw new AssertionError("Overlapping terraces "+town+" "+zero);
                }
            }
        }
        h.succeed();
    }

    @GameTest public void twoVoices(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var w=p.level();
        var table=h.absolutePos(new BlockPos(1,2,1));
        var moon=table.east();
        var sea=table.west();
        w.setBlockAndUpdate(table,ShoreReply.TABLE.defaultBlockState());
        w.setBlockAndUpdate(sea,TideArchive.RECORD.defaultBlockState());
        w.setBlockAndUpdate(moon,LunarArchive.BOXES[2].defaultBlockState());
        use(p,table,new ItemStack(LunarArchive.BOXES[0]));
        touch(p,table);
        h.assertTrue(!p.getInventory().contains(ShoreReply.CHART.getDefaultInstance()),"One song is insufficient");
        use(p,table,new ItemStack(TideArchive.RECORD));
        h.assertTrue(p.getMainHandItem().is(TideArchive.RECORD.asItem()) && p.getInventory().countItem(ShoreReply.CHART)==1,
                "Both voices open the chart without consuming the record");
        touch(p,table);
        h.assertTrue(p.getInventory().countItem(ShoreReply.CHART)==1,"Only one free copy");
        use(p,table,new ItemStack(Items.PAPER,2));
        h.assertTrue(p.getMainHandItem().getCount()==1 && p.getInventory().countItem(ShoreReply.CHART)==2,"Copy with paper");
        use(p,moon,new ItemStack(TideArchive.RECORD));
        use(p,sea,new ItemStack(LunarArchive.BOXES[1]));
        h.assertTrue(p.getInventory().countItem(ShoreReply.TABLE.asItem())==1 && p.getMainHandItem().is(LunarArchive.BOXES[1].asItem()),
                "Either pairing order works and only the first grants a projector");
        h.succeed();
    }

    private static BlockPos pin(ServerPlayer p,boolean sneak){
        p.setShiftKeyDown(sneak);
        try{
            var item=p.getMainHandItem();
            item.getItem().use(p.level(),p,HAND);
            return BlockPos.of(item.get(DataComponents.CUSTOM_DATA).copyTag().getLong("station_zero").orElseThrow());
        }finally{p.setShiftKeyDown(false);}
    }

    @GameTest public void followTheSurvey(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var p=TestPlayers.survivor(h);
        var home=p.level();
        var back=p.blockPosition();
        try{
            visit(p,w,new BlockPos(0,120,0));
            p.setItemInHand(HAND,new ItemStack(ShoreReply.CHART));
            var c=ZeroSites.find(w,p.blockPosition(),null);
            boolean loaded=w.hasChunkAt(c);
            h.assertTrue(pin(p,false).equals(c) && w.hasChunkAt(c)==loaded,"No remote loads when plotting");
            visit(p,w,c.offset(-18,1,17));
            h.assertTrue(pin(p,false).equals(c) && !pin(p,true).equals(c),"Pin holds on arrival until replotted");
            p.setItemInHand(HAND,ItemStack.EMPTY);
            int checked=0;
            for(int x=-39;x<=39;x++)for(int z=-20;z<=20;z++){
                var column=ZeroDepot.plan().column(x,z);
                if(column==null)continue;
                for(var cell:column.entrySet()){
                    var q=c.offset(x,cell.getKey(),z);
                    if(!w.getBlockState(q).is(cell.getValue().getBlock()))
                        throw new AssertionError("Studio at "+q.subtract(c)+" expected "+cell.getValue()+" got "+w.getBlockState(q));
                    checked++;
                }
            }
            var marker=c.offset(-20,1,10);
            w.setBlockAndUpdate(marker,Blocks.DIAMOND_BLOCK.defaultBlockState());
            touch(p,ZeroSites.mast(c));
            for(var q:curtain(c))h.assertTrue(q.equals(marker) ? w.getBlockState(q).is(Blocks.DIAMOND_BLOCK) : w.isEmptyBlock(q),
                    "Gust only removes wind crust");
            MarketWalk.walk(h,w,c.offset(-18,0,17),c.offset(-20,0,6),c.offset(-29,0,5),c.offset(-16,0,-8),
                    c.offset(-14,-10,-6),c.offset(20,-10,-6),c.offset(25,-17,16));
            for(int k=0;k<3;k++){
                var q=reel(c,k);
                visit(p,w,q.offset(0,-1,k==2 ? -1 : 1));
                touch(p,q);
                touch(p,q);
                var offers=new net.minecraft.world.item.trading.MerchantOffers();
                PortKeepsakes.offers(p,offers);
                h.assertTrue(offers.size()==(k==2 ? 2 : 0),"All three originals unlock the pilot orders");
                h.assertTrue(p.getInventory().countItem(REELS[k].asItem())==1 && p.getInventory().countItem(PRINTS[k].asItem())==1,
                        "One souvenir pair per visitor "+k);
                use(p,q,new ItemStack(Items.PAPER,2));
                h.assertTrue(p.getMainHandItem().getCount()==1 && p.getInventory().countItem(PRINTS[k].asItem())==2,
                        "Make another print without losing the reel");
                p.setItemInHand(HAND,ItemStack.EMPTY);
            }
            System.out.println("Station Zero matched "+checked+" planned blocks. Footway and all three reels passed.");
        }finally{visit(p,home,back);}
        h.succeed();
    }
}
