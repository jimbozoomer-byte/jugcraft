package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.*;

/** Real generated pens and live navigation, without repositioning the staff. */
public final class LunarRoundsReview implements FabricClientGameTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static Lunaryan hand(ServerLevel w,BlockPos c){
        var hands=w.getEntitiesOfClass(Lunaryan.class,new AABB(c).inflate(32),e->e.role()==Lunaryan.Role.RANCHER);
        check(hands.size()==1,"Expected one working hand, found "+hands.size());
        return hands.getFirst();
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            host.runCommand("gamerule minecraft:advance_time false");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=enter(world,LunarDistricts.Kind.MILK);
            ctx.waitTicks(120);
            view(ctx,world,c,0,2,12,0,12,"pens");
            for(int time:new int[]{0,500,1000,1500}){
                host.runCommand("time set "+time);
                var dest=MilkRounds.Walk.stopAt(c,time);
                ctx.waitTicks(150);
                host.runOnServer(server->{
                    var w=server.getLevel(Spaceflight.MOON);
                    var npc=hand(w,c);
                    check(npc.blockPosition().equals(dest),"Round "+time+" wanted "+dest+" got "+npc.position());
                });
                view(ctx,world,c,dest.getX()-c.getX(),1,dest.getZ()-c.getZ()-3,0,10,"stop_"+time);
                view(ctx,world,c,0,2,12,0,12,"aisle_"+time);
            }
            view(ctx,world,c,5.4,1.4,18.1,25,12,"pail");
            var called=host.computeOnServer(server->{
                var w=server.getLevel(Spaceflight.MOON);
                var p=server.getPlayerList().getPlayers().getFirst();
                var npc=hand(w,c);
                var herd=MilkRounds.count(w,c,p);
                check(herd.adults()==3 && herd.calves()==1 && herd.ready()==3,"Generated herd "+herd);
                var cow=w.getEntitiesOfClass(MoonCow.class,new AABB(c).inflate(32),
                        e->!e.isBaby() && e.getX()>c.getX()).getFirst();
                cow.snapTo(c.getX()+9.2,c.getY()+1,c.getZ()+19.2,180,0);
                p.teleportTo(c.getX()+6.5,c.getY()+1,c.getZ()+15.5);
                check(MilkRounds.count(w,c,p).nearest()==cow,"Call the east adult from the back of the pen");
                npc.mobInteract(p,InteractionHand.MAIN_HAND);
                Lunaryan.staff(w,new LunarDistricts.Site(c,LunarDistricts.Kind.MILK));
                check(npc==hand(w,c),"Repeated staffing preserves the mobile hand");
                return cow.getUUID();
            });
            ctx.waitTicks(100);
            host.runOnServer(server->{
                var w=server.getLevel(Spaceflight.MOON);
                var cow=(MoonCow)w.getEntity(called);
                check(cow.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(c.offset(6,1,17)))<1.8,
                        "Cow should approach the rail, got "+cow.position()+" relative to "+c);
                check(!w.getBlockState(c.offset(6,1,16)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN),
                        "Keep the gate closed");
            });
            view(ctx,world,c,5,1.1,14,0,9,"called");
        }
    }
}
