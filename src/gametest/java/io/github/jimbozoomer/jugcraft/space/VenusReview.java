package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.check;

/** Click the sixth chart card, visit both nursery and merchant on foot, then take the glass home. */
public final class VenusReview implements FabricClientGameTest {
    private void photograph(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,double x,double y,double z,
                            int yaw,int pitch,String name){
        world.getServer().runCommand("execute in jugcraft:venus run tp @p "+(c.getX()+.5+x)+" "+(c.getY()+y)+" "+(c.getZ()+.5+z)+" "+yaw+" "+pitch);
        ctx.waitTicks(16);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("venus_"+name);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())if(preset.preset().is(WorldPresets.NORMAL))settings.setWorldType(preset);
            settings.setSeed("42");settings.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
        }).create()){
            var host=world.getServer();
            var home=DriftHarborReview.equipFlight(world);
            DriftHarborReview.fly(ctx,world,Port.VENUS);
            var center=host.computeOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var lander=(Lander)p.getVehicle();
                check(lander.fuel()==3,"One fuel to the Venus dock");
                p.stopRiding();
                return OrchidFlotilla.center(p.level().getSeed(),p.blockPosition());
            });
            ctx.waitTicks(90);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var path=new ExpeditionPath(p);
                var basket=center.offset(-29,3,3);
                var hit=path.reach(basket);
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
                check(p.getInventory().countItem(OrchidFlotilla.NECTAR)==2,"Picked a ripe basket on the raised nursery barge");
                var keepers=p.level().getEntitiesOfClass(OrchidApothecary.class,new AABB(center).inflate(48));
                check(keepers.size()==1,"One apothecary at the market");
                var keeper=keepers.getFirst();
                path.walk(keeper.blockPosition(),v->v.distanceToSqr(keeper.position())<9);
                keeper.mobInteract(p,InteractionHand.MAIN_HAND);
                var counter=(MerchantMenu)p.containerMenu;
                int pane=-1;
                for(int i=0;i<counter.getOffers().size();i++)if(counter.getOffers().get(i).getResult().is(OrchidFlotilla.PANE.asItem()))pane=i;
                check(pane>=0,"Greenhouse pane trade");
                counter.setSelectionHint(pane);counter.tryMoveItems(pane);counter.quickMoveStack(p,2);p.closeContainer();
                check(p.getInventory().countItem(OrchidFlotilla.NECTAR)==0 && p.getInventory().countItem(OrchidFlotilla.PANE.asItem())==6,
                        "Exchanged this harvest for six panes");
                var ship=p.level().getEntitiesOfClass(Lander.class,new AABB(center).inflate(48)).getFirst();
                path.walk(ship.blockPosition(),v->v.distanceToSqr(ship.position())<=12);
                ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                check(ship.pilot()==p,"Reboarded at the bow");
            });
            DriftHarborReview.fly(ctx,world,Port.HOME);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(((Lander)p.getVehicle()).fuel()==2 && p.blockPosition().distSqr(home)<32,"One return fuel, original berth");
                check(p.getInventory().countItem(OrchidFlotilla.PANE.asItem())==6,"The greenhouse glass made it home");
                p.stopRiding();
            });
            host.runCommand("gamemode spectator @p");
            ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);
            host.runOnServer(server->{
                var venus=server.getLevel(Spaceflight.VENUS);
                var ground=center.offset(32,-2,24);
                venus.getChunkAt(ground);
                var balloon=io.github.jimbozoomer.jugcraft.agriculture.HotAirBalloonItem.setUp(venus,ground,
                        io.github.jimbozoomer.jugcraft.agriculture.HotAirBalloon.Kind.ORCHID,180,0);
                check(balloon!=null,"Freight berth has clearance for the trade balloon");
                io.github.jimbozoomer.jugcraft.agriculture.MooringPostBlock.toggle(venus,center.offset(37,-1,28));
            });
            photograph(ctx,world,center,50,5,42,136,1,"trade_balloon");
            photograph(ctx,world,center,47,28,57,140,16,"flotilla");
            photograph(ctx,world,center,-1,3.4,18,176,0,"market_deck");
            photograph(ctx,world,center,2.2,3.0,-2,147,17,"apothecary");
            photograph(ctx,world,center,35.4,1.1,-20.2,148,10,"shearing_raft");
            photograph(ctx,world,center,-31,5.1,6.4,159,20,"orchid_nursery");
        }
    }
}
