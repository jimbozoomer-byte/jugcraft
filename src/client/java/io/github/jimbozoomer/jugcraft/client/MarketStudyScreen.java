package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.MarketStudies;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import static io.github.jimbozoomer.jugcraft.client.FieldTrees.icon;

/** A placeable book or desk model reveals one study through the server's Read packet. */
public final class MarketStudyScreen {
    private MarketStudyScreen() {}
    private record Page(String title,String text,String icons) {}
    private static final Map<String,List<Page>> LESSONS=Map.of(
        "bakery",List.of(
            new Page("Sow a small plot","Use a hoe on dirt or grass. One water block in the center waters a flat nine by nine plot. Leave enough light and plant wheat seeds.","minecraft:iron_hoe minecraft:water_bucket minecraft:wheat_seeds"),
            new Page("Set some aside","Harvest golden wheat and replant the seeds. Keep 32 plain wheat for the bakery. Three extra wheat in a row make a loaf for the road.","minecraft:wheat minecraft:bread jugcraft:market_flour_scale"),
            new Page("Bring a basket","Find the City Commission Board by the market. Pick The Bakery and deliver what you carry. You can make several trips during the same order.","jugcraft:town_commission_board minecraft:wheat"),
            new Page("Collect the fee","Collect at the board once the order is full. Make space for the book. Party totals credit helpers, but each person earns their own pay.","jugcraft:market_baker_book jugcraft:market_windmill")),
        "guards",List.of(
            new Page("Find a neighbor","Open Find neighbors or type /neighbors. Search a name or job. Work shows hours and a tip. Friends links to someone else in the market.","jugcraft:market_directory jugcraft:market_gatehouse"),
            new Page("Pin a public post","Choose Pin work post. Follow the turn hint and distance in the Overworld. The marker stays at the workplace even when the resident goes home.","jugcraft:market_compass minecraft:compass"),
            new Page("After closing","Try an inn for essentials if a shop is closed. Check the hours before returning. Open the directory again to clear a pin or choose another destination.","jugcraft:market_beacon minecraft:lantern"),
            new Page("Read the town news","News shows recent deliveries to the public board. Choose City Watch there for its supply order. Finish and collect before the cycle changes.","jugcraft:town_commission_board jugcraft:market_watch_book")),
        "styx",List.of(
            new Page("Find the gardener","Crouch and speak to Styx with an empty main hand for field lessons. Keep eight spaces free for his one-time gift in ordinary conversation.","jugcraft:stolas_starflower jugcraft:market_garden_book"),
            new Page("Read the light","Place a Garden Light Reader beside a planted flower, facing away from the stem. Use it empty-handed to check growth and the actual light at the plant.","jugcraft:vesper_reader jugcraft:stolas_starflower"),
            new Page("Watch the moon","Check the Moon Phase Teaching Model for a forecast. Make observations at an Orrery Observatory with open sky above it.","jugcraft:vesper_lunar jugcraft:observatory"),
            new Page("Save a cutting","Grow spares before making lamps or mosaics. The conservatory commission takes eight plain Stolas Starflowers. Collect your journal at the board.","jugcraft:market_press jugcraft:town_commission_board")),
        "workshop",List.of(
            new Page("Build a short line","Point a Hand Crank into an Iron Shaft. Continue in a straight line to a Dynamo and then a Ley Pylon. Use the full machines shown here.","jugcraft:hand_crank jugcraft:iron_shaft jugcraft:dynamo jugcraft:ley_pylon"),
            new Page("Read the output","Place a Ley Charge Meter beside the pylon, facing away from it. Turn the crank once. Wait five seconds and read the meter.","jugcraft:works_meter jugcraft:ley_pylon"),
            new Page("Check the load","On an empty isolated line expect one Ley Charge and 200 JE toward the next one. If the reading differs, look for other consumers on the line.","jugcraft:hand_crank jugcraft:works_meter"),
            new Page("Supply the workshop","Bring 16 plain Copper Wire to the Public Workshop order on the city board. Collect the manual and two Jugs. Desk models open these notes and use no power.","jugcraft:copper_wire jugcraft:market_power_book")));

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(MarketStudies.Read.TYPE,(msg,ctx)->{
            if (ctx.client().player!=null && LESSONS.containsKey(msg.subject()))
                SupplementTrees.contextual("desk_study",atlas->add(atlas,msg.subject()));
        });
    }

    private static void add(GuideAtlas atlas,String subject) {
        var book=MarketStudies.book(subject);
        var title=book.getHoverName().getString();
        var tree=atlas.tree("desk_study","Town life",title,book);
        tree.node("study",book,title,"Follow the four steps. Select an item to keep its instructions visible.",null,null)
                .place("study",-124,0);
        SupplementTrees.directory(tree,"study",-124,52);
        var pages=LESSONS.get(subject);
        for(int i=0;i<pages.size();i++) {
            Page page=pages.get(i);
            String id="step_"+i;
            String[] items=page.icons.split(" ");
            int x=-65+i*55;
            tree.node(id,icon(items[0]),(i+1)+". "+page.title,page.text,
                    null,null,i==0?"study":"step_"+(i-1)).place(id,x,0);
            for(int j=1;j<items.length;j++) {
                var stack=icon(items[j]);
                tree.node(id+"_"+j,stack,stack.getHoverName().getString(),page.text,null,null,id)
                        .place(id+"_"+j,x,j==3?-93:j==2?48:-48);
            }
        }
    }
}
