package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import static io.github.jimbozoomer.jugcraft.space.ZeroWorks.*;

public final class MarsDustGameTests {
    private static ItemStack mark(net.minecraft.world.item.Item item,String key,BlockPos pos){
        var stack=new ItemStack(item);
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putLong(key,pos.asLong()));
        return stack;
    }
    @GameTest public void chartCompass(GameTestHelper h){
        var c=new BlockPos(-320,78,412);
        var studio=mark(ShoreReply.CHART,"station_zero",c);
        var cut=mark(GlassCut.CHART,"singing_cut",c);
        var town=mark(RiverMarket.CHARTS[0],"martian_plaza",c);
        var blank=new ItemStack(GlassCut.CHART);
        var gate=GlassCut.landing(c);
        var tower=ZeroSites.mast(c);
        h.assertTrue(ChartBearing.held(blank,ItemStack.EMPTY,0,0)==null,"No phantom pin");
        var east=ChartBearing.held(blank,cut,gate.getX()-9.5,gate.getZ()+.5);
        h.assertTrue(east.metres()==10 && east.turn(0)==-90 && east.turn(260)==10,"Offhand points to the gate across yaw wrap");
        var card=mark(Spaceflight.CARD,"wayfarer_pad",c);
        CustomData.update(DataComponents.CUSTOM_DATA,card,t->t.putString("wayfarer_port",Port.MARS.name()));
        h.assertTrue(east.equals(ChartBearing.local(Port.MARS,card,cut,gate.getX()-9.5,gate.getZ()+.5))
                && east.deckY()==null,"A surveyed chart keeps its bearing even beside a marked card");
        h.assertTrue(ChartBearing.local(Port.MARS,blank,card,0,0).deckY()==c.getY()+1
                && ChartBearing.local(Port.MOON,cut,card,0,0)==null,"A blank chart yields to a local berth only");
        var north=ChartBearing.held(studio,cut,tower.getX()+.5,tower.getZ()+7.5);
        h.assertTrue(north.metres()==7 && north.turn(-179)==-1,"Main hand mast wins");
        h.assertTrue(ChartBearing.held(town,studio,c.getX()+.5,c.getZ()+.5).metres()==0,"Town is at the plaza");
        h.succeed();
    }
    @GameTest public void weatherClock(GameTestHelper h){
        var w=h.getLevel();
        var calm=new DustFront.Season(2);
        h.assertTrue(calm.advance(w)==1,"Count down to a front");
        int wind=calm.advance(w);
        h.assertTrue(wind>=-150 && wind<=-90 && calm.advance(w)==wind+1,"Wind has its own countdown");
        int clear=new DustFront.Season(-1).advance(w);
        h.assertTrue(clear>=420 && clear<=840 && DustFront.step(w)==0,"Rest interval and other dimensions");
        h.succeed();
    }

    @GameTest public void onlyGeneratedCrustBlowsAway(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){h.succeed();return;}
        var p=TestPlayers.survivor(h);
        var home=p.level();
        var back=p.blockPosition();
        var c=ZeroSites.find(w,new BlockPos(-3700,90,-3800),null);
        var at=ZeroSites.mast(c);
        var first=c.offset(-20,1,10);
        var wall=first.above();
        var rules=w.getGameRules();
        boolean enabled=rules.get(GameRules.ADVANCE_WEATHER);
        var previous=w.getDataStorage().computeIfAbsent(DustFront.Season.DATA);
        try{
            p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+3,java.util.Set.of(),180,0,true);
            for(var q:curtain(c))h.assertTrue(w.getBlockState(q).getValue(BURIED),"Generated crust carries provenance");
            w.setBlockAndUpdate(first,DUST.defaultBlockState());
            w.setBlockAndUpdate(wall,Blocks.GLASS.defaultBlockState());
            w.setBlockAndUpdate(at.above(2),Blocks.GLASS.defaultBlockState());
            w.getDataStorage().set(DustFront.Season.DATA,new DustFront.Season(-91));
            rules.set(GameRules.ADVANCE_WEATHER,false,w.getServer());
            h.assertTrue(DustFront.step(w)==0,"Weather disabled");
            rules.set(GameRules.ADVANCE_WEATHER,true,w.getServer());
            h.assertTrue(DustFront.step(w)==-90 && w.getBlockState(wall.above()).is(DUST),"Roof shelters the mast and pause preserves time");
            w.removeBlock(at.above(2),false);
            for(int i=0;i<14;i++)DustFront.step(w);
            h.assertTrue(w.getBlockState(wall.above()).is(DUST),"Wait for the next crest");
            DustFront.step(w);
            for(var q:curtain(c))h.assertTrue(q.equals(first) ? w.getBlockState(q).is(DUST) :
                    q.equals(wall) ? w.getBlockState(q).is(Blocks.GLASS) : w.isEmptyBlock(q),"Visitor blocks survive wind at "+q);
            System.out.println("Mars wind uncovered generated ochre and spared player blocks.");
        }finally{
            rules.set(GameRules.ADVANCE_WEATHER,enabled,w.getServer());
            w.getDataStorage().set(DustFront.Season.DATA,previous);
            p.teleportTo(home,back.getX(),back.getY(),back.getZ(),java.util.Set.of(),0,0,true);
        }
        h.succeed();
    }
}
