package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.*;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class FactoryClientTests implements FabricClientGameTest {
    private static Button button(Minecraft mc,String text) {
        return mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.visible && b.getMessage().getString().toLowerCase(java.util.Locale.ROOT).contains(text))
                .findFirst().orElse(null);
    }
    private static void press(ClientGameTestContext c,String text) {
        c.runOnClient(mc->{
            var b=button(mc,text);
            if(b==null || !b.active)throw new AssertionError("Missing "+text+" on "+mc.gui.screen());
            b.onPress(new KeyEvent(257,0,0));
        });
        c.waitTicks(4);
    }
    private static void search(ClientGameTestContext c,String text) {
        c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .findFirst().orElseThrow().setValue(text));
        c.waitTicks(3);
    }
    @Override public void runTest(ClientGameTestContext c) {
        try(var world=c.worldBuilder().adjustSettings(s->{
            for(var p:s.getNormalPresetList())if(p.preset().is(WorldPresets.FLAT))s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            c.runOnClient(mc->FactoryPlanChecks.verify());
            var server=world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("fill -6 219 -9 8 219 5 minecraft:stone_bricks");
            server.runCommand("tp @p 0.5 220 2.5 180 15");
            world.getConnection().waitForChunksRender();
            var at=new BlockPos(0,220,0);
            server.runOnServer(s->{
                var l=s.overworld();
                l.setBlockAndUpdate(at,JugcraftMachines.MACHINES.get(MachineKind.METAL_PRESS).defaultBlockState()
                        .setValue(MachineBlock.FACING,Direction.SOUTH));
                var m=(MachineBlockEntity)l.getBlockEntity(at);
                ((SimpleEnergyStorage)EnergyStorage.SIDED.find(l,at,Direction.UP)).setAmount(10000);
                s.getPlayerList().getPlayers().getFirst().openMenu(m);
            });
            c.waitForScreen(MachineScreen.class);
            c.waitTicks(6);
            c.takeScreenshot("press");
            c.runOnClient(mc->((MachineScreen)mc.gui.screen()).showSides(true));
            c.waitTicks(4);
            c.takeScreenshot("sides");
            press(c,"layouts");
            c.takeScreenshot("preview");
            press(c,"apply layout");
            c.waitFor(mc->button(mc,"already in use")!=null);
            press(c,"back");
            c.waitForScreen(MachineScreen.class);
            press(c,"factory lines");
            c.waitFor(mc->mc.gui.screen() instanceof FactoryScreen && button(mc,"all jobs")!=null && button(mc,"metal press")!=null);
            search(c,"copper plate");
            press(c,"output filter");
            c.waitFor(mc->button(mc,"set output")!=null);
            press(c,"set output");
            c.waitFor(mc->button(mc,"clear output")!=null);
            c.takeScreenshot("output_filter");
            press(c,"clear output");
            c.waitFor(mc->button(mc,"set output")!=null);
            press(c,"back");
            server.runOnServer(s->{
                var m=(MachineBlockEntity)s.overworld().getBlockEntity(at);
                if(!m.sides().eject() || !m.sides().mode(Direction.EAST,Direction.SOUTH).output())
                    throw new AssertionError("Preset must reach the server");
                m.setItem(0,new ItemStack(Items.COPPER_INGOT));
            });
            search(c,"copper plate");
            c.takeScreenshot("press_jobs");
            press(c,"port map");
            c.waitForScreen(FactoryMapScreen.class);
            c.takeScreenshot("press_faces");
            press(c,"back");
            press(c,"×16");
            c.runOnClient(mc->{if(button(mc,"16 × copper plate")==null)throw new AssertionError("Expected 16 plates");});
            c.takeScreenshot("press_plan");
            press(c,"plan");
            c.waitForScreen(FactoryPlanScreen.class);
            c.takeScreenshot("supplies");
            press(c,"energized smelter");
            c.takeScreenshot("supply_sources");
            press(c,"run order");
            c.takeScreenshot("supply_order");
            press(c,"gather");
            c.takeScreenshot("supply_gather");
            press(c,"copper");
            c.waitFor(mc->button(mc,"recipes")!=null);
            c.runOnClient(mc->mc.gui.screen().onClose());
            c.waitForScreen(FactoryPlanScreen.class);
            press(c,"utilities");
            c.waitFor(mc->button(mc,"je electric")!=null);
            c.takeScreenshot("electric_budget");
            press(c,"back");
            press(c,"resume");
            c.waitForScreen(FactoryPlanScreen.class);
            press(c,"back");
            press(c,"×1");
            press(c,"× copper plate");
            c.takeScreenshot("consumers");
            press(c,"makes");
            c.takeScreenshot("suppliers");
            press(c,"back");press(c,"back");
            c.runOnClient(mc->{
                if(button(mc,"× copper plate")==null)throw new AssertionError("Lost the original job");
            });
            press(c,"all jobs");
            search(c,"electric furnace raw iron");
            c.waitFor(mc -> button(mc,"energized smelter") != null, 100);
            c.takeScreenshot("smelter_lookup");
            search(c,"metallurgic infuser redstone");
            c.takeScreenshot("infuser_routes");
            search(c,"pulverizer copper ore");
            c.takeScreenshot("dust");
            c.waitTicks(108);
            press(c,"done");
            c.waitForScreen(MachineScreen.class);
            server.runOnServer(s->{
                var m=(MachineBlockEntity)s.overworld().getBlockEntity(at);
                if(m.getItem(MachineKind.METAL_PRESS.outputSlot()).isEmpty())throw new AssertionError("Paused behind guide");
            });
            c.runOnClient(mc->mc.gui.screen().onClose());
            c.waitTicks(6);
            server.runOnServer(s->{
                var l=s.overworld();
                l.removeBlock(at,false);
                var b=IndustrialForms.BRINE_CONCENTRATOR;
                var state=b.defaultBlockState().setValue(MachineBlock.FACING,Direction.SOUTH);
                l.setBlock(at,state,Block.UPDATE_ALL);
                b.setPlacedBy(l,at,state,null,ItemStack.EMPTY);
                s.getPlayerList().getPlayers().getFirst().openMenu((FormMachineBlockEntity)l.getBlockEntity(at));
            });
            c.waitForScreen(FormMachineScreen.class);
            c.waitFor(mc->mc.player.containerMenu instanceof FormMachineMenu m && m.front()==Direction.SOUTH);
            press(c,"factory lines");
            c.waitFor(mc->button(mc,"concentrator")!=null);
            c.takeScreenshot("liquids");
            press(c,"port map");
            c.waitForScreen(FactoryMapScreen.class);
            c.takeScreenshot("form_ports");
            press(c,"back");
            press(c,"done");
            c.waitForScreen(FormMachineScreen.class);
            c.runOnClient(mc->mc.gui.screen().onClose());
            c.waitTicks(6);
            server.runOnServer(s->{
                var level=s.overworld();
                var pos=at.east(3);
                var b=io.github.jimbozoomer.jugcraft.workshop.JugcraftWorkshop.BLOCKS[0];
                level.setBlockAndUpdate(pos,b.defaultBlockState());
                b.setPlacedBy(level,pos,b.defaultBlockState(),null,ItemStack.EMPTY);
                s.getPlayerList().getPlayers().getFirst().openMenu((net.minecraft.world.MenuProvider)level.getBlockEntity(pos));
            });
            c.waitForScreen(WorkshopScreen.class);
            press(c,"factory lines");
            c.waitFor(mc->button(mc,"workshop bench")!=null);
            c.takeScreenshot("bench_jobs");
            press(c,"all jobs");
            search(c,"batch metal press");
            press(c,"×16");
            press(c,"plan");
            if(c.computeOnClient(mc->button(mc,"replace?")!=null))press(c,"replace?");
            c.waitForScreen(FactoryPlanScreen.class);
            press(c,"utilities");
            c.waitFor(mc->button(mc,"ke shaft work")!=null);
            c.takeScreenshot("shaft_budget");
            press(c,"back");
            press(c,"all jobs");
            search(c,"foundry casting basin");
            press(c,"plan");
            if(c.computeOnClient(mc->button(mc,"replace?")!=null))press(c,"replace?");
            c.waitForScreen(FactoryPlanScreen.class);
            press(c,"utilities");
            c.waitFor(mc->button(mc,"pump by hand")!=null);
            c.takeScreenshot("casting_budget");
            press(c,"back");
            press(c,"done");
            c.waitForScreen(WorkshopScreen.class);
            c.runOnClient(mc->mc.gui.screen().onClose());
        }
    }
}
