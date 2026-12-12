package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Bellmarket.*;
import static io.github.jimbozoomer.jugcraft.space.ChoirGameTests.press;

/** Play the real instrument, take the fragment to the native tuner, hatch
 * and check the owner on a later launch. Only freeze motion for portraits. */
final class BellmarketReview {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static BellMoth pet(ServerPlayer p){
        return p.level().getEntitiesOfClass(BellMoth.class,p.getBoundingBox().inflate(45),m->m.isOwnedBy(p)).getFirst();
    }
    private static void visit(ServerPlayer p,BlockPos at){
        p.teleportTo(p.level(),at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0,true);
    }
    static void tour(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c){
        var host=world.getServer();var at=stage(c);
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var w=p.level();
            BellmarketGameTests.supply(w,c);
            check(Atmosphere.of(w).safePressure(w,c.offset(-7,5,-21))>=Atmosphere.SAFE,"The guild refuge is breathable");
            var tuner=w.getEntitiesOfClass(Lunaryan.class,new AABB(c).inflate(26),e->e.role()==Lunaryan.Role.TUNER).getFirst();
            visit(p,tuner.blockPosition().west(2));
            var pay=Spaceflight.SELENITE.asItem();
            p.getInventory().clearContent();p.getInventory().add(new ItemStack(pay,2));
            tuner.mobInteract(p,InteractionHand.MAIN_HAND);
            var counter=(net.minecraft.world.inventory.MerchantMenu)p.containerMenu;
            int index=-1;
            for(int i=0;i<counter.getOffers().size();i++)
                if(counter.getOffers().get(i).getResult().is(DOORS[1].asItem()))index=i;
            check(index>=0,"Tuner offers Star Chime Door");
            counter.setSelectionHint(index);counter.tryMoveItems(index);
            counter.quickMoveStack(p,2);p.closeContainer();
            check(p.getInventory().countItem(pay)==0 && p.getInventory().countItem(DOORS[1].asItem())==1,"Pay for a door");
            p.getInventory().clearContent();
        });
        ctx.waitFor(mc->mc.gui.screen()==null,200);
        LunarReview.view(ctx,world,c,1,4.35,-19.7,105,5,"airlock");
        LunarReview.view(ctx,world,c,-6.1,4,-19.2,148,3,"cabin");
        LunarReview.view(ctx,world,c,2.3,4,-20.7,-95,1,"gallery");
        LunarReview.view(ctx,world,c,0,2.2,17,0,9,"keyboards");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var hand=InteractionHand.MAIN_HAND;
            visit(p,at.north(2));
            press(p,at);
            check(p.getInventory().countItem(FRAGMENT)==1,"Take the bell fragment");
            var tuner=p.level().getEntitiesOfClass(Lunaryan.class,new AABB(c).inflate(25),e->e.role()==Lunaryan.Role.TUNER).getFirst();
            visit(p,tuner.blockPosition().west(2));
            p.setItemInHand(hand,new ItemStack(FRAGMENT));
            tuner.mobInteract(p,hand);
            visit(p,at.north(2));press(p,at);
        });
        ctx.waitTicks(78);
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            visit(p,keyAt(c,-1,1).north(2));
            BellmarketGameTests.reply(p,c);
            check(p.getInventory().countItem(COCOON)==1,"Tuner restored the bell");
            visit(p,at.north(2));
            var hand=InteractionHand.MAIN_HAND;
            p.setItemInHand(hand,new ItemStack(COCOON));
            COCOON.useOn(new UseOnContext(p,hand,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));
            var moth=pet(p);moth.setNoAi(true);
            moth.snapTo(at.getX()+.5,at.getY()+1.4,at.getZ()+.20,180,0);
            moth.setYHeadRot(180);moth.setYBodyRot(180);
            p.setItemInHand(hand,ItemStack.EMPTY);
        });
        LunarReview.view(ctx,world,c,.35,2.36,19.98,7,12,"first_flight");
        host.runOnServer(server->BellMoth.echo(server.getPlayerList().getPlayers().getFirst(),2));
        LunarReview.view(ctx,world,c,-.45,2.18,21.43,-19,6,"moth");
        host.runOnServer(server->pet(server.getPlayerList().getPlayers().getFirst()).setNoAi(false));
    }
}
