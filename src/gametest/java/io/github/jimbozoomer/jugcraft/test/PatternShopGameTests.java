package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.PantryShelfBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

public final class PatternShopGameTests {
    static final String[] TOOLS={"steel_gear_mould","steel_shaft_mould","steel_beam_mould","plate_die","rod_die","beam_die"};

    static BlockState part(String name,Direction face) {
        String key=name.startsWith("millworks_")?name:"patternshop_"+name;
        var state=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(key)).defaultBlockState();
        if(state.isAir())throw new AssertionError(key);
        var facing=BlockStateProperties.HORIZONTAL_FACING;
        return state.hasProperty(facing)?state.setValue(facing,face):state;
    }

    static void stock(PantryShelfBlockEntity shelf) {
        for(int i=0;i<TOOLS.length;i++)
            if(!shelf.store(CastingGameTests.stack(TOOLS[i],1),i))throw new AssertionError(TOOLS[i]);
    }

    @GameTest public void toolingStorageAndSignal(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(new BlockPos(2,2,2));
        var state=part("rack",Direction.WEST);
        l.setBlockAndUpdate(p,state);
        var shelf=(PantryShelfBlockEntity)l.getBlockEntity(p);
        stock(shelf);
        h.assertTrue(state.getAnalogOutputSignal(l,p,Direction.WEST)==15,"Full tool shelf");
        h.assertTrue(!shelf.store(CastingGameTests.stack("plate_die",1),0),"Keep all six");
        for(int i=5;i>=0;i--)
            h.assertTrue(shelf.take(i).is(CastingGameTests.stack(TOOLS[i],1).getItem()),"Return the chosen tool");
        h.assertTrue(state.getAnalogOutputSignal(l,p,Direction.WEST)==0,"Empty shelf");
        l.setBlockAndUpdate(p,part("locker",Direction.SOUTH));
        h.assertTrue(l.getBlockEntity(p) instanceof Container,"Real stock cupboard");
        h.succeed();
    }

    @GameTest public void joiningEndsAndPassage(GameTestHelper h) {
        var l=h.getLevel();
        var p=h.absolutePos(new BlockPos(2,2,2));
        for(var face:Direction.Plane.HORIZONTAL)for(String name:new String[]{"rail","roller"}) {
            var state=part(name,face);
            var q=p.relative(face.getClockWise());
            var join=(BooleanProperty)state.getBlock().getStateDefinition().getProperty("clockwise");
            l.setBlockAndUpdate(p,state);
            l.setBlockAndUpdate(q,state);
            h.assertTrue(l.getBlockState(p).getValue(join),"Join towards clockwise neighbour");
            l.setBlockAndUpdate(q,part(name,face.getOpposite()));
            h.assertTrue(l.getBlockState(p)==state,"Cap mixed directions");
            l.removeBlock(q,false);
            l.removeBlock(p,false);
        }
        var elbow=part("elbow",Direction.WEST);
        var rising=elbow.setValue(BlockStateProperties.UP,true);
        h.assertTrue(elbow.getShape(l,p).min(Direction.Axis.Y)==0 && rising.getShape(l,p).max(Direction.Axis.Y)==1
                && rising.getShape(l,p).min(Direction.Axis.Y)>0,"Both elbows must reach the next duct");
        var line=part("line",Direction.NORTH);
        h.assertTrue(line.getCollisionShape(l,p).isEmpty(),"A painted line must never trip a player");
        for(String family:new String[]{"engineer","firebrick"})for(String end:new String[]{"","_slab","_stairs","_wall"})
            h.assertTrue(part(family+end,Direction.NORTH).is(BlockTags.MINEABLE_WITH_PICKAXE),"Mine "+family+end);
        h.succeed();
    }
}
