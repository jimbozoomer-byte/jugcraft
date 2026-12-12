package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.check;
import static io.github.jimbozoomer.jugcraft.space.MarsGameTests.touch;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.StudioTram.*;
import static io.github.jimbozoomer.jugcraft.space.ZeroWorks.*;

/** Paired survival fixture. Travel between scenes is shortened, but the clues,
 * archive gifts, printing, seats and return journey use the actual public sites. */
public final class StudioVisit {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static ServerPlayer lead(MinecraftServer s){return s.getPlayerList().getPlayerByName("MusicLead");}
    private static ServerLevel mars(MinecraftServer s){return s.getLevel(MARS);}
    private static BlockPos city(MinecraftServer s){
        var w=mars(s);
        return CanalSites.of(w).nearest(w.getSeed(),BlockPos.ZERO);
    }
    private static BlockPos depot(MinecraftServer s){return ZeroSites.find(mars(s),city(s),null);}
    private static StudioTram car(MinecraftServer s){return (StudioTram)mars(s).getEntity(id(depot(s)));}
    private static void visit(ServerPlayer p,ServerLevel w,BlockPos q,float yaw){
        p.teleportTo(w,q.getX()+.5,q.getY(),q.getZ()+.5,Set.of(),yaw,6,true);
    }
    private static void hold(ServerPlayer p,Item item){
        var inv=p.getInventory();
        for(int i=0;i<36;i++){
            var stack=inv.getItem(i);
            if(item==null ? stack.isEmpty() : stack.is(item)){
                var old=p.getMainHandItem();
                inv.setItem(i,old);
                p.setItemInHand(HAND,stack);
                return;
            }
        }
        throw new AssertionError("Missing "+item+" for "+p.getName().getString());
    }
    private static void use(ServerPlayer p,BlockPos at){
        p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),HAND,
                new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
    }

    public static void shore(MinecraftServer s){
        var w=mars(s);
        var c=city(s);
        var a=lead(s);
        for(var p:s.getPlayerList().getPlayers())p.setGameMode(GameType.SURVIVAL);
        visit(a,w,TideArchive.seal(c).south(),180);
        visit(a,w,TideArchive.seal(c).south(),180);
        for(int i=0;i<3;i++){
            var dial=TideArchive.dial(c,i);
            var mark=w.getBlockState(TideArchive.wall(c,2-i)).getValue(TideArchive.MARK);
            for(int j=0;j<mark;j++)touch(a,dial);
        }
        check(TideArchive.answer(a,TideArchive.seal(c)),"Read the original three marks");
        for(var p:s.getPlayerList().getPlayers()){
            var q=TideArchive.record(c);
            visit(p,w,q.south(p==a ? 1 : 2),180);
            touch(p,q);
            check(p.getInventory().countItem(TideArchive.RECORD.asItem())==1,"Personal memory");
            if(p==a){
                p.getInventory().add(new ItemStack(SELENITE,2));
                hold(p,SELENITE.asItem());
                use(p,q);
                check(p.getMainHandItem().getCount()==1 && p.getInventory().countItem(TideArchive.RECORD.asItem())==2,
                        "Replace a lost memory for one crystal");
            }
            hold(p,null);
        }
    }
    public static void choir(MinecraftServer s){
        var w=s.getLevel(MOON);
        var court=ChoirGameTests.find(w);
        var top=court.south(2);
        var lower=top.below(LunarArchive.DEPTH);
        for(var p:s.getPlayerList().getPlayers()){
            visit(p,w,top.south(),180);
            ChoirGameTests.play(p,court);
            hold(p,null);
            p.setShiftKeyDown(true);
            try{use(p,top);}finally{p.setShiftKeyDown(false);}
            check(p.getBlockY()==lower.getY(),"Solved personal descent");
            if(p==lead(s)){
                hold(p,TideArchive.RECORD.asItem());
                use(p,lower);
                check(p.getMainHandItem().is(TideArchive.RECORD.asItem()),"Cantor keeps the original intact");
            }else{
                p.getInventory().add(new ItemStack(SELENITE));
                hold(p,SELENITE.asItem());
                use(p,lower);
                hold(p,LunarArchive.BOXES[LunarArchive.tale(lower)].asItem());
            }
            visit(p,w,top.east(2).above(),180);
        }
    }

    public static void translate(MinecraftServer s){
        var w=mars(s);
        var q=TideArchive.record(city(s));
        var table=q.south(3);
        w.setBlockAndUpdate(table,ShoreReply.TABLE.defaultBlockState());
        for(var p:s.getPlayerList().getPlayers()){
            visit(p,w,q.south(2).offset(p==lead(s) ? 1 : -1,0,0),0);
            if(p!=lead(s)){
                var song=p.getMainHandItem().getItem();
                use(p,q);
                check(p.getMainHandItem().is(song),"Pyramid keeps the original intact");
            }
            check(p.getInventory().countItem(ShoreReply.TABLE.asItem())==1,"One projector per listener");
            hold(p,null);
            use(p,table);
            use(p,table);
            check(p.getInventory().countItem(ShoreReply.CHART)==1,"Shared table, independent free surveys");
            hold(p,ShoreReply.CHART);
            ShoreReply.CHART.use(w,p,HAND);
            var dest=BlockPos.of(p.getMainHandItem().get(DataComponents.CUSTOM_DATA).copyTag().getLong("station_zero").orElseThrow());
            check(dest.equals(depot(s)),"Both charts reach the same mast");
            hold(p,null);
        }
    }

    public static void films(MinecraftServer s){
        var c=depot(s);
        var w=mars(s);
        visit(lead(s),w,ZeroSites.mast(c).south(),180);
        touch(lead(s),ZeroSites.mast(c));
        for(int k=0;k<3;k++)for(var p:s.getPlayerList().getPlayers()){
            var at=reel(c,k);
            visit(p,w,at.offset(p==lead(s) ? 0 : 1,-1,k==2 ? -2 : 1),k==2 ? 0 : 180);
            hold(p,null);
            use(p,at);
            use(p,at);
            check(p.getInventory().countItem(REELS[k].asItem())==1 && p.getInventory().countItem(PRINTS[k].asItem())==1,
                    "Separate negatives even with overlapping viewings");
        }
        for(var p:s.getPlayerList().getPlayers())visit(p,w,bell(c,WEST).north().east(p==lead(s) ? -1 : 1),180);
    }

    private static BlockPos obstruction(MinecraftServer s){return depot(s).offset(-4,Y+1,Z);}
    public static void board(MinecraftServer s,boolean obstruct){
        var c=depot(s);
        var w=mars(s);
        var at=bell(c,WEST);
        check(w.getBlockState(at).is(CALL),"Generated bell");
        touch(lead(s),at);
        var tram=car(s);
        check(tram!=null,"West call");
        if(obstruct)w.setBlockAndUpdate(obstruction(s),Blocks.DIAMOND_BLOCK.defaultBlockState());
        else {
            check(w.getBlockState(obstruction(s)).is(Blocks.DIAMOND_BLOCK),"Player obstruction intact");
            w.removeBlock(obstruction(s),false);
        }
        for(var p:s.getPlayerList().getPlayers()){
            check(p.distanceTo(tram)<4,"Board from the public platform");
            tram.interact(p,HAND,Vec3.ZERO);
            check(p.getVehicle()==tram,"Seat reserved for "+p.getName().getString());
        }
        touch(lead(s),bell(c,EAST));
        check(tram.getPassengers().size()==2,"Two passengers survive a competing call");
    }
    public static void checkSeats(MinecraftServer s){
        var list=car(s).getPassengers();
        check(list.size()==2 && Math.abs(list.getFirst().getX()-list.getLast().getX())>1,"Distinct occupied seats");
    }
    public static double position(MinecraftServer s){return car(s).getX()-depot(s).getX()-.5;}
    public static void arrived(MinecraftServer s,int stop){
        var tram=car(s);
        check(!tram.isVehicle() && Math.abs(position(s)-stop)<.01,"Expected empty car at "+stop+", got "+position(s));
        for(var p:s.getPlayerList().getPlayers()){
            check(!p.isPassenger() && p.distanceTo(tram)<3.6 && p.isAlive(),"Dismounted on the platform");
            check(mars(s).noBlockCollision(p,p.getBoundingBox()),"Safe headroom");
            if(p!=lead(s))check(!p.getBoundingBox().intersects(lead(s).getBoundingBox()),"Separate exits");
        }
    }
    public static void recall(MinecraftServer s){
        var c=depot(s);
        visit(lead(s),mars(s),bell(c,WEST).north(),180);
        touch(lead(s),bell(c,WEST));
    }
    public static void counter(MinecraftServer s){
        var c=city(s);
        var w=mars(s);
        visit(lead(s),w,c.offset(0,1,5),0);
        check(CanalFarm.operate(lead(s),c.offset(0,-1,6)),"Flood market for return trip");
        Martian.staff(w,c);
        var pilot=MarsPilotReview.pilot(w,c);
        for(var p:s.getPlayerList().getPlayers()){
            visit(p,w,c.offset(-3,1,p==lead(s) ? 20 : 19),-90);
            if(p==lead(s))p.getInventory().add(new ItemStack(MirrorBasin.FRUIT,4));
            else p.getInventory().add(new ItemStack(MirrorBasin.TART));
            pilot.mobInteract(p,HAND);
            check(p.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu,"Open return counter");
        }
    }

    public static Item souvenir(boolean peer){
        return (peer ? PortKeepsakes.SHIP : PortKeepsakes.CLOCK).asItem();
    }

    public static void paid(MinecraftServer s){
        for(var p:s.getPlayerList().getPlayers()){
            boolean peer=p!=lead(s);
            var inv=p.getInventory();
            check(inv.countItem(souvenir(peer))==1 && inv.countItem(souvenir(!peer))==0,"One personal keepsake");
            check(inv.countItem(peer ? MirrorBasin.TART.asItem() : MirrorBasin.FRUIT.asItem())==0,"Paid full price");
            check(p.containerMenu==p.inventoryMenu,"Closed return counter");
        }
        System.out.println("[expedition] Both visitors selected, paid for and received different keepsakes");
    }

    /** Reopen a copy of the closed, pre-crossing StudioPairReview world.
     * Both pilots keep their purchased goods, pinned charts and knowledge.
     * Touching the old fixtures again must not duplicate a first reward. */
    public static void revisit(MinecraftServer s){
        paid(s);
        var w=mars(s);
        var c=city(s);
        var studio=depot(s);
        var court=ChoirGameTests.find(s.getLevel(MOON));
        check(w.getBlockState(c.offset(0,4,14)).is(Mars.PAVER),"Raised bridge in the saved district");
        var record=TideArchive.record(c);
        check(w.getBlockState(record.south(3)).is(ShoreReply.TABLE),"Keep the players' projector");
        for(var p:s.getPlayerList().getPlayers()){
            var upper=court.south(2);
            visit(p,s.getLevel(MOON),upper.south(),180);
            hold(p,null);
            p.setShiftKeyDown(true);
            try{use(p,upper);}finally{p.setShiftKeyDown(false);}
            check(p.getBlockY()==upper.getY()-LunarArchive.DEPTH,"Personal Cantor access survived");
            visit(p,w,record.south(),180);
            use(p,record);
            use(p,record.south(3));
            hold(p,ShoreReply.CHART);
            var pin=p.getMainHandItem().get(DataComponents.CUSTOM_DATA).copyTag().getLong("station_zero").orElseThrow();
            check(studio.equals(BlockPos.of(pin)) && p.getInventory().countItem(ShoreReply.CHART)==1,"Saved bearing");
            for(var tile:TideArchive.MURAL)check(p.getInventory().countItem(tile.asItem())==1,"Personal mural");
            check(MarketPrize.shop(p).stream().anyMatch(o->o.getResult().is(FreightCart.KIT)),"Old films unlock new cart");
        }
        films(s);
    }

    public static void visitNewMarket(MinecraftServer s){
        returned(s);
        var w=mars(s);
        var site=MarsDestination.CUT.find(w,city(s),null);
        for(var p:s.getPlayerList().getPlayers())visit(p,w,GlassCut.landing(site).east(p==lead(s) ? 1 : 0),180);
        System.out.println("[crossing] Two older players kept their Cantor access, murals, chart pins, prints, purchases and tram. New market at "+site);
    }

    public static void returned(MinecraftServer s){
        var c=depot(s);
        var box=new AABB(c).inflate(44);
        check(mars(s).getEntitiesOfClass(StudioTram.class,box).size()==1 && Math.abs(position(s)-WEST)<.01,
                "One empty car returns on demand");
        for(int i=0;i<3;i++)check(mars(s).getBlockState(reel(c,i)).equals(REELS[i].defaultBlockState()),"Reel stopped");
        System.out.println("[expedition] Two personal archive routes, films, interrupted crossing, arrival and return passed");
    }
}
