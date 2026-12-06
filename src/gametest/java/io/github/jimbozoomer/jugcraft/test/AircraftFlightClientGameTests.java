package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.aircraft.*;
import io.github.jimbozoomer.jugcraft.client.AircraftSounds;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;

/** Real passenger controls, F5 and original atlas rendering in an isolated test world. */
public final class AircraftFlightClientGameTests implements FabricClientGameTest {
    private static void assertRenderedWingDirection(Aircraft a,boolean left){
        for(float yaw:new float[]{0,90,180,-90}){
            var pose=new com.mojang.blaze3d.vertex.PoseStack();
            io.github.jimbozoomer.jugcraft.client.AircraftRenderer.applyBodyOrientation(pose,yaw,10,a.bank(1));
            var port=pose.last().pose().transformPosition(new org.joml.Vector3f(2,0,0));
            var starboard=pose.last().pose().transformPosition(new org.joml.Vector3f(-2,0,0));
            if(left ? port.y>=starboard.y : starboard.y>=port.y)
                throw new AssertionError("Rendered wing tilts away from turn: "+a.spec().name()+" yaw="+yaw);
            // The renderer now applies the shared AircraftAttitude quaternion; it must equal the
            // three PoseStack turns it replaced (the server test AircraftBankingGameTests checks the quaternion).
            var replaced=new com.mojang.blaze3d.vertex.PoseStack();
            replaced.rotateDegrees(com.mojang.math.Axis.YP,-yaw);replaced.rotateDegrees(com.mojang.math.Axis.XP,10);replaced.rotateDegrees(com.mojang.math.Axis.ZP,a.bank(1));
            for(var probe:new org.joml.Vector3f[]{new org.joml.Vector3f(2,0,0),new org.joml.Vector3f(0,2,0),new org.joml.Vector3f(0,0,2)})
                if(pose.last().pose().transformPosition(new org.joml.Vector3f(probe)).distance(replaced.last().pose().transformPosition(new org.joml.Vector3f(probe)))>1e-4F)
                    throw new AssertionError("Shared attitude differs from the PoseStack turns: "+a.spec().name()+" yaw="+yaw);
        }
    }
    private static void pilotView(ClientGameTestContext c,String kind,String side) {
        c.runOnClient(mc -> {
            var a=(Aircraft)mc.player.getVehicle();
            if(Math.abs(net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot()-a.getYRot()))>4)
                throw new AssertionError("Pilot lost the nose in "+kind+" "+side+" turn");
            if((a.getYRot()-a.yRotO)*a.bank(1)<0)
                throw new AssertionError("Bank opposes actual heading change in "+kind+" "+side);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        c.waitTicks(6);
        c.takeScreenshot("cockpit_"+kind+"_"+side);
        c.runOnClient(mc->mc.player.setYRot(mc.player.getYRot()+23));
        c.waitTicks(6);
        c.runOnClient(mc->{
            var a=(Aircraft)mc.player.getVehicle();
            if(Math.abs(net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot()-a.getYRot()-23))>4)
                throw new AssertionError("Free look was lost in "+kind);
            mc.player.setYRot(a.getYRot());
        });
        c.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        c.waitTicks(4);
    }

    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(s->s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()){
            var server=world.getServer();world.getConnection().waitForChunksRender();
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("time set noon");
            var origin=c.computeOnClient(mc->mc.player.blockPosition());
            for(String kind:AircraftSpec.ALL.keySet()){
                server.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();p.stopRiding();
                    for(var old:p.level().getEntitiesOfClass(Aircraft.class,p.getBoundingBox().inflate(150)))old.discard();
                    p.teleportTo(origin.getX(),220,origin.getZ());
                    var a=JugcraftAircraft.TYPES.get(kind).create(p.level(),EntitySpawnReason.COMMAND);
                    a.snapTo(p.getX(),220,p.getZ(),kind.equals("biplane")?165:0,0);a.setOwner(p.getUUID());p.level().addFreshEntity(a);
                    for(int i=0;i<a.spec().sockets().size();i++)if(a.spec().sockets().get(i).type().equals("boiler"))a.inventory().setItem(i,new ItemStack(Items.COAL,64));
                    p.startRiding(a);
                });
                c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
                c.getInput().holdKey(o->o.keyUp);c.getInput().holdKey(o->o.keyLeft);c.waitTicks(45);
                c.runOnClient(mc->{
                    if(!(mc.player.getVehicle() instanceof Aircraft a))throw new AssertionError("Aircraft passenger sync: "+kind);
                    if(a.power()<.1||a.animatedControl(1,1)<.5||a.bank(1)>=0)throw new AssertionError("Powered steering/animation: "+kind);
                    assertRenderedWingDirection(a,true);
                    double distance=mc.gameRenderer.mainCamera().position().distanceTo(mc.player.getEyePosition());
                    if(distance<a.spec().cameraDistance()*.7)throw new AssertionError("F5 remains inside aircraft: "+kind+" distance="+distance);
                    try{
                        var field=AircraftSounds.class.getDeclaredField("ACTIVE");field.setAccessible(true);
                        var loops=(java.util.Map<?,?>)field.get(null);
                        var sound=(net.minecraft.client.resources.sounds.SoundInstance)loops.get(a);
                        if(sound==null)throw new AssertionError("Engine loop missing: "+kind);
                        // Headless CI may have no audio device, so play() can return before
                        // resolving the resource. Resolve it before inspecting effective volume;
                        // still require a registered event and the correct rider-relative loop.
                        if(sound.getOrResolve(mc.getSoundManager())==null||sound.getSound()==net.minecraft.client.sounds.SoundManager.EMPTY_SOUND)throw new AssertionError("Engine sound resource missing: "+kind);
                        if(!sound.isRelative()||sound.getX()!=0||sound.getVolume()<=0)throw new AssertionError("Engine loop misplaced/silent: "+kind);
                    }catch(ReflectiveOperationException e){throw new AssertionError(e);}
                });
                c.takeScreenshot("aircraft_oct25_"+kind+"_turning");
                pilotView(c,kind,"left");
                c.getInput().releaseKey(o->o.keyLeft);
                c.getInput().holdKey(o->o.keyRight);c.waitTicks(kind.equals("biplane")?115:35);
                c.runOnClient(mc->{
                    var a=(Aircraft)mc.player.getVehicle();
                    if(a.animatedControl(1,1)>-.5||a.bank(1)<=0)throw new AssertionError("Right turn must lower the right wing: "+kind);
                    assertRenderedWingDirection(a,false);
                });
                c.takeScreenshot("aircraft_oct29_"+kind+"_right");
                pilotView(c,kind,"right");
                c.getInput().releaseKey(o->o.keyRight);c.getInput().releaseKey(o->o.keyUp);
                c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(12);
                c.runOnClient(mc->{
                    var a=(Aircraft)mc.player.getVehicle();
                    if(mc.gameRenderer.mainCamera().position().distanceTo(mc.player.getEyePosition())<a.spec().cameraDistance()*.7)
                        throw new AssertionError("Front F5 remains inside aircraft: "+kind);
                });
                c.takeScreenshot("aircraft_oct25_"+kind+"_front");
            }
            server.runOnServer(s->s.getPlayerList().getPlayers().getFirst().stopRiding());
            c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
        }finally{c.getInput().releaseKey(o->o.keyRight);c.getInput().releaseKey(o->o.keyLeft);c.getInput().releaseKey(o->o.keyUp);}
    }
}
