"""Wayfarer field notes and a miniature of the quay. Original Jugcraft art by OpenAI Codex (GPT-6)."""
from PIL import Image,ImageDraw

PAGES={
    "mars":("Find a canal city",
        "Select Mars on the chart. Pack fuel for the return, a charged suit and spare air. Mark your landing site.\n\nDig up Martian Ochre. Hold it and use it toward open sky for the nearest predicted plaza. Sneak and use the ochre in the air for bearings to the salt harvest, ferry wreck and theatre. This skips older plazas. Some worlds disable towns."),
    "sluices":("Bring the quay to life",
        "South of the plaza, use the brass handle in the dry canal. Keep the middle line wet all the way to the far end. The surveyor under the western sails will trade. Trade figs for charts on a skiff. The grower trades even in drought.\n\nFor your own run, touch a sluice to source water or set it on Saltstone on Mars. Join up to 159 channels on one level."),
    "beds":("Grow by the tide",
        "Plant on Saltstone or Ochre beside a channel in light 9 or higher. A cactus needs dry, wet, dry. A reed needs wet, wet, dry. Keep the channel in place. Check a plant by hand. Bone meal speeds the current stage.\n\nPick ripe crops by hand. Craft a fig or grain into a new plant. Bake one fig above three grain for flatbread."),
    "flock":("Raise canal chickens",
        "Drain a channel within nine blocks of an adult. Put away the grain and let it peck for four seconds. Collect an egg by hand when a gold bead rises over the crest. Give the bird a minute before the next ebb.\n\nHatch on solid ground or bake with figs and grain. Feed Reed Grain to breed adults or help a chick grow."),
    "charts_mars":("Meet the river pilot",
        "Flood the main channel. The pilot pauses at three landings and waits while anyone trades. Two Helix Figs buy a regional chart. A moored deck sells charts too. Use one on Mars to mark a plaza. Sneak and use it for another.\n\nOlder low bridges shorten the run. Look near the middle landing."),
    "weaving":("Weave a town hanging",
        "Look west of the plaza. Find the stepped well, the dye baths or the open theatre. Each has a loom with a local pattern. Use either sailcloth on it, then hang the weaving against a wall.\n\nOne Reed Flatbread buys a loom from the pilot. It keeps its home pattern wherever you take it."),
    "beetles":("Raise a mirror beetle",
        "Try a western garden at Twin Sails or Wind Harp. At home, buy a basin and pod from a grower. Set the dish on a channel. Add the pod, then one Helix Fig. Keep light at 9 or higher.\n\nLine up ripe reed, dish and ripe cactus at the same height. Each plant can be up to five blocks away. Leave air above the row."),
    "pollen":("Harvest Glass Figs",
        "Flood the channel. When the mirrors lift, drain it. Leave both plants ripe until the beetle returns. Pick two Glass Figs or offer Reed Grain for a new pod. Flood again to repeat. Breaking the dish packs the brood into a pod.\n\nBake both figs with one grain and a canal egg. Sneak to serve the Sunwheel Tart."),
    "mirror_mars":("The face above Water Stair",
        "In orbit, use a spyglass on Orbital Glass or open a Water Stair chart. Change the light over the original ridges. Mark the eye and note its coordinates. On Mars, climb the east cheek.\n\nUse the glass in the eye to turn through stored angles of light. Stop at sunset for a bearing and a print. Friends can read the same light. The skiff sells replacement glass."),
    "reply":("Hear the lunar reply",
        "Take Memory of the Sea to a lower lunar Cantor. Or record the Cantor with selenite, place either music box or sea stone, and use the other on it. Keep both. Each listener gets a projector on first pairing.\n\nLost the sea stone? Take selenite back to the original after claiming your gift."),
    "projection":("Read the lost coastline",
        "Touch a projector after pairing. Or teach it both recordings in either order. Each listener needs both songs. The first survey is free. Use paper for copies.\n\nFor a spare projector place selenite over a Tide Lamp, flanked by wave tiles, above three Saltstone Ashlar."),
    "zero":("Find Station Zero",
        "Use the survey on Mars to pin a wind mast. Sneak and use it to try another ridge. Watch for a glowing zero. Turn the mast to clear the packed dust at the door.\n\nOn the set, look at Earth through the camera line. Then slip past the right edge of the sky. Check the store and crew quarters."),
    "tram":("Ride below the stage",
        "Take the east stair beside the set. Ring the platform bell to call the tram. Climb aboard. A second rider has three seconds to join. The car turns back if the line is blocked. The side path goes all the way through.\n\nAt the far balcony, follow the steps down and look for the night porter’s reel."),
    "reels":("Keep the three takes",
        "Leave air above a reel. Each original gives you a film and a print once. Use paper for extra prints. Compare the bell in the last two takes.\n\nHear all three. The pilot takes four Glass Figs for a one-minute canal timer or a Sunwheel Tart for a ship that plays the reply."),
    "shore":("Take the shore home",
        "Behind the shutter, follow the lamps down and around the bend. Touch the blue stone under the mural. Each traveler gets a copy here, even if a friend opened the stair.\n\nHang six tiles in two rows of three. Use the stone to play the tide. After your visit the local surveyor trades replacement tiles for figs.")
}


def harbor():
    im=Image.new("RGB",(108,33))
    d=ImageDraw.Draw(im)
    for y,c in [(0,"302749"),(6,"643956"),(12,"a14a4d"),(17,"ef8156"),(22,"fbae61"),(25,"b55239")]:
        d.rectangle((0,y,107,32),"#"+c)
    for x,y in [(3,6),(16,3),(30,8),(42,2),(67,7),(80,3),(96,10),(102,4)]:
        d.point((x,y),"#ffdc9e")
    for x,y,r in [(26,8,4),(14,12,2)]:
        d.ellipse((x-r,y-r,x+r,y+r),"#ffc587")
        d.ellipse((x-r+2,y-r,x+r+1,y+r-1),"#80425a")
    d.polygon([(0,13),(15,21),(19,19),(35,24),(72,23),(90,16),(99,18),(107,10),(107,26),(0,26)],"#823849")
    for x in (5,21,84,101):
        d.rectangle((x-4,20,x+4,26),"#512940")
        d.rectangle((x-2,17,x+2,21),"#582c42")
        d.line((x-3,17,x+3,17),"#27a8ad")
        d.point((x,19),"#ffecba")
    for n in range(6):
        w=24-3*n
        y=24-3*n
        d.rectangle((54-w,y,54+w,y+2),"#82373a")
        d.line((54-w,y,54+w,y),"#f69556")
        d.line((54-w,y+1,50,y+1),"#bd5435")
        d.rectangle((51,y,57,y+2),"#e4a264")
        d.line((51,y,57,y),"#ffda92")
    d.rectangle((49,4,59,10),"#302440")
    d.rectangle((53,6,55,10),"#ffe9a6")
    d.rectangle((47,3,61,4),"#129398")
    d.line((49,3,59,3),"#84ecce")
    d.polygon([(51,26),(57,26),(64,32),(44,32)],"#1b567d")
    for y,x in [(27,52),(29,54),(31,49)]:d.line((x,y,x+3,y),"#6bdcc9")
    for x in (37,71,30,78):
        y=18 if x in (37,71) else 23
        d.rectangle((x-1,y,x+1,y+8),"#43233c")
        d.rectangle((x-1,y,x+1,y+1),"#ffdf86")
        d.line((x-2,y-1,x+2,y-1),"#28a3ae")
    return im


def afterimage():
    # Negative strip. A stage under a painted Earth, then a cut to the
    # cold harbor where the same outline appears above the tide marks.
    im=Image.new("RGB",(108,33),"#111529")
    d=ImageDraw.Draw(im)
    for x in range(2,107,6):
        for y in (1,30):d.rectangle((x,y,x+2,y+1),"#c5a489")
    for x in (1,55):
        d.rectangle((x,5,x+51,27),"#263455")
        d.rectangle((x+1,6,x+50,26),"#11162e")
    for x in (5,12,41,48):
        d.rectangle((x,6,x+1,25),"#693843")
        d.point((x,9),"#e0a560")
    d.rectangle((3,23,50,26),"#9d5443")
    d.rectangle((13,7,40,22),"#1a2146")
    for x,y in ((16,10),(21,13),(26,10),(37,14),(17,17)):d.point((x,y),"#ffe0a8")
    d.line((33,6,33,10),"#c1905b")
    d.ellipse((30,9,36,15),"#439bc1")
    d.line([(30,11),(32,11),(33,13),(35,12)],"#8af4bd")
    d.line((31,10,33,10),"#fff6b9")
    for x in (8,44):
        d.line((x,18,x,25),"#edf9de")
        d.rectangle((x-2,15,x+2,18),"#dc7934")
        d.rectangle((x-1,16,x+1,17),"#fff9ce")
    for side in (-1,1):
        d.line((24+3*side,19,24+6*side,24),"#ffc465")
    d.rectangle((18,18,30,20),"#dd7533")
    d.line((18,18,30,18),"#ffcb5a")
    d.rectangle((22,14,26,17),"#eee2bc")
    d.line((23,15,25,15),"#2b4560")
    for x in (59,64,96,101):
        d.rectangle((x,6,x+1,26),"#2c3755")
        for y in (10,16,22):d.point((x,y),"#6bf6ea")
    for y in (23,26):d.line((67,y,94,y),"#3c657e")
    for x in range(77,85,2):d.line((x,18,x,24),"#42afca")
    for j,width in enumerate((3,5,6,7,10,13,16,16,13,9,5)):
        color=("bdeaf1","7798ba","56eeee","343350","45648c","7495ae","d6f9fe","1f2648","507297","35425d","82fff2")[j]
        d.line((81-width,9+j,81+width,9+j),"#"+color)
    for x in range(68,96,4):d.point((x,16),"#7efff7")
    return im

PAGES.update({
    "courier":("Send a letter saucer",
        "Sneak to hear rival pyramid stories at the stalls. Trade two Glass Figs at the wet quay for two public posts. Face the delivery direction when placing each. Keep the row above clear and loaded. Match heights within 48 blocks.\n\nPack a stack. Check the address. Use an empty hand to send or collect. Sneak to recall."),
    "packing":("Launch supplies","Carried / needed   •   Hover for crafting steps"),
    "cut":("Find the Singing Cut",
        "Open a canal market. Bring one Reed Grain to the surveyor for a Glassway Chart. Use it to pin the crossing. Hold it in either hand on Mars and turn until the diamond is centered. Sneak and use it to change sites.\n\nFind the glazier at the east kiln. Cross the high glass road for the orchard. Follow the broken lower road down to the beetle nursery."),
    "dust":("Read the red wind",
        "Watch the Mars forecast on your suit. During a storm, get under a solid roof for a clear view. Your suit still uses air.\n\nAt Station Zero the wind can strip fresh crust from the doors while you stand near the mast. Turn the mast by hand in calm weather or at an older studio."),
    "dates":("Play the reed orchard",
        "Plant a Wind Date on Ochre or Saltstone by a wet channel. Leave two blocks above it. Tend in good light. Drain and pick three dates. Mix two with a Helix Fig and Reed Grain. Take a square from the mat with an empty hand.\n\nUse a carillon to play. Sneak to tune it. A ripe reed beside it sings harmony. Pulse it with redstone. A comparator reads the note."),
    "burrows":("Coax a mirror beetle",
        "Below the broken crossing, look for loose mounds. Clear the block above one, tap it and step back. Crouch if you cross the mound. Offer Reed Grain once the parent comes out.\n\nRaise the pod in a basin, or surround one pod with four pieces of Martian Shale to start a burrow at home."),
    "sailbacks":("Lead a sailback",
        "Bond with a Glass Fig. Sneak with an empty hand to lead or park an adult. Stay within 48 blocks on a two-wide path. Breed with Helix Figs.\n\nFit a chest. Open with an empty hand. A roll means cargo. A parcel means 14 or more slots used. Only the keeper can unpack or crate it. Unload and sneak with shears to release it."),
    "soundings":("Hear the Red Archivists",
        "Take the shell stair east of the kiln. Count the gold marks. Turn a valve to pour one measure forward. Sneak to reverse it. The glazier sells spare fittings. Sneak at the horn to reset repaired pools.\n\nUsing the tuned horn starts a fight. Dodge marked water. Listen again after victory for the lunar reply."),
    "glassworks":("Bring the market home",
        "Use a tiny pump on top of a sluice to run stacked channels. Run Pressure Glass straight down beneath the sluice to water or Martian Saltstone within 12 blocks.\n\nSneak and use survey clothing to dress a suit. After seeing all three studio films, ask the glazier about both saucers."),
    "freight":("Drive a freight cart",
        "See all three films and bring eight Glass Figs to the glazier. Set the cart on a clear, level stretch. It skims land and water. Leave three blocks of headroom.\n\nUse to ride. Steer left or right. Jump brakes. Sneak to get off or open the hold. Unload and sneak with shears to pack it.")
})


def crossing():
    """Late light through the high gallery. Broken piers pick up the lower road."""
    im=Image.new("RGB",(108,33))
    d=ImageDraw.Draw(im)
    for y,col in [(0,"432644"),(5,"814056"),(10,"d86141"),(17,"f8954a"),(21,"ffc668")]:
        d.rectangle((0,y,107,32),"#"+col)
    d.ellipse((69,3,81,15),"#ffebae")
    for x,y in [(15,3),(38,2),(50,6),(96,3),(61,1)]:
        d.point((x,y),"#ffe7b8")
    for x,y,w in [(5,7,11),(19,10,14),(35,15,9),(53,18,7),(82,11,9),(92,6,14)]:
        d.rectangle((x,y,x+w,32),"#883c39")
        d.rectangle((x,y,x+2,32),"#c75936")
        d.line((x,y,x+w,y),"#ffab56")
    d.rectangle((0,21,107,32),"#593044")
    for mirror in (False,True):
        for i,(stop,y) in enumerate([(29,14),(34,20),(38,26),(43,30)]):
            a,b=(108-stop,107) if mirror else (0,stop)
            d.rectangle((a,y,b,32),"#472339")
            d.line((a,y,b,y),"#fdad5b")
            d.line((a,y+1,b,y+2),"#b3492f",2)
            for x in range(a+3,b,6):
                d.line((x,y+4,x+2,y+4),"#773137")
    for x,u,y in [(19,90,11),(29,44,23),(68,78,23)]:
        d.rectangle((x,y,u,y+7),"#182433")
        d.rectangle((x,y+1,u,y+4),"#1a858a")
        d.line((x,y+1,u,y+1),"#8ce9d8")
        d.line((x,y+6,u,y+6),"#e0974b")
        for n in range(x+1,u,6):
            d.rectangle((n,y,n+1,y+5),"#354553")
            d.point((n,y),"#ffe7aa")
            d.line((n+2,y+4,n+4,y+2),"#61bcc0")
    for x in (19,84):
        d.rectangle((x,8,x+4,19),"#283142")
        d.rectangle((x-1,8,x+5,8),"#ffbd5b")
        d.rectangle((x+1,10,x+2,12),"#ffce62")
        d.point((x+2,6),"#fff3aa")
    return im

PAGES.update({
    "river":("Read the river temple",
        "Go north from the plaza. The river archive is a separate visit. The bath, boat hall and theatre each have their own street entrance.\n\nRead the three high signs. Set the low dials in reverse order, then touch the seal. Sneak to turn back one step. The surveyor sells missing stones when water reaches the quay."),
    "cistern":("The salt harvest",
        "At Water Stair, take the low west entrance to the baths. Pick pink crystals from the pans. On High Water Saltstone they grow back, even at home.\n\nHand one salt rose to the grower on the east bank. The first earns a miniature. Each later rose earns four tide lamps."),
    "towers":("Silk from the wreck",
        "Walk between the Twin Sails towers and turn right down the slipway. Each visitor can salvage two rolls from each of three bales.\n\nUse silk on the fringe west of the plaza. Mend a tear or leave a spare. The first roll earns a miniature. Later rolls earn six bridge sails each."),
    "orbits":("A concert below",
        "Climb Wind Harp to the star floor. Take the stair on the left beside the stage. Follow it down to the benches.\n\nTouch the copper horn. The singer and flute answer one another. Everyone nearby can listen. Touch the horn during a show to collect your own miniature."),
    "gallery":("Visitors from the Moon",
        "Look at the great portraits. The people of the river knew the hat of a lunar rancher, the hide of a Moon cow and the wings of a silverbee.\n\nAt home, build a relief from nine tiles. Touch each to choose its place in the picture. Sneak to change portraits."),
    "echoes":("Furnish a courtyard",
        "The surveyor sells stonework, instruments and replacement fittings when the canal runs. Sneak and talk for directions. Touch public art to read it. Sneak to restore a replaced panel.\n\nPortable horns play anywhere. Display bales only yield silk in the boat hall. At home, touch a fringe to choose its hem."),
    "orreries":("Take home a town",
        "Each new port pays one miniature per visitor. Leave room for it. Set it down and touch it to hear Mars. Sneak to hear the Moon.\n\nLook for the open well, the twin towers or the low theatre from above. Older single pyramids keep their original streets and archive."),
    "temple_building":("Hang a bridge sail",
        "Buy cloth and carved stones at a wet quay. Learn the building finishes at the tablet. For a hanging sail, face north to raise the right edge. Turn around for the left.\n\nTouch to choose a length. Sneak to change strips. From the flat center, raise the next eight pieces by 0, 0, 1, 1, 2, 3, 4 and 5 blocks.")
})


def temples():
    im=Image.new("RGB",(108,33))
    d=ImageDraw.Draw(im)
    for y in range(33):
        d.line((0,y,107,y),(74+min(24,y)*7,43+y*3,82+y))
    d.ellipse((72,4,85,17),"#ffdd83")
    for x,y in ((9,5),(29,8),(70,3),(94,7),(57,6),(39,2)):
        d.point((x,y),"#ffdfac")
    d.polygon([(0,14),(12,21),(24,18),(43,25),(79,21),(92,16),(107,22),(107,32),(0,32)],"#ac4940")
    for x,h in ((22,4),(80,10)):
        for i in range(4):
            d.rectangle((x-13+i,30-i*3,x+13-i,32-i*3),"#582739")
            d.line((x-13+i,30-i*3,x+5,30-i*3),"#d37243")
        for u in (-7,-5,5,7):
            d.line((x+u,h+5,x+u,20),"#ffc078" if u<6 else "#854040")
        for i in range(3):
            d.rectangle((x-8+i*2,h+4-i*2,x+8-i*2,h+5-i*2),"#713038")
            d.line((x-8+i*2,h+4-i*2,x+4-i*2,h+4-i*2),"#ffd370")
        d.rectangle((x-2,h+6,x+2,20),"#22213a")
        d.line((x,h+8,x,h+10),"#77e1c1")
    d.rectangle((31,23,71,25),"#39243a")
    d.line((31,23,71,23),"#ffb45e")
    d.polygon([(32,25),(42,25),(33,32)],"#512635")
    d.polygon([(71,25),(61,25),(70,32)],"#512635")
    for x in range(32,71):
        y=19-round(8*((x-51)/19)**2)
        d.line((x,y,x,y+2),"#252047")
        d.point((x,y),"#6761a7")
        d.point((x,y+2),"#fdb54b")
    d.rectangle((50,21,52,22),"#126268")
    d.point((51,20),"#fff49d")
    return im
