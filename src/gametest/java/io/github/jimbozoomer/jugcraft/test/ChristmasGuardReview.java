package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasGuard;
import io.github.jimbozoomer.jugcraft.client.ChristmasGuardRenderer;
import io.github.jimbozoomer.jugcraft.client.TownDispatchScreen;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public final class ChristmasGuardReview implements FabricClientGameTest {
    private static final BlockPos YARD = new BlockPos(16420, 126, 15234);
    private static final String COOKIE = "gingerbread_man_guard";
    private static final String TOY = "toy_soldier_guard";

    @Override public void runTest(ClientGameTestContext client) {
        boolean hidden = client.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = client.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("weather clear");
            server.runCommand("time set 3500");
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            server.runCommand("forceload add 16405 15219 16436 15249");
            server.runCommand("tp @p 16420 127 15230");
            server.waitFor(s -> s.overworld().isPositionEntityTicking(YARD), 600);
            decorate(world);
            server.runCommand("summon jugcraft:" + COOKIE + " 16421.45 126 15234.35 {NoAI:1b,Rotation:[177f,0f]}");
            server.runCommand("summon jugcraft:" + TOY + " 16419.55 126 15234.65 {NoAI:1b,Rotation:[192f,0f]}");
            int[] ids = server.computeOnServer(s -> {
                var guards = s.overworld().getEntitiesOfClass(ChristmasGuard.class, new AABB(YARD).inflate(6));
                if (guards.size() != 2) throw new AssertionError("Expected two guards in the courtyard");
                return guards.stream().mapToInt(ChristmasGuard::getId).toArray();
            });
            client.waitFor(mc -> mc.level != null && mc.level.getEntity(ids[0]) != null && mc.level.getEntity(ids[1]) != null, 500);
            client.runOnClient(mc -> {
                for (int id : ids) {
                    var guard = (ChristmasGuard) mc.level.getEntity(id);
                    if (!(mc.getEntityRenderDispatcher().getRenderer(guard) instanceof ChristmasGuardRenderer)) {
                        throw new AssertionError("Missing custom guard renderer " + guard.getType());
                    }
                }
                for (String name : List.of(COOKIE, TOY)) {
                    var stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)));
                    if (stack.isEmpty()) throw new AssertionError("Missing guard item " + name);
                    for (var mode : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                        var state = new ItemStackRenderState();
                        mc.getItemModelResolver().updateForTopItem(state, stack, mode, mc.level, mc.player, 0);
                        if (state.isEmpty()) throw new AssertionError("Missing guard item model for " + name + " " + mode);
                    }
                }
            });
            client.waitTicks(35);
            camera(client,world, .58,1.35,-3.10, .51,.94,.48);
            client.takeScreenshot("christmas_guards_courtyard");
            camera(client,world, 2.28,1.17,-1.47, 1.45,.80,.35);
            client.takeScreenshot("gingerbread_man_guard");
            camera(client,world, -1.26,1.40,-1.64, -.45,1,.65);
            client.takeScreenshot("toy_soldier_guard");
            camera(client,world, -.63,1.46,2.99, -.45,1,.65);
            client.takeScreenshot("toy_soldier_clockwork_key");
            camera(client,world, 2.70,1.53,-2.60, .50,.88,.28);
            server.runCommand("difficulty normal");
            server.runCommand("summon minecraft:husk 16420.40 126 15233.90 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
            server.runOnServer(s -> {
                for (int id : ids) ((ChristmasGuard)s.overworld().getEntity(id)).setNoAi(false);
            });
            client.waitFor(mc -> {
                for (int id : ids) {
                    var guard = (ChristmasGuard) mc.level.getEntity(id);
                    if (guard != null && guard.getSwingAnimation(.5F) > .09F) return true;
                }
                return false;
            }, 240);
            client.takeScreenshot("christmas_guard_defense");
            System.out.println("CHRISTMAS_GUARD_REVIEW_PASS two entity renderers, four item contexts, synchronized melee and five photos");
        } finally {
            client.runOnClient(mc -> { if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle(); });
        }
    }

    private static void decorate(TestSingleplayerContext w) {
        fill(w,-11,-1,-9,11,9,10,"minecraft:air");
        fill(w,-11,-1,-9,11,-1,10,"minecraft:snow_block");
        fill(w,-4,-1,-3,4,-1,5,"minecraft:spruce_planks");
        fill(w,-3,-1,-3,3,-1,4,"jugcraft:cottage_bow_parquet");
        for (int i : new int[]{-6, 6}) {
            fill(w,i,0,-2,i,2,-2,"minecraft:spruce_fence");
            fill(w,i,3,-2,i,3,-2,"minecraft:lantern");
            fill(w,i,0,-1,i,0,5,"minecraft:spruce_fence");
        }
        fill(w,-11,0,7,11,5,7,"jugcraft:cottage_blush_beadboard");
        fill(w,-11,0,7,11,1,7,"jugcraft:cottage_ivory_wainscot");
        fill(w,-11,5,6,11,5,6,"jugcraft:cottage_lace_fascia");
        for (int x : new int[]{-8,-2,4}) {
            fill(w,x,2,7,x+2,4,7,"jugcraft:cottage_rose_casement");
            fill(w,x,1,6,x+2,1,6,"minecraft:spruce_slab[type=top]");
        }
        for (int x : new int[]{-6,5}) {
            fill(w,x,0,4,x,3,4,"minecraft:spruce_log");
            fill(w,x-1,1,3,x+1,1,5,"minecraft:spruce_leaves[persistent=true]");
            fill(w,x-1,2,4,x+1,2,4,"minecraft:spruce_leaves[persistent=true]");
            fill(w,x,2,3,x,2,5,"minecraft:spruce_leaves[persistent=true]");
            fill(w,x,3,4,x,4,4,"minecraft:spruce_leaves[persistent=true]");
            fill(w,x,5,4,x,5,4,"minecraft:snow");
        }
        fill(w,0,4,-3,0,4,-3,"minecraft:light[level=15]");
    }

    private static void fill(TestSingleplayerContext w, int x,int y,int z,int xx,int yy,int zz,String block) {
        w.getServer().runCommand("fill %d %d %d %d %d %d %s".formatted(YARD.getX()+x,YARD.getY()+y,YARD.getZ()+z,
                YARD.getX()+xx,YARD.getY()+yy,YARD.getZ()+zz,block));
    }

    private static void camera(ClientGameTestContext client, TestSingleplayerContext world, double dx,double eye,double dz,
                               double tx,double ty,double tz) {
        double x=YARD.getX()+dx, y=YARD.getY()+eye-1.62, z=YARD.getZ()+dz;
        double yaw=Math.toDegrees(Math.atan2(dx-tx,tz-dz)), pitch=Math.toDegrees(Math.atan2(eye-ty,Math.hypot(tx-dx,tz-dz)));
        world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.4f %.4f %.4f %.2f %.2f",x,y,z,yaw,pitch));
        client.waitFor(mc -> mc.player != null && mc.player.distanceToSqr(x,y,z)<.005,200);
        world.getConnection().waitForClientboundPackets();
        world.getConnection().waitForChunksRender();
        client.runOnClient(mc -> {
            if (mc.gui.screen() instanceof TownDispatchScreen screen) screen.onClose();
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        });
        client.waitTicks(12);
    }
}
