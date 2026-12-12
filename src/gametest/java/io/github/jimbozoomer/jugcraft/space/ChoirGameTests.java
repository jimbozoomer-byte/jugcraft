package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import static io.github.jimbozoomer.jugcraft.space.LunarArchive.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;

public final class ChoirGameTests {
    static BlockPos find(ServerLevel w) {
        for (int x=0;x<3;x++) for (int z=0;z<2;z++) {
            var at=ChoirField.site(w.getSeed(),x,z);
            w.getChunkAt(at);
            var center=at.atY(w.getHeight(Heightmap.Types.WORLD_SURFACE,at.getX(),at.getZ())-1);
            if (w.getBlockState(center).is(NOTES[1])) return center;
        }
        throw new AssertionError("No naturally generated listening court at six candidate sites");
    }
    static void press(ServerPlayer p,BlockPos at) {
        var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false);
        p.level().getBlockState(at).useWithoutItem(p.level(),p,hit);
    }
    static void play(ServerPlayer p,BlockPos c) {
        press(p,c.south(2));
        for (int i:phrase(p.level().getSeed(),c)) press(p,key(c,i));
    }
    private static int count(ServerPlayer p,Block b) { return p.getInventory().countItem(b.asItem()); }
    private static void visit(ServerPlayer p,ServerLevel w,BlockPos c) {
        p.teleportTo(w,c.getX()+.5,c.getY(),c.getZ()+1.5,Set.of(),180,15,true);
    }

    @GameTest
    public void generatedCourtRemembersEachListenerAndCanBeRepaired(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(MOON);
        if (w==null) { h.succeed(); return; }
        var c=find(w);
        h.assertTrue(w.getBlockState(c.north(4).above(3)).is(CROWN),"Natural split crown and relief");
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        visit(a,w,c); visit(b,w,c);
        var tune=phrase(w.getSeed(),c);
        h.assertTrue(java.util.Arrays.stream(tune).distinct().count()==3,"Hear each glyph");
        press(a,c.south(2)); press(b,c.south(2));
        press(a,key(c,tune[0])); press(a,key(c,(tune[1]+1)%3));
        for (int i=2;i<4;i++) press(a,key(c,tune[i]));
        h.assertTrue(count(a,GIFT)==0,"Bad phrase gives no reward");
        for (int i:tune) press(b,key(c,i));
        h.assertTrue(count(b,GIFT)==1 && !Visits.of(w).knows(a,c),"Concurrent visitor kept their own progress");
        play(b,c);
        h.assertTrue(count(b,GIFT)==1,"Replay cannot duplicate the gift");
        press(a,c.south(2));
        w.removeBlock(key(c,2),false);
        for (int i:tune) if (i!=2) press(a,key(c,i));
        h.assertTrue(count(a,GIFT)==0,"Broken instruments cancel the attempt");
        w.setBlockAndUpdate(key(c,2),NOTES[2].defaultBlockState());
        for (int i=0;i<36;i++) a.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        play(a,c);
        h.assertTrue(!Visits.of(w).knows(a,c),"A full backpack must not spend the discovery");
        a.getInventory().setItem(5,ItemStack.EMPTY);
        press(a,key(c,tune[3]));
        h.assertTrue(count(a,GIFT)==1 && Visits.of(w).knows(a,c.above(5)),"Retry the last note, with one claim per column");
        archive(h,w,a,c);
        System.out.println("Verified natural listening court, repair and independent claims at "+c);
        h.succeed();
    }

    static void use(ServerPlayer p,BlockPos at) {
        var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false);
        var result=p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
        if (!result.consumesAction()) throw new AssertionError("Interaction at "+at+" returned "+result+" with "
                +p.getMainHandItem()+", secondary "+p.isSecondaryUseActive());
    }
    private static void archive(GameTestHelper h,ServerLevel w,ServerPlayer p,BlockPos c) {
        var top=c.south(2);
        var bottom=top.below(DEPTH);
        var floor=c.below(DEPTH);
        int song=tale(c);
        h.assertTrue(lower(w,bottom) && w.getBlockState(bottom).is(CANTOR),"A natural return lift");
        h.assertTrue(tale(c.east(ChoirField.SPAN))!=song && tale(c.west(ChoirField.SPAN))!=song
                && tale(c.east(ChoirField.SPAN))!=tale(c.west(ChoirField.SPAN)),"Three neighboring histories");
        for (int i=0;i<9;i++) {
            var s=w.getBlockState(floor.offset(i%3-1,4-i/3,-5));
            h.assertTrue(s.is(MURALS[song]) && s.getValue(PANEL)==i,"Mural order");
        }
        var visitor=TestPlayers.survivor(h);
        visit(visitor,w,c);
        visitor.getInventory().clearContent();
        visitor.setShiftKeyDown(true);
        use(visitor,top);
        h.assertTrue(visitor.getBlockY()==top.getY(),"Unsolved lift locked");
        visit(visitor,w,floor);
        visitor.setShiftKeyDown(true);
        use(visitor,bottom);
        h.assertTrue(visitor.getBlockY()==top.getY(),"Visitors who mined down can leave");
        p.getInventory().clearContent();
        p.setShiftKeyDown(true);
        for (Direction side:Direction.Plane.HORIZONTAL) w.setBlockAndUpdate(bottom.relative(side),ROCK.defaultBlockState());
        use(p,top);
        h.assertTrue(p.getBlockY()==top.getY(),"Lift must refuse blocked landing");
        for (Direction side:Direction.Plane.HORIZONTAL) w.removeBlock(bottom.relative(side),false);
        use(p,top);
        h.assertTrue(p.getBlockY()==bottom.getY(),"Solved lift descends with empty hands");
        p.setShiftKeyDown(false);
        for (int i=0;i<36;i++) p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(SELENITE,2));
        use(p,bottom);
        h.assertTrue(count(p,SELENITE)==2 && count(p,BOXES[song])==0,"No loss on full inventory");
        p.getInventory().setItem(12,ItemStack.EMPTY);
        use(p,bottom);
        h.assertTrue(count(p,SELENITE)==1 && count(p,BOXES[song])==1,"One recording per crystal");
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        use(p,bottom);
        h.assertTrue(count(p,BOXES[song])==1,"Reading the story cannot give free copies");
        p.setShiftKeyDown(true);
        use(p,bottom);
        h.assertTrue(p.getBlockY()==top.getY(),"Lift returns to surface even with occupied first choice");
        p.setShiftKeyDown(false);
    }

    @GameTest
    public void musicAndMuralPlacement(GameTestHelper h) {
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var at=h.absolutePos(BlockPos.ZERO).atY(194);
        try {
            for (int i=0;i<3;i++) {
                var idle=BOXES[i].defaultBlockState();
                w.setBlockAndUpdate(at,idle);
                p.snapTo(Vec3.atCenterOf(at.south()),180,10);
                press(p,at);
                h.assertTrue(w.getBlockState(at)!=idle,"Start music");
                press(p,at);
                h.assertTrue(w.getBlockState(at)==idle,"Stop music");
                press(p,at);
                for (int beat=0;beat<16;beat++) w.getBlockState(at).tick(w,at,w.getRandom());
                h.assertTrue(w.getBlockState(at)==idle && drops(w,at,BOXES[i])==1,"Finish and drop one box");
                var mural=MURALS[i];
                w.setBlockAndUpdate(at,mural.defaultBlockState());
                press(p,at);
                h.assertTrue(w.getBlockState(at).getValue(PANEL)==5,"Manual panel advance");
                p.setShiftKeyDown(true);
                press(p,at);
                p.setShiftKeyDown(false);
                h.assertTrue(w.getBlockState(at).getValue(PANEL)==4,"Manual panel reverse");
                for (Direction look:Direction.Plane.HORIZONTAL) {
                    p.setYRot(look.toYRot());
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(mural));
                    for (var dir:new Direction[]{Direction.UP,Direction.DOWN,look.getClockWise(),look.getCounterClockWise()}) {
                        var hit=new BlockHitResult(Vec3.atCenterOf(at),dir,at,false);
                        var ctx=new BlockPlaceContext(new UseOnContext(p,InteractionHand.MAIN_HAND,hit));
                        int next=mural.getStateForPlacement(ctx).getValue(PANEL);
                        h.assertTrue(next==(dir==Direction.UP ? 1 : dir==Direction.DOWN ? 7 :
                                dir==look.getClockWise() ? 5 : 3),"Extend from the center facing "+look);
                    }
                }
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            }
        } finally { w.removeBlock(at,false); }
        h.succeed();
    }

    private static void grow(ServerLevel w,BlockPos pos,int times) {
        for (int i=0;i<times;i++) w.getBlockState(pos).randomTick(w,pos,w.getRandom());
    }
    private static int drops(ServerLevel w,BlockPos at,Block expected) {
        int found=0;
        for (var stack:Block.getDrops(w.getBlockState(at),w,at,null)) {
            if (!stack.is(expected.asItem())) return -1;
            found+=stack.getCount();
        }
        return found;
    }
    @GameTest
    public void harvestReplantRipenAndServe(GameTestHelper h) {
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var at=h.absolutePos(BlockPos.ZERO).atY(195);
        p.snapTo(Vec3.atCenterOf(at.south()),180,15);
        try {
            w.setBlockAndUpdate(at.below(),ROCK.defaultBlockState());
            w.setBlockAndUpdate(at,CAP.defaultBlockState());
            grow(w,at,4);
            h.assertTrue(w.getBlockState(at).getValue(AGE)==0 && drops(w,at,CAP)==1,"Away from the Moon a garden needs Star Glass");
            w.setBlockAndUpdate(at.north(),LIGHT.defaultBlockState());
            grow(w,at,3);
            h.assertTrue(w.getBlockState(at).getValue(AGE)==3 && drops(w,at,CAP)==2,"Split a mature plant into two starts");
            press(p,at); press(p,at);
            h.assertTrue(count(p,CURD)==2 && w.getBlockState(at).getValue(AGE)==1,"Pick once and leave a living cap");
            w.setBlockAndUpdate(at,FRESH.defaultBlockState());
            press(p,at);
            grow(w,at,4);
            h.assertTrue(count(p,CREAM)==1 && drops(w,at,CREAM)==3,"Cut wheel cannot age or drop a whole wheel");
            w.setBlockAndUpdate(at,FRESH.defaultBlockState());
            grow(w,at,3);
            h.assertTrue(w.getBlockState(at).is(AGED) && drops(w,at,AGED)==1,"An intact wheel ripens");
            for (int n=3;n>=0;n--) {
                press(p,at);
                h.assertTrue(count(p,GOLD)==4-n && (n==0 ? w.isEmptyBlock(at) : drops(w,at,GOLD)==n),"Serve exactly one wedge");
            }
            w.setBlockAndUpdate(at,GOLD.defaultBlockState());
            press(p,at);
            h.assertTrue(w.isEmptyBlock(at) && count(p,GOLD)==5,"Pick up an individual plated portion");
        } finally {
            w.removeBlock(at,false); w.removeBlock(at.below(),false); w.removeBlock(at.north(),false);
        }
        h.succeed();
    }
}
