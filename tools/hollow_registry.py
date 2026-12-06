"""Shared names, trail directions, rewards and source descriptions for the Long Night."""
from typing import NamedTuple


class House(NamedTuple):
    trail: str
    title: str
    lord: str
    title_lord: str
    altar: str
    token: str
    favor: str
    effigy: str


HOUSES = {
    "sugarplum_theatre": House("theatre","Sugarplum Theatre","sugarplum_diva","Sugarplum Diva",
                              "rose_mask","glass_rose","glass_slippers","diva_figure"),
    "clockwork_fort": House("fort","Clockwork Fort","tin_regent","Tin Regent",
                            "clockwork_mask","brass_key","regent_watch","regent_figure"),
    "hollow_waxworks": House("waxworks","Hollow Waxworks","candle_miser","Candle Miser",
                             "wax_mask","living_wick","kindly_wick","miser_figure"),
    "crooked_depot": House("depot","Crooked Depot","counterfeit_claus","Counterfeit Claus",
                          "coal_mask","false_stamp","bottomless_hamper","claus_figure"),
}
STONES = {"rose_mask":"Mask of the Last Waltz","clockwork_mask":"Mask of the Tin Parade",
          "wax_mask":"Mask of the Wax Choir","coal_mask":"Mask of False Gifts"}
MASONRY = {
    "plum_velvet":("Sugarplum Velvet","purple_wool"), "rose_marble":("Frosted Rose Marble","pink_terracotta"),
    "sugar_lattice":("Gilded Sugar Lattice","amethyst_block"), "tin_livery":("Regimental Lacquer","red_terracotta"),
    "regiment_check":("Parade Check Tile","polished_diorite"), "clockwork_brass":("Embossed Clockwork Brass","copper_block"),
    "honey_wax":("Dripping Honey Wax","honeycomb_block"), "votive_tile":("Wax Choir Mosaic","dark_prismarine"),
    "smoked_amber":("Glowing Amber Leadlight","glowstone"), "pine_livery":("Midnight Pine Panels","green_terracotta"),
    "coal_checker":("Soot and Holly Tile","blackstone"), "midnight_post":("Northbound Parcel Paper","paper"),
}
ITEMS = {"wayfinder":"Blackpine Wayfinder","aurora_bridle":"Aurora Bridle","royal_seal":"Seal of the Four Houses","black_mark":"Black Mark",
         "glass_rose":"Glass Sugar Rose","brass_key":"Regent’s Winding Key","living_wick":"Living Wick",
         "false_stamp":"Counterfeit Stamp","glass_slippers":"Slippers of the Last Waltz",
         "regent_watch":"Regent’s Pocket Watch","kindly_wick":"Lantern of the Kindly Wick",
         "bottomless_hamper":"Bottomless Feast Hamper","long_night_crown":"Crown of the Long Night"}
HINTS = {
    "wayfinder":"Hold this compass in either hand and choose a trail in /krampus guide. Its red needle follows that destination in the Hollow. Use to open the guide.",
    "aurora_bridle":"Crowned Krampus drops one per victory. Use on clear ground to call your own saddled Aurora Hart. It crosses powder snow, carries a fitted chest and eats golden carrots.",
    "gilt_bellstone":"Use either seal here in the Hollow to summon Krampus.",
    "black_mark":"Elf currency. Craft treasures from the patrol collection or copies of souvenirs you already own.",
    "royal_seal":"Use on Gilt Bellstone in the Hollow for crowned Krampus. Bring a well-equipped party or prepare for a hard solo fight.",
    "glass_slippers":"Use for Speed II and Jump Boost II for 20s and Slow Falling for 26s. Recharges in 45s.",
    "regent_watch":"Use for Resistance II for 12s and four extra hearts for 20s. Recharges in 75s.",
    "kindly_wick":"Use for Regeneration II for 8s and Fire Resistance for 45s. Recharges in 60s.",
    "bottomless_hamper":"Use to restore eight drumsticks and grant Haste II for a minute. Recharges in 90s.",
    "long_night_crown":"Wear on your head for Resistance, night vision and Haste II. Won from crowned Krampus.",
}
for h in HOUSES.values():
    HINTS[h.altar]=f"Use a Stolen Ribbon here in Krampus Hollow to call {h.title_lord}. Find the stone at /krampus trail {h.trail}."
    HINTS[h.token]=f"From the {h.title_lord}. Make the {ITEMS[h.favor]} or combine all four tokens with a winter seal."
    HINTS[h.favor]+=" Affects you and players within eight blocks."
MESSAGES={
    "bound":"The red needle now points toward %s.",
    "destination":"%s   •   X %s, Z %s",
    **{h.trail:h.title for h in HOUSES.values()},
    "hall":"Blackpine Hall",
    "crowned":"Krampus, King of the Long Night",
    "toll":"Third toll • Leave the circle",
    "drifts":"Snowdrifts • Move off the marks",
    "halo":"Hollow ring • Get close or far away",
    "waltz":"Last waltz • Leave the petals",
    "parade":"Tin parade • Step between the lanes",
    "wax":"Stolen warmth • Leave both circles",
    "parcels":"False gifts • Dodge the parcels",
    "welcome":"Welcome to Krampus Hollow. Sneak and ring for directions, or use /krampus guide. Ring normally or use /krampus home to return.",
    "unavailable":"Use the invitation in Krampus Hollow outside Peaceful. Only one of this opponent can be nearby.",
    "guide":"Krampus Hollow   •   The Long Night",
    "how":"Choose a trail below. Hold a Blackpine Wayfinder to set its needle. Use a Stolen Ribbon on a house mask to challenge its keeper. A red pennant marks the elf captain. Black Marks buy more decorations through crafting.",
    "finale":"Use a Seal of the Long Night on Gilt Bellstone at the belfry or Blackpine Hall. For crowned Krampus, surround a seal with the four keepers’ prizes. Watch the boss bar and move before the third bell. Solid cover helps.",
    "escape":"Ring your Crossing Bell normally or use /krampus home to return.",
}
RECIPES={
    "wayfinder":([" R ","MCM"," G "],dict(R="!stolen_ribbon",M="!black_mark",C="compass",G="gold_ingot"),1),
    "royal_seal":([" R ","KSW"," P "],dict(R="!glass_rose",K="!brass_key",S="!winter_seal",W="!living_wick",P="!false_stamp"),1),
    "glass_slippers":(["F F","DRD","G G"],dict(F="feather",D="diamond",R="!glass_rose",G="gold_ingot"),1),
    "regent_watch":([" G ","DKD"," C "],dict(G="gold_ingot",D="diamond",K="!brass_key",C="clock"),1),
    "kindly_wick":([" G ","DWD"," L "],dict(G="gold_ingot",D="diamond",W="!living_wick",L="lantern"),1),
    "bottomless_hamper":([" A ","DSD"," B "],dict(A="golden_apple",D="diamond",S="!false_stamp",B="barrel"),1),
}
for k,(_,mat) in MASONRY.items():
    RECIPES[k]=(["VV","VR"],dict(V=mat,R="!stolen_ribbon"),6)
