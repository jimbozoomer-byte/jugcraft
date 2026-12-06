package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialBoats;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.WorkshopEngines;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Capture the industrial tables and utility sets in a common frame, with their real item and block models. */
public final class IndustrialWorkshopClientTests implements FabricClientGameTest {
    record Bay(String label, String ids) {}
    private static final List<Bay> BAYS=List.of(
        new Bay("benches","lathe programming_table charging_table advanced_crafting_table"),
        new Bay("service","personal_safe barter_station magnetizer luminator"),
        new Bay("water","fluid_regulator fluid_distributor solar_distiller steam_condenser"),
        new Bay("power","lv_transformer mv_transformer hv_transformer ev_transformer"),
        new Bay("engines","redstone_engine stirling_engine combustion_engine"),
        new Bay("drive","electric_engine creative_engine kinetic_dynamo"),
        new Bay("transfer","glass_tank factory_pump chute"),
        new Bay("field","civil_terraformer brewing_barrel"),
        new Bay("copper","tin_cable insulated_tin_cable copper_cable insulated_copper_cable"),
        new Bay("gold","gold_cable insulated_gold_cable double_insulated_gold_cable"),
        new Bay("iron","iron_cable insulated_iron_cable double_insulated_iron_cable quad_insulated_iron_cable"),
        new Bay("controls","glass_cable detector_cable splitter_cable"),
        new Bay("tools","forge_hammer wire_cutters toolbox"),
        new Bay("packs","biogas_jetpack construction_foam_pack"),
        new Bay("climate","terraform_chilling terraform_cultivation terraform_desertification"),
        new Bay("terrain","terraform_flatification terraform_irrigation terraform_mushroom"),
        new Bay("hulls","rubber_boat carbon_boat electric_boat")
    );

    private static ItemStack stack(String id) {
        var item=BuiltInRegistries.ITEM.getValue(Jugcraft.id("jimta_"+id));
        if(item==null || item.getDefaultInstance().isEmpty())throw new AssertionError("Unregistered "+id);
        return item.getDefaultInstance();
    }

    private static void audit(Minecraft mc,List<Bay> bays,String prefix) {
        var set=mc.getModelManager().getBlockStateModelSet();
        var missing=mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite();
        int items=0,states=0;
        for(var bay:bays)for(var id:bay.ids.split(" ")) {
            var stack=stack(id);
            items++;
            for(var mode:List.of(ItemDisplayContext.GUI,ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,ItemDisplayContext.FIXED)) {
                var view=new ItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(view,stack,mode,mc.level,mc.player,0);
                if(view.isEmpty())throw new AssertionError("Empty "+mode+" for "+id);
            }
            if(!(stack.getItem() instanceof BlockItem block))continue;
            for(var state:block.getBlock().getStateDefinition().getPossibleStates()) {
                states++;
                var model=set.get(state);
                if(model==set.missingModel())throw new AssertionError("Missing model "+state);
                var parts=new ArrayList<BlockStateModelPart>();
                model.collectParts(RandomSource.create(7),parts);
                for(var part:parts)for(int i=-1;i<6;i++)
                    for(var quad:part.getQuads(i<0?null:Direction.values()[i]))
                        if(quad.materialInfo().sprite()==missing)throw new AssertionError("Missing sprite "+state);
            }
        }
        System.out.println(prefix+"checked "+items+" items in three contexts and "+states+" block states");
    }

    static void display(ClientGameTestContext c,net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world,
            List<Bay> bays,String prefix) {
        var host=world.getServer();
        c.runOnClient(mc->audit(mc,bays,prefix));
        for(int i=0;i<bays.size();i++) {
            var bay=bays.get(i);
            var ids=bay.ids.split(" ");
            int x=8+i*24;
            int first=x-(ids.length-1);
            boolean blocks=stack(ids[0]).getItem() instanceof BlockItem;
            // Aim down the middle from a slight angle. A narrower bay gets a closer camera.
            double distance=ids.length==4?7.25:ids.length==3?5.65:4.6;
            host.runCommand("tp @p "+(x+.5+distance*.24)+" "+(246.89+distance*.27)+" "+(6.5+distance)+" 166.5 15");
            world.getConnection().waitForChunksRender();
            host.runCommand("fill "+(x-10)+" 246 -3 "+(x+10)+" 246 16 minecraft:spruce_planks");
            host.runCommand("fill "+(x-10)+" 246 1 "+(x+10)+" 253 1 minecraft:cyan_terracotta");
            host.runCommand("fill "+(x-10)+" 247 2 "+(x+10)+" 247 2 minecraft:stripped_dark_oak_log[axis=x]");
            host.runCommand("fill "+(x-10)+" 252 2 "+(x+10)+" 252 2 minecraft:ochre_froglight");
            if(!blocks)host.runCommand("fill "+(first-1)+" 247 5 "+(x+ids.length)+" 249 5 minecraft:stripped_spruce_log[axis=x]");
            host.runOnServer(server->{
                var level=server.overworld();
                for(int j=0;j<ids.length;j++) {
                    var pos=new BlockPos(first+2*j,248,6);
                    var item=stack(ids[j]);
                    if(item.getItem() instanceof BlockItem block) {
                        level.setBlockAndUpdate(pos.below(),Blocks.SMOOTH_STONE.defaultBlockState());
                        var state=block.getBlock().defaultBlockState();
                        var horizontal=BlockStateProperties.HORIZONTAL_FACING;
                        if(state.hasProperty(horizontal))state=state.setValue(horizontal,Direction.SOUTH);
                        if(state.hasProperty(BlockStateProperties.FACING) && !ids[j].equals("luminator"))
                            state=state.setValue(BlockStateProperties.FACING,Direction.SOUTH);
                        level.setBlockAndUpdate(pos,state);
                        if(ids[j].equals("glass_tank"))level.setBlockAndUpdate(pos.above(),state);
                        if(ids[j].endsWith("_cable")) {
                            // Show the jacket in profile and the centre connector end on.
                            level.setBlockAndUpdate(pos.north(),state);
                            level.setBlockAndUpdate(pos.north(2),state);
                            level.setBlockAndUpdate(pos.north(2).below(),Blocks.SMOOTH_STONE.defaultBlockState());
                        }
                    } else {
                        var frame=new ItemFrame(level,pos,Direction.SOUTH);
                        frame.setItem(item,false);
                        if(!level.addFreshEntity(frame))throw new AssertionError("Frame "+ids[j]);
                    }
                }
            });
            world.getConnection().waitForChunksRender();
            c.waitTicks(12);
            c.runOnClient(mc->{
                for(int j=0;j<ids.length;j++) {
                    var pos=new BlockPos(first+2*j,248,6);
                    var item=stack(ids[j]).getItem();
                    if(item instanceof BlockItem b) {
                        if(!mc.level.getBlockState(pos).is(b.getBlock()))throw new AssertionError("Lost "+ids[j]+" at "+pos);
                    } else {
                        var frames=mc.level.getEntitiesOfClass(ItemFrame.class,new net.minecraft.world.phys.AABB(pos));
                        if(frames.stream().noneMatch(f->f.getItem().is(item)))throw new AssertionError("Missing display "+ids[j]);
                    }
                }
            });
            c.takeScreenshot(prefix+bay.label);
        }
    }

    private static boolean allDrives(Minecraft mc,boolean expected) {
        for(int j=0;j<WorkshopEngines.KINDS.size();j++) {
            var state=mc.level.getBlockState(new BlockPos(475+2*j,248,7));
            if(!state.hasProperty(WorkshopEngines.LIT)||state.getValue(WorkshopEngines.LIT)!=expected)return false;
        }
        return true;
    }

    @Override public void runTest(ClientGameTestContext c) {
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
            host.runCommand("gamerule minecraft:spawn_mobs false");
            int old=c.computeOnClient(mc->mc.options.fov().get());
            c.runOnClient(mc->mc.options.fov().set(42));
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                display(c,world,BAYS,"industrial_");
                host.runCommand("tp @p 440.5 250.5 19.5 180 26");
                world.getConnection().waitForChunksRender();
                host.runCommand("fill 425 245 -5 455 246 24 minecraft:prismarine");
                host.runCommand("fill 426 246 -4 454 246 23 minecraft:water");
                host.runOnServer(server->{
                    var level=server.overworld();
                    int x=436;
                    for(String material:List.of("rubber","carbon","electric")) {
                        var boat=IndustrialBoats.TYPES.get(material).create(level,EntitySpawnReason.COMMAND);
                        if(boat==null)throw new AssertionError(material);
                        boat.snapTo(x+.5,247,9.5,35,0);
                        if(!level.addFreshEntity(boat))throw new AssertionError(material);
                        x+=4;
                    }
                });
                world.getConnection().waitForChunksRender();
                c.waitTicks(20);
                c.runOnClient(mc->{
                    int count=0;
                    for(var e:mc.level.entitiesForRendering())if(e instanceof IndustrialBoats.Hull)count++;
                    if(count!=3)throw new AssertionError("Expected three afloat, found "+count);
                });
                c.takeScreenshot("industrial_boats");

                // Use the real permission and tick path. Each drive must start and then stop.
                host.runCommand("tp @p 480.5 248 17.5 180 6");
                world.getConnection().waitForChunksRender();
                host.runCommand("fill 466 247 0 494 247 20 minecraft:spruce_planks");
                host.runCommand("fill 466 248 2 494 255 2 minecraft:cyan_terracotta");
                host.runCommand("gamemode creative @p");
                host.runOnServer(server->{
                    var level=server.overworld();
                    for(int j=0;j<WorkshopEngines.KINDS.size();j++) {
                        String kind=WorkshopEngines.KINDS.get(j);
                        var pos=new BlockPos(475+2*j,248,7);
                        level.setBlockAndUpdate(pos,WorkshopEngines.BLOCKS.get(kind).defaultBlockState()
                                .setValue(WorkshopEngines.FACING,Direction.UP));
                        var engine=(WorkshopEngines.Node)level.getBlockEntity(pos);
                        engine.owner=server.getPlayerList().getPlayers().getFirst().getUUID();
                        switch(kind) {
                            case "stirling_engine" -> engine.setItem(0,new ItemStack(Items.COAL));
                            case "combustion_engine" -> engine.fuel.fill(PetroFluids.DIESEL.source(),100);
                            case "electric_engine" -> engine.energy.setAmount(1000);
                            case "kinetic_dynamo" -> engine.kinetic=4000;
                        }
                    }
                });
                world.getConnection().waitForChunksRender();
                c.waitFor(mc->allDrives(mc,false),50);
                c.waitTicks(8);
                c.takeScreenshot("industrial_rest");
                host.runOnServer(server->{
                    for(int j=0;j<WorkshopEngines.KINDS.size();j++)
                        server.overworld().setBlockAndUpdate(new BlockPos(475+2*j,247,7),Blocks.REDSTONE_BLOCK.defaultBlockState());
                });
                c.waitFor(mc->allDrives(mc,true),50);
                // A full Creative buffer stops production after 16 ticks. Draw a test load
                // while the six upward pistons move far enough to see in profile.
                for(int sample=0;sample<8;sample++) {
                    host.runOnServer(server->{
                        int index=WorkshopEngines.KINDS.indexOf("creative_engine");
                        var pos=new BlockPos(475+2*index,248,7);
                        ((WorkshopEngines.Node)server.overworld().getBlockEntity(pos)).energy.setAmount(0);
                    });
                    c.waitTicks(4);
                }
                c.waitFor(mc->allDrives(mc,true),30);
                c.takeScreenshot("industrial_running");
                host.runOnServer(server->{
                    for(int j=0;j<WorkshopEngines.KINDS.size();j++)
                        server.overworld().setBlockAndUpdate(new BlockPos(475+2*j,247,7),Blocks.SPRUCE_PLANKS.defaultBlockState());
                });
                c.waitFor(mc->allDrives(mc,false),50);
                c.waitTicks(5);
                c.takeScreenshot("industrial_stopped");
            } finally {
                c.getInput().pressKey(o->o.keyToggleGui);
                c.runOnClient(mc->mc.options.fov().set(old));
            }
        }
    }
}
