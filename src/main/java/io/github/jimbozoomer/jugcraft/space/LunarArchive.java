package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.List;
import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Three surviving accounts of first contact. The archive is a public workshop,
 * so even the hundredth traveler can record its song. */
public final class LunarArchive {
    static final int DEPTH=20;
    private static final String[] TALES={"market","choir","signal"};
    private static final int[][] MUSIC={
        {0,4,7,12,9,7,4,-1,2,5,9,7,4,2,0,-1},
        {12,11,7,3,0,-1,7,6,10,6,3,2,0,-1,0,-1},
        {0,-1,7,7,3,-1,10,-1,2,-1,9,9,5,-1,12,-1}
    };
    static final IntegerProperty PANEL=IntegerProperty.create("panel",0,8);
    private static final IntegerProperty BEAT=IntegerProperty.create("beat",0,16);
    public static final Block SEAL=block("archive_seal",stone().lightLevel(s->7),Block::new);
    public static final Block[] MURALS=new Block[3], BOXES=new Block[3];
    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_BRICKS).strength(2,6);
    }
    static void register() {
        for (int i=0;i<TALES.length;i++) {
            final int index=i;
            MURALS[i]=block("lunar_"+TALES[i]+"_mural",stone().lightLevel(s->6),Panel::new);
            BOXES[i]=block("lunar_"+TALES[i]+"_music_box",stone().noOcclusion()
                    .lightLevel(s->s.getValue(BEAT)>0 ? 14 : 6),p->new MusicBox(p,index));
        }
    }

    static int pitch(int story,int beat){return MUSIC[story][beat];}

    static int tale(BlockPos pos) {
        // Every east-west run of three survey sectors contains all three histories.
        return Math.floorMod(Math.floorDiv(pos.getX(),ChoirField.SPAN)+2*Math.floorDiv(pos.getZ(),ChoirField.SPAN),3);
    }

    /** Check the entire envelope before the first write. No carving into another
     * feature, dimension, base, old chunk or the bottom boundary. */
    static boolean fits(WorldGenLevel w,BlockPos c) {
        var o=c.below(DEPTH);
        if (o.getY()-2<=w.getMinY()) return false;
        for (var at:BlockPos.betweenClosed(o.offset(-6,-1,-6),o.offset(6,9,6)))
            if (!ChoirField.natural(w,at)) return false;
        return true;
    }

    static void build(WorldGenLevel w,BlockPos c) {
        BlockPos o=c.below(DEPTH);
        int story=tale(c);
        for (var cursor:BlockPos.betweenClosed(o.offset(-6,-1,-6),o.offset(6,9,6))) {
            int x=cursor.getX()-o.getX(),z=cursor.getZ()-o.getZ(),h=cursor.getY()-o.getY();
            int u=Math.abs(x),v=Math.abs(z);
            Block material=Blocks.AIR;
            if (h==-1) {
                material=PAVERS;
                if (u==4 || v==4) material=IVORY;
                if ((u==3 && v<=3) || (v==3 && u<=3)) material=INLAY;
                if (u+v==2) material=LIGHT;
                if (x==0 && z==2) material=SEAL;
            } else if (h==9) material=u+v<3 ? LIGHT : INLAY;
            else if (u==6 || v==6 || u+v>=10 || h>=7 && Math.max(u,v)>=12-h)
                material=h==1 || h==7 ? INLAY : ASHLAR;
            else if (u==4 && (v==3 || z==0)) material=h==0 || h==6 ? INLAY : h==5 ? LIGHT : IVORY;
            else if (u==5 && (z==2 || z==-2)) material=h==2 ? LIGHT : h==3 ? CROWN : ASHLAR;
            else if (z==-5 && u<=2 && h<=6) material=h==0 || h==6 || u==2 ? INLAY : IVORY;
            else if (z==-4 && u<=2 && h==0) material=IVORY;
            else if (z==-4 && u==2 && h==1) material=LIGHT;
            else if (z==5 && u<=2 && h==1) material=x==0 ? CROWN : LunarTimber.WILLOW.shelf;
            else if (z==5 && u<=2 && (h==0 || h==2)) material=IVORY;
            else if (u==5 && v==1 && h==0) material=IVORY;
            else if (u==5 && v==1 && h==1) material=story==0 ? LunarTimber.WILLOW.shelf : story==1 ? CROWN : LIGHT;
            else if (x==0 && z==2 && h==0) material=CANTOR;
            var state=material.defaultBlockState();
            if (z==-5 && u<=1 && h>=2 && h<=4)
                // Looking north, east is on the right.
                state=MURALS[story].defaultBlockState().setValue(PANEL,(4-h)*3+x+1);
            w.setBlock(cursor.immutable(),state,Block.UPDATE_CLIENTS);
        }
    }

    static boolean lower(ServerLevel w,BlockPos at) {
        return w.dimension().equals(MOON) && w.getBlockState(at.below()).is(SEAL)
                && ChoirField.local(w.getSeed(),at).equals(at.north(2).atY(0));
    }
    private static void tell(ServerPlayer p,String key,Object... args) {
        p.sendSystemMessage(Component.translatable("choir.jugcraft."+key,args));
    }

    static void record(ServerPlayer p,BlockPos at,ItemStack crystal) {
        int story=tale(at);
        if (p.isSpectator() || !lower(p.level(),at) || !crystal.is(SELENITE.asItem()) || crystal.isEmpty()) return;
        if (!p.getInventory().add(new ItemStack(BOXES[story]))) {
            tell(p,"make_room"); return;
        }
        crystal.consume(1,p);
        p.level().playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,.75f);
        tell(p,"story_"+TALES[story]);
        tell(p,"recorded");
        Mars.tell(p,"moon_reply");
    }

    static void read(ServerPlayer p,BlockPos at) {
        tell(p,"story_"+TALES[tale(at)]);
        tell(p,"archive");
        MoonTown.announce(p,at.south(2));
    }

    static void lift(ServerPlayer p,BlockPos at) {
        ServerLevel w=p.level();
        if (!w.dimension().equals(MOON) || p.isPassenger() || !p.isAlive()) return;
        boolean up=lower(w,at);
        BlockPos dest=up ? at.above(DEPTH) : at.below(DEPTH);
        if (!w.getBlockState(dest).is(CANTOR) || !(up ? !lower(w,dest) : lower(w,dest))) {
            tell(p,"no_lift"); return;
        }
        if (!up && !Visits.of(w).knows(p,at.north(2))) { tell(p,"locked"); return; }
        if (!arrive(p,dest,up,180)) { tell(p,"blocked"); return; }
        if (!up) read(p,dest);
    }

    static boolean arrive(ServerPlayer p,BlockPos dest,boolean up,float facing) {
        ServerLevel w=p.level();
        // No terrain edits, invulnerability, or ownership bypass. A visitor who
        // mined down to the room can always take a working return lift.
        for (BlockPos feet:List.of(dest.north(),dest.east(),dest.west(),dest.south())) {
            Vec3 v=Vec3.atBottomCenterOf(feet);
            AABB box=p.getDimensions(Pose.STANDING).makeBoundingBox(v);
            if (!w.getWorldBorder().isWithinBounds(box) || !w.noCollision(p,box) || w.containsAnyLiquid(box)
                    || !w.getBlockState(feet.below()).isCollisionShapeFullBlock(w,feet.below())
                    || !w.getEntities(p,box,e->e.isAlive() && !e.isSpectator()).isEmpty()) continue;
            if (!w.isEmptyBlock(feet) || !w.isEmptyBlock(feet.above())) continue;
            if (!p.teleportTo(w,v.x,v.y,v.z,Set.of(),facing,up ? 10 : -5,true)) return false;
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance=0;
            w.playSound(null,feet,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,up ? 1.4f : .65f);
            return true;
        }
        return false;
    }

    /** Columns read the same from either face. Place across a wall to continue
     * the scene. A manual cycle repairs corners or starts a different crop. */
    static class Panel extends Block {
        // The property and size must be constants. Block builds its state
        // definition inside super(), before any subclass fields are available.
        IntegerProperty tile(){return PANEL;}
        int size(){return 3;}
        Panel(Properties props) {
            super(props);
            registerDefaultState(defaultBlockState().setValue(tile(),size()*size()/2));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(tile()); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var neighbor=ctx.getLevel().getBlockState(ctx.getClickedPos().relative(ctx.getClickedFace().getOpposite()));
            int n=neighbor.is(this) ? neighbor.getValue(tile()) : -1;
            if (n<0) {
                // Most wall tiles are placed against backing, so check the four
                // neighboring tiles in the visible plane as well.
                var right=ctx.getHorizontalDirection().getClockWise();
                for (var dir:List.of(Direction.DOWN,Direction.UP,right,right.getOpposite())) {
                    var s=ctx.getLevel().getBlockState(ctx.getClickedPos().relative(dir));
                    if (s.is(this)) return extend(s.getValue(tile()),dir.getOpposite(),right);
                }
                return defaultBlockState();
            }
            return extend(n,ctx.getClickedFace(),ctx.getHorizontalDirection().getClockWise());
        }
        private BlockState extend(int n,Direction dir,Direction right) {
            int x=n%size(),y=n/size();
            if (dir==Direction.UP) y--;
            if (dir==Direction.DOWN) y++;
            if (dir==right) x++;
            if (dir==right.getOpposite()) x--;
            return defaultBlockState().setValue(tile(),Math.floorMod(y,size())*size()+Math.floorMod(x,size()));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(w,p,pos)) {
                int n=Math.floorMod(s.getValue(tile())+(p.isSecondaryUseActive() ? -1 : 1),size()*size());
                w.setBlockAndUpdate(pos,s.setValue(tile(),n));
                p.sendOverlayMessage(Component.translatable("choir.jugcraft.panel",n/size()+1,n%size()+1));
            }
            return InteractionResult.SUCCESS;
        }
    }

    static final class MusicBox extends Block {
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player p,InteractionHand hand,BlockHitResult hit){
            return ShoreReply.fromMoon(p,held,song) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        private final int song;
        private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,5,15),box(3,5,3,13,15,13));
        MusicBox(Properties props,int song) {
            super(props); this.song=song;
            registerDefaultState(defaultBlockState().setValue(BEAT,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(BEAT); }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx) { return SHAPE; }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(w,p,pos)) {
                if (s.getValue(BEAT)==0) {
                    w.setBlock(pos,s.setValue(BEAT,1),Block.UPDATE_CLIENTS);
                    w.scheduleTick(pos,this,1);
                    tell(p,"story_"+TALES[song]);
                } else w.setBlock(pos,s.setValue(BEAT,0),Block.UPDATE_CLIENTS);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos pos,RandomSource random) {
            int beat=s.getValue(BEAT);
            if (beat==0) return;
            int note=MUSIC[song][beat-1];
            if (note>=0) {
                var voice=song==0 ? SoundEvents.NOTE_BLOCK_CHIME : song==1 ? SoundEvents.NOTE_BLOCK_HARP : SoundEvents.NOTE_BLOCK_BELL;
                w.playSound(null,pos,voice.value(),SoundSource.RECORDS,.8f,(float)(.7*Math.pow(2,note/12.0)));
                if (beat%4==1) w.playSound(null,pos,SoundEvents.NOTE_BLOCK_BASS.value(),SoundSource.RECORDS,.5f,.65f);
                w.sendParticles(ParticleTypes.NOTE,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,0,note/24.,0,0,1);
            }
            w.setBlock(pos,s.setValue(BEAT,beat==16 ? 0 : beat+1),Block.UPDATE_CLIENTS);
            if (beat<16) w.scheduleTick(pos,this,song==0 ? 5 : song==1 ? 8 : 6);
        }
    }
    private LunarArchive() {}
}
