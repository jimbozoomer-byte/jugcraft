package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.tower.crew.PlasmaWounds;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Client game test for plasma wounds on a mob not drawn from model parts (client/PlasmaWoundsMesh), the Fable Scarecrow
 * (Justin, 3 December 2026: "it kind of like bounces up and stuff and down and goes in these weird angles ... it'll show
 * that little tube thing through it ... it'll like stretch out ... the hole"): one bolt right through its chest, then a
 * picture every few ticks from the side the bolt went in by and from in front, while its own animation bobs and tilts it.
 * In every picture the hole should sit on the same spot of its body, the tube inside it hidden by the body round it.
 */
public class PlasmaWoundsMeshClientGameTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			singleplayer.getConnection().waitForChunksRender();
			BlockPos origin = context.computeOnClient(client -> BlockPos.containing(client.player.position()));
			int x = origin.getX(), y = origin.getY(), z = origin.getZ();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("difficulty normal");
			server.runCommand("gamerule minecraft:send_command_feedback false");
			// survival, so the scarecrow (hostile) comes for the camera and strains at its pen: walking, bobbing, turning
			server.runCommand("gamemode survival @p");
			server.runCommand("effect give @p minecraft:resistance infinite 255 true");
			server.runCommand("effect give @p minecraft:regeneration infinite 255 true");
			// the screen's text and hand hidden (26.3's Options has no hideGui field: its toggle pressed once)
			context.getInput().pressKey(options -> options.keyToggleGui);
			server.runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x - 8, y - 2, z - 8, x + 8, y - 1, z + 8));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 8, y, z - 8, x + 8, y + 8, z + 8));
			// a pen of barriers one block wide, so it stays put but keeps its AI (its animation bobs and tilts it)
			int px = x, pz = z - 4;
			server.runCommand("fill %d %d %d %d %d %d minecraft:barrier hollow".formatted(px - 1, y, pz - 1, px + 1, y + 4, pz + 1));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(px, y, pz, px, y + 3, pz));
			context.waitTicks(10);
			int id = server.computeOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				var mob = Menagerie.TYPES.get("fable_scarecrow").create(level, EntitySpawnReason.COMMAND);
				mob.snapTo(px + 0.5, y, pz + 0.5, 180, 0);
				if (mob instanceof Mob m) {
					m.setPersistenceRequired();
				}
				level.addFreshEntity(mob);
				return mob.getId();
			});
			context.waitTicks(40);
			// the bolt: level, from its left (east) to its right, through the middle of its chest
			server.runOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				if (level.getEntity(id) instanceof LivingEntity mob) {
					AABB box = mob.getBoundingBox();
					Vec3 at = new Vec3(box.getCenter().x, box.minY + box.getYsize() * 0.62, box.getCenter().z);
					PlasmaWounds.burn(level, mob, at, new Vec3(-1, 0, 0), false);
					System.out.println("[plasma mesh test] burned the scarecrow at " + at + ", box " + box);
				}
			});
			context.waitTicks(5);
			// from the side the bolt went in by, a little in front and above
			place(context, singleplayer, px + 3, y, pz + 1, 108, 8);
			for (int i = 0; i < 8; i++) {
				context.takeScreenshot("jugcraft_plasma_mesh_side_" + i);
				context.waitTicks(3);
			}
			// from in front, a little to the side the bolt came out of
			place(context, singleplayer, px - 1, y, pz + 3, 198, 8);
			for (int i = 0; i < 8; i++) {
				context.takeScreenshot("jugcraft_plasma_mesh_front_" + i);
				context.waitTicks(3);
			}
			graze(context, singleplayer, x, y, z);
		}
	}

	/**
	 * Justin, 3 December 2026: "Test it out at the side of the scarecrow to, like 3/4 of it hitting its side while some of it
	 * didn't hit anything because it was on the edge of the creature". Three scarecrows in a row, each shot front to back
	 * along its right side, a little further out each time (the bolt's hole is 2 px across its radius on a mob this size),
	 * so that one of them takes about three quarters of the hole in its side and the rest passes by: a groove, not a
	 * tunnel. Each is pictured from its front right, held still first, then with its AI back on so it turns and bobs.
	 */
	private static void graze(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int z) {
		TestServerContext server = singleplayer.getServer();
		float[] offsets = {0.32F, 0.36F, 0.40F};
		int[] ids = new int[offsets.length];
		for (int k = 0; k < offsets.length; k++) {
			int gx = x + 5 + 4 * k, gz = z - 4;
			server.runCommand("fill %d %d %d %d %d %d minecraft:barrier hollow".formatted(gx - 1, y, gz - 1, gx + 1, y + 4, gz + 1));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(gx, y, gz, gx, y + 3, gz));
			final int fk = k;
			ids[k] = server.computeOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				var mob = Menagerie.TYPES.get("fable_scarecrow").create(level, EntitySpawnReason.COMMAND);
				mob.snapTo(gx + 0.5, y, gz + 0.5, 180, 0);
				if (mob instanceof Mob m) {
					m.setPersistenceRequired();
					m.setNoAi(true);
				}
				if (mob instanceof LivingEntity l) {
					l.setYBodyRot(180);
					l.setYHeadRot(180);
				}
				level.addFreshEntity(mob);
				return mob.getId();
			});
		}
		context.waitTicks(30);
		for (int k = 0; k < offsets.length; k++) {
			final int id = ids[k];
			final float off = offsets[k];
			server.runOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				if (level.getEntity(id) instanceof LivingEntity mob) {
					AABB box = mob.getBoundingBox();
					// it faces north (-z): its right side is east (+x); the bolt goes front to back (+z), off to the right
					Vec3 at = new Vec3(box.getCenter().x + off, box.minY + box.getYsize() * 0.55, box.getCenter().z);
					PlasmaWounds.burn(level, mob, at, new Vec3(0, 0, 1), false);
					System.out.println("[plasma mesh test] grazed the scarecrow " + off + " right of its middle at " + at);
				}
			});
		}
		context.waitTicks(5);
		for (int k = 0; k < offsets.length; k++) {
			int gx = x + 5 + 4 * k, gz = z - 4;
			String name = "jugcraft_plasma_mesh_graze_" + Math.round(offsets[k] * 100);
			// from its front right, looking at the right side and the front where the bolt went in
			place(context, singleplayer, gx + 3, y, gz - 2, 56, 10);
			context.takeScreenshot(name + "_still_front");
			// straight at its right side
			place(context, singleplayer, gx + 3, y, gz, 90, 10);
			context.takeScreenshot(name + "_still_side");
			// from behind on the right, where the rest of the bolt went out
			place(context, singleplayer, gx + 3, y, gz + 3, 135, 10);
			context.takeScreenshot(name + "_still_back");
		}
		// its AI back on: it comes for the camera and strains at its pen, turning and bobbing
		for (int id : ids) {
			server.runOnServer(minecraft -> {
				if (minecraft.overworld().getEntity(id) instanceof Mob m) {
					m.setNoAi(false);
				}
			});
		}
		int gx = x + 5 + 4, gz = z - 4;
		place(context, singleplayer, gx + 3, y, gz - 2, 56, 10);
		for (int i = 0; i < 6; i++) {
			context.takeScreenshot("jugcraft_plasma_mesh_graze_moving_" + i);
			context.waitTicks(4);
		}
	}

	/** Stands the camera at (x, y, z) looking along yaw and pitch, and waits for the world to draw. */
	private static void place(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int z, int yaw, int pitch) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("setblock %d %d %d minecraft:barrier".formatted(x, y - 1, z));
		server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f %d %d", x + 0.5, y, z + 0.5, yaw, pitch));
		context.waitTicks(10);
		singleplayer.getConnection().waitForChunksRender();
	}
}
