"""Bluebell Christmas and the chocolate shop. Generate models, survival data and names together."""
import json
import bluebell_art as art
import winter_tiles
from model_writer import FACING_Y
from santa_table import LOAD_CONDITIONS

DECOR = {
    "theatre": ("Sugar Plum Ballet Theatre", "cherry_planks light_blue_wool paper gold_nugget pink_dye"),
    "ballerina": ("Porcelain Snow Ballerina", "clay_ball light_blue_dye pink_dye gold_nugget"),
    "carriage": ("Frost Princess Carriage", "cherry_planks iron_nugget light_blue_dye gold_nugget pink_wool"),
    "polar_bear": ("Blue Scarf Polar Bear", "white_wool light_blue_wool pink_dye string"),
    "seal_pup": ("Lilac Bow Seal Pup", "white_wool purple_dye light_blue_dye string"),
    "piano": ("Bluebell Toy Piano", "note_block light_blue_dye bone_meal gold_nugget"),
    "macaron_stand": ("Christmas Macaron Tower", "sugar wheat pink_dye light_blue_dye gold_nugget clay_ball"),
    "cocoa_tray": ("Cocoa for Two", "cocoa_beans sugar clay_ball clay_ball light_blue_dye pink_dye"),
    "porcelain_fir": ("Blue Porcelain Tree Lamp", "spruce_sapling clay_ball light_blue_dye glowstone_dust"),
    "moon": ("Sugar Moon Night Light", "gold_nugget glowstone_dust string light_blue_dye"),
    "snow_mobile": ("Dancing Snowflake Mobile", "snowball paper string light_blue_dye amethyst_shard"),
    "bells": ("Pastel Bell Cluster Lamp", "gold_nugget copper_ingot glowstone_dust pink_dye light_blue_dye string"),
    "stockings": ("Blue and Lilac Stockings", "light_blue_wool purple_wool white_wool string"),
    "bunny_wreath": ("Snow Bunny Wreath", "spruce_leaves white_wool light_blue_dye pink_dye"),
    "cuckoo_chalet": ("Bluebell Chalet Cuckoo Clock", "clock spruce_planks light_blue_dye snowball"),
    "toy_train": ("Midnight Express Night Light", "iron_nugget oak_planks light_blue_dye glowstone_dust"),
}
WALL = {"stockings","bunny_wreath","cuckoo_chalet"}
HANG = {"moon","snow_mobile","bells"}
LIGHTS = {"porcelain_fir","moon","bells","toy_train"}
# Full name, singular for shapes (if any), ingredients, preferred tool.
TILES = {
    "porcelain": ("Powder Blue Porcelain Bricks","Porcelain Brick","bricks clay_ball light_blue_dye","pickaxe"),
    "boards": ("Frost Painted Boards","Painted Board","spruce_planks white_dye light_blue_dye","axe"),
    "shingles": ("Lilac Scallop Shingles","Lilac Shingle","terracotta purple_dye white_dye","pickaxe"),
    "bow_wallpaper": ("Satin Bow Wallpaper",None,"paper pink_dye light_blue_dye spruce_planks","axe"),
    "wainscot": ("Powder Blue Wainscot",None,"jugcraft:bluebell_boards stick","axe"),
    "lace": ("Gilded Lace Frieze",None,"jugcraft:bluebell_boards string gold_nugget","axe"),
    "snow_star": ("Snow Star Mosaic",None,"jugcraft:bluebell_porcelain snowball gold_nugget","pickaxe"),
    "quilt": ("Pastel Diamond Quilt",None,"light_blue_wool pink_wool gold_nugget","axe"),
    "candy_stripe": ("Pastel Ribbon Stripes",None,"white_wool light_blue_dye pink_dye lime_dye","axe"),
    "milk": ("Milk Chocolate Bricks","Milk Chocolate Brick","bricks cocoa_beans sugar","pickaxe"),
    "dark": ("Dark Chocolate Bricks","Dark Chocolate Brick","bricks cocoa_beans cocoa_beans","pickaxe"),
    "white": ("White Chocolate Bricks","White Chocolate Brick","bricks cocoa_beans sugar milk_bucket","pickaxe"),
    "tablet": ("Snapping Chocolate Squares",None,"jugcraft:chocolate_shop_milk sugar","pickaxe"),
    "wafer": ("Chocolate Wafer Layers",None,"jugcraft:chocolate_shop_milk wheat","pickaxe"),
    "mint_filling": ("Mint Cream Chocolate Layers",None,"jugcraft:chocolate_shop_dark sugar green_dye","pickaxe"),
    "ganache": ("Dripping Ganache Trim",None,"jugcraft:chocolate_shop_dark jugcraft:chocolate_shop_milk","pickaxe"),
    "truffle": ("Gold Leaf Truffle Tile",None,"jugcraft:chocolate_shop_dark gold_nugget","pickaxe"),
    "neapolitan": ("Neapolitan Cream Layers",None,"jugcraft:chocolate_shop_white jugcraft:chocolate_shop_milk pink_dye","pickaxe"),
    "checker": ("Chocolate Checkerboard",None,"jugcraft:chocolate_shop_white jugcraft:chocolate_shop_dark","pickaxe"),
}
WALLED = {"porcelain","milk","dark","white"}


def tile_id(k):
    return ("bluebell_" if k in ("porcelain","boards","shingles","bow_wallpaper","wainscot","lace","snow_star","quilt","candy_stripe")
            else "chocolate_shop_") + k


def recipe(write,data,key,ingredients,count,pattern=None,suffix=""):
    name="jugcraft:"+key
    ids=[v if ":" in v else "minecraft:"+v for v in ingredients.split()]
    spec = (dict(type="minecraft:crafting_shaped",pattern=pattern,key={"X":ids[0]}) if pattern
            else dict(type="minecraft:crafting_shapeless",ingredients=ids))
    spec.update({"category":"building","fabric:load_conditions":LOAD_CONDITIONS,"result":dict(id=name,count=count)})
    write(data/f"recipe/{key}{suffix}.json",spec)
    write(data/f"advancement/recipes/building/{key}{suffix}.json",{
        "parent":"minecraft:recipes/root","fabric:load_conditions":LOAD_CONDITIONS,
        "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":ids[0]}]}}},
        "rewards":{"recipes":["jugcraft:"+key+suffix]}})


def piece(write,assets,data,labels,key,title,states,inventory=None):
    name="jugcraft:"+key
    labels["block.jugcraft."+key]=title
    write(assets/f"blockstates/{key}.json",states)
    write(assets/f"items/{key}.json",{"model":{"type":"minecraft:model","model":"jugcraft:block/"+(inventory or key)}})
    entry={"type":"minecraft:item","name":name}
    pool={"rolls":1,"entries":[entry],"condition":{"type":"minecraft:survives_explosion"}}
    if key.endswith("_slab"):
        del pool["condition"]
        entry["modifier"]=[{"type":"minecraft:set_count","count":2,"condition":{
            "type":"minecraft:match_block","blocks":name,"state":{"type":"double"}}},{"type":"minecraft:explosion_decay"}]
    write(data/f"loot_table/blocks/{key}.json",{"type":"minecraft:block","pools":[pool],"random_sequence":"jugcraft:blocks/"+key})


def generate(write,assets,data):
    import diagonal_connections as dg
    import construction
    lang=assets/"lang/en_us.json"
    labels=json.loads(lang.read_bytes())
    tags={}
    def tag(path,key):
        tags.setdefault(path,[]).append("jugcraft:"+key)
    def model(key,doc):
        write(assets/f"models/block/{key}.json",doc)
    def variant(key):
        return {"model":"jugcraft:block/"+key}

    art.textures(assets)
    assert DECOR.keys()==art.MODELS.keys()
    for k,(title,ingredients) in DECOR.items():
        key="coquette_bluebell_"+k
        states={}
        for lit in ([True,False] if k in LIGHTS else [True]):
            suffix="" if lit else "_off"
            model(key+suffix,art.bake(art.MODELS[k](),lit,1.13 if k in ("polar_bear","seal_pup","ballerina") else 1))
            for face,y in FACING_Y.items():
                state="facing="+face+(",lit="+str(lit).lower() if k in LIGHTS else "")
                states[state]=dict(variant(key+suffix),y=y)
        piece(write,assets,data,labels,key,title,{"variants":states})
        recipe(write,data,key,ingredients,1)
        tag("minecraft/tags/block/mineable/axe",key)

    for k,(title,singular,ingredients,tool) in TILES.items():
        key=tile_id(k)
        winter_tiles.write(assets,key,k)
        tex="jugcraft:block/"+key
        sides=dict(bottom=tex,top=tex,side=tex)
        if k=="ganache":
            sides.update(top="jugcraft:block/chocolate_shop_tablet",bottom="jugcraft:block/chocolate_shop_milk")
        model(key,dict(parent="minecraft:block/cube_bottom_top",textures=sides))
        piece(write,assets,data,labels,key,title,{"variants":{"":variant(key)}})
        recipe(write,data,key,ingredients,4 if not ingredients.startswith("jugcraft:") else (2 if ingredients.count("jugcraft:")==2 else 1))
        if k in ("milk","dark","white"):
            extra={"milk":"sugar","dark":"cocoa_beans","white":"milk_bucket"}[k]
            recipe(write,data,key,"jugcraft:cavern_block_of_chocolate bricks "+extra,6,suffix="_from_cavern")
        mine="minecraft/tags/block/mineable/"+tool
        tag(mine,key)
        if not singular:continue
        for form,pattern,count in (("stairs",["X  ","XX ","XXX"],4),("slab",["XXX"],6),("wall",["XXX","XXX"],6)):
            if form=="wall" and k not in WALLED:continue
            name=key+"_"+form
            inv=name
            if form=="stairs":
                for end,t in (("","stairs"),("_inner","inner_stairs"),("_outer","outer_stairs")):
                    model(name+end,dict(parent="minecraft:block/"+t,textures=sides))
                states=construction.stairs_blockstate("jugcraft:block/"+name)
            elif form=="slab":
                for end in ("","_top"):
                    model(name+end,dict(parent="minecraft:block/slab"+end,textures=sides))
                states={"variants":{"type=bottom":variant(name),"type=top":variant(name+"_top"),"type=double":variant(key)}}
            else:
                for end in ("post","side","side_tall","inventory"):
                    t="wall_inventory" if end=="inventory" else "template_wall_"+end
                    model(name+"_"+end,dict(parent="minecraft:block/"+t,textures={"wall":tex}))
                inv=name+"_inventory"
                states=json.loads(json.dumps({"multipart":dg.vanilla_wall(name)[0]}).replace("minecraft:block/","jugcraft:block/"))
                tag("jugcraft/tags/block/connects_diagonally",name)
                tag("minecraft/tags/block/walls","diagonal_"+name)
                tag(mine,"diagonal_"+name)
                dg.write_standard_wall(write,assets,"jugcraft",name)
            piece(write,assets,data,labels,name,singular+" "+form.title(),states,inv)
            recipe(write,data,name,"jugcraft:"+key,count,pattern)
            tag(mine,name)
            for registry in ("block","item"):
                tag(f"minecraft/tags/{registry}/{form}s" if form!="stairs" else f"minecraft/tags/{registry}/stairs",name)
    for path,values in tags.items():
        target=data.parent/(path+".json")
        doc=json.loads(target.read_bytes()) if target.exists() else {"replace":False,"values":[]}
        # The general diagonal pass also registers these walls. Keep one canonical
        # order whether we run after that pass or append the collection on its own.
        if path in ("minecraft/tags/block/walls", "jugcraft/tags/block/connects_diagonally"):
            doc["values"] = [v for v in doc["values"] if v not in values]
        doc["values"].extend(v for v in values if v not in doc["values"])
        write(target,doc)
    write(lang,labels)
    lang.write_text(json.dumps(labels,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
