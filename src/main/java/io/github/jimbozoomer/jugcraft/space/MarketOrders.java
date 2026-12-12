package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.agriculture.Seat;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.say;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.StationFittings.FACE;

/** The cooperatives resupply an orbital crew at Overworld dawn. No shared
 * chest, currency or daily reset scan. Each order remembers the last delivery. */
final class MarketOrders {
    static final IntegerProperty DIAL=IntegerProperty.create("dial",0,7);
    static final Block CART=block("lunar_market_cart",wood(),Cart::new);
    static final Block CHAIR=block("orbital_observation_chair",wood(),SeatBlock::new);
    static final Block CLOCK=block("earthrise_clock",wood().lightLevel(s->6),p->new Dial(p,false));
    static final Block ORRERY=block("guild_orrery",wood().lightLevel(s->9),p->new Dial(p,true));
    private static BlockBehaviour.Properties wood(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion();
    }
    static void register(){}
    static Site town(ServerLevel w,BlockPos at){
        if(!w.dimension().equals(MOON))return null;
        for(int spacing=2;spacing<=6;spacing++){
            var site=new LunarDistricts(1,true,spacing).nearby(w.getSeed(),at);
            if(site.kind()==Kind.MILK && site.center().closerThan(at,32) && authentic(w,site))return site;
        }
        return null;
    }
    static String ticket(ServerPlayer p,Site site,int order){
        return "shipment/"+site.center().asLong()+"/"+p.getStringUUID()+"/"+order;
    }
    record Order(ItemLike first,int count,ItemLike extra,int amount,Block prize){}
    static Order[] orders(int day,BlockPos center){
        int n=CheeseFair.special(day,center);
        return new Order[]{
            new Order(MoonDairy.wedge(CheeseFair.WHEELS[n]),2,Milkglass.CLOVER,4,CLOCK),
            new Order(CheeseFair.WHEELS[(n+1)%4],1,MoonSupper.TOAST,2,CHAIR),
            new Order(CheeseFair.WHEELS[(n+2)%4],2,MoonSupper.POT,1,ORRERY)
        };
    }
    static void open(ServerPlayer p,BlockPos at){
        ServerLevel w=p.level();
        Site site=town(w,at);
        Vec3 center=Vec3.atCenterOf(at);
        if(site==null){say(p,"cart_home");return;}
        int day=CheeseFair.day(w);
        GuildLedger ledger=GuildLedger.of(w);
        MerchantOffers offers=new MerchantOffers();
        var orders=orders(day,site.center());
        for(int i=0;i<orders.length;i++){
            Order o=orders[i];
            var offer=new MerchantOffer(new ItemCost(o.first,o.count),Optional.of(new ItemCost(o.extra,o.amount)),
                new ItemStack(o.prize),1,0,0);
            if(ledger.flags(ticket(p,site,i))>day)offer.setToOutOfStock();
            offers.add(offer);
        }
        var counter=new Lunaryan.Counter(p,center,offers,
            user->user.level()==w && user.distanceToSqr(center)<=36 && w.getBlockState(at).is(CART)
                && CheeseFair.day(w)==day && authentic(w,site),
            offer->ledger.set(ticket(p,site,offers.indexOf(offer)),day+1));
        if(!counter.stillValid(p))return;
        say(p,"orders");
        counter.openTradingScreen(p,Component.translatable("district.jugcraft.shipments"),1);
    }

    static final class Cart extends CheeseFair.Cabinet {
        private static final Map<Direction,VoxelShape> EMPTY=Shapes.rotateHorizontal(Shapes.or(
            box(0,0,2,16,8,14),box(1,8,12,15,14,14)));
        private static final Map<Direction,VoxelShape> FULL=Shapes.rotateHorizontal(Shapes.or(
            EMPTY.get(Direction.NORTH),box(3,8,3,13,13,12)));
        Cart(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return (s.getValue(CheeseFair.DISPLAY)==0 ? EMPTY : FULL).get(s.getValue(FACE));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player.isSecondaryUseActive() || s.getValue(CheeseFair.DISPLAY)==0){
                if(player instanceof ServerPlayer p)open(p,at.immutable());
                return InteractionResult.SUCCESS;
            }
            return super.useWithoutItem(s,w,at,player,hit);
        }
    }

    private static final class SeatBlock extends StationFittings.Facing implements Seat.Sittable {
        private static final Map<Direction,VoxelShape> SHAPE=Shapes.rotateHorizontal(Shapes.or(
            box(3,0,3,13,5,13),box(1,5,1,15,8,15),box(1,8,1,3,11,13),
            box(13,8,1,15,11,13),box(2,8,12,14,16,15)));
        SeatBlock(Properties p){super(p);}
        @Override public double seatHeight(BlockState s){return .5;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return SHAPE.get(s.getValue(FACE));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player p,BlockHitResult hit){
            if(w instanceof ServerLevel sw)Seat.sit(sw,at,s,p);
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Dial extends StationFittings.Facing {
        private static final VoxelShape SHAPE=Shapes.or(box(2,0,2,14,3,14),box(1,3,1,15,15,15));
        private static final Map<Direction,VoxelShape> CLOCK_SHAPE=Shapes.rotateHorizontal(box(2,0,5,14,15,11));
        private final boolean maps;
        Dial(Properties p,boolean maps){
            super(p);
            this.maps=maps;
            registerDefaultState(defaultBlockState().setValue(DIAL,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(DIAL);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return maps ? SHAPE : CLOCK_SHAPE.get(s.getValue(FACE));
        }
        @Override protected void onPlace(BlockState s,Level w,BlockPos at,BlockState old,boolean moving){
            super.onPlace(s,w,at,old,moving);
            if(!w.isClientSide() && !old.is(this))w.scheduleTick(at,this,1);
        }
        @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource random){
            // Update only at instrument resolution. No renderer, entity or chunk ticket.
            long t=maps ? w.getGameTime() : w.getServer().overworld().getOverworldClockTime();
            int step=maps ? 80 : 3000;
            int dial=Math.floorMod(Math.floorDiv(t,step),8);
            if(s.getValue(DIAL)!=dial)w.setBlock(at,s.setValue(DIAL,dial),Block.UPDATE_CLIENTS);
            w.scheduleTick(at,this,maps ? step-Math.floorMod(t,step) : 100);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p){
                var server=p.level().getServer();
                if(maps){
                    boolean local=w.dimension().equals(MOON);
                    var moon=server.getLevel(MOON);
                    if(moon==null || !of(moon).enabled()){say(p,"no_map");return InteractionResult.SUCCESS;}
                    say(p,local ? "local_sky" : "distant_sky");
                    var origin=local ? at.atY(0) : BlockPos.ZERO;
                    for(var k:Kind.values())MoonTown.bearing(p,k,p.isSecondaryUseActive(),moon,origin);
                }else{
                    int t=Math.floorMod(server.overworld().getOverworldClockTime(),24000);
                    int minutes=(t*1440/24000+360)%1440;
                    say(p,"earth_time",String.format(Locale.ROOT,"%02d:%02d",minutes/60,minutes%60),
                        (24000-t+19)/20);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
}
