package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.HarvestFestival;
import io.github.jimbozoomer.jugcraft.town.JugcraftTown;
import io.github.jimbozoomer.jugcraft.town.TownData;
import io.github.jimbozoomer.jugcraft.town.TownShops;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Shows representative winter outfits and the affected residents from in front and above. */
public final class WinterWardrobeClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        boolean hidden = context.computeOnClient(client -> client.gui.hud.isHidden());
        try (var world = context.worldBuilder().create()) {
            context.runOnClient(client -> {
                if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
            });
            var server = world.getServer();
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("gamemode spectator @p");
            var p = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition().above(6));
            int x = p.getX(), y = p.getY(), z = p.getZ();
            server.runCommand("fill %d %d %d %d %d %d minecraft:smooth_quartz".formatted(x-9,y-1,z-3,x+9,y-1,z+2));
            String[][] displays = {
                    {"black_watch_cap", "black_peacoat", "black_snow_pants", "black_snow_boots"},
                    {"candy_cane_scarf", "snowstar_sweater", "white_snow_pants", "brown_snow_boots"},
                    {"nutcracker_costume"}, {"snowman_costume"}, {"santa_outfit"}
            };
            String[] slots = {"head", "chest", "legs", "feet"};
            for (int i = 0; i < displays.length; i++) {
                String[] worn = new String[displays[i].length];
                for (int j = 0; j < worn.length; j++) {
                    worn[j] = slots[j] + ":{id:\"jugcraft:" + displays[i][j] + "\",count:1}";
                }
                server.runCommand("summon minecraft:armor_stand %d %d %d {ShowArms:1b,NoGravity:1b,NoBasePlate:1b,equipment:{%s}}"
                        .formatted(x - 4 + 2 * i, y, z, String.join(",", worn)));
            }
            server.runCommand("tp @p %d %d %d 180 6".formatted(x, y, z + 5));
            context.waitFor(client -> client.level.getBlockState(p.below()).is(Blocks.SMOOTH_QUARTZ)
                    && client.level.getEntitiesOfClass(ArmorStand.class, new AABB(p).inflate(9)).size() == displays.length);
            context.waitTicks(40);
            context.runOnClient(client -> {
                var assets = client.getResourceManager();
                for (var offer : TownShops.get().shop("western_tailor").sells()) {
                    var key = offer.item().substring("jugcraft:".length());
                    if (assets.getResource(Jugcraft.id("textures/item/" + key + ".png")).isEmpty()) {
                        throw new AssertionError("Missing item art for " + key);
                    }
                }
            });
            context.takeScreenshot("jugcraft_winter_tailor_lineup");
            server.runCommand("kill @e[type=minecraft:armor_stand]");
            server.runCommand("kill @e[type=minecraft:item]");

            server.runOnServer(s -> {
                var level = s.overworld();
                String[] skins = {"shopkeeper_green", "decorator_green", "shopkeeper_blue", "guard_red"};
                for (int i = 0; i < skins.length; i++) {
                    String skin = skins[i];
                    var npc = JugcraftTown.TOWNSFOLK.create(level, EntitySpawnReason.STRUCTURE);
                    BlockPos home = p.offset(-4 + 2 * i, 0, 2);
                    npc.setUp(new TownData.Spot(-1, "shopkeeper", "western_tailor", skin, skin, home), home);
                    npc.setNoAi(true);
                    npc.snapTo(home.getX() + .5, home.getY(), home.getZ() + .5, 0, 0);
                    level.addFreshEntity(npc);
                }
            });
            boolean previous = context.computeOnClient(c -> HarvestFestival.clientCostumes());
            try {
                context.runOnClient(c -> HarvestFestival.setClientCostumes(false));
                server.runCommand("tp @p %d %d %d 180 6".formatted(x - 1, y, z + 7));
                context.waitTicks(12);
                context.takeScreenshot("jugcraft_townsfolk_hands");
                context.runOnClient(c -> HarvestFestival.setClientCostumes(true));
                server.runCommand("tp @p %d %d %d 180 23".formatted(x - 1, y + 2, z + 7));
                context.waitTicks(12);
                context.takeScreenshot("jugcraft_townsfolk_festival_headwear");
            } finally {
                context.runOnClient(c -> HarvestFestival.setClientCostumes(previous));
            }
        } finally {
            context.runOnClient(client -> {
                if (client.gui.hud.isHidden() != hidden) client.gui.hud.toggle();
            });
        }
    }
}
