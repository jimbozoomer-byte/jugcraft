package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.concordance.ConcordanceProgress;
import io.github.jimbozoomer.jugcraft.concordance.rules.Evidence;
import io.github.jimbozoomer.jugcraft.concordance.rules.ResearchState;
import io.github.jimbozoomer.jugcraft.concordance.sky.*;
import io.github.jimbozoomer.jugcraft.lineage.*;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class StarMangerGameTests {
    private static final BlockPos AT=new BlockPos(2,2,2);

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(AT.south())));
        h.setBlock(AT,Sky.STAR_MANGER);
        ConcordanceProgress.grant(p,"jugcraft:first_light",ResearchState.UNDERSTOOD);
        ConcordanceProgress.grant(p,Sky.RESEARCH,ResearchState.UNDERSTOOD);
        return p;
    }

    private static void click(GameTestHelper h,ServerPlayer p,ItemStack stack) {
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        BlockPos at=h.absolutePos(AT);
        p.gameMode.useItemOn(p,h.getLevel(),stack,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
    }

    @GameTest(skyAccess=true)
    public void breakReturnsOnlyTheLoadedOffering(GameTestHelper h) {
        var p=player(h);
        click(h,p,new ItemStack(Items.WHEAT));
        var at=h.absolutePos(AT);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));
        p.gameMode.destroyBlock(at);
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(at).inflate(1.5));
        h.assertTrue(drops.size()==2 && drops.stream().anyMatch(d->d.getItem().is(Items.WHEAT))
                && drops.stream().anyMatch(d->d.getItem().is(Sky.STAR_MANGER.asItem())),"Only the wheat and the manger drop");
        h.succeed();
    }

    @GameTest(skyAccess=true)
    public void learnAndWitness(GameTestHelper h) {
        var p=player(h);
        for (String item:new String[]{"egg","leather","feather"})
            ConcordanceProgress.record(p,new Evidence.Examined("minecraft:"+item,15));
        ConcordanceProgress.record(p,new Evidence.Studied("minecraft:feather","jugcraft:lampwright_bench"));
        h.assertTrue(ConcordanceProgress.knowledge(p).state(StarManger.RESEARCH)==ResearchState.UNDERSTOOD,"Study unlocks the rite");
        var calf=h.spawn(EntityTypes.COW,AT.east());
        for (String id:new String[]{"full_moon","full_moon","new_moon"})
            StarManger.witness(h.getLevel(),calf,Sky.catalog().pattern("jugcraft:"+id));
        h.assertTrue(ConcordanceProgress.knowledge(p).state(StarManger.RESEARCH)==ResearchState.UNDERSTOOD,"Repeated signs count once");
        StarManger.witness(h.getLevel(),calf,Sky.catalog().pattern("jugcraft:lantern_star"));
        h.assertTrue(ConcordanceProgress.knowledge(p).state(StarManger.RESEARCH)==ResearchState.MASTERED,"Three witnessed signs");
        h.succeed();
    }

    @GameTest(skyAccess=true)
    public void offeringAndRising(GameTestHelper h) {
        var p=player(h);
        ConcordanceProgress.grant(p,StarManger.RESEARCH,ResearchState.UNDERSTOOD);
        var pos=h.absolutePos(AT);
        var cow=h.spawn(EntityTypes.COW,AT.east());
        var old=Line.of(new int[]{1,4,1,1,1,1,1,1},Map.of(),"",0);
        cow.setAttached(Lineage.LINE,old);
        var feed=new ItemStack(Items.GOLDEN_CARROT,2);
        click(h,p,feed);
        h.assertTrue(feed.getCount()==1 && h.getBlockState(AT).getValue(StarManger.MEAL)==1,"One offering loads");
        var instrument=new ItemStack(Sky.ASTROLABE);
        var sign=Sky.catalog().pattern("jugcraft:full_moon");
        long time=sign.from()+1;
        h.assertTrue(Sky.visible(h.getLevel(),pos,sign),"Fixture must have open sky, got "+Sky.obscured(h.getLevel(),pos,sign));
        StarManger.work(p,pos,instrument,false,time);
        h.assertTrue(Lineage.line(cow).equals(old),"An empty instrument changes nothing");
        AstrolabeItem.setCharge(instrument,32);
        h.setBlock(AT.above(2),Blocks.STONE);
        StarManger.work(p,pos,instrument,false,time);
        h.setBlock(AT.above(2),Blocks.AIR);
        var other=h.spawn(EntityTypes.COW,AT.west());
        StarManger.work(p,pos,instrument,false,time);
        other.discard();
        h.assertTrue(AstrolabeItem.charge(instrument)==32 && h.getBlockState(AT).getValue(StarManger.MEAL)==1,
                "Roof and crowd leave both costs intact");
        StarManger.work(p,pos,instrument,false,time);
        h.assertTrue(Lineage.line(cow).equals(old.raised(Trait.YIELD)) && AstrolabeItem.charge(instrument)==32-sign.attuneCost()
                && h.getBlockState(AT).getValue(StarManger.MEAL)==0,"Raise once, consume once. Got "+Lineage.line(cow)+" and "+AstrolabeItem.charge(instrument));
        click(h,p,new ItemStack(Items.GOLDEN_CARROT));
        StarManger.work(p,pos,instrument,true,time);
        h.assertTrue(!Lineage.line(cow).breedsTrue(Trait.YIELD) && h.getBlockState(AT).getValue(StarManger.MEAL)==1,
                "Fix shares the animal’s rising limit");
        click(h,p,ItemStack.EMPTY);
        h.assertTrue(h.getBlockState(AT).getValue(StarManger.MEAL)==0 && p.getInventory().countItem(Items.GOLDEN_CARROT)==1,
                "Unused offering comes back");
        h.succeed();
    }

    @GameTest(skyAccess=true)
    public void sneakUseAndSharedRecallRefusal(GameTestHelper h) {
        var p=player(h);
        ConcordanceProgress.grant(p,StarManger.RESEARCH,ResearchState.MASTERED);
        long time=Sky.time(h.getLevel());
        var full=Sky.catalog().pattern("jugcraft:full_moon");
        var sign=Sky.up(time).contains(full) ? Sky.catalog().pattern("jugcraft:new_moon") : full;
        var trait=Lineage.SIGNS.get(sign.id());
        AstralClaims.of(h.getLevel().getServer()).observe(p.getUUID(),sign.id(),1);
        var feed=sign==full ? Items.GOLDEN_CARROT : Items.BEETROOT;
        var old=Line.of(new int[]{1,4,1,4,1,4,1,4},Map.of(),"",0);
        var cow=h.spawn(EntityTypes.COW,AT.east());
        cow.setAttached(Lineage.LINE,old);
        var tool=new ItemStack(Sky.ASTROLABE);
        AstrolabeItem.setCharge(tool,32);
        click(h,p,new ItemStack(feed));
        p.setShiftKeyDown(true);
        click(h,p,tool);
        h.assertTrue(Lineage.line(cow).equals(old.fixed(trait)),"Sneak use on the actual block fixes the pair");
        cow.discard();
        var second=h.spawn(EntityTypes.COW,AT.west());
        second.setAttached(Lineage.LINE,old);
        p.setShiftKeyDown(false);
        click(h,p,new ItemStack(feed));
        int charge=AstrolabeItem.charge(tool);
        click(h,p,tool);
        h.assertTrue(Lineage.line(second).equals(old) && AstrolabeItem.charge(tool)==charge
                && h.getBlockState(AT).getValue(StarManger.MEAL)!=0,"Rejected recall preserves the second animal and both costs");
        h.succeed();
    }

    @GameTest
    public void cometRevealsOnlyCarriedGifts(GameTestHelper h) {
        var plain=Line.of(new int[8],Map.of(),"",0);
        var carrier=Line.of(new int[8],Map.of("heavy_hide",1),"jugcraft:new_moon",4);
        h.assertTrue(plain.reveal(EntityTypes.COW).equals(plain),"No new gift from an empty line");
        var visible=carrier.reveal(EntityTypes.COW);
        h.assertTrue(visible.shows(Gift.HEAVY_HIDE) && visible.generation()==4 && visible.sign().equals(carrier.sign()),
                "The carried gift shows without rewriting the birth");
        h.succeed();
    }

    @GameTest(skyAccess=true)
    public void recallSharesTheInstrumentClaim(GameTestHelper h) {
        var p=player(h);
        ConcordanceProgress.grant(p,StarManger.RESEARCH,ResearchState.MASTERED);
        var sign=Sky.catalog().pattern("jugcraft:full_moon");
        AstralClaims.of(h.getLevel().getServer()).observe(p.getUUID(),sign.id(),1);
        var cow=h.spawn(EntityTypes.COW,AT.east());
        var old=Line.of(new int[]{1,4,1,1,1,1,1,1},Map.of(),"",0);
        cow.setAttached(Lineage.LINE,old);
        var instrument=new ItemStack(Sky.ASTROLABE);
        AstrolabeItem.setCharge(instrument,32);
        click(h,p,new ItemStack(Items.GOLDEN_CARROT));
        long time=24000+6000;
        StarManger.work(p,h.absolutePos(AT),instrument,true,time);
        h.assertTrue(Lineage.line(cow).equals(old.fixed(Trait.YIELD)) && AstrolabeItem.charge(instrument)==32-sign.recallCost(),
                "Off-night fixing spends recall cost");
        h.assertTrue(!AstrolabeItem.mayRecall(h.getLevel(),p,sign,time,h.getLevel().getGameTime()),"Ordinary recall shares the claim");
        h.succeed();
    }
}
