package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.train.*;
import io.github.jimbozoomer.jugcraft.client.RailBenderScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

public class RailBenderClientTests implements FabricClientGameTest {
    private static final BlockPos FIRST=new BlockPos(0,246,0);
    private void press(ClientGameTestContext c,String label) {
        c.runOnClient(mc->mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.active&&b.getMessage().getString().equals(label)).findFirst().orElseThrow()
                .onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0)));
    }
    private void bed(ServerLevel l) {
        for(int x=-4;x<=22;x++)for(int z=-14;z<=12;z++) {
            double radius=Math.hypot(x-8.5,z+.5);
            double d=z<0?Math.abs(x):x>=9?Math.abs(z-8):Math.abs(radius-8.5);
            if(d<1.85)l.setBlockAndUpdate(new BlockPos(x,245,z),Blocks.GRAVEL.defaultBlockState());
            else if(d<2.8)l.setBlockAndUpdate(new BlockPos(x,245,z),Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        for(int z=-13;z<0;z++)l.setBlockAndUpdate(FIRST.south(z),Blocks.RAIL.defaultBlockState());
        for(int x=9;x<22;x++)l.setBlockAndUpdate(FIRST.south(8).east(x),Blocks.RAIL.defaultBlockState());
        for(int[] v:new int[][]{{-3,-5},{-3,2},{0,8},{6,11},{14,11},{18,5}}) {
            var p=new BlockPos(v[0],246,v[1]);
            l.setBlockAndUpdate(p,Blocks.SPRUCE_LOG.defaultBlockState());
            l.setBlockAndUpdate(p.above(),Blocks.SPRUCE_FENCE.defaultBlockState());
            l.setBlockAndUpdate(p.above(2),Blocks.LANTERN.defaultBlockState());
        }
        for(int[] v:new int[][]{{-6,-8},{-8,-1},{-6,7},{-4,11},{4,16},{10,16},{18,15},{15,-5},{19,-1}}) {
            var p=new BlockPos(v[0],246,v[1]);
            for(int y=0;y<8;y++) {
                int r=y<2?0:(8-y)/2;
                for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)if(Math.abs(dx)+Math.abs(dz)<=r+1) {
                    var b=p.offset(dx,y,dz);
                    l.setBlockAndUpdate(b,dx==0&&dz==0&&y<7?Blocks.SPRUCE_LOG.defaultBlockState():
                            Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true));
                    if(Math.abs(dx)+Math.abs(dz)>=r)l.setBlockAndUpdate(b.above(),Blocks.SNOW.defaultBlockState());
                }
            }
        }
    }
    @Override public void runTest(ClientGameTestContext c) {
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            world.getConnection().waitForChunksRender();
            var host=world.getServer();
            host.runCommand("weather clear");
            host.runCommand("time set 11000");
            host.runCommand("fill -23 244 -22 32 244 26 minecraft:stone");
            host.runCommand("fill -23 245 -22 32 245 26 minecraft:snow_block");
            host.runOnServer(s->bed(s.overworld()));
            host.runCommand("setblock 2 246 5 minecraft:barrel");
            host.runCommand("gamemode creative @p");
            host.runCommand("item replace entity @p weapon.mainhand with jugcraft:rail_bender");
            host.runCommand("tp @p 0.5 246.07 -1.5 0 41");
            c.waitTicks(35);
            c.runOnClient(mc->{
                if(!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) || !hit.getBlockPos().equals(FIRST.below()))
                    throw new AssertionError("Aim from "+mc.player.position()+" with "+mc.player.getMainHandItem()+" hits "+mc.hitResult);
            });
            c.getInput().pressKey(o->o.keyUse);
            c.waitFor(mc->mc.gui.screen() instanceof RailBenderScreen);
            press(c,"Compact   5 × 5");
            c.waitTicks(9);
            c.takeScreenshot("bend_blocked");
            host.runCommand("setblock 2 246 5 minecraft:air");
            c.waitTicks(15);
            c.takeScreenshot("bend_ready");
            press(c,"Lay curve");
            c.waitFor(mc->mc.level.getBlockState(FIRST.east(8).south(8)).is(RailBender.RAIL));
            host.runCommand("gamemode spectator @p");
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                host.runCommand("tp @p 4.5 258 4.5 180 90");
                c.waitTicks(15);
                world.getConnection().waitForChunksRender();
                c.takeScreenshot("bend_plan");
                host.runCommand("tp @p 12 253 -2 47 32");
                c.waitTicks(15);
                c.takeScreenshot("bend_track");
                host.runOnServer(s->{
                    var l=s.overworld();
                    var start=TrackPoint.onRail(l,FIRST,new Vec3(0,0,1));
                    var engine=new Locomotive(JugcraftTrains.LOCOMOTIVE,l);
                    engine.place(start.move(l,10).point()); l.addFreshEntity(engine);
                    var coach=new PassengerCar(JugcraftTrains.PASSENGER_CAR,l);
                    coach.place(start.move(l,5.8).point()); l.addFreshEntity(coach);
                    var cargo=new CargoWagon(JugcraftTrains.CARGO_WAGON,l);
                    cargo.place(start.move(l,1.6).point()); l.addFreshEntity(cargo);
                });
                c.waitTicks(18);
                c.takeScreenshot("bend_train");
                host.runCommand("tp @p 12 249 3 52 12");
                c.waitTicks(15);
                c.takeScreenshot("bend_engine");
            } finally { c.getInput().pressKey(o->o.keyToggleGui); }
        }
    }
}
