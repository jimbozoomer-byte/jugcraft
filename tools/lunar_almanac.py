"""Illustrated settlement chapters of the flight manual. OpenAI Codex (GPT-6)."""
from PIL import Image,ImageDraw
from lunaryan import A,read,save
from lunar_residents import P
import mars_almanac

LABELS=dict(contents="Contents",resume="Back to page",index_keys="I   /   Contents",**{
    "section.flight":"Flight", "section.station":"Station", "section.moon":"Moon",
    "section.market":"Bellmarket", "section.farm":"Milkglass", "section.gate":"Closed Gate"})
PAGES={
"convoy":("Home twice",
"On the deck of Seven Sails, empty both hands. Crouch and use the lift star. Read the invoice under the canopy or visit the east shuttle.\n\nAt the south ramp, offer 4 Moon Curds or crouch empty-handed for a fight. Free the crew at the far end. Return on the dock star."),
"relief":("Seven Sails",
"Follow a Bellmarket chart. At a new court, go 32 blocks east and 16 south. Use the star on the ground with an empty hand. Keep your suit on. Use the deck star to return.\n\nTake 4 Lunar Basalt and 2 Silver Clover. Ask the pilot for work or visit the medic for emergency air."),
"districts":("The second lift",
"Look for paired crests by a court. Teal marks Bellmarket, gold marks Milkglass and red warns of the Closed Gate. Solve the song to ride down.\n\nEmpty both hands. Hold %2$s and use the Cantor to descend. Do the same on the colored lift by the archive books. If damaged, look for a glowing split on the south rim. Follow the ladders to the books. Check behind the west pillar for a climb down to the street."),
"charts":("Find a town",
"On the Moon, hold %2$s and use Ringing Selenite in the air for the nearest Bellmarket. Its northwest chart keeper sells a map for each town type. Use a chart for coordinates. Sneak to skip courts you have solved.\n\nCharts predict sites. Old or obstructed terrain can lack a lift. Try a fresh court farther out."),
"guild":("Trade and build",
"In friendly towns, use a shopkeeper to trade. Sneak with empty hands for advice. Bring selenite. The southwest porter swaps empty cylinders for full ones.\n\nThe chart keeper sells awnings and rose windows. Start a window at its center. Face the same wall as you build out to five by five. Use an empty hand to cycle a tile. Sneak to go back."),
"market_skiff":("Row the market slip",
"Buy a Bell Willow Market Skiff from the Shell Keeper or craft one with five willow planks and a mussel basket. Load the hold and row to the sorting counter.\n\nStay aboard and show a sample. The keeper pays one Selenite for eight mussels, four nacre or two chowders from the hold. You keep the sample."),
"shellfish":("The shellfish jetty",
"At the southeast jetty, use an empty hand on a pearl-lined basket for two mussels and nacre. Buy starter baskets and live mussels from the Shell Keeper or dairy counter.\n\nSink a basket beside open water and seed it with one mussel. Use two mussels and Cloud Cheese for chowder, or inlay Moon Chalk with nacre."),
"refuge":("Breathe at the harbor",
"Find the signed room west of Bellmarket’s north hall. Load the generator with charcoal and use a water bucket on life support. The southwest porter sells supplies. Read the gauge.\n\nEnter the first door. Stand between doors and use the inner one. Wait for Room air. Keep a helmet handy. A breach or a dry vent can empty this room."),
"bells":("Mend the split bell",
"Use the split bell on the south stage. Show its fragment to the northeast tuner. Ring the bell again to hear four notes from the east.\n\nPlay them backwards on the west keys, on your right facing the stage. Chat shows the reply. Each visitor hears a separate challenge. Return to the bell for a lost fragment or a fresh call."),
"moth":("A companion in vacuum",
"Finish the reply to earn a cocoon, once per visitor at each Bellmarket. Use it above a clear surface. Your moth joins /pets. Feed an injured moth Silver Clover.\n\nWatch its wings change with lunar notes. In vacuum a nearby moth turns amber when your worn pack reaches two minutes of air. Check the gauge even when the moth is away."),
"herd":("Raise Moon calves",
"Ask the ranch hand at the south pens to call a ready cow. Follow the sparks. Use an Empty Moon Milk Can. Wait 90 seconds between milkings.\n\nDairy keepers sell cans, clover beds and calf carriers. Place a calf somewhere clear. Grow Silver Clover in its bed at light 9 or higher. Pick the mature crop and feed two adults to breed your own herd."),
"vat":("Curds and culture",
"Use a milk can and a live culture on a vat. After 45 seconds collect the drained curds, can and spare culture. One starter stays. Press the curds for 25 seconds for a fresh wheel.\n\nUse an empty hand to check or collect. Empty every output. Sneak with empty hands to reclaim inputs. Hoppers feed above or beside and collect below."),
"cloud":("Under the dairy eaves",
"Hang cheesecloth under a beam. Add Drained Moon Curds. After a minute the hem turns gold. Collect Cloud Cheese with an empty hand. Sneak to cancel. Mix cheese, a Moon Pear, Silver Comb and bread for two toasts.\n\nSet four cheeses around Martian Rose Salt. Cut the wheel into four wedges or sell it whole at the Bellmarket dairy for six selenite."),
"aging":("Three ways to age",
"Set up the rack before adding Crescent Cream. Touch Star Glass to any side for Sunward Gold in 2 minutes. Otherwise cover and darken the space in front to light 7 or less for Eclipse Blue in 2½ minutes. All other racks make Crater Swiss in 90 seconds.\n\nChanging conditions pauses the batch. Restore them or take the wheel out to start over."),
"fair":("Enter the tasting",
"Use the desk in the northern fair pavilion of Milkglass to see your entries and today’s special. Submit one plain wedge of each cheese for this town’s Four Moons rosette. Judges keep each entry.\n\nThe featured wedge also earns a display cabinet once per Overworld day here. Take whole Swiss or Blue wheels to the dairy counter for tiles or a calf plush."),
"supper":("Set the table",
"Serve wedges from a whole wheel. Use each kind on the Four Moons board. With an empty hand, point at the serving you want back.\n\nTry cream on berry toast or share a Swiss fondue. Use the pot for four plates. Hold %2$s and use food on a surface to set it down. Break a partly served pot to collect the remaining portions."),
"orders":("Supply an orbital crew",
"In Milkglass, use the empty market cart beside the tasting desk. Fill three orders per town each Overworld day. Take home a clock, seat or orrery. Use the clock for time to dawn. The orrery finds all three towns. Sneak to skip solved courts.\n\nYour own cart can display a wheel anywhere. Sneak with empty hands near the Milkglass lift to trade through a loaded cart."),
"inspection":("Cross quarantine",
"The red lift returns upstairs. Stay within a few blocks of it to avoid the patrol. Beyond it, Pale Wardens challenge visitors because a signal answered their bells.\n\nStamp your papers at the northwest and northeast desks and the south checkpoint, in any order. All three earn safe passage here. Each traveler needs their own stamps."),
"reserve":("Collect your dispatch",
"After inspection, use the ledger in the north hall. Make room for a beacon, a dispatch and an empty reserve fitting. Each visitor can collect once here. Read the letter for the source of the signal.\n\nWear your pack and use the fitting. Its limit rises from 12 to 24 minutes. Carry another charged cylinder to fill the extra bank."),
"inverted_choir":("The Inverted Choir",
"Look east of the north hall for an ivory path behind a Rift Spire. Older gates may lack this passage. Climb the west tower for a tuning stone. No fight required.\n\nTo join, sneak and use the rostrum empty-handed. Dodge the sparks. Strike the lowered mask or heal a teammate. Leave the rim to withdraw."),
"keeper":("Walk the eclipse",
"From the north hall take either side stair down. Speak to the Keeper after inspection. Stand on the named floor as the bar empties. Follow five signs. A miss costs nothing.\n\nPrefer to walk? Sneak and speak for the same prizes without a timer. Earn doors and tiles each time. The first win here also earns a singing effigy.")
}

def paint(index):
    n,g,i=P["night"],P["gold"],P["ivory"]
    k=P[("ice","gold","red")[index]]
    im=Image.new("RGB",(108,33),n[0]);d=ImageDraw.Draw(im)
    # A vault cut through the basalt. Hand-stepped terraces and lit clerestories.
    for x in range(108):
        v=(x//5*13+x//2*3)%7
        d.line((x,0,x,1+v),n[1])
        if x%7==2:d.line((x,v,x,v+2),n[2])
        d.line((x,30-v//3,x,32),k[1])
    for x,y in [(4,9),(14,5),(32,11),(38,8),(71,10),(96,6),(99,14)]:
        d.point((x,y),i[5])
    for x,y in [(1,19),(12,13),(23,18),(31,21),(69,21),(80,15),(92,18),(100,12)]:
        d.rectangle((x,y,x+7,28),n[2])
        d.rectangle((x-1,y,x+8,y+1),k[2])
        d.rectangle((x+2,y-2,x+5,y-1),n[3])
        for a in (x+1,x+3,x+5):
            d.line((a,y+4,a,y+6),k[5] if a%4 else n[0])
        d.line((x,30,x+3,30),k[3])
    d.polygon([(29,32),(37,25),(69,25),(77,32)],n[0])
    if index==0:
        for x,y in [(42,10),(64,10),(53,6)]:
            d.line((x,0,x,y),g[2])
            d.ellipse((x-2,y-1,x+2,y+3),outline=g[4])
            d.polygon([(x-1,y+3),(x+1,y+3),(x+3,y+5),(x+3,y+10),(x+5,y+12),
                       (x+5,y+13),(x-5,y+13),(x-5,y+12),(x-3,y+10),(x-3,y+5)],g[3])
            d.line((x-2,y+6,x-2,y+10),g[6])
            d.line((x-4,y+12,x+4,y+12),g[5])
            d.line((x+1,y+5,x+1,y+10),g[1])
            d.rectangle((x-1,y+14,x+1,y+15),k[5])
        for x in (38,68):
            d.point((x,25),k[3]);d.point((x+1,26),k[5])
    if index==1:
        # Milkglass heifer, gold horns and crescent blaze.
        for s in (-1,1):
            x=53+s*9
            d.line((x,11,x+s*4,7,x+s*4,4),g[3],3)
            d.point((x+s*4,3),g[6])
            d.line((x,14,x+s*6,13),i[4],4)
            d.line((x,14,x+s*5,13),P["red"][3])
        d.rectangle((44,9,62,24),i[3])
        d.rectangle((44,9,62,11),i[5])
        d.rectangle((46,12,60,20),i[4])
        d.polygon([(51,10),(51,14),(54,16),(57,14),(55,17),(52,17),(50,14)],g[4])
        for x in (47,58):
            d.rectangle((x,16,x+1,18),n[0]);d.point((x,16),P["ice"][6])
        d.rectangle((47,20,59,26),P["red"][4]);d.line((48,20,58,20),i[5])
        for x in (49,56):d.rectangle((x,22,x+1,24),P["red"][1])
    if index==2:
        from lunar_residents import portrait
        d.ellipse((39,1,67,29),fill=n[0],outline=g[4])
        d.ellipse((41,3,65,27),outline=k[3])
        face=Image.new("RGB",(16,16))
        portrait("keeper")(ImageDraw.Draw(face),"front",16,16)
        im.paste(face,(46,9))
        # The same grey face and black felt hat as the current gate effigy.
        d.rectangle((46,3,61,9),n[1])
        d.line((47,3,60,3),n[4])
        d.rectangle((46,7,61,8),P["red"][3])
        d.rectangle((53,7,54,8),g[5])
        d.rectangle((40,9,67,10),n[0])
        d.line((40,9,67,9),n[3])
    return im

LABELS["section.orchard"]="Orchards"
PAGES.update({
    "groves": ("Plant a lunar orchard",
        "Cross the bare Moon to find wild willows on moss, pears on silver pasture and spires along dark basalt. Turn ripe fruit, cups or resin into cuttings. Town nurseries and chart keepers also have cuttings.\n\nPlant on lunar dust, basalt, crater moss or silver pasture, even at home. Allow room for branches. Bone meal helps. Put spare cuttings or flowers in regolith pots."),
    "harvest": ("Listen for ripe fruit",
        "Use hanging fruit with an empty hand. Full clusters give one crop and flower again. Leave the supporting leaves in place. Craft any harvest into a new cutting.\n\nWillow cups sing higher as they ripen. Eat golden pears or bake a tart. Bright spire resin lights dusk lanterns. Use an axe on native logs for pale or dark heartwood."),
    "silverbees": ("Keep silverbees",
        "Look for hollow trunks near the Milkglass lift or buy a hive from a herder. Move either with an axe. Stored nectar travels with it.\n\nLight a silver clover bed within six blocks. Let it flower. Keep the entrance and air above the bed clear. Workers also ripen nearby pears. Use the hive with an empty hand to check progress or collect two combs after three returns."),
    "tarts": ("Honey pear tarts",
        "Craft a silver comb, moon pear, Crescent Cream wedge and wheat together. Eat the tart or hold %2$s to set it on a table. Milkglass herders trade tiles for tarts.\n\nTo start another colony, put one comb between two rows of pear planks. A comparator reads the hive from empty to full.")
})


def orchard():
    from grove_paint import stamp, PAINT, GOLD, METAL
    im=Image.new("RGBA",(108,33),"#171c38")
    bark,wood,leaf,pear=PAINT["milkglass_pear"]
    d=ImageDraw.Draw(im)
    for x in range(108):
        h=21+(x//7*11)%5
        d.line((x,h,x,32),leaf[1])
        d.line((x,h,x,h+1),leaf[3])
        if x%5==0:stamp(im,x,29,".7. 454 .3.",leaf)
    for x in (15,90):
        for y in range(5,29,5):stamp(im,x,y,"23543 24543 23432 24432 23542",bark)
        for dx,dy in [(-11,7),(-6,3),(0,1),(5,4),(9,9),(-2,8)]:
            stamp(im,x+dx,dy,"...676... .5656575. 456763564 354654543 .3434532. ..23232..",leaf)
        for dx,dy in [(-7,12),(3,13),(11,14)]:
            stamp(im,x+dx,dy,"..2.. .65.. .75.. 76543 65443 .332.",pear)
    stamp(im,43,4,"..775....577.. .7..64..46..7. .76..4..4..67. ..7654..4567.. ....54..45....",METAL)
    stamp(im,45,9,"..233332.. .26677662. 2070667072 2040444042 .24555542. .21222212. .26555562. ..211112.. ..265562.. ...2332...",GOLD)
    for x,y in [(35,17),(40,21),(57,19),(62,14),(67,15),(71,20)]:stamp(im,x,y,"7",GOLD)
    stamp(im,60,23,"..6777.. .756557. 75555557 .444444. ..2222..",pear)
    return im.convert("RGB")


LABELS["section.cut"]="Singing Cut"
LABELS.update({
    "packing.gather":"Gather", "packing.combined":"Workshop and first flight together",
    "packing.field_footer":"Tools and smelting fuel are extra.",
    "packing.sheet":"Sheet %1$s/%2$s  ›", "packing.planks":"Planks",
})
for material,tip in {
    "iron_ingot":"Raw iron and ingots both count. Smelt the ore. If starting a mine, allow eight more ingots for the iron pick and blast furnace.",
    "copper_ingot":"Raw copper and ingots both count. Mine copper with a stone pick or better and smelt the drops.",
    "tin_ingot":"Tin veins lie between Y -32 and 96. A stone pick works. Raw tin and smelted tin both count.",
    "zinc_ingot":"Find zinc between Y -16 and 80. Mine with a stone pick or better and smelt it. Raw zinc also counts.",
    "nickel_ingot":"Find nickel from Y -64 to 16. Bring an iron pick. Blast the raw nickel into ingots. Both forms count.",
    "osmium_ingot":"Mine pale blue osmium with a stone pick or better. Try Y 12 in new terrain. Raw ore and ingots both count. Smelt the ore for the workshop and circuits.",
    "bauxite":"Look for bauxite between Y 50 and 100. Keep it for the Arc Furnace, which yields a full ingot per block.",
    "redstone":"Mine below Y 16 with an iron pick. Set aside seven dust for the workshop, 14 for circuits and one for orbital fuel.",
    "coal":"This coal covers the ship, factory recipes and tested generator fuel. Set aside extra fuel for smelting raw metals, glass and bricks.",
    "cobblestone":"Set aside the listed cobblestone for the workshop. Your personal furnace, blast furnace and stone tools use extra.",
    "clay_ball":"Bring 108 clay balls for 27 brick blocks. Loose bricks and whole clay or brick blocks count here too. Firing the entire batch takes 14 extra coal or equivalent furnace fuel.",
    "smooth_stone":"Smelt cobblestone to stone, then smelt the stone again. Reserve three extra smooth stone if making a blast furnace.",
    "oak_planks":"Any crafting planks count, including larch. Make a chest and piston, and save two planks for the Heat Generator.",
    "rubber_log":"Bring logs from rubber trees. The Extractor turns them into the rubber needed for the suit and cylinders.",
    "glass":"Smelt sand into clear glass. Keep the blocks whole for Orbital Glass, the helmet and cylinders.",
    "white_wool":"Shear white sheep or craft white wool from string. The suit recipes use white wool.",
    "blaze_powder":"A blaze rod crafts into two powder. Save at least one for the orbital fuel.",
}.items():
    LABELS["packing.field_tip."+material]=tip
LABELS.update({
    "packing.bench":"Bench",
    "packing.machines":"Factory",
    "packing.setup":"New workshop only. Gather these plus Stock.",
    "packing.extra":"Bring a crafting table. Hover for recipes.",
    "packing.stock":"Stock",
    "packing.inputs":"Turn Stock into Bench parts. Hover for steps.",
    "packing.power":"Add Factory for new machines. Allow 419,600 JE.",
})
for material,tip in {
    "bauxite":"Use the Arc Furnace for 22 aluminum ingots. Press all 22 into plates.",
    "hull":"Reserve this last ingot for the hull. The plates, circuits and motors on this list are already made.",
    "iron_ingot":"Keep one for the hull. Send ten to the Steel Foundry, press eight for motors and use two for shafts.",
    "coal":"Bake ten in the Coke Oven. Use the coke with ten iron in the Steel Foundry. Press all ten steel ingots. Craft two coal blocks from the other 18 coal.",
    "copper_ingot":"Draw two ingots into six wires. Craft four cables from two copper and one tin.",
    "tin_ingot":"Put one tin between two copper to make four cables. Each motor uses one cable.",
    "osmium_ingot":"Put four osmium in the Metallurgic Infuser with eight redstone in Feed. Collect four Basic Circuits. Run one through again with six more redstone for the Advanced Circuit.",
    "rubber_log":"Run nine logs through the Extractor for nine rubber. Three bottles of latex also work.",
    "glass":"Use eight for Orbital Glass, two for the helmet and one for each empty cylinder.",
    "white_wool":"Set aside five white wool for the EVA pack and leggings.",
    "blaze_powder":"One powder, two coal blocks, redstone and one aluminum plate make fuel for four flights.",
    "redstone":"Feed eight dust for four Basic Circuits, then six to upgrade one to Advanced. Keep one dust for the orbital fuel.",
    "aluminum_plate":"Press 22 aluminum ingots. Set four plates around iron for the first 16 hull blocks.",
    "steel_plate":"Press ten steel ingots. Use two plates to make ribs, then four for each Launch Plating.",
    "basic_circuit":"In the Metallurgic Infuser, use one osmium and two redstone per Basic Circuit. Make four and keep three.",
    "advanced_circuit":"Return one Basic Circuit to the Metallurgic Infuser. Put six redstone dust in Feed to upgrade it.",
    "electric_motor":"For each motor, use four iron plates, three copper wires, one iron shaft and one copper cable.",
    "rubber":"The Extractor accepts rubber logs or latex. Reserve nine rubber for the suit and two cylinders.",
    "coal_block":"Use two coal blocks, one blaze powder, one redstone dust and one aluminum plate for four fuel."
}.items():
    LABELS["packing.tip."+material]=tip
# Additional cost of one starter workshop. Keep these tips in step with
# FlightManual.workshop() and the fuelled survival recipe test.
for material,tip in {
    "copper_ingot":"Make 28 Bronze Blend from 21 copper and seven tin. Smelt the blend. Use four copper for cables, three for brass and two for the Heat Generator. Draw the last ingot into wire.",
    "tin_ingot":"Use seven tin for bronze and two for cables. Make two batches of four copper cables.",
    "zinc_ingot":"Craft five Machine Casings with 20 zinc and 20 bronze. Alloy the last zinc with three copper for the Wire Drawer.",
    "iron_ingot":"Use seven for the generator and infuser, 31 for an anvil, ten for blast furnaces, five for a hopper, six for shears and one for a piston. Use two in the Coke Oven, press two for the foundry and make four steel.",
    "nickel_ingot":"Use 16 for four batches of Arc Furnace Casings. Spend four on the controller. Build a hollow three by three cube with the controller centered on the front.",
    "osmium_ingot":"Use one osmium for a Heat Generator and one for a Metallurgic Infuser. Place them side by side. A shared face carries power.",
    "redstone":"Use two for the Metallurgic Infuser, two for the arc controller and one each for the piston, Alloy Smelter and Wire Drawer.",
    "cobblestone":"Make eight furnaces. Smelt the bronze before crafting machines. Save four cobblestone for a piston.",
    "bricks":"Use six brick blocks for the Coke Oven, five for the Steel Foundry and 16 for arc casings. Process coke and iron together in the foundry. Press four steel plates for the Extractor.",
    "smooth_stone":"Upgrade two furnaces to blast furnaces. Use one in the arc controller and one in the Steel Foundry.",
    "oak_planks":"Use eight planks for a chest, three for a piston and two for the Heat Generator. Make a hopper from the chest.",
    "coal":"Allow four coal for bronze, four for coke and 38 for the Heat Generator. Leave room for the Press (2 x 3 x 2) and Alloy Smelter (3 x 6 x 2). Feed the lower right front corner of the smelter from the side."
}.items():
    LABELS["packing.machine_tip."+material]=tip
LABELS["packing.result"]="1 ship, 1 pad, 1 suit, 1 spare cylinder and 4 fuel"
LABELS["section.mars"]="Mars"
LABELS["section.temples"]="Pyramids"
LABELS["section.shore"]="Lost Shore"
PAGES["letters"]=("Trade kitchen letters",
    "In Milkglass, trade a Crescent Cream wedge at the dairy for the stuffed fig recipe. On Mars, bring two Reed Grain to the grower for a golden gratin recipe. Both meals use crops from Mars and cheese from the Moon.\n\nRead a card in hand. Craft it with paper for a copy to share. Sneak to set a dish on the table.")
PAGES["wild_trim"]=("Bring the grove home",
    "Hang Willow Fringe from leaves or a ceiling. Scatter Fallen Pear Blossoms on a solid floor. Both lift off when their support breaks. Cut four fringes from willow leaves or four patches of petals from a Cream Star.\n\nAmber Seam Basalt glows beside wild spires. Set Ember Resin between four lunar basalt blocks to make four more.")
PAGES["boat_shed"]=("Find the boat shed",
    "Follow the painted boat east of the Bellmarket lift. Two public landings serve the slip and the cheese stalls across the bridge. Use an empty post to read its route.\n\nSeal four willow planks around Ember Resin. Five sealed boards, a Chiming Seed and lunar selenite make two landings for your own canal.")
PAGES["post_boat"]=("Send a parcel",
    "Set posts beside still water, one or two blocks above the water blocks. Boats take the shortest level route to another loaded post within 48 steps.\n\nUse a stack to pack it. Check the address. Use an empty hand to send or to collect under a green light. If interrupted, try again or sneak with an empty hand to unpack at the start.")
PAGES["field_book"]=("The last survey",
    "Combine paper and lunar selenite for a Field Book. Read it on the Moon. Sneak and read again for up to seven farther sets of sites.\n\nLook for a split dome, a stranded cabin and a glass fault. Use paper on a camera or a framed print to make a copy. Hang it or build a matching camera with it.")
PAGES["glass_moths"]=("Silk under glass",
    "Descend the blue steps into the glass tube. When two pale cocoons hang beneath a moth, collect four lengths of string and a cocoon. The moth stays.\n\nUse glass and three sticks with a cocoon to make a roost. Set it against lunar leaves anywhere. Use the silk to hang cheesecloth.")
PAGES.update(mars_almanac.PAGES)
LABELS["section.belt"]="Asteroid Belt"
PAGES.update({
    "belt":("Land at Drift Harbor","Pack air and return fuel. From the Belt landing, follow the amber lamps to the crab salvager. Buy a chart for the wreck, mine and outlying berths.\n\nFor a free ride home, crouch and use either shell counter with empty hands. Stay for five seconds. Your ship stays here."),
    "freight_meals":("Freight yard kitchen","Follow the Closed Gate freight rails to the striped stall beside the crates. Bring Moon Curd and Rift Saffron. Use the curd on the hot stove.\n\nCarry the warm braid, place it on a table, or sell two to a friendly town porter for one selenite. Craft the stove for your own kitchen."),
    "grip_hares":("Raise Grip Hares","Look by the windlasses on the east side of the glasshouse. Brush the pale tuft from an adult. It grows back in five minutes. Breed a pair with Tether Roots. Pack your kit in a Grip Nest. Sneak and use it on solid ground to let the kit out.\n\nUse a Gripfelt Ladder on a hanging length to lower the next rung."),
    "drift_farms":("The hanging root racks","Hang a root sling beneath Brine Ice or Ice-Seamed Breccia. Pull ripe pink roots by hand. Bake two roots with wheat for a pasty.\n\nUse an empty hand on a loose-shelled adult for two molts. Feed it a root to grow new plates in two minutes. Roots also feed calves and pair ready adults."),
    "mica_beds":("The glasshouse beds","Fly to the glasshouse on the harbor chart. Set beds on brine ice or ice-seamed rock. Plant a Mica Fan. Burrowbees carry spores from ripe fans to bare beds. Roots let a pair breed.\n\nPick full fans by hand. Cook two fans and a tether root on a grazer molt for a griddle. Six fans earn two molts at the quay."),
    "drift_salvage":("Work the haulways","Cross the east bridge for brine ice. The salvager pays two molts for eight ice. Cross west and use the wreck locker empty-handed. Each visitor can claim one tally per wreck.\n\nA tally buys six molts or one fuel. Take an empty cylinder and one molt to the counter for air.")})

PAGES.update({
    "ice_tender":("Fly to the ice tender","Bring paper. Read the harbor chart for the stranded tender’s berth. Jump to rise, steer left or right, move forward and hold sprint to descend. Land on the striped stern.\n\nDisembark and use paper on the builder’s plate by the wheelhouse. Each visitor can take a rubbing."),
    "shipwright":("Stamp a shipbuilder’s mark","Buy the green crab cutter pattern for four molts at the quay. Trace the blue ice hauler pattern aboard the stranded tender.\n\nPlace a Salvager Walkplate and use a pattern on it. Each hull panel takes one Grazer Molt from your inventory. Keep the pattern and stamp another.")})

def generate():
    lang=A/"lang/en_us.json";strings=read(lang)
    text=LABELS.copy()
    for key,(title,body) in PAGES.items():
        text[key]=title;text[key+".body"]=body
    strings.update({"screen.jugcraft.flight_guide."+k:v for k,v in text.items()})
    save(lang,dict(sorted(strings.items())))
    im=Image.new("RGB",(108,297))
    for n in range(3):im.paste(paint(n),(0,33*n))
    im.paste(orchard(),(0,99))
    im.paste(mars_almanac.harbor(),(0,132))
    im.paste(mars_almanac.afterimage(),(0,165))
    im.paste(mars_almanac.crossing(),(0,198))
    im.paste(mars_almanac.temples(),(0,231))
    im.paste(Image.open(A/"textures/gui/wayfarer_belt.png").convert("RGB"),(0,264))
    im.save(A/"textures/gui/lunar_almanac.png")

if __name__=="__main__":generate()
