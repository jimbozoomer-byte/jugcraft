"""Bellmarket's shellfish garden. Original work by OpenAI Codex (GPT-6)."""
from bellwater_art import generate as art
from lunaryan import loot
from wayfarer import A, D, J, M, discovery, read, recipe, save, tag

BASKET = "canal_mussel_basket"
MUSSEL = "bellwater_mussel"
NACRE = "bellwater_nacre"
TILE = "bellwater_nacre_tile"
SOUP = "bellmarket_chowder"
SKIFF = "bell_willow_market_skiff"

TEXT = {
    "short_load": "The keeper needs %1$s × %2$s in the hold. Your sample stays in hand.",
    "landed": "Unloaded %1$s × %2$s from the hold. Earned one Selenite.",
    "empty": "Empty basket. Submerge it and use one live Bellwater Mussel to start a colony.",
    "dry": "Dry basket. Set it in water or fill it with a water bucket.",
    "seeded": "The young mussel takes hold. Leave open water beside the basket.",
    "already": "This basket already has a colony. Gather the open shells with an empty hand.",
    "water": "The colony needs open water beside the basket to feed.",
    "growing": "The shells are closed. Come back when you see the pearl lining.",
    "harvest": "Two mussels and a piece of nacre. The brood stays in the basket.",
}


def ref(key):
    return dict(model=J+"block/"+key)


def generate():
    art()
    strings = read(A/"lang/en_us.json")
    for name, title in [(BASKET,"Canal Mussel Basket"), (SOUP,"Bellmarket Chowder"),
                        (TILE,"Bellwater Nacre Tile"), (MUSSEL,"Live Bellwater Mussel"), (NACRE,"Bellwater Nacre")]:
        prefix = "item" if name in (MUSSEL, NACRE) else "block"
        strings[prefix+".jugcraft."+name] = title
    for prefix in ("item","entity"):
        strings[prefix+".jugcraft."+SKIFF] = "Bell Willow Market Skiff"
    strings.update({"bellwater.jugcraft."+k:v for k,v in TEXT.items()})
    save(A/"lang/en_us.json", dict(sorted(strings.items())))
    for key in (MUSSEL, NACRE, SKIFF):
        save(A/f"models/item/{key}.json", dict(parent=M+"item/generated", textures=dict(layer0=J+"item/"+key)))
        save(A/f"items/{key}.json", dict(model=dict(type=M+"model", model=J+"item/"+key)))
    for key in (BASKET, TILE, SOUP):
        variants = {f"colony={age}":ref(BASKET+"_"+str(age)) for age in range(4)} if key == BASKET else {"":ref(key)}
        save(A/f"blockstates/{key}.json", dict(variants=variants))
        save(A/f"items/{key}.json", dict(model=dict(type=M+"model", **ref(BASKET+"_0" if key==BASKET else key))))
        loot(key)
    save(A/f"models/block/{TILE}.json", dict(parent=M+"block/cube_all", textures=dict(all=J+"block/"+TILE)))
    path = D/f"loot_table/blocks/{BASKET}.json"
    drops = read(path)
    # Moving a seeded basket gives back one starter. Harvesting the mature
    # colony in place instead gives food and nacre and preserves the brood.
    drops["pools"].append(dict(rolls=1, entries=[dict(type=M+"item",name=J+MUSSEL)],
        condition=dict(type=M+"all_of", terms=[dict(type=M+"survives_explosion"),
            dict(type=M+"inverted",term=dict(type=M+"match_block",blocks=J+BASKET,state=dict(colony="0")))])))
    save(path,drops)
    tag("minecraft/tags/block/mineable/axe",[BASKET])
    tag("minecraft/tags/block/mineable/pickaxe",[TILE])
    tag("minecraft/tags/block/blocks_motion_no_leaves",[TILE])
    recipe(BASKET, ["S S","PPP"], dict(S="#minecraft:stick",P="bell_willow_planks"))
    save(D/f"recipe/{SOUP}.json", dict(type=M+"crafting_shapeless", category="misc",
        ingredients=[J+MUSSEL,J+MUSSEL,J+"milkglass_cloud_cheese",M+"bowl"],result=dict(id=J+SOUP,count=1)))
    recipe(TILE, ["NN","CC"], dict(N=NACRE,C="moon_chalk"),4)
    recipe(SKIFF,["PBP","PPP"],dict(P="bell_willow_planks",B=BASKET))
    tag("minecraft/tags/item/chest_boats",[SKIFF])
    tag("minecraft/tags/entity_type/boat",[SKIFF])
    discovery(BASKET,SKIFF)
    discovery(MUSSEL,SOUP,BASKET)
    discovery(NACRE,TILE)


if __name__=="__main__":
    generate()
