package io.github.jimbozoomer.jugcraft.clockwork;

import static io.github.jimbozoomer.jugcraft.world.VisitorLanding.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.clockwork.HourKeeper.Court;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** An audience belongs to one visitor. No shared key state, timers or notes to overhear. */
public final class Hours {
    private Hours() {}
    static final List<String> KEYS=List.of("chord_i","chord_ii","chord_iii");
    static final List<String> BOXES=List.of("vesper_box","looking_glass_box","unwound_box","thirteenth_box");
    static final List<String> INLAYS=List.of("bell_lace","mirror_knot","royal_maze","open_eye");
    static final List<String> GLASS=List.of("ember_glass","lagoon_glass","violet_glass","eclipse_glass");
    private static final String[] ROMAN={"","I","II","III"};
    private static final Score EMPTY=new Score(0,0,0,0,0);
    public record Score(int west,int east,int hour,int solved,int paid) {
        public static final Codec<Score> CODEC=RecordCodecBuilder.create(i->i.group(
                Codec.intRange(0,3).fieldOf("west").forGetter(Score::west),
                Codec.intRange(0,3).fieldOf("east").forGetter(Score::east),
                Codec.intRange(0,12).fieldOf("hour").forGetter(Score::hour),
                Codec.intRange(0,7).fieldOf("solved").forGetter(Score::solved),
                Codec.intRange(0,15).fieldOf("paid").forGetter(Score::paid)).apply(i,Score::new));
        public boolean done(Court court) { return (solved & 1<<court.ordinal())!=0; }
        public int owing() { return (solved==7?15:solved) & ~paid; }
        public int count(Court c) { return c==Court.VESPER?west:east; }
        Score paid(int bit) { return new Score(west,east,hour,solved,paid|bit); }
        public Score play(UUID id,Court c,int key) {
            if (key<1 || key>3 || done(c)) return this;
            int win=solved | 1<<c.ordinal();
            if (c==Court.UNWOUND) {
                if (key==3) return hour==target(id) ? new Score(west,east,hour,win,paid) : this;
                return new Score(west,east,(hour+(key==1?1:4))%13,solved,paid);
            }
            int n=melody(id,c)[count(c)]==key?count(c)+1:0;
            return new Score(c==Court.VESPER?n:west,c==Court.LOOKING_GLASS?n:east,hour,n==3?win:solved,paid);
        }
    }
    private static AttachmentType<Score> scores;
    private static final Map<ServerPlayer,Song> songs=new WeakHashMap<>();
    private record Song(int start,int[] notes,Holder<SoundEvent> voice) {}

    static void register() {
        scores=AttachmentRegistry.<Score>builder().persistent(Score.CODEC).copyOnDeath()
                .syncWith(StreamCodec.composite(ByteBufCodecs.VAR_INT,Score::west,ByteBufCodecs.VAR_INT,Score::east,
                        ByteBufCodecs.VAR_INT,Score::hour,ByteBufCodecs.VAR_INT,Score::solved,
                        ByteBufCodecs.VAR_INT,Score::paid,Score::new),AttachmentSyncPredicate.targetOnly())
                .buildAndRegister(Jugcraft.id("thirteenth_hour"));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            var world=server.getLevel(Clockwork.REALM);
            if (world==null) return;
            HourHall.advance(world);
            Workshop.advance(world);
            int t=server.getTickCount();
            if (t%20==0 && world.players().stream().anyMatch(p->below(p.position()))) HourKeeper.attend(world);
            songs.entrySet().removeIf(e->{
                var p=e.getKey();
                var song=e.getValue();
                int age=t-song.start;
                if (p.isRemoved() || p.level()!=world || age<0 || age>=song.notes.length*9) return true;
                if (age%9==0) sound(p,song.voice,song.notes[age/9]);
                return false;
            });
        });
    }

    public static Score score(Player p) {
        var s=p.getAttached(scores);
        return s==null?EMPTY:s;
    }
    public static boolean below(Vec3 feet) { return HourHall.within(feet); }
    public static Court nearby(Vec3 feet) {
        for (var c:Court.values()) if (feet.distanceToSqr(Vec3.atCenterOf(c.key(2)))<81) return c;
        return null;
    }
    public static Component text(String key,Object... args) {
        return Component.translatable("message.jugcraft.hours."+key,args);
    }
    static void tell(ServerPlayer p,String key,Object... args) { p.sendSystemMessage(text(key,args)); }

    public static int target(UUID id) { return 6+Math.floorMod(id.hashCode(),7); }
    public static int[] clue(UUID id,Court c) {
        var r=new Random(id.getMostSignificantBits()^id.getLeastSignificantBits()^c.ordinal());
        int first=1+r.nextInt(3), second=1+(first+r.nextInt(2))%3;
        // Never hand out a mirror phrase whose reflected sequence is identical to the clue.
        int last=1+r.nextInt(3);
        if (second==2 && last==4-first) last=first;
        return new int[]{first,second,last};
    }
    public static int[] melody(UUID id,Court c) {
        var a=clue(id,c);
        return c==Court.LOOKING_GLASS?new int[]{4-a[2],4-a[1],4-a[0]}:a;
    }
    public static String phrase(UUID id,Court c) {
        int[] a=clue(id,c);
        return ROMAN[a[0]]+"   "+ROMAN[a[1]]+"   "+ROMAN[a[2]];
    }
    public static Component hint(Player p,Court c) {
        var s=score(p);
        if (s.done(c)) return text("solved",Clockwork.BLOCKS.get(BOXES.get(c.ordinal())).getName());
        return switch(c) {
            case VESPER -> text("echo",phrase(p.getUUID(),c),s.west);
            case LOOKING_GLASS -> text("mirror",phrase(p.getUUID(),c),s.east);
            case UNWOUND -> text("king",s.hour,target(p.getUUID()));
        };
    }
    static void status(ServerPlayer p) {
        for (var c:Court.values()) tell(p,"court",c.type.getDescription(),hint(p,c));
        if (score(p).owing()!=0) tell(p,"pending");
    }

    static int claim(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || Authority.isStandIn(p)) return 0;
        int count=0;
        for (int i=0;i<BOXES.size();i++) {
            int bit=1<<i;
            var s=score(p);
            if ((s.owing()&bit)==0) continue;
            var stack=new ItemStack(Clockwork.BLOCKS.get(BOXES.get(i)));
            var name=stack.getHoverName();
            // Vanilla creative add can report success after discarding overflow.
            var bag=p.getInventory();
            if ((bag.getFreeSlot()<0 && bag.getSlotWithRemainingSpace(stack)<0) || !bag.add(stack)) {
                tell(p,"pending");
                break;
            }
            p.setAttached(scores,s.paid(bit));
            tell(p,"gift",name);
            count++;
        }
        return count;
    }

    private static void sound(ServerPlayer p,Holder<SoundEvent> voice,int note) {
        p.connection.send(new ClientboundSoundPacket(voice,SoundSource.BLOCKS,p.getX(),p.getEyeY(),p.getZ(),
                .61F,pitch(note),p.getRandom().nextLong()));
    }
    static float pitch(int note) { return (float)Math.pow(2,note/12.0); }
    private static final int[] TONES={0,-5,0,4};
    private static void play(ServerPlayer p,Court c,int key) {
        var old=score(p);
        var id=p.getUUID();
        Holder<SoundEvent> voice=switch(c) {
            case VESPER -> SoundEvents.NOTE_BLOCK_BELL;
            case LOOKING_GLASS -> SoundEvents.NOTE_BLOCK_CHIME;
            case UNWOUND -> SoundEvents.NOTE_BLOCK_PLING;
        };
        int now=p.level().getServer().getTickCount();
        if (p.isShiftKeyDown()) {
            tell(p,"court",c.type.getDescription(),hint(p,c));
            int[] notes=c==Court.UNWOUND?new int[]{old.hour-6,target(id)-6}:
                    Arrays.stream(clue(id,c)).map(i->TONES[i]).toArray();
            songs.put(p,new Song(now,notes,voice));
            return;
        }
        songs.remove(p);
        sound(p,voice,TONES[key]);
        var next=old.play(id,c,key);
        if (!next.equals(old)) p.setAttached(scores,next);
        if (!old.done(c) && next.done(c)) {
            tell(p,"bow",c.type.getDescription());
            if (next.solved==7) tell(p,"complete");
            songs.put(p,new Song(now,next.solved==7?new int[]{-12,-5,0,4,7,12}:new int[]{0,4,7},voice));
            claim(p);
        } else if (!old.done(c) && (c==Court.UNWOUND?key==3:next.count(c)==0)) {
            p.sendOverlayMessage(text("miss",hint(p,c)));
        } else p.sendOverlayMessage(hint(p,c));
    }

    static boolean waiting(ServerPlayer p) {
        return MeridianVisits.visiting(p) && MeridianMarket.within(p.position()) && !Authority.isStandIn(p)
                && !p.isPassenger() && !p.isVehicle() && p.distanceToSqr(Vec3.atCenterOf(HourHall.MARKET_GATE))<64;
    }
    static void arrive(ServerPlayer p) {
        if (!waiting(p)) return;
        if (!safe(p.level(),p,HourHall.ARRIVAL) || !move(p,p.level(),HourHall.ARRIVAL,180,0)) {
            tell(p,"blocked");
            return;
        }
        tell(p,"welcome");
        sound(p,SoundEvents.NOTE_BLOCK_DIDGERIDOO,-9);
    }
    static int market(ServerPlayer p) {
        if (!MeridianVisits.visiting(p) || !(below(p.position()) || Workshop.within(p.position())) || !MeridianMarket.prepare(p.level())
                || !safe(p.level(),p,MeridianMarket.ARRIVAL)
                || !move(p,p.level(),MeridianMarket.ARRIVAL,180,0)) return 0;
        tell(p,"back");
        return 1;
    }
    static InteractionResult use(ServerPlayer p,BlockPos pos) {
        if (!MeridianVisits.visiting(p) || Authority.isStandIn(p) || !p.isWithinBlockInteractionRange(pos,0))
            return InteractionResult.FAIL;
        var hit=p.level().clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(pos),
                ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        if (hit.getType()!=HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) return InteractionResult.FAIL;
        var state=p.level().getBlockState(pos);
        if (pos.equals(HourHall.MARKET_GATE) && state.is(Clockwork.BLOCKS.get("dial")) && waiting(p)) {
            HourHall.request(p);
            return InteractionResult.SUCCESS;
        }
        if (pos.equals(HourHall.GATE) && state.is(Clockwork.BLOCKS.get("dial"))) {
            if (p.isShiftKeyDown()) {
                Workshop.request(p);
                return InteractionResult.SUCCESS;
            }
            return market(p)==1?InteractionResult.SUCCESS:InteractionResult.FAIL;
        }
        if (below(p.position())) for (var c:Court.values()) for (int k=1;k<=3;k++)
            if (pos.equals(c.key(k)) && state.is(Clockwork.BLOCKS.get(KEYS.get(k-1)))) {
                play(p,c,k);
                return InteractionResult.SUCCESS;
            }
        return InteractionResult.FAIL;
    }
}
