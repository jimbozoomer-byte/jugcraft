package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Normal world creation, chart mouse input, survival docking and return with a copied manifest. */
public final class DriftHarborReview implements FabricClientGameTest {
    private static void click(ClientGameTestContext ctx,int x,int y){
        var delta=ctx.computeOnClient(mc->{
            var screen=mc.gui.screen();
            float f=Math.min(1,Math.min((screen.width-8f)/FlightMenu.WIDTH,(screen.height-8f)/FlightMenu.HEIGHT));
            double k=mc.getWindow().getGuiScale()*f;
            return new double[]{(Math.round((screen.width/f-FlightMenu.WIDTH)/2)+x)*k-mc.mouseHandler.xpos(),
                (Math.round((screen.height/f-FlightMenu.HEIGHT)/2)+y)*k-mc.mouseHandler.ypos()};
        });
        ctx.getInput().moveCursor(delta[0],delta[1]);ctx.waitTicks(2);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);ctx.waitTicks(6);
    }
    static void fly(ClientGameTestContext ctx,TestSingleplayerContext world,Port target){
        var host=world.getServer();
        host.runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();((Lander)p.getVehicle()).openCustomInventoryScreen(p);});
        ctx.waitFor(mc->mc.player.containerMenu instanceof FlightMenu menu && menu.captain() && mc.gui.screen()!=null,160);
        ctx.waitTicks(12);
        click(ctx,64,39+target.ordinal()*26);
        if(target==Port.BELT)ctx.takeScreenshot("route_selection");
        ctx.waitFor(mc->mc.player.containerMenu instanceof FlightMenu menu && menu.target()==target,100);
        if(target==Port.BELT)ctx.takeScreenshot("belt_chart");
        if(target==Port.VENUS)ctx.takeScreenshot("orchid_flight_chart");
        click(ctx,64,199);
        for(int i=0;i<140;i++){
            ctx.waitTicks(6);
            if(host.computeOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                return p.level().dimension().equals(target.key) && p.getVehicle() instanceof Lander l && !l.approaching();
            }))return;
        }
        throw new AssertionError("No touchdown on "+target);
    }
    private record Position(double x,double y,double z,float yaw,boolean grounded){}
    private static Position position(TestSingleplayerContext world){
        return world.getServer().computeOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var lander=(Lander)p.getVehicle();
            return new Position(lander.getX(),lander.getY(),lander.getZ(),lander.getYRot(),lander.onGround());
        });
    }
    /** Fly this local leg with the rider's bound controls while watching the stern. */
    private static void steerTo(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos target,int cruiseY,String destination){
        ctx.getInput().holdKey(opts->opts.keyJump);
        try{
            for(int n=0;n<100 && position(world).y()<cruiseY;n++)ctx.waitTicks(3);
        }finally{ctx.getInput().releaseKey(opts->opts.keyJump);}
        check(position(world).y()>=cruiseY-2,"Lift clear of the dock");
        for(int n=0;n<360;n++){
            var pos=position(world);
            double dx=target.getX()+.5-pos.x(),dz=target.getZ()+.5-pos.z();
            if(Math.hypot(dx,dz)<1.9)break;
            double turn=net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx,dz))-pos.yaw());
            if(Math.abs(turn)>6){
                var key=turn>0 ? ctx.computeOnClient(mc->mc.options.keyRight) : ctx.computeOnClient(mc->mc.options.keyLeft);
                ctx.getInput().holdKey(opts->key);
                try{ctx.waitTicks(Math.clamp((int)(Math.abs(turn)/2.3),1,8));}
                finally{ctx.getInput().releaseKey(opts->key);}
            }else{
                ctx.getInput().holdKey(opts->opts.keyUp);
                try{ctx.waitTicks(Math.hypot(dx,dz)>4?8:3);}
                finally{ctx.getInput().releaseKey(opts->opts.keyUp);}
            }
        }
        ctx.waitTicks(12);
        var over=position(world);
        check(Math.hypot(over.x()-target.getX()-.5,over.z()-target.getZ()-.5)<3,"Steer over the ice tender: "+over);
        ctx.getInput().holdKey(opts->opts.keySprint);
        try{for(int n=0;n<120 && !position(world).grounded();n++)ctx.waitTicks(3);}
        finally{ctx.getInput().releaseKey(opts->opts.keySprint);}
        var dock=position(world);
        check(dock.grounded() && Math.abs(dock.y()-target.getY())<.5,"Touch down at "+destination+" "+dock);
        System.out.println("[belt] Hand-piloted to "+destination+" at "+dock);
    }
    private static void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                             double x,double y,double z,int yaw,int pitch,String name){
        world.getServer().runCommand("execute in jugcraft:asteroid_belt run tp @p "+(c.getX()+x+.5)+" "
                +(c.getY()+y)+" "+(c.getZ()+z+.5)+" "+yaw+" "+pitch);
        ctx.waitTicks(25);world.getConnection().waitForChunksRender();ctx.takeScreenshot("drift_"+name);
    }
    private static void boardFerry(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos counter){
        var host=world.getServer();
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();var w=server.getLevel(BELT);
            p.teleportTo(w,counter.getX()+.5,counter.getY(),counter.getZ()+1.65,Set.of(),180,28,true);
        });
        // Wait for the return teleport after cancelling the first booking. Aim only once
        // the passenger has reached the desk and the camera has settled into a crouch.
        ctx.waitFor(mc->mc.player!=null && mc.level!=null && mc.level.dimension().equals(BELT)
                && counter.distToCenterSqr(mc.player.position())<3 && mc.level.getBlockState(counter).is(HarborFittings.COUNTER),400);
        // A server-only slot change can leave the client trying to use the shell
        // it just bought, so select an empty hotbar slot with real input.
        int slot=ctx.computeOnClient(mc->{
            for(int i=0;i<9;i++)if(mc.player.getInventory().getItem(i).isEmpty())return i;
            throw new AssertionError("A free hotbar slot at the ferry desk");
        });
        ctx.getInput().pressKey(options->options.keyHotbarSlots[slot]);
        ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty(),120);
        ctx.getInput().holdKey(options->options.keyShift);
        ctx.waitFor(mc->mc.player.isCrouching(),120);
        ctx.waitTicks(6);
        ctx.runOnClient(mc->mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                Vec3.atBottomCenterOf(counter).add(0,.69,0)));
        ctx.waitFor(mc->mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(counter),200);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(6);
        ctx.getInput().releaseKey(options->options.keyShift);
    }
    static BlockPos equipFlight(TestSingleplayerContext world){
        return world.getServer().computeOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var pad=p.blockPosition().atY(202);
            for(var q:BlockPos.betweenClosed(pad.offset(-4,-1,-4),pad.offset(4,-1,4)))
                p.level().setBlockAndUpdate(q,Blocks.STONE.defaultBlockState());
            p.teleportTo(p.level(),pad.getX()+.5,pad.getY(),pad.getZ()+3.5,Set.of(),180,20,true);
            p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
            var pack=new ItemStack(PACK);Suit.charge(pack,720);p.setItemSlot(EquipmentSlot.CHEST,pack);
            p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));p.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
            p.getInventory().add(new ItemStack(PAD));p.getInventory().add(new ItemStack(KIT));
            p.getInventory().add(new ItemStack(FUEL,4));p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.PAPER));launchPad(p,pad);return pad;
        });
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())if(preset.preset().is(WorldPresets.NORMAL))settings.setWorldType(preset);
            settings.setSeed("42");settings.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
        }).create()){
            var host=world.getServer();
            var home=equipFlight(world);
            fly(ctx,world,Port.BELT);
            var c=host.computeOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();var ship=(Lander)p.getVehicle();
                check(ship.fuel()==3,"One fuel to the Belt");p.stopRiding();
                return DriftHarbor.center(p.level().getSeed(),p.blockPosition());
            });
            // Walk the bridges with collision checks at Survival reach.
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();var locker=WreckLocker.site(c);
                var path=new ExpeditionPath(p);var hit=path.reach(locker);
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
                check(p.getInventory().countItem(DriftBelt.TALLY)==1,"Collected a wreck tally on foot");
                var ships=p.level().getEntitiesOfClass(Lander.class,new AABB(c).inflate(60));
                check(ships.size()==1,"Single docked lander");var ship=ships.getFirst();
                path.walk(ship.blockPosition(),pos->pos.distanceToSqr(ship.position())<=12);
                ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                check(ship.pilot()==p,"Return to the same ship");
            });
            steerTo(ctx,world,DriftHarbor.tenderBerth(c),c.getY()+13,"ice tender");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();var ship=(Lander)p.getVehicle();
                p.stopRiding();var path=new ExpeditionPath(p);var hit=path.reach(DriftHarbor.buildersPlate(c));
                hold(p,net.minecraft.world.item.Items.PAPER);
                p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
                check(p.getInventory().countItem(HarborFittings.HAULER_ROLL)==1,"Take the builder's rubbing");
                path.walk(ship.blockPosition(),pos->pos.distanceToSqr(ship.position())<=12);
                ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                check(ship.pilot()==p,"Pilot can leave the stranded tender");
            });
            steerTo(ctx,world,DriftGlasshouse.berth(c),c.getY()+24,"glasshouse");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();var ship=(Lander)p.getVehicle();
                p.stopRiding();var path=new ExpeditionPath(p);
                var bed=c.offset(46,4,-43);
                var hit=path.reach(bed);
                for(int i=0;i<9;i++)if(p.getInventory().getItem(i).isEmpty()){p.getInventory().setSelectedSlot(i);break;}
                check(p.getMainHandItem().isEmpty(),"An empty hand for picking");
                p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
                check(p.getInventory().countItem(MineralBeds.FAN)==2,"Harvest a ripe fan by hand after landing");
                path.walk(ship.blockPosition(),pos->pos.distanceToSqr(ship.position())<=12);
                ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                check(ship.pilot()==p,"Return to the ship from the glasshouse");
            });
            fly(ctx,world,Port.HOME);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();var ship=(Lander)p.getVehicle();
                check(ship.fuel()==2 && home.distSqr(ship.blockPosition())<3 && p.getInventory().countItem(DriftBelt.TALLY)==1
                        && p.getInventory().countItem(HarborFittings.HAULER_ROLL)==1 && p.getInventory().countItem(MineralBeds.FAN)==2,
                        "Return to "+home+" at "+ship.blockPosition()+" with fuel "+ship.fuel()+", tally "+p.getInventory().countItem(DriftBelt.TALLY)
                                +", rubbing "+p.getInventory().countItem(HarborFittings.HAULER_ROLL)+", fans "+p.getInventory().countItem(MineralBeds.FAN));p.stopRiding();
            });
            host.runCommand("gamemode spectator @p");ctx.getInput().pressKey(InputConstants.KEY_F1);
            view(ctx,world,c,27,19,52,148,22,"harbor");
            view(ctx,world,c,-2,2,19,177,3,"berth");
            view(ctx,world,c,2,2,5,160,0,"gallery");
            view(ctx,world,c,6.1,.9,-3,-145,-1,"sling");
            view(ctx,world,c,-.85,.95,-5.4,-164,15,"salvager");
            view(ctx,world,c,8,17,78,-134,24,"tender");
            view(ctx,world,c,29,17,-21,-135,22,"glasshouse");
            view(ctx,world,c,51,4.5,-39,155,12,"glasshouse_beds");
            var worker=host.computeOnServer(server->{
                var w=server.getLevel(BELT);DriftCrew.settle(w,c);
                var bee=w.getEntitiesOfClass(Burrowbee.class,new AABB(DriftGlasshouse.brood(c)).inflate(22)).stream()
                        .findFirst().orElseThrow(()->new AssertionError("The glasshouse brood has a resident"));
                bee.setNoAi(true);return bee.position();
            });
            view(ctx,world,c,worker.x-c.getX()+.8,worker.y-c.getY()-.92,worker.z-c.getZ()+1.45,143,14,"burrowbee");
            host.runOnServer(server->{
                var w=server.getLevel(BELT);
                w.getEntitiesOfClass(Burrowbee.class,new AABB(DriftGlasshouse.brood(c)).inflate(22)).forEach(bee->bee.setNoAi(false));
                w.setBlockAndUpdate(c.offset(58,5,-46),MineralBeds.GRIDDLE.defaultBlockState());
            });
            view(ctx,world,c,59.1,4.8,-44.5,142,30,"griddle");
            view(ctx,world,c,22,7,61,-42,6,"maker");
            var animal=host.computeOnServer(server->{
                var w=server.getLevel(BELT);
                return w.getEntitiesOfClass(StoneGrazer.class,new AABB(c).inflate(35)).stream()
                        .findFirst().orElseThrow(()->new AssertionError("Grazers live in the gallery")).position();
            });
            view(ctx,world,c,animal.x-c.getX()+1.8,animal.y-c.getY()+.35,animal.z-c.getZ()+1.8,135,23,"grazer");
            view(ctx,world,c,45,2,3,25,4,"mine");
            view(ctx,world,c,-48,2,12,-161,14,"wreck");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode survival @p");
            var counter=c.offset(1,1,-6);
            boardFerry(ctx,world,counter);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(HarborPassage.lastDock(p)!=null && HarborPassage.lastDock(p).distSqr(home)<=4,"The actual launch saved the dock");
                p.teleportTo(p.level(),counter.getX()+.5,counter.getY(),counter.getZ()+6.5,Set.of(),180,0,true);
            });
            ctx.waitTicks(110);
            host.runOnServer(server->check(server.getPlayerList().getPlayers().getFirst().level().dimension().equals(BELT),
                    "Walking away canceled passage"));
            boardFerry(ctx,world,counter);
            ctx.takeScreenshot("drift_ferry");
            ctx.waitFor(mc->mc.level!=null && mc.level.dimension().equals(Port.HOME.key),190);
            world.getConnection().waitForChunksRender();
            ctx.waitTicks(65);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(!p.isPassenger() && home.distSqr(p.blockPosition())<55,"Home near the remembered dock");
                check(p.getInventory().countItem(DriftBelt.TALLY)==1 && p.getInventory().countItem(MineralBeds.FAN)==2,
                        "Passenger brought their own cargo home");
                check(p.level().getEntitiesOfClass(Lander.class,new AABB(home).inflate(16)).size()==1,"The original ship stayed at home");
            });
        }
    }
}
