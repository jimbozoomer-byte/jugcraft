package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** The instrument is public. Playback, guesses and discoveries belong to the listener. */
public final class LunarChoir {
    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_BRICKS).strength(2,6);
    }
    public static final Block ASHLAR=block("choir_ashlar",stone(),Block::new);
    public static final Block PAVERS=block("choir_pavers",stone(),Block::new);
    public static final Block IVORY=block("lunaryan_ivory",stone(),Block::new);
    public static final Block INLAY=block("choir_inlay",stone().lightLevel(s->4),Block::new);
    public static final Block CROWN=block("choir_fresco",stone().lightLevel(s->6),Block::new);
    public static final Block LIGHT=block("bellmarket_star_glass",stone().lightLevel(s->15),Block::new);
    private static final String[] NAMES={"Tide","Star","Crescent"};
    private static final ChatFormatting[] COLORS={ChatFormatting.AQUA,ChatFormatting.GOLD,ChatFormatting.LIGHT_PURPLE};
    private static final float[] PITCH={.67f,1f,1.5f};
    public static final Block[] NOTES={note("tide",0),note("star",1),note("crescent",2)};
    public static final Block CANTOR=note("cantor",-1);
    public static final Block GIFT=block("bellmarket_reliquary",stone().noOcclusion().lightLevel(s->13),Gift::new);
    private static final Map<ServerPlayer,Song> listening=new WeakHashMap<>();

    private static Block note(String name,int id) {
        return block("choir_"+name,stone().noOcclusion().lightLevel(s->8),p->new Key(p,id));
    }
    static BlockPos key(BlockPos center,int i) { return center.offset((i-1)*3,0,0); }

    static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("choir_field"),ChoirField.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("wild_grove"),WildGrove.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (listening.isEmpty()) return;
            listening.entrySet().removeIf(entry -> entry.getKey().level().getServer()!=server ||
                    !entry.getValue().tick(entry.getKey()));
        });
        MoonDairy.register();
        LunarArchive.register();
        FieldPlates.register();
    }

    static final class Visits extends SavedData {
        private final Map<String,Set<Long>> sites=new HashMap<>();
        private static final Codec<Visits> CODEC=Codec.unboundedMap(Codec.STRING,Codec.LONG.listOf()).xmap(map->{
            Visits visits=new Visits();
            map.forEach((k,v)->visits.sites.put(k,new HashSet<>(v)));
            return visits;
        },visits->{
            Map<String,List<Long>> map=new TreeMap<>();
            visits.sites.forEach((k,v)->map.put(k,v.stream().sorted().toList()));
            return map;
        });
        private static final SavedDataType<Visits> TYPE=new SavedDataType<>(Jugcraft.id("choir_visits"),Visits::new,CODEC,null);
        static Visits of(ServerLevel w) { return w.getDataStorage().computeIfAbsent(TYPE); }
        boolean knows(ServerPlayer p,BlockPos c) {
            return sites.getOrDefault(p.getStringUUID(),Set.of()).contains(c.atY(0).asLong());
        }
        void mark(ServerPlayer p,BlockPos c) {
            sites.computeIfAbsent(p.getStringUUID(),k->new HashSet<>()).add(c.atY(0).asLong());
            setDirty();
        }
    }

    /** Held selenite points at a predicted site. No chunk loads, even across old terrain. */
    static final class Finder extends BlockItem {
        Finder(Block block,Item.Properties p) { super(block,p); }
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
            if (!level.dimension().equals(MOON)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) {
                if (p.isSecondaryUseActive()) {
                    MoonTown.bearing(p,LunarDistricts.Kind.BELL,false);
                    return InteractionResult.SUCCESS;
                }
                var visits=Visits.of(p.level());
                var here=p.blockPosition().atY(0);
                int rx=Math.floorDiv(here.getX(),ChoirField.SPAN),rz=Math.floorDiv(here.getZ(),ChoirField.SPAN);
                BlockPos nearest=null;
                for (int x=rx-2;x<=rx+2;x++) for (int z=rz-2;z<=rz+2;z++) {
                    BlockPos c=ChoirField.site(p.level().getSeed(),x,z);
                    if (!level.getWorldBorder().isWithinBounds(c) || visits.knows(p,c)) continue;
                    if (nearest==null || c.distSqr(here)<nearest.distSqr(here)) nearest=c;
                }
                if (nearest==null) tell(p,"farther");
                else {
                    tell(p,"bearing",nearest.getX(),nearest.getZ(),Math.round(Math.sqrt(nearest.distSqr(here))));
                    tone(p,nearest,1,false);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Key extends Block {
        private final int id;
        private static final VoxelShape SHAPE=Shapes.or(box(0,0,0,16,3,16),box(2,3,2,14,11,14),box(0,11,0,16,16,16));
        Key(BlockBehaviour.Properties props,int id) { super(props); this.id=id; }
        @Override protected VoxelShape getShape(BlockState state,BlockGetter w,BlockPos p,CollisionContext context) { return SHAPE; }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level w,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
            if(id<0 && w.getBlockState(pos.below()).is(LunarArchive.SEAL) && ShoreReply.fromMoonArchive(player,stack,pos))
                return InteractionResult.SUCCESS;
            if (id<0 && stack.is(SELENITE.asItem()) && w.getBlockState(pos.below()).is(LunarArchive.SEAL)) {
                if (player instanceof ServerPlayer p) LunarArchive.record(p,pos,stack);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos pos,Player player,BlockHitResult hit) {
            if (player instanceof ServerPlayer p && !p.isSpectator()) {
                if (id<0 && p.isSecondaryUseActive()) LunarArchive.lift(p,pos);
                else if (id<0 && LunarArchive.lower(p.level(),pos)) LunarArchive.read(p,pos);
                else if (id<0) start(p,pos.north(2));
                else answer(p,pos,id);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Gift extends Block {
        private static final VoxelShape SHAPE=Shapes.or(box(2,0,2,14,4,14),box(2,4,4,14,16,12));
        Gift(BlockBehaviour.Properties props) { super(props); }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext context) { return SHAPE; }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit) {
            if (player instanceof ServerPlayer p && !p.isSpectator()) {
                tone(p,at,2,true);
                tell(p,"gift");
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static void tell(ServerPlayer p,String key,Object... args) {
        p.sendSystemMessage(Component.translatable("choir.jugcraft."+key,args));
    }
    static float pitch(int i){return PITCH[i];}
    static Component glyph(int i) {
        return Component.literal(NAMES[i]).withStyle(COLORS[i]);
    }
    private static void play(ServerPlayer p,SoundEvent sound,float pitch) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),SoundSource.BLOCKS,
                p.getX(),p.getEyeY(),p.getZ(),.9f,pitch,p.getRandom().nextLong()));
    }
    static void tone(ServerPlayer p,BlockPos pos,int i,boolean visible) {
        play(p,SoundEvents.NOTE_BLOCK_CHIME.value(),PITCH[i]);
        BellMoth.echo(p,i);
        if (visible) {
            // Outline the key with short sparks. Leave the center of its engraving visible.
            for (int side : new int[]{-1,1})
                p.level().sendParticles(p,ParticleTypes.ELECTRIC_SPARK,false,true,pos.getX()+.5+side*.38,
                        pos.getY()+1.06,pos.getZ()+.5,4,.025,.04,.12,.012);
        }
    }
    static int[] phrase(long seed,BlockPos center) {
        var rng=RandomSource.create(seed ^ Long.rotateLeft(center.atY(0).asLong(),25) ^ 0xB311L);
        int a=rng.nextInt(3),b=(a+1+rng.nextInt(2))%3,c=3-a-b;
        return rng.nextBoolean() ? new int[]{a,b,c,a} : new int[]{a,b,a,c};
    }
    private static boolean intact(ServerLevel w,BlockPos c) {
        if (!w.dimension().equals(MOON) || !ChoirField.local(w.getSeed(),c).equals(c.atY(0))
                || !w.hasChunkAt(c) || !w.getBlockState(c.south(2)).is(CANTOR)) return false;
        for (int i=0;i<3;i++) if (!w.getBlockState(key(c,i)).is(NOTES[i])) return false;
        return true;
    }

    private static final class Song {
        final BlockPos center;
        final int[] phrase;
        int elapsed,progress;
        Song(ServerLevel w,BlockPos c) { center=c.immutable(); phrase=phrase(w.getSeed(),c); }
        boolean tick(ServerPlayer p) {
            if (!p.isAlive() || p.isRemoved() || !p.level().dimension().equals(MOON)
                    || p.distanceToSqr(Vec3.atCenterOf(center))>24*24 || elapsed>=2400) return false;
            if (elapsed%15==0 && elapsed/15<phrase.length) {
                if (!intact(p.level(),center)) return false;
                int i=phrase[elapsed/15];
                tone(p,key(center,i),i,true);
                p.sendOverlayMessage(Component.literal((elapsed/15+1)+" / 4    ").append(glyph(i)));
            }
            elapsed++;
            return true;
        }
    }

    private static void start(ServerPlayer p,BlockPos c) {
        listening.remove(p);
        if (!intact(p.level(),c)) { tone(p,c.south(2),0,true); tell(p,"restore"); return; }
        Song song=new Song(p.level(),c);
        listening.put(p,song);
        var line=Component.translatable("choir.jugcraft.listen").withStyle(ChatFormatting.WHITE);
        for (int i:song.phrase) line.append("   ").append(glyph(i));
        p.sendSystemMessage(line);
        tell(p,"repeat");
    }

    private static void answer(ServerPlayer p,BlockPos at,int i) {
        tone(p,at,i,true);
        if(Bellmarket.answer(p,at,i))return;
        Song song=listening.get(p);
        if (song==null || !key(song.center,i).equals(at)) {
            p.sendOverlayMessage(Component.translatable("choir.jugcraft.try",glyph(i)));
            return;
        }
        if (!intact(p.level(),song.center)) {
            listening.remove(p); tell(p,"restore"); return;
        }
        song.elapsed=60; // stop playback if the listener starts early
        if (song.phrase[song.progress]!=i) {
            song.progress=0; tell(p,"again",glyph(song.phrase[0])); return;
        }
        if (++song.progress<4) {
            p.sendOverlayMessage(Component.translatable("choir.jugcraft.step",song.progress,glyph(i)));
            return;
        }
        var visits=Visits.of(p.level());
        if (visits.knows(p,song.center)) { listening.remove(p); tell(p,"heard"); return; }
        var gift=new ItemStack(GIFT);
        if (!p.getInventory().add(gift)) {
            song.progress=3;
            tell(p,"space",glyph(i));
            return;
        }
        visits.mark(p,song.center);
        listening.remove(p);
        play(p,SoundEvents.AMETHYST_BLOCK_CHIME,.75f);
        p.level().sendParticles(p,ParticleTypes.END_ROD,false,true,song.center.getX()+.5,song.center.getY()+5,song.center.getZ()-3.5,60,1.2,1.8,.3,.07);
        tell(p,"answer");
    }

    private LunarChoir() {}
}
