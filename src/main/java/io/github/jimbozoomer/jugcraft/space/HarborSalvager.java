package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import static io.github.jimbozoomer.jugcraft.space.DriftBelt.*;

/** Captain of the haulage pier. Each visitor has an independent trade menu. */
public final class HarborSalvager extends PathfinderMob {
    HarborSalvager(EntityType<? extends HarborSalvager> type,Level level){super(type,level);setPersistenceRequired();}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(1,new RandomLookAroundGoal(this));
    }
    static MerchantOffers stock(){
        var offers=new MerchantOffers();
        Lunaryan.sell(offers,BRINE,8,PLATE,2);
        Lunaryan.sell(offers,TALLY,1,PLATE,6);
        Lunaryan.sell(offers,PLATE,2,CHART,1);
        Lunaryan.sell(offers,PLATE,4,HarborFittings.CUTTER_ROLL,1);
        offers.add(new net.minecraft.world.item.trading.MerchantOffer(
                new net.minecraft.world.item.trading.ItemCost(Spaceflight.CYLINDER),
                java.util.Optional.of(new net.minecraft.world.item.trading.ItemCost(PLATE)),
                new ItemStack(Spaceflight.AIR),9999,0,0));
        Lunaryan.sell(offers,TALLY,1,Spaceflight.FUEL,1);
        Lunaryan.sell(offers,PLATE,1,ROOT,4);
        Lunaryan.sell(offers,PLATE,3,GARDEN,1);
        Lunaryan.sell(offers,PLATE,2,PIE,2);
        Lunaryan.sell(offers,PLATE,1,MineralBeds.BED,2);
        Lunaryan.sell(offers,MineralBeds.FAN,6,PLATE,2);
        Lunaryan.sell(offers,MineralBeds.GRIDDLE,2,PLATE,4);
        SpawnEggItem.byId(DriftCrew.BEE).ifPresent(cell->Lunaryan.sell(offers,PLATE,3,cell.value(),1));
        return offers;
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            if(p.isSecondaryUseActive())p.sendSystemMessage(Component.translatable("drift.jugcraft.job"));
            else{
                var counter=new Lunaryan.Counter(p,position(),stock(),
                        visitor->isAlive() && visitor.level()==level() && visitor.distanceToSqr(this)<=36,offer->{});
                if(!counter.stillValid(p))return InteractionResult.FAIL;
                counter.openTradingScreen(p,getDisplayName(),1);
            }
        }
        return InteractionResult.SUCCESS;
    }
    static final class Chart extends Item {
        Chart(Properties p){super(p);}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer p && level instanceof ServerLevel w){
                if(!w.dimension().equals(Spaceflight.BELT))p.sendSystemMessage(Component.translatable("drift.jugcraft.chart_home"));
                else{
                    var c=DriftHarbor.center(w.getSeed(),p.blockPosition());
                    var next=DriftHarbor.berth(w.getSeed(),c.east(192));
                    p.sendSystemMessage(Component.translatable("drift.jugcraft.chart",
                        xyz(c.offset(0,1,22)),xyz(c.offset(-43,1,5)),xyz(c.offset(43,1,6)),xyz(next),xyz(DriftHarbor.tenderBerth(c)),xyz(DriftGlasshouse.berth(c))));
                }
            }
            return InteractionResult.SUCCESS;
        }
        private static String xyz(BlockPos p){return p.getX()+", "+p.getY()+", "+p.getZ();}
    }
}
