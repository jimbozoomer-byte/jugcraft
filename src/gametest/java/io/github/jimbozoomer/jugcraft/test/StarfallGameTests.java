package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import io.github.jimbozoomer.jugcraft.concordance.sky.FallingStars;
import io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

public class StarfallGameTests {
    private static final String ARENA="jugcraft-test:tatterlace_arena";
    private static final String NIGHT="jugcraft-test:starfall_night";
    private static final BlockPos POS=new BlockPos(12,5,12);
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("starfall_"+name));
    }
    private static void stand(GameTestHelper h,ServerPlayer p) {
        var basin=h.absolutePos(POS);
        h.setBlock(POS.south(3).below(),Blocks.STONE);
        p.setPos(Vec3.atBottomCenterOf(basin.south(3)));
        p.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(basin));
    }
    private static FallingStars.Watch request(GameTestHelper h) {
        return new FallingStars.Watch(h.absolutePos(POS),Calendar.day(Sky.time(h.getLevel())));
    }

    @GameTest(structure=ARENA,environment=NIGHT,maxTicks=280)
    public void personalCatchSurvivesRelogAndFriendsCanTakeTurns(GameTestHelper h) {
        h.setBlock(POS,block("basin"));
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        stand(h,a);
        stand(h,b);
        var watch=request(h);
        long t=Sky.time(h.getLevel());
        var shower=FallingStars.shower(t);
        h.assertTrue(FallingStars.begin(a,watch),"First watch at night");
        h.assertTrue(!FallingStars.begin(b,watch),"One visible streak per basin");
        h.runAfterDelay(110,()->{
            h.assertTrue(FallingStars.album(a).found(shower),"Record the actual moon");
            int n=NightLetters.reading(t)==NightLetters.Reading.COMET?8:4;
            for(String key:new String[]{"glass","iron"})
                h.assertTrue(a.getInventory().countItem(block(key).asItem())==n,"Correct "+key+" yield");
            h.assertTrue(a.getInventory().countItem(shower.sample().getItem())==1,"One specimen");
            h.assertTrue(!FallingStars.album(b).collected(t),"A spectator gets no automatic reward");
            var id=a.getUUID();
            TestPlayers.leave(a);
            var back=TestPlayers.again(h,id);
            stand(h,back);
            h.assertTrue(FallingStars.album(back).found(shower) && !FallingStars.begin(back,watch),"Relog retains limit and album");
            stand(h,b);
            h.assertTrue(FallingStars.begin(b,watch),"Second observer can take a turn");
        });
        h.runAfterDelay(225,()->{
            h.assertTrue(FallingStars.album(b).found(shower),"Friends can collect the same night");
            h.succeed();
        });
    }

    @GameTest(structure=ARENA,environment=NIGHT,maxTicks=180)
    public void coveredStaleAndInterruptedWatchesSpendNothing(GameTestHelper h) {
        h.setBlock(POS,block("basin"));
        var p=TestPlayers.survivor(h);
        stand(h,p);
        var watch=request(h);
        h.assertTrue(!FallingStars.begin(p,new FallingStars.Watch(watch.tray(),watch.day()-1)),"Reject yesterday");
        h.setBlock(POS.above(4),Blocks.STONE);
        h.runAfterDelay(10,()->{
            h.assertTrue(!FallingStars.begin(p,watch),"Solid roof prevents collection");
            h.setBlock(POS.above(4),Blocks.AIR);
        });
        h.runAfterDelay(20,()->{
            stand(h,p);
            h.assertTrue(FallingStars.begin(p,watch),"Start in open sky");
        });
        h.runAfterDelay(35,()->h.setBlock(POS,Blocks.AIR));
        h.runAfterDelay(44,()->{
            h.assertTrue(FallingStars.album(p).mask()==0,"Removing the basin interrupts without cost");
            h.setBlock(POS,block("basin"));
            stand(h,p);
            h.assertTrue(FallingStars.begin(p,watch),"Can retry the same night");
        });
        h.runAfterDelay(155,()->{
            h.assertTrue(Integer.bitCount(FallingStars.album(p).mask())==1,"One completed catch");
            h.succeed();
        });
    }

    @GameTest(structure=ARENA,environment=NIGHT,maxTicks=40)
    public void watchReadsRoofOnSameTick(GameTestHelper h) {
        var level=h.getLevel();
        var at=h.absolutePos(POS);
        h.setBlock(POS,block("basin"));
        h.setBlock(POS.above(4),Blocks.STONE);
        h.assertTrue(!FallingStars.openSky(level,at),"A new solid roof blocks the view immediately");
        h.setBlock(POS.above(4),Blocks.GLASS);
        h.assertTrue(FallingStars.openSky(level,at),"Replacing it with glass opens the view immediately");
        h.setBlock(POS.above(),Blocks.GLASS);
        h.assertTrue(!FallingStars.openSky(level,at),"The space directly above the bowl must still be air");
        h.setBlock(POS.above(),Blocks.AIR);
        h.assertTrue(FallingStars.openSky(level,at),"Removing the lid opens the view on the same tick");
        h.succeed();
    }

    @GameTest(structure=ARENA,environment=NIGHT,maxTicks=40)
    public void signalStorageAndDoubleSlabs(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(POS);
        h.setBlock(POS,block("dial"));
        h.setBlock(POS.east(),block("cabinet"));
        h.assertTrue(l.getBlockEntity(pos.east()) instanceof Container,"Functional drawers");
        var drawers=(Container)l.getBlockEntity(pos.east());
        drawers.setItem(0,FallingStars.stack("iron",2));
        h.assertTrue(drawers.getItem(0).getCount()==2,"Drawer contents");
        var slab=block("ashlar_slab");
        var drops=Block.getDrops(slab.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,SlabType.DOUBLE),l,pos,null,null,new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.stream().mapToInt(ItemStack::getCount).sum()==2,"Double slab drops both");
        h.runAfterDelay(25,()->{
            h.assertTrue(l.getBlockState(pos).getValue(BlockStateProperties.LIT)&&l.getSignal(pos,Direction.NORTH)==15,"Full moon activates the first dial");
            h.succeed();
        });
    }
}
