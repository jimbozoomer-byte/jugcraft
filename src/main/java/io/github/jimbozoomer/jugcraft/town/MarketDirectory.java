package io.github.jimbozoomer.jugcraft.town;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Public workplaces only. Opening the directory never generates a chunk or moves a resident. */
public final class MarketDirectory {
    private MarketDirectory() {}

    public record DeliveryNews(long tick,String order,int count) {
        static final Codec<DeliveryNews> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.LONG.fieldOf("tick").forGetter(DeliveryNews::tick),
            Codec.STRING.fieldOf("order").forGetter(DeliveryNews::order),
            Codec.INT.fieldOf("count").forGetter(DeliveryNews::count)).apply(i,DeliveryNews::new));
    }

    static void record(Jugs.Data data,long now,TownCommissions.Order order,int amount) {
        if (amount<=0) return;
        data.marketNews.add(0,new DeliveryNews(now,order.id(),amount));
        if (data.marketNews.size()>6) data.marketNews.subList(6,data.marketNews.size()).clear();
        data.setDirty();
    }

    public static List<String> headlines(Jugs.Data data,long now) {
        List<String> result=new ArrayList<>();
        for (var note:data.marketNews) {
            long elapsed=now-note.tick;
            if (elapsed<0 || elapsed>3*TownCommissions.PERIOD) continue;
            for (var order:TownCommissions.ORDERS) if (order.id().equals(note.order)) {
                long minutes=elapsed/1200;
                String when=minutes==0?"Just now":minutes==1?"A minute ago":minutes+" minutes ago";
                result.add(when+"  /  "+order.patron()+" received "+note.count+" "+order.itemType().getDefaultInstance().getHoverName().getString()+".");
                break;
            }
        }
        return List.copyOf(result);
    }

    public record Entry(int slot,String name,String trade,BlockPos work,int opens,int closes) {
        public String hours(long clock) {
            if (opens<0) return trade.contains("Watch")?"On watch around the clock":"Daytime post";
            return (TownRoutine.open(opens,closes,clock)?"Open":"Closed")+"   "+TownRoutine.clock(opens)+" – "+TownRoutine.clock(closes);
        }
    }

    public record View(int selected,boolean placed,List<Entry> people,List<String> news) implements CustomPacketPayload {
        public static final Type<View> TYPE=new Type<>(Jugcraft.id("market_directory"));
        public static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.ofMember(View::write,View::read);
        @Override public Type<View> type() { return TYPE; }
        private void write(RegistryFriendlyByteBuf b) {
            b.writeVarInt(selected);
            b.writeBoolean(placed);
            b.writeVarInt(people.size());
            for (var p:people) {
                var buf=b;
                buf.writeVarInt(p.slot);
                buf.writeUtf(p.name,96);
                buf.writeUtf(p.trade,96);
                buf.writeBlockPos(p.work);
                buf.writeVarInt(p.opens);
                buf.writeVarInt(p.closes);
            }
            b.writeVarInt(news.size());
            for (var line:news) b.writeUtf(line,256);
        }
        private static View read(RegistryFriendlyByteBuf b) {
            int selected=b.readVarInt();
            boolean placed=b.readBoolean();
            int count=b.readVarInt();
            if (count<1 || count>128) throw new IllegalArgumentException("Invalid resident count");
            List<Entry> people=new ArrayList<>(count);
            for (int i=0;i<count;i++) {
                int slot=b.readVarInt();
                if (!MarketNeighbors.ALL.containsKey(slot)) throw new IllegalArgumentException("Unknown resident");
                people.add(new Entry(slot,b.readUtf(96),b.readUtf(96),b.readBlockPos(),b.readVarInt(),b.readVarInt()));
            }
            int stories=b.readVarInt();
            if (stories<0 || stories>6) throw new IllegalArgumentException("Invalid delivery count");
            List<String> news=new ArrayList<>(stories);
            for (int i=0;i<stories;i++) news.add(b.readUtf(256));
            return new View(selected,placed,List.copyOf(people),List.copyOf(news));
        }
    }

    private static String job(int slot,String role) {
        if (slot<6) return new String[]{"East Gate Watch","South Gate Watch","West Gate Watch"}[slot/2];
        return switch (slot) {
            case 9 -> "Seasonal merchant";
            case 10 -> "Curios dealer";
            case 11 -> "Florist";
            case 15 -> "General merchant";
            case 48 -> "Ribbon merchant";
            default -> switch (role) {
                case "watch","guard" -> "Market Watch";
                case "vendor" -> "Market vendor";
                case "priest" -> "Parish priest";
                default -> Character.toUpperCase(role.charAt(0))+role.substring(1).replace('_',' ');
            };
        };
    }

    public static View snapshot(ServerPlayer reader,int selected) {
        var server=reader.level().getServer();
        var level=server.overworld();
        var state=TownState.get(level);
        var origin=state.origin();
        var town=TownData.get();
        var shops=TownShops.get();
        List<Entry> entries=new ArrayList<>();
        for (var n:MarketNeighbors.ALL.values()) {
            var place=town.spots.get(n.slot());
            var routine=town.routines.get(n.slot());
            var relative=routine!=null && routine.work()!=null ? routine.work() : place.pos();
            var work=origin==null?BlockPos.ZERO:origin.offset(relative);
            var shop=shops.shop(ShopMenu.counterId(place.role(),place.shop()));
            String name=n.name();
            if (origin!=null) {
                var id=state.townsperson(n.slot());
                if (id!=null && level.getEntity(id) instanceof Townsfolk t && MarketNeighbors.of(t)==n && t.hasCustomName())
                    name=t.getName().getString();
            }
            name=net.minecraft.util.StringUtil.truncateStringIfNecessary(name,96,true);
            entries.add(new Entry(n.slot(),name,job(n.slot(),routine==null?place.role():routine.job()),work,
                shop==null?-1:shop.opens(),shop==null?-1:shop.closes()));
        }
        entries.sort(Comparator.comparing(Entry::name,String.CASE_INSENSITIVE_ORDER));
        return new View(selected,origin!=null,List.copyOf(entries),headlines(Jugs.data(server),level.getGameTime()));
    }

    public static int open(ServerPlayer reader,int selected) {
        if (!ServerPlayNetworking.canSend(reader,View.TYPE)) return 0;
        if (selected<0) {
            var near=reader.level().getEntitiesOfClass(Townsfolk.class,reader.getBoundingBox().inflate(6),
                t->MarketNeighbors.of(t)!=null && !t.isSleeping());
            selected=near.stream().min(Comparator.comparingDouble(t->reader.distanceToSqr(t))).map(Townsfolk::spot).orElse(8);
        }
        ServerPlayNetworking.send(reader,snapshot(reader,selected));
        return 1;
    }

    static Component link(Townsfolk t) {
        if (MarketNeighbors.of(t)==null) return Component.empty();
        return Component.literal("  [Neighbors]").withStyle(s->s.withColor(ChatFormatting.AQUA)
            .withClickEvent(new ClickEvent.RunCommand("/neighbors "+t.spot())));
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(View.TYPE,View.CODEC);
        CommandRegistrationCallback.EVENT.register((d,a,e)->d.register(Commands.literal("neighbors")
            .executes(c->open(c.getSource().getPlayerOrException(),-1))
            .then(Commands.argument("slot",IntegerArgumentType.integer(0))
                .executes(c->open(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"slot"))))));
    }
}
