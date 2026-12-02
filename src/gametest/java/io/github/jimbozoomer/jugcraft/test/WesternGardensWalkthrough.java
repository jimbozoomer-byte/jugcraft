package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

/** Exercise both outdoor conversions on a disposable copy of a furnished waterfront. */
public final class WesternGardensWalkthrough implements FabricClientGameTest {
    private static final BlockPos ORIGIN=new BlockPos(1296,114,400);
    private static final BlockPos STAGE=ORIGIN.offset(-161,-46,133);
    private static final BlockPos CELLAR=ORIGIN.offset(-162,-49,115);

    @Override public void runTest(ClientGameTestContext c) {
        var reference=System.getenv("JUGCRAFT_WESTERN_GARDEN_SAVE");
        if(reference==null) return;
        var source=Path.of(reference).toAbsolutePath().normalize();
        var save=HarbourWalkthroughWorlds.furnishedSave(c,source);

        try(var world=save.open()) {
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:random_tick_speed 0");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set 3500");
            server.runCommand("weather clear");
            server.runCommand("forceload add 1026 423 1264 572");
            server.runOnServer(s->{
                for(int x=1026>>4;x<=1264>>4;x++) for(int z=423>>4;z<=572>>4;z++) s.overworld().getChunk(x,z);
            });
            var contents=server.computeOnServer(s->s.overworld().getBlockEntity(CELLAR).saveWithoutMetadata(s.registryAccess()));
            server.runCommand("jugcraft town expansion publicworks apply");
            server.runCommand("jugcraft town expansion grove apply");
            server.runCommand("jugcraft town expansion gardens");
            server.runCommand("jugcraft town expansion gardens apply");
            var crown=ORIGIN.offset(-161,-39,133);
            server.runOnServer(s->{
                if(!s.overworld().getBlockState(crown).is(Blocks.LIGHTNING_ROD.waxed().unaffected())) throw new AssertionError("Gardens did not install");
                if(!s.overworld().getBlockEntity(CELLAR).saveWithoutMetadata(s.registryAccess()).equals(contents))
                    throw new AssertionError("Original cellar chest contents changed");
            });
            server.runCommand("jugcraft town expansion gardens rollback");
            server.runOnServer(s->{if(!s.overworld().isEmptyBlock(crown)) throw new AssertionError("Garden rollback");});
            server.runCommand("jugcraft town expansion gardens apply");
            server.runCommand("gamerule minecraft:send_command_feedback false");
            view(c,world,"terraces",-168,-21,116,-128,-30,85);
            view(c,world,"stairs",-156,-38,99,-137,-37,110);
            view(c,world,"shopfronts",-127,-22,95,-114,-26,112);
            view(c,world,"garden",-179,-28,137,-161,-47,125);
            server.runCommand("gamemode survival @p");
            // Walk each flight uphill, with ordinary forward input and no jumping.
            for(int x:new int[]{-151,-94}) {
                int floor=x==-151?-48:-30;
                place(server,x+.5,floor+1,109.5,-90,3);
                c.waitTicks(12);
                c.getInput().holdKey(o->o.keyUp);
                try {c.waitFor(mc->mc.player.getX()>ORIGIN.getX()+x+19.2 && mc.player.getY()>=ORIGIN.getY()+floor+18,240);}
                finally {c.getInput().releaseKey(o->o.keyUp);}
            }
            place(server,-167.5,-47,106.5,0,2);
            c.waitTicks(10);
            c.getInput().holdKey(o->o.keyUp);
            try {c.waitFor(mc->mc.player.getZ()>ORIGIN.getZ()+126.25,200);}
            finally {c.getInput().releaseKey(o->o.keyUp);}
            place(server,-160.5,-46,136.25,180,0);
            c.waitTicks(20);
            int mime=server.computeOnServer(s->{
                var actors=s.overworld().getEntitiesOfClass(Townsfolk.class,new AABB(STAGE).inflate(4),
                    npc->npc.getName().getString().contains("Park Mime"));
                if(actors.size()!=1) throw new AssertionError("Expected one performer on the bandstand, found "+actors.size());
                return actors.getFirst().getId();
            });
            c.runOnClient(mc->mc.player.lookAt(EntityAnchorArgument.Anchor.EYES,mc.level.getEntity(mime).getEyePosition()));
            c.waitFor(mc->mc.hitResult instanceof EntityHitResult hit && hit.getEntity().getId()==mime,100);
            c.getInput().pressKey(o->o.keyUse);
            c.waitTicks(3); c.takeScreenshot("western_gardens_mime");
            server.runCommand("gamemode spectator @p");
            verifyStreets(c,world);
        }
        try(var world=save.open()) {
            var server=world.getServer();
            server.runCommand("jugcraft town expansion streets");
            server.runOnServer(s->{
                if(!s.overworld().isEmptyBlock(ORIGIN.offset(-114,-29,102))) throw new AssertionError("Street crossing did not persist");
                var level=s.overworld();
                if(!level.getBlockState(ORIGIN.offset(-161,-39,133)).is(Blocks.LIGHTNING_ROD.waxed().unaffected())
                        || !level.getBlockState(ORIGIN.offset(-167,-48,118)).is(Blocks.SPRUCE_PLANKS)
                        || !level.getBlockState(CELLAR).is(Blocks.CHEST))
                    throw new AssertionError("Garden did not persist");
            });
        }
        System.out.println("Western gardens passed: rollback, uphill flights, grove walk, mime interaction and save/reopen.");
    }

    /** Walk straight across the former barriers and around the Exchange to the post office. */
    private static void verifyStreets(ClientGameTestContext c,TestSingleplayerContext world) {
        var server=world.getServer();
        var crossing=ORIGIN.offset(-114,-29,102);
        server.runCommand("jugcraft town expansion streets");
        server.runCommand("jugcraft town expansion streets apply");
        server.runOnServer(s->{if(!s.overworld().isEmptyBlock(crossing)) throw new AssertionError("Exchange crossing blocked");});
        server.runCommand("jugcraft town expansion gardens rollback");
        server.runOnServer(s->{if(s.overworld().isEmptyBlock(ORIGIN.offset(-161,-39,133))) throw new AssertionError("Rolled back under street layer");});
        server.runCommand("jugcraft town expansion streets rollback");
        server.runOnServer(s->{if(!s.overworld().getBlockState(crossing).is(Blocks.STONE_BRICK_WALL)) throw new AssertionError("Original railing missing");});
        server.runCommand("jugcraft town expansion streets apply");
        view(c,world,"street_crossing",-127,-20,90,-114,-30,107);
        view(c,world,"market_lane",-91,-15,129,-111,-30,141);
        server.runCommand("gamemode survival @p");
        for(int[] shop:new int[][]{{-181,-48},{-114,-30},{-59,-12}}) {
            place(server,shop[0]+.5,shop[1]+1,96.5,0,3);
            c.waitTicks(8);
            walk(c,0,110.2);
        }
        for(int[] lobby:new int[][]{{-167,-48,65},{-60,-12,82}}) {
            place(server,lobby[0]+.5,lobby[1]+1,95.5,180,3);
            c.waitTicks(8);
            walk(c,180,lobby[2]+.8);
        }
        place(server,-121.5,-29,96.5,180,3);
        c.waitTicks(8);
        walk(c,180,63.6);
        walk(c,-90,-114.8);
        walk(c,180,62.65);
        place(server,-113.5,-29,106.5,-90,3);
        c.waitTicks(8);
        walk(c,-90,-95.7);
        walk(c,0,142.3);
        walk(c,90,-113.7);
        walk(c,0,150.35);
        System.out.println("Western streets passed: six avenue-to-door walks and the Exchange bypass to the post office.");
    }

    private static void walk(ClientGameTestContext c,int yaw,double target) {
        c.runOnClient(mc->{mc.player.setYRot(yaw);mc.player.setXRot(3);});
        c.getInput().holdKey(o->o.keyUp);
        try {
            c.waitFor(mc->switch(yaw) {
                case 0 -> mc.player.getZ()>=ORIGIN.getZ()+target;
                case 180 -> mc.player.getZ()<=ORIGIN.getZ()+target;
                case -90 -> mc.player.getX()>=ORIGIN.getX()+target;
                case 90 -> mc.player.getX()<=ORIGIN.getX()+target;
                default -> throw new AssertionError("Invalid walking bearing");
            },400);
        } finally {c.getInput().releaseKey(o->o.keyUp);}
        c.waitTicks(6);
    }

    private static void place(TestServerContext server,double x,double y,double z,int yaw,int pitch) {
        WesternApartmentWalkthrough.teleport(server,ORIGIN.getX()+x,ORIGIN.getY()+y,ORIGIN.getZ()+z,yaw,pitch);
    }
    private static void view(ClientGameTestContext c,TestSingleplayerContext world,String name,
            int x,int y,int z,int tx,int ty,int tz) {
        double dx=tx+.5-x, dz=tz+.5-z;
        int yaw=(int)Math.round(Math.toDegrees(Math.atan2(-dx,dz)));
        int pitch=(int)Math.round(Math.toDegrees(Math.atan2(y+1.62-ty-.5,Math.hypot(dx,dz))));
        place(world.getServer(),x,y,z,yaw,pitch);
        c.waitFor(mc->mc.player.distanceToSqr(ORIGIN.getX()+x,ORIGIN.getY()+y,ORIGIN.getZ()+z)<.1,100);
        world.getConnection().waitForChunksRender(true,1200);
        c.runOnClient(mc->{if(!mc.gui.hud.isHidden()) mc.gui.hud.toggle();});
        c.waitTicks(20); c.takeScreenshot("western_gardens_"+name);
        c.runOnClient(mc->{if(mc.gui.hud.isHidden())mc.gui.hud.toggle();});
    }
}
