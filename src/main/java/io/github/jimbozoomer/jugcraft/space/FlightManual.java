package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.Kind;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.*;

/** Item references live beside their registrations. The client supplies all UI
 * and text. Each section has one illustrated contents tab and up to eight topics. */
public final class FlightManual {
    public enum Section { FLIGHT, STATION, MOON, MARKET, FARM, GATE, ORCHARD, MARS, SHORE, CUT, TEMPLES, BELT, VENUS }
    /** Standard recipes for one launch pad, lander, suit, spare cylinder and
     * four fuel. MarsFirstFlightGameTests spends this exact basket at a bench. */
    public record Supply(Item item,int needed) {}
    private static Supply part(String name,int n){
        return new Supply(material(name),n);
    }
    public static List<Supply> supplies(){
        return List.of(part("aluminum_plate",22),part("steel_plate",10),new Supply(Items.IRON_INGOT,1),
                part("basic_circuit",3),part("advanced_circuit",1),part("electric_motor",2),
                new Supply(Items.GLASS,12),new Supply(Items.WOOL.white(),5),part("rubber",9),
                new Supply(Items.COAL_BLOCK,2),new Supply(Items.BLAZE_POWDER,1),new Supply(Items.REDSTONE,1));
    }

    /** Extra materials for building and running the machines used by stock().
     * Assumes a crafting table and ready ingots. Fuel includes the generator
     * allowance tested by MarsWorkshopGameTests.fuelledWorkshop. */
    public static final int GENERATOR_COAL=38;
    public static final long STOCK_ENERGY=419_600L;
    public static List<Supply> workshop(){
        return List.of(new Supply(Items.COPPER_INGOT,31),part("tin_ingot",9),part("zinc_ingot",21),
                new Supply(Items.IRON_INGOT,68),part("nickel_ingot",20),part("osmium_ingot",2),
                new Supply(Items.REDSTONE,7),new Supply(Items.COBBLESTONE,68),new Supply(Items.BRICKS,27),
                new Supply(Items.SMOOTH_STONE,6),new Supply(Items.OAK_PLANKS,13),
                new Supply(Items.COAL,8+GENERATOR_COAL));
    }

    /** Inputs for an equipped workshop. Process these into supplies(). */
    public static List<Supply> stock(){
        return List.of(part("bauxite",22),new Supply(Items.IRON_INGOT,21),new Supply(Items.COAL,28),
                new Supply(Items.COPPER_INGOT,4),part("tin_ingot",1),part("osmium_ingot",4),part("rubber_log",9),
                new Supply(Items.GLASS,12),new Supply(Items.WOOL.white(),5),
                new Supply(Items.BLAZE_POWDER,1),new Supply(Items.REDSTONE,15));
    }

    private static Item material(String name){
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(io.github.jimbozoomer.jugcraft.Jugcraft.id(name));
    }

    private static final class FieldMaterials {
        static final Map<Item,Item> RAW = Map.of(
                Items.IRON_INGOT,Items.RAW_IRON, Items.COPPER_INGOT,Items.RAW_COPPER,
                material("tin_ingot"),material("raw_tin"), material("zinc_ingot"),material("raw_zinc"),
                material("nickel_ingot"),material("raw_nickel"), material("osmium_ingot"),material("raw_osmium"));
    }

    /** The workshop and ship draw on the same stockpile. The first sheet lists
     * the mining trip. The second contains masonry, timber and provisions. */
    public static List<Supply> gathering(){
        var totals=new LinkedHashMap<Item,Integer>();
        for(var list:List.of(workshop(),stock()))for(var s:list)totals.merge(s.item(),s.needed(),Integer::sum);
        var ordered=new ArrayList<Supply>();
        for(var item:List.of(Items.IRON_INGOT,Items.COPPER_INGOT,material("tin_ingot"),material("zinc_ingot"),
                material("nickel_ingot"),material("osmium_ingot"),material("bauxite"),Items.COAL,Items.REDSTONE)){
            var n=totals.remove(item);
            if(n!=null)ordered.add(new Supply(item,n));
        }
        totals.forEach((item,n)->ordered.add(item==Items.BRICKS ? new Supply(Items.CLAY_BALL,4*n) : new Supply(item,n)));
        return List.copyOf(ordered);
    }

    public static int carried(Supply s, net.minecraft.world.entity.player.Inventory inventory, boolean gathering){
        if(s.item()==Items.OAK_PLANKS){
            int total=0;
            for(int i=0;i<inventory.getContainerSize();i++){
                var stack=inventory.getItem(i);
                if(stack.is(net.minecraft.tags.ItemTags.PLANKS))total+=stack.getCount();
            }
            return total;
        }
        int count=inventory.countItem(s.item());
        if(gathering && s.item()==Items.CLAY_BALL)
            return count+inventory.countItem(Items.BRICK)+4*(inventory.countItem(Items.BRICKS)+inventory.countItem(Items.CLAY));
        var raw=gathering ? FieldMaterials.RAW.get(s.item()) : null;
        return raw==null ? count : count+inventory.countItem(raw);
    }

    public record Topic(Section section,String key,ItemLike... examples) {}
    public static List<Topic> pages(){
        return List.of(
            new Topic(Section.FLIGHT,"pad",PAD,KIT,FUEL),
            new Topic(Section.FLIGHT,"packing",HULL,RIB,PAD,KIT),
            new Topic(Section.FLIGHT,"suit",HELMET,PACK,LEGS,BOOTS,CYLINDER,AIR),
            new Topic(Section.FLIGHT,"crew",KIT,FUEL),
            new Topic(Section.FLIGHT,"helm",KIT,PACK),
            new Topic(Section.FLIGHT,"berth",PAD,CARD,KIT),
            new Topic(Section.FLIGHT,"home",FUEL,PAD,KIT),
            new Topic(Section.FLIGHT,"courier",WillowPost.SKY,MirrorBasin.FRUIT,CanalFarm.GRAIN),
            new Topic(Section.STATION,"hull",HULL,RIB,WINDOW,LAMP),
            new Topic(Section.STATION,"air",Station.SUPPORT,CYLINDER),
            new Topic(Section.STATION,"lock",Station.HATCH,WINDOW),
            new Topic(Section.STATION,"gauge",StationFittings.GAUGE,StationFittings.GRATE,StationFittings.PORTHOLE,
                StationFittings.SIGN,StationFittings.GUIDE),
            new Topic(Section.MOON,"moon",DUST,ROCK,SELENITE),
            new Topic(Section.MOON,"court",LunarChoir.CANTOR,LunarChoir.NOTES[0],LunarChoir.NOTES[1],LunarChoir.NOTES[2],LunarChoir.GIFT),
            new Topic(Section.MOON,"archive",LunarArchive.SEAL,LunarArchive.BOXES[0],LunarArchive.BOXES[1],LunarArchive.BOXES[2],LunarArchive.MURALS[0]),
            new Topic(Section.MOON,"districts",lift(Kind.BELL),lift(Kind.MILK),lift(Kind.GATE)),
            new Topic(Section.MOON,"charts",CHARTS[0],CHARTS[1],CHARTS[2]),
            new Topic(Section.MOON,"guild",GuildDecor.window(Kind.BELL),GuildDecor.window(Kind.MILK),GuildDecor.window(Kind.GATE),
                GuildDecor.MAP,GuildDecor.awning(Kind.MILK),GuildDecor.BAND),
            new Topic(Section.MOON,"field_book",FieldPlates.NOTES,FieldPlates.CAMERAS[0],FieldPlates.PRINTS[1],FieldPlates.PRINTS[2]),
            new Topic(Section.MOON,"glass_moths",FieldPlates.ROOST,FieldPlates.COCOON,Items.STRING),
            new Topic(Section.MARKET,"refuge",Bellmarket.NOTICE,GuildDecor.AIR_RACK,Station.SUPPORT,StationFittings.GAUGE),
            new Topic(Section.MARKET,"market_skiff",MarketSkiff.ITEM,Bellwater.TRAY,Bellwater.MUSSEL,SELENITE),
            new Topic(Section.MARKET,"shellfish",Bellwater.TRAY,Bellwater.MUSSEL,Bellwater.NACRE,Bellwater.TILE,Bellwater.CHOWDER),
            new Topic(Section.MARKET,"bells",Bellmarket.BELL,Bellmarket.FRAGMENT,CHIME,Bellmarket.DOORS[0],Bellmarket.DOORS[1],Bellmarket.DOORS[2]),
            new Topic(Section.MARKET,"moth",Bellmarket.COCOON,Milkglass.CLOVER),
            new Topic(Section.MARKET,"relief",Relief.LAMP,Relief.FRUIT,Relief.POT,Relief.KEEPSAKE),
            new Topic(Section.MARKET,"convoy",Convoy.MEMORY,Convoy.ECHO,Convoy.GRATE,Convoy.BRONZE),
            new Topic(Section.FARM,"dairy",MoonDairy.CAP,MoonDairy.CURD,MoonDairy.FRESH,LunarChoir.LIGHT,MoonDairy.AGED),
            new Topic(Section.FARM,"herd",Milkglass.BED,Milkglass.CLOVER,Milkglass.CARRIER,Milkglass.TIN,Milkglass.MILK),
            new Topic(Section.FARM,"vat",Milkglass.VAT,Milkglass.CULTURE,Milkglass.BUNDLE,Milkglass.PRESS),
            new Topic(Section.FARM,"aging",Milkglass.RACK,MoonDairy.SWISS_WHEEL,MoonDairy.BLUE_WHEEL,MoonDairy.AGED),
            new Topic(Section.FARM,"fair",CheeseFair.DESK,CheeseFair.MEDAL,CheeseFair.CASE,Milkglass.PLUSH,Milkglass.TILE),
            new Topic(Section.FARM,"supper",CheeseFair.BOARD,MoonSupper.TOAST,MoonSupper.POT,MoonSupper.DIP),
            new Topic(Section.FARM,"cloud",Milkglass.CLOTH,Milkglass.CLOUD,Milkglass.TOAST,MoonDairy.ROSE_WHEEL,MoonDairy.ROSE),
            new Topic(Section.FARM,"orders",MarketOrders.CART,MarketOrders.CLOCK,MarketOrders.CHAIR,MarketOrders.ORRERY),
            new Topic(Section.GATE,"inspection",INSPECTION[0],INSPECTION[1],INSPECTION[2],VAULT,LOG),
            new Topic(Section.GATE,"freight_meals",FreightCanteen.STOVE,MoonDairy.CURD,LunarTimber.SPIRE.flower,FreightCanteen.BRAID),
            new Topic(Section.GATE,"reserve",RESERVE,PRIZE,PACK,AIR),
            new Topic(Section.GATE,"keeper",GateKeeper.MASK,GateKeeper.TILES[0],GateKeeper.TILES[1],GateKeeper.TILES[2],GateKeeper.DOOR),
            new Topic(Section.GATE,"inverted_choir",InvertedChoir.TONE,InvertedChoir.SKYLINE),
            new Topic(Section.ORCHARD,"groves",LunarTimber.WILLOW.sapling,LunarTimber.PEAR.sapling,LunarTimber.SPIRE.sapling,
                    LunarGrove.MOSS,LunarGrove.TURF,LunarMaterials.POT),
            new Topic(Section.ORCHARD,"harvest",LunarTimber.WILLOW.harvest,LunarTimber.PEAR.harvest,LunarTimber.SPIRE.harvest),
            new Topic(Section.ORCHARD,"wild_trim",GroveTrim.FRINGE,GroveTrim.PETALS,GroveTrim.AMBER),
            new Topic(Section.ORCHARD,"boat_shed",WillowPost.SIGN,WillowPost.TIMBER,WillowPost.POST,WillowPost.PENNANT),
            new Topic(Section.ORCHARD,"post_boat",WillowPost.POST,LunarTimber.PEAR.harvest),
            new Topic(Section.ORCHARD,"silverbees",OrchardApiary.HOLLOW,OrchardApiary.HIVE,Milkglass.BED,OrchardApiary.HONEY),
            new Topic(Section.ORCHARD,"tarts",OrchardApiary.TART,OrchardApiary.HONEY,LunarTimber.PEAR.harvest,MoonDairy.CREAM,
                    net.minecraft.world.item.Items.WHEAT,OrchardApiary.RACK),
            new Topic(Section.ORCHARD,"letters",FarmLetters.ORCHARD,FarmLetters.FIGS,FarmLetters.QUAY,FarmLetters.GRATIN),
            new Topic(Section.MARS,"mars",Mars.OCHRE,Mars.SCARP,Mars.CHALK,Mars.SHALE,Mars.ADOBE,Mars.ASHLAR),
            new Topic(Section.MARS,"sluices",CanalFarm.GATE,CanalFarm.CHANNEL,Mars.WAVE,Mars.SUN,Mars.LAMP,QuayWare.BLUE),
            new Topic(Section.MARS,"beds",CanalFarm.CACTUS,CanalFarm.REED,CanalFarm.FIG,CanalFarm.GRAIN,CanalFarm.LOAF),
            new Topic(Section.MARS,"flock",CanalChicken.EGG,QuayWare.PEN,CanalChicken.PIE,CanalFarm.GRAIN),
            new Topic(Section.MARS,"beetles",MirrorBasin.BASIN,MirrorBasin.POD,CanalFarm.FIG,CanalFarm.CHANNEL),
            new Topic(Section.MARS,"pollen",MirrorBasin.FRUIT,MirrorBasin.TART,CanalFarm.GRAIN,CanalChicken.EGG),
            new Topic(Section.MARS,"charts_mars",RiverMarket.DECK,RiverMarket.PROW,RiverMarket.CHARTS[0],RiverMarket.CHARTS[1],RiverMarket.CHARTS[2],WindString.STRING),
            new Topic(Section.MARS,"weaving",CanalLoom.LOOMS[0],CanalLoom.LOOMS[1],CanalLoom.LOOMS[2],
                    CanalLoom.CLOTH[0],CanalLoom.CLOTH[1],CanalLoom.CLOTH[2],Mars.STRIPE,Mars.INDIGO),
            new Topic(Section.SHORE,"river",TideArchive.SEAL,TideArchive.TABLET,TideArchive.DIAL,TideArchive.DOOR),
            new Topic(Section.SHORE,"mirror_mars",SunsetGlass.PRINT,SunsetGlass.EYE,RiverMarket.CHARTS[0],Items.SPYGLASS,WINDOW),
            new Topic(Section.SHORE,"shore",TideArchive.RECORD,TideArchive.MURAL[0],TideArchive.MURAL[1],TideArchive.MURAL[2]),
            new Topic(Section.SHORE,"reply",LunarArchive.BOXES[0],LunarArchive.BOXES[1],LunarArchive.BOXES[2],TideArchive.RECORD,Spaceflight.SELENITE),
            new Topic(Section.SHORE,"projection",ShoreReply.TABLE,ShoreReply.CHART,Mars.WAVE,Mars.LAMP,Mars.ASHLAR),
            new Topic(Section.SHORE,"zero",ZeroWorks.MAST,ZeroWorks.DUST,ZeroWorks.CAMERA,ZeroWorks.ORB,ZeroWorks.CAB),
            new Topic(Section.SHORE,"tram",ZeroWorks.CALL,ZeroWorks.LINE,ZeroWorks.EDGE,ZeroWorks.GLOW),
            new Topic(Section.SHORE,"reels",ZeroWorks.REELS[0],ZeroWorks.REELS[1],ZeroWorks.REELS[2],
                    ZeroWorks.PRINTS[0],ZeroWorks.PRINTS[1],ZeroWorks.PRINTS[2],PortKeepsakes.CLOCK,PortKeepsakes.SHIP),
            new Topic(Section.CUT,"cut",GlassCut.CHART,GlassCut.GLASS,GlassCut.FAN,GlassCut.KILN,GlassCut.RIB,GlassCut.COALS),
            new Topic(Section.CUT,"dust",ZeroWorks.MAST,ZeroWorks.DUST,ShoreReply.CHART),
            new Topic(Section.CUT,"dates",WindPalm.DATE,GlassCut.PIPE,DateSquares.MAT,DateSquares.PIECE),
            new Topic(Section.CUT,"burrows",ShellDen.DEN,CanalFarm.GRAIN,MirrorBasin.POD,MirrorBasin.BASIN),
            new Topic(Section.CUT,"sailbacks",MirrorBasin.FRUIT,CanalFarm.FIG,GlassCut.YARD_GATE,Items.CHEST,Items.SHEARS),
            new Topic(Section.CUT,"soundings",RedArchive.VALVE,RedArchive.BED,RedArchive.VOICE,RedArchive.SHELL,ShoreReply.TABLE),
            new Topic(Section.CUT,"glassworks",MarketPrize.PUMP,MarketPrize.STONE,MarketPrize.COAT,MarketPrize.SKIRT,MarketPrize.PROP,MarketPrize.SHIP),
            new Topic(Section.CUT,"freight",FreightCart.KIT,MirrorBasin.FRUIT),
            new Topic(Section.TEMPLES,"cistern",RiverWork.PAN,RiverWork.SALT,TempleCraft.BRINE),
            new Topic(Section.TEMPLES,"towers",RiverWork.BALE,RiverWork.ROLL,RiverWork.AWNING),
            new Topic(Section.TEMPLES,"orbits",RiverWork.HORN,TempleCraft.SKY,TempleCraft.CHART),
            new Topic(Section.TEMPLES,"gallery",TempleCraft.FACE,TempleCraft.BIER,TempleCraft.HOUR),
            new Topic(Section.TEMPLES,"echoes",TempleCraft.SOURCE,TempleCraft.MIRROR,TempleCraft.CUP),
            new Topic(Section.TEMPLES,"orreries",TempleOrrery.GIFTS[0],TempleOrrery.GIFTS[1],TempleOrrery.GIFTS[2]),
            new Topic(Section.TEMPLES,"temple_building",BridgeSail.CLOTH,TempleCraft.HEM,TempleCraft.BRINE,TempleCraft.PLINTH),
            new Topic(Section.BELT,"belt",KIT,DriftBelt.CHART,DriftBelt.BEACON),
            new Topic(Section.BELT,"grip_hares",DriftBelt.ROOT,DriftBelt.DOWN,DriftCrew.NEST,DriftBelt.LADDER),
            new Topic(Section.BELT,"drift_farms",DriftBelt.GARDEN,DriftBelt.ROOT,DriftBelt.PLATE,DriftBelt.PIE),
            new Topic(Section.BELT,"mica_beds",MineralBeds.BED,MineralBeds.FAN,MineralBeds.GRIDDLE),
            new Topic(Section.BELT,"drift_salvage",DriftBelt.LOCKER,DriftBelt.TALLY,DriftBelt.BRINE,DriftBelt.DECK),
            new Topic(Section.BELT,"ice_tender",HarborFittings.PLATE,HarborFittings.HAULER_ROLL,HarborFittings.HAULER),
            new Topic(Section.BELT,"shipwright",HarborFittings.CUTTER_ROLL,HarborFittings.CUTTER,HarborFittings.WINCH),
            new Topic(Section.VENUS,"orchid_flotilla",OrchidFlotilla.SILK,OrchidFlotilla.WICKER,OrchidFlotilla.TIMBER),
            new Topic(Section.VENUS,"perfume_orchids",OrchidFlotilla.BED,OrchidFlotilla.POLLEN,OrchidFlotilla.NECTAR),
            new Topic(Section.VENUS,"orchid_market",OrchidFlotilla.PANE,OrchidFlotilla.GLASS,OrchidFlotilla.LAMP),
            new Topic(Section.VENUS,"buoyant_flock",OrchidFlotilla.FLEECE,OrchidFlotilla.CUSHION,Items.SHEARS),
            new Topic(Section.VENUS,"trade_winds",OrchidFlotilla.WICKER,OrchidFlotilla.FLEECE,OrchidFlotilla.POLLEN)
        );
    }

    /** Extra handles for objects that share a page or don't fit the example strip. */
    public static Map<Item,String> lookup(List<Topic> pages){
        var result=new IdentityHashMap<Item,String>();
        for(var page:pages)for(var item:page.examples())result.putIfAbsent(item.asItem(),page.key());
        for(var item:new ItemLike[]{StationFittings.DECK,StationFittings.BAND,StationFittings.CAUTION,StationFittings.ENAMEL})
            result.put(item.asItem(),"gauge");
        for(var item:LunarArchive.MURALS)result.put(item.asItem(),"archive");
        for(var k:Kind.values()){
            result.put(crest(k).asItem(),"districts");
            result.put(GuildDecor.awning(k).asItem(),"guild");
        }
        for(var item:new ItemLike[]{GuildDecor.CHALK,GuildDecor.SLATE,COUNTER})result.put(item.asItem(),"guild");
        for(var wheel:CheeseFair.WHEELS)result.put(MoonDairy.wedge(wheel).asItem(),"supper");
        for(var tree:LunarTimber.values())
            for(var item:new ItemLike[]{tree.log,tree.planks,tree.leaves,tree.flower})
                result.put(item.asItem(),"groves");
        for(var tile:TideArchive.MURAL)result.put(tile.asItem(),"shore");
        for(var item:new ItemLike[]{Mars.BRICK,Mars.PAVER,Mars.STEP,Mars.HALF,Mars.FLUTE,Mars.LOTUS})
            result.put(item.asItem(),"mars");
        for(var item:new ItemLike[]{QuayWare.RED,QuayWare.MAT})
            result.put(item.asItem(),"sluices");
        for(var item:new ItemLike[]{QuayWare.FRUIT,QuayWare.MEAL,QuayWare.BLIND})
            result.put(item.asItem(),"beds");
        for(var item:new ItemLike[]{ZeroWorks.SHELL,ZeroWorks.RIB,ZeroWorks.DECK,ZeroWorks.BOX,ZeroWorks.PAD,
                ZeroWorks.SKY,ZeroWorks.FOIL,ZeroWorks.WAINSCOT,ZeroWorks.STRUT,ZeroWorks.DISH,ZeroWorks.PILLOW,
                ZeroWorks.BERTH,ZeroWorks.CASE,ZeroWorks.STRIP,ZeroWorks.SPOT,ZeroWorks.DISC,ZeroWorks.LADDER})
            result.put(item.asItem(),"zero");
        for(var item:new ItemLike[]{ZeroWorks.HULL,ZeroWorks.RING,ZeroWorks.GLASS})result.put(item.asItem(),"tram");
        result.put(SunsetGlass.EYE.asItem(),"mirror_mars");
        for(var camera:FieldPlates.CAMERAS)result.put(camera.asItem(),"field_book");
        for(var print:FieldPlates.PRINTS)result.put(print.asItem(),"field_book");
        for(var piece:new ItemLike[]{RiverWork.BOW,RiverWork.DECK,RiverWork.FLAG})result.put(piece.asItem(),"temple_building");
        result.put(Milkglass.CALF_TILE.asItem(),"cloud");
        result.put(CARD,"berth");
        result.put(Milkglass.CLOVER,"herd");
        result.put(LunarChoir.LIGHT.asItem(),"aging");
        return result;
    }
}
