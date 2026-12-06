package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.server.ServerUtilities;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Bind each edit to the exact saved draft displayed. Never apply a stale gate number after a second builder edits. */
public final class RaceEditor {
    public enum Action { APPEND,LEFT,RIGHT,MOVE,INSERT,START,FLIP,REMOVE,LOWER,RAISE,BOUNDS,MODE,LESS,MORE,PUBLISH }
    public record Page(long ticket,RacePreview survey,int gate) implements CustomPacketPayload {
        public static final Type<Page> TYPE=new Type<>(Jugcraft.id("ice_course_editor"));
        static final StreamCodec<RegistryFriendlyByteBuf,Page> CODEC=StreamCodec.of((b,v)->{
            b.writeLong(v.ticket);RacePreview.CODEC.encode(b,v.survey);b.writeVarInt(v.gate);
        },b->new Page(b.readLong(),RacePreview.CODEC.decode(b),b.readVarInt()));
        @Override public Type<Page> type() { return TYPE; }
    }
    public record Change(long ticket,int gate,Action action) implements CustomPacketPayload {
        static final Type<Change> TYPE=new Type<>(Jugcraft.id("ice_course_edit"));
        static final StreamCodec<RegistryFriendlyByteBuf,Change> CODEC=StreamCodec.of((b,v)->{
            b.writeLong(v.ticket);b.writeVarInt(v.gate);b.writeEnum(v.action);
        },b->new Change(b.readLong(),b.readVarInt(),b.readEnum(Action.class)));
        @Override public Type<Change> type() { return TYPE; }
    }
    private static final Map<UUID,Page> sessions=new HashMap<>();
    private static long sequence;
    private RaceEditor() {}
    static void clear(UUID id) { sessions.remove(id); }
    static void clearAll() { sessions.clear(); }
    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Page.TYPE,Page.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Change.TYPE,Change.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Change.TYPE,(change,ctx)->apply(ctx.player(),change));
    }

    static int open(ServerPlayer p,String id,int index) {
        if (!ServerUtilities.op(p.createCommandSourceStack())) return 0;
        var c=RaceBook.get(p.level().getServer()).drafts.get(id);
        if (c==null || !RaceCourses.dimension(p).equals(c.dimension())) {
            RaceCourses.say(p,"Select a draft here with /icerace edit <id> or create one with /icerace create <id>.");
            return 0;
        }
        if (index<0) {
            double nearest=Double.POSITIVE_INFINITY;
            for (int i=0;i<c.gates().size();i++) {
                double d=c.gates().get(i).middle().distanceToSqr(p.position());
                if (d<nearest) { nearest=d;index=i; }
            }
        }
        var page=new Page(++sequence,new RacePreview(id,c,Optional.empty()),Math.max(0,Math.min(index,c.gates().size()-1)));
        sessions.put(p.getUUID(),page);
        RaceSurvey.show(p,id,true);
        ServerPlayNetworking.send(p,page);
        return 1;
    }

    private static void apply(ServerPlayer p,Change change) {
        Page page=sessions.get(p.getUUID());
        if (page==null || page.ticket()!=change.ticket || !ServerUtilities.op(p.createCommandSourceStack())) return;
        sessions.remove(p.getUUID());
        String id=page.survey.id();
        var c=RaceBook.get(p.level().getServer()).drafts.get(id);
        if (c==null || c!=page.survey.course() || !RaceCourses.dimension(p).equals(c.dimension())) {
            RaceCourses.say(p,"Draft changed. Reopen the editor before making another change.");
            return;
        }
        int i=change.gate;
        if (i<0 || i>=Math.max(1,c.gates().size())) return;
        int number=0;
        double height=0;
        String action;
        switch(change.action) {
            case APPEND -> action="wand";
            case BOUNDS -> action="bounds";
            case MODE -> action=c.loop()?"sprint":"loop";
            case LESS,MORE -> {
                if (!c.loop()) return;
                action="laps";number=Math.clamp(c.laps()+(change.action==Action.MORE?1:-1),1,99);
            }
            case PUBLISH -> action="publish";
            default -> {
                if (c.gates().isEmpty()) return;
                number=i+1;
                action=change.action.name().toLowerCase(java.util.Locale.ROOT);
                if (change.action==Action.LOWER || change.action==Action.RAISE) {
                    action="height";
                    height=Math.clamp(c.gates().get(i).height()+(change.action==Action.RAISE?.5:-.5),.5,32);
                }
            }
        }
        RaceSurvey.command(p,action,id,number,height,!c.bounded());
        switch(change.action) {
            case APPEND,LEFT,RIGHT,MOVE,INSERT,PUBLISH -> {}
            default -> open(p,id,change.action==Action.START?0:i);
        }
    }
}
