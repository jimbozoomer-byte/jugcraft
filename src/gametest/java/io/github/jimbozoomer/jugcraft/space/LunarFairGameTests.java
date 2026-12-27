package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.CheeseFair.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.wedge;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.Kind;

public final class LunarFairGameTests {
    private static void tap(ServerPlayer p,BlockPos at,int corner){
        var point=Vec3.atLowerCornerOf(at).add(.25+.5*(corner%2),.2,.25+.5*(corner/2));
        var hit=new BlockHitResult(point,Direction.UP,at,false);
        var result=p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
        if(!result.consumesAction())throw new AssertionError("Use failed "+result+" on "+p.level().getBlockState(at)+" with "+p.getMainHandItem());
    }
    private static void hold(ServerPlayer p,ItemStack stack){p.setItemInHand(InteractionHand.MAIN_HAND,stack);}
    private static int count(ServerPlayer p,Block b){return p.getInventory().countItem(b.asItem());}
    @GameTest
    public void boardAndCabinetReturnActualFoodOnce(GameTestHelper h){
        var w=h.getLevel();var p=TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(1,2,1));
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+2.5,Set.of(),180,30,true);
        w.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
        w.setBlockAndUpdate(at,BOARD.defaultBlockState());
        var custom=new ItemStack(wedge(WHEELS[0]));
        custom.set(DataComponents.CUSTOM_NAME,Component.literal("Birthday"));
        hold(p,custom);tap(p,at,0);
        h.assertTrue(w.getBlockState(at).getValue(SAMPLES)==0 && !custom.isEmpty(),"Named food stays in hand");
        for(int i=0;i<4;i++){
            hold(p,new ItemStack(wedge(WHEELS[i]),2));tap(p,at,i);tap(p,at,i);
            h.assertTrue(p.getMainHandItem().getCount()==1,"One per variety");
        }
        hold(p,ItemStack.EMPTY);tap(p,at,2);
        h.assertTrue(count(p,wedge(WHEELS[2]))==1 && w.getBlockState(at).getValue(SAMPLES)==11,"Take exact lower corner");
        for(int mask=0;mask<16;mask++){
            var drops=Block.getDrops(BOARD.defaultBlockState().setValue(SAMPLES,mask),w,at,null);
            h.assertTrue(drops.size()==1+Integer.bitCount(mask),"No phantom samples");
            for(int i=0;i<4;i++){
                var item=wedge(WHEELS[i]).asItem();
                h.assertTrue(drops.stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum()==((mask>>i)&1),"Drop mask "+mask);
            }
        }
        w.setBlockAndUpdate(at,CASE.defaultBlockState());
        for(var wheel:WHEELS){
            hold(p,new ItemStack(wheel));tap(p,at,0);
            h.assertTrue(p.getMainHandItem().isEmpty(),"Displayed wheel leaves hand");
            var drops=Block.getDrops(w.getBlockState(at),w,at,null);
            h.assertTrue(drops.size()==2 && drops.stream().anyMatch(s->s.is(wheel.asItem())),"Case drops its wheel");
            tap(p,at,0);
            h.assertTrue(count(p,wheel)==1 && w.getBlockState(at).getValue(DISPLAY)==0,"One whole wheel retrieved");
        }
        h.succeed();
    }

    @GameTest
    public void fondueServesFourAndPartlyUsedPotsNeverRefill(GameTestHelper h){
        var w=h.getLevel();var p=TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(1,2,1));
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+2.5,Set.of(),180,30,true);
        w.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
        w.setBlockAndUpdate(at,MoonSupper.POT.defaultBlockState());
        // A new player can start with a guide in hand. Vanilla bypasses the
        // block when sneaking with either hand occupied.
        hold(p,ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        p.setShiftKeyDown(true);tap(p,at,0);p.setShiftKeyDown(false);
        for(int n=4;n>0;n--){
            var state=w.getBlockState(at);
            h.assertTrue(state.getValue(MoonDairy.PORTIONS)==n,"Servings left");
            var drops=Block.getDrops(state,w,at,null);
            h.assertTrue(drops.size()==1 && drops.getFirst().is((n==4 ? MoonSupper.POT : MoonSupper.DIP).asItem())
                && drops.getFirst().getCount()==(n==4 ? 1 : n),"Remaining plates only");
            tap(p,at,0);
        }
        h.assertTrue(w.isEmptyBlock(at) && count(p,MoonSupper.DIP)==4,"Four plates and no duplicate pot");
        h.succeed();
    }

    @GameTest
    public void fairIsPersonalAndPaysOnce(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=LunarGameTests.find(w,Kind.MILK).center();
        var at=desk(c);w.getChunkAt(at);
        h.assertTrue(w.getBlockState(at).is(DESK),"Original judges' desk");
        var today=day(w);var wanted=special(today,c);
        h.assertTrue(special(today+1,c)!=wanted && special(today+4,c)==wanted,"Four-day rotation");
        for(int visitor=0;visitor<2;visitor++){
            var p=TestPlayers.survivor(h);
            p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+2.5,Set.of(),180,20,true);
            // Keep rewards out of the hotbar slot used to offer next samples.
            for(int k=0;k<4;k++){
                var item=wedge(WHEELS[(wanted+k)%4]);
                hold(p,new ItemStack(item,2));tap(p,at,0);tap(p,at,0);
                h.assertTrue(p.getMainHandItem().getCount()==1,"Re-entry keeps sample");
                h.assertTrue(count(p,CASE)==1 && count(p,MEDAL)==(k==3?1:0),"Daily case and one personal rosette");
            }
        }
        h.succeed();
    }
}
