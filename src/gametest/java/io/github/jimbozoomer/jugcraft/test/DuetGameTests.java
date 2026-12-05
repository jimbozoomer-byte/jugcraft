package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.ReverieGameTests.*;
import static io.github.jimbozoomer.jugcraft.pharmacology.DreamDuet.*;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

public final class DuetGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static ServerPlayer lead(GameTestHelper h,BlockPos pos) {
        var p=place(h,pos,desk,Direction.NORTH);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        vision(p,PsychedelicPharmacy.PSILOCYBIN);
        use(p,pos);
        return p;
    }
    private static ServerPlayer friend(GameTestHelper h,BlockPos pos) {
        var p=TestPlayers.survivor(h);
        var feet=pos.south(2);
        h.getLevel().setBlockAndUpdate(feet.below(),Blocks.STONE.defaultBlockState());
        p.snapTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5,180,20);
        p.getInventory().setItem(18,new ItemStack(DreamStudies.FOLIO));
        use(p,pos);
        return p;
    }
    private static void act(ServerPlayer p,int action,int value) {
        press(p,current(p).input(action,value));
    }
    @GameTest(structure=ROOM,maxTicks=180)
    public void bothMustChooseAndTakeTurns(GameTestHelper h) {
        var at=h.absolutePos(new BlockPos(6,3,6));
        var a=lead(h,at);
        var b=friend(h,at);
        act(a,OFFER,2);
        h.assertTrue(current(b).phase()==CHOOSE && current(b).invite()==2,"Invitation does not force a partner");
        act(b,JOIN,2);
        var stale=current(a).input(KEY,SONGS.get(2).key(0));
        h.runAfterDelay(4,()->{
            act(b,KEY,SONGS.get(2).key(0));
            h.assertTrue(current(a).step()==0,"Reply cannot take the call");
            act(a,KEY,0);
            h.assertTrue(current(a).notice()==1 && current(a).step()==0,"Incorrect key holds the beat");
        });
        h.runAfterDelay(8,()->{
            press(a,stale);
            h.assertTrue(current(a).step()==0,"Stale score cannot play");
        });
        for (int i=0;i<LENGTH;i++) {
            int n=i;
            h.runAfterDelay(12+i*4,()->{
                var player=n%2==0?a:b;
                h.assertTrue(current(player).myTurn() && current(player).step()==n,"Next partner "+n);
                act(player,KEY,SONGS.get(2).key(n));
            });
        }
        h.runAfterDelay(66,()->{
            for (var p:new ServerPlayer[]{a,b}) h.assertTrue(current(p).phase()==LEARNT &&
                    ReverieIndex.songs(DreamStudies.folio(p))==4,"Both books learn exactly this tune");
            a.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(canvas(),2));
            act(a,PRINT,1);
            h.assertTrue(a.getOffhandItem().getCount()==2 && a.getInventory().countItem(box(1).asItem())==0,"Cannot print an unknown song");
            act(b,PRINT,2);
            h.assertTrue(current(b).notice()==3 && b.getInventory().countItem(box(2).asItem())==0,"Each copy costs a canvas");
        });
        h.runAfterDelay(70,()->{
            var copy=current(a).input(PRINT,2);
            press(a,copy);
            press(a,copy);
            h.assertTrue(a.getOffhandItem().getCount()==1 && a.getInventory().countItem(box(2).asItem())==1,"Print once from the off hand");
            act(a,LEAVE,0);
            h.assertTrue(current(a)==null && current(b)!=null,"Completed scores close independently");
            act(b,LEAVE,0);
            h.succeed();
        });
    }
    @GameTest(structure=ROOM)
    public void withdrawingAndRemovingTheStandEndBothParts(GameTestHelper h) {
        var at=h.absolutePos(new BlockPos(6,3,6));
        var a=lead(h,at);
        var b=friend(h,at);
        act(a,OFFER,0);act(b,JOIN,0);
        act(b,LEAVE,0);
        h.assertTrue(current(a)==null && current(b)==null,"Either musician can leave");
        h.runAfterDelay(6,()->{
            use(a,at);use(b,at);act(a,OFFER,3);act(b,JOIN,3);
            h.assertTrue(current(b).phase()==ANSWER,"They can begin a new score");
            h.getLevel().setBlockAndUpdate(at,Blocks.AIR.defaultBlockState());
            h.assertTrue(current(a)==null && current(b)==null && ReverieIndex.songs(DreamStudies.folio(a))==0,"No orphaned score or credit");
            h.succeed();
        });
    }
    @GameTest(structure=ROOM,maxTicks=240)
    public void redstonePlaysOnceAndRearms(GameTestHelper h) {
        var at=h.absolutePos(new BlockPos(6,3,6));
        var l=h.getLevel();
        l.setBlockAndUpdate(at,box(3).defaultBlockState());
        l.setBlockAndUpdate(at.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.runAfterDelay(4,()->h.assertTrue(l.getBlockState(at).getLightEmission()==11,"Rising edge starts the box"));
        h.runAfterDelay(170,()->{
            h.assertTrue(l.getBlockState(at).getLightEmission()==3,"Held power lets the song finish");
            l.setBlockAndUpdate(at.west(),Blocks.AIR.defaultBlockState());
            l.setBlockAndUpdate(at.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.assertTrue(l.getBlockState(at).getLightEmission()==11,"Next rising edge restarts it");
            h.succeed();
        });
    }
}
