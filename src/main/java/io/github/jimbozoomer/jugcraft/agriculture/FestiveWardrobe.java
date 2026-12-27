package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

/** Separately wearable pieces share the clear textile backing with the tree costume. */
public final class FestiveWardrobe {
    private static final Map<Item,String> PIECES=new LinkedHashMap<>();
    public static String piece(ItemStack stack){return PIECES.get(stack.getItem());}
    private static void sew(EquipmentSlot slot,String... names){
        for(String name:names)PIECES.put(ChristmasTreeCostume.piece(name,slot),name);
    }
    static void register(){
        sew(EquipmentSlot.HEAD,"rednose_hood","parcel_bow_hat","jingle_crown","folded_santa_cap","frosty_hood");
        sew(EquipmentSlot.CHEST,"rednose_jumper","parcel_costume","workshop_bib","parade_drum","frosty_suit");
        sew(EquipmentSlot.LEGS,"rednose_trousers","workshop_overalls");
        var key=ResourceKey.create(Registries.ITEM,Jugcraft.id("ice_bow_candy_cane"));
        var cane=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out->{
            PIECES.keySet().forEach(item->out.accept(item));out.accept(cane);
        });
        ChristmasFurnishings.register("pocket_santa_sleigh",Blocks.SPRUCE_PLANKS,
                p->new FacingDecorationBlock(p,new double[][]{{1,0,1,15,6,15},{4,6,5,13,15,14}}));
        ChristmasFurnishings.register("little_elf_bearer",Blocks.SPRUCE_PLANKS,
                p->new FacingDecorationBlock(p.lightLevel(s->9),new double[][]{{5,0,8,11,16,15},{3,2,1,13,10,9}}));
        ChristmasFurnishings.register("gold_ribbon_parcel",Blocks.SPRUCE_PLANKS,
                p->new FacingDecorationBlock(p,new double[]{3,0,3,13,9,13}));
    }
}
