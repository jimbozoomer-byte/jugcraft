package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** Server-side fixtures for the private two-window trip. Both players use the
 * same surveyor. One keeps payment in the open menu while the other drains. */
public final class MarsVisit {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static ServerPlayer player(MinecraftServer s,String name){return s.getPlayerList().getPlayerByName(name);}
    private static ServerLevel world(MinecraftServer s){return s.getLevel(Spaceflight.MARS);}
    private static BlockPos plaza(MinecraftServer s){
        var w=world(s);
        return CanalSites.of(w).nearest(w.getSeed(),BlockPos.ZERO);
    }
    private static void move(ServerPlayer p,BlockPos at){
        p.stopRiding();
        p.teleportTo(world(p.level().getServer()),at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),90,0,true);
    }
    public static void arrive(MinecraftServer s){
        var c=plaza(s);
        move(player(s,"MusicLead"),c.offset(0,1,5));
        move(player(s,"EchoPeer"),Martian.post(c,false).east(2));
    }
    public static void trade(MinecraftServer s){
        var c=plaza(s);
        var w=world(s);
        var a=player(s,"MusicLead");
        var b=player(s,"EchoPeer");
        var post=Martian.post(c,false);
        Martian.staff(w,c);
        var seller=(Martian)w.getEntity(Martian.id(post));
        check(seller!=null,"Surveyor present");
        seller.mobInteract(b,InteractionHand.MAIN_HAND);
        check(!(b.containerMenu instanceof MerchantMenu),"Dry quay has no offers");
        check(CanalFarm.operate(a,c.offset(0,-1,6)),"Flood quay");
        move(a,post.east(2).south());
        for(var p:new ServerPlayer[]{a,b}){
            seller.mobInteract(p,InteractionHand.MAIN_HAND);
            var menu=(MerchantMenu)p.containerMenu;
            p.getInventory().add(new ItemStack(OCHRE,12));
            menu.setSelectionHint(0);
            menu.tryMoveItems(0);
            check(menu.getSlot(2).getItem().is(WAVE.asItem()),"Wave tile preview");
            menu.broadcastChanges();
        }
        ((MerchantMenu)a.containerMenu).quickMoveStack(a,2);
        check(a.getInventory().countItem(WAVE.asItem())==8,"Buyer paid for eight tiles");
        check(b.containerMenu.stillValid(b) && b.containerMenu.getSlot(0).getItem().getCount()==12,"Separate balances");
        a.closeContainer();
    }
    public static void drain(MinecraftServer s){
        var c=plaza(s);
        var a=player(s,"MusicLead");
        var b=player(s,"EchoPeer");
        move(a,c.offset(0,1,5));
        check(CanalFarm.operate(a,c.offset(0,-1,6)),"Drain quay");
        check(b.containerMenu instanceof MerchantMenu && !b.containerMenu.stillValid(b),"Menu invalid immediately");
    }
    public static void gallery(MinecraftServer s){
        var w=world(s);
        var c=plaza(s);
        var a=player(s,"MusicLead");
        var b=player(s,"EchoPeer");
        check(b.containerMenu==b.inventoryMenu && b.getInventory().countItem(OCHRE.asItem())==12
                && b.getInventory().countItem(WAVE.asItem())==0,"Payment returned on close");
        move(a,TideArchive.seal(c).south());
        move(a,TideArchive.seal(c).south());
        for(int i=0;i<3;i++){
            var target=TideArchive.dial(c,i);
            int mark=w.getBlockState(TideArchive.wall(c,2-i)).getValue(TideArchive.MARK);
            w.setBlockAndUpdate(target,TideArchive.DIAL.defaultBlockState().setValue(TideArchive.MARK,mark));
        }
        check(TideArchive.answer(a,TideArchive.seal(c)),"One visitor opens the stair");
        for(var p:new ServerPlayer[]{a,b}){
            move(p,TideArchive.record(c).south(p==a ? 1 : 2));
            check(TideArchive.collect(p,TideArchive.record(c)) && !TideArchive.collect(p,TideArchive.record(c)),
                    "Each visitor can claim once");
            for(var tile:TideArchive.MURAL)check(p.getInventory().countItem(tile.asItem())==1,"Each mural complete");
        }
    }
    private MarsVisit(){}
}
