package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.WillowPost.*;

final class PostFixture {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Locker locker(ServerLevel w,BlockPos at){
        check(w.getBlockEntity(at) instanceof Locker,"Expected landing "+at+" got "+w.getBlockState(at));
        return (Locker)w.getBlockEntity(at);
    }
    static void move(ServerPlayer p,ServerLevel w,BlockPos at,double x,double y,double z,float yaw,float pitch){
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(w,at.getX()+.5+x,at.getY()+y,at.getZ()+.5+z,Set.of(),yaw,pitch,true);
    }
    static void use(ServerPlayer p,BlockPos at,boolean sneak){
        p.setGameMode(GameType.SURVIVAL);
        p.setShiftKeyDown(sneak);
        var hand=InteractionHand.MAIN_HAND;
        p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),hand,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
        p.setShiftKeyDown(false);
    }
    static ItemStack fruit(){
        var pears=new ItemStack(LunarTimber.PEAR.harvest,12);
        pears.set(DataComponents.CUSTOM_NAME,Component.literal("First light pears"));
        return pears;
    }
    static void pack(ServerPlayer p,BlockPos from){
        p.setItemInHand(InteractionHand.MAIN_HAND,fruit());
        use(p,from,false);
        check(p.getMainHandItem().isEmpty() && ItemStack.matches(locker(p.level(),from).stack,fruit()),"Stage named fruit");
    }
    static void send(ServerPlayer p,BlockPos from){
        use(p,from,false);
        var box=locker(p.level(),from);
        check(box.busy(p.level()),"Expected boat. Parcel "+box.stack+" target "+box.advertised+" trip "+box.trip
                +" held "+p.getMainHandItem()+" route "+PostBoat.find(p.level(),box));
    }
}
