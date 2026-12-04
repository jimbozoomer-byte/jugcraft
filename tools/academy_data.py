"""Academy M0 fixtures and text; called by the shared material generator."""
import json
from pathlib import Path

LANG = {
    "academy.jugcraft.secret.find_glass": "Look for the copper flues beside the Relic Hand. The glassworkers left a book of four colours near the hearth.",
    "academy.jugcraft.secret.arrange_hearth": "Face all three pieces toward you. Put the Leather Foot Bellows immediately left of the Midden Glass Hearth and the Star Casting Mould immediately right, all at the same height.",
    "academy.jugcraft.secret.formula": "Hold a glass bottle in one hand and a colour in the other. Glowstone dust catches dawn, prismarine crystals hold the tide, an amethyst shard gives dusk and redstone keeps an ember. Use the hearth once.",
    "academy.jugcraft.secret.cooling": "The glass is cooling. Wait for the glow to fade.",
    "academy.jugcraft.secret.cast": "Light under glass · The survey crews carried four colours underground to mark the hours. Your lamp will keep its light when you take it home.",
    "academy.jugcraft.secret.find_map": "A surveyor rests between the forge and the shuttered laboratory. Read the map beside the little stone figure.",
    "academy.jugcraft.secret.route": "The surveyor marked two doors with a copper notch. Follow the brass arrows east through the laboratory door, then turn right. Press the seam in the stone on your right. A second seam opens onto the court stairs.",
    "academy.jugcraft.secret.shelter": "The surveyor’s refuge · Beneath the court the last crew kept two dry bunks, tea and a lamp for travellers. The notched western door leads back to the stairs.",
    "academy.jugcraft.secret.surveyor": "A glassmaker carved this figure in memory of the surveyor who found the short way home. Look for a map beside it.",
    "academy.jugcraft.secret.log": "Last entry · Leave the blue lamp burning. Anyone who comes down here in a storm can press either door from inside, even if they lost the map.",
    "academy.jugcraft.secret.find_marks": "Use the three snow-capped stones on the west rail of the entrance bridge. A gust makes the marks shine. You can brush away the snow yourself.",
    "academy.jugcraft.secret.breath": "Breath · A curled line. The wind enters the throat of the pass.",
    "academy.jugcraft.secret.feather": "Feather · A falling plume. The wind slips between the towers.",
    "academy.jugcraft.secret.bell": "Bell · The little clapper has no cord. The wind rings it on its way out.",
    "academy.jugcraft.secret.return_marks": "All three marks are in your journal. Read the open blue folio on the west side of the Hall of Elements, beside the copper swallow.",
    "academy.jugcraft.secret.lecture": "Lecture · A bridge can sing. Breath is the gap under the arch. Feather is the thin stone that divides the passing air. Bell is the hollow in the parapet. Each was cut to a different note.",
    "academy.jugcraft.secret.whistle": "Jori whistles three notes and points to the little bridge on the model. Now you know how to tune it.",
    "academy.jugcraft.secret.find_augur": "In the round chamber north of the Echo chimes, use the Listening Font while holding Research Notes. The Augur only needs to see them.",
    "academy.jugcraft.secret.augur": "The Augur · Beneath the College a single voice remembers every question asked in the Hall. Sneak and use the font with your notes for a second answer.",
    "academy.jugcraft.secret.first": "Your first page still has room. Write down the sound the ice makes just before it clears. One day you will want to tell someone what you heard.",
    "academy.jugcraft.secret.scholar": "I know that hand. You have written a discovery of your own. When you hear a second voice in this room it will be the next scholar reading your words.",
    "academy.jugcraft.secret.listen": "A child once asked who would remember the last question. I asked her to set a shell by the water. Hold it to your ear and tell me if she is still waiting.",
    "academy.jugcraft.secret.heard": "Elowen lowers her voice. So you heard the Augur too. I was the child who left that shell.",
    "academy.jugcraft.secret.chimes": "Ice chimes · Use for the high note. Sneak and use for the low note. The listening font is on the central dais.",
    "academy.jugcraft.secret.find_garden": "In the Archmage’s garden, look under the brass sight. A gardener set a star into the floor.",
    "academy.jugcraft.secret.garden": "The Crown Garden · A gardener polished the sight for forty winters. On the last night she found a fifth point on the Crown. A nightbell had opened in the lens.",
    "academy.jugcraft.secret.find_sky": "In the upper study, the three windows above the flat files hold a piece of the northern lights.",
    "academy.jugcraft.secret.sky": "The Winter Crossing · A hare ran from a ship to the first tree ashore. The lights trailed behind her like ribbons of wet silk. That is how the first navigator found the College.",
    "academy.jugcraft.secret.flowers": "Nightbells catch starlight from dusk to dawn. They shine even under a roof.",
    "academy.jugcraft.secret.almanac": "Garden · Match the sight to the mosaic under its feet. Crossing · Set three plates side by side facing the same way. Follow the windows from Sail through Hare to Fir. Use to turn. Sneak and use the sight or the middle plate with an empty hand to check. Daylight works too.",
    "academy.jugcraft.secret.turn": "%s · Use to turn again. Sneak and use to check.",
    "academy.jugcraft.secret.aim": "%s · Match the mosaic directly under the sight.",
    "academy.jugcraft.secret.align": "%s · Read the three windows. Face all three plates the same way, then check the middle one.",
    "academy.jugcraft.secret.sign_crown": "Crown",
    "academy.jugcraft.secret.sign_sail": "Sail",
    "academy.jugcraft.secret.sign_hare": "Hare",
    "academy.jugcraft.secret.sign_fir": "Fir",
    "academy.jugcraft.secret.returned": "Orren laughs. Sella saved a whole boat and still remembered my spectacles. I think she deserves the next clear night at the telescope.",
    "academy.jugcraft.secret.find_echo": "Below the College, listen for a five-note call in the Echo Vault. The cylinder also prints the tune.",
    "academy.jugcraft.secret.score": "The crossing song · Snow, Pine, Tide, Ember, Pine. Play the four chimes in that order, returning to Pine for the last note. Sneak and use any chime to hear and name it without guessing.",
    "academy.jugcraft.secret.echo": "Echo Vault · When fog hid the bridge, one bell keeper stayed on each bank. The fifth note meant the last apprentice had crossed safely.",
    "academy.jugcraft.secret.arrange_echo": "This chime plays on its own. To answer the vault, place Tide, Pine, Ember and Snow in a straight row, all facing the same way.",
    "academy.jugcraft.secret.tide": "Tide · lowest note",
    "academy.jugcraft.secret.pine": "Pine · second note",
    "academy.jugcraft.secret.ember": "Ember · third note",
    "academy.jugcraft.secret.snow": "Snow · highest note",
    "academy.jugcraft.secret.find_diary": "A kitchen apprentice used to sew after midnight. Follow the draught by the Attainment pantry.",
    "academy.jugcraft.secret.draught": "Even with the ovens banked, this flame leans toward the stitching at night. Try walking through the hanging stars.",
    "academy.jugcraft.secret.curtain": "A thread of warm air slips through the cloth. You can walk through it.",
    "academy.jugcraft.secret.diary": "An apprentice's pattern · I stitched a little lantern moth for the wall so I would have company on the late shift. Copy it with a glass pane, honeycomb, a feather and a dark oak slab.",
    "academy.jugcraft.secret.missing": "A glassworker's desk stands empty upstairs in Countenance. Sneak and ask the archivist, gardener or Tempest tutor about the missing scholar.",
    "academy.jugcraft.secret.rumor_moss": "Valenne lowers her voice. Sella missed another supper. Her last order was for moss that grows without sunlight. Try asking Orren about it.",
    "academy.jugcraft.secret.rumor_quill": "Quill checks the register. Sella took out a book on echoes and never brought it back. Orren signed beside her.",
    "academy.jugcraft.secret.lead": "Orren remembers Sella · She left to measure the sound of thawing ice. Try reading her blotter at the empty desk upstairs in Countenance.",
    "academy.jugcraft.secret.desk": "A reversed impression on Sella's desk · East from the undercroft crossroads. Take the laboratory door. Leave my notes under the split light.",
    "academy.jugcraft.secret.lab": "Sella's field notes · The singing ice was a fishing boat's bell heard through the thaw. I went down to help bring her in. Tell Orren he can have his reading glasses back.",
    "academy.jugcraft.secret.flight": "I · The Last Courier. When the passes froze, our mail came by raven. In the margin someone has drawn a WING.",
    "academy.jugcraft.secret.vespers": "II · Vespers at Sea. On foggy evenings the keeper rang the library BELL to lead the fishing boats home.",
    "academy.jugcraft.secret.lock": "III · The Locksmith's Debt. I could pay no tuition, so I made the archive a KEY that no one could lose. Read the three margins in order and touch their seals behind the library gate.",
    "academy.jugcraft.secret.winter": "Five Fingers of Winter. Below the forge lamps, wake the Hand as the gardeners did. Plant the SEED. Bring a WAVE of water. Wait for the first LEAF. Give it SUN, then let it sleep under the MOON.",
    "academy.jugcraft.secret.find_stacks": "The Arcanaeum hides a stair. Look for three numbered books lying open. Touch the matching seals in chapter order. Sneak and touch to read a symbol.",
    "academy.jugcraft.secret.stacks": "The restricted stacks · During the long freeze the archivists lent their warmest room to the seed keepers. The last growing instructions are still there.",
    "academy.jugcraft.secret.find_hand": "Find Five Fingers of Winter in the restricted stacks, then visit the stone hand near the Midden Forge.",
    "academy.jugcraft.secret.hand": "The Relic Hand · Each finger remembers one gardener who stayed through the dark winter. For a little while their lamps burn together again.",
    "academy.jugcraft.secret.arrange_stacks": "Set Bell, Key and Wing in a row facing the same way. Put two Sliding Bookcases directly under the Key, facing the same way.",
    "academy.jugcraft.secret.arrange_hand": "Arrange Seed, Wave, Sun, Leaf and Moon in one row, all facing the same way.",
    "academy.jugcraft.secret.correct": "%s rings true. %s of %s seals answered.",
    "academy.jugcraft.secret.retry": "%s breaks the phrase. %s of %s seals remain in tune.",
    "academy.jugcraft.secret.bell": "Bell seal",
    "academy.jugcraft.secret.key": "Key seal",
    "academy.jugcraft.secret.wing": "Wing seal",
    "academy.jugcraft.secret.seed": "Seed seal",
    "academy.jugcraft.secret.wave": "Wave seal",
    "academy.jugcraft.secret.sun": "Sun seal",
    "academy.jugcraft.secret.leaf": "Leaf seal",
    "academy.jugcraft.secret.moon": "Moon seal",
    "academy.jugcraft.roll": "College field lessons  %s / %s",
    "academy.jugcraft.entry": "%s  ·  %s\n%s",
    "academy.jugcraft.show": "Hold your answer in either hand and speak to the instructor. You keep it. Sneak while speaking for a hint.",
    "academy.jugcraft.hint": "%s would like to see a sample of %s. Hold it and speak again without sneaking.",
    "academy.jugcraft.coda": "Six lessons complete. Elowen's winter globe was a gift from the first apprentices. Each added one fleck of snow before the glass was sealed.",
    "academy.jugcraft.academy_student.room": "West residence, beside the miniature",
    "academy.jugcraft.academy_student.question": "Find the bridge on my little model. What instrument points toward world spawn in the Overworld?",
    "academy.jugcraft.academy_student.answer": "Stand with the bridge behind you. The supper room and kitchens are on your left, the teaching garden and baths on your right. The Hall is straight ahead.",
    "academy.jugcraft.academy_verdance.room": "East residence, beside the teaching flower",
    "academy.jugcraft.academy_verdance.question": "Bring the little yellow flower that shares its name with a lion's tooth. Count the separate florets in its head.",
    "academy.jugcraft.academy_verdance.answer": "A dandelion head is a whole crowd of tiny flowers. Each can send a seed away on its own parachute. Follow the stairs up twice to see our glasshouse.",
    "academy.jugcraft.academy_kitchen.room": "Kitchen beneath the west residence",
    "academy.jugcraft.academy_kitchen.question": "We need the grain you lay in a row of three to make a loaf. Can you show me some?",
    "academy.jugcraft.academy_kitchen.answer": "The crafting table is across from the ovens. Use the smokers for food and the middle furnace for other work. The pastry board marks our kneading island.",
    "academy.jugcraft.academy_archive.room": "Arcanaeum, by the coloured index",
    "academy.jugcraft.academy_archive.question": "Before ink or binding, we start with a blank sheet. Make one batch from three sugar canes and show me a sheet.",
    "academy.jugcraft.academy_archive.answer": "The coloured tabs divide the index by subject. Follow the stacks into the Grand Reading Hall. Look upstairs for Orren's little brass planets.",
    "academy.jugcraft.academy_tempest.room": "Upper gallery of the Grand Reading Hall",
    "academy.jugcraft.academy_tempest.question": "My planets fit on a desk. To study the real sky, show me the viewing instrument made with copper and amethyst.",
    "academy.jugcraft.academy_tempest.answer": "Try following the seven marks on the chart across the desk. The same pattern appears on the teaching slate in the Hall. A real observatory still needs open sky.",
    "academy.jugcraft.academy_magister.room": "Arch-Mage study above the Hall",
    "academy.jugcraft.academy_magister.question": "Look through my winter globe. Show me a single purple shard from a fully grown crystal cluster.",
    "academy.jugcraft.academy_magister.answer": "Leave the budding stone in its geode and harvest the clusters. Down in the court, the Memory Ward has a light sequence of its own. Read its inscription before touching the runes.",
    "academy.jugcraft.rune.0": "Dawn rune.",
    "academy.jugcraft.rune.1": "Dusk rune.",
    "academy.jugcraft.rune.2": "Noon rune.",
    "academy.jugcraft.rune.3": "Night rune.",
    "academy.jugcraft.effects": "College atmosphere: %s",
    "block.jugcraft.academy_ward": "College Memory Ward",
    "block.jugcraft.academy_rune": "Courtyard Rune",
    "journal.jugcraft.section.academy": "College of Winterhold",
    "academy.jugcraft.welcome": "Professor Arctus Vale, Master of Radiance: Welcome to the College. Your journal records your own research. Sneak and speak to me for a reminder without opening it.",
    "academy.jugcraft.lesson": "Radiance lesson: examine luminous specimens through the existing Concordance system, then study at a Lampwright's Bench in the Hall of the Elements. Bring your own materials; the bench and journal show requirements. No research is granted by speaking to an instructor.",
    "academy.jugcraft.clue": "The ward remembers four lights. Watch the courtyard stones, then use them in order: Dawn (gold), Noon (white), Dusk (blue), Night (violet). Each stone carries its own color; pause longer than ten seconds or press a wrong stone to restart.",
    "academy.jugcraft.correct": "The ward answers: %s of 4 lights remembered.",
    "academy.jugcraft.reset": "The lights scatter. Begin again with Dawn. Use the central amethyst ward to read the sequence.",
    "academy.jugcraft.lore": "Courtyard memory: The first wardens bound no storm to this stone. They bound a promise: knowledge must pass from hand to hand. A worn inscription points toward the passages beneath the teaching hall. This memory is now recorded in your Concordance Journal.",
    "academy.jugcraft.dormant": "This rune has no connected College memory ward.",
    "academy.jugcraft.busy": "The ward is attending to other apprentices. Try again in ten seconds.",
}


from academy_practicals import MESSAGES as PRACTICALS
LANG.update({"academy.jugcraft.practice."+k:v for k,v in PRACTICALS.items()})


def assets(root, write, lang):
    lang.update(LANG)
    write(root / "blockstates/academy_ward.json", {"variants": {"": {"model": "jugcraft:block/academy_ward"}}})
    write(root / "models/block/academy_ward.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "minecraft:block/amethyst_block"}})
    # Each top has a distinct material, so the clue does not depend solely on particle visibility.
    tops = ("gold_block", "blue_ice", "calcite", "amethyst_block")
    write(root / "blockstates/academy_rune.json", {"variants": {
        f"rune={i}": {"model": f"jugcraft:block/academy_rune_{i}"} for i in range(4)}})
    for i, top in enumerate(tops):
        write(root / f"models/block/academy_rune_{i}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "side": "minecraft:block/chiseled_stone_bricks", "bottom": "minecraft:block/stone_bricks", "top": f"minecraft:block/{top}"}})


def main():
    root = Path(__file__).resolve().parents[1]
    resources = root / "src/main/resources"
    target = resources / "assets/jugcraft"
    written = []
    def write(path, data):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
        written.append(path.relative_to(resources).as_posix())
    lang_path = target / "lang/en_us.json"
    lang = json.loads(lang_path.read_text(encoding="utf-8"))
    assets(target, write, lang)
    # Preserve post-generation extension ordering/Unicode in the shared language file.
    text = lang_path.read_text(encoding="utf-8")
    lines = text.splitlines()
    for key, value in LANG.items():
        encoded = json.dumps(key)
        replacement = "  " + encoded + ": " + json.dumps(value) + ","
        existing = next((i for i, line in enumerate(lines) if line.lstrip().startswith(encoded + ":")), None)
        if existing is not None:
            lines[existing] = replacement.rstrip(",") if not lines[existing].endswith(",") else replacement
        else:
            insert = next(i for i, line in enumerate(lines) if line.startswith('  "') and line.split('"')[1] > key)
            lines.insert(insert, replacement)
    lang_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    manifest = root / "tools/data/generated-material-resources.json"
    manifest.write_text(json.dumps(sorted(set(json.loads(manifest.read_text())) | set(written)), indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
