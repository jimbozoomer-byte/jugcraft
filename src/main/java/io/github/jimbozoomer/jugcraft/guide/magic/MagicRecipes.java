package io.github.jimbozoomer.jugcraft.guide.magic;

import com.google.gson.*;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.arcane.ArcaneRituals;
import io.github.jimbozoomer.jugcraft.botany.JugtaniaRecipes;
import io.github.jimbozoomer.jugcraft.botany.BotanicalBrewing;
import io.github.jimbozoomer.jugcraft.nouveau.JugNouveau;
import io.github.jimbozoomer.jugcraft.nouveau.NouveauRecipes;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Read-only index of public, loaded station work. Never evaluates a match on a player's inventory,
 * learns a glyph, marks a discovery, or sends the underlying JSON or stack components to the client. */
public final class MagicRecipes {
    private MagicRecipes(){}
    public enum School { NOUVEAU, GARDEN, FORGE }
    public record Need(String role,int count,List<Identifier> options,boolean more){}
    public record Card(School school,String id,Identifier station,Identifier output,int count,String label,
                       String cost,String method,String layout,List<Need> needs,boolean exactTier){
        Card(School school,String id,Identifier station,Identifier output,int count,String label,String cost,
             String method,String layout,List<Need> needs){
            this(school,id,station,output,count,label,cost,method,layout,needs,false);
        }
    }
    public record Index(List<Card> cards,int skipped){}
    static final int OPTIONS=128, PARTS=40;
    private final List<Card> cards=new ArrayList<>();
    private int skipped;

    private static Identifier item(String key){
        var id=key.contains(":")?Identifier.parse(key):Jugcraft.id(key);
        var item=BuiltInRegistries.ITEM.getValue(id);
        if(item==null || item==Items.AIR)throw new IllegalArgumentException("Unavailable item "+id);
        return id;
    }
    private static Identifier id(ItemStack s){
        if(s.isEmpty())throw new IllegalArgumentException("No display output");
        return BuiltInRegistries.ITEM.getKey(s.getItem());
    }
    private static String pretty(String name){
        String path=name.substring(Math.max(name.lastIndexOf(':'),name.lastIndexOf('/'))+1).replace('_',' ').strip();
        return path.isEmpty()?"":Character.toUpperCase(path.charAt(0))+path.substring(1);
    }
    private static String n(int value){return String.format(Locale.ROOT,"%,d",value);}
    private static void options(JsonElement raw,Set<Identifier> out,int depth){
        if(depth>10)throw new IllegalArgumentException("Nested options");
        if(out.size()>OPTIONS)return;
        if(raw.isJsonArray()){
            for(var v:raw.getAsJsonArray())options(v,out,depth+1);
            return;
        }
        String ref;
        if(raw.isJsonObject()){
            var o=raw.getAsJsonObject();
            ref=o.has("item")?o.get("item").getAsString():"#"+o.get("tag").getAsString();
        } else ref=raw.getAsString();
        if(ref.startsWith("#")){
            var tag=TagKey.create(Registries.ITEM,Identifier.parse(ref.substring(1)));
            BuiltInRegistries.ITEM.get(tag).ifPresent(set->set.stream().limit(OPTIONS+1L)
                    .map(h->BuiltInRegistries.ITEM.getKey(h.value())).forEach(out::add));
        }else{
            var key=Identifier.parse(ref);
            if(BuiltInRegistries.ITEM.getValue(key)!=Items.AIR && BuiltInRegistries.ITEM.containsKey(key))out.add(key);
        }
    }

    private static final class Inputs {
        final List<Need> rows=new ArrayList<>();
        void fixed(String role,String key){add(role,new JsonPrimitive(item(key).toString()));}
        void add(String role,JsonElement raw){
            var ids=new LinkedHashSet<Identifier>();
            options(raw,ids,0);
            if(ids.isEmpty())throw new IllegalArgumentException("No matching items for "+raw);
            var choices=ids.stream().limit(OPTIONS).toList();
            boolean more=ids.size()>OPTIONS;
            for(int i=0;i<rows.size();i++){
                var a=rows.get(i);
                if(!more && !a.more && a.role.equals(role) && a.options.equals(choices)){
                    rows.set(i,new Need(role,a.count+1,choices,false));
                    return;
                }
            }
            if(rows.size()>=PARTS)throw new IllegalArgumentException("Too many inputs");
            rows.add(new Need(role,1,choices,more));
        }
        void enhancers(JsonElement e){
            if(e==null)return;
            if(e.isJsonArray())for(var a:e.getAsJsonArray())enhancers(a);
            else fixed("Enhancer",e.getAsString());
        }
    }

    private void include(String id,Supplier<Card> source){
        try{Card c=source.get();if(c!=null)cards.add(c);}
        catch(RuntimeException e){
            if(skipped++<4)Jugcraft.LOGGER.warn("Magic guide omitted {} ({})",id,e.getMessage());
        }
    }

    public static Index collect(MinecraftServer s){
        var out=new MagicRecipes();
        if(JugNouveau.enabled())for(var r:NouveauRecipes.all()){
            if(Set.of("imbuement","enchanting_apparatus","glyph","caster_tome","book_upgrade","enchantment","dye").contains(r.operation()))
                out.include(r.id(),()->nouveau(s,r));
        }
        for(String op:List.of("petal_apothecary","mana_infusion","runic_altar","terra_plate","elven_trade"))
            for(var r:JugtaniaRecipes.of(op))out.include(r.id(),()->garden(r));
        for(String op:List.of("pure_daisy","state_copying_pure_daisy"))
            for(var r:JugtaniaRecipes.of(op))out.include(r.id(),()->daisy(r));
        for(var r:JugtaniaRecipes.of("brew")){
            for(String vessel:List.of("vial","flask","incense_stick","blood_pendant"))
                out.include(r.id(),()->brew(r,vessel));
        }
        for(var r:ArcaneRituals.all())out.include(r.id(),()->forge(s,r));
        return new Index(List.copyOf(out.cards),out.skipped);
    }

    private static Card nouveau(MinecraftServer server,NouveauRecipes.Working r){
        var in=new Inputs();
        var d=r.data();
        var cost=new StringJoiner("   ·   ");
        if(r.ley()>0)cost.add(n(r.ley())+" Ley Charge"+(r.operation().equals("imbuement")?" for faster work":""));
        if(r.experience()>0)cost.add(n(r.experience())+" XP points");
        String label="",station,method;
        int first=0;
        ItemStack result;
        if(r.operation().equals("enchantment")){
            var key=Identifier.parse(d.get("enchantment").getAsString());
            int level=d.get("level").getAsInt();
            var enchant=server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(
                    net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,key));
            // The apparatus refuses levels outside this server’s enchantment range.
            if(level<1 || level>enchant.value().getMaxLevel())return null;
            label=pretty(key.toString())+" "+level;
            result=new ItemStack(Items.ENCHANTED_BOOK);
        }else result=NouveauRecipes.preview(r,server.registryAccess());
        switch(r.operation()){
            case "imbuement" -> {
                station="imbuement_chamber";
                method="Load the input. Supply any catalysts in the chamber or on nearby level pedestals. They stay in place. Without enough charge the chamber works at one tenth speed.";
                if(d.has("pedestalItems"))for(var v:d.getAsJsonArray("pedestalItems"))in.add("Keep",v);
            }
            case "enchanting_apparatus","enchantment" -> {
                station="enchanting_apparatus";
                in.fixed("Below","nouveau_arcane_core");
                if(r.operation().equals("enchantment")){
                    int level=d.get("level").getAsInt();
                    in.fixed("Example base",level==1?"minecraft:book":"minecraft:enchanted_book");
                    method="Put one book or compatible item in slot one. The book is the example result. Check existing enchantments for conflicts. "+
                            (level>1?"Start at level "+(level-1)+". ":"")+"Load offerings or use nearby pedestals.";
                }else{
                    method="Put the reagent in slot one. Add the remaining items inside or on pedestals within three blocks on the same level.";
                    if(d.has("reagent")){in.add("Slot one",d.get("reagent"));first=1;}
                }
            }
            case "caster_tome" -> {
                station="scribes_table";
                label="Tome · "+pretty(r.label());
                method="Choose this named tome at the table before adding supplies. The same materials serve several spells.";
            }
            case "glyph" -> {
                station="scribes_table";
                method="Choose the glyph at the table. Supply the ingredients and keep enough experience points until it finishes. Take the result.";
            }
            case "dye" -> {
                station="alteration_table";
                label="Dye · "+pretty(id(result).getPath().replaceFirst("^nouveau_",""));
                method="Select the colour recipe. Use one piece of equipment and your chosen dye. Take the recoloured item.";
            }
            case "book_upgrade" -> {
                station="alteration_table";
                method="Select the upgrade. Supply the book and the other ingredients at the table or its nearby pedestals.";
            }
            default -> throw new IllegalArgumentException(r.operation());
        }
        if(!r.accepts(station))throw new IllegalArgumentException("Wrong station");
        for(int i=first;i<r.ingredients().size();i++)in.add("Supply",r.ingredients().get(i));
        return new Card(School.NOUVEAU,r.id(),item("nouveau_"+station),id(result),result.getCount(),label,
                cost.toString(),method,"",List.copyOf(in.rows));
    }

    private static Card daisy(JugtaniaRecipes.Recipe r){
        var in=new Inputs();
        // This is a block tag, which need not have a matching item tag.
        var choices=new JsonArray();
        boolean water=false;
        for(var block:BuiltInRegistries.BLOCK){
            if(!r.blockInput(block.defaultBlockState()))continue;
            var ingredient=block.asItem();
            if(block==net.minecraft.world.level.block.Blocks.WATER){water=true;ingredient=Items.WATER_BUCKET;}
            if(ingredient!=Items.AIR)choices.add(BuiltInRegistries.ITEM.getKey(ingredient).toString());
            if(choices.size()>OPTIONS)break;
        }
        in.add("Place",choices);
        var output=JugtaniaRecipes.block(r.data().get("output")).asItem();
        int ticks=Math.ceilDiv(r.daisyTicks(),20)*20;
        return new Card(School.GARDEN,r.id(),item("jugtania_pure_daisy"),id(new ItemStack(output)),1,"",
                n(ticks/20)+" s per block   ·   no mana",
                "Plant the daisy. Place the input beside it at flower height, including diagonals. Keep the block unchanged until it transforms. All eight neighbours can change together."+
                (water?" Pour the water and keep the bucket.":"")+
                (r.type().startsWith("state_copying")?" Matching properties such as log direction carry over.":""),"",List.copyOf(in.rows));
    }

    private static Card brew(JugtaniaRecipes.Recipe r,String vessel){
        String key=r.data().get("brew").getAsString();
        key=key.substring(key.indexOf(':')+1).replaceFirst("^jugtania_","");
        var brew=Objects.requireNonNull(BotanicalBrewing.BREWS.get(key));
        boolean flask=vessel.equals("flask"),equipment=!flask && !vessel.equals("vial");
        if(equipment && !BotanicalBrewing.canInfuseEquipment(key))return null;
        var in=new Inputs();
        in.fixed("Empty","jugtania_"+vessel);
        for(var a:r.ingredients())in.add("Supply",a);
        String output=equipment?vessel:"brew_"+vessel;
        return new Card(School.GARDEN,r.id(),item("jugtania_brewery"),item("jugtania_"+output),1,
                pretty(key)+" · "+pretty(vessel),n(BotanicalBrewing.cost(brew,equipment,flask))+" mana"+
                (equipment?"":flask?"   ·   6 doses":"   ·   4 doses"),
                "Clear the output. Add one empty vessel and exactly these ingredients. Feed the brewery mana to finish.","",List.copyOf(in.rows));
    }

    private static Card garden(JugtaniaRecipes.Recipe r){
        var in=new Inputs();
        var result=r.output();
        String station,method,layout="",cost=r.mana()>0?n(r.mana())+" mana":"";
        for(var v:r.ingredients())in.add("Supply",v);
        switch(r.type()){
            case "mana_infusion" -> {
                station="mana_pool";
                method="Supply mana and drop the input into the pool. Collect the output before adding another load.";
                if(r.data().has("catalyst")){
                    var catalyst=JugtaniaRecipes.block(r.data().get("catalyst"));
                    in.fixed("Below",BuiltInRegistries.ITEM.getKey(catalyst.asItem()).toString());
                    method+=" Put the catalyst directly underneath. It stays there.";
                }
            }
            case "petal_apothecary" -> {
                station="apothecary_default";
                method="Fill an apothecary with water. Add exactly the listed offerings. Use one finishing reagent last and refill for the next batch.";
                in.add("Finish",r.data().get("reagent"));
            }
            case "runic_altar" -> {
                station="runic_altar";
                method="Supply the exact offerings and mana. Use Livingrock last. Input runes stay available for another craft.";
                in.fixed("Finish","jugtania_livingrock");
            }
            case "terra_plate" -> {
                station="terra_plate";layout="plate";
                method="Centre the plate on the checkerboard. Feed mana and just the listed items. Keep the output clear.";
            }
            case "elven_trade" -> {
                station="alfheim_portal";layout="gate";
                method="Build the upright frame. Put two Natura pylons over separate pools within five blocks. Use the wand on the core to open. Offer the inputs at the gate.";
                cost="Per pool · 100,000 mana to open, then 250 per trade";
            }
            default -> throw new IllegalArgumentException(r.type());
        }
        return new Card(School.GARDEN,r.id(),item("jugtania_"+station),id(result),result.getCount(),"",cost,method,layout,List.copyOf(in.rows));
    }

    private static Card forge(MinecraftServer server,ArcaneRituals.Ritual r){
        var in=new Inputs();
        in.add("Centre",r.data().get("main_ingredient"));
        for(var v:r.inputs())in.add("Pedestal",v);
        in.enhancers(r.data().get("enhancers"));
        boolean upgrade=r.upgrade()>0;
        var main=new ItemStack(BuiltInRegistries.ITEM.getValue(in.rows.getFirst().options.getFirst()));
        var result=upgrade?new ItemStack(BuiltInRegistries.ITEM.getValue(item("forbidden_hephaestus_forge_tier_"+r.upgrade()))):
                r.output(server.registryAccess(),main);
        var cost=new StringJoiner("   ·   ");
        cost.add("Tier "+r.tier()+(r.exact()||upgrade?" exactly":" or higher"));
        cost.add(n(r.duration())+" ticks");
        String[] names={"Aureal","souls","blood","XP"};
        for(int i=0;i<4;i++)if(r.essence()[i]>0)cost.add(n(r.essence()[i])+" "+names[i]);
        return new Card(School.FORGE,r.id(),item("forbidden_hephaestus_forge_tier_"+r.tier()),id(result),result.getCount(),
                upgrade?"Upgrade forge to tier "+r.upgrade():"",cost.toString(),
                "One offering per occupied pedestal. Leave the rest empty. Fit any required enhancer. Amounts are base costs before enhancer effects. Start with a blacksmith gavel."+
                (upgrade?" The forge itself changes tier.":""),"forge",List.copyOf(in.rows),r.exact()||upgrade);
    }
}
