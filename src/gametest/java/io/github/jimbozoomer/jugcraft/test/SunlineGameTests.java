package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public final class SunlineGameTests {
    private static final BlockPos P=new BlockPos(2,2,2);

    static BlockState part(String key,Direction f) {
        var s=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("sunline_"+key)).defaultBlockState();
        if(s.isAir())throw new AssertionError(key);
        return s.hasProperty(HORIZONTAL_FACING)?s.setValue(HORIZONTAL_FACING,f):s;
    }

    @GameTest public void roofReturnsItsEdgeAndRotates(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);
        var s=part("roof",Direction.NORTH);
        l.setBlockAndUpdate(p,s);
        l.setBlockAndUpdate(p.north(),s);
        l.setBlockAndUpdate(p.east(),s);
        l.setBlockAndUpdate(p.west(),part("wire",Direction.NORTH));
        var joined=l.getBlockState(p);
        h.assertTrue(joined.getValue(NORTH)&&joined.getValue(EAST)&&!joined.getValue(WEST),"Keep trim against a different insert");
        var turned=joined.rotate(Rotation.CLOCKWISE_90);
        h.assertTrue(turned.getValue(EAST)&&turned.getValue(SOUTH),"Quarter turn");
        h.assertTrue(joined.mirror(Mirror.LEFT_RIGHT).getValue(SOUTH),"Flip");
        h.assertTrue(joined.propagatesSkylightDown()&&joined.getCollisionShape(l,p).max(Direction.Axis.Y)==1,"Walkable daylight");
        l.removeBlock(p.east(),false);
        h.assertFalse(l.getBlockState(p).getValue(EAST),"Cap a cut edge");
        h.succeed();
    }

    @GameTest public void windowsJoinAcrossFaces(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);
        var s=part("view",Direction.NORTH);
        var cw=(BooleanProperty)s.getBlock().getStateDefinition().getProperty("clockwise");
        l.setBlockAndUpdate(p,s);
        l.setBlockAndUpdate(p.east(),part("view",Direction.SOUTH));
        l.setBlockAndUpdate(p.above(),s);
        h.assertTrue(l.getBlockState(p).getValue(cw) && l.getBlockState(p).getValue(UP),"One continuous window");
        l.setBlockAndUpdate(p.east(),part("view",Direction.WEST));
        h.assertFalse(l.getBlockState(p).getValue(cw),"Return at a corner");
        h.succeed();
    }

    @GameTest public void transomReallyClearsItsOpening(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);
        var player=h.makeMockServerPlayerInLevel();player.setGameMode(GameType.SURVIVAL);
        var hit=new BlockHitResult(Vec3.atCenterOf(p),Direction.WEST,p,false);
        l.setBlockAndUpdate(p,part("vent",Direction.WEST));
        l.setBlockAndUpdate(p.below(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        var opened=l.getBlockState(p);
        h.assertTrue(opened.getValue(OPEN)&&opened.getCollisionShape(l,p).min(Direction.Axis.Y)==.75,"Space below header");
        h.assertTrue(opened.getCollisionShape(l,p).min(Direction.Axis.X)>.3,"Header turns with frame");
        l.removeBlock(p.below(),false);
        h.assertFalse(l.getBlockState(p).getValue(OPEN),"Shut on falling edge");
        l.getBlockState(p).useWithoutItem(l,player,hit);
        h.assertTrue(l.getBlockState(p).getValue(OPEN),"Hand latch");
        h.succeed();
    }

    @GameTest public void dispatchNumberAndDoor(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);
        var player=h.makeMockServerPlayerInLevel();player.setGameMode(GameType.SURVIVAL);
        var hit=new BlockHitResult(Vec3.atCenterOf(p),Direction.SOUTH,p,false);
        l.setBlockAndUpdate(p,part("number",Direction.SOUTH));
        for(int i=1;i<=13;i++){
            var s=l.getBlockState(p);
            h.assertTrue(s.getAnalogOutputSignal(l,p,Direction.SOUTH)==1+(i-1)%12,"Read bay "+i);
            s.useWithoutItem(l,player,hit);
        }
        player.setShiftKeyDown(true);
        l.getBlockState(p).useWithoutItem(l,player,hit);
        h.assertTrue(l.getBlockState(p).getAnalogOutputSignal(l,p,Direction.SOUTH)==1,"Step backwards");
        var door=part("door",Direction.NORTH);
        h.assertTrue(Block.getDrops(door,l,p,null).size()==1,"One door");
        h.assertTrue(Block.getDrops(door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),l,p,null).isEmpty(),"No duplicate");
        l.setBlockAndUpdate(p.below(),Blocks.STONE.defaultBlockState());
        l.setBlockAndUpdate(p,door);
        l.setBlockAndUpdate(p.above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        player.setShiftKeyDown(false);
        l.getBlockState(p).useWithoutItem(l,player,hit);
        h.assertTrue(l.getBlockState(p.above()).getValue(OPEN),"Glass door opens by hand");
        h.succeed();
    }
}
