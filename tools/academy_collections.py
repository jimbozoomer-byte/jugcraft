"""Dress existing work surfaces and add public collections outside the routed aisles."""
from home_college import CATALOG
from retro_game_shop import state


def furnish(cells,put):
    def old(x,y,z):
        return cells.get((x,y,z),("minecraft:air",()))
    def set_free(x,y,z,s):
        if old(x,y,z)[0]!="minecraft:air":raise ValueError(("occupied",x,y,z,old(x,y,z)[0],s[0]))
        put(x,y,z,s)
    def prop(x,y,z,k,f="south"):
        name="college_"+k
        family=CATALOG[name][-1]
        under,props=old(x,y-1,z)
        if (under=="minecraft:air" or under.endswith(("_stairs","_fence","_carpet","_wall"))
            or under.endswith("_slab") and dict(props).get("type")!="top"):
            raise ValueError(("unsupported",x,y,z,k,under))
        extra={"lit":"true"} if family=="fire" else {"open":"false"} if family=="cabinet" else {}
        set_free(x,y,z,state("jugcraft:"+name,facing=f,**extra))
    def desk(x,y,z,k,f="south",base="writing_desk"):
        prop(x,y,z,base,f)
        prop(x,y+1,z,k,f)
    def bust(x,y,z,f="south"):
        set_free(x,y,z,state("minecraft:chiseled_stone_bricks"))
        prop(x,y+1,z,"scholar_bust",f)
    # The teaching dais has a live lectern. Put its tools beside it. From the
    # student side, the chalk diagram matches the pattern printed on the chart.
    for x,z,k in ((64,30,"candelabrum"),(66,30,"lecture_slate"),(70,30,"chalk_tray"),(72,30,"candelabrum"),
                  (60,36,"folio_stack"),(64,36,"star_chart"),(65,36,"sandglass"),(71,36,"quill_set"),
                  (73,36,"illuminated_book"),(75,36,"moon_lamp"),(63,38,"catalogue"),(72,38,"wax_seals")):
        prop(x,27 if z==30 and x in (66,70) else 26,z,k)
    # The Arcanaeum's opposing tables become the bindery and the cartography bench.
    for z,k in ((31,"binding_press"),(33,"wax_seals")):prop(107,26,z,k,"east")
    for z,k in ((31,"atlas_globe"),(33,"star_chart"),(35,"armillary"),(37,"transit"),(38,"moon_lamp")):
        prop(117,26,z,k,"west")
    for x,f in ((109,"east"),(115,"west")):
        prop(x,25,37,"book_trolley",f)
    for x in (109,115):bust(x,25,27)
    # The narrow upper gallery keeps its existing parapet and a through lane.
    for z,k in ((30,"folio_stack"),(35,"catalogue"),(39,"candelabrum")):
        desk(119,35,z,k,"west","archive_drawers")
    # Long reading wing. Use the actual tops of the donor tables.
    for x,z,k in ((150,31,"candelabrum"),(152,31,"catalogue"),(156,31,"quill_set"),(158,31,"moon_lamp"),
                  (157,32,"illuminated_book"),(159,37,"scroll_rack"),(161,37,"sandglass")):
        prop(x,26,z,k)
    for x,k in enumerate(("atlas_globe","star_chart","quill_set","transit"),152):
        desk(x,37,26,k,"south","map_drawers" if x%2==0 else "writing_desk")
    for x in (152,155):prop(x,37,27,"reading_chair","north")
    for z,k in ((30,"moon_lamp"),(33,"book_cradle"),(36,"violet_urn")):
        desk(162,37,z,k,"west","archive_drawers")
    # The Arch-Mage's desk reads from the seat on its north side. Preserve
    # the garden entry, the personal bed and the centre of the study.
    for x,z,k in ((66,31,"moon_lamp"),(67,31,"catalogue"),(68,31,"quill_set"),
                  (70,31,"armillary"),(66,32,"wax_seals"),(69,32,"star_chart")):
        prop(x,52,z,k,"north")
    for z,k in ((34,"cloche"),(35,"pressed_fern"),(36,"violet_urn")):
        desk(77,51,z,k,"west","herb_drawers")
    # A personal desk and tea table in the private annex.
    for x,k in ((40,"folio_stack"),(43,"atlas_globe"),(46,"reading_lamp")):prop(x,53,29,k)
    for x,k in ((44,"tea_service"),(46,"violet_urn"),(48,"candelabrum")):prop(x,53,37,k,"north")
    prop(40,51,37,"slippers","east")
