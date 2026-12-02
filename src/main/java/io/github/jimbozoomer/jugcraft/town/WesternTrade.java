package io.github.jimbozoomer.jugcraft.town;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import io.github.jimbozoomer.jugcraft.finance.FinanceService;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.finance.Market;
import io.github.jimbozoomer.jugcraft.horses.Saddlebags;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.server.dialog.*;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.action.CommandTemplate;
import net.minecraft.server.dialog.action.ParsedTemplate;
import net.minecraft.server.dialog.input.TextInput;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;

/** Server-quoted, single-use orders at the furnished shops. The Exchange and gift post retain custody. */
final class WesternTrade {
    private static final int POSTAGE = 25, AUCTION_FEE = 30, GROOM = 65;
    private static final int PAGE = 8;
    private static final Map<ServerPlayer, Counter> visits = new HashMap<>();
    private record Choice(String label, Runnable action) {}
    private record Offer(String stall, WesternTradeBook.Lease lease, ItemStack stack, boolean auction) {}

    static void register() {
        var phase=Jugcraft.id("western_stall_counter");
        UseBlockCallback.EVENT.addPhaseOrdering(phase,Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(phase,(who,level,hand,hit)->{
            if (!(who instanceof ServerPlayer p) || hand!=InteractionHand.MAIN_HAND
                || !level.getBlockState(hit.getBlockPos()).is(Blocks.DARK_OAK_SLAB)) return InteractionResult.PASS;
            String name=kiosk(p,hit.getBlockPos());
            if (name==null) return InteractionResult.PASS;
            var view=new Counter(p,null,hit.getBlockPos());
            if (!view.valid()) return InteractionResult.PASS;
            openStall(view,name);
            return InteractionResult.SUCCESS;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> visits.remove(handler.getPlayer()));
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> dispatcher.register(
            Commands.literal("westerntrade").then(Commands.argument("ticket",StringArgumentType.word())
                .then(Commands.argument("row",IntegerArgumentType.integer(0))
                    .executes(c -> choose(c.getSource().getPlayerOrException(),StringArgumentType.getString(c,"ticket"),
                        IntegerArgumentType.getInteger(c,"row")) ? 1 : 0))
                .then(Commands.literal("price").then(Commands.argument("jugs",IntegerArgumentType.integer(1))
                    .executes(c -> submitPrice(c.getSource().getPlayerOrException(),StringArgumentType.getString(c,"ticket"),
                        IntegerArgumentType.getInteger(c,"jugs")) ? 1 : 0))))));
    }

    static boolean choose(ServerPlayer player,String ticket,int row) {
        var view = visits.get(player);
        if (view == null || !view.ticket.equals(ticket) || row < 0 || row >= view.choices.size()) return false;
        visits.remove(player);
        if (!view.valid()) return false;
        view.choices.get(row).action.run();
        return true;
    }
    private static boolean submitPrice(ServerPlayer p,String ticket,int jugs) {
        var view=visits.get(p);
        if(view==null || view.offer==null || !view.ticket.equals(ticket)) return false;
        visits.remove(p);
        if(!view.valid()) return false;
        var offer=view.offer;
        return list(p,offer.stall,offer.lease,offer.stack,jugs,offer.auction);
    }

    static boolean present(ServerPlayer player,Townsfolk keeper,int firstPost,int lastPost) {
        var level = player.level();
        if (player.isSpectator() || !player.isAlive() || level != level.getServer().overworld()
            || keeper.level() != level || !keeper.isAlive() || keeper.isRemoved() || player.distanceToSqr(keeper)>36
            || !player.hasLineOfSight(keeper)) return false;
        var origin = TownState.get(level).origin();
        var post = DistrictResidents.post(keeper.civicPost);
        var token = WesternDistrict.populatedInstallation(level);
        return post != null && keeper.civicPost>=firstPost && keeper.civicPost<=lastPost && origin!=null && token!=null
            && DistrictResidents.available(level,post) && keeper.getUUID().equals(DistrictResidents.identity(post,origin,token));
    }

    private static String kiosk(ServerPlayer p,BlockPos at) {
        var origin=TownState.get(p.level()).origin();
        if(origin==null || p.level()!=p.level().getServer().overworld()) return null;
        var local=at.subtract(origin);
        if(local.getY()!=-28 || local.getZ()!=125) return null;
        for(int i=0;i<WesternTradeBook.STALLS.size();i++)
            if(Math.abs(local.getX()-(-124+10*i))<=2) return WesternTradeBook.STALLS.get(i);
        return null;
    }

    static final class Counter {
        final ServerPlayer player;
        final Townsfolk keeper;
        final BlockPos counter;
        final String ticket = UUID.randomUUID().toString();
        final List<Choice> choices = new ArrayList<>();
        final long expires;
        Offer offer;
        Counter(ServerPlayer player,Townsfolk keeper) {this(player,keeper,null);}
        Counter(ServerPlayer player,Townsfolk keeper,BlockPos counter) {
            this.player=player;
            this.keeper=keeper;
            this.counter=counter;
            expires=player.level().getGameTime()+1200;
        }
        Counter next() {return new Counter(player,keeper,counter);}
        Component title() {return keeper==null?Component.literal(kiosk(player,counter)+" Market Stall"):keeper.getDisplayName();}
        boolean valid() {
            if(player.level().getGameTime()>expires) return false;
            if(counter==null) return present(player,keeper,24,29);
            if(player.isSpectator() || !player.isAlive() || kiosk(player,counter)==null
                || player.distanceToSqr(Vec3.atCenterOf(counter))>30 || !WesternDistrict.businessesOpen(player.level())
                || !player.level().getBlockState(counter).is(Blocks.DARK_OAK_SLAB)) return false;
            var ray=player.level().clip(new ClipContext(player.getEyePosition(),Vec3.atBottomCenterOf(counter).add(0,0.25,0),
                ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
            return ray.getBlockPos().equals(counter);
        }
        void add(String name,Runnable action) { choices.add(new Choice(name,action)); }
        void show(String description,int page) { show(description,page,List.of()); }
        void show(String description,int page,List<DialogBody> previews) {
            int start=Math.min(Math.max(0,page)*PAGE,Math.max(0,(choices.size()-1)/PAGE)*PAGE);
            var buttons=new ArrayList<ActionButton>();
            for(int i=start;i<Math.min(start+PAGE,choices.size());i++) buttons.add(button(choices.get(i).label,i));
            int total=choices.size();
            List<Choice> entries=List.copyOf(choices);
            if(start>0) nav(buttons,"Previous page",entries,description,start/PAGE-1);
            if(start+PAGE<total) nav(buttons,"Next page",entries,description,start/PAGE+1);
            visits.put(player,this);
            var body=new PlainMessage(Component.literal(description+"\nWallet · "+wallet().balance(player.getUUID())+" Jugs"),280);
            var contents=new ArrayList<DialogBody>();
            contents.add(body);
            contents.addAll(previews);
            var info=new CommonDialogData(title(),Optional.empty(),true,false,DialogAction.CLOSE,contents,List.of());
            var close=new ActionButton(new CommonButtonData(Component.literal("Leave"),120),Optional.empty());
            if (buttons.isEmpty()) {
                player.connection.send(new ClientboundShowDialogPacket(Holder.direct(new NoticeDialog(info,close))));
            } else player.connection.send(new ClientboundShowDialogPacket(Holder.direct(new MultiActionDialog(info,buttons,Optional.of(close),1))));
        }
        void nav(List<ActionButton> buttons,String label,List<Choice> entries,String description,int page) {
            int row=choices.size();
            add(label,()->{
                var next = next();
                next.choices.addAll(entries);
                next.show(description,page);
            });
            buttons.add(button(label,row));
        }
        ActionButton button(String name,int row) {
            var command=new ClickEvent.RunCommand("/westerntrade "+ticket+" "+row);
            return new ActionButton(new CommonButtonData(Component.literal(name),Optional.empty(),290),Optional.of(new StaticAction(command)));
        }
        Jugs.Data wallet(){return Jugs.data(player.level().getServer());}
        void message(String value){player.sendSystemMessage(Component.literal(value));}
    }

    static void browse(ServerPlayer player,Townsfolk keeper) {
        if (!present(player,keeper,24,29)) return;
        var c=new Counter(player,keeper);
        switch(keeper.civicPost) {
            case 24 -> outfits(c,true);
            case 25 -> exchange(c);
            case 26 -> post(c);
            case 27 -> outfits(c,false);
            case 28, 29 -> WesternShowrooms.browse(c);
            default -> { }
        }
    }

    private static void exchange(Counter c) {
        for(String name:WesternTradeBook.STALLS) {
            var lease=c.wallet().business.lease(name,System.currentTimeMillis());
            c.add(name+" · "+(lease==null?"Available":lease.tenant()),()->openStall(c.next(),name));
        }
        c.add("Public works fund",()->fund(new Counter(c.player,c.keeper)));
        c.add("Collect Exchange purchases and returns",()->c.message(Market.get(c.player.level().getServer()).collect(c.player).message()));
        c.show("Choose a striped stall to browse its merchandise. Tenants can sell or auction the stack in their hand.",0);
    }

    private static void openStall(Counter c,String name) {
        var server=c.player.level().getServer();
        var wallet=c.wallet();
        var lease=wallet.business.lease(name,System.currentTimeMillis());
        if(lease==null){
            c.add("Rent for 7 days · 200 Jugs",()->c.message(wallet.business.rent(wallet,c.player.getUUID(),
                c.player.getGameProfile().name(),name,System.currentTimeMillis())? name+" is yours for one week."
                : "That lease is unavailable, you already rent a stall, or your balance is too low."));
            c.show(name+" stall is available. Rent it to display player merchandise and host auctions.",0);
            return;
        }
        var market=Market.get(server);
        var ledger=Ledger.get(server);
        var held=c.player.getMainHandItem().copy();
        if (lease.owner().equals(c.player.getUUID()))
            c.add("End this lease · no refund",()->c.message(wallet.business.release(wallet,c.player.getUUID(),name,lease,
                System.currentTimeMillis())?"Stall released. Your merchandise stays in the Exchange.":"This lease has changed."));
        if(lease.owner().equals(c.player.getUUID()) && !held.isEmpty()) {
            c.add("List held stack · choose unit price",()->priceDialog(c,new Offer(name,lease,held,false)));
            c.add("Auction held stack · choose opening bid",()->priceDialog(c,new Offer(name,lease,held,true)));
        }
        for(var lot:market.listings()) {
            if(!lot.seller.equals(lease.owner()) || !lease.lots().contains(lot.id)) continue;
            String label=lot.quantity+" × "+lot.item.getHoverName().getString();
            if(lot.seller.equals(c.player.getUUID())) {
                c.add("Withdraw #"+lot.id+" · "+label,()->{
                    var result=market.cancelListing(c.player,ledger.book(),lot.id,false,FinanceService.day(server));
                    ledger.setDirty(); c.message(result.message());
                });
            } else {
                long amount=lot.auction?Market.minimumBid(lot,ledger.book()):lot.price;
                c.add((lot.auction?"Bid "+amount+" · ":"Buy one · "+amount+" · ")+label,()->{
                    if(!lease.equals(wallet.business.lease(name,System.currentTimeMillis()))){c.message("The display has changed.");return;}
                    var result=lot.auction?market.bid(c.player,ledger.book(),lot.id,amount,FinanceService.day(server))
                        :market.buy(c.player,ledger.book(),lot.id,1,FinanceService.day(server));
                    market.setDirty(); ledger.setDirty(); c.message(result.message());
                });
            }
        }
        c.show(name+" stall · "+lease.tenant()+". Fixed listings are free. Three Exchange-day auctions cost 30 Jugs to post. Expired leases leave escrowed lots in the Exchange.",0);
    }

    private static void priceDialog(Counter previous,Offer offer) {
        var c=previous.next();
        c.offer=offer;
        String terms=offer.auction?"Three Exchange days. Posting fee: 30 Jugs.":"The price is per item. No listing fee.";
        var body=new PlainMessage(Component.literal(offer.stack.getCount()+" × "+offer.stack.getHoverName().getString()+". "+terms),260);
        var input=new Input("jugs",new TextInput(180,Component.literal(offer.auction?"Opening bid":"Unit price"),true,"50",10,Optional.empty()));
        var info=new CommonDialogData(c.title(),Optional.empty(),true,false,DialogAction.CLOSE,List.of(body),List.of(input));
        var button=new ActionButton(new CommonButtonData(Component.literal(offer.auction?"Post auction · pay 30 Jugs":"List held stack"),235),
                Optional.of(priceCommand(c.ticket)));
        var cancel=new ActionButton(new CommonButtonData(Component.literal("Cancel"),120),Optional.empty());
        visits.put(c.player,c);
        c.player.connection.send(new ClientboundShowDialogPacket(Holder.direct(new MultiActionDialog(info,List.of(button),Optional.of(cancel),1))));
    }
    static CommandTemplate priceCommand(String ticket) {
        return new CommandTemplate(ParsedTemplate.CODEC.parse(JsonOps.INSTANCE,
            new JsonPrimitive("/westerntrade "+ticket+" price $(jugs)")).getOrThrow());
    }

    static boolean list(ServerPlayer p,String stall,WesternTradeBook.Lease quoted,ItemStack held,int price,boolean auction) {
        var server=p.level().getServer();
        var wallet=Jugs.data(server);
        var lease=wallet.business.lease(stall,System.currentTimeMillis());
        if(lease==null || !lease.equals(quoted) || !lease.owner().equals(p.getUUID()) || !ItemStack.matches(p.getMainHandItem(),held)
            || held.isEmpty() || (auction && wallet.balance(p.getUUID())<AUCTION_FEE)) {
            p.sendSystemMessage(Component.literal("Check your lease, held stack and auction fee.")); return false;
        }
        var market=Market.get(server);
        var ledger=Ledger.get(server);
        var result=market.list(p,ledger.book(),held.getCount(),price,auction,1,0,FinanceService.day(server));
        if(result.ok()){
            if(auction) wallet.take(p.getUUID(),AUCTION_FEE);
            var lots=market.listings();
            wallet.business.exhibit(wallet,stall,lease,lots.getLast().id,lots.stream().map(l->l.id).toList());
            ledger.setDirty();
        }
        p.sendSystemMessage(Component.literal(result.message()));
        return result.ok();
    }

    private static void post(Counter c) {
        var p=c.player;
        var mail=WinterGiftPost.get(p.level().getServer());
        var held=p.getMainHandItem().copy();
        if(!held.isEmpty()) c.add("Send "+held.getHoverName().getString()+" × "+held.getCount()+" · 25 Jugs",()->{
            var address=new Counter(p,c.keeper);
            for(var recipient:mail.recipients(p.getUUID())) address.add(mail.name(recipient),()->send(p,recipient,held));
            address.show("Select the recipient of this stack. They can collect it here year-round.",0);
        });
        for(var parcel:mail.inbox(p.getUUID())) c.add("Collect "+parcel.contents().getHoverName().getString()+" · "+parcel.sender(),
            ()->mail.unwrap(p,parcel.id(),InteractionHand.MAIN_HAND));
        if(held.isDamaged()) c.add("Refurbish "+held.getHoverName().getString()+" · "+repairPrice(held)+" Jugs",()->repair(p,held));
        c.show("Hold a stack to post it, or a damaged tool or garment for a full repair. Collection is free.",0);
    }

    static boolean send(ServerPlayer p,UUID recipient,ItemStack quoted) {
        var server=p.level().getServer();
        var wallet=Jugs.data(server);
        if(wallet.balance(p.getUUID())<POSTAGE) {p.sendSystemMessage(Component.literal("Postage costs 25 Jugs."));return false;}
        if(!WinterGiftPost.get(server).wrap(p,recipient,quoted,false)) return false;
        wallet.take(p.getUUID(),POSTAGE);
        return true;
    }
    static int repairPrice(ItemStack held) {return 30+(int)Math.ceil(120D*held.getDamageValue()/Math.max(1,held.getMaxDamage()));}
    static boolean repair(ServerPlayer p,ItemStack quoted) {
        var held=p.getMainHandItem();
        if(!held.isDamageableItem() || !held.isDamaged() || !ItemStack.matches(held,quoted)
            || !Jugs.take(p.level().getServer(),p.getUUID(),repairPrice(held))) {
            p.sendSystemMessage(Component.literal("Check your held item and quoted repair price.")); return false;
        }
        held.setDamageValue(0);
        p.sendSystemMessage(Component.literal("Refurbished "+held.getHoverName().getString()+"."));
        return true;
    }

    enum Garment {
        FOREST("Forest riding barding",Items.LEATHER_HORSE_ARMOR,0x336556,180),
        OXBLOOD("Oxblood riding barding",Items.LEATHER_HORSE_ARMOR,0x933E4D,180),
        SADDLE("Trail saddle",Items.SADDLE,-1,220),
        HEATHER("Heather hound coat",Items.WOLF_ARMOR,0x985E92,160),
        LAGOON("Lagoon hound coat",Items.WOLF_ARMOR,0x367D8D,160);
        final String title; final Item item; final int dye,price;
        Garment(String title,Item item,int dye,int price){this.title=title;this.item=item;this.dye=dye;this.price=price;}
        ItemStack make(){
            var result=new ItemStack(item);
            result.set(DataComponents.CUSTOM_NAME,Component.literal(title));
            if(dye>=0) result.set(DataComponents.DYED_COLOR,new DyedItemColor(dye));
            return result;
        }
    }

    private static void outfits(Counter c,boolean tailor) {
        for(var g:Garment.values()){
            if((g.item==Items.WOLF_ARMOR)!=tailor) continue;
            c.add(g.title+" · "+g.price+" Jugs",()->buy(c.player,g));
        }
        if(!tailor) {
            var horses=c.player.level().getEntitiesOfClass(AbstractHorse.class,c.keeper.getBoundingBox().inflate(10),
                    h->h.isAlive() && Saddlebags.ownedBy(h,c.player) && h.getHealth()<h.getMaxHealth());
            for(var horse:horses) c.add("Groom "+horse.getDisplayName().getString()+" · 65 Jugs",()->groom(c.player,c.keeper,horse));
        }
        c.show(tailor?"Choose a fitted dyed coat for a tame wolf. Speak standing up for the winter wardrobe."
            :"Bring your own injured mount beside the stall for grooming and full healing. Edda fits hound coats at Winter Needlework when you speak while sneaking.",0);
    }

    static boolean buy(ServerPlayer p,Garment g) {
        var item=g.make();
        if(!WinterGiftPost.fitsInventory(p,item) || !Jugs.take(p.level().getServer(),p.getUUID(),g.price)) {
            p.sendSystemMessage(Component.literal("Check inventory room and the garment price.")); return false;
        }
        p.getInventory().add(item);
        p.sendSystemMessage(Component.literal("Purchased "+g.title+"."));
        return true;
    }
    static boolean groom(ServerPlayer p,Townsfolk keeper,AbstractHorse horse) {
        if(!horse.isAlive() || horse.isRemoved() || horse.level()!=p.level() || keeper.distanceToSqr(horse)>100
            || !Saddlebags.ownedBy(horse,p) || horse.getHealth()>=horse.getMaxHealth()
            || !Jugs.take(p.level().getServer(),p.getUUID(),GROOM)) {
            p.sendSystemMessage(Component.literal("Bring your own injured mount and 65 Jugs."));return false;
        }
        horse.setHealth(horse.getMaxHealth());
        p.sendSystemMessage(Component.literal("Your mount has been groomed and healed."));
        return true;
    }

    private static void fund(Counter c) {
        var p=c.player;
        var wallet=c.wallet();
        var book=wallet.business;
        var id=p.getUUID();
        for(var work:WesternTradeBook.Works.values()) {
            int total=book.funding(work);
            boolean started=WesternDistrict.civicStarted(p.level(),work.site);
            if(book.completed(work)) continue;
            if(!started && total<work.goal) {
                int amount=Math.min(100,work.goal-total);
                c.add(work.title+" · "+total+"/"+work.goal+" · pledge "+amount,()->{
                    boolean paid=!WesternDistrict.civicStarted(p.level(),work.site) && book.pledge(wallet,id,work,amount);
                    c.message(paid?"Pledge recorded.":"That pledge is unavailable.");
                });
            }
            if(!started && book.share(work,id)>0) c.add(work.title+" · withdraw your "+book.share(work,id),()->{
                boolean refunded=!WesternDistrict.civicStarted(p.level(),work.site) && book.refund(wallet,id,work);
                c.message(refunded?"Pledge returned.":"That withdrawal is unavailable.");
            });
            if(total==work.goal) c.add(work.title+" · complete funded works",()->{
                if(book.funding(work)==work.goal && !book.completed(work) && WesternDistrict.finishCivic(p,work.site)) book.built(wallet,work);
            });
        }
        c.show("These improvements use reserved sites. Pledges can be withdrawn before construction starts. Fully funded works survey the site again before building.",0);
    }
}
