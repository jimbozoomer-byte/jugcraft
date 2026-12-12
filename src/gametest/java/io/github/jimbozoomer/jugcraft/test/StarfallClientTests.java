package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.StarfallScreen;
import io.github.jimbozoomer.jugcraft.concordance.sky.FallingStars;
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

public class StarfallClientTests implements FabricClientGameTest {
    private static final BlockPos BASIN=new BlockPos(8,247,16);
    private static void set(ServerLevel l,int x,int y,int z,String key) {
        var state=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("starfall_"+key)).defaultBlockState();
        if(state.isAir())throw new AssertionError(key);
        var facing=BlockStateProperties.HORIZONTAL_FACING;
        if(state.hasProperty(facing))state=state.setValue(facing,Direction.SOUTH);
        l.setBlockAndUpdate(new BlockPos(x,y,z),state);
    }
    private static void gallery(ServerLevel l) {
        for(int x=-1;x<=17;x++)for(int z=1;z<=12;z++) {
            set(l,x,246,z,(x+z)%2==0?"ivory":"basalt");
            set(l,x,253,z,"basalt");
            if(x==-1||x==17||z==1) {
                for(int y=247;y<=252;y++)set(l,x,y,z,y==247||y==252?"peacock":"basalt");
            }
        }
        String[] colors={"glacier","rose","aurora","violet","honey","pearl"};
        for(int x=0;x<17;x+=2) {
            for(int y=247;y<=252;y++)set(l,x,y,3,"column_"+(y==247?"foot":y==252?"head":"shaft"));
            if(x%4==0)set(l,x,251,4,"drop_honey");
        }
        for(var s:FallingStars.Shower.values()) {
            int x=1+2*s.ordinal();
            set(l,x,249,2,"print_"+s.id);
            set(l,x,247,4,"plinth");
            set(l,x,248,4,"sample_"+s.id);
            set(l,x,246,5,"mosaic_"+s.id);
            set(l,x,251,2,"lamp_"+colors[s.ordinal()%6]);
            set(l,x,250,2,"ashlar_slab");
        }
        for(int i=0;i<6;i++) {
            int z=4+i;
            for(int y=248;y<=251;y++) {
                set(l,-1,y,z,"glass_"+colors[i/2]);
                set(l,17,y,z,"glass_"+colors[3+i/2]+"_pane");
            }
        }
        for(int x=3;x<=6;x++)set(l,x,247,9,x==3||x==6?"cabinet":"table");
        set(l,3,248,9,"scope");set(l,4,248,9,"logbook");
        set(l,5,248,9,"loupe");set(l,6,248,9,"moon_lamp");set(l,5,247,10,"stool");
        set(l,8,252,7,"chandelier");set(l,8,247,7,"plinth");set(l,8,248,7,"orrery");
        for(int x=11;x<=13;x++)set(l,x,247,9,"cabinet");
        set(l,11,248,9,"iron");set(l,12,248,9,"dial");set(l,13,248,9,"glass");
        for(int x=4;x<=12;x++)for(int z=13;z<=20;z++)
            set(l,x,246,z,(x==4||x==12||z==20)?"peacock":"ashlar");
        set(l,8,247,16,"basin");
        for(int x:new int[]{4,12})for(int z:new int[]{13,20}) {
            set(l,x,247,z,"column_foot");set(l,x,248,z,"lamp_glacier");
        }
    }

    private static void open(ServerLevel l) {
        var p=l.players().getFirst();
        l.getBlockState(BASIN).useWithoutItem(l,p,new BlockHitResult(Vec3.atCenterOf(BASIN),Direction.SOUTH,BASIN,false));
    }
    @Override public void runTest(ClientGameTestContext c) {
        c.runOnClient(mc->{
            int count=0;
            for(var id:BuiltInRegistries.BLOCK.keySet()) {
                if(!id.getNamespace().equals("jugcraft")||!id.getPath().startsWith("starfall_"))continue;
                count++;
                for(var state:BuiltInRegistries.BLOCK.getValue(id).getStateDefinition().getPossibleStates()) {
                    var parts=new ArrayList<BlockStateModelPart>();
                    mc.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0),parts);
                    if(parts.isEmpty())throw new AssertionError(state);
                }
            }
            if(count<77)throw new AssertionError("Missing starfall pieces");
        });
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 8.5 247 19.5 180 20");
            world.getConnection().waitForChunksRender();
            host.runCommand("weather clear");
            host.runCommand("fill -18 246 -18 34 246 34 minecraft:snow_block");
            host.runOnServer(s->gallery(s.overworld()));
            host.runCommand("gamemode creative @p");
            for(int day=0;day<8;day++) {
                host.runCommand("time set "+(day*24000+16000));
                host.runCommand("tp @p 8.5 247 19.5 180 20");
                c.waitTicks(12);
                host.runOnServer(s->open(s.overworld()));
                c.waitFor(mc->mc.gui.screen() instanceof StarfallScreen);
                c.waitTicks(3);
                if(day==0||day==4||day==7)c.takeScreenshot("starfall_chart_"+day);
                c.runOnClient(mc->{
                    var watch=mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                            .filter(b->b.getMessage().getString().startsWith("Watch")).findFirst().orElseThrow();
                    if(!watch.active)throw new AssertionError("Watch should be available");
                    watch.onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
                });
                if(day==0) {
                    c.waitTicks(8);
                    host.runCommand("tp @p 8.5 247 19.5 206 -36");
                    c.getInput().pressKey(o->o.keyToggleGui);
                    try {
                        c.waitTicks(61);
                        c.takeScreenshot("starfall_streak");
                        host.runCommand("tp @p 8.5 247 19.5 185 -6");
                        c.waitTicks(25);
                        c.takeScreenshot("starfall_landing");
                    } finally {
                        c.getInput().pressKey(o->o.keyToggleGui);
                    }
                    c.waitTicks(21);
                } else c.waitTicks(115);
                final int expected=(1<<(day+1))-1;
                host.runOnServer(s->{
                    var p=s.overworld().players().getFirst();
                    if(FallingStars.album(p).mask()!=expected)throw new AssertionError("Missing observation "+expected+" got "+FallingStars.album(p));
                    int reward=p.getInventory().countItem(FallingStars.stack("orrery",1).getItem());
                    if(reward!=(expected==255?1:0))throw new AssertionError("Collection trophy count "+reward);
                });
            }
            host.runOnServer(s->open(s.overworld()));
            c.waitFor(mc->mc.gui.screen() instanceof StarfallScreen);
            c.waitTicks(4);
            c.takeScreenshot("starfall_complete");
            c.runOnClient(mc->mc.gui.screen().onClose());
            host.runCommand("time set 4000");
            host.runCommand("gamemode spectator @p");
            int fov=c.computeOnClient(mc->mc.options.fov().get());
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                c.runOnClient(mc->mc.options.fov().set(48));
                String[][] shots={
                    {"museum","10.8 249.37 13.6 162 13"},
                    {"collection","10.7 248.37 7.5 149 12"},
                    {"desk","6.5 247.72 12.9 156 15"},
                    {"glass","3.2 248.8 8.2 110 3"},
                    {"orrery","9.43 247.63 9.31 153 23"},
                    {"basin","9.7 247.42 18.95 158 29"}
                };
                for(var shot:shots) {
                    host.runCommand("tp @p "+shot[1]);
                    c.waitTicks(12);
                    world.getConnection().waitForChunksRender();
                    c.takeScreenshot("starfall_"+shot[0]);
                }
            } finally {
                c.getInput().pressKey(o->o.keyToggleGui);
                c.runOnClient(mc->mc.options.fov().set(fov));
            }
        }
    }
}
