package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.NutcrackerGolems;
import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import io.github.jimbozoomer.jugcraft.season.TownUniforms;
import io.github.jimbozoomer.jugcraft.town.*;
import java.time.MonthDay;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Verify the server's calendar, joining mid-season, selective tracking, and the January restoration on the client. */
public final class TownParadeReview implements FabricClientGameTest {
    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            var host = world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("fill -12 149 -6 12 149 12 minecraft:spruce_planks");
            host.runCommand("fill -12 150 -4 12 156 -4 minecraft:dark_oak_planks");
            for (int x = -12; x <= 12; x += 4) {
                host.runCommand("fill "+x+" 150 -3 "+x+" 156 -3 minecraft:stripped_spruce_log");
                host.runCommand("setblock "+x+" 153 -2 minecraft:lantern");
            }
            host.runCommand("tp @p 0 150.05 5.65 180 4");
            ctx.waitTicks(16);
            host.runOnServer(server -> {
                var level = server.overworld();
                int half = TownData.get().size / 2;
                TownState.get(level).place(new BlockPos(-half, 80, -half));
                JugcraftSeasons.setFixedDate(server, MonthDay.of(11, 30));
                Townsfolk guard = citizen(level, -4, "guard", "townsfolk_1");
                guard.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.LANTERN));
                check(!TownUniforms.dressed(guard), "Too early");
                JugcraftSeasons.setFixedDate(server, MonthDay.of(12, 1));
                check(TownUniforms.dressed(guard), "Existing guard missed opening day");
                citizen(level, -2, "baker", "townsfolk_2");
                citizen(level, 0, "baker", "guest_makima_winter");
                place(level, EntityTypes.VILLAGER, 2);
                place(level, EntityTypes.IRON_GOLEM, 4);
                IronGolem personal = place(level, EntityTypes.IRON_GOLEM, 14);
                personal.setItemSlot(EquipmentSlot.HEAD, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(NutcrackerGolems.UNIFORM)));
                IronGolem outside = place(level, EntityTypes.IRON_GOLEM, -9);
                outside.setNoGravity(true);
                outside.setPos(-9, 195, 0);
                JugcraftSeasons.setFixedDate(server, MonthDay.of(1, 15));
            });
            ctx.waitTicks(40);
            verify(ctx, true);
            world.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.waitTicks(3);
            ctx.takeScreenshot("town_parade");
            host.runOnServer(server -> JugcraftSeasons.setFixedDate(server, MonthDay.of(1, 16)));
            ctx.waitTicks(25);
            verify(ctx, false);
            ctx.takeScreenshot("town_parade_restored");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }

    private static Townsfolk citizen(ServerLevel level, int x, String role, String skin) {
        Townsfolk npc = place(level, JugcraftTown.TOWNSFOLK, x);
        npc.refresh(new TownData.Spot(-1, role, null, role, skin, BlockPos.ZERO), npc.blockPosition());
        return npc;
    }

    private static <T extends Mob> T place(ServerLevel level, EntityType<T> type, int x) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.snapTo(x, 150, 0, 0, 0);
        mob.setYHeadRot(0);
        mob.setYBodyRot(0);
        check(level.addFreshEntity(mob), "Could not place " + type);
        return mob;
    }

    private static void verify(ClientGameTestContext ctx, boolean active) {
        ctx.runOnClient(mc -> {
            int seen = 0;
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (entity.getY() < 149 || !(entity instanceof Townsfolk || entity instanceof IronGolem ||
                        entity.getType() == EntityTypes.VILLAGER)) continue;
                seen++;
                boolean expected = active && entity.getY() < 190;
                check(TownUniforms.dressed(entity) == expected, "Wrong parade state for " + entity);
                if (entity instanceof IronGolem iron)
                    check(NutcrackerGolems.dressed(iron) == (entity.getX() > 7), "Real uniform changed");
                if (entity instanceof Townsfolk npc && npc.getX() < -3)
                    check(npc.getMainHandItem().is(Items.LANTERN), "Guard lost equipment");
            }
            check(seen == 7, "Expected seven tracked fixtures, got " + seen);
            check(!TownUniforms.dressed(mc.player), "Dressed a player");
        });
    }
}
