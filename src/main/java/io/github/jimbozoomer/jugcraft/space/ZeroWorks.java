package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** Station Zero's film crew left a surface set, a transport line and three
 * incompatible accounts. A visitor can take prints without dismantling the set. */
final class ZeroWorks {
    static final BooleanProperty BURIED=BooleanProperty.create("buried");
    private static BlockBehaviour.Properties alloy(){
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(2).sound(SoundType.COPPER);
    }
    private static Block panel(String key){return block(key,alloy(),Block::new);}
    static final Block SHELL=panel("expedition_enamel"),RIB=panel("expedition_rib"),DECK=panel("expedition_grating"),
            LINE=panel("tram_guide"),EDGE=panel("platform_chevron"),BOX=panel("prop_crate"),PAD=panel("cabin_quilt"),
            SKY=panel("studio_sky"),HULL=panel("saucer_basalt"),RING=panel("saucer_silver");
    static final Block FOIL=panel("stage_foil"),WAINSCOT=panel("expedition_orange"),
            STRUT=block("stage_landing_foot",alloy().noOcclusion(),p->new Prop(p,Block.box(1,0,1,15,16,15))),
            CAB=block("stage_capsule",alloy().noOcclusion(),p->new Prop(p,Block.box(1,0,1,15,16,15))),
            DISH=block("stage_aerial",alloy().noOcclusion(),p->new Prop(p,Block.box(2,0,2,14,14,14))),
            PILLOW=block("expedition_pillow",alloy().noOcclusion(),p->new Prop(p,Block.box(0,0,0,16,9,16))),
            BERTH=block("expedition_bunk",alloy().noOcclusion(),p->new Prop(p,Block.box(0,0,0,16,7,16))),
            CASE=block("film_case",alloy().noOcclusion(),p->new Prop(p,Block.box(1,0,2,15,9,14)));
    static final Block LADDER=block("expedition_ladder",alloy().noOcclusion(),p->new LadderBlock(p){});
    static final Block STRIP=block("studio_strip_light",alloy().lightLevel(s->15),Block::new),
            GLOW=block("saucer_script",alloy().lightLevel(s->15),Block::new),
            GLASS=block("saucer_glass",alloy().lightLevel(s->10),Block::new),
            DUST=block("wind_packed_ochre",BlockBehaviour.Properties.ofFullCopy(OCHRE),Crust::new),
            MAST=block("zero_wind_mast",alloy().noOcclusion(),Mast::new),
            CALL=block("tram_bell",alloy().noOcclusion().lightLevel(s->8),Bell::new),
            CAMERA=block("expedition_camera",alloy().noOcclusion(),p->new Prop(p,Block.box(1,0,1,15,16,15))),
            SPOT=block("studio_floodlight",alloy().noOcclusion().lightLevel(s->15),p->new Prop(p,Block.box(2,0,2,14,16,14))),
            DISC=block("prop_saucer",alloy().noOcclusion(),p->new Prop(p,Block.box(1,0,1,15,11,15))),
            ORB=block("studio_earth",alloy().noOcclusion().lightLevel(s->9),p->new Prop(p,Block.box(1,1,1,15,15,15)));
    static final String[] TAKES={"first_step","empty_stage","last_arrival"};
    static final Block[] REELS=new Block[3],PRINTS=new Block[3];
    static void register(){
        for(int i=0;i<3;i++){
            int k=i;
            REELS[i]=block(TAKES[i]+"_reel",alloy().noOcclusion().lightLevel(s->5),p->new Reel(p,k));
            PRINTS[i]=block(TAKES[i]+"_print",alloy().noCollision(),p->new WallDisplay(p,2,14));
        }
    }

    static BlockPos site(ServerLevel w,BlockPos at){
        if(!w.dimension().equals(MARS))return null;
        var grid=CanalSites.of(w);
        if(!grid.enabled())return null;
        var c=ZeroSites.nearest(grid,at);
        return PortHistory.predatesSite(w,c) ? null : c;
    }
    static BlockPos reel(BlockPos c,int k){
        return switch(k){
            case 0 -> c.offset(-24,2,6);
            case 1 -> c.offset(-16,2,-9);
            default -> c.offset(25,-15,17);
        };
    }

    private static class Prop extends Block {
        private final VoxelShape shape;
        Prop(Properties p,VoxelShape shape){super(p);this.shape=shape;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return shape;}
    }

    private static final class Reel extends Prop {
        private static final IntegerProperty FRAME=IntegerProperty.create("frame",0,12);
        private final int take;
        Reel(Properties p,int take){
            super(p,box(1,0,4,15,14,12));
            this.take=take;
            registerDefaultState(defaultBlockState().setValue(FRAME,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FRAME);}
        // The image floats over the two spools. It never places a second block.
        // Everyone can watch the same take. A late viewer still gets their own
        // transcript and print without rewinding the scene for the first.
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource r){
            int frame=s.getValue(FRAME);
            if(frame==0)return;
            boolean end=frame==12 || !w.isEmptyBlock(at.above());
            w.setBlock(at,s.setValue(FRAME,end ? 0 : frame+1),UPDATE_CLIENTS);
            if(end){
                w.playSound(null,at,SoundEvents.LEVER_CLICK,SoundSource.RECORDS,.45f,.55f);
                return;
            }
            w.playSound(null,at,SoundEvents.NOTE_BLOCK_HAT.value(),SoundSource.RECORDS,.23f,frame%2==0 ? .74f : .91f);
            if(take==0 && frame%3==1)
                w.playSound(null,at,SoundEvents.SAND_STEP,SoundSource.RECORDS,.9f,.65f+frame*.04f);
            if(take==1 && frame<=5)
                w.playSound(null,at,SoundEvents.CHAIN_STEP,SoundSource.RECORDS,.55f,.8f+frame*.09f);
            if(take>0 && (frame==4 || frame==8))
                w.playSound(null,at,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.RECORDS,.7f,1.12f);
            if(take==2 && frame%2==1)TideArchive.answerNote(w,at,(frame-1)/2);
            w.scheduleTick(at,this,12);
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level level,BlockPos at,Player player,
                                                        InteractionHand hand,BlockHitResult hit){
            if(!held.is(Items.PAPER))return InteractionResult.TRY_WITH_EMPTY_HAND;
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                held.consume(1,p);
                Milkglass.give(p,new ItemStack(PRINTS[take]));
                p.level().playSound(null,at,SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,SoundSource.BLOCKS,1,.8f);
                tell(p,"developed");
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var w=p.level();
                var c=site(w,at);
                if(c!=null && at.equals(reel(c,take))){
                    PortKeepsakes.witness(p,take);
                    String key="negative/"+c.asLong()+"/"+p.getStringUUID();
                    var book=GuildLedger.of(w);
                    if((book.flags(key)&(1<<take))==0){
                        book.add(key,1<<take);
                        Milkglass.give(p,new ItemStack(this));
                        Milkglass.give(p,new ItemStack(PRINTS[take]));
                    }
                }
                if(!w.isEmptyBlock(at.above()))tell(p,"projection_space");
                else if(s.getValue(FRAME)==0 && Authority.mayChange(w,p,at)){
                    w.playSound(null,at,SoundEvents.LEVER_CLICK,SoundSource.RECORDS,.7f,.65f);
                    w.setBlock(at,s.setValue(FRAME,1),UPDATE_CLIENTS);
                    w.scheduleTick(at,this,12);
                }
                tell(p,"take_"+take);
                tell(p,"print_hint");
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Bell extends Prop {
        Bell(Properties p){super(p,box(2,0,2,14,15,14));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator())StudioTram.call(p,at);
            return InteractionResult.SUCCESS;
        }
    }

    // Old saves have no provenance for packed ochre. Keep them on the manual
    // route. Fresh terrain opts in explicitly, and mining resets provenance.
    private static final class Crust extends Block {
        Crust(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(BURIED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BURIED);}
    }

    static Iterable<BlockPos> curtain(BlockPos c){
        return BlockPos.betweenClosed(c.offset(-20,1,10),c.offset(-16,4,11));
    }
    static boolean wind(ServerLevel w,ServerPlayer p,BlockPos c){
        var at=ZeroSites.mast(c);
        if(!w.hasChunkAt(at) || w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                at.getX(),at.getZ())>at.getY()+1)return false;
        var state=w.getBlockState(at);
        if(!state.is(MAST) || state.getValue(Mast.GUST)!=0)return false;
        if(!sweep(w,p,c,true))return false;
        for(var visitor:w.players())if(at.closerThan(visitor.blockPosition(),48))tell(visitor,"wind_open");
        return true;
    }

    private static boolean crust(BlockState s,boolean natural){
        return s.is(DUST) && (!natural || s.getValue(BURIED));
    }

    // Check every affected cell before removing any. Natural gusts never
    // touch player-laid crust. Both paths respect the visitor's permissions.
    private static boolean sweep(ServerLevel w,ServerPlayer p,BlockPos c,boolean natural){
        var at=ZeroSites.mast(c);
        var remove=new java.util.ArrayList<BlockPos>();
        for(var q:curtain(c)){
            if(!w.hasChunkAt(q))return false;
            if(crust(w.getBlockState(q),natural))remove.add(q.immutable());
        }
        if(natural && remove.isEmpty())return false;
        if(!Authority.mayChange(w,p,at))return false;
        for(var q:remove)if(!Authority.mayChange(w,p,q))return false;
        for(var q:remove)if(crust(w.getBlockState(q),natural))
            w.setBlockAndUpdate(q,Blocks.AIR.defaultBlockState());
        if(!natural)tell(p,remove.isEmpty() ? "studio" : "uncovered");
        w.setBlock(at,MAST.defaultBlockState().setValue(Mast.GUST,8),Block.UPDATE_CLIENTS);
        w.scheduleTick(at,MAST,1);
        return true;
    }

    private static final class Mast extends Prop {
        private static final IntegerProperty GUST=IntegerProperty.create("gust",0,8);
        Mast(Properties p){
            super(p,box(2,0,2,14,16,14));
            registerDefaultState(defaultBlockState().setValue(GUST,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(GUST);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var w=p.level();
                var c=site(w,at);
                if(c==null || !ZeroSites.mast(c).equals(at)){tell(p,"off_site");return InteractionResult.SUCCESS;}
                if(s.getValue(GUST)==0 && !sweep(w,p,c,false))tell(p,"sealed");
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource r){
            int n=s.getValue(GUST);
            if(n==0)return;
            w.playSound(null,at,SoundEvents.ELYTRA_FLYING,SoundSource.BLOCKS,.8f,1.25f-n*.07f);
            for(int i=0;i<9;i++){
                double a=(8-n)*.72+i*.62;
                w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,OCHRE.defaultBlockState()),
                        at.getX()+.5+4*Math.sin(a),at.getY()+.4+i*.32,at.getZ()-4+1.7*Math.cos(a),
                        n*2,1,.45,.6,.09);
            }
            w.setBlock(at,s.setValue(GUST,n-1),UPDATE_CLIENTS);
            if(n>1)w.scheduleTick(at,this,10);
        }
    }
}
