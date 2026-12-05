package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.machine.JugcraftMachines;
import io.github.jimbozoomer.jugcraft.machine.LargeMachineBlock;
import io.github.jimbozoomer.jugcraft.machine.MachineBlock;
import io.github.jimbozoomer.jugcraft.machine.MachineBlockEntity;
import io.github.jimbozoomer.jugcraft.machine.MachineKind;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import io.github.jimbozoomer.jugcraft.client.MachineRotors;
import java.util.List;

/** Render all four drives under real load, coast down and switch housings without restarting. */
public class FactoryDriveClientTests implements FabricClientGameTest {
    private static final MachineKind[] LINE = {MachineKind.CRUSHER, MachineKind.METAL_PRESS,
            MachineKind.WIRE_DRAWER, MachineKind.PULVERIZER};

    @Override
    public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder()
                .adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
            world.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            var server = world.getServer();
            server.runCommand("time set 1600");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("gamemode spectator @p");
            BlockPos p = c.computeOnClient(mc -> mc.player.blockPosition()).above(18);
            int x=p.getX(), y=p.getY(), z=p.getZ();
            server.runCommand("fill %d %d %d %d %d %d minecraft:polished_deepslate".formatted(x-15,y-1,z-10,x+31,y-1,z+13));
            server.runCommand("fill %d %d %d %d %d %d jugcraft:millworks_siding".formatted(x-15,y,z-5,x+31,y+6,z-5));
            for(int i=-12;i<=30;i+=5) {
                int bay=x+i;
                server.runCommand("fill %d %d %d %d %d %d jugcraft:millworks_kiln".formatted(bay,y,z-5,bay+4,y+7,z-5));
                server.runCommand("fill %d %d %d %d %d %d jugcraft:millworks_column".formatted(bay,y,z-4,bay,y+7,z-4));
                server.runCommand("fill %d %d %d %d %d %d jugcraft:millworks_sash".formatted(bay+1,y+2,z-5,bay+3,y+5,z-5));
                server.runCommand("setblock %d %d %d minecraft:lantern".formatted(bay,y+2,z-3));
                server.runCommand("setblock %d %d %d jugcraft:millworks_pier".formatted(bay,y+1,z-3));
                server.runCommand("setblock %d %d %d jugcraft:millworks_pier".formatted(bay,y,z-3));
                server.runCommand("fill %d %d %d %d %d %d jugcraft:millworks_tread".formatted(bay,y-1,z-2,bay+4,y-1,z+1));
                server.runCommand("fill %d %d %d %d %d %d jugcraft:millworks_beam".formatted(bay,y+6,z-4,bay+4,y+6,z-4));
            }
            server.runCommand("tp @p %d %d %d 180 15".formatted(x+8,y+3,z+10));
            server.runOnServer(s -> {
                var ore = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                        io.github.jimbozoomer.jugcraft.Jugcraft.id("tin_ore"));
                var items=List.of(ore, Items.COPPER_INGOT, Items.COPPER_INGOT, ore);
                for (int i=0;i<LINE.length;i++) {
                    running(s.overworld(),p.east(5*i),LINE[i],Direction.SOUTH,new ItemStack(items.get(i),64));
                }
                s.overworld().setBlock(p.west(5),JugcraftMachines.MACHINES.get(LINE[1]).defaultBlockState(),Block.UPDATE_ALL);
            });
            c.waitTicks(55);
            world.getConnection().waitForChunksRender();
            for (int i=0;i<LINE.length;i++) {
                BlockPos pos=p.east(5*i);
                List<Float> initial=motion(c,pos,i==2?2:1);
                c.waitTicks(7);
                if (initial.equals(motion(c,pos,initial.size()))) throw new AssertionError("Stopped drive "+LINE[i]);
                if (!c.computeOnClient(mc -> mc.level.getBlockState(pos).getValue(MachineBlock.LIT)))
                    throw new AssertionError("No work "+LINE[i]);
            }
            motion(c,p.west(5),0);
            photo(c,world,x+8.8,y+2,z+9,180,14,"factory_line");
            for (int i=0;i<LINE.length;i++) {
                String shot="factory_"+LINE[i].name().toLowerCase(Locale.ROOT);
                switch(i) {
                    case 0 -> photo(c,world,x-1.8,y+1.3,z+2.8,-140,19,shot);
                    case 1 -> photo(c,world,x+7.6,y+1.05,z+2.75,153,18,shot);
                    case 2 -> photo(c,world,x+13.7,y+1.55,z+2.5,150,39,shot);
                    case 3 -> photo(c,world,x+18.6,y+1.18,z+2.55,145,26,shot);
                }
                if (i==1 && Boolean.getBoolean("jugcraft.pressFilm")) {
                    for (int frame=0;frame<72;frame++) {
                        c.takeScreenshot("stroke_%03d".formatted(frame));
                        c.waitTicks(1);
                    }
                }
            }
            server.runOnServer(s -> {
                for (int i=0;i<LINE.length;i++) ((MachineBlockEntity)s.overworld().getBlockEntity(p.east(5*i))).clearContent();
            });
            c.waitTicks(60);
            if (Math.abs(motion(c,p.east(5),1).getFirst())>.001) throw new AssertionError("Press stayed down");
            var original=c.computeOnClient(mc -> List.copyOf(mc.getResourcePackRepository().getSelectedIds()));
            try {
                c.runOnClient(mc -> {
                    var packs=mc.getResourcePackRepository();
                    String id=packs.getAvailableIds().stream().filter(k->k.contains("alternate_machines")).findFirst().orElseThrow();
                    packs.addPack(id);
                });
                reload(c);
                for (int i=0;i<LINE.length;i++) motion(c,p.east(5*i),0);
                photo(c,world,x+8.8,y+2,z+9,180,14,"factory_classic");
            } finally {
                c.runOnClient(mc -> mc.getResourcePackRepository().setSelected(original));
                reload(c);
            }
            motion(c,p.east(5),1);
        }
    }

    private static List<Float> motion(ClientGameTestContext c, BlockPos p, int expected) {
        return c.computeOnClient(mc -> {
            var block=java.util.Objects.requireNonNull(mc.level.getBlockEntity(p),p.toString());
            var list=MachineRotors.extract(block,0);
            if (list.size()!=expected) throw new AssertionError(p+" "+block.getBlockState()+" expected "+expected+" got "+list.size());
            return list.stream().map(MachineRotors.Spin::angle).toList();
        });
    }

    private static void reload(ClientGameTestContext c) {
        var future=c.computeOnClient(mc -> mc.reloadResourcePacks());
        c.waitFor(mc -> future.isDone(),4800);
        future.join();
        c.waitFor(mc -> mc.gui.overlay()==null && mc.gui.screen()==null,1200);
    }

    private static void photo(ClientGameTestContext c, TestSingleplayerContext world, double x, double y, double z,
                              int yaw, int pitch, String name) {
        world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.2f %.2f %.2f %d %d",x,y,z,yaw,pitch));
        c.waitTicks(16);
        world.getConnection().waitForChunksRender();
        c.takeScreenshot(name);
    }

    private static void running(ServerLevel level, BlockPos pos, MachineKind kind, Direction facing, ItemStack input) {
        LargeMachineBlock block = (LargeMachineBlock) JugcraftMachines.MACHINES.get(kind);
        BlockState state = block.formed(block.defaultBlockState().setValue(MachineBlock.FACING, facing));
        level.setBlock(pos, state, Block.UPDATE_ALL);
        block.setPlacedBy(level, pos, state, null, ItemStack.EMPTY);
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            if (machine.energyFor(null) instanceof SimpleEnergyStorage energy) {
                energy.setAmount(energy.getCapacity());
            }
            machine.setItem(0, input);
        }
    }
}
