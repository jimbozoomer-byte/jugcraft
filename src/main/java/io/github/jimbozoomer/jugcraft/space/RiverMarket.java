package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

/** Moored boats. Only the three marked berths in each city have a charter.
 * The charts hold their bearing across chunk loads and can be passed to friends. */
final class RiverMarket extends Block {
    private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape DECK_SHAPE=box(0,0,0,16,10,16);
    private static final VoxelShape NS=Shapes.or(box(1,0,0,15,10,16),box(4,10,0,12,16,16));
    private static final VoxelShape EW=Shapes.or(box(0,0,1,16,10,15),box(0,10,4,16,16,12));
    static final Block PROW=piece("reed_skiff_prow",false);
    static final Block DECK=piece("reed_chart_deck",true);
    static final String[] NAMES={"water_stair","twin_sails","wind_harp"};
    static final Item[] CHARTS=new Item[NAMES.length];
    static {
        for(int i=0;i<NAMES.length;i++){
            int destination=i;
            CHARTS[i]=item(NAMES[i]+"_chart",p->new Chart(p,destination));
        }
    }
    static void register(){}
    private final boolean deck;
    private static Block piece(String key,boolean deck){
        return block(key,Properties.of().strength(1).sound(SoundType.BAMBOO).noOcclusion(),p->new RiverMarket(p,deck));
    }
    private RiverMarket(Properties p,boolean deck){
        super(p);
        this.deck=deck;
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
    static BlockState facing(Block b,Direction dir){return b.defaultBlockState().setValue(FACE,dir);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){return facing(this,ctx.getHorizontalDirection());}
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.setValue(FACE,m.mirror(s.getValue(FACE)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        return deck ? DECK_SHAPE : s.getValue(FACE).getAxis()==Direction.Axis.X ? EW : NS;
    }
    static BlockPos berth(BlockPos c){return c.offset(-2,0,10);}
    private static boolean moored(BlockPos c,BlockPos at){
        return berth(c).equals(at) || c.offset(2,0,20).equals(at) || c.offset(-2,0,28).equals(at);
    }
    private static boolean trading(ServerPlayer p,BlockPos at,BlockPos c){
        var w=p.level();
        if(!p.isAlive() || p.isSpectator() || !w.dimension().equals(MARS) || !p.blockPosition().closerThan(at,7)
                || !w.getBlockState(at).is(DECK) || !CanalSites.of(w).enabled() || !Martian.open(w,c))return false;
        for(int dz=-1;dz<=1;dz++){
            var pos=at.below().offset(0,0,dz);
            if(!w.hasChunkAt(pos))return false;
            var tile=w.getBlockState(pos);
            if(!tile.is(CHANNEL) || !tile.getValue(WET))return false;
        }
        return true;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos at,Player player,BlockHitResult hit){
        if(this!=DECK)return InteractionResult.PASS;
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            var w=p.level();
            var c=CanalSites.of(w).nearest(w.getSeed(),at);
            if(!w.dimension().equals(MARS) || !moored(c,at)){tell(p,"model");return InteractionResult.SUCCESS;}
            if(!trading(p,at,c)){tell(p,"dry_quay",c.getX(),c.getZ()+6);return InteractionResult.SUCCESS;}
            var stock=charts(CanalSites.variant(w.getSeed(),c));
            new Lunaryan.Counter(p,Vec3.atCenterOf(at),stock,user->trading(user,at,c),offer->{})
                    .openTradingScreen(p,getName(),1);
        }
        return InteractionResult.SUCCESS;
    }

    static MerchantOffers charts(int region){
        var stock=new MerchantOffers();
        for(var chart:CHARTS)Lunaryan.sell(stock,FIG,2,chart,1);
        Lunaryan.sell(stock,LOAF,1,PROW,2);
        Lunaryan.sell(stock,LOAF,1,DECK,1);
        if(region==0)Lunaryan.sell(stock,LOAF,1,SunsetGlass.EYE,1);
        return stock;
    }

    // A fixed search over predicted sites. Reading a chart never requests remote chunks.
    static BlockPos find(CanalSites grid,long seed,BlockPos from,int variant){
        if(!grid.enabled())return null;
        int span=16*grid.spacing();
        int i=Math.floorDiv(from.getX()-110+span/2,span),j=Math.floorDiv(from.getZ()-48+span/2,span);
        var here=from.atY(CanalSites.STREET);
        double distance=Double.POSITIVE_INFINITY;
        BlockPos best=null;
        for(int x=i-4;x<=i+4;x++)for(int z=j-4;z<=j+4;z++){
            var site=grid.center(seed,x,z);
            double d=site.distSqr(here);
            if(d<80*80 || d>=distance || CanalSites.variant(seed,site)!=variant)continue;
            distance=d;
            best=site;
        }
        return best;
    }
    static final class Chart extends Item {
        static final String MARK="martian_plaza";
        private final int variant;
        Chart(Properties p,int variant){super(p.stacksTo(1));this.variant=variant;}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer p && !p.isSpectator()){
                var w=p.level();
                boolean orbit=variant==0 && w.dimension().equals(ORBIT);
                if(orbit)w=w.getServer().getLevel(MARS);
                if(w==null || !w.dimension().equals(MARS)){tell(p,"chart_world");return InteractionResult.SUCCESS;}
                var grid=CanalSites.of(w);
                if(!grid.enabled()){tell(p,"disabled");return InteractionResult.SUCCESS;}
                var held=p.getItemInHand(hand);
                BlockPos dest=ChartBearing.pin(held.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY),MARK);
                if(p.isSecondaryUseActive() || dest==null || CanalSites.variant(w.getSeed(),dest)!=variant
                        || !grid.nearest(w.getSeed(),dest).equals(dest)){
                    dest=find(grid,w.getSeed(),orbit ? BlockPos.ZERO : p.blockPosition(),variant);
                    if(dest==null){tell(p,"chart_empty");return InteractionResult.SUCCESS;}
                    long packed=dest.asLong();
                    CustomData.update(DataComponents.CUSTOM_DATA,held,t->t.putLong(MARK,packed));
                }
                if(orbit){OrbitalSurvey.show(p,dest);return InteractionResult.SUCCESS;}
                int dx=dest.getX()-p.blockPosition().getX(),dz=dest.getZ()-p.blockPosition().getZ();
                tell(p,"chart",held.getHoverName(),dest.getX(),dest.getZ(),Math.abs(dx),
                        direction(dx<0 ? "west" : "east"),Math.abs(dz),direction(dz<0 ? "north" : "south"));
            }
            return InteractionResult.SUCCESS;
        }
        private net.minecraft.network.chat.Component direction(String key){
            return net.minecraft.network.chat.Component.translatable("mars.jugcraft."+key);
        }
    }
}
