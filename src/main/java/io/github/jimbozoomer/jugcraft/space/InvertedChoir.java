package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.LunarTimber.hidden;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** A salvage visit and an independently optional performance, tracked per traveler and hall. */
public final class InvertedChoir {
    private static final int SALVAGED=1, DEFEATED=2, COLLECTED=4;
    static final Block HEART=hidden("choir_heart",fixture(9),Block::new);
    static final Block ROSTRUM=hidden("choir_rostrum",fixture(13),Stop::new);
    static final Block FOUNDRY=hidden("choir_foundry",fixture(10),Stop::new);
    static final IntegerProperty NOTE=IntegerProperty.create("undertone",0,11);
    static final Block TONE=block("undertone_stone",display(),Stone::new);
    static final Block SKYLINE=block("inverted_skyline",display(),Skyline::new);
    public static final EntityType<BellBelow> BELL;

    static {
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id("bell_below"));
        BELL=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                EntityType.Builder.of(BellBelow::new,MobCategory.MISC).sized(3.6f,6.5f)
                        .eyeHeight(5.3f).fireImmune().noSave().noLootTable().clientTrackingRange(8).build(key));
    }
    static void register(){FabricDefaultAttributeRegistry.register(BELL,BellBelow.createAttributes());}

    private static BlockBehaviour.Properties fixture(int level){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).lightLevel(s->level)
                .pushReaction(PushReaction.IMMOVEABLE).noLootTable();
    }
    private static BlockBehaviour.Properties display(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).noOcclusion().lightLevel(s->8);
    }

    static boolean authentic(ServerLevel w,BlockPos c){
        if(w.dimension()!=Spaceflight.MOON || c.getY()!=LunarDistricts.STREET
                || !w.hasChunkAt(c) || !w.hasChunkAt(c.south(8))
                || !w.getBlockState(c).is(HEART) || !w.getBlockState(c.south(8)).is(ROSTRUM))return false;
        // The old Gate lift is 62 blocks away. Never wake its chunk to
        // validate this site. Spacing may have changed since generation.
        var gate=c.south(InvertedPlan.NORTH);
        for(int spacing=2;spacing<=6;spacing++){
            var site=new LunarDistricts(1,true,spacing).nearby(w.getSeed(),gate);
            if(site.kind()==LunarDistricts.Kind.GATE && gate.equals(site.center()))return true;
        }
        return false;
    }

    private static String key(ServerPlayer p,BlockPos c){return "inverted/"+p.getStringUUID()+"/"+c.asLong();}
    static boolean won(ServerPlayer p,BlockPos c){return (GuildLedger.of(p.level()).flags(key(p,c))&DEFEATED)!=0;}
    static void win(ServerPlayer p,BlockPos c){
        if(!authentic(p.level(),c))return;
        var book=GuildLedger.of(p.level());
        String k=key(p,c);
        if((book.flags(k)&DEFEATED)!=0)return;
        book.add(k,DEFEATED);
        give(p,c,true);
    }
    private static void say(ServerPlayer p,String id){p.sendSystemMessage(Component.translatable("bell_below.jugcraft."+id));}
    private static void give(ServerPlayer p,BlockPos c,boolean trophy){
        var book=GuildLedger.of(p.level());
        String k=key(p,c);
        int bit=trophy ? COLLECTED : SALVAGED;
        if((book.flags(k)&bit)!=0){say(p,"collected");return;}
        // Exactly one stack of one. A full inventory leaves the receipt
        // pending at its fixture instead of dropping a prize for a passerby.
        if(!p.getInventory().add(new ItemStack(trophy ? SKYLINE : TONE))){
            say(p,trophy ? "pending" : "space");
            return;
        }
        book.add(k,bit);
        say(p,trophy ? "skyline" : "salvaged");
        p.level().playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.7f,.8f);
    }

    private static final class Stop extends Block {
        Stop(Properties p){super(p);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
            if(p.isSpectator() || !p.isAlive() || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(at))>36)return InteractionResult.FAIL;
            boolean salvage=s.is(FOUNDRY);
            var c=salvage ? at.offset(15,-11,1) : at.north(8);
            if(!authentic(p.level(),c)){say(p,"broken");return InteractionResult.SUCCESS;}
            if(salvage)give(p,c,false);
            else if((GuildLedger.of(p.level()).flags(key(p,c))&(DEFEATED|COLLECTED))==DEFEATED)give(p,c,true);
            else if(p.isShiftKeyDown())BellBelow.start(p,c);
            else say(p,"offer");
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Skyline extends StationFittings.Facing {
        private static final VoxelShape SHAPE=box(1,0,1,15,15,15);
        Skyline(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player p,BlockHitResult hit){
            if(p instanceof ServerPlayer sp)say(sp,"history");
            return InteractionResult.SUCCESS;
        }
    }

    /** Tap to ring, sneak-use to tune, pulse with redstone to ring once. */
    private static final class Stone extends Block {
        private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,3,15),box(3,3,3,13,13,13));
        private static final net.minecraft.world.level.block.state.properties.BooleanProperty POWER=
                net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;
        Stone(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(NOTE,0).setValue(POWER,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(NOTE,POWER);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        private static void ring(Level w,BlockPos at,int n){
            w.playSound(null,at,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,1f,(float)Math.pow(2,(n-6)/12.0));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p){
                int n=s.getValue(NOTE);
                if(p.isShiftKeyDown()){
                    if(!Authority.mayChange(p.level(),p,at))return InteractionResult.FAIL;
                    n=(n+1)%12;
                    w.setBlockAndUpdate(at,s.setValue(NOTE,n));
                    p.sendOverlayMessage(Component.translatable("bell_below.jugcraft.pitch",n+1));
                }
                ring(w,at,n);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void neighborChanged(BlockState s,Level w,BlockPos at,Block source,
                net.minecraft.world.level.redstone.Orientation orientation,boolean moving){
            if(w.isClientSide())return;
            boolean on=w.hasNeighborSignal(at);
            if(on==s.getValue(POWER))return;
            w.setBlock(at,s.setValue(POWER,on),Block.UPDATE_CLIENTS);
            if(on)ring(w,at,s.getValue(NOTE));
        }
    }

    private InvertedChoir(){}
}
