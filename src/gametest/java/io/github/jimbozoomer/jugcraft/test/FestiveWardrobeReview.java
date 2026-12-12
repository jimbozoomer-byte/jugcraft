package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;

/** Inspect the player layers on both body types and the three separate tabletop models. */
public final class FestiveWardrobeReview implements FabricClientGameTest {
    private static final String[][] LOOKS={
        {"folded_santa_cap","workshop_bib","workshop_overalls",null},
        {"frosty_hood","frosty_suit",null,"ice_bow_candy_cane"},
        {"rednose_hood","rednose_jumper","rednose_trousers",null},
        {"parcel_bow_hat","parcel_costume",null,null},
        {"jingle_crown","parade_drum",null,null}
    };
    private static final String[] SLOTS={"armor.head","armor.chest","armor.legs","weapon.mainhand"};
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var host=world.getServer();
            host.runCommand("gamemode creative @p");
            host.runCommand("tp @p 0.5 65 4.9 180 4");
            host.runCommand("time set 2000");
            host.runCommand("weather clear");
            ctx.waitTicks(20);
            host.runCommand("fill -16 64 -14 16 64 14 minecraft:snow_block");
            host.runCommand("fill -12 65 -4 12 72 -4 minecraft:deepslate_bricks");
            for(int x=-7;x<=7;x+=2){
                host.runCommand("fill "+x+" 65 -3 "+x+" 72 -3 minecraft:stripped_spruce_log");
                host.runCommand("setblock "+x+" 68 -2 minecraft:lantern");
                host.runCommand("setblock "+x+" 67 -2 minecraft:spruce_fence");
                host.runCommand("setblock "+x+" 66 -2 minecraft:spruce_leaves[persistent=true]");
            }
            for(int i=0;i<LOOKS.length;i++){
                String model=i%2==1?"slim":"wide",skin=i%2==1?"alex":"steve";
                host.runCommand("summon minecraft:mannequin "+(.5+(i-2)*1.66)+" 65 0 {immovable:true,hide_description:true,Tags:[\"look"+i+"\"],profile:{texture:\"minecraft:entity/player/"+model+"/"+skin+"\",model:\""+model+"\"},Rotation:["+((i-2)*9)+"f,0f]}");
                for(int j=0;j<SLOTS.length;j++)if(LOOKS[i][j]!=null){
                    String equip=" "+SLOTS[j]+" with jugcraft:"+LOOKS[i][j];
                    host.runCommand("item replace entity @e[tag=look"+i+"]"+equip);
                    if(i==2)host.runCommand("item replace entity @p"+equip);
                }
            }
            host.runCommand("tp @p 0.5 65 4.9 180 4");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.waitTicks(35);world.getConnection().waitForChunksRender();ctx.waitTicks(10);
            ctx.takeScreenshot("pageant");
            host.runOnServer(s->{
                var actors=s.overworld().getEntitiesOfClass(Mannequin.class,new AABB(-5,64,-2,6,70,2));
                if(actors.size()!=LOOKS.length)throw new AssertionError("Missing costumes");
                var slots=new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.MAINHAND};
                for(var actor:actors){
                    int i=(int)Math.round((actor.getX()-.5)/1.66)+2;
                    for(int j=0;j<slots.length;j++)if(LOOKS[i][j]!=null &&
                        !BuiltInRegistries.ITEM.getKey(actor.getItemBySlot(slots[j]).getItem()).toString().equals("jugcraft:"+LOOKS[i][j]))
                        throw new AssertionError(LOOKS[i][j]);
                }
            });
            host.runCommand("tp @p -0.56 65 2.85 165 1");
            ctx.waitTicks(15);ctx.takeScreenshot("tailoring");
            host.runCommand("fill -12 65 0 12 70 0 minecraft:spruce_planks");
            host.runCommand("fill -12 66 1 12 66 1 minecraft:dark_oak_trapdoor[half=top]");
            host.runCommand("fill -5 65 2 5 65 2 minecraft:spruce_planks");
            String[] props={"pocket_santa_sleigh","little_elf_bearer","gold_ribbon_parcel"};
            for(int i=0;i<props.length;i++)host.runCommand("setblock "+(i-1)+" 66 2 jugcraft:"+props[i]+"[facing=south]");
            host.runCommand("fill -4 65 3 4 65 5 minecraft:snow_block");
            host.runCommand("tp @p 1.12 66 4.4 162 30");
            ctx.waitTicks(15);ctx.takeScreenshot("miniatures");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
