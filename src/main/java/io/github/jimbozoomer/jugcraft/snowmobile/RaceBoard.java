package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Read-only board. Send ten places and the reader's own standing in each class. */
public final class RaceBoard {
    public static final List<String> CLASSES=List.of("Boat","Chest boat","50 cc","100 cc","150 cc","Other");
    public record Row(int rank,String name,long time,boolean mine) {}
    public record Table(int total,List<Row> rows,Row personal) {}
    public record View(String edition,String summary,int selected,List<Table> tables) implements CustomPacketPayload {
        public static final Type<View> TYPE=new Type<>(Jugcraft.id("ice_race_board"));
        private static void writeRow(RegistryFriendlyByteBuf b,Row r) {
            b.writeVarInt(r.rank); b.writeUtf(r.name,32); b.writeVarLong(r.time); b.writeBoolean(r.mine);
        }
        private static Row readRow(RegistryFriendlyByteBuf b) {
            return new Row(b.readVarInt(),b.readUtf(32),b.readVarLong(),b.readBoolean());
        }
        private void write(RegistryFriendlyByteBuf b) {
            b.writeUtf(edition,48); b.writeUtf(summary,96); b.writeVarInt(selected);
            for (var t:tables) {
                b.writeVarInt(t.total); b.writeVarInt(t.rows.size());
                for (var r:t.rows) writeRow(b,r);
                writeRow(b,t.personal);
            }
        }
        private static View read(RegistryFriendlyByteBuf b) {
            String id=b.readUtf(48), summary=b.readUtf(96);
            int selected=b.readVarInt();
            List<Table> tables=new ArrayList<>();
            for (String ignored:CLASSES) {
                int total=b.readVarInt(), count=b.readVarInt();
                if (count<0 || count>10) throw new IllegalArgumentException("Race board row count");
                List<Row> rows=new ArrayList<>();
                for (int i=0;i<count;i++) rows.add(readRow(b));
                tables.add(new Table(total,rows,readRow(b)));
            }
            return new View(id,summary,Math.clamp(selected,0,CLASSES.size()-1),tables);
        }
        static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.ofMember(View::write,View::read);
        @Override public Type<View> type() { return TYPE; }
    }

    private RaceBoard() {}
    static void register() { PayloadTypeRegistry.clientboundPlay().register(View.TYPE,View.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RacePreview.TYPE,RacePreview.CODEC); }

    static Table table(List<RaceBook.Best> scores,String uuid) {
        List<Row> rows=new ArrayList<>();
        Row personal=new Row(0,"",0,false);
        int rank=0;
        long previous=-1;
        for (int i=0;i<scores.size();i++) {
            var best=scores.get(i);
            if (best.time()!=previous) rank=i+1;
            previous=best.time();
            boolean mine=best.uuid().equals(uuid);
            if (i<10 || mine) {
                Row row=new Row(rank,best.name(),best.time(),mine);
                if (i<10) rows.add(row);
                if (mine) personal=row;
            }
            if (i>=9 && personal.rank()!=0) break;
        }
        return new Table(scores.size(),rows,personal);
    }

    static void open(ServerPlayer p,RaceBook book,String edition) {
        var course=book.editions.get(edition);
        if (course==null) { RaceCourses.say(p,"That course edition has no published board."); return; }
        List<Table> tables=new ArrayList<>();
        int selected=0;
        for (String type:CLASSES) {
            var t=table(book.scores(edition,type),p.getUUID().toString());
            if (t.total()>0 && (tables.isEmpty() || tables.get(selected).total()==0)) selected=tables.size();
            tables.add(t);
        }
        int riding=CLASSES.indexOf(RaceCourses.category(p));
        if (riding>=0) selected=riding;
        ServerPlayNetworking.send(p,new View(edition,RaceCourses.summary(course),selected,tables));
    }
}
