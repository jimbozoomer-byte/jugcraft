package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.Tideworks;
import io.github.jimbozoomer.jugcraft.client.TideAlmanacScreen;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TideworksClientTests implements FabricClientGameTest {
    private static void set(ServerLevel l,int x,int y,int z,String key) {
        var state=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("tidal_"+key)).defaultBlockState();
        if(state.isAir()) throw new AssertionError(key);
        var facing=BlockStateProperties.HORIZONTAL_FACING;
        if(state.hasProperty(facing)) state=state.setValue(facing,Direction.SOUTH);
        l.setBlockAndUpdate(new BlockPos(x,y,z),state);
    }

    private static void pier(ServerLevel l) {
        for(int x=3;x<=13;x++) for(int z=5;z<=10;z++) {
            if(x>=7 && x<=9 && z>=7 && z<=9) continue;
            l.setBlockAndUpdate(new BlockPos(x,246,z),Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        for(int x=3;x<=13;x++) {
            set(l,x,247,5,x%3==0?"boards_blue":"boards_green");
            l.setBlockAndUpdate(new BlockPos(x,248,5),Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(x,249,5),Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(x,250,5),Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        int x=4;
        for(String flag:new String[]{"pilot","diver","check","sun","cross","shoal"}) set(l,x++,249,6,"flag_"+flag);
        for(int i:new int[]{3,13}) {
            set(l,i,247,10,"post"); set(l,i,248,10,i==3?"starboard":"port");
            set(l,i,247,6,"bollard"); set(l,i,248,6,"leading");
        }
        set(l,8,247,8,"generator");
        set(l,7,247,6,"gauge");
        set(l,9,247,6,"bell");
        set(l,5,247,7,"capstan"); set(l,4,247,8,"pot"); set(l,5,247,9,"catch");
        set(l,6,247,9,"coil"); set(l,4,247,10,"cleat"); set(l,6,247,7,"boots");
        set(l,4,247,6,"pelican"); set(l,5,247,6,"glass");
        set(l,10,247,7,"drawers"); set(l,11,247,7,"chart"); set(l,12,247,7,"drawers");
        set(l,10,248,7,"globe"); set(l,12,248,7,"lighthouse"); set(l,11,247,8,"stool");
        set(l,12,249,6,"ring"); set(l,10,249,6,"floats");
        set(l,10,247,10,"gull"); set(l,12,247,10,"wheel");
        set(l,1,247,8,"buoy"); set(l,16,247,12,"buoy");
        if(!Tideworks.check(l,new BlockPos(8,247,8)).isEmpty()) throw new AssertionError("Pier intake");
    }

    @Override public void runTest(ClientGameTestContext c) {
        c.runOnClient(mc->{
            int count=0;
            for(var id:BuiltInRegistries.BLOCK.keySet()) {
                if(!id.getNamespace().equals("jugcraft") || !id.getPath().startsWith("tidal_")) continue;
                count++;
                var block=BuiltInRegistries.BLOCK.getValue(id);
                for(var state:block.getStateDefinition().getPossibleStates()) {
                    var parts=new ArrayList<BlockStateModelPart>();
                    mc.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0),parts);
                    if(parts.isEmpty()) throw new AssertionError(state);
                }
            }
            if(count<44) throw new AssertionError("Missing harbor pieces");
        });
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList()) if(p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 8.5 247 10.5 180 25");
            world.getConnection().waitForChunksRender();
            host.runCommand("weather clear");
            host.runCommand("time set 0");
            host.runCommand("fill -18 244 -18 34 244 34 minecraft:prismarine");
            host.runCommand("fill -18 245 -18 34 246 34 minecraft:water");
            host.runOnServer(s->pier(s.overworld()));
            c.waitTicks(26);
            host.runOnServer(s->{
                var l=s.overworld();
                var pos=new BlockPos(8,247,8);
                var lit=BlockStateProperties.LIT;
                if(!l.getBlockState(pos).getValue(lit) || !l.getBlockState(new BlockPos(9,247,6)).getValue(lit))
                    throw new AssertionError("Full moon dawn should run the rotor and light the bell");
                l.getBlockState(pos).useWithoutItem(l,l.players().getFirst(),
                        new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
            });
            c.waitFor(mc->mc.gui.screen() instanceof TideAlmanacScreen);
            c.waitTicks(5);
            c.takeScreenshot("tide_almanac");
            c.runOnClient(mc->{
                var button=mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                        .filter(b->b.getMessage().getString().equals("Day >")).findFirst().orElseThrow();
                button.onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
                button.onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
            });
            c.waitTicks(4);
            c.takeScreenshot("tide_quarter");
            c.runOnClient(mc->mc.gui.screen().onClose());
            host.runCommand("time set 6000");
            c.waitTicks(24);
            host.runOnServer(s->{
                if(s.overworld().getBlockState(new BlockPos(9,247,6)).getValue(BlockStateProperties.LIT))
                    throw new AssertionError("Bell must release its signal after high water");
            });
            int fov=c.computeOnClient(mc->mc.options.fov().get());
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                c.runOnClient(mc->mc.options.fov().set(48));
                String[][] shots={
                    {"pier","13 250.3 17.8 156 23"},
                    {"intake","9.9 247.28 11.3 154 24"},
                    {"catch","6.5 247.52 11.16 150 27"},
                    {"chart","12.6 247.56 10.4 160 17"},
                    {"instruments","8.48 247.31 9.43 180 21"}
                };
                for(var shot:shots) {
                    host.runCommand("tp @p "+shot[1]);
                    c.waitTicks(12);
                    world.getConnection().waitForChunksRender();
                    c.takeScreenshot("tide_"+shot[0]);
                }
            } finally {
                c.getInput().pressKey(o->o.keyToggleGui);
                c.runOnClient(mc->mc.options.fov().set(fov));
            }
        }
    }
}
