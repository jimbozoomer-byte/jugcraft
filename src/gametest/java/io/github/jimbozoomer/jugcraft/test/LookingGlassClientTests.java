package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class LookingGlassClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try(var session=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()){
            var host=session.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 9.58 149.12 12.42 164 4");
            session.getConnection().waitForChunksRender();
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("fill -2 147 3 18 155 7 minecraft:white_terracotta");
            host.runCommand("fill -2 149 7 18 149 7 minecraft:stripped_spruce_log");
            host.runCommand("fill -2 148 8 18 148 16 minecraft:spruce_planks");
            host.runCommand("fill -2 149 8 18 149 8 minecraft:dark_oak_slab");
            c.getInput().pressKey(o->o.keyToggleGui);
            c.runOnClient(mc->mc.options.fov().set(34));
            for(String key:"gilt lily ribbon rime tide abbey walnut holly".split(" ")){
                host.runOnServer(s->{
                    var level=s.overworld();
                    for(int i=-1;i<=1;i++){
                        var pos=new BlockPos(8+i,150,8);
                        String id="vanity_"+key+(i==0?"_mirror":"_sconce");
                        var b=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
                        if(b==Blocks.AIR)throw new AssertionError(id);
                        var state=b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
                        if(!state.canSurvive(level,pos) || (state.getLightEmission()>0)!=(i!=0)) throw new AssertionError(id);
                        level.setBlockAndUpdate(pos,state);
                    }
                });
                c.waitTicks(5);
                session.getConnection().waitForChunksRender();
                c.takeScreenshot("glass_"+key);
            }
        }
    }
}
