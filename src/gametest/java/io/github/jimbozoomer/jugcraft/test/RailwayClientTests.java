package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.train.Railway;
import io.github.jimbozoomer.jugcraft.client.StationBoardScreen;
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

public class RailwayClientTests implements FabricClientGameTest {
    private static void set(ServerLevel l,int x,int y,int z,String key) {
        var state=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("railway_"+key)).defaultBlockState();
        if(state.isAir()) throw new AssertionError(key);
        var facing=BlockStateProperties.HORIZONTAL_FACING;
        if(state.hasProperty(facing)) state=state.setValue(facing,Direction.SOUTH);
        l.setBlockAndUpdate(new BlockPos(x,y,z),state);
    }

    private static final BlockPos BED=new BlockPos(9,246,10);
    private static final BlockPos BOARD=new BlockPos(9,247,7);

    private static void platform(ServerLevel l) {
        for(int x=-3;x<=21;x++) {
            for(int z=1;z<=8;z++) set(l,x,246,z,z==8?"edge":"slate");
            for(int z=9;z<=12;z++) l.setBlockAndUpdate(new BlockPos(x,246,z),Blocks.GRAVEL.defaultBlockState());
            if(x==9)set(l,x,246,10,"station_bed");
            l.setBlockAndUpdate(new BlockPos(x,247,10),Blocks.RAIL.defaultBlockState());
            for(int y=247;y<=251;y++)set(l,x,y,2,y==247?"green":y==251?"red":"cream");
            for(int z=2;z<=7;z++)set(l,x,251,z,"roof");
        }
        for(int x:new int[]{0,5,12,18}) {
            for(int y=247;y<250;y++)set(l,x,y,6,"column");
            set(l,x,250,6,"truss");
            set(l,x,250,7,"pendant");
        }
        for(int x=6;x<=8;x++) {
            set(l,x,247,4,"counter");
            set(l,x,247,3,"green");
        }
        set(l,7,248,4,"grille"); set(l,6,248,4,"tickets"); set(l,8,248,4,"desk_bell");
        set(l,7,250,4,"clock"); set(l,10,247,4,"news"); set(l,9,247,7,"board");
        set(l,9,250,6,"sign_1"); set(l,15,250,6,"sign_exit");
        set(l,13,247,4,"postbox"); set(l,14,247,4,"sacks"); set(l,15,247,4,"cases");
        set(l,14,247,6,"trolley"); set(l,16,247,4,"parcels");
        set(l,2,249,3,"poster_alpine"); set(l,3,249,3,"poster_harbor");
        set(l,14,249,3,"poster_express"); set(l,15,249,3,"poster_hollow");
        for(int x=1;x<=4;x++)set(l,x,247,4,"bench");
        set(l,5,247,4,"suitcase"); set(l,4,247,6,"cases");
        set(l,9,247,11,"signal");
        for(int x=-3;x<=21;x++) {
            for(int z=2;z<=7;z++) l.setBlockAndUpdate(new BlockPos(x,252,z),Blocks.SNOW_BLOCK.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(x,251,8),Blocks.DARK_OAK_SLAB.defaultBlockState());
            if(x%6==0 || x==8 || x==5)
                for(int y=247;y<=250;y++)l.setBlockAndUpdate(new BlockPos(x,y,2),Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
            if(x==0 || x==4 || x==10 || x==16 || x==18)
                for(int y=248;y<=249;y++)l.setBlockAndUpdate(new BlockPos(x,y,2),Blocks.GLASS.defaultBlockState());
        }
        for(int x=5;x<=9;x++) {
            for(int y=247;y<=250;y++) {
                if(x==5 || x==9 || y==250)set(l,x,y,3,"green");
                else if(y==249)set(l,x,y,3,"red");
            }
        }
        for(int x=-12;x<=28;x+=3) {
            int top=255+Math.floorMod(x,5);
            for(int y=246;y<=top;y++) {
                l.setBlockAndUpdate(new BlockPos(x,y,-4),Blocks.SPRUCE_LOG.defaultBlockState());
                int r=Math.min(3,(top-y+1)/2);
                if(y<249 || (top-y)%3==1)continue;
                for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++)if(Math.abs(i)+Math.abs(j)<=r+1) {
                    if(i==0 && j==0) continue;
                    l.setBlockAndUpdate(new BlockPos(x+i,y,-4+j),Blocks.SPRUCE_LEAVES.defaultBlockState()
                            .setValue(BlockStateProperties.PERSISTENT,true));
                    l.setBlockAndUpdate(new BlockPos(x+i,y+1,-4+j),Blocks.SNOW.defaultBlockState());
                }
            }
        }
        for(int x:new int[]{1,4,10,13,16})set(l,x,250,4,"pendant");
    }

    private static void press(net.minecraft.client.gui.screens.Screen s,String label) {
        var button=s.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.getMessage().getString().equals(label)).findFirst().orElseThrow();
        if(!button.active)throw new AssertionError("Disabled "+label);
        button.onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
    }

    @Override public void runTest(ClientGameTestContext c) {
        c.runOnClient(mc->{
            int count=0;
            for(var id:BuiltInRegistries.BLOCK.keySet()) {
                if(!id.getNamespace().equals("jugcraft") || !id.getPath().startsWith("railway_")) continue;
                count++;
                var block=BuiltInRegistries.BLOCK.getValue(id);
                for(var state:block.getStateDefinition().getPossibleStates()) {
                    var parts=new ArrayList<BlockStateModelPart>();
                    mc.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0),parts);
                    if(parts.isEmpty()) throw new AssertionError(state);
                }
            }
            if(count<47) throw new AssertionError("Missing station pieces");
        });
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList()) if(p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 9.5 247 8.85 180 31");
            world.getConnection().waitForChunksRender();
            host.runCommand("weather clear");
            host.runCommand("time set 5200");
            host.runCommand("fill -18 245 -18 34 245 34 minecraft:snow_block");
            host.runOnServer(s->platform(s.overworld()));
            host.runCommand("tp @p 9.5 247 8.85 180 31");
            host.runCommand("gamemode creative @p");
            c.waitTicks(30);
            host.runOnServer(s->{
                var l=s.overworld();
                var p=l.players().getFirst();
                if(!p.isWithinBlockInteractionRange(BOARD,0)||!BOARD.equals(((BlockHitResult)p.pick(p.blockInteractionRange(),1,false)).getBlockPos())) throw new AssertionError("Sight from "+p.position()+" to "+p.pick(p.blockInteractionRange(),1,false));
                if(l.getBlockState(BOARD).getValue(Railway.ASPECT)!=1)throw new AssertionError("Clear aspect");
                l.getBlockState(BOARD).useWithoutItem(l,p,new BlockHitResult(Vec3.atCenterOf(BOARD),Direction.SOUTH,BOARD,false));
            });
            c.waitFor(mc->mc.gui.screen() instanceof StationBoardScreen);
            c.runOnClient(mc->{
                var screen=mc.gui.screen();
                screen.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                        .map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("Meridian Central");
                press(screen,"On demand");
                press(screen,"Every 1 hour");
                press(screen,"+15");
            });
            c.waitTicks(5);
            c.takeScreenshot("rail_departures");
            c.runOnClient(mc->press(mc.gui.screen(),"Save timetable"));
            c.waitTicks(12);
            host.runOnServer(s->{
                var stop=(Railway.Stop)s.overworld().getBlockEntity(BED);
                if(!stop.plan().equals(new Railway.Plan("Meridian Central",10,2,25))) throw new AssertionError("Network edit "+stop.plan());
            });
            host.runCommand("gamemode spectator @p");
            host.runOnServer(s->{
                var l=s.overworld();
                var engine=new io.github.jimbozoomer.jugcraft.train.Locomotive(
                        io.github.jimbozoomer.jugcraft.train.JugcraftTrains.LOCOMOTIVE,l);
                engine.place(io.github.jimbozoomer.jugcraft.train.TrackPoint.onRail(l,new BlockPos(3,247,10),new Vec3(1,0,0)));
                l.addFreshEntity(engine);
            });
            int fov=c.computeOnClient(mc->mc.options.fov().get());
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                c.runOnClient(mc->mc.options.fov().set(48));
                String[][] shots={
                    {"platform","15.9 250.02 18.7 151 14"},
                    {"arrival","8.7 247.88 14.41 140 11"},
                    {"booking","8.1 247.38 7.96 166 5"},
                    {"waiting","3.9 247.27 7.39 158 11"},
                    {"mail","16.8 247.62 9.05 158 14"}
                };
                for(var shot:shots) {
                    host.runCommand("tp @p "+shot[1]);
                    c.waitTicks(12);
                    world.getConnection().waitForChunksRender();
                    c.takeScreenshot("rail_"+shot[0]);
                }
            } finally {
                c.getInput().pressKey(o->o.keyToggleGui);
                c.runOnClient(mc->mc.options.fov().set(fov));
            }
        }
    }
}
