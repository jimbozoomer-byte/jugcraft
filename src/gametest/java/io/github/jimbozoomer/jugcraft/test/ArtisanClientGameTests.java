package io.github.jimbozoomer.jugcraft.test;
import io.github.jimbozoomer.jugcraft.furniture.*;
import io.github.jimbozoomer.jugcraft.client.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import java.util.*;

public final class ArtisanClientGameTests implements FabricClientGameTest {
    private static Object icon(Minecraft mc,ItemStack stack){
        var state=new TrackingItemStackRenderState();
        mc.getItemModelResolver().updateForLiving(state,stack,ItemDisplayContext.GUI,mc.player);
        if(state.isEmpty())throw new AssertionError("Missing furniture item model");
        return state.getModelIdentity();
    }

    private static void checkIcons(Minecraft mc){
        var inv=mc.player.getInventory();
        var keys=new HashSet<>();
        for(int i=0;i<5;i++)if(!keys.add(icon(mc,inv.getItem(i))))
            throw new AssertionError("Different furniture shares a GUI sprite at slot "+i);
        var stool=icon(mc,inv.getItem(1));
        var sample=new ItemStack(ArtisanFurniture.FURNITURE);
        if(!stool.equals(icon(mc,sample)))throw new AssertionError("Missing design should match the fallback stool");
        sample.set(ArtisanFurniture.DESIGN,"{");
        if(!stool.equals(icon(mc,sample)))throw new AssertionError("Malformed preview should match the fallback stool");

        // Reuse a single stack across more designs than the renderer keeps. Geometry, including
        // changes to just a material or panel flag, must determine the sprite independently of names.
        var panels=new HashSet<>();
        for(int i=0;i<72;i++){
            var part=new FurnitureDesign.Part(i/16,0,8,10,12,1,i%8,(i&8)!=0);
            var design=new FurnitureDesign("Sample",List.of(part),0,false,0,0,0);
            sample.set(ArtisanFurniture.DESIGN,design.json());
            if(!panels.add(icon(mc,sample)))throw new AssertionError("Stale preview at design "+i);
        }
        sample.set(ArtisanFurniture.DESIGN,new FurnitureDesign("New name",FurnitureDesign.stool().parts(),0,false,0,0,0).json());
        if(!stool.equals(icon(mc,sample)))throw new AssertionError("Identical geometry changed after eviction");
    }

    private static void click(ClientGameTestContext c,int x,int y){
        double[] point=c.computeOnClient(mc->{var s=mc.gui.screen();float scale=Math.min(1F,Math.min((s.width-8F)/440,(s.height-8F)/284));int left=Math.round((s.width/scale-440)/2),top=Math.round((s.height/scale-284)/2);return new double[]{(left+x)*scale/net.minecraft.client.MouseHandler.getScaledXPos(mc.getWindow(),1),(top+y)*scale/net.minecraft.client.MouseHandler.getScaledYPos(mc.getWindow(),1)};});
        c.getInput().setCursorPos(point[0],point[1]);c.waitTicks(1);c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);c.waitTicks(6);
    }
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(s->s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()){
            var server=world.getServer();world.getConnection().waitForChunksRender();var origin=c.computeOnClient(mc->mc.player.blockPosition());var bench=origin.above();
            server.runCommand("gamerule minecraft:spawn_mobs false");server.runCommand("time set noon");
            server.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();p.getInventory().clearContent();p.level().setBlockAndUpdate(bench,ArtisanFurniture.WORKBENCH.defaultBlockState());});
            c.runOnClient(mc->mc.gui.setScreen(new ArtisanScreen(bench)));c.waitTicks(8);c.takeScreenshot("artisan_editor_stool");
            click(c,220,64); // Cabinet preset.
            click(c,306,64); // Save local design.
            c.runOnClient(mc->{try{var saved=ArtisanLibrary.load();if(saved.size()!=1||!saved.getFirst().storage())throw new AssertionError("Editor library did not save cabinet");}catch(java.io.IOException e){throw new AssertionError(e);}});
            click(c,306,39); // Build through the actual client payload.
            server.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();if(p.getInventory().countItem(ArtisanFurniture.FURNITURE.asItem())!=1)throw new AssertionError("Build button did not make one server-owned item");});
            c.takeScreenshot("artisan_editor_cabinet");
            click(c,40,64);click(c,220,244); // Stool then saved-library cabinet.
            click(c,306,270); // Delete local saved copy, preserve held design.
            c.runOnClient(mc->{try{if(!ArtisanLibrary.load().isEmpty())throw new AssertionError("Delete saved did not remove library entry");}catch(java.io.IOException e){throw new AssertionError(e);}mc.gui.setScreen(null);});
            server.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();var level=p.level();
                var made=java.util.stream.IntStream.range(0,p.getInventory().getContainerSize()).mapToObj(p.getInventory()::getItem).filter(i->i.is(ArtisanFurniture.FURNITURE.asItem())).findFirst().orElseThrow();var craftedDesign=FurnitureDesign.parse(made.get(ArtisanFurniture.DESIGN));
                for(int n=0;n<4;n++){var at=bench.offset(n*2,0,3);level.setBlockAndUpdate(at,ArtisanFurniture.FURNITURE.defaultBlockState().setValue(DesignedFurnitureBlock.FACING,Direction.from2DDataValue(n)));var d=n==0?FurnitureDesign.stool():n==1?craftedDesign:new FurnitureDesign("Lamp",List.of(new FurnitureDesign.Part(3,0,3,10,2,10,3,false),new FurnitureDesign.Part(7,2,7,2,8,2,3,false),new FurnitureDesign.Part(3,10,3,10,6,10,4,false)),0,false,15,1,1);((DesignedFurnitureEntity)level.getBlockEntity(at)).design(d);}
                p.teleportTo(bench.getX()+7,bench.getY()+2,bench.getZ()+10);p.setYRot(145);p.setXRot(15);
            });server.runCommand("tp @p %f %f %f 145 15".formatted(bench.getX()+7.0,bench.getY()+2.0,bench.getZ()+10.0));c.getInput().pressKey(o->o.keyToggleGui);c.waitTicks(20);c.takeScreenshot("artisan_custom_furniture_rendered");c.getInput().pressKey(o->o.keyToggleGui);
            c.runOnClient(mc->{if(!(mc.level.getBlockEntity(bench.offset(2,0,3)) instanceof DesignedFurnitureEntity e)||!e.design().storage())throw new AssertionError("Custom design did not sync to client");});
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var at=bench.offset(2,0,3);
                var cabinet=(DesignedFurnitureEntity)p.level().getBlockEntity(at);
                var lamp=(DesignedFurnitureEntity)p.level().getBlockEntity(at.east(2));
                var glass=new FurnitureDesign("Glass case",List.of(
                        new FurnitureDesign.Part(0,0,0,16,2,16,1,false),
                        new FurnitureDesign.Part(1,2,1,14,12,14,5,false),
                        new FurnitureDesign.Part(0,14,0,16,2,16,1,false)),0,false,0,0,0);
                var panel=new FurnitureDesign("Purple panel",List.of(
                        new FurnitureDesign.Part(1,0,7,14,14,1,7,true)),0,false,0,0,0);
                var designs=List.of(cabinet.design(),FurnitureDesign.stool(),lamp.design(),glass,panel);
                for(int i=0;i<designs.size();i++)p.getInventory().setItem(i,ArtisanFurniture.stack(designs.get(i)));
                p.teleportTo(at.getX()+1,at.getY(),at.getZ()+1);
                p.openMenu(cabinet);
            });
            c.waitFor(mc->mc.player.getInventory().getItem(4).has(ArtisanFurniture.DESIGN),120);
            c.waitTicks(8);
            c.runOnClient(ArtisanClientGameTests::checkIcons);
            c.takeScreenshot("artisan_storage_menu");
            c.runOnClient(mc->mc.player.closeContainer());
        }
    }
}
