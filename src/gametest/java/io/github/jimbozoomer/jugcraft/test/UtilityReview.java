package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;

public final class UtilityReview implements FabricClientGameTest {
    static final BlockPos P=new BlockPos(0,130,0);
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); }
    static void press(ClientGameTestContext c,String label) {
        c.runOnClient(mc->{
            var key=mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(b->b.visible && b.active && b.getMessage().getString().toLowerCase(java.util.Locale.ROOT)
                            .contains(label.toLowerCase(java.util.Locale.ROOT)))
                    .min(java.util.Comparator.comparingInt(b->b.getMessage().getString().length()))
                    .orElseThrow(()->new AssertionError("Missing button "+label));
            key.onPress(new KeyEvent(257,0,0));
        });
        c.waitTicks(7);
    }
    static void shot(ClientGameTestContext c,String name) {
        c.runOnClient(mc->{mc.gui.toastManager().clear();mc.gui.hud.getChat().clearMessages(true);});
        c.waitTicks(4);
        c.takeScreenshot("utility_"+name);
    }
    static void use(ClientGameTestContext c,BlockPos at) {
        use(c,at,.5);
    }
    static void use(ClientGameTestContext c,BlockPos at,double south) {
        c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at).add(0,0,south),Direction.SOUTH,at,false)));
        c.waitTicks(15);
    }
    static void close(ClientGameTestContext c) {
        c.runOnClient(mc->mc.gui.screen().onClose());
        c.waitTicks(6);
    }
    static void photo(ClientGameTestContext c,TestSingleplayerContext w,String name,String view) {
        w.getServer().runCommand("tp @p "+view);
        c.waitTicks(12);
        w.getConnection().waitForChunksRender();
        shot(c,name);
    }
    private static void gallery(ClientGameTestContext c,TestSingleplayerContext w) {
        var server=w.getServer();
        server.runCommand("fill -8 130 -6 8 141 6 air");
        server.runCommand("fill -8 129 -6 8 129 6 jugcraft:millworks_tread");
        server.runCommand("fill -16 129 -12 16 129 12 jugcraft:millworks_tread");
        server.runCommand("fill -16 130 -2 16 139 -2 bricks");
        server.runCommand("fill -16 130 -8 16 138 -7 polished_deepslate");
        server.runCommand("fill -16 130 -2 -9 139 12 bricks");
        server.runCommand("fill 9 130 -2 16 139 12 bricks");
        server.runCommand("fill -8 130 -2 8 130 -2 polished_deepslate");
        for(int x=-7;x<=7;x+=2) {
            server.runCommand("fill "+x+" 130 -2 "+x+" 135 -2 jugcraft:millworks_beam");
            server.runCommand("setblock "+x+" 132 -1 lantern");
            server.runCommand("setblock "+x+" 131 -1 polished_blackstone");
        }
        for(int x=-2;x<=2;x+=2) {
            server.runCommand("fill "+x+" 132 -2 "+x+" 134 -2 light_blue_stained_glass");
            server.runCommand("setblock "+x+" 130 0 jugcraft:fluid_tank");
            server.runCommand("setblock "+x+" 131 0 jugcraft:"+(x<0?"electric_pump":x>0?"jimta_factory_pump":"heavy_pump"));
        }
        server.runCommand("gamemode spectator @p");
        c.getInput().pressKey(o->o.keyToggleGui);
        try {
            photo(c,w,"pumps","-0.1 131.03 3.78 189 19");
            photo(c,w,"cast","-2.62 130.55 1.92 218 20");
            photo(c,w,"heavy","1.72 130.62 1.96 140 22");
            photo(c,w,"tube","3.68 130.58 1.98 142 21");
            server.runOnServer(s->{
                var l=s.overworld();
                for(int x=-2;x<=2;x+=2) {
                    var at=new BlockPos(x,131,0);
                    var m=(ElectricPumpBlockEntity)l.getBlockEntity(at);
                    m.owner=s.getPlayerList().getPlayers().getFirst().getUUID();
                    m.energy().setAmount(m.tier().energyCapacity());
                    var source=(FluidTankBlockEntity)l.getBlockEntity(at.below());
                    UtilityGameTests.fill(source,FluidVariant.of(Fluids.WATER),source.storage.getCapacity());
                    l.setBlockAndUpdate(at.above(),JugcraftFluids.GLASS_TANK.defaultBlockState());
                }
            });
            photo(c,w,"working","-3.25 130.58 3.52 229 10");
            server.runCommand("setblock -2 130 0 air");
            server.runCommand("fill -4 126 -1 -1 129 2 air");
            photo(c,w,"intake","-2.35 128.12 1.55 216 -55");
        } finally {c.getInput().pressKey(o->o.keyToggleGui);}
    }
    @Override public void runTest(ClientGameTestContext c) {
        try(var w=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var server=w.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("fill -8 129 -8 8 129 8 minecraft:stone_bricks");
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runOnServer(s->{
                var l=s.overworld();
                s.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                l.setBlockAndUpdate(P,JugcraftFluids.ELECTRIC_PUMP.defaultBlockState());
                l.setBlockAndUpdate(P.below(),Blocks.WATER.defaultBlockState());
                l.setBlockAndUpdate(P.above(),JugcraftFluids.GLASS_TANK.defaultBlockState());
                var tank=(FluidTankBlockEntity)l.getBlockEntity(P.above());
                UtilityGameTests.fill(tank,FluidVariant.of(Fluids.WATER),tank.storage.getCapacity());
                ((ElectricPumpBlockEntity)l.getBlockEntity(P)).energy().setAmount(4000);
            });
            w.getConnection().waitForChunksRender();
            c.waitTicks(50);
            use(c,P);
            c.waitForScreen(LineMeterScreen.class);
            c.runOnClient(mc->check(((LineMeter)mc.player.containerMenu).latest().state().getString().contains("full"),"Full receiver identified"));
            shot(c,"full");
            server.runOnServer(s->{
                var l=s.overworld();
                l.setBlockAndUpdate(P.east(),JugcraftFluids.BRONZE_FLUID_PIPE.defaultBlockState());
                l.setBlockAndUpdate(P.east(2),JugcraftFluids.STEEL_FLUID_PIPE.defaultBlockState());
                l.setBlockAndUpdate(P.east(3),JugcraftFluids.GLASS_TANK.defaultBlockState());
                var t=(FluidTankBlockEntity)l.getBlockEntity(P.east(3));
                UtilityGameTests.fill(t,FluidVariant.of(Fluids.LAVA),FluidConstants.BUCKET);
            });
            press(c,"Connections");
            press(c,"East");
            press(c,"Fluid");
            press(c,"Pin route");
            shot(c,"trace");
            press(c,"Refresh");
            press(c,"Unpin");
            press(c,"Pin route");
            close(c);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics.DEBUGGER));
            });
            server.runCommand("tp @p 2.0 130 5.4 180 13");
            c.waitTicks(20);
            c.runOnClient(mc->mc.gui.hud.getChat().clearMessages(true));
            shot(c,"trail");
            server.runOnServer(s->{
                var l=s.overworld();
                s.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                for(int i=1;i<=3;i++)l.setBlockAndUpdate(P.east(i),Blocks.AIR.defaultBlockState());
            });
            server.runCommand("tp @p 0.5 130 3.5 180 20");
            c.waitTicks(16);
            use(c,P);
            c.waitForScreen(LineMeterScreen.class);
            press(c,"Paused");
            press(c,"Up On");
            press(c,"Intake open");
            shot(c,"paused");
            server.runOnServer(s->{
                var l=s.overworld();
                var pump=(ElectricPumpBlockEntity)l.getBlockEntity(P);
                var ctl=pump.control();
                check(ctl.drain() && !ctl.sends(Direction.UP) && ctl.mode()==PumpControl.Mode.STOP,"All three controls reached server");
                l.setBlockAndUpdate(P.east(),JugcraftFluids.FLUID_TANK.defaultBlockState());
            });
            press(c,"Always");
            c.waitTicks(50);
            c.runOnClient(mc->check(((LineMeter)mc.player.containerMenu).latest().state().getString().equals("Drained"),"Live drain complete"));
            press(c,"Sent here");
            press(c,"East");
            shot(c,"delivered");
            press(c,"History");
            shot(c,"history");
            press(c,"Build guide");
            c.waitForScreen(LinePlans.class);
            shot(c,"guide");
            close(c);
            server.runOnServer(s->{
                var l=s.overworld();
                for(int i=1;i<=6;i++) {
                    var at=P.above().above(i);
                    l.setBlockAndUpdate(at,JugcraftFluids.GLASS_TANK.defaultBlockState());
                    UtilityGameTests.fill((FluidTankBlockEntity)l.getBlockEntity(at),FluidVariant.of(Fluids.WATER),i*FluidConstants.BUCKET);
                }
            });
            use(c,P.above());
            c.waitForScreen(LineMeterScreen.class);
            shot(c,"bank");
            press(c,">");
            shot(c,"upper");
            server.runCommand("setblock 0 132 0 minecraft:air");
            c.waitTicks(16);
            c.runOnClient(mc->check(((LineStation.Bank)((LineMeter)mc.player.containerMenu).latest().station()).cells().size()==1,"Live split"));
            close(c);
            server.runOnServer(s->{
                var l=s.overworld();
                l.setBlockAndUpdate(P,JugcraftFluids.JIMTA_PUMP.defaultBlockState());
            });
            use(c,P);
            c.waitForScreen(LineMeterScreen.class);
            server.runOnServer(s->check(((ElectricPumpBlockEntity)s.overworld().getBlockEntity(P)).owner==null,"Observation alone never binds"));
            press(c,"Bind to me");
            server.runOnServer(s->check(s.getPlayerList().getPlayers().getFirst().getUUID().equals(
                    ((ElectricPumpBlockEntity)s.overworld().getBlockEntity(P)).owner),"Explicit operator binding"));
            server.runCommand("setblock 0 130 0 minecraft:air");
            c.waitTicks(15);
            c.runOnClient(mc->check(mc.gui.screen()==null,"Replacing controller closes panel"));
            server.runOnServer(s->{
                var l=s.overworld();
                l.setBlockAndUpdate(P,JugcraftMachines.MACHINES.get(MachineKind.BATTERY_BOX).defaultBlockState()
                        .setValue(MachineBlock.FACING,Direction.EAST));
                var m=(MachineBlockEntity)l.getBlockEntity(P);
                m.clickBatteryButton(21);
                var e=(io.github.jimbozoomer.jugcraft.energy.BatteryEnergyStorage)m.energyFor(null);
                e.setAmount(40000);e.tickPolicy();e.setAmount(52000);
            });
            use(c,P);
            c.waitForScreen(MachineScreen.class);
            shot(c,"reserve");
            server.runOnServer(s->{
                var m=(MachineBlockEntity)s.overworld().getBlockEntity(P);
                var e=(io.github.jimbozoomer.jugcraft.energy.BatteryEnergyStorage)m.energyFor(null);
                e.setAmount(60000);e.tickPolicy();e.setAmount(52000);
            });
            c.waitTicks(12);
            press(c,"Out 100");
            shot(c,"ready");
            close(c);
            gallery(c,w);
        }
    }
}
