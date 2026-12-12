package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.snowmobile.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

public final class SnowcatGameTests {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static final Input GAS=new Input(true,false,false,false,false,false,false);
    private static final Input TURN=new Input(true,false,false,true,false,false,false);
    private static final Input STOP=new Input(false,false,false,false,true,false,false);
    private static final Input BACK=new Input(false,true,false,false,false,false,false);

    private static void yard(GameTestHelper h,int height,java.util.function.Consumer<BlockPos> body){
        var l=h.getLevel();
        BlockPos origin=h.absolutePos(new BlockPos(2,height,2));
        Map<BlockPos,BlockState> before=new HashMap<>();
        try{
            for(var p:BlockPos.betweenClosed(origin.offset(-8,0,-9),origin.offset(8,0,21))){
                before.put(p.immutable(),l.getBlockState(p));
                l.setBlock(p,Blocks.SNOW_BLOCK.defaultBlockState(),2);
            }
            body.accept(origin);
        }finally{
            for(var cat:l.getEntitiesOfClass(Snowcat.class,new AABB(origin).inflate(30,4,30)))cat.discard();
            before.forEach((p,s)->l.setBlock(p,s,2));
        }
    }
    private static ServerPlayer player(GameTestHelper h,BlockPos p){
        var rider=h.makeMockServerPlayerInLevel();
        rider.setGameMode(GameType.SURVIVAL);
        rider.snapTo(p.getX()+.5,p.getY()+1,p.getZ()-2.5,0,0);
        return rider;
    }
    private static boolean deploy(ServerPlayer p,BlockPos at,boolean tour){
        p.setItemInHand(HAND,new ItemStack(tour?SnowVehicles.COACH_KIT:SnowVehicles.CREW_KIT));
        var hit=new BlockHitResult(Vec3.atCenterOf(at).add(0,.5,0),Direction.UP,at,false);
        return p.getMainHandItem().useOn(new UseOnContext(p,HAND,hit)).consumesAction();
    }
    private static Snowcat park(GameTestHelper h,BlockPos floor,ServerPlayer owner,boolean tour){
        h.assertTrue(deploy(owner,floor,tour)&&owner.getMainHandItem().isEmpty(),"Deploy at normal reach");
        Snowcat cat=h.getLevel().getEntitiesOfClass(Snowcat.class,new AABB(floor).inflate(5)).getFirst();
        cat.tick();
        h.assertTrue(!cat.getBoundingBox().intersects(owner.getBoundingBox()),"Leave room behind the vehicle");
        return cat;
    }
    private static boolean board(ServerPlayer p,Snowcat cat){
        p.setItemInHand(HAND,ItemStack.EMPTY);
        cat.interact(p,HAND,Vec3.ZERO);
        return p.getVehicle()==cat;
    }
    private static void drive(ServerPlayer p,Snowcat cat,Input input,int ticks){
        p.setLastClientInput(input);
        for(int i=0;i<ticks;i++)cat.tick();
    }
    @GameTest public void fullCabinsReserveTheWheelAndKeepSeatsStable(GameTestHelper h){
        for(boolean tour:new boolean[]{false,true})yard(h,tour?144:136,pos->{
            var owner=player(h,pos);
            var cat=park(h,pos,owner,tour);
            int n=tour?8:4;
            List<ServerPlayer> riders=new ArrayList<>();riders.add(owner);
            for(int i=1;i<n;i++){
                var guest=player(h,pos);riders.add(guest);
                h.assertTrue(board(guest,cat)&&cat.seat(guest)==i,"Passenger seat "+i);
            }
            var extra=player(h,pos);
            h.assertTrue(!board(extra,cat),"Owner seat stays free");
            double z=cat.getZ();
            drive(riders.get(1),cat,GAS,6);
            h.assertTrue(Math.abs(cat.getZ()-z)<.001,"A passenger alone cannot drive");
            owner.setShiftKeyDown(true);
            cat.interact(owner,HAND,Vec3.ZERO);
            h.assertTrue(!cat.isRemoved()&&owner.getMainHandItem().isEmpty(),"Cannot pack occupied cabin");
            owner.setShiftKeyDown(false);
            h.assertTrue(board(owner,cat)&&cat.seat(owner)==0,"Owner can board last");
            drive(owner,cat,GAS,10);drive(owner,cat,TURN,8);
            h.assertTrue(cat.getZ()>z+.5 && Math.abs(cat.getYRot())>1,"Driver controls motion even when boarding last");
            for(var a:riders){
                Vec3 at=cat.getPassengerRidingPosition(a);
                h.assertTrue(cat.getBoundingBox().contains(at.add(0,1.35,0)),"Head below roof");
                for(var b:riders)if(a!=b)h.assertTrue(at.distanceTo(cat.getPassengerRidingPosition(b))>1,"Seats overlap");
            }
            riders.get(2).stopRiding();
            h.assertTrue(board(extra,cat)&&cat.seat(extra)==2&&cat.seat(riders.get(n-1))==n-1,"Reuse the middle vacancy");
            for(var rider:List.copyOf(cat.getPassengers()))rider.stopRiding();
        });
        h.succeed();
    }
    @GameTest public void obstructedDeploymentSafeExitAndOwnerPacking(GameTestHelper h){
        yard(h,153,pos->{
            var owner=player(h,pos);
            var obstacle=pos.offset(1,2,1);
            BlockState was=h.getLevel().getBlockState(obstacle);
            try{
                h.getLevel().setBlock(obstacle,Blocks.STONE.defaultBlockState(),2);
                h.assertTrue(!deploy(owner,pos,true)&&owner.getMainHandItem().is(SnowVehicles.COACH_KIT),"A blocked kit stays in hand");
            }finally{h.getLevel().setBlock(obstacle,was,2);}
            var cat=park(h,pos,owner,true);
            h.assertTrue(board(owner,cat),"Enter the cab");
            var step=pos.offset(3,1,2);
            was=h.getLevel().getBlockState(step);
            try{
                h.getLevel().setBlock(step,Blocks.SNOW_BLOCK.defaultBlockState(),2);
                Vec3 exit=cat.getDismountLocationForPassenger(owner);
                var body=owner.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(exit);
                h.assertTrue(!body.intersects(cat.getBoundingBox()) && h.getLevel().noCollision(owner,body)
                        && exit.y<pos.getY()+3,"Exit onto the bank or ground beside it");
                owner.stopRiding();
            }finally{h.getLevel().setBlock(step,was,2);}
            var other=player(h,pos);other.setShiftKeyDown(true);
            cat.interact(other,HAND,Vec3.ZERO);
            h.assertTrue(!cat.isRemoved(),"Guest cannot pack");
            owner.setShiftKeyDown(true);
            cat.interact(owner,HAND,Vec3.ZERO);
            h.assertTrue(cat.isRemoved()&&owner.getInventory().countItem(SnowVehicles.COACH_KIT)==1,"Pack exactly once");
        });
        h.succeed();
    }
    @GameTest public void brakingAndReversingDifferBetweenChassis(GameTestHelper h){
        double[] stops=new double[2];
        for(boolean tour:new boolean[]{false,true})yard(h,tour?170:162,pos->{
            var owner=player(h,pos);var cat=park(h,pos,owner,tour);
            h.assertTrue(board(owner,cat),"Driver boards");
            cat.setDeltaMovement(0,0,.34);
            double z=cat.getZ();
            drive(owner,cat,STOP,25);stops[tour?1:0]=cat.getZ()-z;
            h.assertTrue(cat.braking()&&cat.getDeltaMovement().horizontalDistance()<.01,"Jump brakes to rest");
            z=cat.getZ();drive(owner,cat,BACK,15);
            h.assertTrue(cat.getZ()<z-.3,"Back reverses from rest");
            owner.stopRiding();
        });
        h.assertTrue(stops[1]>stops[0],"Coach should take longer to stop");
        h.succeed();
    }
}
