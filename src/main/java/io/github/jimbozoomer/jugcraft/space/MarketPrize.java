package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.*;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.Lunaryan.sell;

/** Souvenirs from the glass market. Each little mechanism runs for one
 * short cycle. Nothing in a shelf full of exhibits ticks while idle. */
final class MarketPrize extends Block {
    static final IntegerProperty FRAME=IntegerProperty.create("motion",0,6);
    private static final VoxelShape SMALL=box(2,0,2,14,12,14);
    private static final VoxelShape CAP=Shapes.or(box(0,0,0,16,5,16),box(3,5,3,13,10,13),box(6,10,6,10,15,10));
    static final Block PUMP=piece("miniature_canal_pump"),STONE=piece("horizon_capstone"),
            PROP=piece("stage_saucer"),SHIP=piece("returning_saucer");
    static final Item COAT=robe("surveyor_mantle",EquipmentSlot.CHEST),SKIRT=robe("surveyor_wrap",EquipmentSlot.LEGS);
    private static Block piece(String name){
        boolean lit=name.equals("horizon_capstone") || name.equals("returning_saucer");
        return Spaceflight.block(name,rock(MapColor.GOLD).noOcclusion().dynamicShape()
                .lightLevel(s->lit ? (s.getValue(FRAME)>0 ? 13 : 6) : 0),MarketPrize::new);
    }
    static void register(){FreightCart.register();}
    private MarketPrize(Properties props){
        super(props);
        registerDefaultState(defaultBlockState().setValue(FRAME,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FRAME);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext c){
        if(s.is(STONE))return CAP;
        if(s.is(PUMP))return SMALL;
        return box(1,0,1,15,s.getValue(FRAME)==0 ? 11 : 16,15);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level level,BlockPos at,Direction dir){
        return s.is(STONE) ? (s.getValue(FRAME)==0 ? 0 : 15) : s.getValue(FRAME)*2;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
        if(!(player instanceof ServerPlayer p) || p.isSpectator())return InteractionResult.SUCCESS;
        var w=p.level();
        if(!Authority.mayChange(w,p,at) || !w.getBlockState(at).equals(s))return InteractionResult.FAIL;
        int n=s.getValue(FRAME);
        if(this==STONE){
            w.setBlockAndUpdate(at,s.setValue(FRAME,n==0 ? 1 : 0));
            w.playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,n==0 ? 1.33f : .75f);
        }else if(n==0){
            if(this==PUMP){
                if(!w.getBlockState(at.below()).is(GATE)){tell(p,"pump_over");return InteractionResult.SUCCESS;}
                if(!CanalFarm.operate(p,at.below(),true))return InteractionResult.SUCCESS;
            }else {
                tell(p,this==PROP ? "prop_show" : "ship_show");
                w.playSound(null,at,this==PROP ? SoundEvents.PISTON_EXTEND : SoundEvents.CONDUIT_ACTIVATE,
                        SoundSource.BLOCKS,.75f,1.6f);
            }
            if(w.getBlockState(at).equals(s)){
                w.setBlockAndUpdate(at,s.setValue(FRAME,1));
                w.scheduleTick(at,this,this==PUMP ? 2 : 6);
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource random){
        int n=s.getValue(FRAME);
        if(n==0 || this==STONE)return;
        w.setBlockAndUpdate(at,s.setValue(FRAME,(n+1)%7));
        if(n<6)w.scheduleTick(at,this,this==PUMP ? 2 : n==3 ? 24 : 6);
    }

    static MerchantOffers shop(ServerPlayer p){
        var out=GlassCut.wares();
        sell(out,LOAF,1,PUMP,1);
        sell(out,MirrorBasin.FRUIT,1,STONE,4);
        sell(out,INDIGO,4,COAT,1);
        sell(out,STRIPE,4,SKIRT,1);
        if(PortKeepsakes.sawFilms(p)){
            sell(out,MirrorBasin.FRUIT,8,FreightCart.KIT,1);
            sell(out,FIG,2,PROP,1);
            sell(out,MirrorBasin.TART,1,SHIP,1);
        }
        return out;
    }

    private static Equippable look(EquipmentSlot slot,String name){
        return Equippable.builder(slot).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID,Jugcraft.id(name)))
                .setDamageOnHurt(false).build();
    }
    private static Item robe(String key,EquipmentSlot slot){
        return Spaceflight.item(key,p->new Tailoring(p.stacksTo(1)
                .component(DataComponents.EQUIPPABLE,look(slot,"surveyor")),slot));
    }

    /** A reusable pattern. The actual pressure suit stays equipped with
     * its oxygen, reserve, enchantments and custom name intact. Only switch
     * between our own two appearances. Leave third-party equipment alone. */
    private static final class Tailoring extends Item {
        private final EquipmentSlot slot;
        Tailoring(Item.Properties p,EquipmentSlot slot){super(p);this.slot=slot;}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            if(!player.isSecondaryUseActive())return super.use(level,player,hand);
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                ItemStack worn=p.getItemBySlot(slot);
                Item base=slot==EquipmentSlot.CHEST ? Spaceflight.PACK : Spaceflight.LEGS;
                var plain=base.getDefaultInstance().get(DataComponents.EQUIPPABLE);
                var dressed=look(slot,"eva_surveyor");
                var current=worn.get(DataComponents.EQUIPPABLE);
                if(!worn.is(base) || !(plain.equals(current) || dressed.equals(current))){
                    tell(p,"robe_suit");
                    return InteractionResult.SUCCESS;
                }
                boolean apply=plain.equals(current);
                worn.set(DataComponents.EQUIPPABLE,apply ? dressed : plain);
                tell(p,apply ? "robe_on" : "robe_off");
            }
            return InteractionResult.SUCCESS;
        }
    }
}
