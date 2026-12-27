package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Recipes travel in either direction. A paper copy teaches the same vanilla recipes
 * as the original. Players who know the ingredients can cook without a card. */
final class FarmLetters {
    static final Block FIGS=MoonDairy.serving("crescent_figs",7,.6f);
    static final Block GRATIN=MoonDairy.serving("sunward_gratin",9,.7f);
    static final Item ORCHARD=letter("milkglass_recipe_card","fig_recipe");
    static final Item QUAY=letter("canal_recipe_card","gratin_recipe");
    private static Item letter(String name,String message){
        return Spaceflight.item(name,p->new Item(p){
            @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
                if(player instanceof ServerPlayer reader)Mars.tell(reader,message);
                return InteractionResult.SUCCESS;
            }
        });
    }
    static void register(){}
    private FarmLetters(){}
}
