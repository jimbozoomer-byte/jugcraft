package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.RiverWork.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import static io.github.jimbozoomer.jugcraft.space.MarsSoundingGameTests.go;
import static io.github.jimbozoomer.jugcraft.space.MarsSoundingGameTests.touch;

public final class MarsPyramidGameTests {
    static BlockPos town(ServerLevel w,int k,int row){
        var grid=CanalSites.of(w);
        for(int x=1;x<1000;x++){
            var c=grid.center(w.getSeed(),x,row);
            if(CanalSites.variant(w.getSeed(),c)==k)return c;
        }
        throw new AssertionError("No port "+k);
    }
    private static void load(ServerLevel w,BlockPos c){
        for(int x=-24;x<=24;x+=8)for(int z=-48;z<=16;z+=8)w.getChunkAt(c.offset(x,0,z));
    }
    private static void stand(ExpeditionPath path,BlockPos q){
        path.walk(q,v->BlockPos.containing(v).equals(q));
    }
    private static void use(ServerPlayer p,ExpeditionPath path,BlockPos q){
        var hit=path.reach(q);
        var result=p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),MAIN_HAND,hit);
        if(!result.consumesAction())throw new AssertionError("No interaction at "+q);
    }
    private static int count(ServerPlayer p,net.minecraft.world.level.ItemLike item){
        return p.getInventory().countItem(item.asItem());
    }
    private static void hold(ServerPlayer p,Item item){
        MarsFirstFlightGameTests.hold(p,item);
    }
    @GameTest public void surveyPointsToNearestJobsWithoutLoadingTerrain(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var grid=CanalSites.of(w);
        int loaded=w.getChunkSource().getLoadedChunksCount();
        for(int i:new int[]{-223,0,117}){
            var at=grid.center(w.getSeed(),i,-i).offset(-97,83,109);
            var jobs=grid.jobs(w,at);
            for(int k=0;k<3;k++){
                var c=jobs[k];
                if(c==null || CanalSites.variant(w.getSeed(),c)!=k || !PortHistory.plan(w,c).regional())
                    throw new AssertionError("Missing regional destination "+k);
                for(int x=i-6;x<=i+6;x++)for(int z=-i-6;z<=-i+6;z++){
                    var other=grid.center(w.getSeed(),x,z);
                    if(CanalSites.variant(w.getSeed(),other)==k && PortHistory.plan(w,other).regional()
                            && other.distSqr(at)<c.distSqr(at))throw new AssertionError("Closer port "+other);
                }
            }
        }
        for(var c:new CanalSites(1,false,24).jobs(w,BlockPos.ZERO))
            if(c!=null)throw new AssertionError("Disabled towns must stay hidden");
        if(w.getChunkSource().getLoadedChunksCount()!=loaded)throw new AssertionError("Survey loaded remote terrain");
        h.succeed();
    }

    @GameTest public void publicStreetsBeforeArchive(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var p=TestPlayers.survivor(h);
        var home=p.level();var back=p.blockPosition();
        try{
            for(int k=0;k<3;k++){
                var c=town(w,k,104);
                go(p,w,c.above());load(w,c);
                var path=new ExpeditionPath(p);
                stand(path,c.offset(EchoRooms.ENTRY[k]));
                switch(k){
                    case 0 -> {
                        var q=c.offset(EchoRooms.SALT);
                        use(p,path,q);
                        h.assertTrue(count(p,SALT)==2 && w.getBlockState(q).getValue(CRUST)==0,"Harvest a grown pan");
                        for(int i=0;i<2;i++)w.getBlockState(q).randomTick(w,q,w.getRandom());
                        h.assertTrue(w.getBlockState(q).getValue(CRUST)==2,"Regrow above saltstone");
                        var at=Martian.post(c,true);
                        path.walk(at,v->v.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(at))<=6);
                        var grower=Martian.GROWER.create(w,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                        grower.chartHome(c);
                        grower.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(at),90,0);
                        hold(p,SALT);
                        grower.mobInteract(p,MAIN_HAND);
                        grower.mobInteract(p,MAIN_HAND);
                        h.assertTrue(count(p,SALT)==0 && count(p,Mars.LAMP)==4,"The second rose earns lamps");
                    }
                    case 1 -> {
                        for(var q:EchoRooms.BALES)use(p,path,c.offset(q));
                        h.assertTrue(count(p,ROLL)==6,"Each wreck pays a share");
                        hold(p,ROLL);
                        var q=c.offset(EchoRooms.STALL);
                        use(p,path,q);
                        use(p,path,q);
                        h.assertTrue(w.getBlockState(q).getValue(MENDED) && count(p,ROLL)==4
                            && count(p,BridgeSail.CLOTH)==6,"Repair and supply a spare");
                    }
                    case 2 -> {
                        var q=c.offset(EchoRooms.HORN);
                        use(p,path,q);
                        use(p,path,q);
                        h.assertTrue(w.getBlockState(q).getValue(BAR)==1,"One shared concert");
                        for(int i=0;i<12;i++)w.getBlockState(q).tick(w,q,w.getRandom());
                        h.assertTrue(w.getBlockState(q).getValue(BAR)==0,"Concert comes to rest");
                    }
                }
                h.assertTrue(count(p,TempleOrrery.GIFTS[k])==1,"One local miniature "+k);
                h.assertTrue(!w.getBlockState(TideArchive.seal(c)).getValue(TideArchive.ANSWERED),"Archive independent");
                stand(path,c.above());
                // The second way up and back meets the public sanctuary.
                if(k==0){
                    stand(path,c.offset(10,13,-20));
                    stand(path,c.offset(6,7,-32));
                }else if(k==1){
                    stand(path,c.offset(1,15,-20));
                    stand(path,c.offset(11,15,-26));
                    stand(path,c.offset(9,7,-34));
                }
                stand(path,c.above());
                p.getInventory().clearContent();
                new MarsJourneyGameTests().fromPlaza(p);
                h.assertTrue(w.getBlockState(TideArchive.seal(c)).getValue(TideArchive.ANSWERED),"Old archive route "+k);
                p.getInventory().clearContent();
            }
        }finally{go(p,home,back);}
        h.succeed();
    }

    @GameTest public void publicArtAndHomeTiles(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var p=TestPlayers.survivor(h);
        var home=p.level();var back=p.blockPosition();
        try{
            for(int k=0;k<3;k++){
                var c=town(w,k,112);
                go(p,w,c.above());load(w,c);
                var q=c.offset(EchoRooms.WALL[k]).above();
                var mural=TempleCraft.mask(3+k,4);
                h.assertTrue(w.getBlockState(q)==mural,"Painted centre of mural "+k);
                touch(p,q,false);
                h.assertTrue(w.getBlockState(q)==mural,"Reading must preserve the public image");
                var blank=TempleCraft.FACE.defaultBlockState();
                w.setBlockAndUpdate(q,blank);
                touch(p,q,false);
                h.assertTrue(w.getBlockState(q)==blank,"Reading cannot overwrite a custom tile");
                touch(p,q,true);
                h.assertTrue(w.getBlockState(q)==mural,"Restore the local panel by sneaking");
                var workshop=c.offset(75,12,0);
                w.setBlockAndUpdate(workshop,blank);
                touch(p,workshop,false);
                touch(p,workshop,true);
                h.assertTrue(w.getBlockState(workshop)==TempleCraft.mask(1,1),"Free painting outside the mural");
            }
        }finally{go(p,home,back);}
        h.succeed();
    }

    @GameTest public void sharesAndFullPacks(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var a=TestPlayers.survivor(h);var b=TestPlayers.survivor(h);
        var home=a.level();var back=a.blockPosition();
        try{
            var c=town(w,1,106);
            go(a,w,c.above());go(b,w,c.above());load(w,c);
            var bale=c.offset(EchoRooms.BALES.getFirst());
            var copy=c.offset(2,1,2);
            w.setBlockAndUpdate(copy,BALE.defaultBlockState());
            touch(a,copy,false);
            h.assertTrue(count(a,ROLL)==0,"Display copies never mint cargo");
            for(int i=0;i<36;i++)a.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
            touch(a,bale,false);
            h.assertTrue(GuildLedger.of(w).flags(account(a,c))==0,"No lost share with a full pack");
            a.getInventory().clearContent();
            touch(a,bale,false);
            w.removeBlock(bale,false);
            w.setBlockAndUpdate(bale,BALE.defaultBlockState());
            touch(a,bale,false);touch(b,bale,false);
            h.assertTrue(count(a,ROLL)==2 && count(b,ROLL)==2,"Replacement preserves both shares");
            var q=c.offset(EchoRooms.STALL);
            for(var visitor:new ServerPlayer[]{a,b}){
                hold(visitor,ROLL);
                go(visitor,w,c.above());
                use(visitor,new ExpeditionPath(visitor),q);
                h.assertTrue(count(visitor,TempleOrrery.GIFTS[1])==1,"Repair and spare both earn a first gift");
            }
            var stage=town(w,2,107);
            var horn=stage.offset(EchoRooms.HORN);
            load(w,stage);
            for(int i=0;i<36;i++)a.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
            touch(a,horn,false);
            h.assertTrue(GuildLedger.of(w).flags(account(a,stage))==0,"Keep a programme until there is space");
            a.getInventory().clearContent();
            touch(a,horn,false);touch(a,horn,false);touch(b,horn,false);
            h.assertTrue(count(a,TempleOrrery.GIFTS[2])==1 && count(b,TempleOrrery.GIFTS[2])==1,"Join a show mid-song");
        }finally{go(a,home,back);go(b,home,back);}
        h.succeed();
    }
}
