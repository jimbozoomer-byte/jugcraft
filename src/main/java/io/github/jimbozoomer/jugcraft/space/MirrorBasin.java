package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** One brood per glazed dish. A flood primes the mirror. A successful
 * flight on the ebb earns either fruit or the next generation. Only the
 * dish changes. A neighbor's crop can supply pollen but is never harvested. */
final class MirrorBasin extends Block {
    static final int EMPTY=0,GRUB=1,MOLT=2,REST=3,CHARGED=4,AWAY=5,RIPE=6;
    static final IntegerProperty STAGE=IntegerProperty.create("brood",EMPTY,RIPE);
    private static final VoxelShape BASE=box(1,0,1,15,5,15);
    private static final VoxelShape FULL=Shapes.or(BASE,box(4,5,3,12,11,13));
    static final Block BASIN=block("mirror_beetle_basin",BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.2f).sound(SoundType.DECORATED_POT)
            .noOcclusion().pushReaction(PushReaction.IMMOVEABLE),MirrorBasin::new);
    static final Item POD=item("mirror_beetle_pod",Item::new);
    static final Item FRUIT=item("glass_fig",p->new Item(p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(.5f).build())));
    static final Block TART=MoonDairy.serving("sunwheel_tart",10,.85f);
    static void register(){MirrorBeetle.register();}
    MirrorBasin(Properties p){
        super(p);
        registerDefaultState(defaultBlockState().setValue(STAGE,EMPTY));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(STAGE);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        int k=s.getValue(STAGE);
        return k==EMPTY || k==AWAY ? BASE : FULL;
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos at,Direction side){
        return switch(s.getValue(STAGE)){case EMPTY->0;case RIPE->15;default->2*s.getValue(STAGE);};
    }
    static boolean stage(ServerLevel w,BlockPos at,int k){
        var s=w.getBlockState(at);
        return s.is(BASIN) && s.getValue(STAGE)==k;
    }
    static boolean change(ServerLevel w,BlockPos at,int before,int after){
        return stage(w,at,before) && w.setBlockAndUpdate(at,BASIN.defaultBlockState().setValue(STAGE,after));
    }
    static int water(ServerLevel w,BlockPos at){
        var bed=w.getBlockState(at.below());
        return bed.is(CHANNEL) || bed.is(GATE) ? bed.getValue(WET) ? 1 : 0 : -1;
    }
    static boolean lit(ServerLevel w,BlockPos at){return w.getRawBrightness(at,0)>=9;}

    // Wake from the sluice after every tile has changed. A short flood
    // counts, including one that lasts less than a scheduled tick.
    static void tide(ServerLevel w,BlockPos channel){
        var at=channel.above();
        if(stage(w,at,REST) || stage(w,at,CHARGED))tend(w,at);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState old,ServerLevel w,BlockPos at,boolean moved){
        if(old.getValue(STAGE)==AWAY && w.getEntity(MirrorBeetle.id(at)) instanceof MirrorBeetle b)b.discard();
        super.affectNeighborsAfterRemoval(old,w,at,moved);
    }
    @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource r){
        if(stage(w,at,MOLT)){
            if(!lit(w,at)){w.scheduleTick(at,this,100);return;}
            change(w,at,MOLT,REST);
        }
        if(stage(w,at,AWAY) && !(w.getEntity(MirrorBeetle.id(at)) instanceof MirrorBeetle))
            change(w,at,AWAY,CHARGED);
        tend(w,at);
    }
    private static String tend(ServerLevel w,BlockPos at){
        var s=w.getBlockState(at);
        if(!s.is(BASIN))return "empty";
        int n=s.getValue(STAGE);
        if(n==EMPTY)return "empty";
        if(n==GRUB)return "feed";
        if(n==MOLT)return lit(w,at) ? "molt" : "light";
        if(n==RIPE)return "ready";
        if(n==AWAY){w.scheduleTick(at,BASIN,80);return "away";}
        int water=water(w,at);
        if(water<0)return "bed";
        if(!lit(w,at)){w.scheduleTick(at,BASIN,100);return "light";}
        if(n==REST){
            if(water==0)return "flood";
            if(change(w,at,REST,CHARGED))
                w.playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.65f,1.4f);
            return "drain";
        }
        if(water==1)return "drain";
        String result=MirrorBeetle.launch(w,at);
        w.scheduleTick(at,BASIN,100);
        return result;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level level,BlockPos at,Player player,
                                                    InteractionHand hand,BlockHitResult hit){
        int n=s.getValue(STAGE);
        boolean seed=n==EMPTY && stack.is(POD),feed=n==GRUB && stack.is(FIG),breed=n==RIPE && stack.is(GRAIN);
        if(!seed && !feed && !breed)return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            var w=p.level();
            if(Authority.mayChange(w,p,at) && change(w,at,n,seed ? GRUB : feed ? MOLT : REST)){
                stack.consume(1,p);
                if(feed)w.scheduleTick(at,this,160);
                if(breed)Milkglass.give(p,new ItemStack(POD));
                w.playSound(null,at,SoundEvents.COMPOSTER_FILL,SoundSource.BLOCKS,.7f,1.1f);
                Mars.tell(p,"beetle_"+(breed ? "bred" : tend(w,at)));
                if(breed)tend(w,at);
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            var w=p.level();
            if(!Authority.mayChange(w,p,at) || !w.getBlockState(at).equals(s))return InteractionResult.SUCCESS;
            if(s.getValue(STAGE)==RIPE && !p.isSecondaryUseActive() && change(w,at,RIPE,REST)){
                Milkglass.give(p,new ItemStack(FRUIT,2));
                w.playSound(null,at,SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.BLOCKS,.85f,1);
                Mars.tell(p,"beetle_picked");
            }
            Mars.tell(p,"beetle_"+tend(w,at));
        }
        return InteractionResult.SUCCESS;
    }
}
