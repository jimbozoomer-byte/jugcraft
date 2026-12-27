package io.github.jimbozoomer.jugcraft.space;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static io.github.jimbozoomer.jugcraft.space.InvertedChoir.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;

public final class InvertedChoirGameTests {
    private static BlockPos hall(ServerLevel w,int row){
        var c=LunarDistricts.of(w).site(w.getSeed(),3,row*2).center().north(InvertedPlan.NORTH);
        w.getChunkAt(c);
        w.getChunkAt(c.south(8));
        return c;
    }
    private static void visit(ServerPlayer p,ServerLevel w,BlockPos floor){
        p.teleportTo(w,floor.getX()+.5,floor.getY()+1,floor.getZ()+.5,Set.of(),180,0,true);
        p.hasChangedDimension();
    }

    @GameTest public void generatedNorthArcadeHasAContinuousRoute(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=hall(w,0);
        h.assertTrue(authentic(w,c),"The rostrum and heart agree on the district");
        for(int z=14;z<=InvertedPlan.ENTRY;z++){
            var p=c.offset(13,0,z);
            h.assertTrue(!w.isEmptyBlock(p) && w.isEmptyBlock(p.above()) && w.isEmptyBlock(p.above(2)),
                    "Walk underneath the arch at "+p);
        }
        for(int x=-17;x<=13;x++){
            var p=c.offset(x,0,14);
            h.assertTrue(!w.isEmptyBlock(p) && w.isEmptyBlock(p.above()) && w.isEmptyBlock(p.above(2)),
                    "The gallery crosses the inlet at "+p);
        }
        for(int y=1;y<=11;y++){
            var p=c.offset(-18,y,-1);
            h.assertTrue(w.getBlockState(p).is(LunarTimber.SPIRE.ladder) && w.getBlockState(p).canSurvive(w,p),
                    "The western ladder exits at the salvage loft");
        }
        for(int z=-9;z<=9;z++)for(int x=-9;x<=9;x++){
            if(x*x+z*z>81)continue;
            var p=c.offset(x,0,z);
            h.assertTrue(!w.isEmptyBlock(p) && w.isEmptyBlock(p.above()) && w.isEmptyBlock(p.above(2)),
                    "Clear section of the fighting floor "+p);
        }
        for(var p:BlockPos.betweenClosed(c.offset(-25,InvertedPlan.BASE,-25),c.offset(25,25,25))){
            var s=w.getBlockState(p);
            if(s.isAir())continue;
            var id=BuiltInRegistries.BLOCK.getKey(s.getBlock());
            if(!id.getNamespace().equals("jugcraft"))h.fail("Imported surface material "+id+" at "+p);
        }
        h.succeed();
    }

    @GameTest public void optionalFeatureRejectsAWrittenChunkBeforeMakingAnyChanges(GameTestHelper h){
        var old=CODEC.codec().parse(JsonOps.INSTANCE,JsonParser.parseString(
                "{\"schema\":1,\"enabled\":true,\"spacing\":3}")).getOrThrow();
        var off=new LunarDistricts(1,true,3,false);
        h.assertTrue(old.choir() && old.spacing()==3,"Earlier district settings have an explicit default");
        var encoded=CODEC.codec().encodeStart(JsonOps.INSTANCE,off).getOrThrow();
        h.assertTrue(CODEC.codec().parse(JsonOps.INSTANCE,encoded).getOrThrow().equals(off),"Persist the opt-out");
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=old.site(w.getSeed(),5,1).center().north(InvertedPlan.NORTH);
        var origin=ChunkPos.containing(c).getWorldPosition();
        var generator=w.getChunkSource().getGenerator();
        h.assertTrue(w.getBlockState(c).is(Spaceflight.ROCK),"Isolated basalt across the old border");
        h.assertTrue(!off.place(w,generator,w.getRandom(),origin) && w.getBlockState(c).is(Spaceflight.ROCK),
                "Turning off the wing leaves the stone intact");
        var keep=c.offset(5,4,1);
        h.assertTrue(ChunkPos.containing(c).equals(ChunkPos.containing(keep)),"Sentinel must be in the decorating chunk");
        w.setBlockAndUpdate(keep,Blocks.GLASS.defaultBlockState());
        h.assertTrue(!old.place(w,generator,w.getRandom(),origin) && w.getBlockState(keep).is(Blocks.GLASS)
                && w.getBlockState(c).is(Spaceflight.ROCK),"A single player block protects the entire chunk");
        w.setBlockAndUpdate(keep,Spaceflight.ROCK.defaultBlockState());
        h.assertTrue(old.place(w,generator,w.getRandom(),origin) && w.getBlockState(c).is(HEART),
                "The same pristine chunk can generate");
        h.succeed();
    }

    @GameTest public void theFoundryHasAQuietRewardPerVisitorAndSite(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=hall(w,1);
        var at=c.offset(-15,11,-1);
        h.assertTrue(w.getBlockState(at).is(FOUNDRY),"The western hoist reaches the foundry");
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        visit(a,w,at.below().west());
        visit(b,w,at.below().south());
        a.getInventory().clearContent();
        b.getInventory().clearContent();
        for(int slot=0;slot<36;slot++)a.getInventory().setItem(slot,new ItemStack(Items.STONE,64));
        ChoirGameTests.use(a,at);
        h.assertTrue(a.getInventory().countItem(TONE.asItem())==0,"No dropped reward for a full inventory");
        a.getInventory().setItem(0,ItemStack.EMPTY);
        ChoirGameTests.use(a,at);
        a.getInventory().setSelectedSlot(1);
        a.getInventory().setItem(1,ItemStack.EMPTY);
        ChoirGameTests.use(a,at);
        ChoirGameTests.use(b,at);
        h.assertTrue(a.getInventory().countItem(TONE.asItem())==1 && b.getInventory().countItem(TONE.asItem())==1,
                "A free slot allows exactly one recovery each");
        h.assertTrue(!won(a,c) && !won(b,c),"Salvage never starts or completes a battle");
        h.succeed();
    }

    @GameTest public void redstoneEdgesPreserveTheVisitorsChosenNote(GameTestHelper h){
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var at=h.absolutePos(new BlockPos(2,2,2));
        w.setBlockAndUpdate(at,TONE.defaultBlockState());
        p.snapTo(at.getX()+.5,at.getY(),at.getZ()+2.5);
        p.getInventory().clearContent();
        p.setShiftKeyDown(true);
        for(int i=1;i<=13;i++){
            ChoirGameTests.use(p,at);
            h.assertTrue(w.getBlockState(at).getValue(NOTE)==i%12,"Twelve steps wrap to the first note");
        }
        p.setShiftKeyDown(false);
        ChoirGameTests.use(p,at);
        for(boolean powered:new boolean[]{true,false,true,false}){
            w.setBlockAndUpdate(at.east(),(powered ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
            var s=w.getBlockState(at);
            h.assertTrue(s.getValue(NOTE)==1 && s.getValue(BlockStateProperties.POWERED)==powered,
                    "Each redstone edge changes only the latch");
        }
        h.succeed();
    }
}
