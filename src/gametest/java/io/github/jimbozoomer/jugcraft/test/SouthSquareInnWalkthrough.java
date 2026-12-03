package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.WesternApartmentWalkthrough.*;
import io.github.jimbozoomer.jugcraft.agriculture.Seat;
import io.github.jimbozoomer.jugcraft.client.ApartmentTourScreen;
import io.github.jimbozoomer.jugcraft.town.*;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Rehearse the existing-world conversion and rent the inn's highest gallery in Survival. */
public final class SouthSquareInnWalkthrough implements FabricClientGameTest {
    private static final BlockPos ORIGIN=new BlockPos(1296,114,400);
    private static final BlockPos DESK=ORIGIN.offset(90,1,118), LIFT=ORIGIN.offset(86,0,124);
    private static final BlockPos STREET_DOOR=ORIGIN.offset(92,1,121), TOP_DOOR=ORIGIN.offset(87,31,121);

    @Override public void runTest(ClientGameTestContext c) {
        var snapshot=System.getenv("JUGCRAFT_SOUTH_SQUARE_REFERENCE");
        if (snapshot==null) return;
        var save=HarbourWalkthroughWorlds.harbourSave(c,Path.of(snapshot).resolve("region"),true);
        long paidBalance;
        try (var world=save.open()) {
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            teleport(server,STREET_DOOR.getX()+4.5,STREET_DOOR.getY()+2,STREET_DOOR.getZ()+.5,90,9);
            world.getConnection().waitForChunksRender(false,1200);
            server.runOnServer(s->{
                if (!ORIGIN.equals(TownState.get(s).origin())) throw new AssertionError("Wrong historical town record");
            });
            server.runCommand("jugcraft town upgrade apply");
            var innChunks=java.util.stream.Stream.concat(UpperTown.houses().stream(),UpperTown.jetties().stream())
                .filter(house->house.id().startsWith("south_square_inn"))
                .flatMap(house->{
                    var bounds=house.workBounds();
                    return ChunkPos.rangeClosed(ChunkPos.containing(ORIGIN.offset(bounds.minX(),0,bounds.minZ())),
                        ChunkPos.containing(ORIGIN.offset(bounds.maxX(),0,bounds.maxZ())));
                }).distinct().toList();
            if(innChunks.isEmpty()) throw new AssertionError("Missing inn roof plans");
            server.waitFor(s->innChunks.stream().allMatch(chunk->
                TownUpgrades.version(s.overworld(),chunk.pack())>=TownUpgrades.CURRENT),1200);
            server.runCommand("jugcraft town upperfloors apply");
            server.runCommand("jugcraft town apartments");
            server.runCommand("jugcraft town apartments apply");
            server.runOnServer(s->{
                if (!s.overworld().getBlockState(DESK.north()).is(Blocks.CRAFTING_TABLE)
                    || !s.overworld().getBlockState(DESK.south()).is(Blocks.LECTERN)
                    || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.overworld().getBlockState(DESK.east()).getBlock()).toString().equals("jugcraft:crafted_spruce_table")
                    || !s.overworld().getBlockState(ORIGIN.offset(87,1,117)).is(Blocks.ENDER_CHEST))
                    throw new AssertionError("The manager's lobby fixtures did not install");
                if (!s.overworld().getBlockState(TOP_DOOR).is(Blocks.DARK_OAK_DOOR))
                    throw new AssertionError("Penthouse door did not install");
            });
            teleport(server,STREET_DOOR.getX()+3.4,STREET_DOOR.getY(),STREET_DOOR.getZ()+.5,90,6);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s->Jugs.add(s,s.getPlayerList().getPlayers().getFirst().getUUID(),2000));
            c.waitTicks(110);
            openStreetDoor(c);
            c.getInput().holdKey(o->o.keyUp);
            try { c.waitFor(mc->mc.player.getX()<STREET_DOOR.getX()-.8,75); }
            finally { c.getInput().releaseKey(o->o.keyUp); }
            c.waitTicks(8);
            speakToManager(c,world);
            var body=c.computeOnClient(mc->mc.player.position());
            listing(c,"Gallery apartment",500,21,89,94,116,125);
            c.takeScreenshot("south_square_gallery");
            clickDestination(c,">");
            listing(c,"Gallery suite",750,26,88,95,116,125);
            c.takeScreenshot("south_square_suite");
            clickDestination(c,">");
            listing(c,"Penthouse",1200,31,88,95,115,126);
            var lens=c.computeOnClient(mc->mc.getCameraEntity().getEyePosition());
            clickDestination(c,"Reverse angle");
            c.waitFor(mc->mc.getCameraEntity().getEyePosition().distanceTo(lens)>2,60);
            c.waitTicks(6); c.takeScreenshot("south_square_penthouse");
            clickDestination(c,"Rent · 1200 Jugs");
            clickDestination(c,"Cancel");
            long before=balance(server);
            clickDestination(c,"Rent · 1200 Jugs"); clickDestination(c,"Confirm 1200 Jugs");
            c.waitFor(mc->mc.gui.screen().getNarrationMessage().getString().contains("Lease signed"),120);
            paidBalance=balance(server);
            if (paidBalance!=before-1200) throw new AssertionError("Penthouse debit");
            if (c.computeOnClient(mc->mc.player.position().distanceTo(body))>.2) throw new AssertionError("Tour moved player");
            clickDestination(c,"Close");
            c.waitFor(mc->mc.getCameraEntity()==mc.player && mc.gui.screen()==null,80);

            String player=c.computeOnClient(mc->mc.player.getGameProfile().name());
            int from=0;
            for (int floor=4;floor<=6;floor++) {
                var start=LIFT.above(5*from);
                teleport(server,start.getX()+.5,start.getY()+1,start.getZ()+.5,0,90);
                openLift(c,start);
                clickDestination(c,"Up "+(floor-from)+" · Floor "+floor+" — "+(floor==6?player:"Vacant"));
                var landing=LIFT.above(floor*5+1);
                c.waitFor(mc->mc.player.blockPosition().equals(landing),120);
                enterGallery(c,server,ORIGIN.offset(floor==4?88:87,5*floor+1,121));
                from=floor;
            }
            teleport(server,LIFT.getX()+.5,LIFT.getY()+31,LIFT.getZ()+.5,0,90);
            openLift(c,LIFT.above(30));
            clickDestination(c,"Down 6 · Lobby");
            c.waitFor(mc->mc.player.blockPosition().equals(LIFT.above()),120);
        }
        try (var world=save.open()) {
            var server=world.getServer();
            if (balance(server)!=paidBalance) throw new AssertionError("Rent debit failed to persist");
            teleport(server,TOP_DOOR.getX()-.5,TOP_DOOR.getY(),TOP_DOOR.getZ()+.5,-90,6);
            world.getConnection().waitForChunksRender(false,1200);
            server.runCommand("item replace entity @p weapon.mainhand with air");
            c.getInput().holdKey(o->o.keyShift);
            try {
                c.waitTicks(8); aimAtDoor(c,TOP_DOOR); c.getInput().pressKey(o->o.keyUse);
                c.waitFor(mc->mc.gui.screen() instanceof ApartmentTourScreen
                    && findButton(mc.gui.screen(),"Renew · 1200 Jugs")!=null,100);
                if (c.computeOnClient(mc->findButton(mc.gui.screen(),">").active)) throw new AssertionError("Door listed other rooms");
            } finally { c.getInput().releaseKey(o->o.keyShift); }
            clickDestination(c,"Close");
            c.waitFor(mc->mc.getCameraEntity()==mc.player && mc.gui.screen()==null,80);
        }
        System.out.println("South Square Inn passed: three live gallery views, 1200-Jug lease, floor 6 round trip and saved renewal.");
    }
    private static long balance(TestServerContext server) {
        return server.computeOnServer(s->Jugs.balance(s,s.getPlayerList().getPlayers().getFirst().getUUID()));
    }
    private static void listing(ClientGameTestContext c,String name,int price,int y,int left,int right,int north,int south) {
        var room=new AABB(ORIGIN.getX()+left,ORIGIN.getY()+y,ORIGIN.getZ()+north,
            ORIGIN.getX()+right+1,ORIGIN.getY()+y+4,ORIGIN.getZ()+south+1);
        c.waitFor(mc->mc.gui.screen() instanceof ApartmentTourScreen && mc.getCameraEntity()!=mc.player
            && mc.gui.screen().getNarrationMessage().getString().contains("South Square Inn. "+name+". "+price+" Jugs")
            && room.contains(mc.getCameraEntity().getEyePosition()),120);
        c.waitTicks(10);
    }
    private static void enterGallery(ClientGameTestContext c,TestServerContext server,BlockPos door) {
        teleport(server,door.getX()-.65,door.getY(),door.getZ()+.5,-90,6);
        c.waitTicks(5);
        aimAtDoor(c,door);
        if (!c.computeOnClient(mc->mc.level.getBlockState(door).getValue(DoorBlock.OPEN))) c.getInput().pressKey(o->o.keyUse);
        c.waitFor(mc->mc.level.getBlockState(door).getValue(DoorBlock.OPEN),80);
        c.getInput().holdKey(o->o.keyUp);
        try { c.waitFor(mc->mc.player.getX()>door.getX()+1.35,80); }
        finally { c.getInput().releaseKey(o->o.keyUp); }
    }
    private static void aimAtDoor(ClientGameTestContext c,BlockPos pos) {
        c.runOnClient(mc->{
            var upper=pos.above();
            var panel=mc.level.getBlockState(upper).getShape(mc.level,upper).bounds();
            mc.player.lookAt(EntityAnchorArgument.Anchor.EYES,panel.getCenter().add(Vec3.atLowerCornerOf(upper)));
        });
        c.waitFor(mc->mc.hitResult instanceof BlockHitResult hit
            && (hit.getBlockPos().equals(pos) || hit.getBlockPos().equals(pos.above())),100);
    }
    private static void openStreetDoor(ClientGameTestContext c) {
        aimAtDoor(c,STREET_DOOR);
        if (!c.computeOnClient(mc->mc.level.getBlockState(STREET_DOOR).getValue(DoorBlock.OPEN))) c.getInput().pressKey(o->o.keyUse);
        c.waitFor(mc->mc.level.getBlockState(STREET_DOOR).getValue(DoorBlock.OPEN),80);
    }
    private static void speakToManager(ClientGameTestContext c,TestSingleplayerContext world) {
        int id=world.getServer().computeOnServer(s->{
            var staff=s.overworld().getEntitiesOfClass(Townsfolk.class,new AABB(DESK).inflate(1.5),
                e->e.getName().getString().contains("Sigrid") && e.getVehicle() instanceof Seat);
            if (staff.size()!=1) throw new AssertionError("Expected Sigrid seated behind the inn desk, found "+staff.size());
            return staff.getFirst().getId();
        });
        c.runOnClient(mc->mc.player.lookAt(EntityAnchorArgument.Anchor.EYES,mc.level.getEntity(id).getEyePosition()));
        c.waitFor(mc->mc.hitResult instanceof EntityHitResult hit && hit.getEntity().getId()==id,100);
        photo(c,"south_square_desk");
        c.getInput().pressKey(o->o.keyUse);
    }
}
