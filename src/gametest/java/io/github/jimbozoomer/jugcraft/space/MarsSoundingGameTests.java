package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.RedArchive.*;

public final class MarsSoundingGameTests {
    static void go(ServerPlayer p,ServerLevel w,BlockPos q){
        p.teleportTo(w,q.getX()+.5,q.getY(),q.getZ()+.5,Set.of(),0,0,true);
    }
    static void touch(ServerPlayer p,BlockPos q,boolean reverse){
        go(p,p.level(),q.south());
        p.setShiftKeyDown(reverse);
        try{MarsGameTests.touch(p,q);}
        finally{p.setShiftKeyDown(false);}
    }
    static void solve(ServerPlayer p,BlockPos h){
        touch(p,valve(h,0),true);
        touch(p,valve(h,0),true);
        touch(p,valve(h,1),false);
    }
    @GameTest public void soundings(GameTestHelper test){
        var w=test.getLevel().getServer().getLevel(Spaceflight.MARS);
        if(w==null){test.succeed();return;}
        var first=MarsDestination.CUT.find(w,BlockPos.ZERO,null);
        var c=MarsDestination.CUT.find(w,BlockPos.ZERO,first);
        var h=hall(c);
        for(int x=-16;x<=32;x+=8)for(int z=-16;z<=16;z+=8)w.getBlockState(h.offset(x,0,z));
        test.assertTrue(locate(w,voice(h)).equals(h) && locate(w,voice(h).east())==null,"Only a real site can broadcast");
        var p=TestPlayers.survivor(test);
        var q=TestPlayers.survivor(test);
        var home=p.level();
        var back=p.blockPosition();
        try{
            go(p,w,h);
            go(q,w,h);
            test.assertTrue(Arrays.equals(read(p,h,false),START),"Six measures at first arrival");
            touch(p,voice(h),false);
            test.assertTrue(!Undertow.running(w,h),"Wrong balance cannot wake the Keeper");
            var breach=bed(h,2).getLast();
            w.setBlockAndUpdate(breach,Blocks.DIAMOND_BLOCK.defaultBlockState());
            touch(p,valve(h,0),true);
            touch(q,voice(h),true);
            test.assertTrue(w.getBlockState(breach).is(Blocks.DIAMOND_BLOCK)
                    && w.getBlockState(bed(h,0).getFirst()).equals(water(3)),"No partial transfer or overwrite");
            w.setBlockAndUpdate(breach,water(2));
            test.assertTrue(read(p,h,false)==null,"Mismatched repair needs a reset");
            touch(q,voice(h),true);
            test.assertTrue(Arrays.equals(read(p,h,false),START),"Re-prime only repaired lining");
            solve(p,h);
            test.assertTrue(Arrays.equals(read(q,h,false),GOAL),"The second player sees the shared water");
            for(int i=0;i<3;i++)for(var pos:bed(h,i))
                test.assertTrue(w.getFluidState(pos).isEmpty(),"No free water can escape");
            touch(q,voice(h),false);
            touch(p,voice(h),false);
            var crowd=w.getEntitiesOfClass(Undertow.class,new AABB(h).inflate(10));
            test.assertTrue(crowd.size()==3,"One Keeper and two Archivists, difficulty "+w.getDifficulty()+", found "+crowd.size());
            var k=crowd.stream().filter(a->a.getType()==Undertow.KEEPER).findFirst().orElseThrow();
            touch(q,voice(h),true);
            test.assertTrue(Arrays.equals(read(p,h,false),GOAL),"No reset during an encounter");
            go(p,w,h.offset(15,0,0));
            test.assertTrue(!k.hurtServer(w,p.damageSources().playerAttack(p),999),"Cannot snipe from town");
            go(p,w,h.south(3));
            k.hurtServer(w,p.damageSources().playerAttack(p),999);
            test.assertTrue(quiet(w,h) && !Undertow.running(w,h),"Winning silences this transmitter");
            for(var user:List.of(p,q)){
                touch(user,voice(h),false);
                touch(user,voice(h),false);
                test.assertTrue(user.getInventory().countItem(ShoreReply.TABLE.asItem())==1,"One projector per listener");
                var table=h.north(7);
                w.setBlockAndUpdate(table,ShoreReply.TABLE.defaultBlockState());
                MarsGameTests.touch(user,table);
                test.assertTrue(user.getInventory().countItem(ShoreReply.CHART)==1,"Intercept alone unlocks the Station Zero bearing");
                user.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.PAPER,2));
                touch(user,voice(h),false);
                test.assertTrue(user.getMainHandItem().getCount()==1,"Replacement costs a sheet");
            }
        }finally{
            go(p,home,back);
            go(q,home,back);
        }
        test.succeed();
    }

    @GameTest public void highWaterMarks(GameTestHelper t){
        var h=new BlockPos(-23,60,-10);
        var floor=Vec3.atBottomCenterOf(h);
        t.assertTrue(inside(floor.add(-9,-.875,0),h) && inside(floor.add(0,0,-9),h),"Pool floor and horn are inside");
        t.assertTrue(!inside(floor.add(5,0,14),h) && !inside(floor.add(11,0,10),h)
                && !inside(floor.add(10,11,0),h),"Passage and neighboring caves are outside the waves");
        var a=Vec3.ZERO;
        t.assertTrue(!Undertow.danger(a,a,true,3) && Undertow.danger(a.add(4,0,0),a,true,3)
                && !Undertow.danger(a.add(8,0,0),a,true,3),"Hollow ring leaves an inner and outer refuge");
        t.assertTrue(Undertow.danger(a,a,false,1.35) && !Undertow.danger(a.add(2,0,0),a,false,1.35),
                "Step clear of a fixed column");
        t.succeed();
    }
}
