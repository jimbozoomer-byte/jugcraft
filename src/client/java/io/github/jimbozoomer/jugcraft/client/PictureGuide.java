package io.github.jimbozoomer.jugcraft.client;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** One picture lesson per stop. Keep the actual items available for lookup, narration and held-item search. */
final class PictureGuide {
    final GuideAtlas atlas;
    final GuideAtlas.Tree tree;
    private final Map<String,ItemStack> icons=new HashMap<>();

    PictureGuide(GuideAtlas atlas,String id,String group,String name,String icon) {
        this.atlas=atlas;
        tree=atlas.tree(id,group,name,icon(icon));
    }

    PictureGuide(GuideAtlas atlas,String id,String group,String name,ItemStack icon) {
        this.atlas=atlas;
        icons.put(BuiltInRegistries.ITEM.getKey(icon.getItem()).toString(),icon);
        tree=atlas.tree(id,group,name,icon);
    }

    private ItemStack icon(String id) { return icons.computeIfAbsent(id, FieldTrees::icon); }

    record Glyph(String id, ItemStack stack, String label) {
        boolean resolved() {
            var key=Identifier.tryParse(id.contains(":") ? id : "jugcraft:"+id);
            return key!=null && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(key);
        }
    }

    private Glyph glyph(String text) {
        int split=text.indexOf('|');
        String id=(split<0 ? text : text.substring(0,split)).trim();
        ItemStack stack=icon(id);
        String label=split<0 ? stack.getHoverName().getString() : text.substring(split+1);
        return new Glyph(id,stack,label);
    }

    Step step(String id,String item,String title,String hint,String... parents) {
        Step s=new Step(id,glyph(item));
        tree.node(id,s.symbol.stack(),title,hint,null,s,parents);
        return s;
    }

    record Seam(String node,Glyph ore,ItemSources.Band band) {}
    final class Step implements Runnable {
        final String id;
        final Glyph symbol;
        final List<List<Glyph>> rows=new ArrayList<>();
        final Map<Character,Glyph> keys=new LinkedHashMap<>();
        final List<String[]> layers=new ArrayList<>();
        String caption="", destination="", target="";
        boolean showStock, crafting, fixed, cutaway;
        Step plan(String title,String... plan) {
            fixed=true;
            return scene(title,plan);
        }
        final List<Seam> seams=new ArrayList<>();
        final List<Glyph> samples=new ArrayList<>();
        int phase=-1;
        final List<Integer> capacities=new ArrayList<>();
        Step measure(String title,String text,int slots) {
            caption=title;
            samples.add(glyph(text));
            capacities.add(slots);
            return this;
        }
        // Each workshop demonstration is one unupgraded ten-second Infuser job.
        final List<Glyph> batch=new ArrayList<>();
        Step infuse(String feed,String input,String output) {
            for(String part:List.of(feed,input,"minecraft:coal|1 coal","heat_generator|Heat Generator",
                    "metallurgic_infuser|Infuser",output))batch.add(glyph(part));
            return this;
        }
        BoardPractice.Demo demo;
        Step practice(BoardPractice.Demo which) { demo=which;return this; }
        Step seam(String node,ItemSources.Note note) {
            seams.add(new Seam(node,glyph(note.icon()+"|"+note.title()),note.depth()));
            return this;
        }
        Step display(String title,List<String> ids) {
            caption=title;
            for(String id:ids) samples.add(glyph(id));
            return this;
        }
        Step calendar(int phase,List<String> ids) {
            this.phase=phase;
            return display("Eight nights",ids);
        }
        Step grid(String title,String... plan) {
            crafting=true;
            return scene(title,plan);
        }

        Step(String id,Glyph symbol) { this.id=id; this.symbol=symbol; }
        Step at(int x,int y) { tree.place(id,x,y); return this; }
        Step flow(String... items) {
            rows.add(Arrays.stream(items).map(PictureGuide.this::glyph).toList());
            return this;
        }
        Step scene(String title,String... plan) {
            caption=title;
            return tier(plan);
        }
        Step key(char tile,String text) { keys.put(tile,glyph(text)); return this; }
        Step tier(String... plan) { layers.add(plan); return this; }
        Step jump(String treeId,String nodeId) { destination=treeId; target=nodeId; return this; }
        Step stock() { showStock=true; return this; }
        int columns() { return layers.getFirst()[0].length(); }
        int depth() { return layers.getFirst().length; }
        GuideAtlas.Node node() { return tree.nodes.get(id); }
        GuideAtlas.Tree chapter() { return tree; }
        GuideAtlas atlas() { return atlas; }
        int amount(char key) {
            int count=0;
            for(String[] floor:layers) for(String row:floor)
                for(int i=0;i<row.length();i++) if(row.charAt(i)==key) count++;
            return count;
        }
        boolean contains(Item item) {
            if(symbol.stack().is(item)) return true;
            for(var g:batch) if(g.stack().is(item))return true;
            for(var s:seams) if(s.ore.stack().is(item)) return true;
            for(var s:samples) if(s.stack().is(item)) return true;
            for(var row:rows) for(var icon:row) if(icon.stack().is(item)) return true;
            for(var icon:keys.values()) if(icon.stack().is(item)) return true;
            return false;
        }
        @Override public void run() {
            Minecraft.getInstance().gui.setScreen(new PictureLesson(this));
        }
    }
}
