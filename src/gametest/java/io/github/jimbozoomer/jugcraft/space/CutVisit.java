package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import local.peepo.MobTransportCrate;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.RedArchive.*;

/** Server half of the opt-in, two-client cut crossing. Use disposable saves. */
public final class CutVisit {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static ServerLevel mars(MinecraftServer s){return s.getLevel(Spaceflight.MARS);}
    private static ServerPlayer pilot(MinecraftServer s){return s.getPlayerList().getPlayerByName("MusicLead");}
    private static ServerPlayer herder(MinecraftServer s){return s.getPlayerList().getPlayerByName("EchoPeer");}
    private static BlockPos site(MinecraftServer s){return MarsDestination.CUT.find(mars(s),BlockPos.ZERO,null);}
    private static void go(ServerPlayer p,BlockPos q,float yaw,float pitch){
        p.teleportTo(mars(p.level().getServer()),q.getX()+.5,q.getY(),q.getZ()+.5,Set.of(),yaw,pitch,true);
    }
    private static <E extends Entity> List<E> nearby(MinecraftServer s,Class<E> type){
        return mars(s).getEntitiesOfClass(type,new AABB(site(s)).inflate(65));
    }
    private static FreightCart cart(MinecraftServer s){
        var list=nearby(s,FreightCart.class);
        check(list.size()==1,"Expected one cart, found "+list.size());
        return list.getFirst();
    }
    private static Sailback animal(MinecraftServer s){
        var list=nearby(s,Sailback.class);
        check(list.size()==2,"Expected both coats, found "+list.size());
        return list.stream().filter(a->!a.pale()).findFirst().orElseThrow();
    }
    public static void arrive(MinecraftServer s){
        go(pilot(s),site(s).offset(27,1,-6),90,0);
        go(herder(s),site(s).offset(27,1,10),0,0);
    }
    public static void load(MinecraftServer s){
        var p=pilot(s);var q=herder(s);
        var a=animal(s);
        var c=site(s);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var lunch=c.offset(27,1,-5);
        while(!p.level().isEmptyBlock(lunch) && lunch.getY()<c.getY()+3)lunch=lunch.above();
        check(p.level().isEmptyBlock(lunch),"Spare place at market");
        go(q,lunch.south(),180,35);
        MarsPrizeGameTests.share(p,q,lunch);
        System.out.println("[pair] Shared four date squares");
        var start=c.offset(12,1,-6);
        go(p,start.east(2),90,24);
        var car=FreightCart.place(p,start);
        check(car!=null,"No road");
        car.setYRot(90);
        MarsPrizeGameTests.cartUse(p,car,ItemStack.EMPTY,true);
        check(p.containerMenu instanceof ChestMenu,"Pilot hold");
        p.containerMenu.getSlot(53).set(new ItemStack(Items.AMETHYST_SHARD,17));
        p.closeContainer();
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        go(q,start.south(2),180,0);
        MarsPrizeGameTests.cartUse(q,car,ItemStack.EMPTY,true);
        check(!(q.containerMenu instanceof ChestMenu),"Peer opened private hold");
        a.snapTo(c.getX()+5.5,c.getY()+1,c.getZ()-4.5,90,0);
        go(q,c.offset(4,1,-5),-90,5);
        MarsCutGameTests.use(q,a,new ItemStack(MirrorBasin.FRUIT),false);
        MarsCutGameTests.use(q,a,new ItemStack(Items.CHEST),false);
        MarsCutGameTests.use(q,a,ItemStack.EMPTY,false);
        check(q.containerMenu instanceof ChestMenu,"Panniers");
        q.containerMenu.getSlot(26).set(new ItemStack(WindPalm.DATE,11));
        q.closeContainer();
        MarsCutGameTests.use(q,a,ItemStack.EMPTY,true);
        go(q,c.offset(-8,1,-5),-90,0);
    }
    public static double distance(MinecraftServer s){return site(s).getX()+12.5-cart(s).getX();}
    public static void crossed(MinecraftServer s){
        var a=animal(s);
        check(distance(s)>5,"No drive input "+distance(s));
        check(a.getX()<site(s).getX()-3 && a.follows(herder(s)),"Sailback did not walk "+a.position());
        check(cart(s).laden() && cart(s).getPassengers().isEmpty(),"Park loaded cart");
        System.out.println("[crossing] Driven "+distance(s)+" blocks. Sailback walked to "+a.position());
        MarsCutGameTests.use(herder(s),a,ItemStack.EMPTY,true);
    }
    public static void startCall(MinecraftServer s){
        var h=hall(site(s));
        var p=pilot(s);var q=herder(s);
        go(p,h,180,0);go(q,h.south(),180,0);
        MarsSoundingGameTests.touch(p,valve(h,0),true);
        MarsSoundingGameTests.touch(q,valve(h,0),true);
        MarsSoundingGameTests.touch(p,valve(h,1),false);
        check(Arrays.equals(read(q,h,false),GOAL),"Shared levels");
        MarsSoundingGameTests.touch(q,voice(h),false);
        check(Undertow.running(mars(s),h),"No encounter");
        go(p,h.north(6),0,-12);
        go(q,h.north(6).east(),8,-12);
    }
    public static void reopenCargo(MinecraftServer s){
        var car=cart(s);var a=animal(s);
        var p=pilot(s);var q=herder(s);
        check(distance(s)>5 && car.laden() && a.packed() && !a.follows(q),"Parking and harness survive restart");
        check(a.cargoLevel()==1,"A saved light load still shows the wrapped roll");
        go(p,a.blockPosition().north(),0,0);
        MarsCutGameTests.use(p,a,ItemStack.EMPTY,false);
        check(!(p.containerMenu instanceof ChestMenu),"Wrong keeper after restart");
        go(q,car.blockPosition().north(),0,0);
        MarsPrizeGameTests.cartUse(q,car,ItemStack.EMPTY,true);
        check(!(q.containerMenu instanceof ChestMenu),"Wrong pilot after restart");
        go(p,car.blockPosition().east(2),90,10);
        go(q,a.blockPosition().east(2),90,10);
        MarsPrizeGameTests.cartUse(p,car,ItemStack.EMPTY,true);
        MarsCutGameTests.use(q,a,ItemStack.EMPTY,false);
        check(p.containerMenu instanceof ChestMenu && q.containerMenu instanceof ChestMenu,"Reopen holds");
    }
    /** The same crate that carries lunar cattle can carry a caravan home.
     * The pilot must not be able to bypass the keeper's pack lock with it. */
    public static void bringHome(MinecraftServer s){
        var p=pilot(s);var q=herder(s);
        var a=animal(s);
        var id=a.getUUID();
        var crate=new ItemStack(MobTransportCrate.WOOD);
        go(p,a.blockPosition().north(2),0,0);
        go(q,a.blockPosition().east(2),90,0);
        check(!MobTransportCrate.capture(p,crate,a),"A visitor took the keeper's animal");
        MarsCutGameTests.use(q,a,ItemStack.EMPTY,false);
        check(q.containerMenu instanceof ChestMenu,"Pack the return load");
        var supplies=PostFixture.fruit();
        q.containerMenu.getSlot(25).set(supplies.copy());
        q.closeContainer();
        check(MobTransportCrate.capture(q,crate,a),"Keeper packs the sailback");
        var copy=crate.copy();
        var w=s.overworld();
        var pad=new BlockPos(139,204,122);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)
            w.setBlockAndUpdate(pad.offset(x,-1,z),Spaceflight.HULL.defaultBlockState());
        p.teleportTo(w,142.5,204,122.5,Set.of(),90,0,true);
        q.teleportTo(w,139.5,204,125.5,Set.of(),180,0,true);
        var at=net.minecraft.world.phys.Vec3.atBottomCenterOf(pad);
        check(!MobTransportCrate.release(p,crate,0,at),"A visitor unpacked someone else's herd");
        check(MobTransportCrate.release(q,crate,0,at),"Release at home");
        check(!MobTransportCrate.release(q,copy,0,at.add(-2,0,0)),"A stale copy released the same animal twice");
        var restored=(Sailback)w.getEntity(id);
        check(restored!=null && restored.packed() && !restored.pale(),"Identity, coat and harness");
        MarsCutGameTests.use(p,restored,ItemStack.EMPTY,false);
        check(!(p.containerMenu instanceof ChestMenu),"Ownership lost on return");
        MarsCutGameTests.use(q,restored,ItemStack.EMPTY,false);
        check(q.containerMenu instanceof ChestMenu && ItemStack.matches(q.containerMenu.getSlot(25).getItem(),supplies),
                "Named stack in its original basket slot");
        q.closeContainer();
        System.out.println("[crossing] Overworld crate transfer kept identity, coat, keeper and named cargo. Stale claim refused.");
    }
    public static void recovered(MinecraftServer s){
        var p=pilot(s);var q=herder(s);
        check(p.getInventory().countItem(Items.AMETHYST_SHARD)==17 && q.getInventory().countItem(WindPalm.DATE.asItem())==11,
                "Both clients recovered exact cargo");
        var h=hall(site(s));
        go(p,h.north(6),0,-12);go(q,h.north(6).east(),8,-12);
        check(!Undertow.running(mars(s),h) && !quiet(mars(s),h) && Arrays.equals(read(q,h,false),GOAL),"Interrupted room is replayable");
        MarsSoundingGameTests.touch(q,voice(h),false);
        check(Undertow.running(mars(s),h),"No fresh Keeper after restart");
        var k=nearby(s,Undertow.class).stream().filter(a->a.getType()==Undertow.KEEPER).findFirst().orElseThrow();
        k.hurtServer(mars(s),p.damageSources().playerAttack(p),1000);
        for(var who:List.of(p,q)){
            MarsSoundingGameTests.touch(who,voice(h),false);
            check(who.getInventory().countItem(ShoreReply.TABLE.asItem())==1,"Personal reply");
        }
        System.out.println("[crossing] Both live menus returned exact cargo. Interrupted encounter replayed. Both visitors heard the reply.");
    }
}
