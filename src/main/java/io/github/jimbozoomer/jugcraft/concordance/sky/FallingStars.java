package io.github.jimbozoomer.jugcraft.concordance.sky;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A short shared sight in the sky and a personal field collection. Nothing falls into terrain. */
public final class FallingStars {
    private FallingStars() {}

    /** The stored bit and the phase are the same. Append-only save order. */
    public enum Shower {
        CROWN("crown","Sun Crown","A golden fan of flat crystals, warm even on snow.",0xffefbd58),
        PETAL("petal","Rose Flurry","Rose quartz petals wrapped around a dark core.",0xfff596b5),
        SAIL("sail","Azure Sail","Two tall, translucent fins catch the light like sails.",0xff67bcff),
        PINE("pine","Aurora Pines","A northern forest in miniature, striped with jade.",0xff58dbad),
        ECLIPSE("eclipse","Violet Eclipse","A shard of night with a broken halo of violet light.",0xffb993fe),
        EMBER("ember","Ember Trail","Orange flecks shine through a split in the outer crust.",0xffff8858),
        DRIFT("drift","Silver Drift","Pale needles radiate from a cold silver center.",0xffd8efff),
        TWIN("twin","Twin Lanterns","Two stones, one blue and one rose, fell together.",0xff8ce4f0);

        public final String id,title,description;
        public final int tint;
        Shower(String id,String title,String description,int tint) {
            this.id=id; this.title=title; this.description=description; this.tint=tint;
        }
        public int bit() { return 1<<ordinal(); }
        public ItemStack sample() { return stack("sample_"+id,1); }
    }

    public static Shower shower(long time) { return Shower.values()[Calendar.moonPhase(time)]; }
    public static ItemStack stack(String name,int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("starfall_"+name)),count);
    }
    public record Album(long last,int mask) {
        public static final Album EMPTY=new Album(Long.MIN_VALUE,0);
        private static final Codec<Album> CODEC=RecordCodecBuilder.create(i->i.group(
                Codec.LONG.fieldOf("last").forGetter(Album::last),
                Codec.intRange(0,255).fieldOf("samples").forGetter(Album::mask)).apply(i,Album::new));
        public boolean found(Shower s) { return (mask&s.bit())!=0; }
        public boolean collected(long time) { return last>=Calendar.day(time); }
    }
    private static final AttachmentType<Album> ALBUM=AttachmentRegistry.<Album>builder()
            .persistent(Saved.versioned("starfall_album",Album.CODEC)).copyOnDeath()
            .buildAndRegister(Jugcraft.id("starfall_album"));
    public static Album album(ServerPlayer p) { return p.getAttachedOrElse(ALBUM,Album.EMPTY); }

    public record Forecast(BlockPos tray,long time,int mask,int comets,String reason) implements CustomPacketPayload {
        public static final Type<Forecast> TYPE=new Type<>(Jugcraft.id("starfall_chart"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Forecast> CODEC=StreamCodec.composite(
                BlockPos.STREAM_CODEC,Forecast::tray,ByteBufCodecs.VAR_LONG,Forecast::time,ByteBufCodecs.VAR_INT,Forecast::mask,
                ByteBufCodecs.VAR_INT,Forecast::comets,ByteBufCodecs.STRING_UTF8,Forecast::reason,Forecast::new);
        @Override public Type<Forecast> type() { return TYPE; }
        public long time(int offset) { return time+(long)offset*Calendar.DAY; }
        public boolean bonus(int offset) { return (comets&(1<<offset))!=0; }
    }
    public record Watch(BlockPos tray,long day) implements CustomPacketPayload {
        public static final Type<Watch> TYPE=new Type<>(Jugcraft.id("watch_starfall"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Watch> CODEC=StreamCodec.composite(
                BlockPos.STREAM_CODEC,Watch::tray,ByteBufCodecs.VAR_LONG,Watch::day,Watch::new);
        @Override public Type<Watch> type() { return TYPE; }
    }

    private static final int LENGTH=100;
    private record Fall(ServerPlayer observer,BlockPos tray,long day,int start,Vec3 origin,boolean bonus) {}
    // Only active watches tick. Nothing is reserved or spent until the last server tick.
    private static final Map<UUID,Fall> ACTIVE=new HashMap<>();

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Forecast.TYPE,Forecast.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Watch.TYPE,Watch.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Watch.TYPE,(request,ctx)->begin(ctx.player(),request));
        ServerTickEvents.END_SERVER_TICK.register(FallingStars::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->ACTIVE.clear());
    }
    public static void show(ServerPlayer p,BlockPos tray) {
        if(!RateGate.allow(p,"starfall_open",3)) return;
        var chart=NightLetters.chart(p);
        String reason=p.level().getBlockState(tray).is(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("starfall_orrery")))
                ? "Begin a watch at an outdoor Starfall Basin." : ACTIVE.containsKey(p.getUUID())?"Already watching. Stay near the basin.":check(p,tray,chart.time(),true);
        if(ServerPlayNetworking.canSend(p,Forecast.TYPE))
            ServerPlayNetworking.send(p,new Forecast(tray,chart.time(),album(p).mask(),chart.comets(),reason));
    }
    private static String check(ServerPlayer p,BlockPos pos,long time,boolean starting) {
        ServerLevel l=p.level();
        if(!Sky.enabled()) return "Celestial observations are disabled here.";
        if(!p.isAlive() || p.isSpectator() || l.dimension()!=Level.OVERWORLD) return "Watch outdoors in the Overworld.";
        if((starting?!p.isWithinBlockInteractionRange(pos,0):!pos.closerToCenterThan(p.position(),9)) || !l.hasChunkAt(pos)
                || !l.getBlockState(pos).is(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("starfall_basin"))))
            return "Stay within nine blocks of the basin.";
        if(!l.canSeeSky(pos.above()) || !l.getBlockState(pos.above()).isAir()) return "Leave open sky directly above the basin.";
        if(album(p).collected(time)) return "Already collected. Try the next new night.";
        if(!NightLetters.night(time)) return "Watch between 18:00 and dawn at 06:00.";
        return "";
    }
    private static void say(ServerPlayer p,String line) { p.sendOverlayMessage(Component.literal(line)); }

    public static boolean begin(ServerPlayer p,Watch request) {
        if(!RateGate.allow(p,"watch_starfall",6) || ACTIVE.containsKey(p.getUUID())) return false;
        long t=Sky.time(p.level());
        BlockPos pos=request.tray();
        if(Calendar.day(t)!=request.day()) { say(p,"Dawn changed the forecast. Open the basin again."); return false; }
        String reason=check(p,pos,t,true);
        if(!reason.isEmpty()) { say(p,reason); return false; }
        if(!(p.pick(p.blockInteractionRange(),1,false) instanceof BlockHitResult hit)
                || hit.getType()!=HitResult.Type.BLOCK || !pos.equals(hit.getBlockPos())) return false;
        // One streak per basin at once. Friends can watch together, then take their own turns.
        for(var other:ACTIVE.values()) if(other.tray.equals(pos)) { say(p,"This basin is catching a star. Try again in a moment."); return false; }
        Vec3 end=Vec3.atCenterOf(pos),look=end.subtract(p.position()).multiply(1,0,1).normalize();
        if(look.lengthSqr()<.1) look=new Vec3(1,0,0);
        // Drop steeply above the bowl so a roof behind a small terrace cannot hide the whole event.
        Vec3 origin=end.add(look.scale(1.3)).add(-look.z*7.5,11.5,look.x*7.5);
        ACTIVE.put(p.getUUID(),new Fall(p,pos,request.day(),p.level().getServer().getTickCount(),origin,
                NightLetters.reading(t)==NightLetters.Reading.COMET));
        say(p,"Look up and right above the basin. Stay nearby for five seconds.");
        sound(p.level(),pos,.65f);
        return true;
    }
    private static void sound(ServerLevel l,BlockPos pos,float pitch) {
        l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1.3f,pitch);
    }
    private static void tick(MinecraftServer server) {
        if(ACTIVE.isEmpty()) return;
        var it=ACTIVE.entrySet().iterator();
        while(it.hasNext()) {
            var entry=it.next();
            var f=entry.getValue();
            var p=server.getPlayerList().getPlayer(entry.getKey());
            if(p!=f.observer) { it.remove(); continue; }
            int age=server.getTickCount()-f.start;
            if(age%2!=0 && age<LENGTH) continue;
            var l=p.level();
            long t=Sky.time(l);
            String reason=check(p,f.tray,t,false);
            if(!reason.isEmpty() || Calendar.day(t)!=f.day) {
                say(p,reason.isEmpty()?"The sky changed. Try again tonight.":reason);
                it.remove();
                continue;
            }
            Vec3 end=Vec3.atCenterOf(f.tray).add(0,.28,0);
            if(age<LENGTH) {
                if(age==24 || age==62 || age==86) sound(l,f.tray,.64f+age*.009f);
                // Give the observer a second to look up. Substeps keep the streak continuous near the ground.
                var dust=new DustParticleOptions(shower(t).tint&0xffffff,1.38f);
                for(int i=0;i<3;i++) {
                    double u=Math.clamp((age+i*(2.0/3)-20)/(LENGTH-20.0),0,1);
                    double travel=u*u;
                    var point=f.origin.lerp(end,travel);
                    // A pale core, a ribbon in the specimen's color and occasional drifting sparks.
                    l.sendParticles(dust,point.x,point.y,point.z,2,.037,.037,.037,.002);
                    if(i==0)l.sendParticles(ParticleTypes.END_ROD,point.x,point.y,point.z,2,.031,.031,.031,.008);
                    if(age<20)break;
                }
                if(age>=76) {
                    double a=age*Math.PI/9;
                    l.sendParticles(dust,end.x+.43*Math.sin(a),end.y,end.z+.43*Math.cos(a),3,.025,.035,.025,.006);
                }
                continue;
            }
            it.remove();
            l.sendParticles(ParticleTypes.END_ROD,end.x,end.y,end.z,29,.22,.24,.22,.09);
            sound(l,f.tray,1.92f);
            award(p,t,f.bonus);
        }
    }
    private static void award(ServerPlayer p,long t,boolean bonus) {
        var old=album(p);
        var shower=shower(t);
        var next=new Album(Calendar.day(t),old.mask|shower.bit());
        p.setAttached(ALBUM,next);
        p.getInventory().placeItemBackInInventory(shower.sample(),net.minecraft.util.Prediction.SERVER_ONLY);
        p.getInventory().placeItemBackInInventory(stack("iron",bonus?8:4),net.minecraft.util.Prediction.SERVER_ONLY);
        p.getInventory().placeItemBackInInventory(stack("glass",bonus?8:4),net.minecraft.util.Prediction.SERVER_ONLY);
        boolean complete=old.mask!=255 && next.mask==255;
        if(complete)p.getInventory().placeItemBackInInventory(stack("orrery",1),net.minecraft.util.Prediction.SERVER_ONLY);
        p.sendSystemMessage(Component.literal(shower.title+"   /   "+Integer.bitCount(next.mask)+" of 8   /   "+
                (bonus?"Echo Comet doubled your materials.":"Star iron and sky glass recovered.")+
                (complete?"   Your Eight Nights Orrery is ready.":"")));
    }
}
