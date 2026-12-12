package io.github.jimbozoomer.jugcraft.grave;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.Jugs;
import java.util.*;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** One bounded page per open container. Buttons refer only to the server's private snapshot. */
public final class DeathLedger extends AbstractContainerMenu {
    public static final int PREV=0, NEXT=1, BACK=2, PAY=3, SELECT=4, ROWS=4, SLOTS=24;
    public static ExtendedMenuType<DeathLedger,View> TYPE;

    public record Row(String world, String coordinates, String serial, int count, long fee, List<ItemStack> icons) {}
    public record View(boolean detail, int page, int pages, long balance, int missing, String message, List<Row> rows) {
        static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC = StreamCodec.of((buf,v) -> {
            buf.writeBoolean(v.detail());
            buf.writeVarInt(v.page());
            buf.writeVarInt(v.pages());
            buf.writeVarLong(v.balance());
            buf.writeVarInt(v.missing());
            buf.writeUtf(v.message(), 256);
            buf.writeVarInt(v.rows().size());
            for (Row row : v.rows()) {
                buf.writeUtf(row.world(), 256);
                buf.writeUtf(row.coordinates(), 96);
                buf.writeUtf(row.serial(), 36);
                buf.writeVarInt(row.count());
                buf.writeVarLong(row.fee());
                buf.writeVarInt(row.icons().size());
                for (ItemStack icon : row.icons()) {
                    int start = buf.writerIndex();
                    ItemStack.STREAM_CODEC.encode(buf, icon);
                    // Bound nested storage previews without touching the authoritative stack.
                    if (buf.writerIndex() - start > 12288) {
                        buf.writerIndex(start);
                        ItemStack.STREAM_CODEC.encode(buf, new ItemStack(icon.getItem(), icon.getCount()));
                    }
                }
            }
        }, buf -> {
            boolean detail = buf.readBoolean();
            int page = buf.readVarInt(), pages = buf.readVarInt();
            long balance = buf.readVarLong();
            int missing = buf.readVarInt();
            String message = buf.readUtf(256);
            int n = buf.readVarInt();
            if (n < 0 || n > ROWS || detail && n != 1) throw new IllegalArgumentException("Invalid grave page");
            List<Row> rows = new ArrayList<>();
            for (int i=0; i<n; i++) {
                String world=buf.readUtf(256), coordinates=buf.readUtf(96), serial=buf.readUtf(36);
                int count=buf.readVarInt();
                long fee=buf.readVarLong();
                int slots=buf.readVarInt();
                if (slots < 0 || slots > SLOTS) throw new IllegalArgumentException("Invalid preview");
                List<ItemStack> icons=new ArrayList<>();
                for (int j=0; j<slots; j++) icons.add(ItemStack.STREAM_CODEC.decode(buf));
                rows.add(new Row(world,coordinates,serial,count,fee,icons));
            }
            return new View(detail,page,pages,balance,missing,message,rows);
        });
    }

    private record Session(int listPage, List<UUID> ids, GraveClaims.Quote quote) {}
    private final Session session;
    public final View view;

    static void register() {
        TYPE = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("death_ledger"),
                new ExtendedMenuType<>((id,inventory,view) -> new DeathLedger(id,view,null), View.CODEC));
    }

    private DeathLedger(int id, View view, Session session) {
        super(TYPE,id);
        this.view=view;
        this.session=session;
    }

    public static void open(ServerPlayer p) {
        if (!DeathsOffice.atDesk(p)) return;
        boolean pending=GraveStore.get(p.level().getServer()).claims.containsKey(p.getUUID());
        show(p,0,null,0,pending?GraveClaims.resume(p).message():"");
    }

    private static int pages(int size,int limit) { return Math.max(1,(size+limit-1)/limit); }

    private static Row row(GraveStore.Grave grave, int start, int limit) {
        List<ItemStack> items=grave.items();
        return new Row(grave.location().dimension().identifier().toString(),grave.location().pos().toShortString(),
                grave.id().toString(),grave.count(),GraveClaims.fee(grave),
                items.subList(start,Math.min(items.size(),start+limit)));
    }

    private static void show(ServerPlayer p,int listPage,UUID id,int itemPage,String message) {
        if (!DeathsOffice.atDesk(p)) return;
        var server=p.level().getServer();
        var store=GraveStore.get(server);
        var owned=store.owned(p.getUUID()).reversed();
        int pages=pages(owned.size(),ROWS);
        int page=Math.clamp(listPage,0,pages-1);
        int back=page,missing=0;
        List<Row> rows=new ArrayList<>();
        List<UUID> ids=new ArrayList<>();
        GraveClaims.Quote quote=null;
        var chosen=id==null?null:store.get(id);
        if (chosen!=null && chosen.owner().equals(p.getUUID())) {
            pages=pages(chosen.items().size(),SLOTS);
            page=Math.clamp(itemPage,0,pages-1);
            rows.add(row(chosen,page*SLOTS,SLOTS));
            missing=GraveClaims.missingSlots(p,chosen);
            quote=GraveClaims.Quote.of(chosen);
        } else {
            for (var grave:owned.subList(page*ROWS,Math.min(owned.size(),(page+1)*ROWS))) {
                rows.add(row(grave,0,3));
                ids.add(grave.id());
            }
        }
        View view=new View(quote!=null,page,pages,Jugs.balance(server,p.getUUID()),missing,message,rows);
        Session session=new Session(back,List.copyOf(ids),quote);
        p.openMenu(new ExtendedMenuProvider<View>() {
            @Override public View getScreenOpeningData(ServerPlayer player) { return view; }
            @Override public Component getDisplayName() { return Component.translatable("menu.jugcraft.death_ledger"); }
            @Override public AbstractContainerMenu createMenu(int number, Inventory inventory, Player player) {
                return new DeathLedger(number,view,session);
            }
        });
    }

    @Override public boolean stillValid(Player p) { return !(p instanceof ServerPlayer server) || DeathsOffice.atDesk(server); }
    @Override public ItemStack quickMoveStack(Player p,int slot) { return ItemStack.EMPTY; }

    @Override public boolean clickMenuButton(Player player,int button) {
        if (!(player instanceof ServerPlayer p) || session==null || p.containerMenu!=this || !stillValid(p)) return false;
        var quote=session.quote();
        if (button==PREV || button==NEXT) {
            int next=view.page()+(button==NEXT?1:-1);
            if (next<0 || next>=view.pages()) return false;
            show(p,quote==null?next:session.listPage(),quote==null?null:quote.id(),next,"");
        } else if (button==BACK && quote!=null) {
            show(p,session.listPage(),null,0,"");
        } else if (button==PAY && quote!=null) {
            var result=GraveClaims.purchase(p,quote);
            show(p,session.listPage(),null,0,result.message());
        } else if (quote==null && button>=SELECT && button<SELECT+session.ids().size()) {
            show(p,session.listPage(),session.ids().get(button-SELECT),0,"");
        } else return false;
        return true;
    }
}
