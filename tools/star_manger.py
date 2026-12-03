"""Star Husbandry. Offering numbers persist in placed blocks. Never reorder."""
from home_art import model
from blush_art import bar as b, cut

ID="jugcraft:star_manger"
FEED=["golden_carrot","beetroot","glow_berries","amethyst_shard","sweet_berries","wheat"]
MENU=("Set out a plain offering, then use a charged Astrolabe. Full Moon takes a golden carrot, New Moon beetroot, "
      "Lantern Star glow berries, Echo Comet an amethyst shard, Winter Crown sweet berries and Harvest Moon wheat. "
      "Use an empty hand to take it back.")
MESSAGES={
    "menu":MENU, "full":"Take the offering back with an empty hand first.",
    "loaded":"%s offering ready. Bring one animal and a charged Astrolabe.",
    "disabled":"The rite needs agriculture and the Arcane Concordance.",
    "study":"Study Star Husbandry at a Lampwright’s Bench first.",
    "unknown":"That pattern is unavailable.", "roof":"Set the manger under the open Overworld sky.",
    "cloud":"Wait for the sky to clear.", "wait":"Wait for %s. Masters can recall a pattern they have observed.",
    "near":"Lead one star-bred animal within two blocks of the manger.",
    "crowded":"Separate the animals so only one can reach the manger.",
    "owner":"Only this animal’s owner may work its rite.",
    "rest":"This animal must wait for the next rising of this sign.",
    "same":"No change possible. Use normally to raise a grade, or sneak to match a stronger one.",
    "charge":"The Astrolabe needs %s resonance.", "pair":"%s grades   %s  /  %s",
    "success":"%s • %s now %s / %s. Spent %s resonance.",
    "recalled":"Recalled the sign for %s • %s now %s / %s. Spent %s resonance.",
    "gift":"A hidden gift has awakened.",
}
RESEARCH={
    "name":"Star Husbandry","principle":"radiance","tradition":"starwatchers","stage":"practitioner","icon":ID,
    "requires":[{"research":"jugcraft:celestial_attunement","state":"understood"}],
    "states":{
        "encountered":[{"type":"examine","specimens":"#jugcraft:husbandry_specimens"}],
        "observed":[{"type":"examine","specimens":"#jugcraft:husbandry_specimens","distinct":3}],
        "understood":[{"type":"study","station":"jugcraft:lampwright_bench","specimens":"#jugcraft:husbandry_specimens"},{"type":"notes"}],
        "mastered":[{"type":"practice","activity":"jugcraft:star_birth","distinct":3}],
    },
    "unlocks":{},
    "advancements":{
        "encountered":("Wool and Starlight","Examine a farm product","task","minecraft:feather"),
        "observed":("Three Samples","Examine three different farm products","task","minecraft:egg"),
        "understood":("Star Husbandry","Learn the Star Manger rite","goal",ID),
        "mastered":("Under Three Skies","Witness births under three different signs","challenge","jugcraft:astrawand"),
    },
    "locked":dict(encountered="Examine a farm product first",observed="Examine three different farm products first",
                  understood="Understand Star Husbandry first",mastered="Master Star Husbandry first"),
}
PAGE={
    "name":"Star Husbandry","x":4,"y":2,"icon":ID,"condition":("celestial_attunement","understood"),
    "description":"Read paired grades and work the Star Manger",
    "pages":[
        ("text","Reading a Line","Examine three different farm products (wool, an egg, leather, a feather or rabbit hide). "
         "Study one at a Lampwright’s Bench or learn from notes. Your Astrawand now reads both grades behind each number. It never changes an animal."),
        ("text","A Place at the Manger","Craft the manger with gold nuggets flanking an amethyst shard above three birch planks, with sticks under both ends. "
         "Set it under the open Overworld sky. Bring just one eligible animal within two blocks. "+MENU),
        ("text","Raising or Fixing","On the sign’s night, spend its usual attunement cost. Normal use raises the weaker grade by one, up to five. "
         "Sneak and use to match the stronger grade so the pair breeds true. Once per animal per rising. "
         "Full and Harvest Moons affect Yield, New Moon Fertility, Lantern Star Vigour and the other two Hardiness. Echo Comet also reveals one carried gift."),
        ("text","Calling a Sign Back","Witness births under three different signs within sixteen blocks to master the rite. "
         "An offering for a sign you have personally observed can then call it back off-night at its higher recall cost. "
         "This spends the same recall as the Astrolabe. Check the offering before using it."),
    ],
}


def trough(meal):
    # Flared birch bowl, through-tenons, cuffed feet, two enamel star badges.
    p=[b(8,2,8,12,1.5,1.5,"honey"),b(8,4,8,13,1.5,7,"honey"),b(8,5.5,8,12,1,6,"reed")]
    for x in (2.5,13.5):
        for z in (5,11):
            p.extend([b(x,0,z,2,4.5,2,"honey"),b(x,.5,z,2.2,.9,2.2,"gilt")])
        p.extend([b(x,3.3,8,2,1.2,8,"honey"),b(x,5.5,8,1,3,8,"mc_birch_planks"),
                  b(x,8.5,8,1.3,.7,10,"gilt")])
    for sign in (-1,1):
        p.extend([b(8,5.5,8+sign*3.5,12,1.5,1,"mc_birch_planks"),
                  b(8,7,8+sign*4,14,1.5,1,"mc_birch_planks"),
                  b(8,8.5,8+sign*4.5,15,.8,1,"honey")])
        for x in (3.5,12.5):
            for y,z in ((4.2,3.6),(5.5,4.05),(7,4.55),(8.5,5.05)):
                p.append(b(x,y,8+sign*z,1,.86 if y==8.5 else 1.48,.35,"gilt"))
            p.append(b(x,7.5,8+sign*4.8,.52,.52,.25,"butter"))
        p.append(b(8,4.9,8+sign*5.15,4.6,4.5,.35,"slate"))
        p+=cut(["..g..",".gyg.","gywyg",".gyg.","..g.."],8,9.15,8+sign*5.4,.8,.21,g="gilt",y="butter",w="chalk")
    for i,x in enumerate((4,6,8,10,12)):
        p.append(b(x,6.5,8,1.6,.5+(i%3)*.18,4.8,"reed" if i%2 else "honey"))
    if meal==1:
        for i,(z,y,d) in enumerate(((6.4,7,1),(9.6,7,1),(8,8.5,-1))):
            # The upper carrot lies across its neighbours, leafy crown facing the other way.
            for j,w in enumerate((.85,1.4,2.1,2.65)):
                x=8+d*(j*1.85-2.8)
                p.append(b(x,y,z,1.85,w,w,"gilt"))
                if j>0:p.append(b(x+.2,y+w,z-.1,.9,.16,w*.62,"butter"))
            x=8+d*4.1
            p.extend([b(x,y+1,z,.8,1.8,.8,"pine"),b(x+d*.48,y+2.3,z,.85,1.6,.7,"leaf"),
                      b(x-d*.25,y+2.7,z+.32,.65,1.8,.65,"pine")])
    elif meal in (2,3,5):
        for i,(x,z,y) in enumerate(((5,7,7),(8,7,7),(11,7,7),(6.5,9,7),(9.5,9,7),(8,8,9))):
            k={2:"wine",3:"gilt",5:"ruby"}[meal]
            p.extend([b(x,y,z,2.35,2,1.9,k),b(x+.45,y+1,z-.96,.6,.55,.16,"butter" if meal==3 else "rose"),
                      b(x,y+2,z,1,.55,1,"pine")])
            if meal==2:p.append(b(x+.55,y+2.45,z,.8,1.4,.8,"leaf"))
    elif meal==4:
        for i,h in enumerate((2,4,5,3,2)):
            x=4+i*2
            p.extend([b(x,7,8,1.7,h,2,"mc_amethyst_block"),b(x,7+h,8,.85,1,1,"mc_amethyst_block")])
    elif meal==6:
        for j in range(4):
            z=6.2+j*1.2
            p.append(b(8,7,z,10,1,.85,"honey"))
            for i in range(4):p.append(b(3.75+i+j%2,7.9,z,1,.5+(.7 if i in (1,2) else 0)+.25*j,.9,"butter" if i%2 else "gilt"))
        p.append(b(9,6.95,8,1,1.2,5.2,"wine"))
    return model(p,"honey",gui=1.05)


def generate(write,assets,data,lang,condition,self_drop):
    lang.update({"message.jugcraft.manger."+k:v for k,v in MESSAGES.items()})
    drops=self_drop("star_manger")
    states={}
    for i in range(7):
        name="star_manger"+("_"+FEED[i-1] if i else "")
        write(assets/"models/block"/(name+".json"),trough(i))
        for j,d in enumerate(("north","east","south","west")):
            states[f"facing={d},offering={i}"]={"model":"jugcraft:block/"+name,"y":j*90}
        if i:
            drops["pools"].append({"rolls":1,"condition":{"type":"minecraft:all_of","terms":[
                {"type":"minecraft:match_block","blocks":ID,"state":{"offering":str(i)}},
                {"type":"minecraft:survives_explosion"}]},
                "entries":[{"type":"minecraft:item","name":"minecraft:"+FEED[i-1]}]})
    write(assets/"blockstates/star_manger.json",{"variants":states})
    write(assets/"items/star_manger.json",{"model":{"type":"minecraft:model","model":"jugcraft:block/star_manger"}})
    write(data/"loot_table/blocks/star_manger.json",drops)
    write(data/"recipe/star_manger.json",{"fabric:load_conditions":condition("concordance")+condition("agriculture"),
          "type":"minecraft:crafting_shaped","category":"misc","pattern":["GAG","BBB","S S"],
          "key":dict(G="minecraft:gold_nugget",A="minecraft:amethyst_shard",B="minecraft:birch_planks",S="minecraft:stick"),
          "result":{"id":ID}})
