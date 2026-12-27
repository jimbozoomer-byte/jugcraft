package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import io.github.jimbozoomer.jugcraft.clockwork.HourKeeper.Court;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

public final class WorkshopReview implements FabricClientGameTest {
    private static final BlockPos DIAL=new BlockPos(16,65,4);
    private static final BlockPos CENTER=new BlockPos(208,64,16);
    private static void check(boolean ok,String why) { if (!ok) throw new AssertionError(why); }
    private static boolean use(ServerPlayer p,BlockPos pos,boolean crouch) {
        p.setShiftKeyDown(crouch);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        var result=UseBlockCallback.EVENT.invoker().interact(p,p.level(),InteractionHand.MAIN_HAND,hit);
        p.setShiftKeyDown(false);
        return result.consumesAction();
    }
    private static void tp(TestSingleplayerContext w,double x,double y,double z,double yaw,double pitch) {
        w.getServer().runCommand(String.format(Locale.ROOT,
                "execute in jugcraft:meridian run tp @a %.2f %.2f %.2f %.2f %.2f",x,y,z,yaw,pitch));
    }
    private static void shot(ClientGameTestContext ctx,TestSingleplayerContext w,String name,
                             double x,double y,double z,double yaw,double pitch) {
        String at=(int)Math.floor(x)+" "+((int)Math.floor(y)-1)+" "+(int)Math.floor(z)+" ";
        String support="execute in jugcraft:meridian run setblock "+at;
        if (y>65) w.getServer().runCommand(support+"minecraft:barrier keep");
        tp(w,x,y,z,yaw,pitch);
        ctx.waitTicks(21);
        w.getConnection().waitForChunksRender();
        ctx.takeScreenshot("workshop_"+name);
        if (y>65) w.getServer().runCommand("execute in jugcraft:meridian if block "+at+"minecraft:barrier run setblock "+at+"air");
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var w=ctx.worldBuilder().adjustSettings(s->{
            for (var preset:s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runCommand("gamemode creative @p");
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                MeridianGameTests.vision(p);
                check(MeridianGameTests.watch(p),"Market entry");
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            });
            ctx.waitTicks(20);
            tp(w,16.5,65,6.6,180,24);
            ctx.waitTicks(6);
            w.getServer().runOnServer(server->check(use(server.getPlayerList().getPlayers().getFirst(),DIAL,true),"Hall entrance"));
            ctx.waitTicks(125);
            var gate=CENTER.offset(0,1,13);
            tp(w,208.5,65,27,0,24);
            ctx.waitTicks(7);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(Hours.below(p.position()),"In the hall");
                check(use(p,gate,true),"Workshop entrance");
            });
            ctx.waitTicks(105);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(Workshop.within(p.position())&&MeridianVisits.visiting(p),"Workshop landing "+p.position());
                check(Workshop.book(p).visits()==1,"Iona remembers this trip");
                String[] exhibits={"tide_world","ember_world","orchard_world","impossible_clock"};
                for(int i=0;i<exhibits.length;i++){
                    var pos=Workshop.CENTER.offset(i<2?-5:5,2,i%2==0?2:-2);
                    var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(pos).getBlock());
                    check(id.equals(io.github.jimbozoomer.jugcraft.Jugcraft.id("meridian_"+exhibits[i])),
                            "Expected "+exhibits[i]+" on its pedestal, found "+id);
                }
                check(!use(p,Workshop.CENTER.above(),false),"Distance check");
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            shot(ctx,w,"arrival",400.5,65,23.5,180,-16);
            shot(ctx,w,"iona",400.5,65,13.5,180,-32);
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            shot(ctx,w,"bench",400.5,65,19.2,180,13);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var press=Workshop.CENTER.above();
                check(use(p,press,false)&&Workshop.book(p).made()==0,"Wrong pair is harmless");
                check(use(p,press.west(),true)&&Workshop.book(p).core()==2,"Reverse wraps");
                check(use(p,press.west(),false)&&Workshop.book(p).core()==0,"Forward wraps");
                check(use(p,press,true)&&Workshop.book(p).made()==0,"Hint does not spend an attempt");
                // Leave no empty main inventory slot for the first model.
                for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
                for(int i=0;i<3;i++){
                    if(i>0)check(use(p,press.west(),false),"Turn core");
                    check(use(p,press.east(),false),"Turn sky");
                    check(use(p,press,false),"Assemble");
                    if(i==0){
                        check(Workshop.book(p).outstanding()==1,"Hold the gift when full");
                        for(int slot=0;slot<36;slot++)p.getInventory().setItem(slot,ItemStack.EMPTY);
                        server.getCommands().performPrefixedCommand(p.createCommandSourceStack(),"meridian gifts");
                        check(Workshop.book(p).outstanding()==0,"Claim after freeing space");
                    }
                    check(use(p,press,false),"Repeat");
                }
                var b=Workshop.book(p);
                check(b.made()==7&&b.paid()==15&&b.outstanding()==0,"All four delivered");
                for(String name:new String[]{"tide_world","ember_world","orchard_world","impossible_clock"}){
                    var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                            io.github.jimbozoomer.jugcraft.Jugcraft.id("meridian_"+name));
                    check(p.getInventory().countItem(item)==1,"One "+name);
                }
            });
            ctx.waitTicks(7);
            ctx.runOnClient(mc->check(Workshop.book(mc.player).made()==7,"Private score synced"));
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            // All three commissions arrived in the same server tick. Inspect the
            // first miniature as it arrives, then allow the brass seal to close.
            ctx.waitTicks(27);ctx.takeScreenshot("workshop_delivery");ctx.waitTicks(19);
            shot(ctx,w,"finished",396.5,65,18.5,-161,-20);
            shot(ctx,w,"moonpool",398.4,65,18.5,90,-10);
            shot(ctx,w,"clock",402.6,65,14.5,-90,-10);
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            tp(w,400.5,65,24,0,20);
            ctx.waitTicks(6);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var ticket=MeridianVisits.record(p).trip().orElseThrow();
                check(use(p,Workshop.CENTER.offset(0,1,10),false),"Return dial");
                check(p.getX()<32&&MeridianVisits.record(p).trip().orElseThrow().equals(ticket),"Same trip and deadline");
            });
            // Re-enter in the same trip. A remembered bench must not pay out twice.
            tp(w,16.5,65,6.6,180,24);
            ctx.waitTicks(6);
            w.getServer().runOnServer(server->check(use(server.getPlayerList().getPlayers().getFirst(),DIAL,true),"Hall re-entry"));
            ctx.waitTicks(35);
            tp(w,208.5,65,27,0,24);
            ctx.waitTicks(6);
            w.getServer().runOnServer(server->check(use(server.getPlayerList().getPlayers().getFirst(),gate,true),"Workshop re-entry"));
            ctx.waitTicks(35);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var b=Workshop.book(p);
                check(Workshop.within(p.position())&&b.visits()==1&&b.paid()==15&&b.core()==2&&b.sky()==0,"Remembered this visit");
            });
            w.getServer().runCommand("execute as @p run meridian leave");
            ctx.waitTicks(16);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(p.level()==server.overworld()&&MeridianVisits.record(p).trip().isEmpty(),"Returned home");
            });
        }
    }
}
