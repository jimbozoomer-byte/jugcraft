package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.lineage.Gift;
import io.github.jimbozoomer.jugcraft.lineage.Line;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import java.util.ArrayList;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Verify tracking, clipping and natural regrowth across the integrated server boundary. */
public final class FleeceClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().create()) {
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("tp @p 8.5 248.4 15.5 180 10");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill 0 247 0 16 247 16 minecraft:spruce_planks");
            server.runCommand("fill 0 248 4 16 252 4 minecraft:white_terracotta");
            var animals=new ArrayList<Animal>();
            server.runOnServer(s -> {
                var level=s.getPlayerList().getPlayers().getFirst().level();
                for (int i=0;i<3;i++) {
                    Animal a=(i==0?EntityTypes.GOAT:EntityTypes.PIG).create(level,EntitySpawnReason.COMMAND);
                    a.snapTo(10.6-i*2.1,248,7.5,48,0);
                    a.setYHeadRot(48);
                    a.setYBodyRot(48);
                    a.setNoAi(true);
                    if (i==2) a.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));
                    var line=Line.of(new int[Line.GRADES],Map.of((i==0?Gift.ANGORA:Gift.WOOLLY_COAT).id,2),"",0);
                    a.setAttached(Lineage.LINE,line);
                    Lineage.applyVigour(a,line);
                    level.addFreshEntity(a);
                    animals.add(a);
                }
            });
            int old=c.computeOnClient(mc -> mc.options.fov().get());
            c.runOnClient(mc -> mc.options.fov().set(32));
            c.getInput().pressKey(o -> o.keyToggleGui);
            try {
                check(c,"grown",true);
                server.runOnServer(s -> {
                    var level=s.getPlayerList().getPlayers().getFirst().level();
                    for (var a:animals) if (!Lineage.dispenseShears(level,a.blockPosition(),new ItemStack(Items.SHEARS)))
                        throw new AssertionError("Could not shear "+a);
                });
                check(c,"clipped",false);
                server.runOnServer(s -> {
                    var level=s.getPlayerList().getPlayers().getFirst().level();
                    s.getWorldData().overworldData().setGameTime(level.getGameTime()+Lineage.REGROW_TICKS);
                });
                check(c,"regrown",true);
            } finally {
                c.runOnClient(mc -> mc.options.fov().set(old));
                c.getInput().pressKey(o -> o.keyToggleGui);
            }
        }
    }

    private static void check(ClientGameTestContext c,String name,boolean expected) {
        c.waitTicks(50);
        c.runOnClient(mc -> {
            int seen=0;
            for (var e:mc.level.entitiesForRendering()) if (e instanceof Animal a && a.getY()>247 && a.getY()<249) {
                if (Lineage.visibleCoat(a)!=expected) throw new AssertionError(name+" tracking failed for "+a);
                seen++;
            }
            if (seen!=3) throw new AssertionError("Expected three animals");
        });
        c.takeScreenshot("fleece_"+name);
    }
}
