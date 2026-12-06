package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class MeridianGameTests {
    static void vision(ServerPlayer p) {
        p.setAttached(Pharmacology.STATE,new DrugState(List.of(new DrugState.Dose(
                PsychedelicPharmacy.DMT.id(),300,250,0,0)),List.of(),0));
        p.addEffect(new MobEffectInstance(PsychedelicPharmacy.DMT.marker(),5000,0,false,false,false));
    }

    static boolean watch(ServerPlayer p) {
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Clockwork.watch));
        p.setOnGround(true);
        return Clockwork.watch.use(p.level(),p,InteractionHand.MAIN_HAND).consumesAction();
    }

    static Item item(String name) {
        return BuiltInRegistries.ITEM.getValue(Jugcraft.id("meridian_"+name));
    }

    static void use(ServerPlayer p,BlockPos pos) {
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void unavailableRealmAndSavedReturn(GameTestHelper h) {
        // Vanilla GameTestServer has only the three vanilla worlds. Exercise the missing-world case
        // here and the successful round trip in MeridianReview's ordinary integrated server.
        var p=TestPlayers.survivor(h);
        var level=h.getLevel();
        var at=h.absolutePos(new BlockPos(8,3,8));
        level.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
        var home=Vec3.atBottomCenterOf(at);
        p.snapTo(home.x,home.y,home.z,41,12);
        h.assertTrue(!watch(p),"A watch alone cannot open the realm");
        vision(p);
        if (level.getServer().getLevel(Clockwork.REALM)==null)
            h.assertTrue(!watch(p) && !MeridianVisits.record(p).spent(),"Unavailable market preserves crossing");
        p.getInventory().add(new ItemStack(Clockwork.bearing,4));
        var trip=new MeridianVisits.Ticket(GlobalPos.of(level.dimension(),at),home,41,12,Long.MAX_VALUE);
        p.setAttached(MeridianVisits.PASSPORT,new MeridianVisits.Passport(3,true,Optional.of(trip)));
        var id=p.getUUID();
        TestPlayers.leave(p);
        var next=TestPlayers.again(h,id);
        h.assertTrue(MeridianVisits.record(next).trip().orElseThrow().end()==0,"Login cancels persisted visit");
        h.runAfterDelay(16,()->{
            h.assertTrue(next.level()==level && MeridianVisits.record(next).trip().isEmpty()
                    && MeridianVisits.record(next).visits()==3,"Reconnect resolves saved trip");
            h.assertTrue(next.getInventory().countItem(Clockwork.bearing)==4,"Reconnect conserves goods");
            h.succeed();
        });
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void tower(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(10,2,10));
        var block=(io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock)
                BuiltInRegistries.BLOCK.getValue(Jugcraft.id("meridian_tower_clock"));
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        p.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()-2,0,20);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(block));
        var far=block.partPos(pos,Direction.NORTH,8);
        level.setBlockAndUpdate(far,Blocks.STONE.defaultBlockState());
        use(p,pos.below());
        h.assertTrue(!p.getMainHandItem().isEmpty() && level.isEmptyBlock(pos),"Obstructed clock stays in hand");
        level.removeBlock(far,false);
        use(p,pos.below());
        for (int i=0;i<9;i++) {
            var state=level.getBlockState(block.partPos(pos,Direction.NORTH,i));
            h.assertTrue(state.is(block) && block.part(state)==i,"Clock part "+i);
        }
        level.destroyBlock(far,true,p);
        h.assertTrue(level.isEmptyBlock(pos),"Breaking the corner removes the clock");
        int drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(5))
                .stream().map(e->e.getItem()).filter(s->s.is(block.asItem())).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(drops==1,"One clock drop for all nine cells");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void press(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(6,2,6));
        h.getLevel().setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("meridian_gear_press")).defaultBlockState());
        p.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+2,180,20);
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(PsychedelicPharmacy.item("pattern_imprint"),2));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("enamel"),7));
        use(p,pos);
        h.assertTrue(p.getMainHandItem().getCount()==7 && p.getOffhandItem().getCount()==2,"Short batch consumes nothing");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("enamel"),8));
        use(p,pos);
        h.assertTrue(p.getInventory().countItem(item("tide_frieze"))==8 && p.getOffhandItem().getCount()==1,
                "Exactly eight engraved tiles");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(PsychedelicPharmacy.item("lucid_imprint")));
        use(p,pos);
        h.assertTrue(p.getInventory().countItem(Clockwork.bearing)==1 && p.getOffhandItem().isEmpty(),
                "Two distinct studies press one bearing");
        h.succeed();
    }
}
