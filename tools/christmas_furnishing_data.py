"""Survival recipes, unlocks, drops and names for the owner's November 22 decoration designs."""
import json
from christmas_toy_railway import ASSETS, DATA, write

# The first symbol in each key is a survival-obtainable ingredient that teaches the recipe.
DESIGNS = {
    "cranberry_bead_chain": ("Cranberry Bead Chain", ["BTB", "LSL"], dict(B="sweet_berries", T="string", L="spruce_leaves", S="spruce_button"), 3),
    "harbour_window_star": ("Harbour Window Star", [" G ", "DLD", " G "], dict(G="gold_nugget", D="cyan_stained_glass_pane", L="glowstone_dust"), 1),
    "hearth_candle_pyramid": ("Hearth Candle Pyramid", [" F ", "CTC", "WSW"], dict(C="white_candle", F="birch_trapdoor", T="stick", W="spruce_planks", S="gold_nugget"), 1),
    "gatehouse_nutcracker": ("Gatehouse Nutcracker", [" B ", "GRG", "WSW"], dict(W="spruce_planks", B="black_wool", G="gold_nugget", R="red_wool", S="stick"), 1),
    "snow_capped_bollard": ("Snow-Capped Bollard", [" S ", "TLT", " I "], dict(S="snowball", L="stripped_spruce_log", T="string", I="iron_nugget"), 2),
    "garland_boulevard_lamp": ("Garland Boulevard Lamp", ["GCL"," S ","ISI"], dict(L="lantern", G="spruce_leaves", C="red_wool", S="stripped_spruce_log", I="iron_ingot"), 1),
    "candy_cane_postbox": ("Candy-Cane Postbox", ["GRG","IPI"," Q "], dict(R="red_wool", G="gold_nugget", I="iron_nugget", P="paper", Q="quartz"), 1),
    "evergreen_light_swag": ("Lit Evergreen Garland", ["T T","LGL"," B "], dict(L="spruce_leaves", T="string", G="glowstone_dust", B="sweet_berries"), 3),
    "starlight_parcel_fir": ("Starlight Parcel Fir", [" S ","LGL","PRP"], dict(L="spruce_leaves", S="gold_ingot", G="glowstone_dust", P="paper", R="red_wool"), 1),
    "gingerbread_bench": ("Gingerbread Bench", [" C ","PSP","F F"], dict(P="spruce_planks", C="jugcraft:gingerbread_cookie", S="sugar", F="spruce_fence"), 1),
    "top_hat_snowman": ("Top-Hat Snowman", [" B ","CRC"," S "], dict(S="snow_block", B="black_carpet", C="coal", R="red_wool"), 1),
    "candy_cane_hedgerow": ("Candy-Cane Hedgerow", ["Q R","LGL"], dict(L="spruce_leaves", Q="quartz", R="red_dye", G="glowstone_dust"), 2),
    "lantern_hedge_post": ("Lantern Hedge Post", [" L "," F "," S "], dict(L="lantern", F="spruce_fence", S="spruce_slab"), 1),
    "ribboned_table_fir": ("Ribboned Table Fir", [" N "," L ","RPR"], dict(L="spruce_sapling", N="gold_nugget", R="red_dye", P="flower_pot"), 1),
    "copper_chamberstick": ("Copper Chamberstick", [" T "," NC"," C "], dict(T="white_candle", N="gold_nugget", C="copper_ingot"), 1),
    "iced_gingerbread_plate": ("Iced Gingerbread Plate", ["CSC"," B "], dict(C="jugcraft:gingerbread_cookie", S="sugar", B="bowl"), 1),
    "red_bow_panel_wreath": ("Red-Bow Evergreen Wreath", ["LLL","L L"," R "], dict(L="spruce_leaves", R="red_wool"), 1),
    "woven_yuletide_runner": ("Woven Yuletide Runner", ["TGT","RRR"], dict(R="red_carpet", T="string", G="yellow_dye"), 3),
    "ribboned_parcel_stack": ("Ribboned Parcel Stack", [" ST","PRP","PWP"], dict(P="paper", S="string", T="yellow_dye", R="red_dye", W="spruce_planks"), 1),
}
SQUARE = ("starlight_parcel_fir", "gingerbread_bench", "top_hat_snowman", "candy_cane_hedgerow", "lantern_hedge_post")


UNIFORM_TOOLTIPS = {
    "tooltip.jugcraft.nutcracker.dress": "Use on an Iron Golem to dress it as a giant soldier.",
    "tooltip.jugcraft.nutcracker.remove": "Crouch and use shears to take the uniform back."
}


def generate():
    names = {}
    for name,(display,pattern,ingredients,count) in DESIGNS.items():
        id_ = "jugcraft:" + name
        keys = {k:v if ":" in v else "minecraft:"+v for k,v in ingredients.items()}
        # Trim the outer columns together, as Minecraft's shaped recipe matcher does.
        left = min(len(row)-len(row.lstrip()) for row in pattern)
        right = max(len(row.rstrip()) for row in pattern)
        pattern = [row[left:right] for row in pattern]
        condition = [{"condition":"jugcraft:feature_enabled","feature":"agriculture"}]
        write(DATA/f"recipe/{name}.json", {"type":"minecraft:crafting_shaped","category":"building",
              "fabric:load_conditions":condition,"pattern":pattern,"key":keys,"result":{"id":id_,"count":count}})
        ingredient = next(iter(keys.values()))
        write(DATA/f"advancement/recipes/building/{name}.json", {"parent":"minecraft:recipes/root",
              "fabric:load_conditions":condition,
              "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":ingredient}]}}},
              "rewards":{"recipes":[id_]}})
        drop = {"type":"minecraft:survives_explosion"}
        segment = ({"half":"lower"} if name in ("starlight_parcel_fir","top_hat_snowman","gatehouse_nutcracker")
                   else {"part":"0"} if name=="garland_boulevard_lamp" else None)
        if segment is not None:
            drop = {"type":"minecraft:all_of","terms":[drop,{"type":"minecraft:match_block","blocks":id_,"state":segment}]}
        write(DATA/f"loot_table/blocks/{name}.json", {"type":"minecraft:block","pools":[{"rolls":1,
              "condition":drop,"entries":[{"type":"minecraft:item","name":id_}]}],"random_sequence":"jugcraft:blocks/"+name})
        if name == "starlight_parcel_fir":
            display_id = id_+"_display"
            display_drop = {"type":"minecraft:all_of","terms":[{"type":"minecraft:survives_explosion"},
                            {"type":"minecraft:match_block","blocks":display_id,"state":{"part":"0"}}]}
            write(DATA/f"loot_table/blocks/{name}_display.json", {"type":"minecraft:block","pools":[{"rolls":1,
                  "condition":display_drop,"entries":[{"type":"minecraft:item","name":id_}]}],
                  "random_sequence":"jugcraft:blocks/"+name})
            names["block.jugcraft."+name+"_display"] = display
        if name in SQUARE:
            write(ASSETS/f"items/{name}.json",{"model":{"type":"minecraft:model","model":"jugcraft:item/"+name}})
        names["block.jugcraft."+name] = display

    names.update(UNIFORM_TOOLTIPS)
    path = ASSETS/"lang/en_us.json"
    # Insert only the new keys, preserving the formatting and ordering of unrelated translations.
    content = path.read_text(encoding="utf8")
    existing = json.loads(content)
    missing = {key:value for key,value in names.items() if key not in existing}
    if missing:
        pos = content.index("\n")+1
        lines = "".join("  "+json.dumps(key)+": "+json.dumps(value)+",\n" for key,value in sorted(missing.items()))
        path.write_text(content[:pos]+lines+content[pos:],encoding="utf8")


if __name__ == "__main__":
    generate()

