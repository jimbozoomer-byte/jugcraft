package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.tower.crew.PlasmaWounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Client game test for plasma wounds on mobs at strange angles (Justin, 3 December 2026: "test it on multiple mobs, try the
 * scarecrow while its mid jump, the warden while its leaning over screaming, stuff like that when mobs are at weird
 * angles"). Each mob is set up twice: one shot in the middle of its pose and watched as it comes out of it ("during"),
 * one shot standing and watched as it goes into it ("before"). The shots: three level lines from the east through its
 * middle at three heights (so the leaning model is hit wherever it leans) and one graze along its right side. Pictured
 * through the pose, from its front right, and once more after the wounds have cooled.
 *
 * <p>The poses: the Fable Scarecrow (GeckoLib: client/PlasmaWoundsMesh) thrown up into its jump and swinging; the warden
 * roaring and sniffing; a horse rearing; an iron golem and a ravager striking (model parts: client/PlasmaWoundsClient).
 */
public class PlasmaWoundsPosesClientGameTests implements FabricClientGameTest {
	/** A mob to test: how to make it, where, how far the camera stands, and how to put it into its pose. */
	record Subject(String name, java.util.function.Function<ServerLevel, Entity> make, int dist, Consumer<Entity> pose, Consumer<Entity> unpose) {
	}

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
			server.runCommand("difficulty easy");                 // (peaceful would take the warden and the ravager away)
			server.runCommand("gamerule minecraft:send_command_feedback false");
			server.runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x - 40, y - 2, z - 6, x + 40, y - 1, z + 30));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 40, y, z - 6, x + 40, y + 12, z + 30));
			context.getInput().pressKey(options -> options.keyToggleGui);

			List<Subject> subjects = List.of(
					new Subject("scarecrow_jump", level -> scarecrow(level), 3,
							e -> e.setDeltaMovement(0, 0.62, 0), e -> { }),
					new Subject("scarecrow_swing", level -> scarecrow(level), 3,
							e -> ((LivingEntity) e).swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true), e -> { }),
					new Subject("warden_roar", level -> vanilla(level, "warden"), 4,
							e -> e.setPose(Pose.ROARING), e -> e.setPose(Pose.STANDING)),
					new Subject("warden_sniff", level -> vanilla(level, "warden"), 4,
							e -> e.setPose(Pose.SNIFFING), e -> e.setPose(Pose.STANDING)),
					new Subject("horse_rear", level -> vanilla(level, "horse"), 3,
							e -> ((AbstractHorse) e).setStanding(30), e -> ((AbstractHorse) e).clearStanding()),
					new Subject("iron_golem_strike", level -> vanilla(level, "iron_golem"), 3,
							e -> e.level().broadcastEntityEvent(e, (byte) 4), e -> { }),
					new Subject("ravager_strike", level -> vanilla(level, "ravager"), 4,
							e -> e.level().broadcastEntityEvent(e, (byte) 4), e -> { }));

			// two of each in a row, 9 blocks apart: "during" at z + 6, "before" at z + 20
			List<int[]> spots = new ArrayList<>();
			for (int k = 0; k < subjects.size(); k++) {
				spots.add(new int[] {x - 30 + 9 * k, z + 6});
			}
			int[] during = new int[subjects.size()], before = new int[subjects.size()];
			for (int k = 0; k < subjects.size(); k++) {
				Subject s = subjects.get(k);
				int sx = spots.get(k)[0];
				during[k] = spawn(server, s, sx, y, z + 6);
				before[k] = spawn(server, s, sx, y, z + 20);
			}
			context.waitTicks(40);

			for (int k = 0; k < subjects.size(); k++) {
				Subject s = subjects.get(k);
				int sx = spots.get(k)[0];
				// "during": into the pose, shot in the middle of it, pictured as it comes out of it
				pose(server, during[k], s.pose());
				context.waitTicks(s.name().startsWith("scarecrow_jump") ? 4 : 8);
				shoot(server, during[k]);
				place(context, singleplayer, sx + s.dist(), y, z + 6 - s.dist(), 45, pitch(s));
				for (int i = 0; i < 6; i++) {
					context.takeScreenshot("jugcraft_pose_" + s.name() + "_during_" + i);
					context.waitTicks(4);
				}
				pose(server, during[k], s.unpose());
				context.waitTicks(10);
				context.takeScreenshot("jugcraft_pose_" + s.name() + "_during_after");

				// "before": shot standing, pictured going into the pose
				shoot(server, before[k]);
				place(context, singleplayer, sx + s.dist(), y, z + 20 - s.dist(), 45, pitch(s));
				context.takeScreenshot("jugcraft_pose_" + s.name() + "_before_standing");
				pose(server, before[k], s.pose());
				context.waitTicks(s.name().startsWith("scarecrow_jump") ? 4 : 8);
				for (int i = 0; i < 4; i++) {
					context.takeScreenshot("jugcraft_pose_" + s.name() + "_before_posed_" + i);
					context.waitTicks(4);
				}
				pose(server, before[k], s.unpose());
			}
			// cooled: each "during" one again, its pose held again where it holds
			context.waitTicks(100);
			for (int k = 0; k < subjects.size(); k++) {
				Subject s = subjects.get(k);
				int sx = spots.get(k)[0];
				pose(server, during[k], s.pose());
				place(context, singleplayer, sx + s.dist(), y, z + 6 - s.dist(), 45, pitch(s));
				context.waitTicks(s.name().startsWith("scarecrow_jump") ? 4 : 8);
				context.takeScreenshot("jugcraft_pose_" + s.name() + "_cooled");
				pose(server, during[k], s.unpose());
			}
		}
	}

	/** The camera's pitch: up at the scarecrow in the air, level at the others' middles. */
	private static int pitch(Subject s) {
		return s.name().equals("scarecrow_jump") ? -22 : s.name().startsWith("scarecrow") ? 0 : -4;
	}

	private static Entity scarecrow(ServerLevel level) {
		return Menagerie.TYPES.get("fable_scarecrow").create(level, EntitySpawnReason.COMMAND);
	}

	private static Entity vanilla(ServerLevel level, String id) {
		return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id))
				.create(level, EntitySpawnReason.COMMAND);
	}

	/**
	 * Makes one in place, facing north. Vanilla ones hold still (no AI: their poses are driven from here). The scarecrow
	 * keeps its AI (it has to, to jump) in a pen of barriers one block across and seven high.
	 */
	private static int spawn(TestServerContext server, Subject s, int sx, int y, int sz) {
		boolean scarecrow = s.name().startsWith("scarecrow");
		if (scarecrow) {
			server.runCommand("fill %d %d %d %d %d %d minecraft:barrier hollow".formatted(sx - 1, y, sz - 1, sx + 1, y + 7, sz + 1));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(sx, y, sz, sx, y + 6, sz));
		}
		return server.computeOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			Entity e = s.make().apply(level);
			e.snapTo(sx + 0.5, y, sz + 0.5, 180, 0);
			if (e instanceof Mob m) {
				m.setPersistenceRequired();
				m.setNoAi(!scarecrow);
			}
			if (e instanceof LivingEntity l) {
				l.setYBodyRot(180);
				l.setYHeadRot(180);
			}
			level.addFreshEntity(e);
			return e.getId();
		});
	}

	private static void pose(TestServerContext server, int id, Consumer<Entity> what) {
		server.runOnServer(minecraft -> {
			Entity e = minecraft.overworld().getEntity(id);
			if (e != null) {
				what.accept(e);
			}
		});
	}

	/** Two level lines from the east through its middle (under a half and three quarters up), and a graze along its right side. */
	private static void shoot(TestServerContext server, int id) {
		server.runOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			if (level.getEntity(id) instanceof LivingEntity mob) {
				AABB box = mob.getBoundingBox();
				Vec3 c = box.getCenter();
				for (double up : new double[] {0.45, 0.74}) {
					PlasmaWounds.burn(level, mob, new Vec3(c.x, box.minY + box.getYsize() * up, c.z), new Vec3(-1, 0, 0), false);
				}
				PlasmaWounds.burn(level, mob, new Vec3(c.x + box.getXsize() / 2 * 0.85, box.minY + box.getYsize() * 0.62, c.z), new Vec3(0, 0, 1), false);
				System.out.println(String.format(Locale.ROOT, "[plasma pose test] shot %s (pose %s), box %s", mob.getType().toShortString(), mob.getPose(), box));
			}
		});
	}

	/** Stands the camera at (x, y, z) looking along yaw and pitch, and waits for the world to draw. */
	private static void place(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int z, int yaw, int pitch) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("setblock %d %d %d minecraft:barrier".formatted(x, y - 1, z));
		server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f %d %d", x + 0.5, y, z + 0.5, yaw, pitch));
		context.waitTicks(4);
		singleplayer.getConnection().waitForChunksRender();
	}
}
