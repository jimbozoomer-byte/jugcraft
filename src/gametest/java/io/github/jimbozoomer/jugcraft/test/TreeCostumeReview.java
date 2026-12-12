package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasTreeCostume;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;

/** Exercise the normal equipment pipeline on both avatar meshes and check the camera while wearing the full costume. */
public final class TreeCostumeReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var w=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var host=w.getServer();
            host.runCommand("gamemode creative @p");
            host.runCommand("tp @p 0.5 65 5 180 0");
            host.runCommand("time set 2000");
            host.runCommand("weather clear");
            ctx.waitTicks(20);
            host.runCommand("fill -16 64 -14 16 64 14 minecraft:snow_block");
            host.runCommand("fill -10 65 -4 10 71 -4 minecraft:deepslate_bricks");
            for(int x=-6;x<=6;x+=4){
                host.runCommand("fill "+x+" 65 -3 "+x+" 71 -3 minecraft:stripped_spruce_log");
                host.runCommand("setblock "+x+" 68 -2 minecraft:lantern");
                host.runCommand("setblock "+x+" 67 -2 minecraft:spruce_fence");
            }
            String[] models={"wide","slim","wide"};
            String[] turns={"0f","-24f","164f"};
            for(int i=0;i<3;i++){
                String skin=i==1?"alex":"steve";
                host.runCommand("summon minecraft:mannequin "+(-1.35+i*1.85)+" 65 0 {immovable:true,hide_description:true,profile:{texture:\"minecraft:entity/player/"+models[i]+"/"+skin+"\",model:\""+models[i]+"\"},pose:\""+(i==1?"crouching":"standing")+"\",Rotation:["+turns[i]+",0f]}");
            }
            for(String selector:new String[]{"@e[type=minecraft:mannequin]","@p"}){
                host.runCommand("item replace entity "+selector+" armor.head with jugcraft:starlight_tree_hood");
                host.runCommand("item replace entity "+selector+" armor.chest with jugcraft:starlight_tree_dress");
                host.runCommand("item replace entity "+selector+" armor.feet with minecraft:leather_boots");
            }
            host.runCommand("item replace entity @e[type=minecraft:mannequin,sort=nearest,limit=1,x=0,y=65,z=0] weapon.mainhand with minecraft:lantern");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.waitTicks(40);w.getConnection().waitForChunksRender();
            ctx.takeScreenshot("tree_first_person");
            host.runCommand("tp @p 0.5 65 3.24 180 4");
            ctx.waitTicks(15);ctx.takeScreenshot("tree_tailoring");
            host.runOnServer(s->{
                var actors=s.overworld().getEntitiesOfClass(Mannequin.class,new AABB(-5,64,-2,6,70,2));
                if(actors.size()!=3)throw new AssertionError("Missing fittings");
                if(actors.stream().map(a->a.getProfile().skinPatch().model()).distinct().count()!=2
                        ||actors.stream().noneMatch(a->a.getPose()==net.minecraft.world.entity.Pose.CROUCHING))
                    throw new AssertionError("Missing slim, wide or crouch coverage");
                for(var a:actors){
                    if(!a.getItemBySlot(EquipmentSlot.HEAD).is(ChristmasTreeCostume.HOOD)
                            ||!a.getItemBySlot(EquipmentSlot.CHEST).is(ChristmasTreeCostume.COAT))throw new AssertionError("Outfit not equipped");
                    System.out.println("FIT "+a.getProfile().skinPatch()+" "+a.getPose());
                }
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
