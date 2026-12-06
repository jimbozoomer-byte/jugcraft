package io.github.jimbozoomer.jugcraft.test;

import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;

/** Real-client views for review; these are not human playtest evidence. */
public final class AcademyClientGameTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(c -> c.options.renderDistance().set(10));
		try (TestSingleplayerContext world = context.worldBuilder()
				.adjustSettings(c -> {
					c.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
					// An isolated architecture fixture: surrounding terrain generation is tested separately.
					for (var preset : c.getNormalPresetList()) {
						if (preset.preset().is(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT)) c.setWorldType(preset);
					}
					c.setGenerateStructures(false);
				}).create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			// /place checks origin + template size, including x=176 in the next chunk.
			server.runCommand("forceload add 0 0 176 161");
			// Only this disposable test world: explicitly clear the preview volume above the landscape.
			server.runOnServer(s -> {
				// Force-load tickets are asynchronous; finish loading the entire command extent first.
				for (int chunkX = 0; chunkX <= (176 >> 4); chunkX++) {
					for (int chunkZ = 0; chunkZ <= (161 >> 4); chunkZ++) {
						s.overworld().getChunk(chunkX, chunkZ);
					}
				}
				for (int x = 0; x < 176; x++) {
					for (int z = 0; z < 161; z++) {
						for (int y = 224; y < 300; y++) {
							BlockPos pos = new BlockPos(x, y, z);
							if (!s.overworld().getBlockState(pos).isAir()) {
								s.overworld().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
							}
						}
					}
				}
			});
			server.runCommand("place template jugcraft:academy/winterhold 0 224 0");
			server.runOnServer(s -> {
				if (s.overworld().getBlockEntity(new BlockPos(57, 249, 28)) == null) {
					throw new AssertionError("Academy placement did not create the study bench");
				}
			});
			context.getInput().pressKey(options -> options.keyToggleGui);
			context.runOnClient(c -> c.options.fov().set(75));
			view(context, server, 130, 306, 150, 137, 18);
			// Verify received geometry across every wing and the roof, rather than unrelated view-distance corners.
			context.waitFor(c -> c.level != null
					&& c.level.getBlockState(new BlockPos(68, 248, 160)).is(Blocks.POLISHED_ANDESITE)
					&& c.level.getBlockState(new BlockPos(27, 248, 76)).is(BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("red_terracotta")))
					&& c.level.getBlockState(new BlockPos(109, 248, 92)).is(BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("cyan_terracotta")))
					&& !c.level.getBlockState(new BlockPos(68, 248, 33)).isAir()
					&& c.level.getBlockState(new BlockPos(112, 248, 34)).is(Blocks.POLISHED_DIORITE)
					&& c.level.getBlockState(new BlockPos(150, 248, 34)).is(Blocks.DARK_OAK_PLANKS)
					&& c.level.getBlockState(new BlockPos(90, 260, 34)).is(Blocks.STONE_BRICKS)
					&& c.level.getBlockState(new BlockPos(51, 249, 99)).is(Blocks.CARVED_PUMPKIN)
					&& c.level.getBlockState(new BlockPos(68, 311, 33)).is(Blocks.LANTERN)
					&& c.level.getBlockState(new BlockPos(68, 251, 85)).is(io.github.jimbozoomer.jugcraft.academy.JugcraftAcademy.WARD));
			try {
				world.getConnection().waitForChunksRender(false);
			} catch (AssertionError failure) {
				context.runOnClient(c -> io.github.jimbozoomer.jugcraft.Jugcraft.LOGGER.error(
						"Academy render wait: native sections ready={}, effective view distance={}",
						c.levelRenderer.hasRenderedAllSections(), c.options.getEffectiveRenderDistance()));
				context.takeScreenshot("jugcraft_academy_render_timeout");
				throw failure;
			}
			context.takeScreenshot("jugcraft_academy_overview");
			view(context, server, 68, 251, 151, 180, -5);
			context.takeScreenshot("jugcraft_academy_bridge");
			server.runCommand("time set midnight");
			view(context, server, 68, 251, 151, 180, -5);
			context.takeScreenshot("jugcraft_academy_bridge_night");
			view(context, server, 68, 254, 108, 180, 5);
			context.takeScreenshot("jugcraft_academy_court_night");
			server.runCommand("time set noon");
			view(context, server, 68, 251, 136, 180, -5);
			context.takeScreenshot("jugcraft_academy_gatehouse");
			view(context, server, 68, 254, 108, 180, 5);
			context.takeScreenshot("jugcraft_academy_cloister");
			view(context, server, 95, 260, 61, 108, 0);
			context.takeScreenshot("jugcraft_academy_hall_court_portal");
			view(context, server, 68, 265, 82, 180, -19);
			context.takeScreenshot("jugcraft_academy_hall_tower_front");
			view(context, server, 68, 267, 102, 180, 25);
			context.takeScreenshot("jugcraft_academy_autumn_gardens");
			view(context, server, 80, 252, 99, 210, 3);
			context.takeScreenshot("jugcraft_academy_autumn_garden_eye_level");
			view(context, server, 68, 252, 45, 180, 0);
			context.takeScreenshot("jugcraft_academy_hall");
			view(context, server, 68, 251, 39, 180, -5);
			context.takeScreenshot("jugcraft_academy_hall_ceiling_dais");
			view(context, server, 68, 252, 36, 180, -53);
			context.takeScreenshot("jugcraft_academy_hall_vault_upward");
			view(context, server, 61, 252, 43, 145, -19);
			context.takeScreenshot("jugcraft_academy_hall_vault_oblique");
			view(context, server, 61, 252, 27, 145, -30);
			context.takeScreenshot("jugcraft_academy_hall_rib_close");
			view(context, server, 68, 252, 32, 180, 1);
			context.takeScreenshot("jugcraft_academy_hall_teaching_apse");
			view(context, server, 72, 252, 34, 270, -5);
			context.takeScreenshot("jugcraft_academy_hall_side_archive");
			view(context, server, 68, 264, 41, 180, 10);
			context.takeScreenshot("jugcraft_academy_upper_gallery");
			view(context, server, 68, 264, 33, 180, -8);
			context.takeScreenshot("jugcraft_academy_hall_north_gallery_detail");
			view(context, server, 76, 264, 40, 135, 4);
			context.takeScreenshot("jugcraft_academy_hall_gallery_oblique");
			view(context, server, 59, 251, 36, 180, 20);
			context.takeScreenshot("jugcraft_academy_radiance_instructor");
			server.runOnServer(s -> {
				var home = new BlockPos(59, 249, 31);
				var instructors = s.overworld().getEntitiesOfClass(io.github.jimbozoomer.jugcraft.town.Townsfolk.class,
						new net.minecraft.world.phys.AABB(home).inflate(8), t -> t.role().equals("academy_radiance"));
				if (instructors.size() != 1) throw new AssertionError("Expected one persistent Radiance instructor");
				if (s.overworld().isRaining() || s.overworld().isThundering()) throw new AssertionError("Academy altered global clear weather");
			});
			view(context, server, 112, 252, 44, 180, 5);
			context.takeScreenshot("jugcraft_academy_library");
			view(context, server, 112, 252, 39, 180, -25);
			context.takeScreenshot("jugcraft_academy_library_vault");
			view(context, server, 112, 252, 38, 135, -3);
			context.takeScreenshot("jugcraft_academy_library_research_bay");
			view(context, server, 105, 260, 35, 270, 5);
			context.takeScreenshot("jugcraft_academy_library_upper_gallery");
			view(context, server, 157, 252, 41, 180, 3);
			context.takeScreenshot("jugcraft_academy_grand_reading");
			view(context, server, 153, 262, 42, 180, 5);
			context.takeScreenshot("jugcraft_academy_upper_archive");
			view(context, server, 90, 251, 36, 180, 5);
			context.takeScreenshot("jugcraft_academy_scholarly_wing");
			view(context, server, 68, 278, 42, 180, 10);
			context.takeScreenshot("jugcraft_academy_archmage");
			view(context, server, 66, 278, 37, 180, -12);
			context.takeScreenshot("jugcraft_academy_archmage_study_detail");
			view(context, server, 69, 278, 39, 270, -10);
			context.takeScreenshot("jugcraft_academy_archmage_conservatory");
			view(context, server, 43, 277, 39, 180, 5);
			context.takeScreenshot("jugcraft_academy_archmage_annex");
			view(context, server, 46, 278, 40, 145, 2);
			context.takeScreenshot("jugcraft_academy_archmage_bedroom_detail");
			view(context, server, 43, 244, 38, 180, 10);
			context.takeScreenshot("jugcraft_academy_midden_forge");
			view(context, server, 71, 244, 69, 155, 5);
			context.takeScreenshot("jugcraft_academy_echo_chamber");
			view(context,server,29.8,249.2,76.4,26,9);
			context.takeScreenshot("college_supper_room");
			view(context,server,32.6,249,75.7,156,9);
			context.takeScreenshot("college_writing_room");
			view(context,server,22.5,259,81,180,37);
			context.takeScreenshot("college_stair_landing");
			view(context,server,25.5,258,74.8,180,17);
			context.takeScreenshot("college_bedroom");
			view(context,server,27,267,76.8,169,9);
			context.takeScreenshot("college_reading_loft");
			view(context,server,109,267,92.8,169,9);
			context.takeScreenshot("college_herb_loft");
			view(context,server,105,249,94.3,90,13);
			context.takeScreenshot("college_botany");
			view(context,server,110,249.5,93.1,0,20);
			context.takeScreenshot("college_balance");
			view(context,server,111,269,88,-35,34);
			context.takeScreenshot("college_loft_rail");
			view(context,server,27.5,268,78,180,0);
			context.takeScreenshot("college_gable");
			view(context,server,27.5,258,76.7,0,2);
			context.takeScreenshot("college_landing_study");
			view(context,server,122,282,108,144,27);
			context.takeScreenshot("college_glasshouse");
			view(context,server,68,250.6,34,180,11);
			context.takeScreenshot("archive_lesson");
			view(context,server,113.6,249.6,35,270,16);
			context.takeScreenshot("archive_instruments");
			view(context,server,110,249.5,32,90,18);
			context.takeScreenshot("archive_bindery");
			view(context,server,153.5,261.5,28,180,19);
			context.takeScreenshot("archive_maps");
			view(context,server,68.5,275.7,34.3,180,19);
			context.takeScreenshot("archive_study");
			view(context,server,74,275.6,35,270,16);
			context.takeScreenshot("archive_conservatory");
			view(context,server,46,277,34.5,0,16);
			context.takeScreenshot("archive_tea");
			view(context,server,30.9,249.1,75.8,0,22);
			context.takeScreenshot("service_stairs");
			view(context,server,32.7,242.7,74.7,82,18);
			context.takeScreenshot("service_kitchen");
			view(context,server,25.5,242,76.6,95,4);
			context.takeScreenshot("service_ovens");
			view(context,server,26.8,242,77.4,176,24);
			context.takeScreenshot("service_pastry");
			view(context,server,27.5,242,70.7,180,16);
			context.takeScreenshot("service_pantry");
			view(context,server,113.4,243.2,89.6,55,22);
			context.takeScreenshot("service_baths");
			view(context,server,110.5,242.6,94.4,132,18);
			context.takeScreenshot("service_pool");
			view(context,server,108.5,242,98,0,14);
			context.takeScreenshot("service_vanity");
			view(context,server,109.5,242,86.7,180,12);
			context.takeScreenshot("service_linens");
			view(context,server,102.9,249.55,30.5,90,39);
			context.takeScreenshot("secret_courier");
			view(context,server,112.5,249.45,44.05,0,-6);
			context.takeScreenshot("secret_seals");
			for (int x:new int[]{113,111,112}) touch(context,server,new BlockPos(x,251,45));
			context.takeScreenshot("secret_passage");
			view(context,server,112.5,249,46.5,-90,39);
			context.takeScreenshot("secret_descent");
			view(context,server,112.5,242.4,43.7,180,4);
			context.takeScreenshot("secret_stacks");
			view(context,server,112.5,242.65,37.25,180,28);
			context.takeScreenshot("secret_fingers");
			view(context,server,43.5,241.8,34.9,0,-4);
			context.takeScreenshot("secret_hand");
			for (int x:new int[]{41,42,44,43,45}) touch(context,server,new BlockPos(x,243,39));
			context.takeScreenshot("secret_awake");
			view(context,server,21.5,242.09,83.76,180,11);
			context.takeScreenshot("echo_sewn_door");
			view(context,server,21.42,242.25,80.24,126,22);
			context.takeScreenshot("echo_nook");
			view(context,server,105.45,258.43,95.21,0,16);
			context.takeScreenshot("echo_lost");
			view(context,server,93.47,241.46,30.35,0,6);
			context.takeScreenshot("echo_glassworks");
			view(context,server,93.54,241.56,33.58,0,29);
			context.takeScreenshot("echo_notes");
			view(context,server,68.54,241.54,65.8,0,8);
			context.takeScreenshot("echo_bells");
			view(context,server,65.5,241.64,66.81,0,34);
			context.takeScreenshot("echo_cylinder");
			touch(context,server,new BlockPos(65,242,68));
			for(int x:new int[]{70,68,67,69,68}) touch(context,server,new BlockPos(x,242,70));
			view(context,server,68.95,241.35,68.12,0,11);
			context.takeScreenshot("echo_answer");
			server.runOnServer(s -> {
				int bits=io.github.jimbozoomer.jugcraft.academy.AcademySecrets.discoveries(s.getPlayerList().getPlayers().getFirst());
				if ((bits&7)!=7) throw new AssertionError("Missing campus phrase "+bits);
			});
			view(context,server,9.5,251.2,83.5,-136,19);
			context.takeScreenshot("rails_west");
			view(context,server,53.66,256.6,33.63,180,27);
			context.takeScreenshot("rails_spiral");
			view(context,server,149.45,261.44,35.5,141,18);
			context.takeScreenshot("rails_gallery");
			view(context,server,109.45,259.32,27.48,123,19);
			context.takeScreenshot("rails_library");
			view(context,server,71.7,275.12,36.51,-90,18);
			context.takeScreenshot("night_garden_day");
			BlockPos sight=new BlockPos(74,275,36), centre=new BlockPos(68,276,46);
			for(int i=0;i<3;i++) touch(context,server,sight);
			touch(context,server,sight,true);
			view(context,server,68.5,275.45,41.55,0,0);
			context.takeScreenshot("night_study_day");
			server.runCommand("time set midnight");
			context.waitTicks(115);
			for(int i=0;i<3;i++) for(int j=0;j<=i;j++) touch(context,server,centre.east(i-1));
			touch(context,server,centre,true);
			context.takeScreenshot("night_crossing");
			server.runOnServer(s -> {
				var p=s.getPlayerList().getPlayers().getFirst();
				if((io.github.jimbozoomer.jugcraft.academy.AcademySecrets.discoveries(p)&384)!=384)
					throw new AssertionError("Both sky stories should be in the journal");
				if(!s.overworld().getBlockState(centre.south().above(2)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT))
					throw new AssertionError("The Hare should be lit after midnight");
			});
			view(context,server,71.7,275.12,36.51,-90,18);
			context.takeScreenshot("night_garden_glow");
			server.runCommand("time set noon");
			for(int z:new int[]{152,140,130}) {
				view(context,server,67.37,249.12,z+.5,90,19);
				touch(context,server,new BlockPos(64,249,z));
				if(z==140) context.takeScreenshot("wind_mark");
			}
			view(context,server,63.8,249.22,31.3,90,24);
			touch(context,server,new BlockPos(61,250,31));
			context.takeScreenshot("wind_lecture");
			view(context,server,68.5,241.16,57.12,0,0);
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,
					new net.minecraft.world.item.ItemStack(io.github.jimbozoomer.jugcraft.concordance.JugcraftConcordance.RESEARCH_NOTES_ITEM)));
			touch(context,server,new BlockPos(68,242,62));
			context.takeScreenshot("wind_sanctuary");
			server.runOnServer(s -> {
				var p=s.getPlayerList().getPlayers().getFirst();
				p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);
				if ((io.github.jimbozoomer.jugcraft.academy.AcademySecrets.discoveries(p)&12288)!=12288)
					throw new AssertionError("Missing wind lecture or sanctuary discovery");
			});
			view(context,server,42.5,241.2,35.6,180,5);
			server.runOnServer(s -> {
				var p=s.getPlayerList().getPlayers().getFirst();
				p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
				p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD));
			});
			touch(context,server,new BlockPos(42,242,31));
			server.runOnServer(s -> {
				var p=s.getPlayerList().getPlayers().getFirst();
				for(var hand:net.minecraft.world.InteractionHand.values()) p.setItemInHand(hand,net.minecraft.world.item.ItemStack.EMPTY);
			});
			context.waitTicks(5);
			context.takeScreenshot("midden_hearth");
			view(context,server,56.3,241.1,34.2,177,13);
			touch(context,server,new BlockPos(56,242,31));
			context.takeScreenshot("midden_survey");
			view(context,server,89.1,241.1,38.4,90,18);
			touch(context,server,new BlockPos(86,241,38));
			context.waitTicks(6);
			context.takeScreenshot("midden_door");
			view(context,server,83.6,241.3,42.7,163,14);
			context.takeScreenshot("midden_bunks");
			view(context,server,82.1,241.1,43.3,90,10);
			touch(context,server,new BlockPos(79,241,43));
			server.runOnServer(s -> {
				var p=s.getPlayerList().getPlayers().getFirst();
				if ((io.github.jimbozoomer.jugcraft.academy.AcademySecrets.discoveries(p)&114688)!=114688)
					throw new AssertionError("Glass hearth and survey passage need all three entries");
			});
			practicals(context,server);
			// Finish with portraits in the actual rooms. Only pose the staff after
			// the unscripted campus walkthrough has finished.
			for (var f:io.github.jimbozoomer.jugcraft.academy.AcademyFaculty.ALL) {
				var stop=server.computeOnServer(s -> {
					var ward=new BlockPos(68,251,85);
					var pos=f.route(ward,s.overworld().getBlockState(ward)).getFirst();
					var staff=s.overworld().getEntitiesOfClass(io.github.jimbozoomer.jugcraft.town.Townsfolk.class,
							new net.minecraft.world.phys.AABB(pos).inflate(14), t -> t.role().equals(f.role));
					if (staff.size()!=1) throw new AssertionError("Missing or duplicate "+f.name);
					var t=staff.getFirst();
					float yaw=f==io.github.jimbozoomer.jugcraft.academy.AcademyFaculty.KITCHEN ? 180 : 0;
					t.setNoAi(true);
					t.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,yaw,0);
					t.setYHeadRot(yaw);
					t.setYBodyRot(yaw);
					return pos;
				});
				boolean north=f==io.github.jimbozoomer.jugcraft.academy.AcademyFaculty.KITCHEN;
				view(context,server,stop.getX()+.5,stop.getY()+.15,stop.getZ()+.5+(north?-2.65:2.65),north?0:180,14);
				context.takeScreenshot("faculty_"+f.role);
			}
			server.runCommand("forceload remove 0 0 176 161");
			context.getInput().pressKey(options -> options.keyToggleGui);
		}
	}

	private static void touch(ClientGameTestContext context,TestServerContext server,BlockPos pos) {
		touch(context,server,pos,false);
	}

	private static void touch(ClientGameTestContext context,TestServerContext server,BlockPos pos,boolean sneak) {
		server.runOnServer(s -> {
			var level=s.overworld();
			var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
					net.minecraft.core.Direction.NORTH,pos,false);
			var p=s.getPlayerList().getPlayers().getFirst();
			p.setShiftKeyDown(sneak);
			try { level.getBlockState(pos).useWithoutItem(level,p,hit); }
			finally { p.setShiftKeyDown(false); }
		});
		context.waitTicks(7);
	}

	private static void practicals(ClientGameTestContext c,TestServerContext server) {
		// Exercise the actual stations from their aisles, including the crop and open sky.
		for (String row:new String[]{
				"ember 62 242 24 0 5 coal", "rime 74 242 24 0 5 packed_ice",
				"strata 62 242 42 0 -5 air","hollow 74 242 42 0 -5 water_bucket",
				"radiance 53 264 37 3 0 torch","tempest 40 258 86 3 0 air",
				"verdance 96 258 86 -3 0 air","echo 83 264 37 -3 0 air"}) {
			var fields=row.split(" ");
			var pos=new BlockPos(Integer.parseInt(fields[1]),Integer.parseInt(fields[2]),Integer.parseInt(fields[3]));
			int dx=Integer.parseInt(fields[4]),dz=Integer.parseInt(fields[5]);
			float yaw=dx>0?90:dx<0?-90:dz>0?180:0;
			view(c,server,pos.getX()+.5+dx,pos.getY()+.23,pos.getZ()+.5+dz,yaw,dz==0?16:11);
			server.runCommand("item replace entity @p weapon.offhand with minecraft:"+fields[6]);
			touch(c,server,pos);
			if (fields[0].equals("hollow")) touch(c,server,pos);
			c.waitTicks(4);
			c.takeScreenshot("practical_"+fields[0]);
			if (fields[0].equals("echo")) {
				for (int offset:new int[]{-1,-2,1,-1}) touch(c,server,pos.south(offset));
			}
		}
		server.runOnServer(s -> {
			int marks=io.github.jimbozoomer.jugcraft.academy.AcademyPracticals.marks(s.getPlayerList().getPlayers().getFirst());
			if (marks!=255) throw new AssertionError("Missing practicals, marks="+marks);
		});
	}

	private static void view(ClientGameTestContext context, TestServerContext server,
			double x, double y, double z, float yaw, float pitch) {
		server.runOnServer(s -> {
			var player = s.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
		});
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.runOnClient(c -> {
			c.player.getAbilities().flying = true;
			c.player.onUpdateAbilities();
		});
		context.waitTicks(20);
	}
}
