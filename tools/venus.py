"""Venus terrain, orchid market goods and native resource definitions. OpenAI Codex (GPT-6)."""
import json
from wayfarer import A, D, J, M, read, save, tag, recipe, discovery
from lunaryan import loot

BLOCKS = {
    "venus_scoria": "Violet Scoria", "cloudwillow_wicker": "Cloudwillow Wicker",
    "cloudwillow_deck": "Cloudwillow Decking", "marigold_lift_silk": "Marigold Lift Silk",
    "plum_lift_silk": "Plum Lift Silk", "orchid_greenhouse_glass": "Orchid Greenhouse Glass",
    "orchid_greenhouse_pane": "Orchid Greenhouse Pane", "nectar_harbor_light": "Nectar Harbor Light",
    "perfume_orchid_basket": "Perfume Orchid Basket", "cloudwillow_rail": "Cloudwillow Rail",
    "cloudwillow_hurdle": "Cloudwillow Hurdle", "orchid_perfumer_counter": "Orchid Perfumer's Counter",
    "floating_fleece_cushion": "Floating Fleece Cushion", "orchid_market_canvas": "Orchid Market Canvas",
    "cloudwillow_riggers_bench": "Cloudwillow Rigger’s Bench",
}
ITEMS = {"buoyant_fleece":"Buoyant Fleece", "balloon_sheep_spawn_egg":"Balloon Sheep Spawn Egg", "orchid_nectar":"Perfumed Nectar Bell", "lantern_pollen":"Lantern Pollen",
         "orchid_apothecary_spawn_egg":"Orchid Apothecary Spawn Egg", "lantern_moth_spawn_egg":"Lantern Moth Spawn Egg"}


def world():
    dimension = read(D/"dimension/mars.json")
    dimension.update(type=J+"venus")
    dimension["generator"].update(settings=J+"venus",biome_source=dict(type=M+"fixed",biome=J+"orchid_cloud_sea"))
    save(D/"dimension/venus.json",dimension)
    sky = read(D/"dimension_type/moon.json")
    sky["ambient_light"] = .38
    sky["attributes"].update({M+"visual/ambient_light_color":"#ead4c3",M+"visual/fog_color":"#e5af80",
                              M+"visual/sky_color":"#edbf96",M+"visual/sky_light_color":"#ffefd4"})
    save(D/"dimension_type/venus.json",sky)
    biome = read(D/"worldgen/biome/orbit.json")
    biome.update(temperature=1.8,features=[[] for _ in range(10)]+[[J+"orchid_flotilla"]])
    biome["attributes"].update({M+"visual/sky_color":"#edbf96",M+"visual/fog_color":"#e5af80",
                                M+"visual/water_fog_color":"#64546a"})
    biome["effects"]["water_color"]="#8d7472"
    save(D/"worldgen/biome/orchid_cloud_sea.json",biome)
    terrain = read(D/"worldgen/noise_settings/moon.json")
    terrain.update(default_block=J+"venus_scoria",material_rule={"type":M+"sequence","sequence":[
        M+"bedrock_floor",{"type":M+"block","result_state":J+"venus_scoria"}]})
    save(D/"worldgen/noise/venus_calderas.json",dict(base_octave=-6,octave_count=3,
        base_amplitude=.88,amplitude_modifiers=[1,.38,.15]))
    # A folded crust far beneath the shipping lanes. The upper cap keeps a clear approach over every flotilla.
    gradient=dict(type=M+"gradient",axis="y",from_coordinate=14,to_coordinate=64,from_value=1.0,to_value=-1.0)
    ripples=dict(type=M+"noise",noise=J+"venus_calderas",xz_scale=1.35,y_scale=.12)
    terrain["noise_router"].update(chunk_surface_level=56.0,final_density=dict(type=M+"interpolated",
        cell_size_xz=4,cell_size_y=4,input=dict(type=M+"add",left=gradient,
            right=dict(type=M+"clamp",input=ripples,min=-.85,max=.85))))
    save(D/"worldgen/noise_settings/venus.json",terrain)
    save(D/"worldgen/feature/orchid_flotilla.json",dict(type=J+"orchid_flotilla"))
    save(D/"worldgen/placed_feature/orchid_flotilla.json",dict(feature=J+"orchid_flotilla",placement=[dict(type=M+"biome")]))


def glazing():
    base="rime_glass_pane"
    pane="orchid_greenhouse_pane"
    layout=read(A/f"blockstates/{base}.json")
    for part in layout["multipart"]:
        part["apply"]["model"]=part["apply"]["model"].replace(base,pane)
    save(A/f"blockstates/{pane}.json",layout)
    for suffix in ["post","side","noside","side_alt","noside_alt"]:
        model=read(A/f"models/block/{base}_{suffix}.json")
        model["textures"]={key:dict(sprite=J+"block/"+("orchid_pane_edge" if key=="edge" else "orchid_greenhouse_glass"),
                                     force_translucent=True) for key in model["textures"]}
        save(A/f"models/block/{pane}_{suffix}.json",model)


def rails():
    for source, name, suffixes in [
        ("bell_willow_fence", "cloudwillow_rail", ["post", "side", "inventory"]),
        ("reed_fence_gate", "cloudwillow_hurdle", ["", "open", "wall", "wall_open"])]:
        state = json.dumps(read(A/f"blockstates/{source}.json")).replace(source,name)
        save(A/f"blockstates/{name}.json",json.loads(state))
        for s in suffixes:
            suffix = "_"+s if s else ""
            parent = ("fence_"+s if name=="cloudwillow_rail" else "template_fence_gate"+suffix)
            save(A/f"models/block/{name}{suffix}.json",dict(parent=M+"block/"+parent,textures={"texture":J+"block/cloudwillow_wicker"}))


def generate():
    from venus_art import surfaces, baskets, icons, sky
    from orchid_residents import generate as residents
    world()
    surfaces()
    baskets()
    icons()
    sky()
    residents()
    from venus_flock_art import sheep, wares
    sheep()
    wares()
    rails()
    glazing()
    for name in BLOCKS:
        item_model=J+"block/"+name
        if name=="perfume_orchid_basket":
            variants={}
            for amber in (True,False):
                for stage in range(4):
                    model=f"{name}_{'gold' if amber else 'rose'}_{stage}"
                    variants[f"amber={str(amber).lower()},stage={stage}"]={"model":J+"block/"+model}
            save(A/f"blockstates/{name}.json",dict(variants=variants))
            item_model=J+"block/"+name+"_gold_1"
        elif name=="orchid_perfumer_counter":
            save(A/f"blockstates/{name}.json",dict(variants={f"facing={f}":dict(model=item_model,y=y)
                for f,y in [("north",0),("east",90),("south",180),("west",270)]}))
        elif name in ("floating_fleece_cushion","cloudwillow_riggers_bench"):
            save(A/f"blockstates/{name}.json",dict(variants={"":dict(model=item_model)}))
        elif name=="cloudwillow_rail":
            item_model += "_inventory"
        elif name=="cloudwillow_hurdle":
            pass  # The multipart pen uses the same gate model in hand.
        elif name=="orchid_greenhouse_pane":
            save(A/f"models/item/{name}.json",dict(parent=M+"item/generated",textures=dict(layer0=J+"block/orchid_greenhouse_glass")))
            item_model=J+"item/"+name
        else:
            tex=J+"block/"+name
            material=dict(sprite=tex,force_translucent=True) if name=="orchid_greenhouse_glass" else tex
            save(A/f"models/block/{name}.json",dict(parent=M+"block/cube_all",textures={"all":material}))
            save(A/f"blockstates/{name}.json",dict(variants={"":dict(model=item_model)}))
        save(A/f"items/{name}.json",dict(model=dict(type=M+"model",model=item_model)))
        loot(name)
    for name in ITEMS:
        save(A/f"models/item/{name}.json",dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+name)))
        save(A/f"items/{name}.json",dict(model=dict(type=M+"model",model=J+"item/"+name)))
    from hot_air_balloon import KINDS, SHAPED
    from hot_air_balloon_data import assets as balloon_assets
    from hot_air_balloon_textures import orchid as paint_envelope, balloon_item
    lang=read(A/"lang/en_us.json")
    balloon_assets(A,save,lang)
    paint_envelope().save(A/"textures/entity/hot_air_balloon/envelope_orchid.png")
    balloon_item("orchid").save(A/"textures/item/orchid_trade_balloon.png")
    balloon=KINDS["orchid"]["item"]
    spec=next(row for row in SHAPED if row["id"]==balloon)
    flight_recipe=read(D/"recipe/harvest_moon_balloon.json")
    flight_recipe.update(pattern=spec["pattern"],key=spec["key"],result=dict(id=J+balloon,count=1))
    save(D/f"recipe/{balloon}.json",flight_recipe)
    lang.update({"block.jugcraft."+k:v for k,v in BLOCKS.items()})
    lang.update({"item.jugcraft."+k:v for k,v in ITEMS.items()})
    lang.update({"entity.jugcraft.balloon_sheep":"Balloon Sheep", "venus.jugcraft.fleece_growing":"The new fleece is beginning to swell.",
        "entity.jugcraft.orchid_apothecary":"Orchid Apothecary","entity.jugcraft.lantern_moth":"Lantern Moth",
        "biome.jugcraft.orchid_cloud_sea":"Orchid Cloud Sea",
        "venus.jugcraft.bloom_0":"New shoots. Bright light opens the buds. Pink or orange dye changes their color.",
        "venus.jugcraft.bloom_1":"An open orchid. Dust it with Lantern Pollen or lead a moth here from the other color.",
        "venus.jugcraft.bloom_2":"The pollinated bells are swelling. Keep the basket in the light.",
        "venus.jugcraft.bloom_3":"The nectar bells are full.",
        "venus.jugcraft.apothecary":"Pick the heavy bells from our nursery barges. Lead lantern moths with nectar to carry pollen between rose and gold flowers. Bring me the harvest for greenhouse panes, fresh air or passage home."})
    lang.update({"venus.jugcraft.kept_moth":"This moth already tends another gardener's beds.",
                 "venus.jugcraft.roost":"The moth will tend orchids within ten blocks of this roost."})
    guide="screen.jugcraft.flight_guide."
    lang.update({guide+"section.venus":"Venus",guide+"orchid_flotilla":"Land at the orchid flotilla",
        guide+"orchid_flotilla.body":"Choose Venus on the flight chart. Bring a sealed suit and return fuel. Land on the broad fan at the bow and follow the deck under the marigold balloon. Two gangways lead to high and low nurseries. Beneath Y96, shelter orchids with greenhouse glass within eight blocks overhead.",
        guide+"perfume_orchids":"Tend perfume orchids",
        guide+"perfume_orchids.body":"Pick the heavy hanging bells for nectar and pollen. New shoots open in good light. Dust an open flower with pollen or let a Lantern Moth carry it from the other color. Feed moths nectar to breed them. Sneak-feed a moth nectar to set its home garden.",
        guide+"orchid_market":"Trade with the apothecary",
        guide+"orchid_market.body":"Bring nectar bells to the moth beneath the balloon for starter baskets, greenhouse panes, harbor lights and lantern moths. An empty EVA cylinder and one bell buy fresh air. Twelve measures of pollen buy one return fuel."})
    lang.update({guide+"buoyant_flock":"Shear the balloon sheep",
        guide+"buoyant_flock.body":"Follow the lower nursery's gangplank through the fleece pen gate. Shear adult balloon sheep for two or three tufts. Feed a shorn adult a nectar bell to regrow its fleece in two minutes. Sew fleece and wicker into a soft landing cushion.",
        guide+"trade_winds":"Sail the orchid trade winds",
        guide+"trade_winds.body":"Weave four tufts and three wicker blocks around a burner and pollen. Buy a burner and charcoal at the counter. Set up on the lower nursery’s freight quay. Hold jump for heat, back to vent. From your basket, fly east below Y149, west at Y155–166, north at Y173–181 and south above Y187. The next port is about 224 blocks away."})
    save(A/"lang/en_us.json",lang)
    tag("minecraft/tags/block/mineable/pickaxe",["venus_scoria","orchid_greenhouse_glass","orchid_greenhouse_pane"])
    tag("minecraft/tags/block/mineable/axe",["cloudwillow_wicker","cloudwillow_deck","perfume_orchid_basket"])
    tag("minecraft/tags/block/blocks_motion_no_leaves", [k for k in BLOCKS if k != "perfume_orchid_basket"])
    tag("minecraft/tags/block/fences",["cloudwillow_rail"])
    tag("minecraft/tags/block/fence_gates",["cloudwillow_hurdle"])
    tag("minecraft/tags/block/mineable/axe",["cloudwillow_rail","cloudwillow_hurdle","orchid_perfumer_counter","cloudwillow_riggers_bench"])
    recipe("cloudwillow_riggers_bench",["DD","WW"],dict(D="cloudwillow_deck",W="cloudwillow_wicker"),1)
    recipe("floating_fleece_cushion",["FF","WW"],dict(F="buoyant_fleece",W="cloudwillow_wicker"),1)
    recipe("orchid_market_canvas",["PF","FP"],dict(F="buoyant_fleece",P="lantern_pollen"),4)
    recipe("cloudwillow_rail",["WDW","WDW"],dict(W="cloudwillow_wicker",D="cloudwillow_deck"),6)
    recipe("cloudwillow_hurdle",["DWD","DWD"],dict(W="cloudwillow_wicker",D="cloudwillow_deck"),3)
    recipe("orchid_perfumer_counter",["GN","DW"],dict(G="orchid_greenhouse_glass",N="orchid_nectar",D="cloudwillow_deck",W="cloudwillow_wicker"),1)
    discovery("buoyant_fleece","floating_fleece_cushion","orchid_market_canvas",balloon)
    discovery("cloudwillow_wicker","cloudwillow_rail","cloudwillow_hurdle","cloudwillow_riggers_bench")
    recipe("orchid_greenhouse_pane",["GGG","GGG"],dict(G="orchid_greenhouse_glass"),16)
    discovery("orchid_greenhouse_glass","orchid_greenhouse_pane","orchid_perfumer_counter")


if __name__=="__main__":
    generate()
