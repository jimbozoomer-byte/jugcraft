package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.Seat;
import io.github.jimbozoomer.jugcraft.town.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.BlockHitResult;

/** Opt-in walkthrough of an old waterfront on a copy of the owner's harbour terrain. */
public final class WesternApartmentWalkthrough implements FabricClientGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1296, 114, 400);
    private record Court(String name, String manager, BlockPos base) {}
    private static final Court[] COURTS = {
        new Court("brick", "Ingrid", ORIGIN.offset(-182,-48,28)),
        new Court("bell", "Erik", ORIGIN.offset(-129,-30,25)),
        new Court("timber", "Hilda", ORIGIN.offset(-74,-12,45))
    };

    @Override public void runTest(ClientGameTestContext context) {
        String reference = System.getenv("JUGCRAFT_WESTERN_TERRAIN_REFERENCE");
        if (reference == null) return;
        TestWorldSave save;
        Path root;
        String record;
        try (var legacy = HarbourWalkthroughWorlds.reviewWorld(context, reference)) {
            save = legacy.getWorldSave();
            var server = legacy.getServer();
            root = server.computeOnServer(s -> s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize());
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:random_tick_speed 0");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("tp @p 1186 180 475");
            var plan = server.computeOnServer(s -> WesternDistrictPlan.waterfront());
            loadDistrict(server, plan);
            for (int start=0; start<plan.size(); start+=32768) {
                int first=start, end=Math.min(start+32768,plan.size());
                server.runOnServer(s -> {
                    for(int i=first;i<end;i++) TownBuilder.set(s.overworld(),ORIGIN.offset(plan.local(i)),plan.state(i));
                });
                if (start%262144==0) System.out.println("Apartment walkthrough: restored "+end+" / "+plan.size());
            }
            server.runOnServer(s -> {
                TownState.get(s).place(ORIGIN);
                if (!ApartmentRentals.installRooms(s.overworld(),ORIGIN,plan.rooms)) throw new AssertionError("Legacy rooms");
            });
            record = new Gson().toJson(Map.of("phase","installed","waterfront",true,"started",true,
                "origin",ORIGIN.asLong(),"hash",plan.hash,"bounds",plan.bounds,"cursor",plan.size(),
                "token","eb22c9a4-1aa2-4c5a-9574-d954c65250c4"));
        }
        // Install the historical completion record only in the newly created and closed fixture.
        try {
            Path status = root.resolve("data/jugcraft-western-district/status.json");
            Files.createDirectories(status.getParent());
            Files.writeString(status,record, StandardOpenOption.CREATE_NEW);
        } catch(IOException ex) { throw new AssertionError(ex); }
        try (var world=save.open()) {
            var server=world.getServer();
            loadDistrict(server,WesternDistrictPlan.waterfront());
            context.waitTicks(120);
            server.runCommand("jugcraft town expansion publicworks");
            server.runCommand("jugcraft town expansion publicworks apply");
            var first = COURTS[0].base;
            teleport(server,first.getX()+14.5,first.getY()+1,first.getZ()+39.5,180,8);
            server.runCommand("gamemode survival @p");
            context.waitTicks(100);
            for(Court court:COURTS) visit(context,world,court);
            visitDoor(context,server);
        }
    }

    private static void loadDistrict(TestServerContext server, WesternDistrictPlan plan) {
        var b=plan.bounds;
        int lowX=ORIGIN.getX()+b[0]-2, highX=ORIGIN.getX()+b[3]+2;
        int lowZ=ORIGIN.getZ()+b[2]-2, highZ=ORIGIN.getZ()+b[5]+2;
        for(int x=lowX>>4;x<=highX>>4;x++) {
            server.runCommand("forceload add "+(x*16)+" "+lowZ+" "+(x*16)+" "+highZ);
            final int cx=x;
            server.runOnServer(s->{for(int cz=lowZ>>4;cz<=highZ>>4;cz++)s.overworld().getChunk(cx,cz);});
        }
    }

    private static void visit(ClientGameTestContext c,TestSingleplayerContext world,Court court) {
        var server=world.getServer();
        var b=court.base;
        var door=b.offset(14,1,36);
        var chair=b.offset(18,1,29);
        var lift=b.offset(12,0,14);
        teleport(server,b.getX()+14.5,b.getY()+1,b.getZ()+39.5,180,8);
        world.getConnection().waitForChunksRender(false,1200);
        c.waitTicks(20);
        server.runOnServer(s->{
            var level=s.overworld();
            if (!(level.getBlockState(door).getBlock() instanceof DoorBlock)
                    || !(level.getBlockState(door.east()).getBlock() instanceof DoorBlock)
                    || !level.getBlockState(b.offset(8,1,30)).is(Blocks.CRAFTING_TABLE)
                    || !level.getBlockState(b.offset(6,1,30)).is(Blocks.CARTOGRAPHY_TABLE)
                    || !level.getBlockState(b.offset(4,1,30)).is(Blocks.ENDER_CHEST))
                throw new AssertionError("Missing lobby fixtures at "+court.name);
            var manager=manager(level,chair,court);
            if (!(manager.getVehicle() instanceof Seat)) throw new AssertionError(court.manager+" is away from the stool");
        });
        photo(c,court.name+"_entrance");
        c.waitFor(client->client.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(door.above()),100);
        c.getInput().pressKey(o->o.keyUse);
        c.waitFor(client->client.level.getBlockState(door).getValue(DoorBlock.OPEN),80);
        c.getInput().holdKey(o->o.keyUp);
        try { c.waitFor(client->client.player.getZ()<b.getZ()+31.3,120); }
        finally { c.getInput().releaseKey(o->o.keyUp); }
        c.waitTicks(5);
        c.getInput().holdKey(o->o.keyRight);
        try { c.waitFor(client->client.player.getX()>b.getX()+16.2,40); }
        finally { c.getInput().releaseKey(o->o.keyRight); }
        c.waitTicks(5);
        int entityId=server.computeOnServer(s->manager(s.overworld(),chair,court).getId());
        c.runOnClient(client->client.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                client.level.getEntity(entityId).getEyePosition()));
        c.waitTicks(8);
        c.waitFor(client->client.hitResult instanceof EntityHitResult hit && hit.getEntity().getId()==entityId,80);
        c.getInput().pressKey(o->o.keyUse);
        c.waitFor(client->client.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.ApartmentTourScreen
            && client.getCameraEntity()!=client.player,120);
        var deskPosition=c.computeOnClient(client->client.player.position());
        var firstLens=c.computeOnClient(client->client.getCameraEntity().getEyePosition());
        c.waitTicks(12);
        if (firstLens.distanceTo(deskPosition)<4) throw new AssertionError("Camera stayed at the sales desk");
        c.takeScreenshot("apartment_"+court.name+"_tour");
        if (court==COURTS[0]) {
            clickDestination(c,"Reverse angle");
            c.waitFor(client->client.getCameraEntity().getEyePosition().distanceTo(firstLens)>2,60);
            clickDestination(c,">");
            c.waitFor(client->client.gui.screen().getNarrationMessage().getString().contains("Suite 1L2"),100);
            c.waitTicks(10); c.takeScreenshot("apartment_brick_suite");
            clickDestination(c,"<");
            c.waitFor(client->client.gui.screen().getNarrationMessage().getString().contains("Apartment 1L1"),100);
            server.runOnServer(s->Jugs.add(s,s.getPlayerList().getPlayers().getFirst().getUUID(),1000));
            c.waitTicks(18);
            long before=server.computeOnServer(s->Jugs.balance(s,s.getPlayerList().getPlayers().getFirst().getUUID()));
            clickDestination(c,"Rent · 200 Jugs");
            if (before!=server.computeOnServer(s->Jugs.balance(s,s.getPlayerList().getPlayers().getFirst().getUUID())))
                throw new AssertionError("Charged before confirmation");
            clickDestination(c,"Confirm 200 Jugs");
            c.waitFor(client->client.gui.screen().getNarrationMessage().getString().contains("Lease signed"),100);
            if (before-200!=server.computeOnServer(s->Jugs.balance(s,s.getPlayerList().getPlayers().getFirst().getUUID())))
                throw new AssertionError("Wrong rent debit");
        } else if (court==COURTS[1]) {
            clickDestination(c,"Rent · 200 Jugs"); clickDestination(c,"Confirm 200 Jugs");
            c.waitFor(client->client.gui.screen().getNarrationMessage().getString().contains("Move out of your current apartment first"),100);
        }
        if (c.computeOnClient(client->client.player.position().distanceTo(deskPosition))>.2)
            throw new AssertionError("Tour displaced the player");
        clickDestination(c,"Close");
        c.waitFor(client->client.gui.screen()==null && client.getCameraEntity()==client.player,80);
        teleport(server,b.getX()+19.7,b.getY()+1,b.getZ()+34.4,166,7);
        c.waitTicks(18);
        photo(c,court.name+"_desk");
        teleport(server,lift.getX()+.5,lift.getY()+1,lift.getZ()+.5,0,90);
        openLift(c,lift);
        c.takeScreenshot("apartment_"+court.name+"_directory");
        String firstFloor=court==COURTS[0]?c.computeOnClient(client->client.player.getGameProfile().name())+" · 3 vacant":"Vacant";
        clickDestination(c,"Up 1 · Floor 1 — "+firstFloor);
        c.waitFor(client->client.player.blockPosition().equals(lift.above(6)),120);
        openLift(c,lift.above(5));
        clickDestination(c,"Down 1 · Lobby");
        c.waitFor(client->client.player.blockPosition().equals(lift.above()),120);
        System.out.println("Apartment walkthrough passed: "+court.name+" doors, seated "+court.manager+", desk interaction and round trip");
    }
    private static void visitDoor(ClientGameTestContext c,TestServerContext server) {
        var door=ORIGIN.offset(-165,-42,56);
        teleport(server,door.getX()-1.5,door.getY(),door.getZ()+.5,-90,8);
        c.waitTicks(12);
        // Inspecting a listing requires an empty hand and a sneak input already acknowledged by the server.
        server.runCommand("item replace entity @p weapon.mainhand with air");
        c.getInput().holdKey(o->o.keyShift);
        try {
            c.waitTicks(7);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                if(!p.isShiftKeyDown() || !p.getMainHandItem().isEmpty() || !(p.level().getBlockState(door).getBlock() instanceof DoorBlock))
                    throw new AssertionError("Door inspection setup: "+p.level().getBlockState(door)+", sneak="+p.isShiftKeyDown()+", hand="+p.getMainHandItem());
            });
            c.waitFor(client->client.hitResult instanceof BlockHitResult hit
                && (hit.getBlockPos().equals(door) || hit.getBlockPos().equals(door.above())),100);
            c.getInput().pressKey(o->o.keyUse);
            c.waitFor(client->client.gui.screen()!=null && findButton(client.gui.screen(),"Renew · 200 Jugs")!=null,100);
        } finally { c.getInput().releaseKey(o->o.keyShift); }
        c.runOnClient(client->{
            if(findButton(client.gui.screen(),">").active) throw new AssertionError("Door toured other rooms");
        });
        teleport(server,COURTS[0].base.getX()+14.5,COURTS[0].base.getY()+1,COURTS[0].base.getZ()+39.5,180,8);
        c.waitFor(client->client.gui.screen()==null && client.getCameraEntity()==client.player && !client.gui.hud.isHidden(),100);
        System.out.println("Apartment walkthrough passed: personal doorway listing and out-of-range camera restoration");
    }
    private static Townsfolk manager(ServerLevel level,BlockPos at,Court court) {
        var people=level.getEntitiesOfClass(Townsfolk.class,new AABB(at).inflate(1),
            p->p.getName().getString().contains(court.manager));
        if(people.size()!=1) throw new AssertionError("Expected one "+court.manager+" at "+at+", found "+people.size());
        return people.getFirst();
    }
    static AbstractButton findButton(ContainerEventHandler parent,String label) {
        for(var child:parent.children()) {
            if(child instanceof AbstractButton button && button.getMessage().getString().equals(label)) return button;
            if(child instanceof ContainerEventHandler nested) {
                var button=findButton(nested,label);
                if(button!=null) return button;
            }
        }
        return null;
    }
    static void clickDestination(ClientGameTestContext c,String label) {
        for (int attempt=0;attempt<32;attempt++) {
            boolean clicked=c.computeOnClient(client->{
                var screen=client.gui.screen();
                var button=findButton(screen,label);
                if(button==null) throw new AssertionError("Missing button "+label);
                double x=button.getX()+button.getWidth()/2.0, y=button.getY()+button.getHeight()/2.0;
                var hovered=screen.getChildAt(x,y).orElse(null);
                while (hovered instanceof ContainerEventHandler nested && hovered!=button)
                    hovered=nested.getChildAt(x,y).orElse(null);
                var click=new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
                if(hovered==button && screen.mouseClicked(click,false)) {
                    screen.mouseReleased(click);
                    return true;
                }
                double direction=button.getY()<screen.height/2?1:-1;
                screen.mouseScrolled(screen.width/2.0,screen.height/2.0,0,direction);
                return false;
            });
            if (clicked) return;
            c.waitTicks(1);
        }
        throw new AssertionError("Could not scroll to "+label);
    }
    static void teleport(TestServerContext server,double x,double y,double z,int yaw,int pitch) {
        server.runCommand(String.format(Locale.ROOT,"tp @p %.2f %.2f %.2f %d %d",x,y,z,yaw,pitch));
    }
    static void openLift(ClientGameTestContext c,BlockPos at) {
        c.waitFor(client->client.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(at),120);
        c.getInput().pressKey(o->o.keyUse);
        c.waitFor(client->client.gui.screen()!=null && client.gui.screen().getTitle().getString().equals("Counterweight lift"),100);
        c.waitTicks(4);
    }
    static void photo(ClientGameTestContext c,String name) {
        c.runOnClient(client->{if(!client.gui.hud.isHidden())client.gui.hud.toggle();});
        c.waitTicks(2); c.takeScreenshot("apartment_"+name);
        c.runOnClient(client->{if(client.gui.hud.isHidden())client.gui.hud.toggle();});
    }
}
