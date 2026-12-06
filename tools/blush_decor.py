"""Recipes and baked models for the second coquette Christmas collection."""
from copy import deepcopy
from functools import lru_cache

import blush_art as art
import blush_firs as firs
from model_writer import FACING_Y

TREES = ("pink_christmas_tree","grand_pink_christmas_tree")
LAMPS = ("snow_cottage","peppermint_lantern","pearl_chandelier")
CATALOG = {
    TREES[0]: ("Pink Christmas Tree", "spruce_sapling pink_dye pink_wool gold_nugget glowstone_dust string"),
    TREES[1]: ("Grand Pink Christmas Tree", "jugcraft:coquette_pink_christmas_tree spruce_sapling spruce_sapling pink_wool gold_ingot glowstone_dust white_carpet paper"),
    "rocking_horse": ("Rose Ribbon Rocking Horse", "cherry_planks stick leather pink_dye gold_nugget"),
    "porcelain_fawn": ("Porcelain Christmas Fawn", "clay_ball sweet_berries pink_dye gold_nugget"),
    "ribbon_teddy": ("Velvet Bow Teddy Bear", "brown_wool pink_wool string honeycomb"),
    "sugarplum_dancer": ("Sugarplum Ballerina", "clay_ball pink_wool gold_nugget feather"),
    "winter_carousel": ("Sugarplum Musical Carousel", "note_block cherry_planks gold_ingot pink_wool stick"),
    "pink_poinsettia": ("Pink Poinsettia in Porcelain", "flower_pot peony gold_nugget string"),
    "macaron_tree": ("Pastel Macaron Tree Display", "clay_ball sugar pink_dye lime_dye purple_dye"),
    "strawberry_showcake": ("Strawberry Christmas Cake Display", "clay_ball sugar sweet_berries pink_dye gold_nugget"),
    "gift_sleigh": ("Satin Parcel Sleigh", "cherry_slab gold_nugget paper pink_wool string"),
    "heart_wreath": ("Blushing Heart Wreath", "spruce_leaves pink_dye sweet_berries gold_nugget string"),
    "ribbon_festoon": ("Scalloped Pink Ribbon Garland", "pink_wool string white_dye gold_nugget"),
    "bow_mirror": ("Gilded Bow Mirror", "glass_pane gold_ingot pink_wool"),
    "heart_mittens": ("Sweetheart Mittens", "pink_wool pink_wool white_dye string"),
    "ribbon_skates": ("Ribbon-Laced Ice Skates", "leather iron_ingot pink_dye string"),
    "gilt_star": ("Satin Bow Hanging Star", "gold_ingot string pink_dye"),
    "sleigh_bells": ("Twin Brass Sleigh Bells", "jugcraft:brass_ingot jugcraft:brass_ingot string pink_dye"),
    "crystal_icicles": ("Pink Ribbon Crystal Icicles", "glass_pane amethyst_shard string pink_dye"),
    "snow_cottage": ("Snowy Cottage Nightlight", "brick snowball pink_dye glowstone_dust"),
    "peppermint_lantern": ("Pink Peppermint Lantern", "lantern sugar pink_dye gold_nugget"),
    "pearl_chandelier": ("Pearl Drop Chandelier", "jugcraft:cavern_pearl gold_ingot pink_dye candle glowstone_dust"),
}


@lru_cache(maxsize=2)
def sections(name):
    return firs.sections(name==TREES[1])


def states(name,model):
    parts = []
    for facing in FACING_Y:
        groups = enumerate(sections(name)) if name in TREES else [(None,(None,True))]
        for i,(_,lights) in groups:
            when = {"facing":facing}
            if i is not None:
                when["part"] = str(i)
            key = name + ("_base" if i is None else f"_{i}")
            parts.append({"when":when,"apply":model(key,facing)})
            if lights:
                for lit in ("false","true"):
                    parts.append({"when":dict(when,lit=lit),"apply":model(key+"_"+lit,facing)})
    return {"multipart":parts}


def bulbs(parts,on):
    result = deepcopy(parts)
    for p in result:
        if on:
            p["light_emission"] = 15
        else:
            for face in p["faces"].values():
                face["texture"] = "#linen"
    return result


def models(write,assets):
    def save(key,parts,gui=1):
        write(assets / f"models/block/coquette_{key}.json",art.mesh(parts,gui))
    def switch(key,parts,lights):
        save(key,parts)
        if lights:
            for on in (False,True):
                save(key+"_"+str(on).lower(),bulbs(lights,on))
    for key,parts in (*art.mantel(),*art.walls(),*art.hanging()):
        save(key,parts)
    for key,parts,lights in art.lamps():
        switch(key+"_base",parts,lights)
        save(key,parts+bulbs(lights,True))
    for key in TREES:
        for i,(parts,lights) in enumerate(sections(key)):
            switch(f"{key}_{i}",parts,lights)
        save(key,firs.inventory(key==TREES[1]),1.17)
