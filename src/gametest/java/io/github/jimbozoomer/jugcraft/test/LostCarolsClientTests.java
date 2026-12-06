package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.krampus.Krampus;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Search fresh chunks on a fixed seed. Nothing is placed or seeded by the test. */
public final class LostCarolsClientTests implements FabricClientGameTest {
    private static final Map<String,String> PRIZES=Map.of("fallen_sleigh","sleigh","broken_globe","village",
        "lost_airmail","airship","still_fair","fair");
    private record Site(BlockPos center,Direction front) {}

    private static void search(ServerLevel world,int x,int z,Map<String,Site> found) {
        for (var be:world.getChunk(x,z).getBlockEntities().values()) {
            if (!(be instanceof BarrelBlockEntity barrel) || barrel.getLootTable()==null) continue;
            String name=barrel.getLootTable().identifier().getPath().replace("chests/","");
            if (!PRIZES.containsKey(name) || found.containsKey(name)) continue;
            var reward=BuiltInRegistries.ITEM.getValue(Jugcraft.id("krampus_"+PRIZES.get(name)+"_globe"));
            if (barrel.countItem(reward)!=1 || barrel.countItem(Krampus.item("black_mark"))!=4)
                throw new AssertionError("Missing guaranteed loot at "+name);
            int height=switch(name) { case "fallen_sleigh" -> 4; case "broken_globe" -> 3; case "still_fair" -> 2; default -> 1; };
            var center=new BlockPos(x*16+8,be.getBlockPos().getY()-height,z*16+8);
            var site=new Site(center,barrel.getBlockState().getValue(BlockStateProperties.FACING));
            found.put(name,site);
            System.out.println("Lost carol "+name+" "+site);
        }
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var session=c.worldBuilder().adjustSettings(s->{s.setSeed("42");s.setGenerateStructures(true);}).create()) {
            var host=session.getServer();
            host.runCommand("gamemode spectator @a");
            host.runCommand("difficulty peaceful");
            host.runCommand("execute in jugcraft:krampus_hollow run weather clear");
            var found=new LinkedHashMap<String,Site>();
            // Yield between rows to let the integrated server serve ticks and release old chunks.
            for (int z=-14;z<24 && found.size()<4;z++) {
                int row=z;
                host.runOnServer(s->{
                    var level=s.getLevel(Krampus.HOLLOW);
                    for (int x=-13;x<17 && found.size()<4;x++) search(level,x,row,found);
                });
            }
            if (!found.keySet().equals(PRIZES.keySet())) throw new AssertionError("Only found "+found.keySet());
            c.getInput().pressKey(o->o.keyToggleGui);
            c.runOnClient(mc->mc.options.fov().set(65));
            for (var name:found.keySet()) {
                var site=found.get(name);
                boolean tall=name.equals("lost_airmail") || name.equals("still_fair");
                var camera=site.center.relative(site.front,tall?18:14).relative(site.front.getClockWise(),tall?6:5);
                host.runOnServer(s->{
                    var p=s.getPlayerList().getPlayers().getFirst();
                    p.teleportTo(s.getLevel(Krampus.HOLLOW),camera.getX()+.5,camera.getY()+(tall?15:10),camera.getZ()+.5,
                        Set.of(),site.front.getOpposite().toYRot()+19,tall?20:24,true);
                });
                c.waitTicks(22);
                session.getConnection().waitForChunksRender();
                c.waitTicks(10);
                c.takeScreenshot(name);
                var close=site.center.relative(site.front,8).relative(site.front.getCounterClockWise(),2);
                host.runOnServer(s->s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Krampus.HOLLOW),
                    close.getX()+.5,close.getY()+3,close.getZ()+.5,Set.of(),site.front.getOpposite().toYRot()-14,tall?-13:-2,true));
                c.waitTicks(12);
                c.takeScreenshot(name+"_near");
            }
            c.getInput().pressKey(o->o.keyToggleGui);
        }
    }
}
