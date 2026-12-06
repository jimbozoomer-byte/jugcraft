package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.guide.magic.MagicRecipes.Card;
import java.util.*;
import net.minecraft.world.item.Item;

/** One run. A label describes the role even for tools that survive the operation. This is
 * deliberately an item tally, since installed fittings and stack components are station checks. */
record MagicSupplies(List<Row> rows) {
    record Row(String name,int want,int held){
        int missing(){return want-held;}
    }
    static MagicSupplies count(Card card,Map<Item,Long> inventory){
        var keys=new ArrayList<Integer>();
        var acceptable=new ArrayList<List<Item>>();
        for(var need:card.needs()){
            keys.add(keys.size());
            acceptable.add(need.options().stream().map(MagicRecipeScreen::item).toList());
        }
        var counts=WorkshopPlan.allocate(keys,new HashMap<>(inventory),acceptable::get,i->card.needs().get(i).count());
        var rows=new ArrayList<Row>();
        for(int i:keys){
            var need=card.needs().get(i);
            String choices=String.join(" or ",acceptable.get(i).stream().map(WorkshopPlan::name).toList());
            rows.add(new Row(need.role()+"  "+choices+(need.more()?" or another accepted item":""),need.count(),counts.get(i).intValue()));
        }
        return new MagicSupplies(List.copyOf(rows));
    }
    int missing(){return rows.stream().mapToInt(Row::missing).sum();}
    String copy(String title,String station,Card card){
        var lines=new StringJoiner("\n");
        lines.add(card.count()+" × "+title+" at "+station);
        if(!card.cost().isBlank())lines.add(card.cost());
        lines.add(card.method()).add("").add("Still to find for one run");
        for(var row:rows)if(row.missing()>0)lines.add(row.missing()+" × "+row.name());
        if(missing()==0)lines.add("All listed item types are in the pack.");
        lines.add("Check installed fittings, special item properties and station requirements separately.");
        return lines.toString();
    }
}
