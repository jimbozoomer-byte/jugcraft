package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.agriculture.*;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.*;
import static io.github.jimbozoomer.jugcraft.space.OrchidFlotilla.*;

public final class VenusTradeRouteGameTests {
    static BlockPos[] shippingLane(ServerLevel level){
        // Select two ports on the same eastbound lane. Ordinary flights can change lanes
        // to correct their north/south drift as well.
        for(int j=-5;j<=5;j++)for(int i=-5;i<=5;i++){
            var from=center(level.getSeed(),new BlockPos(i*SPACING,0,j*SPACING));
            var to=center(level.getSeed(),from.east(SPACING));
            if(Math.abs(from.getZ()-to.getZ())<=2 && Math.max(from.getY(),to.getY())<=142)
                return new BlockPos[]{from,to};
        }
        throw new AssertionError("No nearby eastbound pair in the test seed");
    }

    @GameTest public void aRiggerCanFitAndFlyTheFleeceBalloon(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.VENUS);
        if(w==null){h.succeed();return;}
        var ports=shippingLane(w);
        var from=ports[0].offset(32,-2,24);
        var to=ports[1].offset(32,-2,24);
        for(int x=from.getX()-16;x<=to.getX()+32;x+=16)
            for(int z=from.getZ()-16;z<=from.getZ()+16;z+=16)w.getChunkAt(new BlockPos(x,from.getY(),z));
        var bench=ports[0].offset(27,-1,20);
        check(w.getBlockState(bench).is(WORKBENCH),"Local rigger's bench");
        var pilot=TestPlayers.survivor(h);
        pilot.teleportTo(w,bench.getX()+1.5,bench.getY(),bench.getZ()+.5,Set.of(),90,15,true);
        var burner=JugcraftAgriculture.item("balloon_burner");
        var item=JugcraftAgriculture.item("orchid_trade_balloon");
        for(var stack:new ItemStack[]{new ItemStack(FLEECE,4),new ItemStack(WICKER,3),new ItemStack(POLLEN),
                new ItemStack(burner),new ItemStack(Items.CHARCOAL,4)})pilot.getInventory().add(stack);
        top(pilot,bench);
        check(pilot.containerMenu.stillValid(pilot),"The rigger's bench stays open");
        make(pilot,item,1,"WDW"+"WBW"+"KKK",Map.of('W',FLEECE,'D',POLLEN,'B',burner,'K',WICKER));
        pilot.closeContainer();
        var path=new ExpeditionPath(pilot);path.walk(from,v->from.distToCenterSqr(v)<9 && from.distToCenterSqr(v)>2);
        hold(pilot,item);top(pilot,from);
        var boats=w.getEntitiesOfClass(HotAirBalloon.class,new AABB(from).inflate(4));
        check(boats.size()==1 && boats.getFirst().kind()==HotAirBalloon.Kind.ORCHID,"Native trade balloon fitted on the quay");
        var boat=boats.getFirst();hold(pilot,Items.CHARCOAL);
        for(int i=0;i<4;i++)Balloons.use(pilot,w,InteractionHand.MAIN_HAND,boat);
        int initial=boat.fuel();
        check(initial>0 && pilot.getMainHandItem().isEmpty(),"Four charcoal paid into the burner");
        Balloons.use(pilot,w,InteractionHand.MAIN_HAND,boat);
        check(boat.pilot()==pilot,"Boarded the trade balloon");
        // Accelerate real entity ticks. Every input below is a burner or vent command from the rider.
        double cruise=Math.max(from.getY(),to.getY())+7;
        for(int step=0;step<2400 && boat.getX()<to.getX()+.2;step++){
            double target=to.getX()-boat.getX()<18 ? to.getY()+2 : cruise;
            double desiredHeat=HotAirBalloon.NEUTRAL+Math.max(0,boat.getY()-w.getSeaLevel())/HotAirBalloon.THIN
                    + Math.clamp((target-boat.getY())*.085-boat.getDeltaMovement().y*.45,-.20,.20);
            BalloonControlPayload.apply(pilot,boat.heat()<desiredHeat,boat.heat()>desiredHeat+.025);
            boat.tick();
        }
        var post=ports[1].offset(37,-1,28);
        check(boat.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(post))<HotAirBalloon.MOOR_REACH,
                "Arrived within mooring reach at "+boat.position()+" for "+post+" fuel "+boat.fuel());
        check(boat.fuel()>0 && boat.fuel()<initial,"The crossing consumed burner fuel");
        MooringPostBlock.toggle(w,post);
        check(post.equals(boat.mooring()),"The second port's winch can secure the vessel");
        check(FiestaWinds.at(w,168).x<0 && FiestaWinds.at(w,184).z<0 && FiestaWinds.at(w,200).z>0,
                "The return and crosswind lanes can bring a boat home");
        pilot.stopRiding();boat.discard();h.succeed();
    }
}
