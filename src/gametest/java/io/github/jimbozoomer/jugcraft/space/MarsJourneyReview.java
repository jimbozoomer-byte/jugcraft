package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Normal survival terrain and real flight ticks. Supply a crafting table
 * and the two material lists. Stage the paid machines above the terrain,
 * power them with the crafted generator and speed up processing and walking. */
public final class MarsJourneyReview implements FabricClientGameTest {
    private static ServerPlayer player(MinecraftServer s){return s.getPlayerList().getPlayers().getFirst();}
    private BlockPos pad;
    private final MarsWorkshopGameTests mill=new MarsWorkshopGameTests();

    private void workshop(ServerPlayer p){
        var w=p.level();
        check(!p.isCreative() && !p.isSpectator(),"Survival from spawn");
        var path=new ExpeditionPath(p);
        var spawn=p.blockPosition();
        for(var delta:BlockPos.withinManhattan(BlockPos.ZERO,40)){
            if(delta.getY()!=0)continue;
            var q=spawn.offset(delta);
            w.getChunkAt(q);
            q=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
            if(!w.getBlockState(q.below()).isSolidRender() || !w.isEmptyBlock(q))continue;
            var at=Vec3.atBottomCenterOf(q.south(3));
            if(!w.getBlockState(q.south(3).below()).isSolidRender() || !w.getBlockState(q.south(4).below()).isSolidRender()
                    || !w.isEmptyBlock(q.south(4)) || !w.isEmptyBlock(q.south(3)) || !w.isEmptyBlock(q.south(3).above()))continue;
            boolean clear=true;
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
                if(w.getHeight(Heightmap.Types.MOTION_BLOCKING,q.getX()+x,q.getZ()+z)>q.getY())clear=false;
            if(!clear)continue;
            pad=q.immutable();
            path.walk(pad,v->v.distanceToSqr(at)<.01);
            break;
        }
        check(pad!=null,"Flat clearing near spawn "+spawn);
        System.out.println("[walk] Normal seed "+w.getSeed()+" spawn "+spawn+" workshop "+pad);
        check(p.getInventory().add(new ItemStack(Blocks.CRAFTING_TABLE)),"Bench");
        hold(p,Blocks.CRAFTING_TABLE);
        top(p,pad.south(4).below());
        var site=pad.south(4).east(8);
        int y=site.getY()+3;
        for(var q:BlockPos.betweenClosed(site.offset(-3,0,-3),site.offset(3,0,2)))
            y=Math.max(y,2+w.getHeight(Heightmap.Types.MOTION_BLOCKING,q.getX(),q.getZ()));
        mill.gatherWorkshop(p,site.atY(y));
        p.inventoryMenu.broadcastChanges();
    }
    private static void flight(ClientGameTestContext ctx,TestSingleplayerContext world,MarsJourneyGameTests trip,Port port){
        var host=world.getServer();
        host.runOnServer(s->trip.depart(port));
        for(int i=0;i<100;i++){
            ctx.waitTicks(8);
            if(host.computeOnServer(s->player(s).level().dimension().equals(port.key)
                    && player(s).getVehicle() instanceof Lander lander && !lander.approaching())){
                host.runOnServer(s->trip.arrive(port));
                ctx.waitTicks(20);
                return;
            }
        }
        throw new AssertionError("No touchdown on "+port);
    }
    private static void cylinder(ClientGameTestContext ctx,Item before,Item after){
        ctx.waitFor(mc->mc.player.getMainHandItem().is(before),120);
        ctx.getInput().holdKey(o->o.keyUse);
        ctx.waitTicks(2);
        ctx.getInput().releaseKey(o->o.keyUse);
        ctx.waitFor(mc->mc.player.getMainHandItem().is(after),100);
        ctx.waitTicks(8);
    }
    private static void basket(ClientGameTestContext ctx,int x){
        var delta=ctx.computeOnClient(mc->{
            var guide=mc.gui.screen();
            double k=mc.getWindow().getGuiScale();
            return new double[]{((guide.width-292)/2+x)*k-mc.mouseHandler.xpos(),
                    ((guide.height-214)/2+30)*k-mc.mouseHandler.ypos()};
        });
        ctx.getInput().moveCursor(delta[0],delta[1]);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(8);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.NORMAL))s.setWorldType(preset);
            s.setSeed("42");
            s.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
        }).create()){
            var host=world.getServer();
            var trip=new MarsJourneyGameTests();
            world.getConnection().waitForChunksRender();
            ctx.waitTicks(45);
            ctx.runOnClient(mc->mc.gui.setScreen(null));
            host.runOnServer(s->workshop(player(s)));
            ctx.waitTicks(18);
            ctx.runOnClient(mc->mc.player.connection.sendCommand("flightguide packing"));
            ctx.waitTicks(12);
            basket(ctx,146);
            ctx.takeScreenshot("factory");
            ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
            ctx.waitTicks(5);
            host.runOnServer(s->{
                mill.workshop(pad.south(4));
                player(s).inventoryMenu.sendAllDataToRemote();
            });
            ctx.waitTicks(25);
            ctx.runOnClient(mc->mc.player.connection.sendCommand("flightguide packing"));
            ctx.waitTicks(12);
            basket(ctx,200);
            ctx.takeScreenshot("stock");
            ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
            ctx.waitTicks(5);
            host.runOnServer(s->{
                mill.mill(pad.south(4));
                player(s).inventoryMenu.sendAllDataToRemote();
            });
            ctx.waitTicks(12);
            ctx.runOnClient(mc->mc.player.connection.sendCommand("flightguide packing"));
            ctx.waitTicks(12);
            ctx.takeScreenshot("basket");
            ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
            ctx.waitTicks(8);
            host.runOnServer(s->{
                var p=player(s);
                top(p,pad.south(4));
                craft(p);
                for(var item:List.of(HELMET,PACK,LEGS,BOOTS))use(p,item);
                hold(p,CYLINDER);
                p.inventoryMenu.sendAllDataToRemote();
                p.connection.teleport(p.getX(),p.getY(),p.getZ(),180,-80);
            });
            ctx.waitTicks(14);
            ctx.runOnClient(mc->mc.gui.setScreen(null));
            cylinder(ctx,CYLINDER,AIR);
            cylinder(ctx,AIR,CYLINDER);
            cylinder(ctx,CYLINDER,AIR);
            host.runOnServer(s->{
                var p=player(s);
                check(Suit.sealed(p) && Suit.air(p.getItemBySlot(EquipmentSlot.CHEST))==720
                        && p.getMainHandItem().is(AIR),"Real controls charged the pack and kept a refill");
                trip.board(p,pad);
            });
            ctx.waitTicks(18);
            flight(ctx,world,trip,Port.MARS);
            host.runOnServer(s->trip.pyramid());
            ctx.waitTicks(30);
            ctx.takeScreenshot("sea");
            flight(ctx,world,trip,Port.MOON);
            host.runOnServer(s->trip.moon());
            ctx.waitTicks(30);
            ctx.takeScreenshot("answer");
            flight(ctx,world,trip,Port.MARS);
            host.runOnServer(s->trip.studio());
            ctx.waitTicks(30);
            ctx.takeScreenshot("studio");
            flight(ctx,world,trip,Port.HOME);
            host.runOnServer(s->trip.finish());
            ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_E);
            ctx.waitTicks(12);
            ctx.takeScreenshot("returned");
        }
    }
}
