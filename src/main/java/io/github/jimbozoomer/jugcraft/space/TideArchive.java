package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Follow the river upstream. The clue is in the room and the stair stays open
 * for late arrivals. Visitors each receive their own copy of the old shoreline. */
public final class TideArchive {
    static final IntegerProperty MARK=IntegerProperty.create("mark",0,3);
    static final BooleanProperty ANSWERED=BooleanProperty.create("answered");
    private static final String[] NAMES={"sun","wave","moons","reed"};
    private static final int[][] WALL={{0,3,1},{2,1,0},{3,0,2}};
    private static final float[] NOTES={.667f,.841f,1f,1.335f};
    static final Block TABLET=block("river_inscription",rock(MapColor.SAND),Glyph::new);
    static final Block DIAL=block("river_dial",rock(MapColor.COLOR_CYAN),Glyph::new);
    static final Block SEAL=block("tide_seal",rock(MapColor.GOLD).lightLevel(s->s.getValue(ANSWERED) ? 15 : 5),Seal::new);
    static final Block DOOR=block("tide_shutter",rock(MapColor.COLOR_CYAN),Block::new);
    static final Block RECORD=block("memory_of_the_sea",rock(MapColor.COLOR_CYAN).lightLevel(s->12),Memory::new);
    static final Block[] MURAL=new Block[6];
    static {
        for(int i=0;i<MURAL.length;i++)MURAL[i]=block("lost_shore_"+(i+1),rock(MapColor.COLOR_CYAN),Block::new);
    }
    static void register(){}
    static int clue(int variant,int i){return WALL[variant][i];}
    private static Component name(int n){return Component.translatable("mars.jugcraft.glyph_"+NAMES[n]);}
    private static void note(ServerLevel w,BlockPos at,int n){
        w.playSound(null,at,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,1,NOTES[n]);
    }
    static final class Glyph extends Block {
        Glyph(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(MARK,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(MARK);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var w=p.level();
                int n=state.getValue(MARK);
                if(this==DIAL || p.isSecondaryUseActive()){
                    if(!Authority.mayChange(w,p,at) || !w.getBlockState(at).equals(state))return InteractionResult.FAIL;
                    n=(n+(p.isSecondaryUseActive() ? 3 : 1))%4;
                    w.setBlockAndUpdate(at,state.setValue(MARK,n));
                }
                note(w,at,n);
                tell(p,this==DIAL ? "turned" : "carving",name(n));
            }
            return InteractionResult.SUCCESS;
        }
    }
    static final class Seal extends Block {
        Seal(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(ANSWERED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(ANSWERED);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator())answer(p,at);
            return InteractionResult.SUCCESS;
        }
    }
    static BlockPos seal(BlockPos c){return c.offset(0,7,-28);}
    static BlockPos wall(BlockPos c,int i){return c.offset((i-1)*3,11,-35);}
    static BlockPos dial(BlockPos c,int i){return c.offset((i-1)*3,7,-30);}
    static BlockPos door(BlockPos c,int i){return c.offset(0,8+i,-35);}
    static BlockPos record(BlockPos c){return c.offset(0,-3,-26);}
    static String visit(ServerPlayer p,BlockPos c){return "shore/"+c.asLong()+"/"+p.getStringUUID();}
    private static void stairs(ServerPlayer p,BlockPos c){
        tell(p,"stairs");
        // A pre-existing ceiling belongs to the build. Point out the low
        // brick when present, without removing anything from a visited town.
        var low=c.offset(0,0,-46);
        var w=p.level();
        if(w.hasChunkAt(low) && w.getBlockState(low).is(BRICK) && w.getBlockState(low.below(3)).is(STEP))
            tell(p,"low_brick",low.getX(),low.getY(),low.getZ());
    }
    static boolean answer(ServerPlayer p,BlockPos at){
        var w=p.level();
        var c=at.offset(0,-7,28);
        var grid=CanalSites.of(w);
        if(!w.dimension().equals(MARS) || !grid.enabled() || !grid.nearest(w.getSeed(),at).equals(c)
                || !w.getBlockState(at).is(SEAL) || p.isSpectator()){
            tell(p,"replica");
            return false;
        }
        if(w.getBlockState(at).getValue(ANSWERED)){stairs(p,c);return true;}
        int variant=CanalSites.variant(w.getSeed(),c);
        boolean correct=true;
        for(int i=0;i<3;i++){
            var carved=wall(c,i);
            var stone=dial(c,2-i);
            if(!w.hasChunkAt(carved) || !w.hasChunkAt(stone)){tell(p,"near");return false;}
            var a=w.getBlockState(carved);
            var b=w.getBlockState(stone);
            if(!a.is(TABLET) || a.getValue(MARK)!=clue(variant,i) || !b.is(DIAL)){
                tell(p,"missing",name(clue(variant,0)),name(clue(variant,1)),name(clue(variant,2)));return false;
            }
            if(b.getValue(MARK)!=a.getValue(MARK))correct=false;
        }
        if(!correct){
            tell(p,"reverse",name(clue(variant,0)),name(clue(variant,1)),name(clue(variant,2)));
            return false;
        }
        if(!Authority.mayChange(w,p,at))return false;
        for(int i=0;i<3;i++){
            var pos=door(c,i);
            var state=w.getBlockState(pos);
            if(!state.isAir() && (!state.is(DOOR) || !Authority.mayChange(w,p,pos))){
                tell(p,"obstructed");return false;
            }
        }
        for(int i=0;i<3;i++){
            var pos=door(c,i);
            if(w.getBlockState(pos).is(DOOR))w.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }
        w.setBlockAndUpdate(at,SEAL.defaultBlockState().setValue(ANSWERED,true));
        w.playSound(null,at,SoundEvents.BEACON_ACTIVATE,SoundSource.BLOCKS,1,.8f);
        stairs(p,c);
        return true;
    }

    private static BlockPos original(ServerLevel w,BlockPos at){
        if(!w.dimension().equals(MARS))return null;
        var c=at.offset(0,3,26);
        var grid=CanalSites.of(w);
        return grid.enabled() && grid.nearest(w.getSeed(),at).equals(c) && w.getBlockState(at).is(RECORD) ? c : null;
    }
    private static boolean opened(ServerPlayer p,BlockPos c){
        var w=p.level();
        if(!w.hasChunkAt(seal(c))){tell(p,"near");return false;}
        var seal=w.getBlockState(seal(c));
        if(!seal.is(SEAL) || !seal.getValue(ANSWERED)){tell(p,"asleep");return false;}
        return true;
    }
    static boolean collect(ServerPlayer p,BlockPos at){
        var w=p.level();
        var c=original(w,at);
        if(p.isSpectator() || c==null || !opened(p,c))return false;
        var ledger=GuildLedger.of(w);
        String key=visit(p,c);
        if(ledger.flags(key)!=0){tell(p,"remembered");return false;}
        ledger.set(key,1);
        Milkglass.give(p,new ItemStack(RECORD));
        for(Block tile:MURAL)Milkglass.give(p,new ItemStack(tile));
        tell(p,"shore");
        tell(p,"sea_reply");
        return true;
    }
    static void answerNote(ServerLevel w,BlockPos at,int i){note(w,at,Memory.SONG[i]);}

    static final class Memory extends Block {
        // The first three notes descend like the mural. The reflection answers.
        private static final int[] SONG={3,2,0,1,0,2,3};
        private static final IntegerProperty BEAT=IntegerProperty.create("beat",0,SONG.length-1);
        Memory(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(BEAT,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BEAT);}

        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level level,BlockPos at,Player player,
                                                        InteractionHand hand,BlockHitResult hit){
            if(ShoreReply.isMoonSong(held)){
                if(player instanceof ServerPlayer p){
                    var c=original(p.level(),at);
                    if(c!=null && !opened(p,c))return InteractionResult.SUCCESS;
                }
                ShoreReply.fromSea(player,held);
                return InteractionResult.SUCCESS;
            }
            if(!held.is(SELENITE.asItem()))return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var c=original(p.level(),at);
                if(c==null)tell(p,"original");
                else if(opened(p,c)){
                    if(GuildLedger.of(p.level()).flags(visit(p,c))==0)collect(p,at);
                    else{
                        held.consume(1,p);
                        Milkglass.give(p,new ItemStack(RECORD));
                        tell(p,"recut");
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var w=p.level();
                collect(p,at);
                if(Authority.mayChange(w,p,at) && w.getBlockState(at).equals(s) && s.getValue(BEAT)==0)play(s,w,at);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource r){
            if(s.getValue(BEAT)!=0)play(s,w,at);
        }
        private void play(BlockState s,ServerLevel w,BlockPos at){
            int n=s.getValue(BEAT);
            note(w,at,SONG[n]);
            int next=(n+1)%SONG.length;
            w.setBlock(at,s.setValue(BEAT,next),Block.UPDATE_CLIENTS);
            if(next!=0)w.scheduleTick(at,this,n==2 ? 12 : 6);
        }
    }
    private TideArchive(){}
}
