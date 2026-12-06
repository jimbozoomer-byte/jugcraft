package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.*;
import io.github.jimbozoomer.jugcraft.kinetic.*;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

public final class AdapterGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(12,4,12);

    @GameTest(structure=ROOM,maxTicks=140)
    public void followTheFourDrives(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var l=h.getLevel();
        var a=h.absolutePos(P);
        p.snapTo(a.getX()+.5,a.getY(),a.getZ()+2,180,0);
        var watched=new EnumMap<Conversion,LineDispatch>(Conversion.class);
        var ends=new ArrayList<SimpleEnergyStorage>();
        // Four parallel lines. Alternate east and west to exercise both handednesses.
        for(int i=4;i<8;i++) {
            boolean east=i%2==0;
            var base=P.offset(east?0:6,0,(i-4)*3);
            var turn=east?Rotation.NONE:Rotation.CLOCKWISE_180;
            var cells=new HashSet<BlockPos>();
            for(var part:ExampleLines.all().get(i).parts()) {
                var pos=part.at(base,turn);
                h.assertTrue(cells.add(pos),"One component per cell");
                for(var r:Rotation.values()) {
                    h.assertTrue(part.matches(part.state(r),r),"Facing matches every rotation");
                    if(part.facing()!=null)h.assertFalse(part.matches(part.state(r.getRotated(Rotation.CLOCKWISE_90)),r),"Wrong axis");
                }
                h.setBlock(pos,part.state(turn));
                var at=h.absolutePos(pos);
                var node=l.getBlockEntity(at);
                if(node instanceof IndustrialHeat.Node n) {
                    n.owner=p.getUUID();
                    if(n.kind().equals("solid_heat_generator"))n.setItem(0,new ItemStack(Items.COAL));
                }
                if(node instanceof WorkshopEngines.Node n)n.owner=p.getUUID();
                var kind=Conversion.of(node);
                if(kind!=null) {
                    h.assertTrue(kind.guide==i || kind==Conversion.STIRLING,"Guide destination "+kind);
                    h.assertTrue(LineSurvey.supported(l,at),"Probe support "+kind);
                    watched.put(kind,LineDispatch.open(l,at));
                }
                if(node instanceof MachineBlockEntity m) {
                    var cell=(SimpleEnergyStorage)m.energyFor(null);
                    if(pos.equals(base))cell.setAmount(28000);
                    else ends.add(cell);
                }
            }
        }
        h.runAfterDelay(85,()->{
            try {
                for(var kind:Conversion.values()) {
                    var e=watched.get(kind).exchange(kind);
                    h.assertTrue(e.spent()>0 && e.made()>0 && e.lastTick()>=0,"Working "+kind+" "+e);
                    int pct=switch(kind) {
                        case MOTOR,DYNAMO -> 75;
                        case MAGNET_MOTOR,MAGNET_DYNAMO -> 95;
                        case WORKSHOP -> 85;
                        case STIRLING,STIRLING_SHAFT -> 50;
                        case DRIVE,HEATER -> 80;
                    };
                    long balance=e.debit()*pct+e.before()-100L*e.credit()-e.after();
                    h.assertTrue(kind.carries()?balance==0:balance>=0 && balance<pct,"Cost, credit and carry "+e);
                }
                h.assertTrue(ends.size()==4 && ends.stream().allMatch(v->v.getAmount()>0),"All four loads received power");
            } finally { watched.values().forEach(LineDispatch::close); }
            h.succeed();
        });
    }

    @GameTest(structure=ROOM,maxTicks=80)
    public void blockedThenOneTurn(GameTestHelper h) {
        h.setBlock(P,JugcraftKinetics.ELECTRIC_MOTOR.defaultBlockState().setValue(ElectricMotorBlock.FACING,Direction.EAST));
        h.setBlock(P.east(),JugcraftKinetics.IRON_SHAFT.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        h.setBlock(P.east(2),JugcraftKinetics.DYNAMO);
        var source=h.getBlockEntity(P,ElectricMotorBlockEntity.class).energy();
        var target=h.getBlockEntity(P.east(2),DynamoBlockEntity.class).energy();
        source.setAmount(128);
        target.setAmount(target.getCapacity());
        var a=LineDispatch.open(h.getLevel(),h.absolutePos(P));
        var b=LineDispatch.open(h.getLevel(),h.absolutePos(P.east(2)));
        h.runAfterDelay(5,()->{
            h.assertTrue(source.getAmount()==128 && a.exchange(Conversion.MOTOR).lastTick()<0,"Blocked load costs nothing");
            target.setAmount(0);
        });
        h.runAfterDelay(12,()->{
            var debit=a.exchange(Conversion.MOTOR);
            var credit=b.exchange(Conversion.DYNAMO);
            a.close();b.close();
            h.assertTrue(source.getAmount()==0 && target.getAmount()==72,"Net after both conversions");
            h.assertTrue(debit.spent()==128 && debit.made()==96 && credit.spent()==96 && credit.made()==72,"No double debit");
            h.succeed();
        });
    }

    @GameTest(structure=ROOM)
    public void warnAboutDirectReturn(GameTestHelper h) {
        var viewer=TestPlayers.survivor(h);
        h.setBlock(P,JugcraftKinetics.ELECTRIC_MOTOR.defaultBlockState().setValue(ElectricMotorBlock.FACING,Direction.EAST));
        h.setBlock(P.east(),JugcraftKinetics.DYNAMO);
        var p=h.absolutePos(P);
        var face=LineSurvey.read(viewer,p,Direction.EAST,0).faces().get(Direction.EAST.ordinal());
        h.assertTrue(face.tip().contains("loop"),"Detect bidirectional loss at the joint");
        h.setBlock(P,JugcraftKinetics.ELECTRIC_MOTOR.defaultBlockState().setValue(ElectricMotorBlock.FACING,Direction.WEST));
        face=LineSurvey.read(viewer,p,Direction.EAST,0).faces().get(Direction.EAST.ordinal());
        h.assertFalse(face.tip().contains("loop"),"A dynamo can legitimately supply a motor facing away");
        h.succeed();
    }

    @GameTest(structure=ROOM)
    public void hundredthsAreRealWork(GameTestHelper h) {
        h.setBlock(P,JugcraftKinetics.DYNAMO);
        var d=h.getBlockEntity(P,DynamoBlockEntity.class);
        try(var count=LineDispatch.open(h.getLevel(),h.absolutePos(P))) {
            d.acceptKinetic(Direction.WEST,1);
            var first=count.exchange(Conversion.DYNAMO);
            h.assertTrue(first.credit()==0 && first.after()==75,"A small turn carries");
            d.acceptKinetic(Direction.WEST,3);
            var last=count.exchange(Conversion.DYNAMO);
            h.assertTrue(last.before()==75 && last.after()==0 && last.credit()==3,"Carry redeemed");
            h.assertTrue(last.spent()==4 && last.made()==d.energy().getAmount(),"Displayed work matches stored result");
        }
        h.succeed();
    }
}
