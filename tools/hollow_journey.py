"""A personal, persistent expedition record in the vanilla Advancements screen."""
from hollow_registry import HOUSES, ITEMS


def generate(write,data,lang):
    def leaf(key,icon,title,description,criteria,parent="root",frame="task",xp=0):
        label="advancements.jugcraft.long_night."+key
        lang[label+".title"]=title
        lang[label+".description"]=description
        display={"icon":{"id":"jugcraft:krampus_"+icon},"frame":frame,"announce_to_chat":False,
                 "show_toast":key!="root","title":{"translate":label+".title"},
                 "description":{"translate":label+".description"}}
        page={"display":display,"criteria":criteria}
        if key=="root":display["background"]="minecraft:gui/advancements/backgrounds/end"
        else:page["parent"]="jugcraft:long_night/"+parent
        if xp:page["rewards"]={"experience":xp}
        write(data/f"advancement/long_night/{key}.json",page)

    def have(k):
        return {"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"jugcraft:krampus_"+k}]}}

    leaf("root","crossing_bell","Krampus Hollow","Cross into the Long Night. Open /krampus guide for directions.",
         {"enter":{"trigger":"minecraft:changed_dimension","conditions":{"to":"jugcraft:krampus_hollow"}}})
    leaf("payday","black_mark","Back Pay","Find a Black Mark. The elves carry them and the workshops keep them in chests.",
         {"mark":have("black_mark")},xp=15)
    from hollow_bands import FLAGS
    leaf("colors","stars_colors","Capture the Colors","Collect a standard from each of the four roaming elf gangs.",
         {k:have(k) for k in FLAGS},"payday","challenge",125)
    leaf("camp","standard","Pitch Camp","Collect the patrol pennant, brazier, bedroll and traveling pack.",
         {k:have(k) for k in ("standard","fire","bedroll","pack")},"payday","goal",75)
    for h in HOUSES.values():
        leaf(h.trail,h.token,h.title,f"Obtain the {ITEMS[h.token]} from {h.title_lord}. Try /krampus trail {h.trail}.",
             {"token":have(h.token)},xp=40)
        leaf(h.favor,h.favor,ITEMS[h.favor],"Carry this keeper’s gift. Use it to share its effect within eight blocks.",
             {"favor":have(h.favor)},h.trail,"goal",60)
    leaf("seal","winter_seal","An Invitation","Find or craft a Seal of the Long Night. Take it to Gilt Bellstone in the Hollow.",
         {"seal":have("winter_seal")})
    leaf("heart","rimeheart","When the Bell Falls Silent","Bring down Krampus and collect a Rimeheart.",
         {"heart":have("rimeheart")},"seal","challenge",100)
    leaf("star","midnight_star","Borrowed Starlight","Carry a Midnight Star. Hold it in your off hand while exploring.",
         {"star":have("midnight_star")},"heart","goal",75)
    # Separate criteria remember each token, even if used to make a favor first.
    leaf("houses","royal_seal","The Four Houses","Collect each keeper’s prize at least once. Combine all four with a winter seal.",
         {h.trail:have(h.token) for h in HOUSES.values()},"seal","goal",120)
    leaf("crown","long_night_crown","Lord of the Long Night","Use a Seal of the Four Houses on Gilt Bellstone. Claim the crown.",
         {"crown":have("long_night_crown")},"houses","challenge",300)
    leaf("hart","aurora_bridle","Bring Home the Northern Lights","Collect an Aurora Bridle from crowned Krampus. Use it on open ground to bond with a hart.",
         {"bridle":have("aurora_bridle")},"houses","goal",100)
    leaf("mantel","throne","A Very Full Mantel","Collect the four keeper figurines, Krampus, his wreath, his sleigh and his throne.",
         {k:have(k) for k in (*[h.effigy for h in HOUSES.values()],"king","wreath","sleigh","throne")},
         "crown","challenge",200)

    from hollow_snowfall import GLOBES, FINALE
    leaf("snowfall","sleigh_globe","Four Lost Carols","Find a musical snow globe in each of the four roadside caches. Copy each between two Black Marks before combining them.",
         {k:have(k) for k in sorted(GLOBES-{FINALE})},"root","goal",120)
    leaf("encore",FINALE,"An Encore Under the Lights","Combine the four globes around a Midnight Star. Use the result and stay within twelve blocks until the last note.",
         {"concert":have(FINALE)},"snowfall","challenge",180)
