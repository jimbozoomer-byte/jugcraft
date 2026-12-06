package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.blueprint.Blueprint;
import io.github.jimbozoomer.jugcraft.blueprint.BlueprintItem;
import io.github.jimbozoomer.jugcraft.finance.MerchantYard;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.PersonalWorkshops;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MerchantYardGameTests {
    @GameTest public void everyRotationFitsOneClaim(GameTestHelper h) {
        int count=0;
        for(String key:Blueprint.BUILT_IN) {
            if(!key.startsWith("yard_")) continue;
            var plan=Blueprint.get(key,false);
            h.assertTrue(plan!=null && plan.size()>400,key+" loads");
            for(int x:new int[]{-17,0,31}) for(int z:new int[]{-16,15}) for(var face:Direction.Plane.HORIZONTAL) {
                var stake=MerchantYard.stake(new BlockPos(x,70,z),face);
                for(int i=0;i<plan.size();i++) {
                    var p=stake.offset(plan.offset(i,BlueprintItem.rotationFor(face)));
                    if((p.getX()>>4)!=(x>>4) || (p.getZ()>>4)!=(z>>4) || p.equals(stake))
                        throw new AssertionError(key+" crosses its boundary facing "+face);
                }
            }
            count++;
        }
        h.assertTrue(count==5,"All four shops and the pavilion");
        h.succeed();
    }

    @GameTest public void onlyAdvertisedTermsLeaveTheShop(GameTestHelper h) {
        var owner=JimtafactsComputerGameTests.player(h);
        var buyer=JimtafactsComputerGameTests.player(h);
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,PersonalWorkshops.BLOCKS.get("barter_station"));
        var shop=h.getBlockEntity(pos,PersonalWorkshops.Node.class);
        shop.owner=owner.getUUID();
        shop.price=new ItemStack(Items.EMERALD,2);
        shop.offer=new ItemStack(Items.DIAMOND);
        h.assertTrue(shop.quote(buyer)==null,"Unpublished terms are private");
        shop.published=true;
        h.assertTrue(shop.quote(buyer).status().equals("Sold out"),"Empty shelves");
        shop.setItem(0,new ItemStack(Items.DIAMOND,3));
        for(int i=9;i<18;i++)shop.setItem(i,new ItemStack(Items.DIRT,64));
        h.assertTrue(shop.quote(buyer).status().equals("Till full"),"No payment space");
        shop.setItem(9,ItemStack.EMPTY);
        var line=MerchantYard.snapshot(buyer).offers().stream().filter(o->o.pos().equals(shop.getBlockPos())).findFirst().orElseThrow();
        h.assertTrue(line.status().equals("Open") && line.price().startsWith("2 ") && line.goods().startsWith("1 "),"Bounded public quote");
        h.assertTrue(shop.getItem(0).getCount()==3 && shop.getItem(9).isEmpty() && shop.trades==0,"Browsing cannot trade");
        h.setBlock(pos.east(),net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
        h.assertTrue(shop.quote(buyer).status().equals("Paused"),"Powered stalls pause");
        shop.published=false;
        h.assertTrue(MerchantYard.snapshot(buyer).offers().stream().noneMatch(o->o.pos().equals(shop.getBlockPos())),"Unpublishing hides terms");
        h.succeed();
    }

    @GameTest public void chargingAndPrivateSafes(GameTestHelper h) {
        var owner=JimtafactsComputerGameTests.player(h);
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,PersonalWorkshops.BLOCKS.get("energy_vendor"));
        var shop=h.getBlockEntity(pos,PersonalWorkshops.Node.class);
        shop.owner=owner.getUUID();
        shop.price=new ItemStack(Items.EMERALD);
        shop.published=true;
        h.assertTrue(shop.quote(owner).status().equals("Sold out"),"Empty charger");
        shop.energy.setAmount(1000);
        h.assertTrue(shop.quote(owner).status().equals("Open") && shop.energy.getAmount()==1000,"No energy consumed");
        h.setBlock(pos.east(),PersonalWorkshops.BLOCKS.get("personal_safe"));
        var safe=h.getBlockEntity(pos.east(),PersonalWorkshops.Node.class);
        safe.owner=owner.getUUID();
        safe.published=true;
        safe.price=shop.price;
        safe.offer=shop.price;
        h.assertTrue(safe.quote(owner)==null,"Even malformed private safes stay private");
        h.succeed();
    }
}
