package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.krampus.*;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Real generated structures, invitations, drops and equipment in a disposable survival world. */
public final class LongNightClientTests implements FabricClientGameTest {
    private static final BlockPos FLOOR=new BlockPos(0,221,0);
    private record Visit(String site,CourtLord lord,String prize,String statue) {}
    private static final Visit[] VISITS={
        new Visit("sugarplum_theatre",CourtLord.DIVA,"glass_rose","diva_figure"),
        new Visit("clockwork_fort",CourtLord.REGENT,"brass_key","regent_figure"),
        new Visit("hollow_waxworks",CourtLord.MISER,"living_wick","miser_figure"),
        new Visit("crooked_depot",CourtLord.IMPOSTOR,"false_stamp","claus_figure")
    };

    private static void check(boolean ok,String why) { if (!ok) throw new AssertionError(why); }
    private static void move(ServerPlayer p,ServerLevel w,BlockPos at) {
        p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),180,0,true);
    }

    private static WinterCourt call(ServerPlayer p,BlockPos at,String key,CourtLord lord) {
        var w=p.level();
        var stack=new ItemStack(Krampus.item(key),2);
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var use=new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
        check(stack.getItem().useOn(use).consumesAction(),lord+" invitation failed at "+at);
        stack.getItem().useOn(use);
        check(stack.getCount()==1,"Duplicate invitation charged");
        var enemies=w.getEntitiesOfClass(WinterCourt.class,new AABB(at).inflate(12),e->e.lord()==lord && e.isAlive());
        check(enemies.size()==1,"Expected one "+lord);
        return enemies.getFirst();
    }

    private static int dropped(WinterCourt enemy,String key) {
        var item=BuiltInRegistries.ITEM.getValue(Jugcraft.id("krampus_"+key));
        return enemy.level().getEntitiesOfClass(ItemEntity.class,enemy.getBoundingBox().inflate(4),e->e.getItem().is(item))
            .stream().mapToInt(e->e.getItem().getCount()).sum();
    }

    private static void visit(ServerLevel w,ServerPlayer p,Visit v) {
        var site=HollowClientTests.find(w,v.site());
        var at=site.altar();
        check(at!=null && w.getBlockState(at).is(Krampus.block(v.lord().altar)),v.site()+" mask");
        var b=site.bounds();
        int safes=0;
        for (int x=b.minX();x<=b.maxX();x++) for (int z=b.minZ();z<=b.maxZ();z++) {
            var chunk=w.getChunk(x>>4,z>>4);
            for (var pos:chunk.getBlockEntitiesPos()) {
                if (pos.getX()!=x || pos.getZ()!=z || !b.isInside(pos)) continue;
                if (w.getBlockEntity(pos) instanceof BarrelBlockEntity safe) {
                    check(safe.countItem(Items.ANCIENT_DEBRIS)==2 && safe.countItem(Krampus.item("black_mark"))==8,
                        v.site()+" missing strongbox treasure");
                    safes++;
                }
            }
        }
        check(safes==1,v.site()+" strongbox count "+safes);
        move(p,w,at.south());
        var boss=call(p,at,"stolen_ribbon",v.lord());
        boss.hurtServer(w,w.damageSources().generic(),2000);
        check(dropped(boss,v.prize())==1 && dropped(boss,v.statue())==1 && dropped(boss,"black_mark")==6,
            v.site()+" missing keeper drop");
    }

    private static WinterCourt restored(ServerLevel w,WinterCourt e) {
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,w.registryAccess());
        e.saveWithoutId(out);
        var copy=(WinterCourt)e.getType().create(w,EntitySpawnReason.LOAD);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),out.buildResult()));
        return copy;
    }

    private static void use(ServerPlayer p,String key) {
        var stack=new ItemStack(Krampus.item(key));
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        check(stack.getItem().use(p.level(),p,InteractionHand.MAIN_HAND).consumesAction(),"Activate "+key);
        check(!stack.isEmpty() && p.getCooldowns().isOnCooldown(stack),"Reusable cooldown "+key);
        check(!stack.getItem().use(p.level(),p,InteractionHand.MAIN_HAND).consumesAction(),"Repeated "+key);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().adjustSettings(s->{s.setSeed("42");s.setGenerateStructures(true);}).create()) {
            var host=world.getServer();
            host.runCommand("difficulty normal");
            host.runCommand("gamemode survival @a");
            host.runCommand("gamerule minecraft:spawn_mobs false");

            host.runOnServer(s->{
                var w=s.getLevel(Krampus.HOLLOW);
                var p=s.getPlayerList().getPlayers().getFirst();
                for (var v:VISITS) visit(w,p,v);
                for (var pos:BlockPos.betweenClosed(FLOOR.offset(-16,-1,-16),FLOOR.offset(16,-1,16)))
                    w.setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                move(p,w,FLOOR.south(5));
                w.setBlockAndUpdate(FLOOR,Krampus.block("gilt_bellstone").defaultBlockState());
                var king=call(p,FLOOR,"royal_seal",CourtLord.KING);
                check(king.crowned() && king.getMaxHealth()==520,"Crowned solo difficulty");
                var copy=restored(w,king);
                check(copy.crowned() && copy.getMaxHealth()==520,"Crown lost on load");
                king.hurtServer(w,w.damageSources().generic(),3000);
                check(dropped(king,"aurora_bridle")==1 && dropped(king,"long_night_crown")==1 && dropped(king,"throne")==1 && dropped(king,"rimeheart")==1,
                    "Crowned guaranteed rewards");
                p.getFoodData().setFoodLevel(2);
                for (String key:new String[]{"glass_slippers","regent_watch","kindly_wick","bottomless_hamper"}) use(p,key);
                check(p.hasEffect(MobEffects.SLOW_FALLING) && p.hasEffect(MobEffects.ABSORPTION)
                    && p.hasEffect(MobEffects.FIRE_RESISTANCE) && p.getFoodData().getFoodLevel()>=18,"Self benefits");
                p.removeAllEffects();
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Krampus.item("long_night_crown")));
            });
            c.waitFor(mc->mc.player!=null && mc.player.hasEffect(MobEffects.NIGHT_VISION)
                && mc.player.hasEffect(MobEffects.RESISTANCE) && mc.player.hasEffect(MobEffects.HASTE),140);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Krampus.item("wayfinder")));
            });
            host.runCommand("execute as @p run krampus book");
            QuestReview.chart(c,"blackpine");
            QuestReview.node(c,"theatre");
            c.waitForScreen(io.github.jimbozoomer.jugcraft.client.BlackpineAtlasScreen.class);
            BlackpineAtlasClientTests.click(c,"Trail to theatre");
            c.waitForScreen(null);
            host.waitFor(s->{
                var held=s.getPlayerList().getPlayers().getFirst().getMainHandItem();
                var tracker=held.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
                return tracker!=null && tracker.target().filter(at->at.dimension().equals(Krampus.HOLLOW)).isPresent();
            });
            host.runOnServer(s->{
                var w=s.getLevel(Krampus.HOLLOW);
                var p=s.getPlayerList().getPlayers().getFirst();
                p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
                p.removeAllEffects();
                p.setHealth(20);
                move(p,w,FLOOR.south(3));
                var king=call(p,FLOOR,"winter_seal",CourtLord.KING);
                check(!king.crowned() && king.getMaxHealth()==360,"Ordinary seal");
                king.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            });
            // Stand five blocks away. The third toll should hurt outside melee reach.
            c.waitFor(mc->mc.player!=null && mc.player.hasEffect(MobEffects.SLOWNESS),240);
            host.runOnServer(s->{
                var w=s.getLevel(Krampus.HOLLOW);
                var p=s.getPlayerList().getPlayers().getFirst();
                check(p.getHealth()<20,"Third toll damage");
                p.setHealth(20);
                var king=w.getEntitiesOfClass(WinterCourt.class,new AABB(FLOOR).inflate(10),e->e.isAlive()).getFirst();
                king.setHealth(100);
            });
            c.waitTicks(12);
            host.runOnServer(s->{
                var w=s.getLevel(Krampus.HOLLOW);
                var elves=w.getEntitiesOfClass(WinterCourt.class,new AABB(FLOOR).inflate(15),e->e.lord()==null);
                check(elves.size()==4,"Two finite waves when both health thresholds are crossed");
            });
        }
    }
}
