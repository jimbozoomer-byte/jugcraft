"""Mars resources, geology and survivor recipes. OpenAI Codex (GPT-6)."""
from wayfarer import A,D,J,M,read,save,recipe,discovery
import lunar_groves as kit
import wayfarer_art
import martian_art
import canal_art
import martian_residents
import tide_archive
import quay_ware
import canal_weaving
import shore_reply
import zero_studio
import glass_cut
import pyramid_art
import studio_tram
import studio_furnishings
import mirror_beetle
import port_keepsakes
import canal_chicken
import river_market
import sunset_glass
import farm_letters

STONE="martian_scarp martian_saltstone martian_shale canal_adobe scarp_bricks saltstone_ashlar shale_pavers canal_wave_tile martian_sun_tile canal_lotus_border fluted_saltstone tide_lamp".split()
CLOTH=["madder_sailcloth","indigo_sailcloth"]
NAMES={
    "dimension.jugcraft.mars":"Mars","biome.jugcraft.martian_seabed":"Martian Seabed",
    "mars.jugcraft.bearing":"Canal survey • Predicted plaza at X %s, Z %s, about %s blocks away.",
    "mars.jugcraft.disabled":"Canal settlements are disabled for this world.",
}


def worlds():
    sky={M+"visual/sky_color":"#aa5847",M+"visual/fog_color":"#e7915e"}
    dim=read(D/"dimension_type/moon.json")
    dim["ambient_light"]=.17
    dim["attributes"].update(sky | {M+"visual/ambient_light_color":"#ffd9c7",
        M+"visual/sky_light_color":"#fff0d7",M+"visual/sky_light_factor":.98})
    save(D/"dimension_type/mars.json",dim)
    biome=read(D/"worldgen/biome/moon.json")
    biome["attributes"].update(sky | {M+"visual/water_fog_color":"#116773"})
    biome.update(temperature=1.3,effects=dict(water_color="#25a6ae"),
                 features=[[] for _ in range(9)]+[[J+"canal_sites"]])
    save(D/"worldgen/biome/martian_seabed.json",biome)
    save(D/"dimension/mars.json",dict(type=J+"mars",generator=dict(type=M+"noise",settings=J+"mars",
        biome_source=dict(type=M+"fixed",biome=J+"martian_seabed"))))
    save(D/"worldgen/feature/canal_sites.json",dict(type=J+"canal_sites",schema=1,enabled=True,spacing=24))
    def op(kind,**kwargs):return dict(type=M+kind,**kwargs)
    save(D/"worldgen/placed_feature/canal_sites.json",dict(feature=J+"canal_sites",placement=[op("biome")]))
    def add(x,y):return op("add",left=x,right=y)
    def mul(x,y):return op("mul",left=x,right=y)
    def clamp(x):return op("clamp",input=x,min=0.,max=1.)
    def noise(key,octave,amps):
        save(D/f"worldgen/noise/{key}.json",dict(base_octave=octave,octave_count=len(amps),
             base_amplitude=.95,amplitude_modifiers=amps))
        return op("noise",noise=J+key,xz_scale=1.,y_scale=0.)
    # Broad wind-polished plateaus, incised branching washes and low ripples.
    plateau=noise("ares_tablelands",-7,[1,.44,.16])
    cut=noise("ares_channel",-8,[1,.46,.22,.08])
    wind=noise("ares_dunes",-4,[1,.42,.16])
    cliffs=clamp(mul(8.,add(plateau,-.17)))
    washes=clamp(add(1.,mul(-10.,op("abs",input=cut))))
    shape=add(mul(.21,plateau),add(mul(.34,cliffs),add(mul(-.48,washes),mul(.055,wind))))
    density=add(op("gradient",axis="y",from_coordinate=4,from_value=1.,to_coordinate=156,to_value=-1.),shape)
    settings=read(D/"worldgen/noise_settings/moon.json")
    settings["noise_router"]["final_density"]=op("interpolated",cell_size_xz=4,cell_size_y=4,input=density)
    def layer(condition,key):
        return op("condition",if_true=condition,then_run=op("block",result_state=J+"martian_"+key))
    seams=[(113,"scarp"),(110,"saltstone"),(97,"scarp"),(94,"shale"),(90,"scarp"),
           (88,"saltstone"),(73,"scarp"),(69,"shale"),(65,"scarp"),(62,"saltstone"),
           (49,"scarp"),(42,"shale"),(30,"scarp"),(0,"saltstone")]
    layers=[layer(op("y_above",anchor=dict(absolute=y),add_stone_depth=False,surface_depth_multiplier=0),key)
            for y,key in seams]
    settings.update(default_block=J+"martian_scarp",
        material_rule=op("sequence",sequence=[M+"bedrock_floor",layer(M+"under_floor","ochre"),*layers]))
    save(D/"worldgen/noise_settings/mars.json",settings)


def masonry():
    for k in STONE+CLOTH+["martian_ochre"]:
        kit.cube(k)
        kit.item(k)
        kit.loot(k)
    for k in ("fluted_saltstone","canal_lotus_border"):
        kit.parent(k,"cube_column",side=k,end="saltstone_ashlar" if k.startswith("fluted") else "canal_wave_tile")
    kit.stairs("saltstone_stairs","saltstone_ashlar")
    kit.slab("saltstone_slab","saltstone_ashlar")
    kit.item("saltstone_stairs")
    kit.item("saltstone_slab")
    kit.loot("saltstone_stairs")
    kit.tags("block",STONE+CLOTH+["martian_ochre","saltstone_stairs","saltstone_slab"],"blocks_motion_no_leaves")
    kit.tags("block",STONE+["saltstone_stairs","saltstone_slab"],"mineable/pickaxe")
    kit.tags("block",["martian_ochre"],"mineable/shovel")
    for kind in ("item","block"):
        kit.tags(kind,["saltstone_stairs"],"stairs")
        kit.tags(kind,["saltstone_slab"],"slabs")
    for k,source in [("canal_adobe","martian_ochre"),("scarp_bricks","martian_scarp"),
                     ("saltstone_ashlar","martian_saltstone"),("shale_pavers","martian_shale")]:
        recipe(k,["AA","AA"],dict(A=source),4)
        if source!="martian_ochre":discovery(source,k)
    recipe("saltstone_stairs",["A  ","AA ","AAA"],dict(A="saltstone_ashlar"),4)
    recipe("saltstone_slab",["AAA"],dict(A="saltstone_ashlar"),6)
    recipe("fluted_saltstone",["A","A"],dict(A="saltstone_ashlar"),2)
    recipe("canal_wave_tile",["AA","AD"],dict(A="saltstone_ashlar",D="#minecraft:cyan_dye"),3)
    recipe("martian_sun_tile",["AAA","AGA","AAA"],dict(A="canal_wave_tile",G="#minecraft:gold_nugget"),8)
    recipe("canal_lotus_border",["ASA"],dict(A="canal_wave_tile",S="martian_sun_tile"),3)
    recipe("tide_lamp",["W","G","W"],dict(W="canal_wave_tile",G="#minecraft:glowstone"),2)
    for k,color in zip(CLOTH,["red","blue"]):
        recipe(k,["OW","WD"],dict(O="martian_ochre",W="#minecraft:string",D="#minecraft:"+color+"_dye"))
    discovery("martian_ochre","canal_adobe",*CLOTH)
    discovery("saltstone_ashlar","saltstone_stairs","saltstone_slab","fluted_saltstone","canal_wave_tile")



def single(key,source):
    save(D/f"recipe/{key}.json",dict(type=M+"crafting_shapeless",category="misc",
         ingredients=[J+source],result=dict(id=J+key)))


def farms():
    canal_art.generate()
    martian_residents.generate()
    tide_archive.generate()
    quay_ware.generate()
    NAMES.update(canal_weaving.generate())
    NAMES.update(shore_reply.generate())
    NAMES.update(zero_studio.generate())
    NAMES.update(glass_cut.generate())
    NAMES.update(pyramid_art.generate())
    studio_tram.generate()
    NAMES.update(studio_furnishings.generate())
    NAMES.update(mirror_beetle.generate())
    NAMES.update(port_keepsakes.generate())
    NAMES.update(canal_chicken.generate())
    NAMES.update(river_market.generate())
    NAMES.update(sunset_glass.generate())
    NAMES.update(farm_letters.generate())
    signs=["Sun","Wave","Twin Moons","Reed"]
    NAMES.update({"mars.jugcraft.glyph_"+key:title for key,title in zip(["sun","wave","moons","reed"],signs)})
    NAMES.update({"block.jugcraft.lost_shore_"+str(i+1):"The Lost Shore • "+("Upper " if i<3 else "Lower ")+
                  ["Left","Center","Right"][i%3] for i in range(6)})
    NAMES.update({
        "entity.jugcraft.martian_grower":"Canal Grower",
        "entity.jugcraft.martian_pilot":"Canal Pilot",
        "mars.jugcraft.punt_blocked":"I need clear water under both ends of the boat. Check the channel around me.",
        "mars.jugcraft.pilot_0":"The terrace families say they built the pyramid as a flood gauge. Climb the water stairs and look for the old shoreline.",
        "mars.jugcraft.pilot_1":"The sailmakers say the pyramid was a lighthouse. They still leave a strip of white in every sail for its beam.",
        "mars.jugcraft.pilot_2":"Ask the harp players who built the pyramid. They say the sea sang the stones into place. Try the shortest string.",
        "entity.jugcraft.martian_surveyor":"Martian Surveyor",
        "mars.jugcraft.dry_quay":"Open the brass sluice just south of the plaza at X %s, Z %s. The market opens when water reaches the far end.",
        "mars.jugcraft.grower":"Start the cactus dry. Flood it when the arms curl. Drain it for figs. Reeds like a longer flood. Their notes tell you when to drain.",
        "mars.jugcraft.surveyor":"The growers call those lines on the temple wall waves. My charts show them running uphill.",
    })
    for wet in [False,True]:
        suffix="wet" if wet else "dry"
        kit.parent("glazed_watercourse_"+suffix,"cube_bottom_top",side="canal_lotus_border",
                   bottom="shale_pavers",top="canal_bed_"+suffix)
    for k in ("glazed_watercourse","canal_sluice"):
        kit.state(k,{"filled=false":kit.ref(k+"_dry"),"filled=true":kit.ref(k+"_wet")})
        kit.item(k,k+"_wet")
        kit.loot(k)
    kit.tags("block",["glazed_watercourse","canal_sluice"],"mineable/pickaxe","blocks_motion_no_leaves")
    for k,crop in [("spiral_cactus","helix_fig"),("singing_reed","reed_grain")]:
        kit.state(k,{"growth="+str(i):kit.ref(k+"_"+str(i)) for i in range(4)})
        kit.item(k,k+"_3")
        kit.loot(k,kit.drop(k),kit.drop(crop,condition=kit.match(k,growth="3")))
        kit.item(crop,flat=True,standalone=True)
        single(k,crop)
        if crop!="reed_grain":discovery(crop,k)
    kit.state("reed_flatbread",{"":kit.ref("reed_flatbread")})
    kit.item("reed_flatbread")
    kit.loot("reed_flatbread")
    recipe("glazed_watercourse",["W W","AAA"],dict(W="canal_wave_tile",A="canal_adobe"),5)
    recipe("canal_sluice",[" G ","CWC"],dict(G="#minecraft:gold_ingot",C="#minecraft:copper_ingot",W="glazed_watercourse"))
    recipe("reed_flatbread",[" F ","GGG"],dict(F="helix_fig",G="reed_grain"),2)
    discovery("canal_wave_tile","martian_sun_tile","canal_lotus_border","tide_lamp","glazed_watercourse")
    discovery("glazed_watercourse","canal_sluice")
    discovery("reed_grain","singing_reed","reed_flatbread","helix_fig_basket","reed_grain_basket","reed_sunshade","reed_fence_gate","reed_skiff_prow","reed_chart_deck","martian_wind_string")
    messages={
        "turned":"The dial shows %s.",
        "carving":"%s. The river once ran from left to right. Trace it back to its source.",
        "reverse":"The wall reads %s, %s, %s from the entrance. Turn the three floor dials to tell the story upstream, then touch the eye.",
        "low_brick":"Low ceiling over the last step. If you have permission, clear the brick at X %s, Y %s, Z %s for headroom.",
        "stairs":"The eye is open. Take the stair beneath the middle carving and follow the lamps back under the temple.",
        "near":"Move closer to the temple and let the gallery load.",
        "replica":"This eye belongs in the floor of a Martian river temple.",
        "missing":"Restore three dials and the wall signs %s, %s, %s from left to right. Sneak and use a sign to change it. The surveyor sells replacements.",
        "obstructed":"Something blocks the shutter. Clear the doorway beneath the middle carving.",
        "asleep":"The eye in the temple above is still closed.",
        "remembered":"You have copied this shore. The local surveyor now offers replacement panels for figs.",
        "shore":"Six panels show a ship above the lost sea. Arrange the two rows of three at home. Use the blue stone to hear the tide again.",
        "source":"Set the sluice on Martian Saltstone on Mars, or touch it to a water source.",
        "protected":"Part of this run is protected. The sluice stayed put.",
        "unloaded":"Bring the whole run and its edges into loaded chunks.",
        "too_long":"Split the run. A sluice serves at most %s blocks including itself.",
        "flood":"Filled %s channel tiles. Check your plants before draining.",
        "drain":"Drained %s channel tiles. The beds can dry now.",
        "light":"Give the plant light level 9 or higher.",
        "edge":"Run a glazed channel alongside the soil, level with it.",
        "dry":"Drain the adjoining channels for the next growth stage.",
        "wet":"Fill an adjoining channel for the next growth stage.",
        "growing":"The bed is right. Give it time or use bone meal.",
    }
    NAMES.update({"mars.jugcraft."+k:v for k,v in messages.items()})


def inventory_views():
    # Inherit vanilla hand and ground transforms. Tilt shallow dishes toward
    # the reader and lift their low center in inventory and field guide slots.
    flat={"crescent_figs":3,"sunward_gratin":3,"reed_flatbread":3,"sunrise_tart":3,
          "woven_delta_mat":4,"reed_chart_deck":2}
    upright="canal_sluice_dry canal_sluice_wet helix_fig_basket reed_grain_basket martian_wind_string reed_skiff_prow reed_sunshade sea_amphora sun_amphora"
    plants=[f"{crop}_{n}" for crop in ("singing_reed","spiral_cactus") for n in range(4)]
    for key in [*flat,*upright.split(),*plants]:
        path=A/f"models/block/{key}.json"
        data=read(path)
        data["parent"]="minecraft:block/block"
        if key in flat:
            scale=.75 if key in ("woven_delta_mat","reed_chart_deck") else .86
            data["display"]=dict(gui=dict(rotation=[55,202,0],translation=[0,flat[key],0],scale=[scale]*3))
        save(path,data)


def generate():
    worlds()
    masonry()
    farms()
    inventory_views()
    martian_art.masonry()
    wayfarer_art.chart()
    path=A/"lang/en_us.json"
    save(path,read(path)|{k:v for k,v in kit.NAMES.items() if k.split(".")[-1] in kit.ITEMS}|NAMES)


if __name__=="__main__":
    generate()
    martian_art.sky()
