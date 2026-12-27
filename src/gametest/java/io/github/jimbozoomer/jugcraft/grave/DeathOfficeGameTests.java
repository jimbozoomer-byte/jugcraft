package io.github.jimbozoomer.jugcraft.grave;

import io.github.jimbozoomer.jugcraft.town.Jugs;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class DeathOfficeGameTests {
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.snapTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,2,2))));
        return p;
    }

    private static GraveStore.Grave bury(ServerPlayer p, BlockPos pos, ItemStack... items) {
        var level=p.level();
        var grave=new GraveStore.Grave(UUID.randomUUID(),p.getUUID(),GlobalPos.of(level.dimension(),pos),List.of(items),true);
        level.setBlockAndUpdate(pos,DeathGraves.MARKER.defaultBlockState());
        GraveMarkers.label(level,pos,grave.id().toString());
        GraveStore.get(level.getServer()).put(grave);
        return grave;
    }

    @GameTest public void privateQuoteAndPartialRecovery(GameTestHelper h) {
        var p=player(h);
        var other=player(h);
        var level=h.getLevel();
        var server=level.getServer();
        var store=GraveStore.get(server);
        var at=p.blockPosition().east();
        var old=bury(p,at,new ItemStack(Items.APPLE,4),new ItemStack(Items.DIAMOND,5));
        var next=bury(p,at.south(),new ItemStack(Items.BOOK));
        var stale=GraveClaims.Quote.of(old);
        DeathLedger.open(p);
        h.assertTrue(!(p.containerMenu instanceof DeathLedger),"No remote purchase outside office");
        for (int i=0;i<36;i++) p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        p.getInventory().setItem(2,new ItemStack(Items.APPLE,62));
        h.assertTrue(DeathGraves.recover(p,old.id())==2,"Two apples recovered at marker");
        h.assertTrue(store.get(old.id()).count()==7,"Only actual remainder");
        p.getInventory().clearContent();
        Jugs.add(server,other.getUUID(),100);
        h.assertTrue(GraveClaims.purchase(other,GraveClaims.Quote.of(store.get(old.id()))).count()==0,"Cannot buy someone else's death");
        h.assertTrue(Jugs.balance(server,other.getUUID())==100,"Stranger charged");
        Jugs.add(server,p.getUUID(),100);
        h.assertTrue(GraveClaims.purchase(p,stale).count()==0,"Stale quote accepted");
        var fresh=GraveClaims.Quote.of(store.get(old.id()));
        h.assertTrue(GraveClaims.purchase(p,fresh).count()==7,"Buy only the remainder");
        h.assertTrue(GraveClaims.purchase(p,fresh).count()==0,"Repeated confirmation");
        h.assertTrue(Jugs.balance(server,p.getUUID())==100-fresh.fee(),"Exactly one fee");
        h.assertTrue(!level.getBlockState(at).is(DeathGraves.MARKER) && store.get(old.id())==null,"Closed the selected grave");
        h.assertTrue(level.getBlockState(at.south()).is(DeathGraves.MARKER) && store.get(next.id())!=null,"Other grave remains");
        h.assertTrue(p.getInventory().countItem(Items.APPLE)==2 && p.getInventory().countItem(Items.DIAMOND)==5,"Exact payout");
        h.succeed();
    }

    @GameTest public void officeAccountsForEmptyArmorSlotsBeforeCharging(GameTestHelper h) {
        var p = player(h);
        var server = h.getLevel().getServer();
        var grave = bury(p, p.blockPosition().east(), new ItemStack(Items.DIAMOND_BOOTS), new ItemStack(Items.IRON_HELMET));
        var equipped = new GraveStore.Grave(grave.id(), grave.owner(), grave.location(), grave.items(), true,
                Map.of(EquipmentSlot.FEET, 0, EquipmentSlot.HEAD, 1));
        var store = GraveStore.get(server);
        store.put(equipped);
        var quote = GraveClaims.Quote.of(equipped);
        Jugs.add(server, p.getUUID(), quote.fee());
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE,64));
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        h.assertTrue(GraveClaims.missingSlots(p, equipped) == 1 && GraveClaims.purchase(p, quote).count() == 0
                && Jugs.balance(server, p.getUUID()) == quote.fee() && p.getItemBySlot(EquipmentSlot.FEET).isEmpty(),
                "Full inventory and replacement block the entire purchase, including the boots");
        p.getInventory().setItem(7, ItemStack.EMPTY);
        h.assertTrue(GraveClaims.missingSlots(p, equipped) == 0 && GraveClaims.purchase(p, quote).count() == 2,
                "One inventory slot and one worn slot are an exact fit");
        h.assertTrue(p.getItemBySlot(EquipmentSlot.FEET).is(Items.DIAMOND_BOOTS)
                && p.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET)
                && p.getInventory().getItem(7).is(Items.IRON_HELMET)
                && Jugs.balance(server, p.getUUID()) == 0 && store.get(grave.id()) == null
                && GraveClaims.purchase(p, quote).count() == 0, "One payment, one pair of boots, existing helmet retained");
        var next = bury(p, p.blockPosition().south(), new ItemStack(Items.DIAMOND_LEGGINGS));
        var legs = new GraveStore.Grave(next.id(), next.owner(), next.location(), next.items(), true,
                Map.of(EquipmentSlot.LEGS, 0));
        store.put(legs);
        Jugs.add(server, p.getUUID(), GraveClaims.fee(legs));
        h.assertTrue(GraveClaims.purchase(p, GraveClaims.Quote.of(legs)).count() == 1
                && p.getItemBySlot(EquipmentSlot.LEGS).is(Items.DIAMOND_LEGGINGS), "No pack space needed for worn gear alone");
        h.succeed();
    }

    @GameTest public void insufficientCashAndExactSpace(GameTestHelper h) {
        var p=player(h);
        var server=h.getLevel().getServer();
        var ring=new ItemStack(Items.GOLD_NUGGET,3);
        ring.set(DataComponents.CUSTOM_NAME,Component.literal("Heirloom"));
        var grave=bury(p,p.blockPosition().east(),ring,new ItemStack(Items.GOLD_NUGGET,6),new ItemStack(Items.GOLD_NUGGET,7));
        var quote=GraveClaims.Quote.of(grave);
        Jugs.take(server,p.getUUID(),Jugs.balance(server,p.getUUID()));
        h.assertTrue(GraveClaims.purchase(p,quote).count()==0 && p.getInventory().isEmpty(),"Unfunded delivery");
        Jugs.add(server,p.getUUID(),quote.fee());
        for (int i=0;i<36;i++) p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.LEATHER_HELMET));
        h.assertTrue(GraveClaims.missingSlots(p,grave)==2,"Separate names, merge matching stacks");
        p.getInventory().setItem(5,ItemStack.EMPTY);
        h.assertTrue(GraveClaims.purchase(p,quote).count()==0 && Jugs.balance(server,p.getUUID())==quote.fee(),"No partial payout or charge");
        h.assertTrue(GraveStore.get(server).get(grave.id()).count()==16,"Original goods untouched");
        p.getInventory().setItem(6,new ItemStack(Items.GOLD_NUGGET,51));
        h.assertTrue(GraveClaims.purchase(p,quote).count()==16,"Exact fit");
        h.assertTrue(ItemStack.matches(p.getInventory().getItem(5),ring) && p.getInventory().getItem(6).getCount()==64,"Preserved names and stack limits");
        h.assertTrue(p.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET),"Existing equipment preserved");
        h.succeed();
    }

    @GameTest public void replayEachWriteBoundary(GameTestHelper h) {
        var p=player(h);
        var server=h.getLevel().getServer();
        var store=GraveStore.get(server);
        var grave=bury(p,p.blockPosition().east(),new ItemStack(Items.CLOCK,2));
        var owner=p.getUUID();
        long fee=GraveClaims.fee(grave);
        Jugs.add(server,owner,50);
        var receipt=UUID.randomUUID();
        var claim=new GraveStore.Claim(receipt,grave.id(),fee,List.of(2));
        store.claims.put(owner,claim);
        h.assertTrue(GraveClaims.resume(p).count()==0 && !store.claims.containsKey(owner),"Unpaid reservation is released");
        h.assertTrue(Jugs.balance(server,owner)==50 && store.get(grave.id())!=null,"Unpaid recovery changed nothing");
        store.claims.put(owner,claim);
        h.assertTrue(Jugs.data(server).payForGrave(owner,receipt,fee),"Record wallet debit");
        h.assertTrue(GraveClaims.resume(p).count()==2,"Finish delivery after a debit");
        // Restore the exact pre-closure grave image. The inventory already has its saved delivery receipt.
        store.put(grave);
        store.claims.put(owner,claim);
        GraveClaims.resume(p);
        h.assertTrue(!store.claims.containsKey(owner) && store.get(grave.id())==null,"Replay closes record");
        h.assertTrue(Jugs.balance(server,owner)==50-fee && p.getInventory().countItem(Items.CLOCK)==2,"No duplicate delivery or fee");
        h.succeed();
    }

    @GameTest public void delayedCleanupProtectsReplacements(GameTestHelper h) {
        var p=player(h);
        var level=p.level();
        var store=GraveStore.get(level.getServer());
        BlockPos pos=p.blockPosition().east();
        var old=bury(p,pos,new ItemStack(Items.BOOK));
        store.remove(old.id());
        var retired=new GraveStore.Retired(old.id(),old.location());
        store.retire(retired);
        level.setBlockAndUpdate(pos,Blocks.BRICKS.defaultBlockState());
        GraveMarkers.clean(level,store,retired,true);
        h.assertTrue(level.getBlockState(pos).is(Blocks.BRICKS),"Do not clear unrelated builds");
        var newer=bury(p,pos,new ItemStack(Items.EMERALD));
        store.retire(retired);
        GraveMarkers.clean(level,store,retired,true);
        h.assertTrue(GraveMarkers.matches(level,pos,newer.id()) && store.get(newer.id())!=null,"Protect newer marker at same location");
        store.remove(newer.id());
        store.retire(retired);
        GraveMarkers.clean(level,store,retired,true);
        h.assertTrue(level.getBlockState(pos).is(DeathGraves.MARKER),"Even an unlisted replacement has distinct identity");
        h.succeed();
    }
}
