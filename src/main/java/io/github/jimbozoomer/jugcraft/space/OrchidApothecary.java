package io.github.jimbozoomer.jugcraft.space;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.Level;
import static io.github.jimbozoomer.jugcraft.space.OrchidFlotilla.*;

public final class OrchidApothecary extends PathfinderMob {
    OrchidApothecary(EntityType<? extends OrchidApothecary> type,Level world){super(type,world);setPersistenceRequired();}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new LookAtPlayerGoal(this,Player.class,9));
        goalSelector.addGoal(1,new RandomLookAroundGoal(this));
    }
    static MerchantOffers stock(){
        var stock=new MerchantOffers();
        Lunaryan.sell(stock,NECTAR,3,BED,1);
        Lunaryan.sell(stock,NECTAR,2,PANE,6);
        Lunaryan.sell(stock,POLLEN,2,GLASS,4);
        Lunaryan.sell(stock,NECTAR,4,LAMP,1);
        Lunaryan.sell(stock,POLLEN,12,Spaceflight.FUEL,1);
        stock.add(new MerchantOffer(new ItemCost(Spaceflight.CYLINDER),Optional.of(new ItemCost(NECTAR)),
                new ItemStack(Spaceflight.AIR),9999,0,0));
        SpawnEggItem.byId(OrchidCrew.MOTH).ifPresent(egg->Lunaryan.sell(stock,NECTAR,8,egg.value(),1));
        Lunaryan.sell(stock,NECTAR,2,WICKER,4);
        Lunaryan.sell(stock,NECTAR,2,TIMBER,4);
        Lunaryan.sell(stock,POLLEN,4,io.github.jimbozoomer.jugcraft.agriculture.JugcraftAgriculture.item("balloon_burner"),1);
        Lunaryan.sell(stock,NECTAR,2,Items.CHARCOAL,4);
        return stock;
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(player instanceof ServerPlayer who && !who.isSpectator()){
            if(who.isSecondaryUseActive())who.sendSystemMessage(Component.translatable("venus.jugcraft.apothecary"));
            else{
                var counter=new Lunaryan.Counter(who,position(),stock(),
                        visitor->isAlive() && visitor.level()==level() && visitor.distanceToSqr(this)<=36,offer->{});
                if(!counter.stillValid(who))return InteractionResult.FAIL;
                counter.openTradingScreen(who,getDisplayName(),1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
