package io.github.jimbozoomer.jugcraft.test;

import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;

/** Traverse both outer walls on foot on a fresh copy of the surveyed waterfront. */
public final class WesternCoastalWalkthrough implements FabricClientGameTest {
    private static final int[][] NORTH = {{1060,450},{1060,448},{1063,444},{1070,442},{1079,440},
        {1086,437},{1091,434},{1094,431},{1094,429},{1094,427}};
    private static final int[][] SOUTH = {{1060,549},{1060,551},{1064,559},{1073,567},{1088,576},
        {1101,584},{1113,589},{1122,592},{1127,593},{1128,594}};
    private static final BlockPos BEACON = new BlockPos(1092,66,431);
    private static final String COMMAND = "jugcraft town expansion ";

    @Override public void runTest(ClientGameTestContext c) {
        String reference=System.getenv("JUGCRAFT_WESTERN_COAST_SAVE");
        if(reference==null) return;
        var save=HarbourWalkthroughWorlds.furnishedSave(c,Path.of(reference));
        try(var world=save.open()) {
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set 3500");
            server.runCommand("weather clear");
            server.runCommand("forceload add 1040 416 1140 605");
            server.runOnServer(s->{
                for(int x=65;x<=71;x++) for(int z=26;z<=37;z++) s.overworld().getChunk(x,z);
                if(!s.overworld().isEmptyBlock(BEACON)) throw new AssertionError("Fixture has an occupied north beacon");
            });
            server.runCommand(COMMAND+"boardwalks apply");
            server.runCommand(COMMAND+"quaylights apply");
            server.runCommand(COMMAND+"boardwalks rollback");
            server.runOnServer(s->{if(!s.overworld().getBlockState(BEACON).is(Blocks.LANTERN))
                throw new AssertionError("Boardwalks or their lighting failed to install");});
            server.runCommand(COMMAND+"quaylights rollback");
            server.runOnServer(s->{if(!s.overworld().isEmptyBlock(BEACON)) throw new AssertionError("Lamp rollback failed");});
            server.runCommand(COMMAND+"quaylights apply");

            view(c,world,"customs_clock",1055,66,505,1067,76,496);
            view(c,world,"customs_clock_market",1045,64,498,1067,76,496);
            view(c,world,"north_beach",1098,71,425,1083,65,437);
            server.runCommand("time set 13000");
            view(c,world,"south_beach",1132,71,600,1113,65,589);
            server.runOnServer(s->{
                var level=s.overworld();
                for(var route:new int[][][]{NORTH,SOUTH}) {
                    int min=15;
                    for(int i=1;i<route.length;i++) {
                        int[] start=route[i-1], end=route[i];
                        int dx=end[0]-start[0], dz=end[1]-start[1];
                        int steps=Math.max(Math.abs(dx),Math.abs(dz));
                        for(int n=0;n<=steps;n++) {
                            int x=start[0]+(int)Math.round((double)dx*n/steps);
                            int z=start[1]+(int)Math.round((double)dz*n/steps);
                            int light=level.getBrightness(LightLayer.BLOCK,new BlockPos(x,65,z));
                            min=Math.min(min,light);
                            if(light<1) throw new AssertionError("Unlit centre of coastal walk at "+x+", "+z);
                        }
                    }
                    System.out.println("Coastal centreline minimum block light: "+min);
                }
            });
            server.runCommand("time set 3500");
            server.runCommand("gamemode survival @p");
            boolean autoJump=c.computeOnClient(mc->mc.options.autoJump().get());
            c.runOnClient(mc->mc.options.autoJump().set(false));
            try {
                for(var route:new int[][][]{NORTH,SOUTH}) {
                    int[] start=route[0];
                    WesternApartmentWalkthrough.teleport(server,start[0]+.5,65,start[1]+.5,0,0);
                    c.waitTicks(10);
                    for(int i=1;i<route.length;i++) walk(c,route[i]);
                    c.waitTicks(8);
                    if(!c.computeOnClient(mc->mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.SAND)))
                        throw new AssertionError("Route did not land on natural sand at "+mcPosition(c));
                    for(int i=route.length-2;i>=0;i--) walk(c,route[i]);
                }
            } finally {c.runOnClient(mc->mc.options.autoJump().set(autoJump));}
        }
        try(var world=save.open()) {
            world.getServer().runOnServer(s->{if(!s.overworld().getBlockState(BEACON).is(Blocks.LANTERN))
                throw new AssertionError("Lighting did not survive reopening the harbour");});
        }
        System.out.println("Coastal review passed: surveyed lighting, rollback, both sandy landings, both return walks and reopening.");
    }

    private static String mcPosition(ClientGameTestContext c) {
        return c.computeOnClient(mc->mc.player.blockPosition().toShortString());
    }

    private static void walk(ClientGameTestContext c,int[] target) {
        c.getInput().holdKey(o->o.keyUp);
        try {
            c.waitFor(mc->{
                double dx=target[0]+.5-mc.player.getX(), dz=target[1]+.5-mc.player.getZ();
                mc.player.setYRot((float)Math.toDegrees(Math.atan2(-dx,dz)));
                mc.player.setXRot(4);
                return dx*dx+dz*dz < .15;
            },260);
        } catch(RuntimeException | AssertionError e) {
            throw new AssertionError("Walking to "+target[0]+", "+target[1]+" stopped at "+mcPosition(c),e);
        } finally {c.getInput().releaseKey(o->o.keyUp);}
    }

    private static void view(ClientGameTestContext c,TestSingleplayerContext world,String name,
            int x,int y,int z,int lookX,int lookY,int lookZ) {
        double dx=lookX+.5-x,dz=lookZ+.5-z;
        int yaw=(int)Math.round(Math.toDegrees(Math.atan2(-dx,dz)));
        int pitch=(int)Math.round(Math.toDegrees(Math.atan2(y+1.62-lookY-.5,Math.hypot(dx,dz))));
        WesternApartmentWalkthrough.teleport(world.getServer(),x,y,z,yaw,pitch);
        c.waitFor(mc->mc.player.distanceToSqr(x,y,z)<.1,100);
        world.getConnection().waitForChunksRender(true,1200);
        c.runOnClient(mc->{if(!mc.gui.hud.isHidden()) mc.gui.hud.toggle();});
        c.waitTicks(20);
        c.takeScreenshot("western_coast_"+name);
        c.runOnClient(mc->{if(mc.gui.hud.isHidden()) mc.gui.hud.toggle();});
    }
}
