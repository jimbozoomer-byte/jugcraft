package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** Each town keeps a personal four-cheese score. The featured tasting changes
 * at Overworld dawn. No payment for turning the clock back or repeating a day. */
final class CheeseFair {
    static final Block[] WHEELS={FRESH,SWISS_WHEEL,BLUE_WHEEL,AGED};
    static final IntegerProperty SAMPLES=IntegerProperty.create("samples",0,15);
    static final IntegerProperty DISPLAY=IntegerProperty.create("display",0,4);
    static final Block BOARD=block("four_moons_board",wood(),Board::new);
    static final Block CASE=block("milkglass_prize_cabinet",wood(),Cabinet::new);
    static final Block MEDAL=block("four_moons_rosette",wood().lightLevel(s->7),Medal::new);
    static final Block DESK=block("milkglass_tasting_desk",wood().lightLevel(s->10),Desk::new);
    static void register(){}
    private static BlockBehaviour.Properties wood(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).noOcclusion();
    }
    private static int index(ItemStack stack,boolean whole){
        for(int i=0;i<4;i++){
            var b=whole ? WHEELS[i] : wedge(WHEELS[i]);
            if(stack.is(b.asItem()))return i;
        }
        return -1;
    }
    // State stores the variety, not arbitrary components. Keep named or
    // otherwise customized food in the player's hand, including in creative.
    static boolean ordinary(ServerPlayer p,ItemStack stack){
        if(ItemStack.isSameItemSameComponents(stack,new ItemStack(stack.getItem())))return true;
        hint(p,"plain");return false;
    }
    private static boolean put(ServerPlayer p,BlockPos at,BlockState state){
        if(!p.isAlive() || p.isSpectator() || !Authority.mayChange(p.level(),p,at))return false;
        if(!p.level().setBlockAndUpdate(at,state))return false;
        p.level().playSound(null,at,SoundEvents.ITEM_FRAME_ADD_ITEM,SoundSource.BLOCKS,.6f,1);
        return true;
    }
    private static final class Medal extends StationFittings.Facing {
        private static final VoxelShape SHAPE=Shapes.or(box(2,0,2,14,2,14),box(3,2,3,13,15,13));
        Medal(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx){return SHAPE;}
    }
    static class Cabinet extends StationFittings.Facing {
        Cabinet(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(DISPLAY,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(DISPLAY);
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player player,InteractionHand hand,BlockHitResult hit){
            int i=index(held,true);
            if(i<0)return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(player instanceof ServerPlayer p){
                if(s.getValue(DISPLAY)!=0)hint(p,"occupied");
                else if(ordinary(p,held) && put(p,at,s.setValue(DISPLAY,i+1)))held.consume(1,p);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            int i=s.getValue(DISPLAY);
            if(player instanceof ServerPlayer p){
                if(i==0)hint(p,"cabinet");
                else if(put(p,at,s.setValue(DISPLAY,0)))give(p,new ItemStack(WHEELS[i-1]));
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Board extends Tabletop {
        private static final VoxelShape FLAT=box(0,0,0,16,2,16);
        private static final VoxelShape[] SHAPES=new VoxelShape[16];
        static {
            for(int mask=0;mask<16;mask++){
                VoxelShape shape=FLAT;
                for(int i=0;i<4;i++)if((mask&(1<<i))!=0){
                    int x=1+(i%2)*7,z=1+(i/2)*7;
                    shape=Shapes.or(shape,box(x,2,z,x+7,5,z+7));
                }
                SHAPES[mask]=shape;
            }
        }
        Board(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(SAMPLES,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(SAMPLES);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPES[s.getValue(SAMPLES)];}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player player,InteractionHand hand,BlockHitResult hit){
            int i=index(held,false);
            if(i<0)return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(player instanceof ServerPlayer p){
                int mask=s.getValue(SAMPLES);
                if((mask&(1<<i))!=0)hint(p,"one_each");
                else if(ordinary(p,held) && put(p,at,s.setValue(SAMPLES,mask|(1<<i))))held.consume(1,p);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            int i=(hit.getLocation().x-at.getX()>=.5 ? 1 : 0)+(hit.getLocation().z-at.getZ()>=.5 ? 2 : 0);
            if(player instanceof ServerPlayer p){
                int mask=s.getValue(SAMPLES);
                if((mask&(1<<i))==0)hint(p,"board",wedge(WHEELS[i]).getName());
                else if(put(p,at,s.setValue(SAMPLES,mask^(1<<i))))give(p,new ItemStack(wedge(WHEELS[i])));
            }
            return InteractionResult.SUCCESS;
        }
    }

    static BlockPos desk(BlockPos c){return c.offset(1,5,-24);}
    static int day(ServerLevel w){return Math.clamp(Math.floorDiv(w.getServer().overworld().getOverworldClockTime(),24000L),0,Integer.MAX_VALUE-1);}
    static int special(int day,BlockPos c){return Math.floorMod(day+Long.hashCode(c.asLong()),4);}
    private static void judge(ServerPlayer p,BlockPos at,ItemStack held){
        var w=p.level();
        var c=at.offset(-1,-5,24);
        if(!p.isAlive() || p.isSpectator())return;
        if(!w.getBlockState(at).is(DESK) || !authentic(w,new Site(c,Kind.MILK))){
            hint(p,"fair_location");return;
        }
        var ledger=GuildLedger.of(w);
        String key="fair/"+p.getStringUUID()+"/"+c.asLong(),stamp="day/"+key;
        int marks=ledger.flags(key),day=day(w),special=special(day,c),i=index(held,false);
        boolean available=day+1>ledger.flags(stamp);
        if(i>=0){
            boolean fresh=(marks&(1<<i))==0,featured=available && i==special;
            if(!fresh && !featured){hint(p,"judged");return;}
            if(!ordinary(p,held))return;
            held.consume(1,p);
            if(fresh){
                marks|=1<<i;
                ledger.add(key,1<<i);
            }
            if(featured){
                ledger.set(stamp,day+1);
                give(p,new ItemStack(CASE));
                available=false;
                MoonTown.say(p,"fair_bonus");
            }
            if(fresh && marks==15){
                give(p,new ItemStack(MEDAL));
                MoonTown.say(p,"fair_won");
                w.playSound(null,at,SoundEvents.PLAYER_LEVELUP,SoundSource.BLOCKS,.8f,1.3f);
            }else w.playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.7f,.8f+i*.2f);
        }
        var missing=Component.empty();
        for(int j=0;j<4;j++)if((marks&(1<<j))==0){
            if(!missing.getString().isEmpty())missing.append("  /  ");
            missing.append(wedge(WHEELS[j]).getName());
        }
        if(marks!=15)MoonTown.say(p,"fair_missing",Integer.bitCount(marks),missing);
        else MoonTown.say(p,"fair_complete");
        MoonTown.say(p,available ? "fair_offer" : "fair_tomorrow",wedge(WHEELS[special]).getName());
    }
    private static final class Desk extends Block {
        Desk(Properties p){super(p);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player player,InteractionHand hand,BlockHitResult hit){
            if(held.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(player instanceof ServerPlayer p)judge(p,at,held);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p)judge(p,at,ItemStack.EMPTY);
            return InteractionResult.SUCCESS;
        }
    }
}
