package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.Map;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.*;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;
import static io.github.jimbozoomer.jugcraft.space.StationFittings.FACE;
import static io.github.jimbozoomer.jugcraft.space.Mars.tell;

/** The pilot buys local produce from returning witnesses. Seeing each
 * original once, in any order and at any station, is enough. The player
 * can display, lend or lose the physical copies without losing the trade. */
final class PortKeepsakes {
    static final IntegerProperty HAND=IntegerProperty.create("hand",0,15),TIDE=IntegerProperty.create("tide",0,2);
    static final IntegerProperty NOTE=IntegerProperty.create("note",0,9);
    static final Block CLOCK=block("canal_tide_clock",metal(),Clock::new);
    static final Block SHIP=block("harbor_miniature",metal().lightLevel(s->9),Miniature::new);
    private static BlockEntityType<Movement> type;
    private static BlockBehaviour.Properties metal(){
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.4f).noOcclusion()
                .sound(SoundType.COPPER).pushReaction(PushReaction.IMMOVEABLE);
    }
    static void register(){
        type=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("canal_tide_clock"),
                FabricBlockEntityTypeBuilder.create(Movement::new,CLOCK).build());
    }
    private static String key(ServerPlayer p){return "witness/"+p.getStringUUID();}
    static void witness(ServerPlayer p,int take){
        var book=GuildLedger.of(p.level());
        String k=key(p);
        int seen=book.flags(k);
        if((seen&(1<<take))!=0)return;
        book.add(k,1<<take);
        int count=Integer.bitCount(book.flags(k));
        if(count==3)tell(p,"return_trade");
        else tell(p,"seen",count);
    }
    static boolean sawFilms(ServerPlayer p){return GuildLedger.of(p.level()).flags(key(p))==7;}
    static void offers(ServerPlayer p,MerchantOffers stock){
        if(!sawFilms(p))return;
        Lunaryan.sell(stock,MirrorBasin.FRUIT,4,CLOCK,1);
        Lunaryan.sell(stock,MirrorBasin.TART,1,SHIP,1);
    }

    // Store an absolute start tick. A scheduled callback from an earlier
    // flood cannot shorten the new minute, even across unload and restart.
    static final class Movement extends BlockEntity {
        long start=-1;
        Movement(BlockPos at,BlockState s){super(type,at,s);}
        @Override protected void saveAdditional(ValueOutput out){
            super.saveAdditional(out);
            out.putLong("Start",start);
        }
        @Override protected void loadAdditional(ValueInput in){
            super.loadAdditional(in);
            start=in.getLongOr("Start",-1);
        }
    }
    private static final class Clock extends StationFittings.Facing implements EntityBlock {
        private static final Map<Direction,VoxelShape> SHAPES=Shapes.rotateHorizontal(
                Shapes.or(box(1,0,4,15,2,12),box(2,2,5,14,15,11)));
        Clock(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(HAND,15).setValue(TIDE,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE,HAND,TIDE);}
        @Override public BlockEntity newBlockEntity(BlockPos at,BlockState s){return new Movement(at,s);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return SHAPES.get(s.getValue(FACE));
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
        @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos at,Direction side){return s.getValue(HAND);}
        @Override protected void onPlace(BlockState s,Level w,BlockPos at,BlockState old,boolean moved){
            super.onPlace(s,w,at,old,moved);
            if(!old.is(this) && w instanceof ServerLevel server)server.scheduleTick(at,this,1);
        }
        @Override protected void neighborChanged(BlockState s,Level w,BlockPos at,Block neighbor,Orientation orientation,boolean moved){
            if(w instanceof ServerLevel server && s.getValue(TIDE)!=MirrorBasin.water(server,at)+1)update(server,at,false);
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource r){update(w,at,false);}
        private static void update(ServerLevel w,BlockPos at,boolean wind){
            if(!(w.getBlockEntity(at) instanceof Movement m))return;
            var s=w.getBlockState(at);
            int tide=MirrorBasin.water(w,at)+1;
            long now=w.getGameTime();
            if(wind || tide!=s.getValue(TIDE)){
                m.start=now;
                m.setChanged();
            }
            long age=m.start<0 ? 1200 : Math.max(0,now-m.start);
            int hand=(int)Math.min(15,age/80);
            if(hand<15)w.scheduleTick(at,CLOCK,80-(int)(age%80));
            else if(m.start>=0){
                m.start=-1;
                m.setChanged();
                w.playSound(null,at,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.7f,tide==2 ? 1.5f : 1);
            }
            var next=s.setValue(HAND,hand).setValue(TIDE,tide);
            if(!next.equals(s))w.setBlock(at,next,UPDATE_ALL);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var w=p.level();
                if(p.isSecondaryUseActive() && Authority.mayChange(w,p,at))update(w,at,true);
                if(w.getBlockEntity(at) instanceof Movement m){
                    int left=m.start<0 ? 0 : Math.clamp((1219+m.start-w.getGameTime())/20,0,60);
                    tell(p,"timer_"+w.getBlockState(at).getValue(TIDE),left);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Miniature extends Block {
        private static final VoxelShape SHAPE=Shapes.or(box(2,0,2,14,3,14),box(1,5,1,15,13,15));
        Miniature(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(NOTE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(NOTE);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator() && s.getValue(NOTE)==0 && Authority.mayChange(p.level(),p,at)){
                level.setBlock(at,s.setValue(NOTE,1),UPDATE_CLIENTS);
                level.scheduleTick(at,this,1);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource r){
            int n=s.getValue(NOTE);
            if(n==0)return;
            if(n==1 || n==9)w.playSound(null,at,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.RECORDS,.65f,1.12f);
            else TideArchive.answerNote(w,at,n-2);
            w.setBlock(at,s.setValue(NOTE,n==9 ? 0 : n+1),UPDATE_CLIENTS);
            if(n<9)w.scheduleTick(at,this,9);
        }
    }
}
