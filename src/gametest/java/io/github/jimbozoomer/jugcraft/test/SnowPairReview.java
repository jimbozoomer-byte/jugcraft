package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.snowmobile.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.CameraType;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.server.MinecraftServer;
import io.github.jimbozoomer.jugcraft.grave.*;

public final class SnowPairReview extends PairedClients implements FabricClientGameTest {
    static Snowcat car(MinecraftServer s){return s.overworld().getEntitiesOfClass(Snowcat.class,new AABB(-60,60,-60,60,110,90)).getFirst();}
    static void ride(MinecraftServer s,String name){
        var p=s.getPlayerList().getPlayerByName(name);var cat=car(s);
        p.setItemInHand(InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
        var result=cat.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        check(p.getVehicle()==cat,"board "+name+" "+result+" seat "+cat.seat(p)+" alive "+p.isAlive());
    }
    @Override public void runTest(ClientGameTestContext c){
        if(Boolean.getBoolean("pair.peer")){
            try{
                join(c);
                c.getInput().pressKey(InputConstants.KEY_F1);
                for(int n:new int[]{4,8}){
                    waitFor(c,"board"+n);
                    c.waitFor(mc->mc.player.getVehicle() instanceof Snowcat v && v.seat(mc.player)==n-1,800);
                    c.runOnClient(mc->{mc.gui.setScreen(null);mc.gui.toastManager().clear();});c.getInput().holdKey(o->o.keyUp);c.waitTicks(18);c.getInput().releaseKey(o->o.keyUp);
                    c.runOnClient(mc->{mc.player.setYRot(-69);mc.player.setXRot(4);});
                    c.waitTicks(16);c.takeScreenshot("window"+n);mark("window"+n,"yes");
                    waitFor(c,"moving"+n);
                    c.runOnClient(mc->check(mc.player.getVehicle() instanceof Snowcat v && v.seat(mc.player)==n-1 && v.getPassengers().size()==n,"Full cabin stable on passenger client"));
                    c.runOnClient(mc->{mc.player.setYRot(mc.player.getVehicle().getYRot());mc.player.setXRot(0);});
                    c.waitTicks(15);c.takeScreenshot("rear"+n);
                    c.getInput().holdKey(o->o.keyShift);c.waitTicks(6);c.getInput().releaseKey(o->o.keyShift);
                    c.waitFor(mc->mc.player.getVehicle()==null,500);mark("exit"+n,"yes");
                }
                waitFor(c,"done");leave(c);return;
            }catch(Exception e){throw new RuntimeException(e);}
        }
        try(var w=server(c);var conn=w.connect()){
            conn.waitForChunksRender();
            invite(c,w);
            w.runCommand("difficulty peaceful");
            w.runCommand("gamemode creative @a");w.runCommand("clear @a");
            w.runCommand("tp @a 0 85 -4");
            w.runCommand("fill -24 84 -20 24 84 46 minecraft:snow_block");
            w.runCommand("weather clear");
            c.getInput().pressKey(InputConstants.KEY_F1);
            for(int n:new int[]{4,8}){
                w.runCommand("time set day");
                w.runCommand("tp @a 0 85 -4 0 0");c.waitTicks(15);
                w.runCommand("summon jugcraft:"+(n==4?"crew_snowcat":"expedition_snowcoach")+" 0 85 0");
                w.runOnServer(s->{
                    ride(s,"MusicLead");
                    s.getPlayerList().getPlayerByName("MusicLead").stopRiding();
                });
                for(int i=1;i<=n-2;i++){
                    w.runCommand("summon minecraft:mannequin 0 85 -6 {Tags:[\"filler\"],immovable:1b}");
                    w.runOnServer(s->{
                        var cat=car(s);
                        var dummy=s.overworld().getEntities((net.minecraft.world.entity.Entity)null,new AABB(-1,84,-7,1,88,-5),e->e instanceof net.minecraft.world.entity.decoration.Mannequin&&!e.isPassenger()).getFirst();
                        check(dummy.startRiding(cat,true,true),"Place stand-in");
                    });
                }
                w.runOnServer(s->ride(s,"EchoPeer"));
                double parked=w.computeOnServer(s->car(s).getZ());
                mark("board"+n,"yes");waitFor(c,"window"+n);
                w.runOnServer(s->{check(Math.abs(car(s).getZ()-parked)<.05,"Passenger throttle ignored");ride(s,"MusicLead");});
                c.waitFor(mc->mc.player.getVehicle() instanceof Snowcat v && v.seat(mc.player)==0 && v.getPassengers().size()==n,800);
                c.runOnClient(mc->{mc.gui.setScreen(null);mc.gui.toastManager().clear();mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});
                c.waitTicks(12);c.takeScreenshot("full"+n);
                c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
                c.runOnClient(mc->{mc.gui.setScreen(null);mc.gui.toastManager().clear();});c.getInput().holdKey(o->o.keyUp);c.waitTicks(18);
                c.getInput().holdKey(o->o.keyRight);c.waitTicks(16);c.getInput().releaseKey(o->o.keyRight);
                c.getInput().releaseKey(o->o.keyUp);c.getInput().holdKey(o->o.keyJump);c.waitTicks(30);c.getInput().releaseKey(o->o.keyJump);
                w.runOnServer(s->{var v=car(s);check(v.getZ()>1&&Math.abs(v.getYRot())>1,"Actual driver steers "+v.position()+" yaw "+v.getYRot());});
                w.runCommand("time set midnight");
                mark("moving"+n,"yes");waitFor(c,"exit"+n);
                w.runOnServer(s->{var p=s.getPlayerList().getPlayerByName("EchoPeer");check(!car(s).getBoundingBox().intersects(p.getBoundingBox()),"Passenger safely outside");});
                w.runCommand("ride MusicLead dismount");w.runCommand("kill @e[tag=filler]");
                w.runOnServer(s->car(s).discard());c.waitTicks(15);
            }
            mark("done","yes");waitFor(c,"left");
        }
    }
}
