package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.EntitySpawnReason;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.GateKeeper.*;

public final class LunarGateGameTests {
    static void stand(ServerPlayer p,ServerLevel w,BlockPos feet){
        w.getChunkAt(feet);
        p.teleportTo(w,feet.getX()+.5,feet.getY(),feet.getZ()+.5,Set.of(),180,-6,true);
    }
    @GameTest public void freightYardCooksOneMealPerPairOfIngredients(GameTestHelper h){
        var p=io.github.jimbozoomer.jugcraft.test.TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(1,2,1));
        p.level().setBlockAndUpdate(at,FreightCanteen.STOVE.defaultBlockState());
        stand(p,p.level(),at.south(2));
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new net.minecraft.world.item.ItemStack(MoonDairy.CURD,2));
        ChoirGameTests.use(p,at);
        h.assertTrue(p.getMainHandItem().getCount()==2 && p.getInventory().countItem(FreightCanteen.BRAID.asItem())==0,
                "Missing saffron keeps the curd");
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(LunarTimber.SPIRE.flower));
        ChoirGameTests.use(p,at);ChoirGameTests.use(p,at);
        h.assertTrue(p.getMainHandItem().getCount()==1 && p.getOffhandItem().isEmpty() &&
                p.getInventory().countItem(FreightCanteen.BRAID.asItem())==1,"The stove used one sprig from the off hand and one curd");
        for(var market:new Kind[]{Kind.MILK,Kind.BELL}){
            var offers=Lunaryan.stock(Lunaryan.Role.PORTER,market);
            h.assertTrue(offers.stream().anyMatch(o->o.getCostA().is(FreightCanteen.BRAID.asItem()) &&
                    o.getCostA().getCount()==2 && o.getResult().is(Spaceflight.SELENITE.asItem())),"Porter buys two braids in "+market);
        }
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w!=null){
            var c=LunarGameTests.find(w,Kind.GATE).center();
            var road=c.offset(-8,1,16);w.getChunkAt(road);
            h.assertTrue(w.getBlockState(road).is(FreightCanteen.STOVE),"Street kitchen generated on the freight road");
        }
        h.succeed();
    }
    static void stamp(ServerPlayer p,ServerLevel w,BlockPos c,int i){
        var d=MoonTown.SEALS[i];var at=c.offset(d[0],d[1],d[2]);
        stand(p,w,at.above());
        ChoirGameTests.press(p,at);
    }
    @GameTest
    public void simultaneousPassagesAndOneEffigyPerVisitor(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=LunarGameTests.find(w,Kind.GATE).center();
        var feet=c.offset(0,-2,-24);
        var start=feet.south(3);
        w.getChunkAt(feet);
        var keeper=Lunaryan.Role.KEEPER.type.create(w,EntitySpawnReason.STRUCTURE);
        keeper.snapTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5,0,0);
        w.addFreshEntity(keeper);
        try{
            var a=TestPlayers.survivor(h);var b=TestPlayers.survivor(h);
            stand(a,w,start);
            begin(a,c,keeper,true);
            h.assertTrue(active(a)==null,"No bypass of inspection");
            for(var p:new ServerPlayer[]{a,b}){
                for(int i=0;i<3;i++)stamp(p,w,c,i);
                stand(p,w,start);
            }
            begin(a,c,keeper,false);begin(b,c,keeper,true);
            var race=active(a);var walk=active(b);
            h.assertTrue(race!=null && walk!=null && race!=walk && race.bar!=walk.bar,"Private trials");
            stand(a,w,c.offset(3,-2,-18));
            for(int n=1;n<140;n++)h.assertTrue(race.tick(a),"First seven seconds");
            h.assertTrue(!race.tick(a) && !won(a,c),"Miss is free");
            for(int i=0;i<5;i++){
                stand(b,w,walk.target().above().east());
                h.assertTrue(walk.tick(b)==(i!=4),"Walk round "+i);
            }
            h.assertTrue(!walk.tick(b) && won(b,c) && !won(a,c),"Only walker finished");
            for(int pass=0;pass<2;pass++){
                stand(a,w,start);begin(a,c,keeper,false);
                race=active(a);
                for(int i=0;i<5;i++){
                    stand(a,w,race.target().above());
                    int duration=140-20*i;
                    for(int n=1;n<=duration;n++)
                        h.assertTrue(race.tick(a)==(i!=4 || n!=duration),"Clock round "+i);
                }
            }
            h.assertTrue(won(a,c) && !won(a,c.east(192)),"Win is local");
            h.assertTrue(a.getInventory().countItem(MASK.asItem())==1 && b.getInventory().countItem(MASK.asItem())==1,"One mask each");
            h.assertTrue(a.getInventory().countItem(DOOR.asItem())==4 && a.getInventory().countItem(TILES[2].asItem())==8,"Repeatable architectural rewards");
            stand(b,w,start);begin(b,c,keeper,true);
            stand(b,w,c.above());
            h.assertTrue(!active(b).tick(b),"Leaving ends a walk");
        }finally{keeper.discard();}
        h.succeed();
    }
}
