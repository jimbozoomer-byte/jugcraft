package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** Public work in the three ports. Nothing checks a dial, another visit,
 * the river record or the order in which people find these places. */
final class RiverWork {
    static final IntegerProperty CRUST=IntegerProperty.create("crust",0,2);
    static final BooleanProperty MENDED=BooleanProperty.create("mended");
    static final IntegerProperty BAR=IntegerProperty.create("bar",0,12);
    static final Item SALT=Spaceflight.item("rose_salt",Item::new);
    static final Item ROLL=Spaceflight.item("ferry_silk",Item::new);
    static final Block PAN=block("salt_pan",rock(MapColor.COLOR_PINK).noOcclusion().randomTicks(),Pan::new);
    static final Block BALE=block("ferry_bale",BlockBehaviour.Properties.ofFullCopy(INDIGO).noOcclusion(),Bale::new);
    static final Block AWNING=block("quay_fringe",BlockBehaviour.Properties.ofFullCopy(INDIGO).noOcclusion().noCollision(),Fringe::new);
    static final Block HORN=block("theatre_horn",rock(MapColor.GOLD).noOcclusion().lightLevel(s->s.getValue(BAR)>0?12:3),Horn::new);
    // Salvage the painted timbers too. Any length of deck can be capped
    // with two turned bows. The pennant also fits freestanding dock posts.
    static final Block BOW=timber("ferry_bow",Timber.BOW);
    static final Block DECK=timber("ferry_deck",Timber.DECK);
    static final Block FLAG=timber("torn_pennant",Timber.FLAG);

    private static Block timber(String name,Timber kind){
        return block(name,BlockBehaviour.Properties.of().strength(1).sound(SoundType.BAMBOO).noOcclusion(),
                p->new Salvage(p,kind));
    }

    private enum Timber { BOW, DECK, FLAG }

    private static final class Salvage extends Block {
        private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape MAST=box(5,0,5,11,24,11);
        private static final VoxelShape DECK=box(0,0,0,16,16,16);
        private static final VoxelShape BOW=Shapes.or(box(1,0,1,15,16,15),box(4,16,4,12,22,12));
        private final Timber kind;
        Salvage(Properties p,Timber kind){
            super(p);
            this.kind=kind;
            registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            return defaultBlockState().setValue(FACE,ctx.getHorizontalDirection());
        }
        @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
        @Override protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(FACE)));}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){
            return switch(kind){case FLAG -> MAST; case BOW -> BOW; case DECK -> DECK;};
        }
    }
    static void register(){}
    static void stock(MerchantOffers out){
        for(var b:new Block[]{PAN,BALE,AWNING,HORN,BOW,DECK,FLAG})Lunaryan.sell(out,CanalFarm.FIG,4,b,1);
        Lunaryan.sell(out,ROLL,1,TempleCraft.HEM,8);
    }

    // Only original work sites pay. A matching replacement fits a damaged site.
    // Portable pans still grow salt and a salvaged horn still plays anywhere.
    static BlockPos site(ServerLevel w,BlockPos q,Block block){
        var c=nearestPort(w,q);
        var intended=c==null ? null : planned(w,c,q);
        return intended!=null && intended.is(block) ? c : null;
    }
    static BlockPos nearestPort(ServerLevel w,BlockPos q){
        if(!w.dimension().equals(Spaceflight.MARS))return null;
        var grid=CanalSites.of(w);
        if(!grid.enabled())return null;
        var c=grid.nearest(w.getSeed(),q);
        return PortHistory.plan(w,c).regional() ? c : null;
    }
    static BlockState planned(ServerLevel w,BlockPos c,BlockPos q){
        var local=q.subtract(c);
        var col=PortHistory.plan(w,c).column(local.getX(),local.getZ());
        return col==null ? null : col.get(local.getY());
    }
    static String account(ServerPlayer p,BlockPos c){return "quay_work/"+c.asLong()+"/"+p.getStringUUID();}
    static final int PAID=1;
    private static boolean first(ServerPlayer p,BlockPos c){
        return (GuildLedger.of(p.level()).flags(account(p,c))&PAID)==0;
    }
    private static boolean room(ServerPlayer p,ItemStack stack,ItemStack cost){
        // A single spent item frees its own inventory slot (except in creative
        // or the off hand). Never mark a unique reward paid into a full pack.
        int left=stack.getCount();
        for(int i=0;i<36;i++){
            var slot=p.getInventory().getItem(i);
            if(slot.isEmpty() || slot==cost && slot.getCount()==1 && !p.hasInfiniteMaterials())return true;
            if(ItemStack.isSameItemSameComponents(slot,stack))left-=slot.getMaxStackSize()-slot.getCount();
            if(left<=0)return true;
        }
        tell(p,"work_room");
        return false;
    }
    private static void pay(ServerPlayer p,BlockPos c,ItemStack stack){
        if(first(p,c)){
            GuildLedger.of(p.level()).add(account(p,c),PAID);
            tell(p,"orrery_gift");
        }
        Milkglass.give(p,stack);
    }
    static boolean visit(ServerPlayer p,BlockPos c,boolean grower,InteractionHand hand){
        var w=p.level();
        if(!w.dimension().equals(Spaceflight.MARS) || !PortHistory.plan(w,c).regional())return false;
        int k=CanalSites.variant(w.getSeed(),c);
        var held=p.getItemInHand(hand);
        if(grower && k==0 && held.is(SALT) && !p.isShiftKeyDown()){
            var wage=first(p,c)?new ItemStack(TempleOrrery.GIFTS[0]):new ItemStack(LAMP,4);
            if(room(p,wage,held)){
                held.consume(1,p);
                pay(p,c,wage);
                tell(p,"salt_paid");
            }
            return true;
        }
        // Directions stay readable in chat when the visitor sneaks
        // to hear the local history without opening a trade window.
        var at=c.offset(EchoRooms.ENTRY[k]);
        tell(p,"work_"+k,at.getX(),at.getY(),at.getZ());
        return false;
    }

    private abstract static class Work extends Block {
        Work(Properties p){super(p);}
        abstract void use(ServerPlayer p,BlockPos q,BlockState state,ItemStack held);
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level w,BlockPos q,
                Player user,InteractionHand hand,BlockHitResult hit){
            if(user instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(p.level(),p,q))
                use(p,q,s,stack);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos q,Player user,BlockHitResult hit){
            return useItemOn(ItemStack.EMPTY,s,w,q,user,InteractionHand.MAIN_HAND,hit);
        }
        void sound(ServerLevel w,BlockPos q,SoundEvent sound){w.playSound(null,q,sound,SoundSource.BLOCKS,.9f,1);}
    }

    static final class Pan extends Work {
        private static final VoxelShape DISH=box(0,0,0,16,5,16);
        private static final VoxelShape FULL=Shapes.or(DISH,box(3,5,3,13,11,13));
        Pan(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(CRUST);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){
            return s.getValue(CRUST)==2?FULL:DISH;
        }
        @Override protected boolean isRandomlyTicking(BlockState s){return s.getValue(CRUST)<2;}
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos q,RandomSource random){
            if(isRandomlyTicking(s) && w.getBlockState(q.below()).is(TempleCraft.BRINE))
                w.setBlockAndUpdate(q,s.cycle(CRUST));
        }
        @Override void use(ServerPlayer p,BlockPos q,BlockState s,ItemStack held){
            var w=p.level();
            if(s.getValue(CRUST)<2){
                tell(p,w.getBlockState(q.below()).is(TempleCraft.BRINE)?"salt_wait":"salt_bed");
                return;
            }
            var salt=new ItemStack(SALT,2);
            if(room(p,salt,ItemStack.EMPTY) && w.setBlockAndUpdate(q,s.setValue(CRUST,0))){
                Milkglass.give(p,salt);
                sound(w,q,SoundEvents.AMETHYST_BLOCK_BREAK);
                var c=site(w,q,this);
                if(c!=null){
                    var at=Martian.post(c,true);
                    tell(p,"salt_take",at.getX(),at.getY(),at.getZ());
                }
            }
        }
    }

    private static final class Bale extends Work {
        private static final VoxelShape SHAPE=box(0,0,1,16,13,15);
        Bale(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){return SHAPE;}
        @Override void use(ServerPlayer p,BlockPos q,BlockState s,ItemStack held){
            var w=p.level();
            var c=site(w,q,this);
            if(c==null){tell(p,"bale_home");return;}
            int index=EchoRooms.BALES.indexOf(q.subtract(c));
            if(index<0){
                var at=c.offset(EchoRooms.ENTRY[1]);
                tell(p,"work_1",at.getX(),at.getY(),at.getZ());
                return;
            }
            var ledger=GuildLedger.of(w);
            int bit=2<<index;
            String id=account(p,c);
            if((ledger.flags(id)&bit)!=0){tell(p,"bale_taken");return;}
            var rolls=new ItemStack(ROLL,2);
            if(!room(p,rolls,ItemStack.EMPTY))return;
            ledger.add(id,bit);
            Milkglass.give(p,rolls);
            sound(w,q,SoundEvents.WOOL_BREAK);
            var at=c.offset(EchoRooms.STALL);
            tell(p,"bale_take",at.getX(),at.getY(),at.getZ());
        }
    }

    private static final class Fringe extends Work {
        private static final VoxelShape SHAPE=box(0,0,6,16,16,10);
        Fringe(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(MENDED,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(MENDED);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){return SHAPE;}
        @Override void use(ServerPlayer p,BlockPos q,BlockState s,ItemStack held){
            var w=p.level();
            var c=site(w,q,this);
            boolean fixed=s.getValue(MENDED);
            if(c==null){
                w.setBlockAndUpdate(q,s.cycle(MENDED));
                return;
            }
            if(!held.is(ROLL)){tell(p,fixed?"fringe_spare":"fringe_torn");return;}
            var wage=first(p,c)?new ItemStack(TempleOrrery.GIFTS[1]):new ItemStack(BridgeSail.CLOTH,6);
            if(!room(p,wage,held))return;
            if(!fixed && !w.setBlockAndUpdate(q,s.setValue(MENDED,true)))return;
            held.consume(1,p);
            sound(w,q,SoundEvents.WOOL_PLACE);
            pay(p,c,wage);
            tell(p,fixed?"fringe_stored":"fringe_mended");
        }
    }

    private static final class Horn extends Work {
        // A short call and response. Anyone in earshot can listen. A late
        // visitor can take a programme during the show without restarting it.
        private static final int[] SONG={0,4,7,12,7,4,2,5,9,7,4,0};
        private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,5,15),box(2,5,2,14,16,14));
        Horn(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BAR);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos q,CollisionContext ctx){return SHAPE;}
        @Override void use(ServerPlayer p,BlockPos q,BlockState s,ItemStack held){
            var w=p.level();
            if(s.getValue(BAR)==0)play(w,q,s,1);
            var c=site(w,q,this);
            if(c==null)return;
            if(first(p,c)){
                var programme=new ItemStack(TempleOrrery.GIFTS[2]);
                if(room(p,programme,ItemStack.EMPTY))pay(p,c,programme);
            }else tell(p,"encore");
        }
        private static void play(ServerLevel w,BlockPos q,BlockState s,int beat){
            w.setBlockAndUpdate(q,s.setValue(BAR,beat));
            boolean reply=beat>6;
            int n=SONG[beat-1];
            w.playSound(null,q,(reply?SoundEvents.NOTE_BLOCK_FLUTE:SoundEvents.NOTE_BLOCK_HARP).value(),
                    SoundSource.RECORDS,1.4f,(float)Math.pow(2,(n-4)/12.));
            if(beat%3==1)w.playSound(null,q,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.RECORDS,.6f,reply?.75f:1);
            w.sendParticles(ParticleTypes.NOTE,q.getX()+.5,q.getY()+1.15,q.getZ()+.5,0,n/24.,0,0,1);
            w.scheduleTick(q,HORN,beat%3==0?13:7);
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos q,RandomSource random){
            int beat=s.getValue(BAR);
            if(beat==SONG.length)w.setBlockAndUpdate(q,defaultBlockState());
            else if(beat>0)play(w,q,s,beat+1);
        }
    }
}
