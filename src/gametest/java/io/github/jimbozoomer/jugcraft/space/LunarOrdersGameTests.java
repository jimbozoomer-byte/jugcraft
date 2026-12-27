package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import static io.github.jimbozoomer.jugcraft.space.MarketOrders.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.LunarGateGameTests.stand;

public final class LunarOrdersGameTests {
    static MerchantMenu visit(ServerPlayer p,BlockPos at){
        stand(p,p.level(),at.south(2));
        open(p,at);
        return (MerchantMenu)p.containerMenu;
    }
    static void pay(ServerPlayer p,MerchantMenu menu,int i){
        var offer=menu.getOffers().get(i);
        p.getInventory().add(offer.getCostA().copy());
        p.getInventory().add(offer.getCostB().copy());
        menu.setSelectionHint(i);
        menu.tryMoveItems(i);
        menu.quickMoveStack(p,2);
    }
    @GameTest
    public void personalOrdersPayOnceAndInvalidateOnRemoval(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var site=LunarGameTests.find(w,Kind.MILK);
        var c=site.center();var at=c.offset(2,4,-22);
        w.getChunkAt(at);
        var saved=w.getBlockState(at);
        h.assertTrue(saved.is(CART),"The hall has a cart");
        var a=TestPlayers.survivor(h);var b=TestPlayers.survivor(h);
        var today=CheeseFair.day(w);
        h.assertTrue(!Arrays.equals(orders(today,c),orders(today+1,c)),"Dawn changes orders");
        for(var p:List.of(a,b)){
            stand(p,w,at.south(2));p.getInventory().clearContent();
        }
        for(int i=0;i<3;i++){
            var menu=visit(a,at);var order=orders(today,c)[i];
            h.assertTrue(!menu.getOffers().get(i).isOutOfStock(),"Fresh order");
            pay(a,menu,i);a.closeContainer();
            h.assertTrue(a.getInventory().countItem(order.prize().asItem())==1,"Exactly one prize "+i);
            h.assertTrue(a.getInventory().countItem(order.first().asItem())==0 &&
                a.getInventory().countItem(order.extra().asItem())==0,"Consumes both ingredients");
        }
        var repeat=visit(a,at);
        h.assertTrue(repeat.getOffers().stream().allMatch(o->o.isOutOfStock()),"No second order after reopening");
        var other=visit(b,at);
        h.assertTrue(other.getOffers().stream().noneMatch(o->o.isOutOfStock()),"Second player's own list");
        try{
            w.removeBlock(at,false);
            h.assertTrue(!other.stillValid(b) && !repeat.stillValid(a),"Moved cart closes trade");
        }finally{
            w.setBlockAndUpdate(at,saved);
            a.closeContainer();b.closeContainer();
        }
        for(int i=0;i<4;i++){
            var state=saved.setValue(CheeseFair.DISPLAY,i+1);
            var drops=Block.getDrops(state,w,at,null);
            int n=i;
            h.assertTrue(drops.size()==2 && drops.stream().anyMatch(s->s.is(CheeseFair.WHEELS[n].asItem()) && s.getCount()==1),
                "Moving a loaded cart returns one wheel");
        }
        h.succeed();
    }
}
