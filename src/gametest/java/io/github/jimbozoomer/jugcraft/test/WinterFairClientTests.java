package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.WinterFairScreen;
import io.github.jimbozoomer.jugcraft.lineage.Line;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import java.util.ArrayList;
import java.util.Map;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Real desk, client submission, server awards, and a four-collection rendering fixture. */
public class WinterFairClientTests implements FabricClientGameTest {
    private static void place(ServerLevel l,int x,int y,int z,String name) {
        var state=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_"+name)).defaultBlockState();
        var facing=BlockStateProperties.HORIZONTAL_FACING;
        if(state.hasProperty(facing)) state=state.setValue(facing,Direction.SOUTH);
        var pos=new BlockPos(x,y,z);
        l.setBlockAndUpdate(pos,net.minecraft.world.level.block.Block.updateFromNeighbourShapes(state,l,pos));
    }

    @Override public void runTest(ClientGameTestContext c) {
        c.runOnClient(mc->{
            int found=0;
            for(var id:BuiltInRegistries.BLOCK.keySet()) {
                if(!id.getNamespace().equals("jugcraft") || !id.getPath().startsWith("fair_")) continue;
                found++;
                var b=BuiltInRegistries.BLOCK.getValue(id);
                for(var state:b.getStateDefinition().getPossibleStates()) {
                    var parts=new ArrayList<BlockStateModelPart>();
                    mc.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0),parts);
                    if(parts.isEmpty()) throw new AssertionError("Empty model "+state);
                }
            }
            if(found<60) throw new AssertionError("Missing fair furnishings");
        });
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList()) if(p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 8.5 247 11.5 180 22");
            world.getConnection().waitForChunksRender();
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("fill -9 245 -5 25 246 24 minecraft:spruce_planks");
            host.runCommand("fill -9 247 3 25 254 3 minecraft:stripped_birch_wood");
            host.runOnServer(s->{
                var l=s.overworld();
                place(l,8,247,8,"desk");
                place(l,7,247,8,"bell");
                place(l,9,247,8,"camera");
                var a=EntityTypes.COW.create(l,EntitySpawnReason.COMMAND);
                a.snapTo(8.5,247,6.5,0,0);
                a.setNoAi(true);
                a.setAttached(Lineage.LINE,Line.of(new int[]{4,4,4,4,5,4,4,5},Map.of(),"",2));
                l.addFreshEntity(a);
            });
            host.runCommand("gamemode survival @p");
            c.waitTicks(12);
            host.runOnServer(s->{
                var l=s.overworld();
                var at=new BlockPos(8,247,8);
                l.getBlockState(at).useWithoutItem(l,l.players().getFirst(),
                        new BlockHitResult(Vec3.atCenterOf(at),Direction.SOUTH,at,false));
            });
            c.waitFor(mc->mc.gui.screen() instanceof WinterFairScreen);
            c.waitTicks(5);
            c.takeScreenshot("fair_entry");
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(b->b.active && b.getMessage().getString().equals("Enter all four classes"))
                    .findFirst().orElseThrow().onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0)));
            c.waitFor(mc->mc.player.getInventory().countItem(BuiltInRegistries.ITEM.getValue(Jugcraft.id("fair_champion")))==1);
            c.waitTicks(6);
            c.takeScreenshot("fair_results");
            c.runOnClient(mc->mc.gui.screen().onClose());
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p -1.0 247.83 14 180 12");
            host.runCommand("fill -9 247 4 5 247 4 minecraft:dark_oak_planks");
            host.runCommand("fill -9 248 3 20 251 3 jugcraft:cottage_ivory_wainscot");
            host.runCommand("fill -9 251 3 20 251 4 minecraft:dark_oak_planks");
            host.runCommand("fill -9 252 3 20 252 3 minecraft:stripped_spruce_wood");
            host.runCommand("fill -9 247 4 -9 252 13 minecraft:stripped_spruce_wood");
            host.runCommand("fill 4 247 4 4 250 4 minecraft:stripped_spruce_wood");
            host.runCommand("fill -9 247 8 4 247 8 minecraft:brown_carpet");
            for(int post=-8;post<=4;post+=3) host.runCommand("fill "+post+" 247 3 "+post+" 250 3 minecraft:stripped_dark_oak_log");
            host.runOnServer(s->{
                var l=s.overworld();
                int x=-6;
                for(String a:new String[]{"hart","hedgehog","duck","snail"}) {
                    for(int i=-1;i<=1;i++) {
                        place(l,x+i,250,4,"bunting");
                        l.setBlockAndUpdate(new BlockPos(x+i,249,3),BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_"+a+"_weave")).defaultBlockState());
                    }
                    place(l,x,249,4,a+"_hanging");
                    place(l,x,248,4,a+"_toy");
                    place(l,x+1,248,4,a+"_lamp");
                    place(l,x-1,248,4,a+"_throws");
                    place(l,x-1,247,5,a+"_hamper");
                    place(l,x+1,247,5,a+"_stool");
                    for(int i=-1;i<2;i++) for(int z=6;z<=7;z++) place(l,x+i,247,z,a+"_rug");
                    x+=3;
                }
                for(int i=6;i<=10;i++) {
                    if(i==6 || i==10) {
                        for(int y=247;y<=248;y++) place(l,i,y,8,"pole");
                        place(l,i,250,8,"finial");
                    }
                    place(l,i,249,8,"canopy");
                    place(l,i,249,7,"canopy");
                    place(l,i,249,6,"canopy");
                }
                for(int i=0;i<4;i++) place(l,6+i,249,4,new String[]{"yield","vigour","fertility","hardiness"}[i]+"_rosette");
                for(int i=0;i<3;i++) place(l,11+i,247,7,"podium"+new int[]{2,1,3}[i]);
                place(l,5,247,8,"hay");
                place(l,5,248,8,"champion");
                place(l,11,247,9,"sheep");
                place(l,6,247,9,"treats");
                place(l,10,247,9,"scale");
            });
            c.getInput().pressKey(o->o.keyToggleGui);
            int old=c.computeOnClient(mc->mc.options.fov().get());
            try {
                c.runOnClient(mc->mc.options.fov().set(48));
                c.waitTicks(12);
                world.getConnection().waitForChunksRender();
                c.takeScreenshot("fair_textiles");
                host.runCommand("tp @p -4.6 247.5 8.94 161 13");
                c.runOnClient(mc->mc.options.fov().set(46));
                c.waitTicks(12);
                c.takeScreenshot("fair_hart");
                for(int i=1;i<=3;i++) {
                    host.runCommand("tp @p "+(-4.6+3*i)+" 247.5 8.94 161 13");
                    c.waitTicks(10);
                    c.takeScreenshot("fair_"+new String[]{"hart","hedgehog","duck","snail"}[i]);
                }
                host.runCommand("tp @p 10.9 247.76 14.55 161 10");
                c.waitTicks(12);
                c.takeScreenshot("fair_tent");
            } finally {
                c.runOnClient(mc->mc.options.fov().set(old));
                c.getInput().pressKey(o->o.keyToggleGui);
            }
        }
    }
}
