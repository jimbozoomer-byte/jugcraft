package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.LunarGateGameTests.*;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.*;

final class LunarGateReview {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void tour(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c){
        var host=world.getServer();
        host.runCommand("difficulty normal");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();var w=p.level();
            var site=new Site(c,Kind.GATE);
            var people=LunarGameTests.residents(w,site);
            check(people.size()==5,"Expected four wardens and one Keeper, got "+people.size());
            var guard=people.stream().filter(e->e.role()==Lunaryan.Role.WARDEN).findFirst().orElseThrow();
            p.setGameMode(GameType.SURVIVAL);
            stand(p,w,site.landing().above());check(!guard.alert(p),"Lift refuge");
            stand(p,w,c.east(14).above());check(guard.alert(p),"Unstamped visitor in ward");
            for(int i=0;i<3;i++)stamp(p,w,c,i);
            check(!guard.alert(p),"Patrol honors seals");
            stamp(p,w,c,3);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        });
        view(ctx,world,c,8,4,-18,180,26,"stair");
        view(ctx,world,c,0,-1.65,-19.35,180,-6,"keeper");
        view(ctx,world,c,6,-1.1,-19,128,11,"undercroft");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();var w=p.level();
            var keeper=LunarGameTests.residents(w,new Site(c,Kind.GATE)).stream()
                .filter(e->e.role()==Lunaryan.Role.KEEPER).findFirst().orElseThrow();
            stand(p,w,c.offset(0,-2,-21));p.setShiftKeyDown(true);
            keeper.mobInteract(p,InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            check(GateKeeper.active(p)!=null && GateKeeper.active(p).patient,"Start the walk");
            stand(p,w,c.offset(7,-2,-21));p.setYRot(88);
        });
        ctx.waitTicks(225); // Let the introductory chat fade to show the live cue.
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        view(ctx,world,c,7,-1.35,-21,88,10,"judgment");
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        for(int i=0;i<5;i++){
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                stand(p,p.level(),GateKeeper.active(p).target().above());
            });
            ctx.waitTicks(8);
        }
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(GateKeeper.won(p,c) && GateKeeper.active(p)==null,"Five rounds ended");
            check(p.getInventory().countItem(GateKeeper.MASK.asItem())==1,"One effigy");
            p.level().setBlockAndUpdate(c.offset(0,-2,-20),GateKeeper.MASK.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,Direction.SOUTH));
        });
        view(ctx,world,c,1,-2,-18,158,25,"effigy");
    }
}
