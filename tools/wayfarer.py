"""Wayfarer flight resources for Minecraft 26.3. OpenAI Codex (GPT-6).

The Moon uses ordinary per-world noise and biome data. No per-save installation,
runtime terrain painter, or generated structure writes to existing chunks.
"""
import json
from pathlib import Path

R = Path(__file__).resolve().parents[1] / "src/main/resources"
A, D = R / "assets/jugcraft", R / "data/jugcraft"
J, M = "jugcraft:", "minecraft:"
BLOCKS = {
    "launch_plating": "Launch Plating", "orbital_hull": "Orbital Hull",
    "orbital_rib": "Orbital Frame Rib", "orbital_glass": "Orbital Glass",
    "orbital_strip_light": "Orbital Strip Light", "lunar_regolith": "Lunar Regolith",
    "lunar_basalt": "Lunar Basalt", "lunar_selenite": "Ringing Selenite",
}
STATION = {"station_life_support":"Station Life Support", "pressure_bulkhead":"Interlocking Pressure Bulkhead"}
ITEMS = {
    "wayfarer_berth_card": "Wayfarer Berth Card",
    "wayfarer_lander": "Wayfarer Lunar Lander", "orbital_fuel": "Orbital Fuel",
    "eva_air_cylinder": "Empty EVA Air Cylinder", "eva_full_cylinder": "Full EVA Air Cylinder",
    "eva_helmet": "EVA Bubble Helmet", "eva_life_pack": "EVA Life Pack",
    "eva_trousers": "EVA Suit Trousers", "eva_boots": "EVA Boots",
}


def read(p):
    return json.loads(p.read_text(encoding="utf8"))


def save(p, obj):
    if "models" in p.parts and isinstance(obj, dict) and obj.get("elements"):
        import model_writer
        obj = dict(obj, elements=list(obj["elements"]))
        model_writer.finish_elements(obj["elements"])
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(obj, ensure_ascii=False, indent=2)+"\n", encoding="utf8", newline="\n")


def tag(path, ids):
    p = R/"data"/(path+".json")
    data = read(p) if p.exists() else {"replace": False, "values": []}
    data["values"].extend(J+k for k in ids if J+k not in data["values"])
    save(p, data)


def recipe(name, pattern, key, count=1):
    save(D/"recipe"/(name+".json"), dict(type=M+"crafting_shaped", category="misc", pattern=pattern,
        key={k:(v[1:] if v.startswith("#") else J+v) for k, v in key.items()},
        result=dict(id=J+name, count=count)))


def discovery(trigger, *outputs):
    """Reveal a related group in the vanilla recipe book on finding its first material."""
    for output in outputs:
        path=D/"recipe"/(output+".json")
        if read(path)["result"]["id"]!=J+output:
            raise ValueError(f"Review flight discovery for {output}")
    save(D/"advancement/recipes/wayfarer"/(trigger+".json"),dict(
        parent=M+"recipes/root",
        criteria=dict(sample=dict(trigger=M+"inventory_changed",conditions=dict(items=[dict(items=J+trigger)]))),
        rewards=dict(recipes=[J+k for k in outputs])))


def recipes():
    aluminum, steel, wire, rubber = "aluminum_plate", "steel_plate", "copper_wire", "rubber"
    glass, iron, wool = "#minecraft:glass", "#minecraft:iron_ingot", "#minecraft:white_wool"
    recipe("wayfarer_berth_card", ["PGP"," C "],dict(P="#minecraft:paper",G="#minecraft:glow_ink_sac",C="#minecraft:compass"))
    recipe("orbital_hull", [" A ","AIA"," A "], dict(A=aluminum,I=iron), 16)
    recipe("orbital_rib", ["SHS"], dict(S=steel,H="orbital_hull"), 4)
    recipe("orbital_glass", ["GGG","GHG","GGG"], dict(G=glass,H="orbital_hull"), 8)
    recipe("orbital_strip_light", ["GCG","HHH"], dict(G=glass,C="#minecraft:glowstone",H="orbital_hull"), 4)
    recipe("launch_plating", ["SRS","HCH","SRS"], dict(S=steel,R="orbital_rib",H="orbital_hull",C="basic_circuit"))
    recipe("wayfarer_lander", ["ACA","GHG","MEM"], dict(A=aluminum,C="advanced_circuit",
        G="orbital_glass",H="orbital_hull",M="electric_motor",E="launch_plating"))
    recipe("orbital_fuel", [" R ","CBC"," A "], dict(R="#minecraft:redstone",C="#minecraft:coal_block",
        B="#minecraft:blaze_powder",A=aluminum), 4)
    recipe("eva_air_cylinder", [" R ","AGA"," A "], dict(R=rubber,A=aluminum,G=glass))
    recipe("eva_helmet", ["AAA","G G"," R "], dict(A=aluminum,G=glass,R=rubber))
    recipe("eva_life_pack", ["W W","ACA","RBR"], dict(W=wool,A=aluminum,C="eva_air_cylinder",R=rubber,B="basic_circuit"))
    recipe("eva_trousers", ["AWA","W W","R R"], dict(A=aluminum,W=wool,R=rubber))
    recipe("station_life_support", ["HRH","MCM","HTH"],dict(H="orbital_hull",R=rubber,M="electric_motor",
        C="basic_circuit",T="eva_air_cylinder"))
    recipe("pressure_bulkhead", ["HRH","GIG","HRH"],dict(H="orbital_hull",R=rubber,G="orbital_glass",
        I="#minecraft:iron_door"),2)
    recipe("eva_boots", ["A A","R R"], dict(A=aluminum,R=rubber))


    discovery("aluminum_plate","orbital_hull","eva_air_cylinder","eva_boots","eva_trousers","eva_helmet","eva_life_pack")
    discovery("orbital_hull","orbital_rib","orbital_glass","orbital_strip_light","launch_plating",
              "station_life_support","pressure_bulkhead")
    discovery("launch_plating","wayfarer_lander","orbital_fuel","wayfarer_berth_card")


def assets():
    names = {**{"block.jugcraft."+k:v for k,v in (BLOCKS|STATION).items()},
             **{"item.jugcraft."+k:v for k,v in ITEMS.items()},
             "entity.jugcraft.wayfarer_lander":"Wayfarer Lunar Lander",
             "biome.jugcraft.orbit":"High Orbit", "biome.jugcraft.moon":"Lunar Highlands",
             "dimension.jugcraft.moon":"Moon", "dimension.jugcraft.orbit":"Orbit"}
    guide = {
        "title": "WAYFARER   /   FIELD GUIDE",
        "tip": "Read /flightguide %s",
        "next": "Next",
        "back": "Previous",
        "pad": "Build a launch site",
        "pad.body": "An Aluminum Plate reveals hull and suit recipes in your recipe book. Make Orbital Hull, Launch Plating and a Wayfarer Lunar Lander. Clear a 5 × 5 column above one plating block.\n\nStand outside the footprint and use the lander on the plating. Mark this spot. Your ship remembers where it left home.",
        "suit": "Take air with you",
        "suit.body": "Wear all four EVA pieces. Use an empty cylinder in Overworld air to fill it. Use the full cylinder to top up the pack you are wearing. Carry a spare.\n\nA full pack lasts 12 minutes in vacuum. Each traveler needs a sealed suit with at least two minutes left to fly out. The cabin saves your air.",
        "crew": "Plot a round trip",
        "crew.body": "Use the ship to board. Open inventory (%1$s) for the chart. The pilot loads Orbital Fuel in the first slot. Each flight costs one, including the trip home.\n\nChoose orbit, the Moon or Mars. A passenger must confirm that route before launch. Either rider can cancel the countdown.",
        "helm": "Pilot and spacewalk",
        "helm.body": "Move forward or back and steer with left and right. Away from Earth, hold jump (%3$s) to climb. In orbit, sprint (%4$s) descends. On the Moon and Mars you descend automatically.\n\nSneak (%2$s) to leave. Floating in orbit with a charged suit, steer normally. Jump rises and sneak descends.",
        "hull": "Start a station",
        "hull.body": "Hover in orbit with Orbital Hull in cargo. Choose Place hull below in the chart to spend one block on a foundation. Step out in your suit and build from there. Leave a clear berth for the ship.\n\nUse solid full blocks or full glass for the shell. Panes, stairs and open doors can leak. Keep each room within 1,024 open cells.",
        "air": "Make breathable air",
        "air.body": "Face Station Life Support into the room. Connect JE power and supply water by bucket or pipe. Inspect its panel to find leaks. Each 1 mB and 24 JE make ten air units.\n\nAt 40% pressure you can breathe. Stored air lasts until used or vented. Fill an empty cylinder at the unit when there are 1,440 spare units above that threshold.",
        "lock": "Keep the air inside",
        "lock.body": "Build a sealed corridor with two bulkheads in line. Point their yellow faces at each other across one to five clear blocks. Keep the chamber within 16 cells to recover air.\n\nUse the exit you want. The other door shuts first. Wait two seconds. Use again to close. A lone door opens directly, so keep your suit on.",
        "moon": "Walk the highlands",
        "gauge": "Read the wall",
        "gauge.body": "Stand outside to place a gauge in a wall. It samples behind it once a second. Use it for the reading. A cross means no verified air. Bars at 40, 65 and 90 percent give comparator signals of 5, 10 and 15.\n\nPortholes seal. Grates pass air. Use an empty hand on bay signs to change the marking. Sneak to go back.",
        "moon.body": "Wait for touchdown. Note the coordinates of your lander and take a spare cylinder. Gravity is weak here. Allow time to land after each jump.\n\nLook for Ringing Selenite in the basalt. Use a crystal in open air to find a listening court. A sealed base with life support works here too.",
        "berth": "Share a landing pad",
        "berth.body": "Use a Berth Card on Launch Plating. Rename it at an anvil if you like. Give a card to another pilot or keep it for your return. Sneak and use to overwrite it.\n\nPut it in the last cargo slot and select its world. Both riders see the pad coordinates. Keep the berth clear for departure. A blocked marked pad cancels transfer and saves fuel.",
        "court": "Answer the heartbeat",
        "court.body": "Use Ringing Selenite in open air for a bearing. Look for a split crown. Use the Cantor’s Stone in front to hear four notes. Their names stay in chat. Play the three carved chimes in that order.\n\nEach visitor can earn one reliquary per site. Keep it as a singing lamp or craft it into two curd cap cuttings.",
        "archive": "Songs under the stone",
        "archive.body": "After solving a court, sneak and use the Cantor with both hands empty. Keep your suit on below. Do the same to return.\n\nUse a crystal on the lower Cantor for a music box. Surround one with eight Lunaryan Ivory Stone for a mural. Start in the middle. Travel east or west to collect all three songs.",
        "dairy": "Grow your own cheese",
        "dairy.body": "Plant on lunar basalt or regolith in light 8 or brighter. Off the Moon, put Star Glass beside it. Pick ripe caps for curds or break them for two cuttings.\n\nCraft four curds into a wheel. Serve four wedges now or age it whole under lunar sky or beside Star Glass. Sneak and use to check a wheel or plate a snack.",
        "home": "Return or call for help",
        "home.body": "Select Overworld to return on one fuel, even if your suit is empty. Taxi back onto the plating if the original berth was blocked. At home, empty the hold and dismount. The owner can sneak and use the empty ship to pack it up.\n\nStranded outside a ship? /jugcraft mayday takes you home. The ship and cargo stay behind. /flighthud toggles your instruments and personal last-exit bearing."
    }
    names.update({"screen.jugcraft.flight_guide."+key:text for key,text in guide.items()})
    p=A/"lang/en_us.json"
    save(p,dict(sorted((read(p)|names).items())))
    for name in [*BLOCKS,*ITEMS]:
        block=name in BLOCKS
        path=("block/" if block else "item/")+name
        save(A/"items"/(name+".json"),dict(model=dict(type=M+"model",model=J+path)))
        model=dict(parent=M+"item/generated",textures=dict(layer0=J+path))
        if block:
            model=dict(parent=M+"block/cube_all",textures=dict(all=J+path))
            if name=="orbital_glass":
                model["textures"]["all"]=dict(sprite=J+path,force_translucent=True)
            if name in ("launch_plating","orbital_rib","orbital_strip_light"):
                model=dict(parent=M+"block/cube_column",textures=dict(side=J+path,end=J+path+"_top"))
            save(A/"blockstates"/(name+".json"),dict(variants={"":dict(model=J+path)}))
            save(D/"loot_table/blocks"/(name+".json"),dict(type=M+"block",pools=[dict(rolls=1,
                entries=[dict(type=M+"item",name=J+name)],condition=dict(type=M+"survives_explosion"))]))
        save(A/"models"/(path+".json"),model)
    save(A/"equipment/eva.json",dict(layers={k:[dict(texture=J+"eva")] for k in ("humanoid","humanoid_leggings")}))
    tag("minecraft/tags/block/blocks_motion_no_leaves",[*BLOCKS,*STATION])
    tag("minecraft/tags/block/mineable/pickaxe",[k for k in BLOCKS|STATION if k!="lunar_regolith"])
    tag("minecraft/tags/block/mineable/shovel",["lunar_regolith"])


def worlds():
    for name in ("orbit","moon"):
        dim=read(D/"dimension_type/meridian.json")
        dim.update(ambient_light=.30 if name=="moon" else .36)
        sky={"minecraft:visual/sky_color":"#020410","minecraft:visual/fog_color":"#090d1c"}
        dim["attributes"].update(sky | {"minecraft:visual/ambient_light_color":"#c1cbea",
            "minecraft:visual/sky_light_color":"#d8e3ff","minecraft:visual/sky_light_factor":.88})
        save(D/"dimension_type"/(name+".json"),dim)
        biome=read(D/"worldgen/biome/meridian.json")
        biome["attributes"].pop("minecraft:visual/ambient_particles",None)
        biome["attributes"].update(sky)
        if name=="orbit":
            gen=read(D/"dimension/meridian.json")["generator"]
            gen["settings"].update(biome=J+name,structure_overrides=[])
        else:
            gen=dict(type=M+"noise",settings=J+"moon",biome_source=dict(type=M+"fixed",biome=J+name))
            biome["features"]=[[] for _ in range(6)]+[[J+"selenite"],[],[],[J+"choir_field",J+"lunar_districts",J+"wild_grove",J+"lunar_survey"]]
        save(D/"worldgen/biome"/(name+".json"),biome)
        save(D/"dimension"/(name+".json"),dict(type=J+name,generator=gen))

    def op(kind, **kw):return dict(type=M+kind,**kw)
    def add(x,y):return op("add",left=x,right=y)
    def mul(x,y):return op("mul",left=x,right=y)
    def noise(name,octave,amps):
        save(D/"worldgen/noise"/(name+".json"),dict(base_octave=octave,octave_count=len(amps),base_amplitude=.9,amplitude_modifiers=amps))
        return op("noise",noise=J+name,xz_scale=1.,y_scale=0.)
    # Rolling highlands with raised rims and shallow bowls around local noise peaks.
    hills=noise("lunar_highlands",-7,[1,.55,.25,.12])
    fine=noise("lunar_dust",-4,[1,.45,.2])
    pits=noise("lunar_basins",-6,[1,.24])
    rim=op("max",left=0.,right=add(1.,mul(-6.,op("abs",input=add(pits,-.47)))))
    bowl=op("clamp",input=mul(5.,add(pits,-.47)),min=0.,max=1.)
    relief=add(add(mul(.38,hills),mul(.045,fine)),add(mul(.14,rim),mul(-.26,bowl)))
    density=add(op("gradient",axis="y",from_coordinate=8,from_value=1.,to_coordinate=152,to_value=-1.),relief)
    router=dict(chunk_surface_level=80.,continents=0.,depth=0.,erosion=0.,ridges=0.,temperature=0.,vegetation=0.,
                final_density=op("interpolated",cell_size_xz=4,cell_size_y=4,input=density))
    surface=op("sequence",sequence=[M+"bedrock_floor",op("condition",if_true=M+"under_floor",
                        then_run=op("block",result_state=J+"lunar_regolith"))])
    save(D/"worldgen/noise_settings/moon.json",dict(default_block=J+"lunar_basalt",default_fluid=M+"air",
         disable_mob_generation=True,legacy_random_source=False,material_rule=surface,noise=dict(height=256,min_y=0),
         noise_router=router,sea_level=0,spawn_target=[],debug_functions=[]))
    save(D/"worldgen/feature/choir_field.json",dict(type=J+"choir_field"))
    save(D/"worldgen/placed_feature/choir_field.json",dict(feature=J+"choir_field",placement=[op("biome")]))
    import lunar_survey
    lunar_survey.generate()
    save(D/"worldgen/feature/wild_grove.json",dict(type=J+"wild_grove"))
    save(D/"worldgen/placed_feature/wild_grove.json",dict(feature=J+"wild_grove",placement=[op("biome")]))
    save(D/"worldgen/feature/lunar_districts.json",dict(type=J+"lunar_districts",schema=1,enabled=True,spacing=2))
    save(D/"worldgen/placed_feature/lunar_districts.json",dict(feature=J+"lunar_districts",placement=[op("biome")]))
    targets=[dict(state=J+"lunar_selenite",target=dict(predicate_type=M+"block_match",block=J+k))
             for k in ("lunar_basalt","lunar_regolith")]
    save(D/"worldgen/feature/selenite.json",op("ore",size=11,discard_chance_on_air_exposure=0.,targets=targets))
    save(D/"worldgen/placed_feature/selenite.json",dict(feature=J+"selenite",placement=[
        op("rarity_filter",chance=3),op("in_square"),op("heightmap",heightmap="WORLD_SURFACE_WG"),op("biome")]))


def station():
    facing=dict(north=0,east=90,south=180,west=270)
    vent,door=STATION
    for k in STATION:
        save(A/"items"/(k+".json"),dict(model=dict(type=M+"model",model=J+"block/"+k)))
        entry=dict(type=M+"item",name=J+k)
        if k==door:entry["condition"]=dict(type=M+"match_block",blocks=J+k,state=dict(half="lower"))
        save(D/"loot_table/blocks"/(k+".json"),dict(type=M+"block",pools=[dict(rolls=1,
            entries=[entry],condition=dict(type=M+"survives_explosion"))]))
    variants={}
    for on in (False,True):
        name=vent+("_on" if on else "")
        save(A/"models/block"/(name+".json"),dict(parent=M+"block/orientable",textures=dict(
            front=J+"block/"+name,top=J+"block/"+vent+"_top",side=J+"block/"+vent+"_side")))
        for face,angle in facing.items():
            variants[f"facing={face},lit={str(on).lower()}"]=dict(model=J+"block/"+name,y=angle)
    save(A/"blockstates"/(vent+".json"),dict(variants=variants))

    def segment(x0,x1,y0,y1,z0,z1,front,back,half):
        faces={side:dict(texture="#edge") for side in ("up","down","west","east")}
        for side,tex in (("north",front),("south",back)):
            faces[side]=dict(texture="#"+tex,uv=[16-x1 if side=="north" else x0,0,
                                                  16-x0 if side=="north" else x1,16])
        return {"from":[x0,y0,z0],"to":[x1,y1,z1],"faces":faces}
    variants={}
    inventory=[]
    for half in ("lower","upper"):
        for state in ("closed","cycling","open"):
            name=f"{door}_{half}_{state}"
            textures=dict(edge=J+"block/orbital_rib",particle="#edge",front=J+"block/"+name,
                          back=J+"block/"+name+"_back")
            boxes=[segment(x,x+1,0,16,5,11,"front","back",half) for x in (0,15)]
            if state!="open":
                boxes.extend(segment(x,x+7,0,16,6,10,"front","back",half) for x in (1,8))
            save(A/"models/block"/(name+".json"),dict(textures=textures,elements=boxes))
            if state=="closed":
                for box in boxes:
                    for k in ("from","to"):box[k][1]+=16 if half=="upper" else 0
                    for side in ("north","south"):box["faces"][side]["texture"]="#"+half
                inventory.extend(boxes)
            for face,angle in facing.items():
                states=[(False,False)] if state=="closed" else [(False,True)] if state=="cycling" else [(True,False),(True,True)]
                for opened,cycling in states:
                    key=f"facing={face},half={half},open={str(opened).lower()},cycling={str(cycling).lower()}"
                    variants[key]=dict(model=J+"block/"+name,y=angle)
    save(A/"blockstates"/(door+".json"),dict(variants=variants))
    save(A/"models/block"/(door+".json"),dict(parent=M+"block/block",textures=dict(
        lower=J+"block/"+door+"_lower_closed",upper=J+"block/"+door+"_upper_closed",
        edge=J+"block/orbital_rib",particle="#edge"),elements=inventory,
        display=dict(gui=dict(rotation=[16,205,0],translation=[0,-3.3,0],scale=[.43]*3),
                     fixed=dict(rotation=[0,180,0],translation=[0,-3.5,0],scale=[.45]*3),
                     ground=dict(translation=[0,1,0],scale=[.22]*3),
                     firstperson_righthand=dict(rotation=[0,140,0],translation=[0,-3,0],scale=[.25]*3),
                     thirdperson_righthand=dict(rotation=[0,0,0],translation=[0,0,0],scale=[.25]*3))))


if __name__=="__main__":
    worlds()
    recipes()
    assets()
    station()
