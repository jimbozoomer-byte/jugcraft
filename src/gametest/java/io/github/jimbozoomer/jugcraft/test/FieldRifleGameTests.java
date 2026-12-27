package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.guns.GunItem;
import io.github.jimbozoomer.jugcraft.guns.JugcraftGuns;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** Dyeing a field rifle keeps the player's loaded, fitted and named stack. */
public final class FieldRifleGameTests {
    static final List<String> EDITIONS = List.of("midnight_field_rifle", "smoke_ash_field_rifle",
            "striped_walnut_field_rifle", "silver_charcoal_field_rifle");
    record Finish(String item,String donor,String dye){}
    static final List<Finish> FRONTIER=List.of(
            new Finish("burgundy_brigadier", "warden_pistol", "red_dye"),
            new Finish("silvercrest_revolver", "goshawk_revolver", "light_gray_dye"),
            new Finish("graphite_survey_rifle", "longhorn_rifle", "black_dye"),
            new Finish("duneshade_shotgun", "impetus_shotgun", "yellow_dye"),
            new Finish("mirrorback_revolver", "sapper_revolver", "white_dye"),
            new Finish("satinwood_revolver", "marshal_revolver", "brown_dye"));

    @GameTest public void frontierEditionsKeepPlayerEquipment(GameTestHelper h){
        var level=h.getLevel();
        for(var finish:FRONTIER){
            var source=JugcraftGuns.GUNS.get(finish.donor());
            var input=new ItemStack(source);
            GunItem.setLoaded(input,1);
            input.set(DataComponents.CUSTOM_NAME,Component.literal("Drift Harbor"));
            var dye=BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(finish.dye()));
            var grid=CraftingInput.of(2,1,List.of(input,new ItemStack(dye)));
            var result=level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,level).orElseThrow().value().assemble(grid);
            var target=JugcraftGuns.GUNS.get(finish.item());
            h.assertTrue(result.is(target) && target.name().equals(finish.donor()) && target.spec()==source.spec()
                    && GunItem.loaded(result)==1 && result.getHoverName().equals(input.getHoverName()),
                    "Named and loaded edition "+finish.item());
        }
        h.succeed();
    }

    private static final List<Item> DYES = List.of("black_dye", "light_gray_dye", "brown_dye", "gray_dye").stream()
            .map(name -> BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(name))).toList();

    @GameTest(maxTicks = 20)
    public void allFinishesUseTheCraftingGridAndKeepItsContents(GameTestHelper h) {
        var level = h.getLevel();
        var donor = JugcraftGuns.GUNS.get("drover_rifle");
        var sources = new java.util.ArrayList<>(EDITIONS);
        sources.add("drover_rifle");
        for (var src : sources) {
            var original = new ItemStack(JugcraftGuns.GUNS.get(src));
            GunItem.setLoaded(original, 4);
            GunItem.fit(original, "reflex_sight");
            original.set(DataComponents.CUSTOM_NAME, Component.literal("Bellmarket delivery"));
            for (int i = 0; i < EDITIONS.size(); i++) {
                var id = EDITIONS.get(i);
                var grid = CraftingInput.of(2, 1, List.of(new ItemStack(DYES.get(i)), original));
                var selected = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level);
                if (src.equals(id)) {
                    h.assertTrue(selected.isEmpty(), "The same dye must not use another item");
                    continue;
                }
                var result = selected.orElseThrow().value().assemble(grid);
                var edition = JugcraftGuns.GUNS.get(id);
                h.assertTrue(result.is(edition) && edition.spec() == donor.spec() && edition.name().equals(donor.name()),
                        "Registered finish selects the Drover play profile");
                h.assertTrue(GunItem.loaded(result) == 4 && GunItem.attachments(result).equals(List.of("reflex_sight"))
                        && result.getHoverName().equals(original.getHoverName()), "Preserve the stack on " + src + " to " + id);
                h.assertTrue(original.is(JugcraftGuns.GUNS.get(src)) && GunItem.loaded(original) == 4,
                        "Previewing a recipe must preserve the input");
            }
        }
        h.succeed();
    }
}
