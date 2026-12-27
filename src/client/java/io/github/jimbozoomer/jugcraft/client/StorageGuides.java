package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.backpack.OwnerBackpacks;
import io.github.jimbozoomer.jugcraft.storage.StorageCrateTier;

/** Compare actual capacities, with one selectable example for each tier transition. */
final class StorageGuides {
    static void add(GuideAtlas atlas){
        packs(atlas);
        stores(atlas);
    }

    private static void packs(GuideAtlas atlas){
        var g=new PictureGuide(atlas,"life_packs","Survival","Packworks","packworks_backpack");
        g.step("start","packworks_backpack","Pack for a trip",
                "Use to open. Sneak and use on clear ground to place an ordinary pack. Add modules in the Upgrades slots.")
                .at(0,0).grid("Backpack","sls","scs","lll").key('s',"minecraft:string|String")
                .key('l',"minecraft:leather|Leather").key('c',"minecraft:chest|Chest");
        var ranks=g.step("room","packworks_diamond_backpack","Choose a size",
                "A bar segment is a row of nine slots. The number beside each pack shows how many upgrade modules it can hold.","start").at(-72,0);
        String[] names={"Leather","Copper","Iron","Gold","Diamond","Netherite"};
        for(int i=0;i<OwnerBackpacks.TIERS.size();i++){
            ranks.measure("Storage rows  ·  Upgrades beside the name",
                    "packworks_"+OwnerBackpacks.TIERS.get(i)+"|"+names[i]+"  +"+OwnerBackpacks.UPGRADE_SLOTS[i],OwnerBackpacks.CAPACITY[i]);
        }
        String[] metal={"minecraft:copper_ingot","minecraft:iron_ingot","minecraft:gold_ingot","minecraft:diamond"};
        for(int i=0;i<metal.length;i++) {
            String name=names[i+1];
            g.step("tier_"+i,"packworks_"+OwnerBackpacks.TIERS.get(i+1),name+" pack",
                    i==1?"Use four iron ingots around a copper pack. You can also surround a plain leather pack with eight iron ingots.":
                            "Place your "+names[i].toLowerCase(java.util.Locale.ROOT)+" pack in the centre. Fill the other eight spaces with the pictured material.",
                    i==0?"room":"tier_"+(i-1)).at(-140,-87+i*58)
                    .grid(name+" backpack",i==1?".m.":"mmm","mpm",i==1?".m.":"mmm")
                    .key('p',"packworks_"+OwnerBackpacks.TIERS.get(i)+"|"+names[i])
                    .key('m',metal[i]+"|"+name);
        }
        g.step("smith","packworks_netherite_backpack","Smith the final tier",
                "At a smithing table, combine the upgrade template, your diamond pack and one netherite ingot.","tier_3").at(-72,87)
                .flow("minecraft:netherite_upgrade_smithing_template|Template","packworks_diamond_backpack|Base",
                        "minecraft:netherite_ingot|Addition","packworks_netherite_backpack|120 slots");
        g.step("base","packworks_upgrade_base","Prepare an upgrade","Build the blank module, then craft the function you need before putting it in the pack.","start")
                .at(72,0).grid("Upgrade base","sis","ili","sis").key('s',"minecraft:string|String")
                .key('i',"minecraft:iron_ingot|Iron").key('l',"minecraft:leather|Leather");
        g.step("pickup","packworks_pickup_upgrade","Pick up drops","Collect nearby drops automatically. A magnet can reach farther when there is a clear line of sight.","base")
                .at(128,-56).grid("Pickup upgrade",".p.","sbs","rrr").key('p',"minecraft:sticky_piston|Sticky piston")
                .key('b',"packworks_upgrade_base|Base").key('s',"minecraft:string|String").key('r',"minecraft:redstone|Redstone");
        g.step("magnet","packworks_magnet_upgrade","Change pickup reach",
                "The pickup and magnet modules check your filters and building permissions. Leave space in the pack for incoming drops.","pickup")
                .at(197,-56).flow("packworks_pickup_upgrade|Close by","packworks_magnet_upgrade|3 blocks","packworks_advanced_magnet_upgrade|5 blocks");
        g.step("filters","packworks_filter_upgrade","Keep only what you want",
                "Select the module. Click to copy a filter sample and right-click to clear it. Exact item also checks components.","base").at(141,0)
                .flow("minecraft:apple|Sample","packworks_filter_upgrade|Include","minecraft:apple|Allowed")
                .flow("minecraft:apple|Sample","packworks_filter_upgrade|Exclude","minecraft:barrier|Blocked");
        g.step("deposit","packworks_deposit_upgrade","Unload at home",
                "Install Deposit. Sneak and use the pack on a container to send matching contents into it.","base")
                .at(127,60).grid("Deposit upgrade",".p.","ibi","rcr")
                .key('p',"minecraft:piston|Piston").key('i',"minecraft:iron_ingot|Iron").key('b',"packworks_upgrade_base|Base")
                .key('r',"minecraft:redstone|Redstone").key('c',"minecraft:chest|Chest");
        g.step("refill","packworks_refill_upgrade","Choose the direction",
                "Use Deposit or Restock on a container. Deposit wins if both are installed. Refill tops up stacks already in your inventory.","deposit")
                .at(196,60).flow("packworks_backpack|From pack","packworks_deposit_upgrade|Deposit","minecraft:chest|To chest")
                .flow("minecraft:chest|From chest","packworks_restock_upgrade|Restock","packworks_backpack|To pack")
                .flow("packworks_backpack|From pack","packworks_refill_upgrade|Refill","minecraft:torch|Top up").jump("life_crates","start");
    }

    private static void stores(GuideAtlas atlas){
        var g=new PictureGuide(atlas,"life_crates","Survival","Storage crates","bronze_crate");
        g.step("start","bronze_crate","Make the first crate","Add four bronze plates to a chest. Each later tier adds another 54 slots.")
                .at(0,0).grid("Bronze crate",".p.","pcp",".p.").key('p',"bronze_plate|Bronze").key('c',"minecraft:chest|Chest");
        var chart=g.step("room","tungsten_crate","Plan the stockroom",
                "One segment holds as much as a double chest. Use the next upgrade kit on a placed crate to keep its contents.","start").at(70,0);
        var tiers=StorageCrateTier.values();
        String[] names={"Bronze","Steel","Invar","Stainless steel","Aluminum","Titanium","Tungsten"};
        for(int i=0;i<tiers.length;i++) {
            var tier=tiers[i];
            chart.measure("Each section  ·  54 slots",tier.id()+"|"+names[i],tier.slots);
            if(i==0) continue;
            g.step("kit_"+i,tier.kitId(),names[i]+" upgrade",
                    "Apply this kit to a placed "+names[i-1].toLowerCase(java.util.Locale.ROOT)+" crate. Its name and items stay with it.",
                    i==1?"room":"kit_"+(i-1)).at(i*57,-64)
                    .grid(names[i]+" kit",".p.","pnp",".p.").key('n',"minecraft:iron_nugget|Iron nugget").key('p',tier.metal+"_plate|Plate")
                    .flow(tiers[i-1].id()+"|"+names[i-1],tier.kitId()+"|Use kit",tier.id()+"|"+tier.slots+" slots");
        }
        g.step("direct","steel_crate","Skip a tier on a new crate",
                "Surround a fresh chest with eight steel plates for a steel crate. Save four plates by using an empty bronze crate in the cross recipe.","room")
                .at(140,0).grid("Direct steel crate","ppp","pcp","ppp").key('p',"steel_plate|Steel").key('c',"minecraft:chest|Chest");
    }
}
