package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.ShowcaseBlockEntity;
import io.github.jimbozoomer.jugcraft.client.TownMotionChecks;
import io.github.jimbozoomer.jugcraft.town.JugcraftTown;
import io.github.jimbozoomer.jugcraft.town.TownRoutine;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.phys.AABB;

public final class MarketClientTests implements FabricClientGameTest {
    // Only the photo fixtures override work. Live towns choose the synced activity from their schedules.
    @SuppressWarnings("unchecked")
    private static void working(Townsfolk actor,TownRoutine.Activity action) {
        try {
            var key=Townsfolk.class.getDeclaredField("ACTIVITY");
            key.setAccessible(true);
            actor.getEntityData().set((EntityDataAccessor<Integer>)key.get(null),action.ordinal());
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set 3000");
            server.runCommand("tp @p 15 243 11");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill -19 239 -19 47 239 47 minecraft:grass_block");
            server.runCommand("place template jugcraft:town/rose_and_rye 0 239 0");
            server.runCommand("summon jugcraft:townsfolk 8.5 240 10.35 {NoAI:1b,PersistenceRequired:1b,skin:'florist',Rotation:[0f,0f]}");
            server.runCommand("summon jugcraft:townsfolk 23.5 240 10.35 {NoAI:1b,PersistenceRequired:1b,skin:'baker',Rotation:[0f,0f]}");
            c.waitTicks(20);
            server.runOnServer(s->{
                var l=s.overworld();
                for(int x:new int[]{7,9,21,23}) {
                    if (!(l.getBlockEntity(new BlockPos(x,241,14)) instanceof ShowcaseBlockEntity stock) || stock.count()!=4)
                        throw new AssertionError("Missing stock at "+x);
                }
                var actors=l.getEntities(JugcraftTown.TOWNSFOLK,new AABB(0,239,0,31,249,23),v->true);
                if(actors.size()!=2) throw new AssertionError("Missing residents");
                for(var v:actors) working(v,v.getX()<15?TownRoutine.Activity.TEND:TownRoutine.Activity.KNEAD);
            });
            c.getInput().pressKey(o->o.keyToggleGui);
            for(String line:new String[]{
                    "street 20 244 33 165 -7","flowers 10.9 240 13.6 146 10",
                    "florist 8.5 240.4 13.22 180 14","stems 8.1 241 12 0 14",
                    "bench 10.2 240 7 175 12","nursery 7 246 9 -135 17",
                    "bakery 19.1 240 13.8 231 10","baker 23.5 240 12.9 180 11",
                    "cakes 22.4 241 12.4 0 23","oven 22.8 240 7.5 141 11",
                    "cafe 22 247 8 -2 17","balcony 16 249 26 139 17",
                    "bread 23.4 240.78 13.52 0 30","tarts 21.5 240.78 13.52 0 28",
                    "window 6 242 19 142 15","sign 12 242 20 140 -12","upper 18 247 13 213 8"}) {
                var fields=line.split(" ",2);
                server.runCommand("tp @p "+fields[1]);
                world.getConnection().waitForChunksRender();
                c.waitTicks(21);
                c.takeScreenshot("market_"+fields[0]);
                if(fields[0].equals("baker") || fields[0].equals("florist")) {
                    for(int i=0;i<5;i++){
                        c.waitTicks(22);
                        c.takeScreenshot("market_"+fields[0]+i);
                    }
                }
            }
            String[] flowers=("poppy dandelion blue_orchid allium azure_bluet red_tulip orange_tulip white_tulip "+
                    "pink_tulip oxeye_daisy cornflower lily_of_the_valley sunflower lilac rose_bush peony "+
                    "torchflower wither_rose closed_eyeblossom open_eyeblossom").split(" ");
            server.runCommand("fill 12 240 26 18 240 26 minecraft:spruce_planks");
            for(int i=0;i<5;i++) {
                String items="";
                for(int j=0;j<4;j++)items+=(j==0?"":",")+"{id:'minecraft:"+flowers[4*i+j]+"',count:1}";
                server.runCommand("setblock "+(13+i)+" 241 26 jugcraft:market_trough[facing=south]{items:["+items+"]}");
            }
            server.runCommand("tp @p 15.5 240.8 30 180 14");
            c.waitTicks(28);
            c.takeScreenshot("market_twenty");
            server.runCommand("time set 14000");
            server.runCommand("tp @p 9 243 34 198 -7");
            c.waitTicks(38);
            c.takeScreenshot("market_dusk");
            c.getInput().pressKey(o->o.keyToggleGui);
            c.runOnClient(mc->TownMotionChecks.verify());
        }
    }
}
