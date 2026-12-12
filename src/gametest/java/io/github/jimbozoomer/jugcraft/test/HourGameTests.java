package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.MeridianGameTests.*;
import com.mojang.serialization.JsonOps;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import io.github.jimbozoomer.jugcraft.clockwork.HourKeeper.Court;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class HourGameTests {
    @GameTest
    public void workshopBookSurvivesTripsAndPaysOnce(GameTestHelper h) {
        var a=new Workshop.Book(0,0,0,0,0,0).arrive(4);
        h.assertTrue(a.arrive(4).equals(a)&&a.arrive(5).visits()==2,"Count distinct crossings");
        h.assertTrue(a.assemble().equals(a),"Unmatched sky is harmless");
        h.assertTrue(a.turn(true,-1).core()==2&&a.turn(false,-1).sky()==2,"Reverse keys wrap");
        for(int core=0;core<3;core++)for(int sky=0;sky<3;sky++){
            var sample=new Workshop.Book(core,sky,0,0,1,4).assemble();
            h.assertTrue(sample.made()==(sky==(core+1)%3?1<<core:0),"Exactly three valid designs");
        }
        a=a.turn(false,1).assemble().delivered(1);
        var json=Workshop.Book.CODEC.encodeStart(JsonOps.INSTANCE,a).getOrThrow();
        a=Workshop.Book.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow().arrive(5);
        for(int i=0;i<2;i++)a=a.turn(true,1).turn(false,1).assemble();
        h.assertTrue(a.outstanding()==14,"Three remaining gifts include the final clock");
        a=a.delivered(2).delivered(4).delivered(8);
        h.assertTrue(a.outstanding()==0&&a.assemble().equals(a),"No repeat payout");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void pocketWorldDisplaysAndPress(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(6,2,6));
        var display=pos.east(2);
        level.setBlockAndUpdate(pos,Block.byItem(item("gear_press")).defaultBlockState());
        p.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+2,180,20);
        String[] designs={"tide_world","ember_world","orchard_world","impossible_clock"};
        String[] tiles={"tide_mosaic","ember_mosaic","orchard_mosaic","hour_mosaic"};
        for(int i=0;i<4;i++){
            var gift=item(designs[i]);
            var block=Block.byItem(gift);
            level.setBlockAndUpdate(display,block.defaultBlockState());
            level.setBlockAndUpdate(display.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.assertTrue(level.getBlockState(display).getValue(BlockStateProperties.LIT),"Open on rising edge");
            level.removeBlock(display.east(),false);
            h.assertTrue(level.getBlockState(display).getValue(BlockStateProperties.LIT),"Falling edge holds pose");
            level.setBlockAndUpdate(display.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.assertTrue(!level.getBlockState(display).getValue(BlockStateProperties.LIT),"Close on next pulse");
            level.removeBlock(display.east(),false);
            p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(gift));
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("enamel"),7));
            use(p,pos);
            h.assertTrue(p.getMainHandItem().getCount()==7,"Short orders are free");
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("enamel"),8));
            use(p,pos);
            h.assertTrue(p.getInventory().countItem(item(tiles[i]))==8,"Eight mosaic tiles");
            int before=p.getInventory().countItem(gift);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("bearing")));
            use(p,pos);
            h.assertTrue(p.getOffhandItem().is(gift)&&p.getInventory().countItem(gift)==before+1,"Reusable pattern");
        }
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void privatePhrasesAndCarry(GameTestHelper h) {
        for (int i=0;i<71;i++) {
            var id=new UUID(i*91L,i);
            var s=new Hours.Score(0,0,0,0,0);
            var echo=Hours.clue(id,Court.VESPER);
            var mirror=Hours.clue(id,Court.LOOKING_GLASS);
            s=s.play(id,Court.VESPER,echo[0]);
            s=s.play(id,Court.LOOKING_GLASS,4-mirror[2]);
            h.assertTrue(s.west()==1 && s.east()==1,"Two independent phrases");
            s=s.play(id,Court.VESPER,echo[1]%3+1);
            h.assertTrue(s.west()==0 && s.east()==1,"Only one phrase resets");
            var saved=Hours.Score.CODEC.encodeStart(JsonOps.INSTANCE,s).getOrThrow();
            s=Hours.Score.CODEC.parse(JsonOps.INSTANCE,saved).getOrThrow();
            s=s.play(id,Court.LOOKING_GLASS,4-mirror[1]).play(id,Court.LOOKING_GLASS,4-mirror[0]);
            for (int k:echo) s=s.play(id,Court.VESPER,k);
            h.assertTrue(s.owing()==3,"Both patterns earned");
            for (int j=0;j<3;j++) s=s.play(id,Court.UNWOUND,2);
            s=s.play(id,Court.UNWOUND,1);
            h.assertTrue(s.hour()==0 && !s.play(id,Court.UNWOUND,3).done(Court.UNWOUND),"Dial wraps and rejects early seal");
            for (int j=0;j<Hours.target(id);j++) s=s.play(id,Court.UNWOUND,1);
            h.assertTrue(s.owing()==3,"Reaching the hour still needs a seal");
            s=s.play(id,Court.UNWOUND,3);
            h.assertTrue(s.owing()==15 && s.play(id,Court.VESPER,2).equals(s),"Four patterns, no repeat");
        }
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void reusablePressPatterns(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(6,2,6));
        h.getLevel().setBlockAndUpdate(pos,Block.byItem(item("gear_press")).defaultBlockState());
        p.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+2,180,20);
        String[] boxes={"vesper_box","looking_glass_box","unwound_box","thirteenth_box"};
        String[] tiles={"bell_lace","mirror_knot","royal_maze","open_eye"};
        String[] lights={"ember_glass","lagoon_glass","violet_glass","eclipse_glass"};
        for (int i=0;i<4;i++) {
            var mold=item(boxes[i]);
            p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(mold));
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("ivory_brick"),7));
            use(p,pos);
            h.assertTrue(p.getMainHandItem().getCount()==7,"Short order refused");
            for (String mat:new String[]{"ivory_brick","enamel","bearing"}) {
                int n=mat.equals("bearing")?1:8;
                int before=p.getInventory().countItem(mold);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item(mat),n));
                use(p,pos);
                h.assertTrue(p.getOffhandItem().is(mold),"Preserve pattern");
                if (n==1) h.assertTrue(p.getInventory().countItem(mold)==before+1,"Copy for one bearing");
                else h.assertTrue(p.getInventory().countItem(item(mat.equals("enamel")?tiles[i]:lights[i]))==8,"Eight matching tiles");
            }
        }
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=110)
    public void pulsePlaysOnce(GameTestHelper h) {
        var world=h.getLevel();
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var box=Block.byItem(item("thirteenth_box"));
        world.setBlockAndUpdate(pos,box.defaultBlockState());
        world.setBlockAndUpdate(pos.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.runAfterDelay(11,()->h.assertTrue(world.getBlockState(pos).getValue(BlockStateProperties.POWERED)
                && world.getBlockTicks().hasScheduledTick(pos,box),"Signal starts the phrase"));
        h.runAfterDelay(68,()->{
            h.assertTrue(!world.getBlockTicks().hasScheduledTick(pos,box),"Held signal does not loop");
            world.removeBlock(pos.east(),false);
            world.setBlockAndUpdate(pos.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.assertTrue(world.getBlockTicks().hasScheduledTick(pos,box),"Second edge starts a new phrase");
            h.succeed();
        });
    }
}
