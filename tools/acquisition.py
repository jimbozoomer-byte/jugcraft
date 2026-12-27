"""Where the things only a ritual or a lair boss gives come from, for JEI (Concordance Chunk A, unit 4:
docs/features/concordance-first-loadout.md; the Yeti King and the Cinder Tyrant since Chunk B, unit 1).

JEI shows a crafting or machine recipe for most things. The Adept's Wand and, since Concordance Chunk C, the Rooted
Thallite Foundation (each made by a ritual) and what the lair bosses give (rolled from their loot tables when they fall:
Vesperine, Madame Tatterlace, the Yeti King and the Cinder Tyrant; since Concordance Chunk E, E4, the Mire Hag, the Crypt
Lich, the Iron Dreadnought, the Alpha Werewolf, the Cydonian Sentinel, the Pumpkin King and the Headless Horseman of the
Church Bridge) have none, so each gets an
information page instead, written here from the generators' own tables (tools/vesperine.py, tools/tatterlace.py,
tools/yeti_king.py, tools/cinder_tyrant.py, the other keepers' own, tools/concordance_rituals.py, tools/lairs.py and
tools/biomes.py) so that its numbers are the data's.

The pages are a client copy of the default data, as the rest of recipe_view.json is: a server whose data pack changes a
boss's loot table or the Adept's Attunement is not reflected, so every page says "with the default data". A player's
first victory bringing the boss's trophy is code (each boss's loot class: VesperineLoot, TatterlaceLoot, YetiKingLoot,
CinderTyrantLoot and the others'), not data; so is the Halloween event's extra, which only the Witching Season's three
bosses (Vesperine, Madame Tatterlace and the Pumpkin King) have.

Written by generate_material_data.py: the rows to assets/jugcraft/recipe_view.json "acquisition_info" (read by
client/compat/JugcraftJeiPlugin, which adds each as an information page) and the words to the language file, as
jei.jugcraft.acquire.<key>. The first magic loadout the record recommends is listed here too (LOADOUT), so the checker
can confirm survival already makes every piece of it (with its optional branches: the Wayfaring trinkets and, since
Chunk B, the Rime travel kit), and, since Concordance Chunk C (C-10), the living workshop's things (WORKSHOP; the
factory's parts in FACTORY; Chunk C's own items in CHUNK_C_ITEMS), so it can confirm survival makes each as its row says.
tools/check_mod_data.py (check_acquisition) ties each page, the loadout and the workshop to the files on disk, and the
owner's armour tiers to their one source each (tools/gear.py TIER_BOSSES and TIER_PATTERNS).

Pure data: it imports only the generators' tables, which import nothing of the generator's.
"""
import alpha_werewolf as aw
import biomes
import cinder_tyrant as ct
import concordance_ember as ember
import concordance_rime_kit as rime_kit
import concordance_rituals as rituals
import concordance_trinkets as trinkets
import crypt_lich as cl
import cydonian_sentinel as cs
import gear
import glass_abbot as ga
import hessian_horseman as hh
import iron_dreadnought as idn
import lairs
import mire_hag as mh
import pumpkin_king as pk
import storm_roc as sr
import tatterlace as tt
import vesperine as vs
import yeti_king as yk

MOD = "jugcraft"
PREFIX = f"jei.{MOD}.acquire"
# Every page says so: its numbers are those of the data the mod ships, which a server's data pack may change.
DEFAULT = "with the default data"
# Who is paid when a lair boss falls (lair/Encounter, docs/features/lair-encounter-credit.md): the kinds of part a player
# may play in that boss's fight, not their thresholds, so the words need not change if the owner moves those. Every boss
# paid through lair/LairRewards credits a blow, healing and a ward; an objective only where its fight has one (a deed,
# Encounter.deed). check_acquisition holds each boss's words to its code.
PARTS = ("a blow", "healing", "a ward")
OBJECTIVE = "an objective"

# The lair bosses, each a row: their name; the pronouns their pages use (possessive, object); their lair and how it is
# opened; the loot class that pays each share (its path under src/main/java/io/github/jimbozoomer/jugcraft, which the
# checker reads: the Yeti King's is lair/yeti/YetiKingLoot.java, not one built from his name) and the loot table it
# rolls for each share (its TABLE); whether their fight has an objective (a deed); the material every share holds
# (item, (fewest, most)); the chance of each single thing; their trophy table where it is not bosses/<their id>
# ("trophy_table"); their trophies, either "first" (one trophy, among the
# chances, that a player's first victory always brings) or "trophies" (two that share one pool, (items, chance), of which
# a first victory always brings one); for the Witching Season's bosses only, the Halloween event's extra chance
# (item, chance); and any item another loot table gives too ("also": item -> (that table, the sentence its page adds)).
# (item, chance); and the pieces of the armor set only they give, of which every share holds one ("set").
BOSSES = {
    "vesperine": {"name": vs.ENTITIES["vesperine"], "pronouns": ("her", "her"),
                  "lair": lairs.LAIRS["hollow_acre"]["display"], "opened": "which the Last Rites open at night",
                  "loot_class": "lair/vesperine/VesperineLoot.java", "table": "entities/vesperine", "objective": True,
                  "first": "vesper_scythe", "count": ("reaper_shade", vs.SHADE), "chances": vs.CHANCES,
                  "event": ("reaper_hood", vs.EVENT_HOOD_CHANCE), "set": vs.SET_PIECES},
    "tatterlace": {"name": tt.ENTITIES["tatterlace"], "pronouns": ("her", "her"),
                   "lair": lairs.LAIRS["spindle_loft"]["display"],
                   "opened": f"which a {lairs.ITEMS['cursed_spindle']} used on a Spinning Wheel opens at night",
                   "loot_class": "lair/tatterlace/TatterlaceLoot.java", "table": "entities/tatterlace", "objective": True,
                   "first": "needle_rapier", "count": ("gossamer_silk", tt.SILK), "chances": tt.CHANCES,
                   "event": ("tatterlace_headdress", tt.EVENT_HEADDRESS_CHANCE)},
    "yeti_king": {"name": yk.ENTITIES["yeti_king"], "pronouns": ("his", "him"),
                  "lair": lairs.LAIRS["glacier_hall"]["display"],
                  "opened": f"which a {lairs.ITEMS['frost_horn']} blown on snow or ice opens at night",
                  "loot_class": "lair/yeti/YetiKingLoot.java", "table": "entities/yeti_king", "objective": True,
                  "trophies": (yk.TROPHIES, yk.TROPHY_CHANCE), "count": ("yeti_fur", yk.FUR), "chances": yk.CHANCES,
                  "set": yk.SET_PIECES},
    "cinder_tyrant": {"name": ct.ENTITIES["cinder_tyrant"], "pronouns": ("his", "him"),
                      "lair": lairs.LAIRS["cinder_kiln"]["display"],
                      "opened": (f"which a {lairs.ITEMS['kiln_seal']} pressed into a magma block in the Nether, "
                                 + " or ".join(f"the {biomes.BIOMES[land.split(':')[1]]['display']}"
                                               for land in lairs.SEAL_LANDS) + " opens at any hour"),
                      "loot_class": "lair/tyrant/CinderTyrantLoot.java", "table": "entities/cinder_tyrant",
                      "objective": True, "trophies": (ct.TROPHIES, ct.TROPHY_CHANCE), "count": ("tyrant_scale", ct.SCALES),
                      "chances": ct.CHANCES, "set": ct.SET_PIECES},
    # Concordance Chunk E (E4): the other keepers, each paid through lair/LairRewards from its fight's Encounter since.
    "mire_hag": {"name": mh.ENTITIES["mire_hag"], "pronouns": ("her", "her"),
                 "lair": lairs.LAIRS["lantern_fen"]["display"],
                 "opened": f"which a {lairs.ITEMS['hag_stone']} looked through at night, standing in shallow water or on "
                           "mud in a wetland, opens",
                 "loot_class": "lair/hag/MireHagLoot.java", "table": "entities/mire_hag", "objective": True,
                 "trophies": (mh.TROPHIES, mh.TROPHY_CHANCE), "count": ("hagmoss", mh.HAGMOSS), "chances": mh.CHANCES},
    "crypt_lich": {"name": cl.ENTITIES["crypt_lich"], "pronouns": ("his", "him"),
                   "lair": lairs.LAIRS["crypt_archive"]["display"],
                   "opened": f"which a {lairs.ITEMS['exhumation_writ']} served on a stone sarcophagus under a roof opens at "
                             "any hour",
                   "loot_class": "lair/lich/CryptLichLoot.java", "table": "entities/crypt_lich", "objective": True,
                   "trophies": (cl.TROPHIES, cl.TROPHY_CHANCE), "count": ("grave_dust", cl.GRAVE_DUST),
                   "chances": cl.CHANCES, "set": cl.SET_PIECES},
    "iron_dreadnought": {"name": idn.ENTITIES["iron_dreadnought"], "pronouns": ("his", "him"),
                         "lair": lairs.LAIRS["foundry_trench"]["display"],
                         "opened": f"which {lairs.ITEMS['sealed_orders']} used on a Field Telephone in a trench under the "
                                   "open sky open at any hour",
                         "loot_class": "lair/dreadnought/IronDreadnoughtLoot.java", "table": "entities/iron_dreadnought",
                         "objective": True, "trophies": (idn.TROPHIES, idn.TROPHY_CHANCE),
                         "count": ("salvaged_coil", idn.SALVAGED_COIL), "chances": idn.CHANCES},
    "alpha_werewolf": {"name": aw.ENTITIES["alpha_werewolf"], "pronouns": ("his", "him"),
                       "lair": lairs.LAIRS["moonlit_ring"]["display"],
                       "opened": f"which a {lairs.ITEMS['howling_totem']} used in werewolf country under the night sky "
                                 "opens",
                       "loot_class": "lair/alpha/AlphaWerewolfLoot.java", "table": "entities/alpha_werewolf",
                       "trophy_table": "bosses/werewolf_alpha", "objective": True,
                       "trophies": (aw.TROPHIES, aw.TROPHY_CHANCE), "count": ("alpha_pelt", (1, 1)),
                       "chances": aw.CHANCES},
    "cydonian_sentinel": {"name": cs.ENTITIES["cydonian_sentinel"], "pronouns": ("its", "it"),
                          "lair": lairs.LAIRS["cydonian_sanctum"]["display"],
                          "opened": f"which an {lairs.ITEMS['altar_keystone']} set into the Ancient Altar at night opens",
                          "loot_class": "lair/sentinel/SentinelLoot.java", "table": "entities/cydonian_sentinel",
                          "objective": False, "trophies": (cs.TROPHIES, cs.TROPHY_CHANCE),
                          "count": ("cydonian_shard", cs.SHARDS), "chances": cs.CHANCES, "set": cs.SET_PIECES},
    # Already paid through lair/LairRewards (its Witching Season package); its pages since Concordance Chunk E (E4).
    "pumpkin_king": {"name": pk.ENTITIES["pumpkin_king"], "pronouns": ("his", "him"),
                     "lair": lairs.LAIRS["crowfield"]["display"],
                     "opened": f"which a {lairs.ITEMS['harvest_crown']} used on a scarecrow that wears a head opens at "
                               "night",
                     "loot_class": "lair/king/PumpkinKingLoot.java", "table": "entities/pumpkin_king", "objective": True,
                     "trophies": (pk.TROPHIES, pk.TROPHY_CHANCE), "count": ("kings_ember", (1, 1)),
                     "chances": pk.CHANCES, "event": ("pumpkin_kings_crown", pk.EVENT_CROWN_CHANCE)},
    # Main's #537 put him on the shared credit with his lair; his pages since Concordance Chunk E (E4). His lair opens only
    # out of the Halloween season, so no event chance.
    "hessian_horseman": {"name": hh.ENTITIES["hessian_horseman"], "pronouns": ("his", "him"),
                         "lair": lairs.LAIRS["church_bridge"]["display"],
                         "opened": f"which a {lairs.ITEMS['hessians_bridle']} used on a jack-o'-lantern on a post at night, "
                                   "out of the Halloween season, opens",
                         "loot_class": "lair/horseman/HorsemanLoot.java", "table": "entities/hessian_horseman",
                         "objective": True, "trophies": (hh.TROPHIES, hh.TROPHY_CHANCE),
                         "count": (hh.ALWAYS[0], (1, 1)), "chances": hh.CHANCES,
                         "also": {hh.ALWAYS[0]: ("entities/headless_horseman",
                                                 "The Headless Horseman who rides the Overworld in the Halloween season "
                                                 "drops one too when a player brings him down")}},
}


BOSSES.update({
    "storm_roc": {"name": sr.ENTITIES["storm_roc"], "pronouns": ("his", "him"),
                  "lair": lairs.LAIRS["crown_of_thunder"]["display"],
                  "opened": "which a Thunder Vane used under an open mountain sky at Y120 or higher while it rains or thunders opens",
                  "loot_class": "lair/roc/RocLoot.java", "table": "entities/storm_roc", "objective": True,
                  "credit": "roc", "trophies": (sr.TROPHIES, sr.TROPHY_CHANCE),
                  "count": ("roc_feather", sr.FEATHERS), "chances": sr.CHANCES},
    "glass_abbot": {"name": ga.ENTITIES["glass_abbot"], "pronouns": ("his", "him"),
                    "lair": lairs.LAIRS["glass_chapel"]["display"],
                    "opened": "which a Glass Accord held in clear daylight beneath glass in the Overworld opens",
                    "loot_class": "lair/abbot/AbbotLoot.java", "table": "entities/glass_abbot", "objective": True,
                    "first": "glass_reliquary", "count": ("prism_shard", ga.SHARDS_DROPPED),
                    "chances": {"glass_reliquary": ga.RELIQUARY_CHANCE, **ga.CHANCES}},
})


def _crafted(key, recipes, names):
    """A shaped recipe of one ingredient (a boss generator's RECIPES[key]): (its recipe file, the ingredient, how many
    the pattern takes, the ingredient's name)."""
    recipe = recipes[key]
    [(symbol, ingredient)] = recipe["key"].items()
    item = ingredient.split(":")[1]
    return key, item, sum(row.count(symbol) for row in recipe["pattern"]), names[item]


# Loot a crafting recipe makes as well: item -> (recipe, ingredient, count, the ingredient's name).
CRAFTED = {"reaper_hood": _crafted("reaper_hood", vs.RECIPES, vs.ITEMS)}
# Things only a ritual makes: item -> the ritual (tools/concordance_rituals.py RITUALS). The Rooted Thallite Foundation
# since Concordance Chunk C (C-04, Root and Rivet).
RITUALS = {"adept_wand": "adept_attunement", "rooted_thallite_foundation": "root_and_rivet"}

# The first magic loadout (the record's route): nothing new, only what survival already makes. Item -> how it is made:
# "recipe" (the crafting recipe of its own name) or "working:<name>" (a Lampwright's Bench working). The Wayfaring
# trinkets are an optional branch, made the same way but worn only once Relic Lore is understood; the Focus of Fire is
# the lesser focus's later upgrade (two diamonds); and Rime's travel kit (tools/concordance_rime_kit.py; Concordance
# Chunk B, B-10), its foci, bangle and three water sets, is another optional branch made the same way.
LOADOUT = {"initiate_wand": "recipe", "lampwright_bench": "recipe", "kindled_lantern": "working:kindle_lantern",
           **{piece: "recipe" for piece in ember.ARMOR}, "lesser_fire_focus": "recipe", "fire_bangle": "recipe"}
OPTIONAL = {**{item: "recipe" for item in trinkets.TRINKETS}, "fire_focus": "recipe",
            **{item: "recipe" for item in rime_kit.ITEMS}}  # Rime's travel kit (Chunk B, B-10), made the same way
# Concordance Chunk C (C-10): the living workshop's route (tools/concordance_journey.py WORKSHOP). WORKSHOP: every
# Concordance thing it makes or places, each made in survival as it is: by the crafting recipe of its own name ("recipe"),
# the recipe named ("recipe:<file>": the Thallite plate's is thallite_plate_by_hand), a Lampwright's Bench working
# ("working:<name>") or a ritual RITUALS gives a JEI page ("ritual:<name>"). FACTORY: the factory's parts the powered
# workshop takes (JE and piped water), each by its own recipe; their bronze, plates and gears are the factory's
# (docs/features/machines-and-power.md), not followed by the Concordance's graph. CHUNK_C_ITEMS: every item Concordance
# Chunk C registered (C-04's foundation, C-05's stand; the Stillroot Poultice and the Kiln Draught are brews, never items,
# and a graft or a mixed bed is a bed's state), each a WORKSHOP row. check_acquisition ties all three to the files on disk
# and to the server test that loads their recipes (ConcordanceJourneyGameTests.WORKSHOP_RECIPES).
WORKSHOP = {"mendvetch": "recipe", "crucible": "recipe", "formula": "recipe", "lampwright_bench": "recipe",
            "kindled_lantern": "working:kindle_lantern", "ley_pylon": "recipe", "circle_anchor": "recipe",
            "warding_stone": "recipe", "thallite_plate": "recipe:thallite_plate_by_hand",
            "rooted_thallite_foundation": "ritual:root_and_rivet", "crucible_stand": "recipe", "courier_post": "recipe",
            "clockwork_porter": "recipe", "porter_key": "recipe", "verdant_bed": "recipe", "sunpetal": "recipe",
            "dewmoss": "recipe", "gloamcap": "recipe"}
FACTORY = {"heat_generator": "recipe:juganism/generator/heat", "copper_cable": "recipe", "machine_casing": "recipe", "metal_press": "recipe",
           "electric_pump": "recipe", "bronze_fluid_pipe": "recipe"}
CHUNK_C_ITEMS = ["rooted_thallite_foundation", "crucible_stand"]
# Concordance Chunk D (D-09): the pact hall's route (tools/concordance_journey.py PACT). PACT_HALL: every Concordance thing
# it makes or places, each made in survival as WORKSHOP's rows say ("recipe", "recipe:<file>", "working:<name>" or
# "ritual:<name>"): the Verdant Bed and a Sunpetal (the cultivation Stolas's Regard asks), the Assayer's Scale (its assay),
# the Orrery Observatory (the sky step, the resonance and the first obligation), the Astrolabe (the Open Hand Compact's
# resonance and Star-reckoning's), the Pact Perch, and the Spirit Anchor, Courier Post and Porter Key of the workshop hand
# it unlocks. CHUNK_D_ITEMS: every item Concordance Chunk D registered (the perch: tools/concordance_pacts.py BLOCKS;
# Stolas and the hand are entities, the compact a cost and Star-reckoning a service), each a PACT_HALL row.
# check_acquisition ties both to the files on disk and to the server test that loads their recipes
# (ConcordanceJourneyGameTests.PACT_HALL_RECIPES).
PACT_HALL = {"verdant_bed": "recipe", "sunpetal": "recipe", "assayers_scale": "recipe", "observatory": "recipe",
             "astrolabe": "recipe", "pact_perch": "recipe", "spirit_anchor": "recipe", "courier_post": "recipe",
             "porter_key": "recipe"}
CHUNK_D_ITEMS = ["pact_perch"]
# The garden cohort (docs/features/concordance-garden-cohort.md; tools/concordance_journey.py GARDEN): every Concordance
# thing the garden route makes or places, each made in survival as PACT_HALL's rows say. GC-03: The Garden's Regard to
# understood (a Sunpetal to examine, a Verdant Bed for its cultivation, a Bonding Charm for a familiar's service); each
# spirit's unit adds its rows (GC-04: the Pact Perch and Mendvetch; GC-05: the Verdant Heart and the Gleaner, Bathin's
# fixture; GC-06 and GC-07: Dewmoss, Marax's and Foras's compacts). The cohort registers no item (GC-S22).
# check_acquisition ties them to the files on disk and to the server test that loads their recipes
# (ConcordanceJourneyGameTests.GARDEN_RECIPES).
# GC-10 unit 7: the whole path (ConcordanceJourneyGameTests.theGardenPactsFromCodexToDeparture) crafts Mendvetch, Dewmoss
# and Sunpetal by these rows.
GARDEN_PACTS = {"sunpetal": "recipe", "verdant_bed": "recipe", "bonding_charm": "recipe", "pact_perch": "recipe",
                "mendvetch": "recipe", "verdant_heart": "recipe", "gleaner": "recipe", "dewmoss": "recipe"}


def recipe_file(item, how):
    """The recipe file a WORKSHOP or FACTORY row is made by ("recipe": its own name; "recipe:<file>"), or None for a
    bench working or a ritual."""
    if how == "recipe":
        return item
    return how.split(":", 1)[1] if how.startswith("recipe:") else None


def pct(chance):
    """A chance as the pages write it: 0.15 -> 15%."""
    return f"{round(chance * 100, 2):g}%"


def _the(name):
    """A lair's name inside a sentence: "The Hollow Acre" -> "the Hollow Acre"."""
    return "the" + name[3:] if name.startswith("The ") else name


def _a(name):
    """A name with its article: "an Initiate's Wand", "a Lesser Circle"."""
    return f"{'an' if name[0] in 'AEIOU' else 'a'} {name}"


def share(info):
    """A boss page's last sentence: who is paid, by the kinds of part its fight credits."""
    if info.get("credit") == "roc":
        return ("A share goes to each player who hurt him or his fledglings, or helped at the rod that grounded him, "
                "and is alive within 64 blocks of the summit when he falls. Healing, wards and deferred rewards "
                "are not credited in this encounter.")
    parts = list(PARTS) + ([OBJECTIVE] if info["objective"] else [])
    return f"A share goes to each player who earns it in the fight by {', '.join(parts[:-1])} or {parts[-1]}."


def holds(count):
    """How many of its material each share holds, as a page writes it: "3 to 6", or "1" when it is always one."""
    low, high = count
    return f"{low}" if low == high else f"{low} to {high}"


def pair_roll(info):
    """What a page of one of a pair of trophies says of its pool: one roll gives one of the two, each as likely."""
    his = info["pronouns"][0]
    (first, second), chance = info["trophies"]
    return f"a {pct(chance)} chance of one of {his} two trophies ({pct(chance / 2)} each)"


def set_roll(info):
    """What a page of a piece of a boss's armor set says of its pool: every share holds one piece, each as likely."""
    pieces = info["set"]
    name = gear.ARMOR_TIERS[pieces[0].rsplit("_", 1)[0]]["display"]
    return f"always holds one piece of {name} armor, each piece as likely ({pct(1 / len(pieces))})"


def _boss_pages():
    pages = {}
    for info in BOSSES.values():
        # "Vesperine, the Last Reaper," as the subject of a sentence; "Madame Tatterlace" and "The Yeti King" as they are.
        subject = info["name"] + ("," if "," in info["name"] else "")
        his, him = info["pronouns"]
        item, (low, high) = info["count"]
        rolls = {item: f"each share of {his} reward holds {holds((low, high))}"}
        for thing, chance in info["chances"].items():
            rolls[thing] = f"each share of {his} reward has a {pct(chance)} chance of it"
        if "trophies" in info:
            for thing in info["trophies"][0]:
                rolls[thing] = (f"each share of {his} reward has {pair_roll(info)}, and a player's first victory over "
                                f"{him} always brings one of the two")
        else:
            rolls[info["first"]] += f", and a player's first victory over {him} always brings it"
        for thing in info.get("set", ()):
            rolls[thing] = f"each share of {his} reward {set_roll(info)}"
        if "event" in info:
            thing, chance = info["event"]
            rolls[thing] += (f", and another {pct(chance)} chance during the Halloween event unless the server turns "
                             "lairs.event_loot off")
        for thing, roll in rolls.items():
            if thing in CRAFTED:
                _recipe, _ingredient, count, name = CRAFTED[thing]
                lead = f"Crafted from {count} {name}. {subject} also gives it"
            else:
                lead = f"Not crafted or traded. {subject} gives it"
            also = f"{info['also'][thing][1]}. " if thing in info.get("also", {}) else ""
            pages[thing] = (f"{lead} in {_the(info['lair'])}, {info['opened']}. {DEFAULT.capitalize()}, {roll}. "
                            f"{also}{share(info)}")
    return pages


def _ritual_page(key):
    info = rituals.RITUALS[key]
    structure = rituals.STRUCTURES[info["structure"].split(":")[1]]
    parts = {part["role"]: len(part["at"]) for part in structure["parts"]}
    research = rituals.RESEARCH[info["research"].split(":")[1]]["name"]
    offerings = [f"{o['count']} {rituals._item_name(o['item'])}" for o in info["offerings"]]
    offer = ", ".join(offerings[:-1]) + f" and {offerings[-1]}" if len(offerings) > 1 else offerings[0]
    if info["participants"] == 1:
        takes = f"one practitioner, {info['focus']} Focus and {info['steps']} steps"
    else:
        takes = f"{info['participants']} practitioners, {info['focus']} Focus each, and {info['steps']} steps"
    blocks = rituals.BLOCKS
    transform = info["result"]["transform"]
    # Only an instrument carries an inscription and tunings over (CircleAnchorBlockEntity.commit copies both).
    keeps = ", keeping what was inscribed and tuned on it" if transform["into"].split(":")[1] in rituals.INSTRUMENTS else ""
    # A rite named for whose it is takes "the" (the Adept's Attunement); one named for what it does, none (Root and Rivet).
    rite = f"the {info['name']}" if "'s " in info["name"] else info["name"]
    return (f"Not crafted or traded. {DEFAULT.capitalize()}, {rite} turns "
            f"{_a(rituals._item_name(transform['from']))} into it{keeps}. Work it at {_a(blocks['circle_anchor']['name'])} "
            f"in {_a(structure['name'])} "
            f"({parts['channel']} {blocks['ley_pylon']['name']}s and {parts['boundary']} "
            f"{blocks['warding_stone']['name']}s round it) with {research} {info['stage']}: offer {offer}. It takes "
            f"{takes}, drawing {info['ley']} Ley Charge from each pylon a step "
            f"({info['ley'] * info['steps'] * parts['channel']} in all).")


def hollow_sources():
    """Exact drop routes described in the Hollow pages, including picking up placed decor."""
    from hollow_keepsakes import GROUPS
    elves = {"entities/cinder_elf", "entities/bell_thief"}
    boss = "entities/krampus"
    from hollow_registry import HOUSES
    from hollow_treasury import SETS
    sites = {"chests/misfit_post", "chests/ribbon_mill", "chests/silent_belfry"} | {"chests/"+k for k in HOUSES}
    sources = {
        "stolen_ribbon": elves | sites | {boss},
        "winter_seal": {"chests/silent_belfry"},
        "gilt_bellstone": {boss, "blocks/krampus_gilt_bellstone"},
        "rimeheart": {boss},
        "coal_sack": elves | {"blocks/krampus_coal_sack"},
    }
    for group, items in GROUPS.items():
        for key in items:
            sources[key] = {boss if group == "krampus" else "chests/" + group, "blocks/krampus_" + key}
    for k in ("winter_seal","stolen_ribbon","tower","toll_bell","candelabrum"):
        sources[k].add("chests/blackpine_hall")
    sources["black_mark"]=elves | sites | {boss,"chests/hollow_strongbox","chests/blackpine_hall"}
    for site,h in HOUSES.items():
        enemy="entities/"+h.lord
        sources["black_mark"].add(enemy)
        sources[h.altar]={"blocks/krampus_"+h.altar}
        sources[h.token]={enemy}
        sources[h.effigy]={enemy,"blocks/krampus_"+h.effigy}
        for key in SETS[site]:
            sources[key]={enemy,"chests/"+site,"blocks/krampus_"+key}
    for key in ("stolen_ribbon","black_mark"):sources[key].add("chests/cinder_camp")
    sources["wayfinder"]={"chests/cinder_camp"}
    from hollow_bands import FLAGS
    for key in FLAGS:sources[key]={"blocks/krampus_"+key}
    from hollow_snowfall import SITES
    for site,(_,pieces) in SITES.items():
        for key in pieces:sources[key]={"blocks/krampus_"+key,"chests/"+site}
        for key in ("black_mark","stolen_ribbon"):sources[key].add("chests/"+site)
    sources["throne"]={"blocks/krampus_throne"}
    for k in ("vigil","lantern","parade_clock","rose_cloche"):sources[k].add("chests/blackpine_hall")
    return {"krampus_" + key: routes for key, routes in sources.items()}


def _hollow_pages():
    from hollow_keepsakes import GROUPS
    pages = {
        "crossing_bell": "Stand on solid ground in the Overworld and ring into the air. In the Hollow, sneak and ring to find a landmark. Ring normally to go home. Lost the bell? Use /krampus home.",
        "stolen_ribbon": "Cinder Elves drop one ribbon and Bell Thieves drop two. Every landmark chest also holds ribbons and Krampus drops twelve. Save three for a Seal of the Long Night.",
        "winter_seal": "Find one in a Silent Belfry chest or craft it with three ribbons. Use it on Gilt Bellstone inside Krampus Hollow. Leave open floor nearby. When the bells ring twice, move outside the snowflake circle before the third toll.",
        "gilt_bellstone": "Look for a gold bell on a dark stone pedestal in the Silent Belfry. Krampus also drops one. Use a Seal of the Long Night on this block anywhere in Krampus Hollow to summon Krampus.",
        "rimeheart": "Defeat Krampus in the Hollow for a guaranteed Rimeheart. Gold and diamonds turn it into a Midnight Star.",
        "midnight_star": "Carry the star in your off hand to refresh night vision and Haste. It stays intact when used.",
        "coal_sack": "Cinder Elves and Bell Thieves sometimes drop this little sack in Krampus Hollow. Each has a six percent chance.",
    }
    for group, items in GROUPS.items():
        names = ", ".join(name for name, _ in items.values())
        source = "Krampus drops" if group == "krampus" else f"Each {group.replace('_', ' ').title()} chest in Krampus Hollow holds"
        for key in items:
            pages[key] = f"{source} one of these three keepsakes. {names}."
    from hollow_registry import HOUSES, HINTS
    from hollow_treasury import SETS
    pages.update(HINTS)
    pages["wayfinder"]+=" Craft it or search the barrel beneath the little striped tents between halls."
    pages["stolen_ribbon"]+=" Use one on a keeper's mask in the Hollow. See /krampus guide for all eight destinations."
    pages["gilt_bellstone"]+=" Find one in the Silent Belfry or Blackpine Hall. Krampus drops two."
    from hollow_bands import CREWS
    for crew,(name,*_) in CREWS.items():
        pages[crew+"_colors"]="Defeat the "+name+" captain in Krampus Hollow. Copy the standard between two Black Marks."
    from hollow_snowfall import SITES, GLOBES
    for site,(title,pieces) in SITES.items():
        for key in pieces:
            pages[key]=f"Look between the large buildings in Krampus Hollow for {title}. "
            pages[key]+= ("Its barrel always has this globe. Use it empty-handed for a carol. Save copies of all four to combine around a Midnight Star." if key in GLOBES
                          else "Collect this miniature on site or try the barrel for a bonus souvenir.")
            pages[key]+=" Place one between two Black Marks to make a copy."
    pages["throne"]="Defeat crowned Krampus with a Seal of the Four Houses. Only that encounter drops the miniature throne."
    for site,h in HOUSES.items():
        directions=f"In Krampus Hollow use /krampus trail {h.trail} to find {h.title}. Offer a Stolen Ribbon to the mask to challenge {h.title_lord}."
        pages[h.token]+=" "+directions
        pages[h.effigy]=directions+" A victory always awards this figurine."
        for key in SETS[site]:
            pages[key]=directions+" Search the main chest or defeat the keeper for a chance. Craft one between two Black Marks to make a second copy."
    return {"krampus_" + key: text + " These details apply " + DEFAULT + "." for key, text in pages.items()}


def pages():
    """Each page's words: item -> text."""
    return {**_hollow_pages(), **_boss_pages(), **{item: _ritual_page(ritual) for item, ritual in RITUALS.items()}}


def rows():
    """recipe_view.json "acquisition_info": the item each page is shown for and its key, in key order."""
    return [{"item": f"{MOD}:{key}", "key": key} for key in sorted(pages())]


def lang_entries(lang):
    for key, text in pages().items():
        lang[f"{PREFIX}.{key}"] = text


if __name__ == "__main__":
    for key, text in sorted(pages().items()):
        print(f"{key}: {text}\n")
