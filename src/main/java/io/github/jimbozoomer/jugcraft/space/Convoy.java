package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.LunarTimber.hidden;

/** The Ship That Came Home Twice. Each crew member's story is local to one berth and visitor.
 * Two public leads, a cargo exchange and an optional rescue fight all work without a station. */
final class Convoy {
    private static BlockBehaviour.Properties like(Block b){return BlockBehaviour.Properties.ofFullCopy(b);}
    static final Block BRONZE=block("draco_scales",metal(),Block::new);
    static final Block GRATE=block("amber_deck",metal().lightLevel(s->11),Block::new);
    static final Block VOID=block("rift_basalt",like(Blocks.STONE_BRICKS),Block::new);
    static final Block ECHO=block("memory_glass",like(Blocks.GLASS).noOcclusion(),p->new TransparentBlock(p){});
    static final Block DISCHARGE=block("signal_opal",like(Blocks.SEA_LANTERN).lightLevel(s->15),Block::new);

    private static Block marker(String id,int x,int h,int z){
        return hidden(id,like(Blocks.BEDROCK).noLootTable().pushReaction(PushReaction.IMMOVEABLE)
                .lightLevel(s->11),p->new Terminal(p,new BlockPos(x,h,z)));
    }
    static final Block PORT=marker("convoy_berth",0,0,0), INVOICE=marker("freight_invoice",0,2,-4),
            SURVIVOR=marker("dairy_beacon",-9,0,0), OBSERVER=marker("witness_beacon",9,0,0),
            RECORD=marker("echo_breakfast",19,1,0), WRECK=marker("broken_breakfast",-19,1,0),
            RAMP=marker("jailer_ramp",0,0,16), CELL=marker("jailer_deck",0,0,25),
            HOLD=marker("cargo_release",0,1,33);
    static final Block MEMORY=block("breakfast_projection",like(Blocks.AMETHYST_CLUSTER)
            .noOcclusion().lightLevel(s->9),Projection::new);

    static void register(){
        ConvoyCrew.register();
        DracoJailer.register();
    }
    static final int LEAD=1, CLEAR=2, FREE=4, FAMILY=8, ARCHIVE=16, PRIVATE=32;
    private static final int FILED=FAMILY|ARCHIVE|PRIVATE;
    private static String key(ServerPlayer p,BlockPos c){return "convoy/"+p.getStringUUID()+"/"+c.asLong();}
    static int done(ServerPlayer p,BlockPos c){return GuildLedger.of(p.level()).flags(key(p,c));}
    private static void add(ServerPlayer p,BlockPos c,int flags){GuildLedger.of(p.level()).add(key(p,c),flags);}
    static void say(ServerPlayer p,String id){
        p.sendSystemMessage(Component.translatable("convoy.jugcraft."+id).withColor(0x9fe9ff));
    }
    static boolean real(ServerLevel w,BlockPos c){
        if(w.dimension()!=MOON || c.getY()!=ReliefPlan.DECK || !w.hasChunkAt(c) || !w.getBlockState(c).is(PORT))return false;
        for(int n=2;n<=6;n++){
            var site=new LunarDistricts(1,true,n).nearby(w.getSeed(),c.north(48).west(ReliefPlan.EAST));
            if(site.kind()==LunarDistricts.Kind.BELL && ConvoyPlan.center(site).equals(c))return true;
        }
        return false;
    }

    static boolean shuttle(ServerPlayer p,BlockPos at,boolean outbound){
        var w=p.level();
        if(!ReliefJobs.canReach(p,at) || p.isVehicle() || p.isPassenger())return false;
        var c=outbound?at.south(32):at;
        var deck=c.north(32);
        if(!real(w,c) || !w.hasChunkAt(deck) || !w.getBlockState(deck).is(Relief.DOCK)){
            say(p,"absent");return false;
        }
        var dest=outbound?c:deck;
        if(!w.hasChunksAt(dest.offset(-1,0,-1),dest.offset(1,2,1))
                || !LunarArchive.arrive(p,dest.above(),true,180)){
            say(p,"blocked");return false;
        }
        if(outbound)say(p,"arrival");
        return true;
    }

    static void trace(ServerPlayer p,BlockPos c){add(p,c,LEAD);}
    static boolean cleared(ServerPlayer p,BlockPos c){return (done(p,c)&CLEAR)!=0;}
    static boolean canFight(ServerPlayer p,BlockPos arena){
        var c=arena.north(25);
        var w=p.level();
        return real(w,c) && w.hasChunkAt(arena) && w.hasChunkAt(c.south(16))
                && w.getBlockState(arena).is(CELL) && w.getBlockState(c.south(16)).is(RAMP)
                && (done(p,c)&(LEAD|CLEAR|FREE))==LEAD;
    }
    static void victory(ServerPlayer p,BlockPos arena){
        if(!canFight(p,arena))return;
        add(p,arena.north(25),CLEAR);
        say(p,"unlocked");
    }

    static void use(ServerPlayer p,BlockPos pos,Block block){
        if(!(block instanceof Terminal t) || !ReliefJobs.canReach(p,pos)
                || !p.level().getBlockState(pos).is(block))return;
        if(block==PORT){shuttle(p,pos,false);return;}
        var c=pos.subtract(t.offset);
        if(!real(p.level(),c))return;
        if(block==SURVIVOR || block==OBSERVER || block==INVOICE){
            meet(p,c,block);return;
        }
        if(block==WRECK){say(p,"wheel");return;}
        int flags=done(p,c);
        if(block==RECORD){
            // The seal is readable in chat too. No timed interaction or shaders required.
            say(p,"cup");
            if((flags&FREE)==0){trace(p,c);say(p,"lead");}
            return;
        }
        if((flags&FREE)!=0){say(p,"home");return;}
        if((flags&LEAD)==0){say(p,"first");return;}
        var stack=p.getMainHandItem();
        if(block==RAMP){
            if((flags&CLEAR)!=0){say(p,"unlocked");return;}
            if(stack.is(MoonDairy.CURD.asItem()) && stack.getCount()>=4){
                var arena=c.south(25);
                if(canFight(p,arena)){
                    stack.consume(4,p);
                    victory(p,arena);
                }else say(p,"blocked");
            }else if(p.isShiftKeyDown() && stack.isEmpty())DracoJailer.challenge(p,c.south(25));
            else say(p,"lead");
        }else if(block==HOLD){
            if((flags&CLEAR)==0){say(p,"lead");return;}
            add(p,c,FREE);
            p.level().playSound(null,pos,SoundEvents.IRON_DOOR_OPEN,SoundSource.BLOCKS,.8f,.75f);
            p.level().sendParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+.5,pos.getZ()-.2,24,.8,.3,.2,.08);
            say(p,"home");
        }else say(p,(flags&CLEAR)!=0?"unlocked":"lead");
    }

    static void meet(ServerPlayer p,BlockPos c,Block who){
        int choice=who==SURVIVOR?FAMILY:who==OBSERVER?ARCHIVE:PRIVATE;
        int flags=done(p,c);
        if((flags&FREE)==0){
            say(p,choice==FAMILY?"survivor":choice==ARCHIVE?"grey":"invoice");
            if(choice!=FAMILY)trace(p,c);
            if((done(p,c)&LEAD)!=0)say(p,cleared(p,c)?"unlocked":"lead");
            return;
        }
        if((flags&FILED)!=0){
            var held=p.getMainHandItem();
            if(choice==FAMILY && held.is(MoonDairy.CURD.asItem()) && held.getCount()>=2){
                if(!p.getInventory().add(new ItemStack(MoonDairy.GOLD.asItem()))){say(p,"space");return;}
                held.consume(2,p);
                say(p,"trade");
                return;
            }
            say(p,(flags&FAMILY)!=0?"family":(flags&ARCHIVE)!=0?"archive":"private");
            say(p,"offer");
            return;
        }
        if(!p.isShiftKeyDown() || !p.getMainHandItem().isEmpty()){
            say(p,"choice");
            say(p,choice==FAMILY?"send":choice==ARCHIVE?"donate":"keep");
            return;
        }
        if(!p.getInventory().add(new ItemStack(MEMORY))){say(p,"space");return;}
        add(p,c,choice);
        p.level().playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.7f,1.3f);
        say(p,choice==FAMILY?"family":choice==ARCHIVE?"archive":"private");
        say(p,"offer");
    }

    private static final class Terminal extends Block {
        final BlockPos offset;
        Terminal(BlockBehaviour.Properties props,BlockPos offset){super(props);this.offset=offset;}
        private static final VoxelShape TABLE=box(0,0,0,16,15,16);
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx){
            return this==RECORD || this==WRECK?TABLE:Shapes.block();
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState state,Level world,
                BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
            if(player instanceof ServerPlayer p && hand==InteractionHand.MAIN_HAND)use(p,pos,this);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,
                Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p)use(p,pos,this);
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Projection extends Block {
        private static final VoxelShape CASE=box(1,0,1,15,14,15);
        Projection(BlockBehaviour.Properties props){
            super(props);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.AGE_2,0));
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return CASE;
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            b.add(BlockStateProperties.AGE_2);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,
                Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && ReliefJobs.canReach(p,pos) && Authority.mayChange(w,p,pos)){
                int frame=(s.getValue(BlockStateProperties.AGE_2)+(p.isShiftKeyDown()?2:1))%3;
                if(w.setBlockAndUpdate(pos,s.setValue(BlockStateProperties.AGE_2,frame)))say(p,"frame."+frame);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
