package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.BenchStatus;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceProgress;
import io.github.jimbozoomer.jugcraft.concordance.CrucibleBlockEntity;
import io.github.jimbozoomer.jugcraft.concordance.JugcraftConcordance;
import io.github.jimbozoomer.jugcraft.concordance.KindledLanternItem;
import io.github.jimbozoomer.jugcraft.concordance.LampwrightBenchBlockEntity;
import io.github.jimbozoomer.jugcraft.concordance.rules.ResearchState;
import io.github.jimbozoomer.jugcraft.concordance.starbound.ConclaveLecternBlockEntity;
import io.github.jimbozoomer.jugcraft.concordance.starbound.Starbound;
import java.io.IOException;
import io.github.jimbozoomer.jugcraft.academy.AcademyFaculty;
import io.github.jimbozoomer.jugcraft.academy.AcademySecrets;
import io.github.jimbozoomer.jugcraft.academy.AcademyPracticals;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import io.github.jimbozoomer.jugcraft.academy.JugcraftAcademy;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import io.github.jimbozoomer.jugcraft.town.TownRoutine;
import net.minecraft.world.InteractionHand;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Checks the authored template against the running 26.3 registries and existing magic. */
public class AcademyGameTests {

	@GameTest(structure = "jugcraft:academy/winterhold", maxTicks = 80)
	public void academyInstructorAndMemoryPersist(GameTestHelper helper) {
		var ward = helper.getBlockEntity(new BlockPos(68, 27, 85), io.github.jimbozoomer.jugcraft.academy.AcademyWardBlockEntity.class);
		var player = helper.makeMockServerPlayerInLevel();
		var other = helper.makeMockServerPlayerInLevel();
		for (int rune : new int[]{0, 2, 1, 3}) {
			var at = ward.runePosition(rune);
			player.setPos(at.getX()+1.5, at.getY(), at.getZ()+0.5);
			io.github.jimbozoomer.jugcraft.concordance.RateGate.forget(player.getUUID());
			ward.press(player, rune, at);
		}
		helper.assertTrue(player.getAttachedOrElse(io.github.jimbozoomer.jugcraft.academy.JugcraftAcademy.COURTYARD_LORE, false), "Sequence grants personal lore");
		helper.assertTrue(!other.getAttachedOrElse(io.github.jimbozoomer.jugcraft.academy.JugcraftAcademy.COURTYARD_LORE, false), "Another player gets no completion");
		var before = ConcordanceProgress.knowledge(player);
		io.github.jimbozoomer.jugcraft.academy.JugcraftAcademy.consult(player);
		helper.assertTrue(ConcordanceProgress.knowledge(player).equals(before), "Consultation cannot grant research");
		helper.succeedWhen(() -> {
			var home = ward.instructorHome();
			var teachers = helper.getLevel().getEntitiesOfClass(io.github.jimbozoomer.jugcraft.town.Townsfolk.class,
					new net.minecraft.world.phys.AABB(home).inflate(8), t -> t.role().equals("academy_radiance"));
			helper.assertTrue(teachers.size() == 1, "Exactly one Radiance instructor appears");
			helper.assertTrue(teachers.getFirst().home().equals(home) && teachers.getFirst().skin().equals("academy_radiance"), "Instructor has persistent home and skin");
			var saved = ward.saveWithoutMetadata(helper.getLevel().registryAccess());
			helper.assertTrue(saved.getBooleanOr("instructor_spawned", false), "Spawn marker is saved");
			helper.assertTrue(saved.getIntOr("faculty_spawned",0)==AcademyFaculty.MASK,"All six occupied desks persist");
			ward.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
			ward.tick(helper.getLevel());
			for (var f:AcademyFaculty.ALL) {
				var stops=f.route(ward.getBlockPos(),ward.getBlockState());
				var staff=helper.getLevel().getEntitiesOfClass(Townsfolk.class,
						new net.minecraft.world.phys.AABB(stops.getFirst()).inflate(12),t -> t.role().equals(f.role));
				helper.assertTrue(staff.size()==1 && staff.getFirst().skin().equals(f.role),"One dressed "+f.name);
				var teacher=staff.getFirst();
				var serialized=net.minecraft.world.level.storage.TagValueOutput.createWithContext(
						net.minecraft.util.ProblemReporter.DISCARDING,helper.getLevel().registryAccess());
				teacher.saveWithoutId(serialized);
				var restored=new Townsfolk(io.github.jimbozoomer.jugcraft.town.JugcraftTown.TOWNSFOLK,helper.getLevel());
				restored.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
						helper.getLevel().registryAccess(),serialized.buildResult()));
				int i=0;
				for (var period:TownRoutine.Period.values()) {
					var stop=stops.get(i++);
					helper.assertTrue(restored.facultyStop(period).equals(stop),"Route survives save for "+f.name);
					helper.assertTrue(teacher.facultyStop(period).equals(stop) && AcademyFaculty.safe(helper.getLevel(),stop),
							"Safe scheduled stop for "+f.name+" "+period);
					if (!teacher.blockPosition().equals(stop)) {
						var path=teacher.getNavigation().createPath(stop,0);
						helper.assertTrue(path!=null && path.canReach(),"Reachable "+period+" for "+f.name);
					}
				}
				player.setPos(teacher.getX(),teacher.getY(),teacher.getZ()+1);
				player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
				player.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
				io.github.jimbozoomer.jugcraft.concordance.RateGate.forget(player.getUUID());
				teacher.talkTo(player,InteractionHand.MAIN_HAND);
				helper.assertTrue((player.getAttachedOrElse(JugcraftAcademy.LESSONS,0)&f.bit)==0,"Empty hand gives a clue");
				player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(f.sample,1));
				for (int repeat=0;repeat<2;repeat++) {
					io.github.jimbozoomer.jugcraft.concordance.RateGate.forget(player.getUUID());
					teacher.talkTo(player,InteractionHand.MAIN_HAND);
				}
				helper.assertTrue(player.getOffhandItem().is(f.sample) && player.getOffhandItem().getCount()==1,"Sample preserved");
			}
			var tutor=AcademyFaculty.TEMPEST;
			var stop=tutor.route(ward.getBlockPos(),ward.getBlockState()).getFirst();
			var staff=helper.getLevel().getEntitiesOfClass(Townsfolk.class,new net.minecraft.world.phys.AABB(stop).inflate(14),
					t -> t.role().equals(tutor.role)).getFirst();
			player.setPos(staff.position());
			player.setShiftKeyDown(true);
			io.github.jimbozoomer.jugcraft.concordance.RateGate.forget(player.getUUID());
			tutor.consult(player,staff);
			player.setShiftKeyDown(false);
			var desk=helper.absolutePos(new BlockPos(105,34,98));
			player.setPos(Vec3.atCenterOf(desk.north()));
			touch(helper,player,desk);
			helper.assertTrue((AcademySecrets.discoveries(player)&48)==48 && AcademySecrets.discoveries(other)==0,"Orren's clue changes the abandoned desk for this player");
			helper.assertTrue(player.getAttachedOrElse(JugcraftAcademy.LESSONS,0)==AcademyFaculty.MASK,"All lessons recorded");
			helper.assertTrue(other.getAttachedOrElse(JugcraftAcademy.LESSONS,0)==0,"Lesson credit is personal");
			helper.assertTrue(ConcordanceProgress.knowledge(player).equals(before),"Lessons cannot grant research");
			helper.assertTrue(helper.getLevel().getEntitiesOfClass(io.github.jimbozoomer.jugcraft.town.Townsfolk.class,
					new net.minecraft.world.phys.AABB(home).inflate(8), t -> t.role().equals("academy_radiance")).size() == 1, "Reload does not duplicate the guide");
		});
	}

	@GameTest
	public void academyFootprintFollowsTemplateTransforms(GameTestHelper helper) {
		var original = io.github.jimbozoomer.jugcraft.academy.JugcraftAcademy.WARD.defaultBlockState();
		for (var mirror : net.minecraft.world.level.block.Mirror.values()) {
			for (var rotation : net.minecraft.world.level.block.Rotation.values()) {
				var transformed = original.mirror(mirror).rotate(rotation);
				var offset = io.github.jimbozoomer.jugcraft.academy.AcademyWardBlock.offset(BlockPos.ZERO, transformed, -9, -2, -54);
				var expected = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new BlockPos(-9,-2,-54), mirror, rotation, BlockPos.ZERO);
				helper.assertTrue(offset.equals(expected), "Teacher follows every rotation and mirror");
				for (var f:AcademyFaculty.ALL) {
					var base=new java.util.ArrayList<>(f.route(BlockPos.ZERO,original));
					base.add(f.desk(BlockPos.ZERO,original));
					var rotated=new java.util.ArrayList<>(f.route(BlockPos.ZERO,transformed));
					rotated.add(f.desk(BlockPos.ZERO,transformed));
					for (int i=0;i<base.size();i++)
						helper.assertTrue(rotated.get(i).equals(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(
								base.get(i),mirror,rotation,BlockPos.ZERO)),"Transformed desk and route for "+f.name);
				}
				int facing = switch (transformed.getValue(io.github.jimbozoomer.jugcraft.academy.AcademyWardBlock.FACING)) {
					case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0;
				};
				var site = new io.github.jimbozoomer.jugcraft.academy.AcademySite(BlockPos.ZERO, facing, transformed.getValue(io.github.jimbozoomer.jugcraft.academy.AcademyWardBlock.REFLECTED));
				helper.assertTrue(site.influence(offset.getX()+0.5, offset.getY(), offset.getZ()+0.5) == 1, "Climate follows transformed hall");
			}
		}
		helper.succeed();
	}

	private static void touch(GameTestHelper h,ServerPlayer reader,BlockPos pos) {
		io.github.jimbozoomer.jugcraft.concordance.RateGate.forget(reader.getUUID());
		h.getLevel().getBlockState(pos).useWithoutItem(h.getLevel(),reader,
				new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
	}

	private static net.minecraft.world.level.block.state.BlockState piece(String key) {
		return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("college_"+key)).defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
	}

	@GameTest(maxTicks=160)
	public void practicalsRespectSamplesOrientationAndSeparateStudents(GameTestHelper h) {
		var l=h.getLevel();
		var p=h.makeMockServerPlayerInLevel();
		var other=h.makeMockServerPlayerInLevel();
		var pos=h.absolutePos(new BlockPos(4,2,4));
		p.setPos(Vec3.atCenterOf(pos.east(2)));
		other.setPos(Vec3.atCenterOf(pos.east(2)));
		var f=BlockStateProperties.HORIZONTAL_FACING;
		l.setBlockAndUpdate(pos,piece("lab_radiance"));
		p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.STICK));
		touch(h,p,pos);
		h.assertTrue(AcademyPracticals.marks(p)==0,"A stick gives no light");
		p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.TORCH));
		touch(h,p,pos);
		h.assertTrue(AcademyPracticals.marks(p)==1 && p.getOffhandItem().is(Items.TORCH),"Measured light, sample retained");
		l.setBlockAndUpdate(pos,piece("lab_ember"));
		p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.COAL));
		touch(h,p,pos);
		h.assertTrue(AcademyPracticals.marks(p)==3 && p.getOffhandItem().is(Items.COAL),"Actual fuel time");
		l.setBlockAndUpdate(pos,piece("lab_strata").setValue(f,Direction.EAST));
		l.setBlockAndUpdate(pos.south(),piece("arch_left").setValue(f,Direction.EAST));
		l.setBlockAndUpdate(pos.north(),piece("arch_right"));
		touch(h,p,pos);
		h.assertTrue(AcademyPracticals.marks(p)==3,"Rotated springer rejected");
		l.setBlockAndUpdate(pos.north(),piece("arch_right").setValue(f,Direction.EAST));
		touch(h,p,pos);
		h.assertTrue(AcademyPracticals.marks(p)==11,"East-facing arch accepted");
		l.setBlockAndUpdate(pos,piece("lab_echo"));
		l.setBlockAndUpdate(pos.south(),piece("note_mid"));
		l.setBlockAndUpdate(pos.north(),piece("note_low"));
		l.setBlockAndUpdate(pos.west(),piece("note_high"));
		touch(h,p,pos);
		touch(h,other,pos);
		touch(h,p,pos.south());
		touch(h,other,pos.north());
		touch(h,p,pos.north());
		touch(h,p,pos.west());
		touch(h,p,pos.south());
		h.assertTrue(AcademyPracticals.marks(p)==75 && AcademyPracticals.marks(other)==0,"Separate phrases and credit");
		h.runAfterDelay(41,()->{
			h.assertTrue(!l.getBlockState(pos).getValue(BlockStateProperties.LIT),"Last note ends the display");
			h.succeed();
		});
	}

	@GameTest(maxTicks=150)
	public void glassCastingNeedsBothToolsAndCoolsBetweenOrders(GameTestHelper h) {
		var l=h.getLevel();
		var p=h.makeMockServerPlayerInLevel();
		p.setGameMode(GameType.SURVIVAL);
		var pos=h.absolutePos(new BlockPos(4,2,4));
		p.setPos(Vec3.atCenterOf(pos.east(2)));
		var facing=BlockStateProperties.HORIZONTAL_FACING;
		l.setBlockAndUpdate(pos,piece("glass_hearth").setValue(facing,Direction.EAST));
		l.setBlockAndUpdate(pos.south(),piece("foot_bellows").setValue(facing,Direction.EAST));
		l.setBlockAndUpdate(pos.north(),piece("star_mould"));
		var bottles=new ItemStack(Items.GLASS_BOTTLE,3);
		p.setItemInHand(InteractionHand.OFF_HAND,bottles);
		p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GLOWSTONE_DUST,3));
		touch(h,p,pos);
		h.assertTrue(bottles.getCount()==3,"A turned mould cannot take payment");
		l.setBlockAndUpdate(pos.north(),piece("star_mould").setValue(facing,Direction.EAST));
		touch(h,p,pos);
		touch(h,p,pos);
		h.assertTrue(bottles.getCount()==2 && p.getMainHandItem().getCount()==2,"Only one pair spent");
		h.assertTrue(p.getInventory().countItem(piece("bottle_dawn").getBlock().asItem())==1,"One dawn lamp");
		h.assertTrue((AcademySecrets.discoveries(p)&16384)!=0,"Glass story saved");
		h.runAfterDelay(110,() -> {
			h.assertTrue(!l.getBlockState(pos).getValue(BlockStateProperties.LIT),"The hearth cooled");
			p.setItemInHand(InteractionHand.MAIN_HAND,bottles);
			p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.PRISMARINE_CRYSTALS));
			touch(h,p,pos);
			h.assertTrue(p.getInventory().countItem(piece("bottle_tide").getBlock().asItem())==1,"Reversed hands cast tide");
			h.succeed();
		});
	}

	@GameTest
	public void passageKnowsTheReaderAndAlwaysLetsVisitorsOut(GameTestHelper h) {
		var l=h.getLevel();
		var a=h.makeMockServerPlayerInLevel();
		var b=h.makeMockServerPlayerInLevel();
		var pos=h.absolutePos(new BlockPos(4,2,4));
		for(var p:new ServerPlayer[]{a,b}) p.setPos(Vec3.atCenterOf(pos.north(2)));
		l.setBlockAndUpdate(pos.north(),piece("survey_map"));
		l.setBlockAndUpdate(pos,piece("quiet_wall"));
		l.setBlockAndUpdate(pos.above(),piece("quiet_wall"));
		l.setBlockAndUpdate(pos.above(2),piece("sliding_stack"));
		touch(h,a,pos.north());
		touch(h,b,pos);
		h.assertTrue(!l.getBlockState(pos).getValue(BlockStateProperties.OPEN),"Clue belongs to its reader");
		touch(h,a,pos.above());
		for(var at:new BlockPos[]{pos,pos.above()})
			h.assertTrue(l.getBlockState(at).getCollisionShape(l,at).isEmpty(),"Both halves clear");
		h.assertTrue(!l.getBlockState(pos.above(2)).getValue(BlockStateProperties.OPEN),"Adjacent bookcase stays closed");
		h.assertTrue((AcademySecrets.discoveries(a)&65536)!=0,"Personal discovery");
		l.setBlockAndUpdate(pos,piece("quiet_wall"));
		b.setPos(Vec3.atCenterOf(pos.south(2)));
		touch(h,b,pos);
		h.assertTrue(l.getBlockState(pos).getValue(BlockStateProperties.OPEN),"Uninitiated player can leave");
		h.succeed();
	}

	@GameTest(maxTicks=90)
	public void optionalCluesChimesAndQuietReading(GameTestHelper h) {
		var world=h.getLevel();
		var player=h.makeMockServerPlayerInLevel();
		var pos=h.absolutePos(new BlockPos(3,2,3));
		player.setPos(Vec3.atCenterOf(pos.north(2)));
		var before=ConcordanceProgress.knowledge(player);
		world.setBlockAndUpdate(pos,piece("curtain_sky"));
		h.assertTrue(world.getBlockState(pos).getCollisionShape(world,pos).isEmpty(),"Walk through the hanging stars");
		world.setBlockAndUpdate(pos,piece("diary"));
		touch(h,player,pos);
		touch(h,player,pos);
		world.setBlockAndUpdate(pos,piece("vacant"));
		touch(h,player,pos);
		h.assertTrue(AcademySecrets.discoveries(player)==8,"The desk needs a lead and the diary credits only once");
		world.setBlockAndUpdate(pos,piece("notes"));
		touch(h,player,pos);
		h.assertTrue(AcademySecrets.discoveries(player)==72,"The lab itself is never locked");
		world.setBlockAndUpdate(pos,piece("score"));
		touch(h,player,pos);
		var beat=world.getBlockState(pos).getBlock().getStateDefinition().getProperty("beat");
		h.assertTrue(beat!=null && !world.getBlockState(pos).getValue(beat).equals(0),"Cylinder starts");
		int offset=-2;
		for (String s:new String[]{"tide","pine","ember","snow"})
			world.setBlockAndUpdate(pos.south().east(offset++),piece("seal_"+s));
		player.setShiftKeyDown(true);
		touch(h,player,pos.south().east());
		player.setShiftKeyDown(false);
		for (int n:new int[]{-1,-2,0,-1}) touch(h,player,pos.south().east(n));
		h.assertTrue(AcademySecrets.discoveries(player)==72,"Listening alone does not solve the tune");
		for (int n:new int[]{1,-1,-2,0,-1}) touch(h,player,pos.south().east(n));
		h.assertTrue(AcademySecrets.discoveries(player)==76,"The return to Pine completes the five-note answer");
		h.assertTrue(before.equals(ConcordanceProgress.knowledge(player)),"No research shortcut");
		h.runAfterDelay(50,() -> {
			h.assertTrue(world.getBlockState(pos).getValue(beat).equals(0),"Cylinder comes to rest");
			h.succeed();
		});
	}

	@GameTest(maxTicks=130)
	public void bridgeAndAugurKeepResearchAndRecordSeparateDiscoveries(GameTestHelper h) {
		var l=h.getLevel();
		var a=h.makeMockServerPlayerInLevel();
		var b=h.makeMockServerPlayerInLevel();
		var pos=h.absolutePos(new BlockPos(3,3,3));
		for (var p:new ServerPlayer[]{a,b}) p.setPos(Vec3.atCenterOf(pos.north(2)));
		var before=ConcordanceProgress.knowledge(a);
		l.setBlockAndUpdate(pos,piece("wind_folio"));
		for (String mark:new String[]{"breath","feather","bell"}) {
			l.setBlockAndUpdate(pos.east(),piece("wind_"+mark));
			touch(h,a,pos);
			h.assertTrue((AcademySecrets.discoveries(a)&4096)==0,"The lecture needs all three marks");
			touch(h,a,pos.east());
			h.assertTrue(l.getBlockState(pos.east()).getValue(BlockStateProperties.LIT),"Touch reveals a mark even indoors");
		}
		touch(h,a,pos);
		touch(h,b,pos);
		h.assertTrue(AcademySecrets.discoveries(a)==7680 && AcademySecrets.discoveries(b)==0,"Only the field reader gets the lecture");
		l.setBlockAndUpdate(pos,piece("augur_font"));
		touch(h,a,pos);
		h.assertTrue(!l.getBlockState(pos).getValue(BlockStateProperties.LIT),"No clue yet");
		var notes=new ItemStack(io.github.jimbozoomer.jugcraft.concordance.JugcraftConcordance.RESEARCH_NOTES_ITEM);
		var original=notes.copy();
		a.setItemInHand(InteractionHand.OFF_HAND,notes);
		touch(h,a,pos);
		touch(h,b,pos);
		h.assertTrue(l.getBlockState(pos).getValue(BlockStateProperties.LIT),"The font recognizes offhand notes");
		h.assertTrue(AcademySecrets.discoveries(a)==15872 && AcademySecrets.discoveries(b)==0,"Shared light does not grant a discovery");
		h.assertTrue(ItemStack.matches(original,a.getOffhandItem()) && ConcordanceProgress.knowledge(a).equals(before),"Notes and knowledge unchanged");
		h.runAfterDelay(96,() -> {
			h.assertTrue(!l.getBlockState(pos).getValue(BlockStateProperties.LIT),"Font dims");
			h.assertTrue(!l.getBlockState(pos.east()).getValue(BlockStateProperties.LIT),"Indoor gust fades");
			h.succeed();
		});
	}

	@GameTest
	public void nightInstrumentsWorkInRotatedHomes(GameTestHelper h) {
		var l=h.getLevel();
		var a=h.makeMockServerPlayerInLevel();
		var b=h.makeMockServerPlayerInLevel();
		var pos=h.absolutePos(new BlockPos(3,3,3));
		a.setPos(Vec3.atCenterOf(pos.west(2)));
		a.setShiftKeyDown(true);
		l.setBlockAndUpdate(pos,piece("garden_sight"));
		l.setBlockAndUpdate(pos.below(),piece("inlay_hare"));
		touch(h,a,pos);
		h.assertTrue(AcademySecrets.discoveries(a)==0,"Wrong mosaic");
		a.setShiftKeyDown(false);
		touch(h,a,pos);
		touch(h,a,pos);
		a.setShiftKeyDown(true);
		touch(h,a,pos);
		h.assertTrue(AcademySecrets.discoveries(a)==128,"The sight reads the actual tile");
		var dial=piece("sky_plate").setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,net.minecraft.core.Direction.WEST);
		var sign=io.github.jimbozoomer.jugcraft.academy.AcademyNight.SIGN;
		l.setBlockAndUpdate(pos,dial.setValue(sign,2));
		l.setBlockAndUpdate(pos.north(),dial.setValue(sign,3));
		l.setBlockAndUpdate(pos.south(),piece("sky_plate").setValue(sign,1));
		touch(h,a,pos);
		h.assertTrue(AcademySecrets.discoveries(a)==128,"Sideways plate cannot complete the crossing");
		l.setBlockAndUpdate(pos.south(),dial.setValue(sign,1));
		touch(h,a,pos);
		h.assertTrue(AcademySecrets.discoveries(a)==384 && AcademySecrets.discoveries(b)==0,"Only the reader earns the sky story");
		h.succeed();
	}

	@GameTest(maxTicks=640)
	public void twoReadersAndTheRelicHand(GameTestHelper h) {
		var world=h.getLevel();
		var a=h.makeMockServerPlayerInLevel();
		var b=h.makeMockServerPlayerInLevel();
		var key=h.absolutePos(new BlockPos(3,3,3));
		var wing=key.east();
		var bell=key.west();
		var door=key.below();
		for (var p:new ServerPlayer[]{a,b}) p.setPos(Vec3.atCenterOf(door.north(2)));
		world.setBlockAndUpdate(bell,piece("seal_bell"));
		world.setBlockAndUpdate(key,piece("seal_key"));
		world.setBlockAndUpdate(wing,piece("seal_wing"));
		world.setBlockAndUpdate(door,piece("sliding_stack"));
		world.setBlockAndUpdate(door.below(),Blocks.BOOKSHELF.defaultBlockState());
		for (var pos:new BlockPos[]{wing,bell,key}) touch(h,a,pos);
		h.assertTrue(world.getBlockState(door.below()).is(Blocks.BOOKSHELF)
				&& AcademySecrets.discoveries(a)==0,"Never replace a foreign block");
		world.setBlockAndUpdate(door.below(),piece("sliding_stack"));
		touch(h,a,wing);
		touch(h,b,bell);
		touch(h,b,key);
		touch(h,b,door);
		h.assertTrue(!world.getBlockState(door).getCollisionShape(world,door).isEmpty(),"No shared partial solutions or entry from front");
		a.setShiftKeyDown(true);
		touch(h,a,key);
		a.setShiftKeyDown(false);
		touch(h,a,bell);
		touch(h,a,key);
		for (var at:new BlockPos[]{door,door.below()})
			h.assertTrue(world.getBlockState(at).getCollisionShape(world,at).isEmpty(),"Both halves retract");
		h.assertTrue(AcademySecrets.discoveries(a)==1 && AcademySecrets.discoveries(b)==0,"Public door, private memory");
		world.setBlockAndUpdate(door,piece("sliding_stack"));
		world.setBlockAndUpdate(door.below(),piece("sliding_stack"));
		b.setPos(Vec3.atCenterOf(door.south()));
		touch(h,b,door.below());
		h.assertTrue(world.getBlockState(door).getValue(BlockStateProperties.OPEN)
				&& AcademySecrets.discoveries(b)==0,"Exit does not strand visitors or award a solve");
		int i=2;
		for (String s:new String[]{"seed","wave","sun","leaf","moon"})
			world.setBlockAndUpdate(key.east(i--),piece("seal_"+s));
		for (int off:new int[]{2,1,0,-1,-2}) touch(h,a,key.east(off));
		h.assertTrue(AcademySecrets.discoveries(a)==1,"Reject wrong finger order");
		for (int repeat=0;repeat<2;repeat++)
			for (int off:new int[]{2,1,-1,0,-2}) touch(h,a,key.east(off));
		h.assertTrue(AcademySecrets.discoveries(a)==3,"Mirrored hand grants exactly one more entry");
		for (int j=-2;j<=2;j++) h.assertTrue(world.getBlockState(key.east(j)).getValue(BlockStateProperties.LIT),"All five lit");
		var saved=net.minecraft.world.level.storage.TagValueOutput.createWithContext(
				net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess());
		a.saveWithoutId(saved);
		var restored=h.makeMockServerPlayerInLevel();
		restored.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
				world.registryAccess(),saved.buildResult()));
		h.assertTrue(AcademySecrets.discoveries(restored)==3,"Both personal entries survive loading");
		h.runAfterDelay(605,() -> {
			for (int j=-2;j<=2;j++) h.assertTrue(!world.getBlockState(key.east(j)).getValue(BlockStateProperties.LIT),"Light expires");
			h.succeed();
		});
	}

	@GameTest
	public void academyUsesNativeBlockStates(GameTestHelper helper) {
		try (var input = helper.getLevel().getServer().getResourceManager()
				.getResourceOrThrow(Jugcraft.id("structure/academy/winterhold.nbt")).open()) {
			var tag = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
			var palette = tag.getListOrEmpty("palette");
			for (int i = 0; i < palette.size(); i++) {
				var entry = palette.getCompoundOrEmpty(i);
				String name = entry.getStringOr("id", "");
				helper.assertTrue(!name.equals("minecraft:snow"), "College template retains a snowcap");
				var block = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(name));
				helper.assertTrue(block != Blocks.AIR || name.equals("minecraft:air"), "Unregistered academy block: " + name);
				var properties = entry.getCompoundOrEmpty("properties");
				for (String key : properties.keySet()) {
					var property = block.getStateDefinition().getProperty(key);
					helper.assertTrue(property != null && property.getValue(properties.getStringOr(key, "")).isPresent(),
							"Invalid academy state: " + name + " " + key);
				}
			}
		} catch (IOException e) {
			throw helper.assertionException("Could not read academy template: " + e);
		}
		helper.succeed();
	}

	@GameTest(structure = "jugcraft:academy/winterhold", maxTicks = 20)
	public void academyGateWingAndAutumnArePlaced(GameTestHelper helper) {
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(68, 33, 120));
		helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(62, 33, 120));
		helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(74, 33, 120));
		helper.assertBlockPresent(Blocks.CHISELED_STONE_BRICKS, new BlockPos(68, 32, 126));
		helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(90, 36, 34));
		helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(133, 44, 34));
		helper.assertBlockPresent(Blocks.POLISHED_DIORITE, new BlockPos(153, 36, 42));
		helper.assertBlockPresent(BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("minecraft:light_blue_stained_glass_pane")),
				new BlockPos(169, 30, 34));
		helper.assertBlockPresent(Blocks.AMETHYST_BLOCK, new BlockPos(68, 24, 25));
		helper.assertBlockPresent(BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("minecraft:red_terracotta")),
				new BlockPos(43, 50, 33));
		helper.assertBlockPresent(Blocks.CARVED_PUMPKIN, new BlockPos(51, 25, 99));
		helper.assertBlockPresent(io.github.jimbozoomer.jugcraft.agriculture.JugcraftAgriculture.block("orange_leaf_pile"),
				new BlockPos(48, 25, 80));
		helper.assertBlockPresent(BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("minecraft:blue_bed")),
				new BlockPos(39, 51, 37));
		helper.succeed();
	}

	@GameTest(structure = "jugcraft:academy/winterhold", maxTicks = 20)
	public void academyStationsRetainResearchAndIngredientCosts(GameTestHelper helper) {
		BlockPos position = new BlockPos(57, 25, 28);
		helper.assertBlockPresent(JugcraftConcordance.LAMPWRIGHT_BENCH, position);
		helper.assertBlockPresent(JugcraftConcordance.LAMPWRIGHT_BENCH, new BlockPos(79, 25, 28));
		helper.assertBlockPresent(JugcraftConcordance.CRUCIBLE, new BlockPos(113, 25, 85));
		helper.getBlockEntity(new BlockPos(113, 25, 85), CrucibleBlockEntity.class);
		helper.assertBlockPresent(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("artificer_bench")), new BlockPos(105, 25, 85));
		helper.assertBlockPresent(Blocks.SPRUCE_WALL_SIGN, new BlockPos(68, 32, 52));
		helper.assertBlockPresent(Blocks.ENCHANTING_TABLE, new BlockPos(109, 25, 98));
		helper.assertBlockPresent(Blocks.SPRUCE_DOOR, new BlockPos(83, 17, 33));
		helper.assertBlockPresent(Blocks.SOUL_CAMPFIRE, new BlockPos(47, 17, 30));
		helper.assertBlockPresent(piece("glass_hearth").getBlock(),new BlockPos(42,18,31));
		helper.assertBlockPresent(piece("survey_map").getBlock(),new BlockPos(56,18,31));
		var lectern = helper.getBlockEntity(new BlockPos(112, 25, 23), ConclaveLecternBlockEntity.class);
		helper.assertTrue(lectern.owner() == null && lectern.projectOwner().isEmpty(),
				"Template placement must not fabricate an owner or a communal project");
		var bench = helper.getBlockEntity(position, LampwrightBenchBlockEntity.class);
		var player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos stand = helper.absolutePos(new BlockPos(57, 25, 29));
		player.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180.0F, 0.0F);
		Starbound.use(player, lectern, false);
		helper.assertTrue(!Starbound.standing(player).member(), "The college lectern still requires First Light");
		bench.setItem(LampwrightBenchBlockEntity.SPECIMEN, new ItemStack(Items.AMETHYST_SHARD));
		bench.setItem(LampwrightBenchBlockEntity.WORK, new ItemStack(Items.LANTERN));
		helper.assertTrue(bench.status(player, LampwrightBenchBlockEntity.BUTTON_KINDLE) == BenchStatus.UNKNOWN_RESEARCH
				&& !bench.press(player, LampwrightBenchBlockEntity.BUTTON_KINDLE), "Visiting the college must not bypass research");
		ConcordanceProgress.grant(player, "jugcraft:first_light", ResearchState.UNDERSTOOD);
		Starbound.use(player, lectern, false);
		helper.assertTrue(Starbound.standing(player).member(), "A learned visitor can swear the existing Conclave oath");
		helper.assertTrue(bench.press(player, LampwrightBenchBlockEntity.BUTTON_KINDLE), "A learned player can use the placed bench");
		var lantern = bench.getItem(LampwrightBenchBlockEntity.WORK);
		helper.assertTrue(lantern.is(JugcraftConcordance.KINDLED_LANTERN)
				&& KindledLanternItem.remaining(lantern, helper.getLevel().getGameTime()) == 8
				&& bench.getItem(LampwrightBenchBlockEntity.SPECIMEN).isEmpty(), "The existing recipe consumes the player's specimen");
		helper.succeed();
	}
}
