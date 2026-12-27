package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.MarketStudies;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import static io.github.jimbozoomer.jugcraft.client.FieldTrees.icon;

/** Public introductions. Desk lessons and personal prints only belong to the atlas opened by that interaction. */
final class SupplementTrees {
    private SupplementTrees() {}

    static void add(GuideAtlas atlas) {
        var market = atlas.tree("market_studies","Town life","City commissions",icon("jugcraft:town_commission_board"));
        market.node("board",market.icon,"City Commission Board",
                "Bring plain goods in batches. Unpaid deliveries carry over each hour. Each helper collects their own reward.",
                null,null).place("board",0,0);
        directory(market,"board",0,-56);
        String[] subjects={"bakery","guards","styx","workshop"};
        String[] jobs={"The Bakery","City Watch","Conservatory","Public Workshop"};
        String[] samples={"minecraft:wheat","jugcraft:market_gatehouse","jugcraft:stolas_starflower","jugcraft:copper_wire"};
        String[] hints={"Put aside 32 plain wheat for the bakery.","Find watch members at their posts. Check the board for supplies.",
                "Bring eight plain Stolas Starflowers.","Deliver 16 plain Copper Wire."};
        for(int i=0;i<subjects.length;i++) {
            String id=subjects[i];
            int x=i%2==0?-52:52,y=i<2?-26:26;
            market.node(id,icon(samples[i]),jobs[i],hints[i],null,null,"board").place(id,x,y);
            ItemStack book=MarketStudies.book(id);
            market.node(id+"_book",book,book.getHoverName().getString(),
                    "Place the book on a desk and use it to open this study. Its matching desk models also work.",
                    null,null,id).place(id+"_book",2*x,y);
        }
        // A folio opened in hand has already populated this tree with that book's private actions.
        if(atlas.tree("reverie","Magic","Dream studies",new ItemStack(DreamStudies.FOLIO)).nodes.isEmpty()) {
            dream(atlas,null);
        }
    }

    static void contextual(String id,Consumer<GuideAtlas> setup) {
        EncyclopediaClient.prepareAtlas();
        var atlas=new GuideAtlas(null,id);
        setup.accept(atlas);
        Minecraft.getInstance().gui.setScreen(atlas);
    }

    static void directory(GuideAtlas.Tree tree,String parent,int x,int y) {
        tree.node("neighbors",icon("jugcraft:market_directory"),"Find neighbors",
                "Open the directory, search by trade and pin a workplace.",null,()->{
                    var player=Minecraft.getInstance().player;
                    if(player!=null) player.connection.sendCommand("neighbors");
                },parent).place("neighbors",x,y);
    }

    static void dream(GuideAtlas atlas,ReverieBook book) {
        var t=atlas.tree("reverie","Magic","Dream studies",new ItemStack(DreamStudies.FOLIO));
        t.node("folio",t.icon,"Dream Folio",book==null ?
                "Craft a book, compass and amethyst together. Use the folio in your main hand facing open air to see its own collection." :
                "Select a study to see your prints and clues. Only this copy of the folio is shown.",
                null,null).place("folio",-94,0);
        t.node("canvas",icon("jugcraft:study_canvas"),"Dream Study Canvas",
                "Craft four canvases with three paper, lapis and amethyst. Preview with an empty hand. Use a canvas to keep the result.",
                null,null,"folio").place("canvas",-40,0);
        Block[] tools={DreamWorkshop.stump,DreamWorkshop.prism,DreamWorkshop.loom,ShadowTheatre.stage,TideBasin.basin,DreamDuet.desk};
        String[] hints={
                "During Dream Sight, place a log, moss and leaves in a row behind the stump. Change their order for another singer.",
                "Try the prism under open sky during Resonance. Return at dusk, in snow or during a storm for different scenes.",
                "During Pattern Sight, lay nine wool blocks in a square behind the loom. Hold a feather offhand to rotate the pattern.",
                "During Dream Sight, line up three puppets behind the stage. Match the studs on their feet to positions one, two and three.",
                "Put a water source behind the basin and sand underneath. Visit at low water during Dream Sight. Change the bed to meet other visitors.",
                "During Dream Sight, use the stand empty-handed. Choose Solo echo or invite a friend carrying a folio."
        };
        int[] xs={-40,20,80,80,20,-40},ys={-60,-60,-32,32,60,60};
        for(int i=0;i<tools.length;i++) {
            int page=i;
            var stack=new ItemStack(tools[i]);
            String info=book==null ? "" : book.count(page)+"  ";
            t.node("study_"+page,stack,stack.getHoverName().getString(),info+hints[i],
                    book==null?null:()->book.collected(page),book==null?null:()->book.show(atlas,page),
                    i==5?"folio":"canvas").place("study_"+page,xs[i],ys[i]);
        }
    }
}
