package io.github.jimbozoomer.jugcraft.krampus;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class WinterCourtGameTests {
    private static final String ARENA="jugcraft-test:tatterlace_arena";

    @GameTest(structure=ARENA)
    public void atlasTurnsThroughAllEightScenes(GameTestHelper h) {
        var w=h.getLevel();
        var reader=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(16,2,18));
        reader.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+2,180,0);
        reader.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        reader.setShiftKeyDown(true);
        var book=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
            io.github.jimbozoomer.jugcraft.Jugcraft.id("blackpine_atlas"));
        var page=io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas.PAGE;
        w.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        w.setBlockAndUpdate(pos,book.defaultBlockState());
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false);
        for(int n=1;n<=8;n++){
            w.getBlockState(pos).useWithoutItem(w,reader,hit);
            h.assertTrue(w.getBlockState(pos).getValue(page)==n%8,"Wrong paper scene "+n);
        }
        w.removeBlock(pos.below(),false);
        h.assertTrue(w.getBlockState(pos).isAir(),"Removing the table must dislodge its book");
        h.succeed();
    }

    @GameTest(structure=ARENA,maxTicks=210)
    public void concertNeedsLastNoteAndNearbyListeners(GameTestHelper h) {
        var w=h.getLevel();
        var near=TestPlayers.survivor(h);
        var far=TestPlayers.mock(h);
        var pos=h.absolutePos(new BlockPos(16,2,18));
        var center=Vec3.atCenterOf(pos);
        near.setNoGravity(true);far.setNoGravity(true);
        near.snapTo(center.add(4,0,0),0,0);
        far.snapTo(center.add(10,0,10),0,0);
        near.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        for (int i=0;i<5;i++) {
            String name=new String[]{"aurora","village","fair","airship","sleigh"}[i];
            var at=pos.east(i).north(i);
            var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                io.github.jimbozoomer.jugcraft.Jugcraft.id("krampus_"+name+"_globe"));
            w.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
            w.setBlockAndUpdate(at,block.defaultBlockState());
            var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at),net.minecraft.core.Direction.UP,at,false);
            for (int j=0;j<2;j++) w.getBlockState(at).useWithoutItem(w,near,hit);
            h.assertTrue(w.getBlockState(at).getLightEmission()==14,"The melody lights the glass");
        }
        h.runAfterDelay(94,()->{
            h.assertTrue(!near.hasEffect(MobEffects.HASTE),"No early bonus");
            for (int i=1;i<5;i++) h.assertTrue(w.getBlockState(pos.east(i).north(i)).getLightEmission()==7,"Local carol has ended");
        });
        h.runAfterDelay(146,()->{
            h.assertTrue(near.hasEffect(MobEffects.NIGHT_VISION) && near.hasEffect(MobEffects.SPEED)
                && near.hasEffect(MobEffects.REGENERATION) && near.getEffect(MobEffects.HASTE).getAmplifier()==1,"Full concert bonus");
            h.assertTrue(!far.hasEffect(MobEffects.HASTE),"Radius excludes the diagonal corner");
            h.assertTrue(w.getBlockState(pos).getLightEmission()==7,"Concert came to rest");
            h.succeed();
        });
    }

    @GameTest(structure=ARENA)
    public void partySizeIsFixedAtInvitation(GameTestHelper h) {
        // The flat game-test server has no Hollow. Exercise the same invitation step
        // in the arena. LongNightClientTests covers actual summons inside the dimension.
        var w=h.getLevel();
        var origin=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(16,2,16)));
        var lead=TestPlayers.survivor(h);
        var friend=TestPlayers.survivor(h);
        var spectator=TestPlayers.mock(h);
        var builder=TestPlayers.mock(h);
        var far=TestPlayers.survivor(h);
        spectator.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        builder.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        for(var p:java.util.List.of(lead,friend,spectator,builder))p.snapTo(origin,0,0);
        far.snapTo(origin.add(0,32,0),0,0);
        var diva=CourtLord.DIVA.type.create(w,EntitySpawnReason.EVENT);
        diva.snapTo(origin,0,0);
        diva.prepare(lead,false);
        h.assertTrue(diva.getMaxHealth()==144 && diva.getHealth()==144,"Only the nearby survival friend counts");
        for(int i=0;i<4;i++)TestPlayers.survivor(h).snapTo(origin,0,0);
        h.assertTrue(diva.getMaxHealth()==144,"Late arrivals cannot refill an active fight");
        var king=CourtLord.KING.type.create(w,EntitySpawnReason.EVENT);
        king.snapTo(origin,0,0);
        king.prepare(lead,true);
        h.assertTrue(king.crowned() && king.getMaxHealth()==840 && king.getHealth()==840,
            "Six nearby survivors must hit the four extra player cap");
        var save=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
        king.saveWithoutId(save);
        var restored=CourtLord.KING.type.create(w,EntitySpawnReason.LOAD);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),save.buildResult()));
        h.assertTrue(restored.crowned() && restored.getMaxHealth()==840,"Reload preserves the scaled fight");
        h.succeed();
    }

    @GameTest(structure=ARENA)
    public void warningGeometry(GameTestHelper h) {
        var origin=new Vec3(-17.5,97,31);
        var halo=WinterRite.Zone.ring(origin,3,11);
        h.assertTrue(!halo.contains(origin) && halo.contains(origin.add(3,0,0))
            && halo.contains(origin.add(0,0,-11)) && !halo.contains(origin.add(0,0,11.01)),"Halo has two safe sides");
        var lane=WinterRite.Zone.lane(origin,.6,.8,11);
        h.assertTrue(lane.contains(origin.add(6,0,8)) && !lane.contains(origin.add(1.6,0,-1.2))
            && !lane.contains(origin.add(9,0,12)) && !lane.contains(origin.add(0,4,0)),"Parade rotates, ends and respects height");
        h.succeed();
    }

    @GameTest(structure=ARENA)
    public void warningRoundTrip(GameTestHelper h) {
        var packet=new CourtWarning(WinterRite.Pattern.PARADE,java.util.List.of(
            WinterRite.Zone.lane(new Vec3(-21.25,80.125,888),.6,-.8,11),
            WinterRite.Zone.ring(new Vec3(10,75,-51.5),3,11)),true);
        var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try {
            CourtWarning.CODEC.encode(b,packet);
            h.assertTrue(packet.equals(CourtWarning.CODEC.decode(b)) && !b.isReadable(),"Client receives exact server geometry");
        } finally { b.release(); }
        h.succeed();
    }

    @GameTest(structure=ARENA,maxTicks=120)
    public void shelterAndSteppingAway(GameTestHelper h) {
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var origin=h.absolutePos(new BlockPos(20,2,20));
        var boss=Krampus.KING.create(w,EntitySpawnReason.EVENT);
        boss.snapTo(Vec3.atBottomCenterOf(origin),0,0);
        boss.setNoAi(true);
        w.addFreshEntity(boss);
        p.setNoGravity(true);
        p.snapTo(Vec3.atBottomCenterOf(origin.south(5)),180,0);
        h.runAfterDelay(75,()->verifyCover(h,w,p,boss,origin));
    }

    private static void verifyCover(GameTestHelper h,ServerLevel w,net.minecraft.server.level.ServerPlayer p,WinterCourt boss,BlockPos origin) {
        boss.setTarget(p);
        var frost=WinterRite.plan(boss,w,1,1,false);
        p.snapTo(Vec3.atBottomCenterOf(origin.east(4)),0,0);
        frost.resolve(w,boss);
        h.assertTrue(p.getHealth()==20,"A mark cannot follow the player");
        p.snapTo(Vec3.atBottomCenterOf(origin.south(5)),180,0);
        for (int y=0;y<4;y++) w.setBlockAndUpdate(origin.south(2).above(y),Blocks.STONE.defaultBlockState());
        frost.resolve(w,boss);
        h.assertTrue(p.getHealth()==20,"Cover blocks the rite");
        for (int y=0;y<4;y++) w.setBlockAndUpdate(origin.south(2).above(y),Blocks.AIR.defaultBlockState());
        h.assertTrue(boss.hasLineOfSight(p) && !p.isInvulnerableTo(w,boss.damageSources().mobAttack(boss)),"Open sight and expired login protection "+w.getDifficulty());
        frost.resolve(w,boss);
        h.assertTrue(p.getHealth()<20 && p.hasEffect(MobEffects.SLOWNESS),"The same mark hits in the open");
        h.succeed();
    }

    @GameTest(structure=ARENA)
    public void shareNearbyOnly(GameTestHelper h) {
        var w=h.getLevel();
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.mock(h);
        var origin=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(12,2,12)));
        a.snapTo(origin,0,0);
        b.snapTo(origin.add(7,0,0),0,0);
        var gift=new ItemStack(Krampus.item("kindly_wick"));
        a.setItemInHand(InteractionHand.MAIN_HAND,gift);
        gift.getItem().use(w,a,InteractionHand.MAIN_HAND);
        h.assertTrue(a.hasEffect(MobEffects.REGENERATION) && b.hasEffect(MobEffects.REGENERATION),"Near friend receives warmth");
        b.snapTo(origin.add(7,0,7),0,0);
        gift=new ItemStack(Krampus.item("regent_watch"));
        a.setItemInHand(InteractionHand.MAIN_HAND,gift);
        gift.getItem().use(w,a,InteractionHand.MAIN_HAND);
        h.assertTrue(a.hasEffect(MobEffects.RESISTANCE) && !b.hasEffect(MobEffects.RESISTANCE),"Eight-block radius is circular");
        h.succeed();
    }

    private static WinterCourt elf(ServerLevel w,BlockPos pos) {
        var e=Krampus.ELF.create(w,EntitySpawnReason.NATURAL);
        e.snapTo(Vec3.atBottomCenterOf(pos),0,0);
        return e;
    }

    @GameTest(structure=ARENA)
    public void captainColorsAndGifts(GameTestHelper h) {
        var w=h.getLevel();
        for (var crew:ElfCrew.values()) {
            var pos=h.absolutePos(new BlockPos(5+crew.ordinal()*10,4,10));
            var leader=elf(w,pos);
            leader.captain(true);
            leader.crew(crew);
            w.addFreshEntity(leader);
            var scout=elf(w,pos.north());
            scout.setHealth(5);
            crew.rally(w,leader,scout);
            boolean active=switch (crew) {
                case RUNNERS -> scout.hasEffect(MobEffects.SPEED);
                case TINS -> scout.hasEffect(MobEffects.RESISTANCE);
                case CHOIR -> scout.getHealth()==9;
                case STARS -> scout.getAbsorptionAmount()>0;
            };
            h.assertTrue(active,"Distinct rally for "+crew);
            leader.hurtServer(w,leader.damageSources().generic(),999f);
            var flags=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                leader.getBoundingBox().inflate(3),e->e.getItem().is(Krampus.tribute(crew.standard()).asItem()));
            h.assertTrue(flags.size()==1,"One matching pennant for "+crew);
        }
        h.succeed();
    }

    @GameTest(structure=ARENA,maxTicks=220)
    public void patrolRegroups(GameTestHelper h) {
        var w=h.getLevel();
        for (var at:BlockPos.betweenClosed(new BlockPos(1,1,1),new BlockPos(46,1,46))) h.setBlock(at,Blocks.STONE);
        var origin=h.absolutePos(new BlockPos(24,2,24));
        var captain=elf(w,origin);
        var scout=elf(w,origin.east(13));
        var group=captain.finalizeSpawn(w,w.getCurrentDifficultyAt(origin),EntitySpawnReason.NATURAL,null);
        scout.finalizeSpawn(w,w.getCurrentDifficultyAt(origin),EntitySpawnReason.NATURAL,group);
        h.assertTrue(captain.isCaptain() && !scout.isCaptain() && scout.patrolFollows(captain.getUUID()),"One pennant per group");
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
        scout.saveWithoutId(out);
        var restored=elf(w,origin);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),out.buildResult()));
        h.assertTrue(captain.crew()!=null && restored.crew()==captain.crew(),"Retain the crew uniform");
        h.assertTrue(restored.patrolFollows(captain.getUUID()),"Keep the leader over reload");
        captain.setNoAi(true);
        captain.setPersistenceRequired();
        restored.setPersistenceRequired();
        w.addFreshEntity(captain);
        w.addFreshEntity(restored);
        h.succeedWhen(()->h.assertTrue(restored.distanceToSqr(captain)<25,"Straggler returns to its leader"));
    }
}
