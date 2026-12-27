package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.pets.Pets;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Bellmarket.*;
import static io.github.jimbozoomer.jugcraft.space.ChoirGameTests.press;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.MOON;

public final class BellmarketGameTests {
    private static void visit(ServerPlayer p,ServerLevel w,BlockPos at){
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0,true);
    }
    static void reply(ServerPlayer p,BlockPos c){
        var song=new Duet(p.level(),c);
        for(int i=3;i>=0;i--)press(p,keyAt(c,-1,song.notes[i]));
    }
    @GameTest
    public void neighboringPerformersHaveSeparateScores(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(MOON);
        if(w==null){h.succeed();return;}
        var c=LunarGameTests.find(w,Kind.BELL).center();
        for(int side:new int[]{-1,1})w.getChunkAt(keyAt(c,side,2));
        var a=TestPlayers.survivor(h);var b=TestPlayers.survivor(h);
        for(var p:new ServerPlayer[]{a,b}){
            visit(p,w,stage(c).north(2));
            press(p,stage(c));press(p,stage(c));
            h.assertTrue(p.getInventory().countItem(FRAGMENT)==1,"Take one fragment");
        }
        reply(b,c);
        h.assertTrue(b.getInventory().countItem(COCOON)==0,"An unrepaired bell cannot hatch");
        a.getInventory().clearContent();
        var shard=new ItemStack(FRAGMENT);
        repair(a,c,shard);
        h.assertTrue(shard.isEmpty(),"Tuning spends one shard");
        press(a,stage(c));
        var tune=new Duet(w,c);
        press(a,keyAt(c,-1,(tune.notes[3]+1)%3));
        press(b,stage(c));reply(b,c);
        h.assertTrue(b.getInventory().countItem(COCOON)==0,"Cannot borrow another repair");
        for(int i=0;i<36;i++)a.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        reply(a,c);
        h.assertTrue(a.getInventory().countItem(COCOON)==0,"No room yet");
        a.getInventory().setItem(7,ItemStack.EMPTY);
        press(a,keyAt(c,-1,tune.notes[0]));
        a.getInventory().setItem(8,ItemStack.EMPTY);
        press(a,stage(c));reply(a,c);
        h.assertTrue(a.getInventory().countItem(COCOON)==1,"Retry last note and no duplicate on encore");
        h.succeed();
    }
    @GameTest
    public void hatchNeedsRoomAndRegistersOwnership(GameTestHelper h){
        var w=h.getLevel();var p=TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(1,2,1));
        var hand=InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new ItemStack(COCOON));
        var hit=new BlockHitResult(Vec3.atCenterOf(at.below()),Direction.UP,at.below(),false);
        w.setBlockAndUpdate(at,Blocks.STONE.defaultBlockState());
        COCOON.useOn(new UseOnContext(p,hand,hit));
        h.assertTrue(p.getItemInHand(hand).is(COCOON),"Blocked hatch leaves the cocoon intact");
        w.setBlockAndUpdate(at,Blocks.AIR.defaultBlockState());
        visit(p,w,at.east(2));
        COCOON.useOn(new UseOnContext(p,hand,hit));
        var pets=w.getEntitiesOfClass(BellMoth.class,new AABB(at));
        h.assertTrue(pets.size()==1 && p.getItemInHand(hand).isEmpty(),"One moth per cocoon");
        var moth=pets.getFirst();
        h.assertTrue(p.getUUID().equals(Pets.owner(moth)),"Native pet ownership");
        BellMoth.echo(TestPlayers.survivor(h),1);
        h.assertTrue(moth.color()==0,"Ignore someone else's tune");
        BellMoth.echo(p,2);
        h.assertTrue(moth.color()==3,"Echo the owner's crescent tone");
        h.succeed();
    }
    static void supply(ServerLevel w,BlockPos c){
        var master=c.offset(-5,4,-22);
        var machine=(io.github.jimbozoomer.jugcraft.machine.MachineBlockEntity)w.getBlockEntity(master);
        var vent=(LifeSupport.Unit)w.getBlockEntity(c.offset(-5,4,-21));
        var gas=Atmosphere.of(w);
        machine.setItem(0,new ItemStack(Items.CHARCOAL,3));
        vent.water.fill(net.minecraft.world.level.material.Fluids.WATER,1000);
        for(int i=1;i<=1200;i++){
            machine.serverTick(w,master,w.getBlockState(master));
            if(i%20==0){gas.queue(vent);gas.step(w);}
        }
    }
    @GameTest
    public void publicRoomNeedsRealPowerWaterAndIntactWalls(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(MOON);
        if(w==null){h.succeed();return;}
        var site=LunarGameTests.find(w,Kind.BELL);var c=site.center();
        for(int x:new int[]{-10,0})for(int z:new int[]{-26,-17})w.getChunkAt(c.offset(x,0,z));
        var inside=c.offset(-7,5,-21);var gas=Atmosphere.of(w);
        var room=Atmosphere.survey(w,inside);
        h.assertTrue(room.seal()==Atmosphere.Seal.CLOSED,"Room starts sealed: "+room.seal()+" "+room.opening());
        h.assertTrue(gas.safePressure(w,inside)==0,"No free air");
        supply(w,c);
        h.assertTrue(gas.safePressure(w,inside)>=Atmosphere.SAFE,"Charcoal and water make air");
        h.assertTrue(gas.safePressure(w,c.offset(-2,5,-19))==0,"Public hallway still needs a suit");
        var p=TestPlayers.survivor(h);
        var outside=c.offset(-3,4,-19);var inner=c.offset(-5,4,-19);
        visit(p,w,outside.east());press(p,outside);complete(w,outside);
        if(!w.getBlockState(outside).getValue(PressureDoor.OPEN)){
            var chamber=Atmosphere.survey(w,outside.west());
            var hall=Atmosphere.survey(w,outside.east());
            h.assertTrue(false,"Outer hatch at "+outside+" must open. Chamber "+chamber.seal()+"/"+chamber.cells().size()
                    +", hall "+hall.seal()+"/"+hall.cells().size()+" near "+hall.opening()
                    +", framed "+Atmosphere.framed(w,outside,Direction.WEST,chamber,hall)
                    +", exposed crew "+Atmosphere.exposedCrew(w,chamber,outside));
        }
        visit(p,w,outside.west());press(p,inner);complete(w,inner);
        h.assertTrue(!w.getBlockState(outside).getValue(PressureDoor.OPEN) && w.getBlockState(inner).getValue(PressureDoor.OPEN),"Interlock");
        h.assertTrue(gas.safePressure(w,inside)>=Atmosphere.SAFE,"A cycle preserves pressure");
        press(p,inner);
        // Open a window beside the vent into the hall.
        var pane=c.offset(-5,6,-21);
        var glass=w.getBlockState(pane);
        w.removeBlock(pane,false);
        try{
            gas.queue((LifeSupport.Unit)w.getBlockEntity(c.offset(-5,4,-21)));gas.step(w);
            h.assertTrue(gas.safePressure(w,inside)==0,"Breaking the seal vents the cabin");
        }finally{w.setBlockAndUpdate(pane,glass);}
        h.succeed();
    }
    private static void complete(ServerLevel w,BlockPos at){
        ((PressureDoor.Bellows)w.getBlockEntity(at)).opensAt=w.getGameTime();
        ((PressureDoor)Station.HATCH).tick(w.getBlockState(at),w,at,w.getRandom());
    }
    @GameTest
    public void chimeGalleryUsesBothDoorHalves(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(MOON);
        if(w==null){h.succeed();return;}
        var c=LunarGameTests.find(w,Kind.BELL).center();
        var p=TestPlayers.survivor(h);
        var open=net.minecraft.world.level.block.DoorBlock.OPEN;
        for(int i=0;i<3;i++){
            var foot=c.offset(6,4,-23+2*i);
            w.getChunkAt(foot);visit(p,w,foot.west());
            h.assertTrue(w.getBlockState(foot).is(DOORS[i]) && w.getBlockState(foot.above()).is(DOORS[i]),"Door pair");
            press(p,foot.above());
            h.assertTrue(w.getBlockState(foot).getValue(open) && w.getBlockState(foot.above()).getValue(open),"Both halves open");
            press(p,foot);
            h.assertTrue(!w.getBlockState(foot.above()).getValue(open),"Both halves close");
        }
        h.succeed();
    }
    @GameTest
    public void pastureAccessStaysClear(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(MOON);
        if(w==null){h.succeed();return;}
        var c=LunarGameTests.find(w,Kind.MILK).center();
        for(int s:new int[]{-1,1}){
            var gate=c.offset(6*s,1,16);
            w.getChunkAt(gate);
            h.assertTrue(w.getBlockState(gate).is(LunarTimber.PEAR.gate),"Pen has a Milkglass pear gate");
            for(int dz:new int[]{-2,-1,1})for(int dy=0;dy<2;dy++)
                h.assertTrue(w.isEmptyBlock(gate.offset(0,dy,dz)),"Clear gate approach");
            for(int x=1;x<=8;x++)for(int y=1;y<=2;y++)
                h.assertTrue(w.isEmptyBlock(c.offset(x*s,y,22)),"Clear dairy aisle");
        }
        h.succeed();
    }
}
