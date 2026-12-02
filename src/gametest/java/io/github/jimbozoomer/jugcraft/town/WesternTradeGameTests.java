package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.finance.FinanceService;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.finance.Market;
import java.util.HashSet;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class WesternTradeGameTests {
    @GameTest public void counterEscrowAndStallExpiry(GameTestHelper h) {
        var p=h.makeMockServerPlayerInLevel();
        var price=WesternTrade.priceCommand("ticket").createAction(java.util.Map.of("jugs",
            net.minecraft.server.dialog.action.Action.ValueGetter.of("183"))).orElseThrow();
        h.assertTrue(price instanceof net.minecraft.network.chat.ClickEvent.RunCommand command
            && command.command().equals("/westerntrade ticket price 183"),"Player-entered price survives native dialog");
        var server=h.getLevel().getServer();
        var wallet=Jugs.data(server);
        var owner=p.getUUID();
        wallet.add(owner,500);
        long now=System.currentTimeMillis();
        var b=wallet.business;
        var stall=WesternTradeBook.STALLS.stream().filter(s->b.lease(s,now)==null).findFirst().orElseThrow();
        h.assertTrue(b.rent(wallet,owner,"Merchant",stall,now),"First lease");
        h.assertTrue(!b.rent(wallet,owner,"Merchant",WesternTradeBook.STALLS.get((WesternTradeBook.STALLS.indexOf(stall)+1)%3),now) && wallet.balance(owner)==300,"One stall per owner");
        var lease=b.lease(stall,now);
        var goods=new ItemStack(Items.EMERALD,3);
        goods.set(DataComponents.CUSTOM_NAME,Component.literal("North Mole emeralds"));
        p.setItemInHand(InteractionHand.MAIN_HAND,goods.copy());
        h.assertTrue(!WesternTrade.list(p,stall,lease,new ItemStack(Items.EMERALD),25,true)
            && wallet.balance(owner)==300,"Stale inventory charged");
        h.assertTrue(WesternTrade.list(p,stall,lease,goods,25,true)
            && p.getMainHandItem().isEmpty() && wallet.balance(owner)==270,"Auction did not charge and escrow exactly once");
        var lot=Market.get(server).listings().stream().filter(l->l.seller.equals(owner)).findFirst().orElseThrow();
        h.assertTrue(lot.auction && lot.quantity==3 && lot.price==25 && b.lease(stall,now).lots().contains(lot.id),"Auction display identity");
        var ops=h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var restored=Jugs.Data.CODEC.parse(ops,Jugs.Data.CODEC.encodeStart(ops,wallet).getOrThrow()).getOrThrow();
        h.assertTrue(restored.business.lease(stall,now).lots().contains(lot.id) && restored.business.mine(owner,now+WesternTradeBook.WEEK)==null,
            "Saved lease or expiry");
        var market=Market.get(server);
        var ledger=Ledger.get(server);
        h.assertTrue(market.cancelListing(p,ledger.book(),lot.id,false,FinanceService.day(server)).ok()
            && p.getInventory().getNonEquipmentItems().stream().anyMatch(s -> ItemStack.matches(s,goods))
            && wallet.balance(owner)==270,"Unsold goods or posting fee lost");
        var live=b.lease(stall,now);
        h.assertTrue(!b.release(wallet,UUID.randomUUID(),stall,live,now) && b.release(wallet,owner,stall,live,now)
            && !b.release(wallet,owner,stall,live,now),"Lease release and replay");
        h.succeed();
    }

    @GameTest public void addressPaidOnceAndRepairKeepsComponents(GameTestHelper h) {
        var sender=h.makeMockServerPlayerInLevel();
        var recipient=h.makeMockServerPlayerInLevel();
        var server=h.getLevel().getServer();
        var post=WinterGiftPost.get(server);
        post.remember(recipient);
        var id=sender.getUUID();
        var wallet=Jugs.data(server);
        var hammer=new ItemStack(Items.DIAMOND_PICKAXE);
        hammer.set(DataComponents.CUSTOM_NAME,Component.literal("Gunnar's pick"));
        hammer.setDamageValue(351);
        sender.setItemInHand(InteractionHand.MAIN_HAND,hammer.copy());
        h.assertTrue(!WesternTrade.send(sender,recipient.getUUID(),hammer),"Insufficient postage");
        wallet.add(id,200);
        h.assertTrue(!WesternTrade.send(sender,UUID.randomUUID(),hammer) && wallet.balance(id)==200,"Unknown recipient charged");
        int quote=WesternTrade.repairPrice(hammer);
        h.assertTrue(WesternTrade.repair(sender,hammer) && !WesternTrade.repair(sender,hammer)
            && sender.getMainHandItem().getDamageValue()==0 && wallet.balance(id)==200-quote,"Repair price or replay");
        var fixed=sender.getMainHandItem().copy();
        h.assertTrue(fixed.getHoverName().getString().equals("Gunnar's pick") && WesternTrade.send(sender,recipient.getUUID(),fixed)
            && !WesternTrade.send(sender,recipient.getUUID(),fixed) && wallet.balance(id)==175-quote,"Postal custody and fee");
        var parcels=post.inbox(recipient.getUUID());
        recipient.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        h.assertTrue(parcels.size()==1 && post.unwrap(recipient,parcels.getFirst().id(),InteractionHand.MAIN_HAND)
            && ItemStack.matches(recipient.getMainHandItem(),fixed),"Recipient did not recover repaired item for free");
        h.succeed();
    }

    @GameTest public void mountGroomingAndPetOutfits(GameTestHelper h) {
        var level=h.getLevel();
        var p=h.makeMockServerPlayerInLevel();
        var visitor=h.makeMockServerPlayerInLevel();
        var keeper=DistrictResidents.create(level,DistrictResidents.post(27),h.absolutePos(new BlockPos(2,1,2)));
        var horse=h.spawn(EntityTypes.HORSE,2,1,2);
        keeper.snapTo(horse.position());
        horse.tameWithName(p);
        horse.setHealth(1);
        var wallet=Jugs.data(level.getServer());
        wallet.add(p.getUUID(),500);
        wallet.add(visitor.getUUID(),100);
        h.assertTrue(!WesternTrade.groom(visitor,keeper,horse) && wallet.balance(visitor.getUUID())==100,"Only the mount owner");
        h.assertTrue(WesternTrade.groom(p,keeper,horse) && !WesternTrade.groom(p,keeper,horse)
            && horse.getHealth()==horse.getMaxHealth() && wallet.balance(p.getUUID())==435,"Grooming and full-health repeat");
        for(var garment:WesternTrade.Garment.values()) {
            var stack=garment.make();
            h.assertTrue(stack.is(garment.item) && stack.getHoverName().getString().equals(garment.title)
                && (garment.dye<0 || stack.get(DataComponents.DYED_COLOR).rgb()==garment.dye),"Missing garment details");
        }
        h.assertTrue(WesternTrade.buy(p,WesternTrade.Garment.HEATHER) && wallet.balance(p.getUUID())==275,"Tailor purchase");
        h.assertTrue(!WesternTrade.present(p,keeper,24,27) && !WesternTrade.choose(p,"unissued",0),"Forged shop access");
        h.succeed();
    }

    @GameTest public void reservedSitesPledgesAndLegacyWallet(GameTestHelper h) {
        var ops=h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var old=new net.minecraft.nbt.CompoundTag();
        old.put("balances",new net.minecraft.nbt.CompoundTag());
        var wallet=Jugs.Data.CODEC.parse(ops,old).getOrThrow();
        var book=wallet.business;
        var lender=UUID.randomUUID();
        wallet.add(lender,1600);
        var lamps=WesternTradeBook.Works.LIGHTS;
        h.assertTrue(book.pledge(wallet,lender,lamps,300) && book.refund(wallet,lender,lamps)
            && !book.refund(wallet,lender,lamps) && wallet.balance(lender)==1600,"Pledge refund and replay");
        h.assertTrue(!book.pledge(wallet,lender,lamps,1001) && book.pledge(wallet,lender,lamps,1000),"Pledge capacity");
        book.built(wallet,lamps);
        var restored=Jugs.Data.CODEC.parse(ops,Jugs.Data.CODEC.encodeStart(ops,wallet).getOrThrow()).getOrThrow();
        h.assertTrue(restored.business.completed(lamps) && !restored.business.refund(restored,lender,lamps)
            && !restored.business.pledge(restored,lender,lamps,1) && restored.balance(lender)==600,"Completed project refunded after reload");
        var changes=new HashSet<BlockPos>();
        int total=0;
        for(var site:java.util.List.of(WesternOutdoorWorks.Site.BUSINESSES,lamps.site,WesternTradeBook.Works.RAILS.site)){
            for(var cell:site.plan().cells) if(cell.before()!=cell.after()) {
                h.assertTrue(changes.add(cell.at()),"Overlapping funded work "+cell.at());
                h.assertTrue(!cell.after().hasBlockEntity(),"Unrestorable shop display "+cell.at());
                total++;
            }
        }
        h.assertTrue(total>=150,"Missing fixtures");
        h.succeed();
    }
}
