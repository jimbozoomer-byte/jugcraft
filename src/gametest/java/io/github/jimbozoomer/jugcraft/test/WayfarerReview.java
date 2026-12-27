package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.space.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

/** A real client opens its inventory aboard ship, selects each route and travels with cargo. */
public final class WayfarerReview implements FabricClientGameTest {
    private static void check(boolean condition,String why) {
        if (!condition) throw new AssertionError(why);
    }
    static void click(ClientGameTestContext ctx,int x,int y) {
        click(ctx,x,y,InputConstants.MOUSE_BUTTON_LEFT);
    }
    private static void click(ClientGameTestContext ctx,int x,int y,int button) {
        var delta=ctx.computeOnClient(mc->{
            var screen=mc.gui.screen();
            float f=Math.min(1,Math.min((screen.width-8f)/FlightMenu.WIDTH,(screen.height-8f)/FlightMenu.HEIGHT));
            double k=mc.getWindow().getGuiScale()*f;
            return new double[]{(Math.round((screen.width/f-FlightMenu.WIDTH)/2)+x)*k-mc.mouseHandler.xpos(),
                (Math.round((screen.height/f-FlightMenu.HEIGHT)/2)+y)*k-mc.mouseHandler.ypos()};
        });
        ctx.getInput().moveCursor(delta[0],delta[1]);ctx.waitTicks(2);
        ctx.getInput().pressMouse(button);ctx.waitTicks(6);
    }

    private static void reservePhotos(ClientGameTestContext ctx) {
        int[] empty=ctx.computeOnClient(mc -> {
            var chart=(FlightMenu)mc.player.containerMenu;
            check(chart.fuelPlan().loaded()==3 && !chart.getSlot(5).hasItem(),"Initial three-leg fuel load");
            var free=chart.slots.stream().filter(slot -> slot.index>=9 && !slot.hasItem()).findFirst().orElseThrow();
            return new int[]{free.x+8,free.y+8};
        });
        // Split the real drive stack. Two units in freight can cover the return.
        click(ctx,140,121,InputConstants.MOUSE_BUTTON_RIGHT);
        click(ctx,230,121);
        ctx.waitFor(mc -> mc.player.containerMenu instanceof FlightMenu m && m.fuelPlan().reloadForReturn(),80);
        click(ctx,200,96);
        ctx.takeScreenshot("wayfarer_return_cargo");
        // Personal supplies are outside the shared hold. Both riders should see a one-way trip.
        click(ctx,230,121);
        click(ctx,empty[0],empty[1]);
        ctx.waitFor(mc -> mc.player.containerMenu instanceof FlightMenu m && m.fuelPlan().oneWay(),80);
        click(ctx,200,96);
        ctx.takeScreenshot("wayfarer_no_return_fuel");
        click(ctx,empty[0],empty[1]);
        click(ctx,140,121);
        ctx.waitFor(mc -> mc.player.containerMenu instanceof FlightMenu m && m.fuelPlan().loaded()==3,80);
        click(ctx,200,96);
    }
    private void photo(ClientGameTestContext ctx,TestSingleplayerContext world,String name) {
        ctx.waitTicks(16);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("wayfarer_"+name);
    }
    private void fly(ClientGameTestContext ctx,TestSingleplayerContext world,Port port) {
        ctx.getInput().pressKey(o->o.keyInventory);
        ctx.waitTicks(15);
        click(ctx,64,39+port.ordinal()*26);
        ctx.waitFor(mc->mc.player.containerMenu instanceof FlightMenu menu && menu.target()==port,100);
        if (port==Port.ORBIT) reservePhotos(ctx);
        ctx.takeScreenshot("wayfarer_chart_"+port.name());
        click(ctx,64,199);
        ctx.waitFor(mc->mc.level!=null && mc.player!=null && Port.at(mc.level)==port && mc.player.getVehicle() instanceof Lander,800);
        world.getServer().runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            check(Port.at(p.level())==port && p.getVehicle() instanceof Lander,"Transfer to "+port+" from "+p.level()+" seat "+p.getVehicle());
        });
        ctx.runOnClient(mc -> check(Port.at(mc.level)==port && mc.player.getVehicle() instanceof Lander,
                "Client seat and world after transfer to "+port));
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        if ("resume".equals(StationReview.PHASE)) { StationReview.resume(ctx); return; }
        java.nio.file.Path saved=null;
        try (var world=ctx.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            settings.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            ctx.runOnClient(mc -> mc.player.connection.sendCommand("flightguide archive"));
            ctx.waitTicks(6);
            ctx.runOnClient(mc -> check(mc.gui.screen()!=null && mc.gui.screen().getNarrationMessage().getString()
                    .contains("Songs under the stone"),"Guide opens the requested topic"));
            ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
            ctx.waitTicks(4);
            ctx.runOnClient(mc -> mc.player.connection.sendCommand("flightguide"));
            ctx.waitTicks(8);
            ctx.runOnClient(mc -> {
                var atlas=(io.github.jimbozoomer.jugcraft.client.GuideAtlas)mc.gui.screen();
                check(atlas.open("space/farm",""),"Milkglass branch");
            });
            ctx.waitTicks(4);
            ctx.takeScreenshot("manual_contents");
            ctx.runOnClient(mc->check(((io.github.jimbozoomer.jugcraft.client.GuideAtlas)mc.gui.screen()).activate("aging"),"Cheese aging"));
            ctx.waitTicks(4);
            ctx.takeScreenshot("manual_direct");
            boolean opened=ctx.computeOnClient(mc->mc.gui.screen().getNarrationMessage().getString().contains("Three ways to age"));
            ctx.getInput().pressKey(InputConstants.KEY_HOME);
            ctx.waitTicks(3);
            var pages=io.github.jimbozoomer.jugcraft.space.FlightManual.pages();
            for (int page=1;page<=pages.size();page++) {
                var entry=pages.get(page-1);
                ctx.runOnClient(mc->{
                    String k="screen.jugcraft.flight_guide."+entry.key();
                    var title=net.minecraft.network.chat.Component.translatable(k);
                    check(!title.getString().equals(k) && mc.font.width(title)<155,"Topic title "+k);
                    var guide=mc.gui.screen().getNarrationMessage().getString();
                    check(guide.contains(title.getString()) && !guide.contains(".body") && !guide.contains("%1$s") && !guide.contains("%2$s"),"Missing page "+k);
                    String body=guide.substring(guide.indexOf(title.getString())+title.getString().length()+2);
                    if(entry.key().equals("packing")){
                        for(String key:new String[]{k+".body",k+".result",k+".setup",k+".extra",k+".inputs",k+".power",k+".combined",k+".field_footer"})
                            check(mc.font.width(net.minecraft.network.chat.Component.translatable(key))<=268,"Checklist width "+key);
                    }else check(mc.font.split(net.minecraft.network.chat.Component.literal(body),262).size()<=11,"Page too tall "+k);
                    for(var sample:entry.examples())check(!sample.asItem().getDefaultInstance().isEmpty(),"Missing example "+k);
                });
                ctx.runOnClient(mc -> check(mc.gui.screen()!=null &&
                        mc.gui.screen().getClass().getSimpleName().equals("FlightGuide"),"Field guide did not open"));
                if(entry.key().equals("packing")){
                    var factory=ctx.computeOnClient(mc->{
                        var screen=mc.gui.screen();
                        double scale=mc.getWindow().getGuiScale();
                        return new double[]{((screen.width-292)/2+146)*scale-mc.mouseHandler.xpos(),
                                ((screen.height-214)/2+31)*scale-mc.mouseHandler.ypos()};
                    });
                    ctx.getInput().moveCursor(factory[0],factory[1]);
                    ctx.waitTicks(3);
                    ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
                    ctx.waitTicks(4);
                    ctx.runOnClient(mc->{
                        String list=mc.gui.screen().getNarrationMessage().getString();
                        check(list.contains("Zinc") && list.contains("Heat Generator") && list.contains("Metallurgic Infuser") && list.contains("/68")
                                && !list.contains("flight_guide."),"Factory counts and instructions "+list);
                    });
                    ctx.takeScreenshot("factory_list");
                    clickPacking(ctx,252,14);
                    ctx.runOnClient(mc->{
                        String sheet=mc.gui.screen().getNarrationMessage().getString();
                        check(sheet.contains("/89") && sheet.contains("Osmium") && sheet.contains("blast furnace") && !sheet.contains("packing.field_tip."),
                                "Combined ore list "+sheet);
                    });
                    ctx.takeScreenshot("gather_ore");
                    clickPacking(ctx,237,173);
                    ctx.runOnClient(mc->{
                        String sheet=mc.gui.screen().getNarrationMessage().getString();
                        check(sheet.contains("Clay Ball 0/108") && sheet.contains("108 clay balls for 27 brick blocks") && !sheet.contains("packing.field_tip."),
                                "Second gathering sheet "+sheet);
                    });
                    ctx.takeScreenshot("gather_blocks");
                    var tab=ctx.computeOnClient(mc->{
                        var screen=mc.gui.screen();
                        double scale=mc.getWindow().getGuiScale();
                        return new double[]{((screen.width-292)/2+200)*scale-mc.mouseHandler.xpos(),
                                ((screen.height-214)/2+31)*scale-mc.mouseHandler.ypos()};
                    });
                    ctx.getInput().moveCursor(tab[0],tab[1]);
                    ctx.waitTicks(3);
                    ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
                    ctx.waitTicks(4);
                    ctx.runOnClient(mc->{
                        String list=mc.gui.screen().getNarrationMessage().getString();
                        check(list.contains("Bauxite") && list.contains("Arc Furnace") && list.contains("Metallurgic Infuser") && !list.contains("packing.tip."),
                                "Workshop counts and instructions "+list);
                    });
                    ctx.takeScreenshot("workshop_list");
                    var hover=ctx.computeOnClient(mc->{
                        var screen=mc.gui.screen();
                        double scale=mc.getWindow().getGuiScale();
                        return new double[]{((screen.width-292)/2+42)*scale-mc.mouseHandler.xpos(),
                                ((screen.height-214)/2+65)*scale-mc.mouseHandler.ypos()};
                    });
                    ctx.getInput().moveCursor(hover[0],hover[1]);
                    ctx.waitTicks(8);
                    ctx.takeScreenshot("workshop_hint");
                    ctx.getInput().moveCursor(-hover[0]-tab[0]-factory[0],-hover[1]-tab[1]-factory[1]);
                }
                ctx.takeScreenshot("manual_"+page);
                ctx.getInput().pressKey(InputConstants.KEY_RIGHT);
                ctx.waitTicks(3);
            }
            check(opened,"Contents click should open the rack page");
            ctx.getInput().pressKey(InputConstants.KEY_I);
            ctx.waitTicks(4);
            ctx.takeScreenshot("pyramids_index");
            for(String id:new String[]{"cut","shore","mars"}) {
                ctx.runOnClient(mc->check(((io.github.jimbozoomer.jugcraft.client.GuideAtlas)mc.gui.screen()).open("space/"+id,""),id));
                ctx.waitTicks(4);
                ctx.takeScreenshot(id+"_index");
            }
            ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
            ctx.waitTicks(4);
            host.runCommand("gamemode creative @p");
            host.runCommand("time set 2100");
            host.runCommand("weather clear");
            host.runCommand("fill -4 84 -4 20 84 20 minecraft:smooth_stone");
            host.runCommand("tp @p 15.7 87 17.4 141 15");
            ctx.waitTicks(20);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                var pad=new BlockPos(8,84,8);
                for (var at : BlockPos.betweenClosed(pad.offset(-3,0,-3),pad.offset(3,0,3))) {
                    var block=at.equals(pad) ? PAD : Math.abs(at.getX()-8)==3 ? LAMP : HULL;
                    p.level().setBlockAndUpdate(at,block.defaultBlockState());
                }
                p.setYRot(0);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(KIT));
                KIT.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pad),Direction.UP,pad,false)));
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                dress(p);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(CARD));
                CARD.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pad),Direction.UP,pad,false)));
                p.getMainHandItem().set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                        net.minecraft.network.chat.Component.literal("Highland Port"));
                p.getInventory().setItem(12,p.getMainHandItem());
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            });
            host.runCommand("tp @p 13.8 87 15.6 143 7");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            photo(ctx,world,"pad");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("tp @p 9.08 85 11.3 0 9");
            host.runCommand("gamemode survival @p");
            ctx.waitTicks(10);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                var ship=p.level().getEntitiesOfClass(Lander.class,new AABB(4,85,4,13,91,13)).getFirst();
                ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                ship.openCustomInventoryScreen(p);
                var chart=(FlightMenu)p.containerMenu;
                chart.getSlot(0).set(new ItemStack(FUEL,3));
                chart.getSlot(1).set(new ItemStack(HULL,32));
                chart.getSlot(2).set(new ItemStack(WINDOW,16));
                chart.getSlot(3).set(new ItemStack(LAMP,4));
                chart.getSlot(4).set(new ItemStack(AIR,2));
                chart.getSlot(BerthCard.SLOT).set(p.getInventory().removeItemNoUpdate(12));
                p.closeContainer();
            });
            photo(ctx,world,"cockpit");
            fly(ctx,world,Port.ORBIT);
            ctx.runOnClient(mc -> { mc.player.setYRot(0); mc.player.setXRot(22); });
            photo(ctx,world,"orbit");
            if ("save".equals(StationReview.PHASE)) {
                StationReview.save(ctx,world);
                saved=world.getWorldSave().getSaveDirectory();
                return;
            }
            fly(ctx,world,Port.MOON);
            ctx.waitTicks(125);
            photo(ctx,world,"touchdown");
            ctx.getInput().holdKey(o->o.keyShift);
            ctx.waitTicks(5);
            ctx.getInput().releaseKey(o->o.keyShift);
            host.runCommand("gamemode creative @a");
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                check(!p.isPassenger(),"Dismount on the Moon");
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            });
            host.runCommand("execute as @a at @s run tp @s 13.5 ~2 1.5 36 -2");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            photo(ctx,world,"moon");
            host.runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 -16");
            photo(ctx,world,"horizon");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode survival @a");
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                var ship=p.level().getEntitiesOfClass(Lander.class,p.getBoundingBox().inflate(32)).getFirst();
                p.snapTo(ship.position().add(0,0,3),180,0);
                ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            });
            ctx.waitTicks(20);
            fly(ctx,world,Port.HOME);
            ctx.waitTicks(125);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                check(p.isAlive() && p.getHealth()>=19 && p.getVehicle() instanceof Lander,"Crew survived touchdown at "+p.position()+" health "+p.getHealth());
                var ship=(Lander)p.getVehicle();
                check(ship.onGround() && ship.fuel()==0 && ship.blockPosition().equals(new BlockPos(8,85,8)),"Home on the pad");
            });
        } finally {
            if (saved!=null) StationReview.mark(saved);
        }
    }

    private static void clickPacking(ClientGameTestContext ctx,int x,int y){
        var offset=ctx.computeOnClient(mc->{
            var screen=mc.gui.screen();
            double scale=mc.getWindow().getGuiScale();
            return new double[]{((screen.width-292)/2+x)*scale-mc.mouseHandler.xpos(),
                    ((screen.height-214)/2+y)*scale-mc.mouseHandler.ypos()};
        });
        ctx.getInput().moveCursor(offset[0],offset[1]);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(4);
    }
    public static void dress(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(PACK));
        p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));
        p.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
        Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),720);
    }
}
