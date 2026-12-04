package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.styx.GardenLesson;
import io.github.jimbozoomer.jugcraft.styx.JugcraftStyx;
import io.github.jimbozoomer.jugcraft.styx.StyxFlowerBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.block.Blocks;

public class VesperGameTests {
    @GameTest public void readEveryStageAndDirection(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,1,2));
        var reader=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("vesper_reader")).defaultBlockState();
        for (Direction d:Direction.Plane.HORIZONTAL) {
            var plant=pos.relative(d.getOpposite());
            var state=reader.setValue(GardenLesson.Reader.FACING,d);
            l.setBlockAndUpdate(pos,state);
            l.setBlockAndUpdate(plant.below(),Blocks.DIRT.defaultBlockState());
            l.removeBlock(plant,false);
            h.assertTrue(key(GardenLesson.Reader.read(l,pos,state)).equals("vesper.jugcraft.behind"),"Missing plant");
            for(var flower:JugcraftStyx.FLOWERS.values()) {
                if(flower instanceof StyxFlowerBlock) {
                    for(int stage=0;stage<=2;stage++) {
                        var f=flower.defaultBlockState().setValue(StyxFlowerBlock.AGE,stage);
                        l.setBlockAndUpdate(plant,f);
                        var text=GardenLesson.Reader.read(l,pos,state);
                        h.assertTrue(key(text).equals(stage==2?"vesper.jugcraft.mature":"vesper.jugcraft.growing"),"Wrong stage");
                        h.assertTrue(l.getBlockState(plant)==f,"Reading changed the flower");
                    }
                } else {
                    l.setBlock(plant,flower.defaultBlockState(),2);
                    h.assertTrue(key(GardenLesson.Reader.read(l,pos,state)).equals("vesper.jugcraft.tall"),"Tall plant");
                }
            }
        }
        h.succeed();
    }

    private static String key(net.minecraft.network.chat.Component text) {
        return ((TranslatableContents)text.getContents()).getKey();
    }
}
