package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.jimtafacts.computers.*;
import io.github.jimbozoomer.jugcraft.test.IndustrialWorkshopClientTests.Bay;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Inspect every registered workshop computer and verify a real joined monitor carries all four corners. */
public final class WorkshopComputerDisplayTests implements FabricClientGameTest {
    private static final List<Bay> CASES=List.of(
        new Bay("computers","computer_normal computer_advanced computer_command"),
        new Bay("peripherals","disk_drive printer speaker redstone_relay"),
        new Bay("monitors","monitor_normal monitor_advanced"),
        new Bay("turtles","turtle_normal turtle_advanced"),
        new Bay("wired","wired_modem wired_modem_full cable"),
        new Bay("radio","wireless_modem_normal wireless_modem_advanced"),
        new Bay("pockets","pocket_computer_normal pocket_computer_advanced"),
        new Bay("media","disk treasure_disk"),
        new Bay("documents","printed_page printed_pages printed_book")
    );

    @Override public void runTest(ClientGameTestContext c) {
        var missing=new HashSet<>(WorkshopComputers.BLOCKS.keySet());
        missing.addAll(WorkshopComputers.ITEMS.keySet());
        for(var bay:CASES)for(var key:bay.ids().split(" "))
            if(!missing.remove(key))throw new AssertionError("Unknown or repeated device "+key);
        if(!missing.isEmpty())throw new AssertionError("Missing from the display "+missing);
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 8.5 248 14.5 180 17");
            world.getConnection().waitForChunksRender();
            host.runCommand("weather clear");
            host.runCommand("time set 3000");
            int old=c.computeOnClient(mc->mc.options.fov().get());
            c.runOnClient(mc->mc.options.fov().set(42));
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                var displays=CASES.stream().map(b->new Bay(b.label(),String.join(" ",
                        Arrays.stream(b.ids().split(" ")).map(id->WorkshopComputers.BLOCKS.containsKey(id)
                                ?"computer_"+id:id).toList()))).toList();
                IndustrialWorkshopClientTests.display(c,world,displays,"computer_case_");
                host.runCommand("tp @p 240.0 247.38 11.1 180 0");
                world.getConnection().waitForChunksRender();
                host.runCommand("fill 230 244 5 250 254 5 minecraft:dark_oak_planks");
                host.runCommand("fill 230 247 6 250 247 6 minecraft:stripped_spruce_log[axis=x]");
                var cells=new ArrayList<BlockPos>();
                for(int x=238;x<=241;x++)for(int y=248;y<=249;y++)cells.add(new BlockPos(x,y,6));
                host.runOnServer(server->{
                    var level=server.overworld();
                    for(var pos:cells) {
                        level.setBlockAndUpdate(pos,WorkshopComputers.BLOCKS.get("monitor_advanced").defaultBlockState()
                                .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
                        ((ComputerNode)level.getBlockEntity(pos)).owner(server.getPlayerList().getPlayers().getFirst().getUUID());
                    }
                });
                c.waitTicks(35);
                host.runOnServer(server->{
                    var level=server.overworld();
                    int origins=0;
                    for(var pos:cells) {
                        var node=(ComputerNode)level.getBlockEntity(pos);
                        if(!node.monitorOrigin())continue;
                        if(node.monitorWidth()!=4||node.monitorHeight()!=2)throw new AssertionError("Broken monitor wall");
                        origins++;
                        var screen=node.canvas();
                        screen.ink(0,15);
                        screen.clear();
                        for(int x:new int[]{1,48})for(int y:new int[]{1,24}) {
                            screen.cursor(x,y);
                            screen.write("+");
                        }
                        screen.ink(4,15);
                        screen.cursor(4,4);
                        screen.write("NORTH PIER     /     DEPARTURES");
                        screen.ink(3,15);
                        screen.cursor(4,7);
                        screen.write("TIME     DESTINATION             PLATFORM");
                        screen.ink(0,15);
                        screen.cursor(4,10);
                        screen.write("07.30    Winter County Fair         01");
                        screen.cursor(4,13);
                        screen.write("10.15    Tidal Station              02");
                        screen.cursor(4,16);
                        screen.write("18.00    Observatory               01");
                        screen.ink(5,15);
                        screen.cursor(4,21);
                        screen.write("SAMPLE BOARD     /     48 x 24");
                        node.setChanged();
                        level.sendBlockUpdated(pos,node.getBlockState(),node.getBlockState(),Block.UPDATE_CLIENTS);
                    }
                    if(origins!=1)throw new AssertionError("Expected a single monitor origin");
                });
                c.waitFor(mc->{
                    for(var pos:cells)if(mc.level.getBlockEntity(pos) instanceof ComputerNode node && node.monitorOrigin()) {
                        String text=node.canvas().text();
                        return node.monitorWidth()==4&&node.monitorHeight()==2&&text.contains("Winter County Fair")
                                &&text.charAt(0)=='+'&&text.charAt(47)=='+'&&text.charAt(48*23)=='+'&&text.endsWith("+");
                    }
                    return false;
                },100);
                world.getConnection().waitForChunksRender();
                c.waitTicks(10);
                c.takeScreenshot("computer_case_board");
            } finally {
                c.getInput().pressKey(o->o.keyToggleGui);
                c.runOnClient(mc->mc.options.fov().set(old));
            }
        }
    }
}
