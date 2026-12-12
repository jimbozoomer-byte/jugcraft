package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

public final class LunarGameTests {
    static BlockPos upper(ServerLevel w,Site site){
        var p=site.center();
        return p.atY(w.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ())-1);
    }
    static Site find(ServerLevel w,Kind k){
        var d=LunarDistricts.of(w);
        if(!d.enabled())throw new AssertionError("Missing district feature");
        for(int r=0;r<=4;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            if(Math.max(Math.abs(x),Math.abs(z))!=r)continue;
            var site=d.site(w.getSeed(),x,z);
            if(site.kind()!=k)continue;
            w.getChunkAt(site.center());
            if(w.getBlockState(site.landing()).is(lift(k)) &&
                w.getBlockState(upper(w,site).south(4).below(LunarArchive.DEPTH)).is(lift(k)))return site;
        }
        throw new AssertionError("No naturally linked "+k);
    }
    static List<Lunaryan> residents(ServerLevel w,Site site){
        return w.getEntitiesOfClass(Lunaryan.class,new AABB(site.center()).inflate(32));
    }

    private static void visit(ServerPlayer p,ServerLevel w,BlockPos at){
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),180,10,true);
    }
    @GameTest
    public void courtsLinkToRealStreetsAndOnlyTheListenerCanDescend(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(MOON);
        if(w==null){h.succeed();return;}
        var site=find(w,Kind.BELL);
        var court=upper(w,site);
        var archive=court.south(4).below(LunarArchive.DEPTH);
        var a=TestPlayers.survivor(h);var b=TestPlayers.survivor(h);
        visit(a,w,court.south());ChoirGameTests.play(a,court);
        visit(a,w,archive.east());visit(b,w,archive.west());
        ride(b,archive,Kind.BELL);
        h.assertTrue(b.getBlockY()==archive.getY(),"Other listener still locked");
        ride(a,archive,Kind.BELL);
        h.assertTrue(a.getBlockY()==STREET+1,"Market descent");
        // No excavation or telefragging if the archive landing has been covered.
        var saved=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        for(var dir:Direction.Plane.HORIZONTAL){
            var pos=archive.relative(dir);
            saved.put(pos,w.getBlockState(pos));w.setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());
        }
        ride(a,site.landing(),Kind.BELL);
        h.assertTrue(a.getBlockY()==STREET+1,"Cannot arrive in a blocked room");
        saved.forEach(w::setBlockAndUpdate);
        ride(a,site.landing(),Kind.BELL);
        h.assertTrue(a.getBlockY()==archive.getY(),"Working return");
        h.succeed();
    }
    @GameTest
    public void bothFriendlyDistrictsCrossChunkSeams(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(MOON);
        if(w==null){h.succeed();return;}
        for(Kind k:List.of(Kind.BELL,Kind.MILK)){
            var site=find(w,k);var c=site.center();
            for(var post:Lunaryan.posts(k)){
                var p=c.offset(post.x(),post.h(),post.z());
                w.getChunkAt(p);
                h.assertTrue(w.getBlockState(p.below()).is(COUNTER) && w.isEmptyBlock(p),"Clear counter "+p);
                h.assertTrue(!Lunaryan.stock(post.role(),k).isEmpty(),"Merchant stock");
            }
            for(var p:List.of(c.north(24),c.south(24),c.east(24),c.west(24))){
                w.getChunkAt(p);
                h.assertTrue(!w.getBlockState(p).is(ROCK),"Street continues into adjacent chunk at "+p);
            }
            h.assertTrue(w.getBlockState(c.offset(0,5,-24)).is(crest(k)),"Guild hall matches crest");
        }
        h.succeed();
    }
    @GameTest
    public void reserveAddsCapacityWithoutGrantingAir(GameTestHelper h){
        var p=TestPlayers.survivor(h);var hand=InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new ItemStack(RESERVE));
        RESERVE.use(h.getLevel(),p,hand);
        h.assertTrue(p.getItemInHand(hand).is(RESERVE),"Keep fitting if pack missing");
        var pack=new ItemStack(PACK);
        p.setItemSlot(EquipmentSlot.CHEST,pack);
        Suit.charge(pack,5000);
        h.assertTrue(Suit.capacity(pack)==720 && Suit.air(pack)==720,"Original pack still capped");
        Suit.charge(pack,61);
        RESERVE.use(h.getLevel(),p,hand);
        h.assertTrue(p.getItemInHand(hand).isEmpty() && Suit.capacity(pack)==1440 && Suit.air(pack)==61,"Fit empty bank");
        p.setItemInHand(hand,new ItemStack(RESERVE));
        RESERVE.use(h.getLevel(),p,hand);
        h.assertTrue(p.getItemInHand(hand).is(RESERVE),"Second fitting stays in hand");
        p.setItemInHand(hand,new ItemStack(AIR));
        p.gameMode.useItem(p,h.getLevel(),p.getItemInHand(hand),hand);
        h.assertTrue(Suit.air(pack)==781 && p.getItemInHand(hand).is(CYLINDER),"One cylinder, one bank");
        p.setItemInHand(hand,new ItemStack(AIR));
        p.gameMode.useItem(p,h.getLevel(),p.getItemInHand(hand),hand);
        h.assertTrue(Suit.air(pack)==1440 && Suit.air(pack.copy())==1440,"Cap survives copy");
        p.setItemInHand(hand,new ItemStack(AIR));
        p.gameMode.useItem(p,h.getLevel(),p.getItemInHand(hand),hand);
        h.assertTrue(p.getItemInHand(hand).is(AIR),"No charge for a full pack");
        Suit.charge(pack,0);
        h.assertTrue(Suit.air(pack)==0 && Suit.capacity(pack)==1440,"Fitting stays after last breath");
        h.succeed();
    }
    @GameTest
    public void quarantineIsRegionalPersonalAndPaysOnlyOnce(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(MOON);
        if(w==null){h.succeed();return;}
        var site=find(w,Kind.GATE);var c=site.center();
        var a=TestPlayers.survivor(h);var b=TestPlayers.survivor(h);
        for(int i:new int[]{0,1,3,2,3,3}){
            var d=SEALS[i];var at=c.offset(d[0],d[1],d[2]);
            w.getChunkAt(at);visit(a,w,at.above());visit(b,w,at.above());
            ChoirGameTests.press(a,at);
            if(i==3)ChoirGameTests.press(b,at);
            if(!Quarantine.cleared(a,c))h.assertTrue(a.getInventory().countItem(PRIZE.asItem())==0,"Early prize");
        }
        h.assertTrue(Quarantine.cleared(a,c) && !Quarantine.cleared(b,c),"Only stamped player cleared");
        h.assertTrue(!Quarantine.cleared(a,c.east(384)),"No global clearance");
        h.assertTrue(a.getInventory().countItem(PRIZE.asItem())==1 && a.getInventory().countItem(LOG)==1,"One reward");
        h.assertTrue(a.getInventory().countItem(RESERVE)==1,"One reserve");
        h.assertTrue(b.getInventory().countItem(PRIZE.asItem())==0 && b.getInventory().countItem(RESERVE)==0,"No shared claim");
        h.succeed();
    }
}
