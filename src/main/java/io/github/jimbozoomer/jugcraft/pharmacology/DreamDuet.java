package io.github.jimbozoomer.jugcraft.pharmacology;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.*;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A private, untimed round. A second musician explicitly joins at the same stand.
 * Only a matching, current score accepts a key. No client supplies positions, partners or rewards. */
public final class DreamDuet {
    private DreamDuet() {}
    public static final int LENGTH=12;
    private static final int[] INTERVAL={0,2,4,7,9};
    public record Song(String name,String notes,int root,int tempo,Holder<SoundEvent> call,Holder<SoundEvent> reply) {
        public int key(int beat) { return notes.charAt(beat)-'0'; }
        public Holder<SoundEvent> sound(int beat) { return beat%2==0?call:reply; }
        public float pitch(int beat) { return (float)Math.pow(2,(root+INTERVAL[key(beat)])/12.0); }
        public int delay(int beat) { return tempo+(beat%4==3?tempo/2:0); }
    }
    public static final List<Song> SONGS=List.of(
            new Song("wren","023243213210",-4,6,SoundEvents.NOTE_BLOCK_FLUTE,SoundEvents.NOTE_BLOCK_HARP),
            new Song("ferry","030241320310",-9,10,SoundEvents.NOTE_BLOCK_BASS,SoundEvents.NOTE_BLOCK_CHIME),
            new Song("carousel","243424320120",-2,5,SoundEvents.NOTE_BLOCK_BELL,SoundEvents.NOTE_BLOCK_BANJO),
            new Song("snowdrop","432312032100",-1,11,SoundEvents.NOTE_BLOCK_CHIME,SoundEvents.NOTE_BLOCK_HARP),
            new Song("orchard","012024343120",-7,7,SoundEvents.NOTE_BLOCK_GUITAR,SoundEvents.NOTE_BLOCK_XYLOPHONE),
            new Song("orrery","041320431420",-6,8,SoundEvents.NOTE_BLOCK_PLING,SoundEvents.NOTE_BLOCK_HARP));
    public static Block desk;
    public static Block box(int n) { return DreamWorkshop.blocks.get(SONGS.get(n).name()+"_music_box"); }

    public static final int CLOSE=-1,CHOOSE=0,WAIT=1,LEAD=2,ANSWER=3,ECHO=4,LEARNT=5;
    public static final int LEAVE=0,SOLO=1,OFFER=2,JOIN=3,KEY=4,PRINT=5,BACK=6;
    public record Input(long id,long ticket,int action,int value) implements CustomPacketPayload {
        public static final Type<Input> TYPE=new Type<>(Jugcraft.id("duet_key"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Input> CODEC=StreamCodec.of(
                (b,v)->{b.writeLong(v.id);b.writeLong(v.ticket);b.writeVarInt(v.action);b.writeVarInt(v.value);},
                b->new Input(b.readLong(),b.readLong(),b.readVarInt(),b.readVarInt()));
        @Override public Type<Input> type() { return TYPE; }
    }
    public record Sheet(long id,long ticket,boolean open,int phase,int song,int step,int known,int invite,int notice)
            implements CustomPacketPayload {
        public static final Type<Sheet> TYPE=new Type<>(Jugcraft.id("duet_sheet"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Sheet> CODEC=StreamCodec.of(
                (b,v)->{
                    b.writeLong(v.id);b.writeLong(v.ticket);b.writeBoolean(v.open);
                    b.writeByte(v.phase);b.writeByte(v.song);b.writeByte(v.step);
                    b.writeByte(v.known);b.writeByte(v.invite);b.writeByte(v.notice);
                },b->new Sheet(b.readLong(),b.readLong(),b.readBoolean(),b.readByte(),b.readByte(),
                        b.readByte(),b.readByte(),b.readByte(),b.readByte()));
        @Override public Type<Sheet> type() { return TYPE; }
        public boolean myTurn() { return (phase==LEAD || phase==ECHO)?step%2==0:phase==ANSWER && step%2==1; }
        public Input input(int action,int value) { return new Input(id,ticket,action,value); }
    }
    private static final class Stand extends FacingDecorationBlock {
        Stand(Properties p) { super(p,new double[]{1,0,2,15,14,14}); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos at,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer p) open(p,at);
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state,ServerLevel l,BlockPos pos,boolean moved) {
            super.affectNeighborsAfterRemoval(state,l,pos,moved);
            if (l.dimension()==Level.OVERWORLD) for (var v:List.copyOf(active.values())) if (v.pos.equals(pos)) close(v);
        }
    }
    private static final Map<UUID,View> active=new HashMap<>();
    private static final Map<BlockPos,View> offers=new HashMap<>();
    private static long serial;
    private static final class View {
        final long id=++serial;
        final ServerPlayer p;
        final BlockPos pos;
        long ticket,offerId,deadline;
        int phase=CHOOSE,song,step;
        int notice;
        @Nullable View partner;
        View(ServerPlayer p,BlockPos at) { this.p=p;pos=at.immutable(); }
        boolean live() { return active.get(p.getUUID())==this; }
        boolean ready() {
            return live() && !p.isRemoved() && JugcraftConfig.isFeatureEnabled("agriculture") && DreamStudies.available(p)
                    && p.mayBuild() && p.level().hasChunkAt(pos) && p.level().getBlockState(pos).is(desk)
                    && DreamWorkshop.reach(p,pos) && Authority.mayChange(p.level(),p,pos) && !DreamStudies.folio(p).isEmpty();
        }
        Sheet sheet(boolean open) {
            View offer=offers.get(pos);
            return new Sheet(id,ticket,open,phase,song,step,ReverieIndex.songs(DreamStudies.folio(p)),
                    offer==null || offer==this?-1:offer.song,notice);
        }
        void send(boolean open) {
            var offer=offers.get(pos);
            offerId=offer==null?0:offer.id;
            ticket=++serial;
            if (!p.isRemoved() && ServerPlayNetworking.canSend(p,Sheet.TYPE)) ServerPlayNetworking.send(p,sheet(open));
        }
        void hear(int note) {
            var music=SONGS.get(song);
            p.connection.send(new ClientboundSoundPacket(music.sound(note),SoundSource.BLOCKS,p.getX(),p.getEyeY(),p.getZ(),
                    .77F,music.pitch(note),p.getRandom().nextLong()));
        }
    }
    static void register() {
        desk=DreamWorkshop.block("duet_stand",Blocks.SPRUCE_PLANKS,5,Stand::new);
        for (int i=0;i<SONGS.size();i++) {
            int n=i;
            DreamWorkshop.block(SONGS.get(i).name()+"_music_box",Blocks.SPRUCE_PLANKS,0,p->new MusicBox(p,n));
        }
        PayloadTypeRegistry.clientboundPlay().register(Sheet.TYPE,Sheet.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Input.TYPE,Input.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Input.TYPE,(v,c)->press(c.player(),v));
        ServerTickEvents.END_SERVER_TICK.register(DreamDuet::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->detach(h.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{active.clear();offers.clear();});
    }
    private static void refresh(BlockPos at) {
        for (var v:active.values()) if (v.phase==CHOOSE && v.pos.equals(at)) v.send(false);
    }
    private static void detach(ServerPlayer p) {
        var old=active.get(p.getUUID());
        if (old!=null && old.p==p) close(old);
    }
    private static void close(View v) {
        if (!active.remove(v.p.getUUID(),v)) return;
        var partner=v.partner;
        v.partner=null;
        v.phase=CLOSE;
        boolean removed=offers.remove(v.pos,v);
        v.send(false);
        if (partner!=null) close(partner);
        if (removed) refresh(v.pos);
    }
    private static void open(ServerPlayer p,BlockPos at) {
        if (!RateGate.allow(p,"duet_open",3)) return;
        var previous=active.get(p.getUUID());
        if (previous!=null) close(previous);
        if (DreamStudies.folio(p).isEmpty()) { DreamWorkshop.say(p,"folio");return; }
        var v=new View(p,at);
        active.put(p.getUUID(),v);
        if (!v.ready()) { close(v);DreamWorkshop.say(p,"place");return; }
        v.send(true);
    }
    public static @Nullable Sheet current(ServerPlayer p) {
        var v=active.get(p.getUUID());
        return v==null || v.p!=p?null:v.sheet(false);
    }

    private static void tick(MinecraftServer server) {
        if (active.isEmpty()) return;
        long now=server.getTickCount();
        for (var v:List.copyOf(active.values())) {
            if (!v.live()) continue;
            if (now%20==0 && !v.ready()) { close(v);continue; }
            if (v.phase==WAIT && now>=v.deadline) {
                offers.remove(v.pos,v);
                v.phase=CHOOSE;
                refresh(v.pos);
            } else if (v.phase==ECHO && v.step%2==1 && now>=v.deadline) {
                if (v.ready()) advance(v,now);
                else close(v);
            }
        }
    }
    public static void press(ServerPlayer p,Input in) {
        var v=active.get(p.getUUID());
        if (v==null || v.p!=p || v.id!=in.id) return;
        if (in.action==LEAVE) { close(v);return; }
        if (v.ticket!=in.ticket || !RateGate.allow(p,"duet_key",2)) return;
        if (!v.ready() || v.partner!=null && !v.partner.ready()) { close(v);return; }
        long now=p.level().getServer().getTickCount();
        if (in.action==BACK) {
            if (v.partner!=null) { close(v);return; }
            boolean removed=offers.remove(v.pos,v);
            v.phase=CHOOSE;v.step=0;v.notice=0;
            if (removed) refresh(v.pos); else v.send(false);
            return;
        }
        if (v.phase==LEAD || v.phase==ANSWER || v.phase==ECHO) {
            if (in.action!=KEY || !v.sheet(false).myTurn() || in.value<0 || in.value>4) return;
            if (SONGS.get(v.song).key(v.step)!=in.value) {
                v.notice=1;
                v.send(false);
            } else advance(v,now);
            return;
        }
        if (v.phase!=CHOOSE && v.phase!=LEARNT) return;
        if (in.value<0 || in.value>=SONGS.size()) return;
        if (in.action==PRINT) {
            if ((ReverieIndex.songs(DreamStudies.folio(p))&(1<<in.value))==0) return;
            v.notice=print(p,in.value);
            v.send(false);
            return;
        }
        if (v.phase!=CHOOSE) return;
        v.notice=0;
        if (in.action==JOIN) {
            var host=offers.get(v.pos);
            if (host==null || host==v || host.id!=v.offerId || host.song!=in.value || host.phase!=WAIT) return;
            if (!host.ready()) { close(host);return; }
            offers.remove(v.pos,host);
            host.partner=v;v.partner=host;
            host.phase=LEAD;v.phase=ANSWER;v.song=host.song;
            host.send(false);v.send(false);
            refresh(v.pos);
            return;
        }
        if (in.action!=OFFER && in.action!=SOLO) return;
        if (PsychedelicPharmacy.sight(p)<1) { v.notice=2;v.send(false);return; }
        v.song=in.value;
        if (in.action==OFFER) {
            if (offers.putIfAbsent(v.pos,v)!=null) { v.send(false);return; }
            v.phase=WAIT;v.deadline=now+2400;
            refresh(v.pos);
        } else v.phase=ECHO;
        v.send(false);
    }
    private static void advance(View v,long now) {
        int note=v.step;
        var pair=v.partner;
        for (var player:pair==null?List.of(v):List.of(v,pair)) {
            player.hear(note);
            player.step=note+1;
            player.notice=0;
            if (player.step==LENGTH) {
                ReverieIndex.teach(DreamStudies.folio(player.p),v.song);
                player.p.getInventory().setChanged();
                player.phase=LEARNT;player.partner=null;
            } else if (player.phase==ECHO) player.deadline=now+SONGS.get(v.song).delay(note);
            player.send(false);
        }
    }
    private static int print(ServerPlayer p,int song) {
        var canvas=PsychedelicPharmacy.item("study_canvas");
        var stack=p.getOffhandItem();
        if (!stack.is(canvas)) for (int i=0;i<36;i++) {
            stack=p.getInventory().getItem(i);
            if (stack.is(canvas)) break;
        }
        if (!stack.is(canvas)) return 3;
        var reward=new ItemStack(box(song));
        if (!DreamWorkshop.room(p,reward)) return 4;
        DreamWorkshop.deliver(p,reward,stack);
        return 5;
    }
}
