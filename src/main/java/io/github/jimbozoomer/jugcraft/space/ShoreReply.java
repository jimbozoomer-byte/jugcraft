package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** Either archive can hear the answer. Recordings belong to the listener.
 * Only the tune and the rising water are shared by everyone at the table. */
final class ShoreReply extends Block {
    private static final int SEA=1, LUNAR=14, TABLE_GIVEN=16, MAP_GIVEN=32;
    private static final IntegerProperty SONG=IntegerProperty.create("song",0,2);
    private static final IntegerProperty BEAT=IntegerProperty.create("beat",0,16);
    private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,3,15),box(3,3,3,13,9,13),box(0,9,0,16,13,16));
    static final Block TABLE=Spaceflight.block("shore_projector",rock(net.minecraft.world.level.material.MapColor.COLOR_CYAN)
            .noOcclusion().lightLevel(s->s.getValue(BEAT)==0 ? 5 : 13),ShoreReply::new);
    static final Item CHART=Spaceflight.item("station_zero_chart",p->MarsDestination.STUDIO.new Chart(p));
    static void register(){}

    private ShoreReply(Properties props){
        super(props);
        registerDefaultState(defaultBlockState().setValue(SONG,0).setValue(BEAT,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(SONG,BEAT);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}

    private static int voice(ItemStack held){
        if(held.is(TideArchive.RECORD.asItem()))return SEA;
        for(int i=0;i<3;i++)if(held.is(LunarArchive.BOXES[i].asItem()))return 2<<i;
        return 0;
    }
    private static String key(ServerPlayer p){return "reply/"+p.getStringUUID();}
    private static GuildLedger diary(ServerPlayer p){return GuildLedger.of(p.level().getServer().overworld());}
    private static boolean ready(int bits){return (bits&SEA)!=0 && (bits&LUNAR)!=0;}
    private static int story(int bits){return Integer.numberOfTrailingZeros(bits&LUNAR)-1;}

    /** Use either recording on the other. The lower Cantor can sing its own
     * part. Neither visitor has to take apart a public exhibit. */
    static boolean pair(Player player,ItemStack held,int local){
        int guest=voice(held);
        if(!ready(local|guest))return false;
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            var book=diary(p);
            int known=book.flags(key(p));
            int song=story(local|guest);
            book.add(key(p),local|guest|TABLE_GIVEN);
            if((known&TABLE_GIVEN)==0)Milkglass.give(p,new ItemStack(TABLE));
            tell(p,"translation_"+song);
            tell(p,"paired");
        }
        return true;
    }
    /** The intercepted broadcast includes the first lunar refrain and
     * the sea. It unlocks the same projector path as pairing them by hand. */
    static void intercept(ServerPlayer p,boolean first){
        var book=diary(p);
        int known=book.flags(key(p));
        book.add(key(p),SEA|2|TABLE_GIVEN);
        if(!first || (known&TABLE_GIVEN)==0)Milkglass.give(p,new ItemStack(TABLE));
        tell(p,"translation_0");
    }
    static boolean isMoonSong(ItemStack held){return (voice(held)&LUNAR)!=0;}
    static boolean fromSea(Player p,ItemStack held){return pair(p,held,SEA);}
    static boolean fromMoonArchive(Player p,ItemStack held,BlockPos at){
        if(!held.is(TideArchive.RECORD.asItem()))return false;
        if(p instanceof ServerPlayer user && !LunarArchive.lower(user.level(),at))return false;
        return fromMoon(p,held,LunarArchive.tale(at));
    }
    static boolean fromMoon(Player p,ItemStack held,int song){return pair(p,held,2<<song);}

    @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player player,
                                                    InteractionHand hand,BlockHitResult hit){
        boolean paper=held.is(Items.PAPER);
        int sample=voice(held);
        if(!paper && sample==0)return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(player instanceof ServerPlayer p && !p.isSpectator())listen(p,at,s,sample,paper ? held : ItemStack.EMPTY);
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p && !p.isSpectator())listen(p,at,s,0,ItemStack.EMPTY);
        return InteractionResult.SUCCESS;
    }

    private static void listen(ServerPlayer p,BlockPos at,BlockState state,int sample,ItemStack paper){
        var w=p.level();
        var book=diary(p);
        String key=key(p);
        int known=book.flags(key);
        if(sample!=0 && (known&sample)==0){
            book.add(key,sample);
            known|=sample;
            if(sample!=SEA)tell(p,"translation_"+story(sample));
        }
        if(!ready(known)){
            tell(p,(known&SEA)!=0 ? "need_moon" : (known&LUNAR)!=0 ? "need_sea" : "need_songs");
            return;
        }
        int song=story(sample>SEA ? sample : known);
        boolean first=(known&MAP_GIVEN)==0;
        if(first || !paper.isEmpty()){
            if(first)book.add(key,MAP_GIVEN);
            else paper.consume(1,p);
            Milkglass.give(p,new ItemStack(CHART));
        }
        tell(p,"projected");
        if(state.getValue(BEAT)!=0 || !Authority.mayChange(w,p,at) || !w.getBlockState(at).equals(state))return;
        w.setBlock(at,state.setValue(SONG,song).setValue(BEAT,1),UPDATE_CLIENTS);
        w.scheduleTick(at,TABLE,1);
    }

    @Override protected void tick(BlockState state,ServerLevel w,BlockPos at,RandomSource random){
        int beat=state.getValue(BEAT);
        if(beat==0)return;
        int i=beat-1;
        int moon=LunarArchive.pitch(state.getValue(SONG),i);
        if(moon>=0)w.playSound(null,at,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.RECORDS,.72f,
                (float)(.7*Math.pow(2,moon/12.0)));
        if(i%2==0 && i<14)TideArchive.answerNote(w,at,i/2);
        // The last star stays lit long enough to inspect the flooded relief.
        if(beat>=12)w.sendParticles(ParticleTypes.END_ROD,at.getX()+.72,at.getY()+1.03,at.getZ()+.32,2,.01,.02,.01,0);
        int next=beat==16 ? 0 : beat+1;
        w.setBlock(at,state.setValue(BEAT,next),UPDATE_CLIENTS);
        if(next!=0)w.scheduleTick(at,this,next==16 ? 120 : 7);
    }
}
