package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat;
import io.github.jimbozoomer.jugcraft.kinetic.ShaftBlock;
import io.github.jimbozoomer.jugcraft.kinetic.GearboxBlock;
import io.github.jimbozoomer.jugcraft.machine.LineMeter.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import java.util.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** One inspected part and its six immediate neighbors. Never enumerate an inventory,
 * traverse a network, match recipes, or make even a speculative resource transfer. */
public final class LineSurvey {
    private LineSurvey() {}
    private static final long MB=FluidNetworks.DROPLETS_PER_MB;
    private final List<Gauge> gauges=new ArrayList<>();
    private Component state=Component.literal("Local connections");
    private Component remedy=Component.literal("Select a face to compare it with the touching block.");

    static boolean supported(Level l,BlockPos p) {
        Block b=l.getBlockState(p).getBlock();
        if (b instanceof MachineBlock || b instanceof CableBlock || b instanceof FluidPipeBlock || b instanceof ShaftBlock || b instanceof GearboxBlock) return true;
        var node=l.getBlockEntity(p);
        return node instanceof IndustrialHeat.Node || node instanceof ElectricPumpBlockEntity || node instanceof FluidTankBlockEntity;
    }
    private static BlockPos origin(Level l,BlockPos p) {
        var s=l.getBlockState(p);
        return s.getBlock() instanceof MachineBlock b?b.masterPos(p,s):p;
    }
    static Object controller(Level l,BlockPos p) {
        BlockPos master=origin(l,p);
        return l.hasChunkAt(master)?l.getBlockEntity(master):null;
    }
    private static boolean access(ServerPlayer viewer,BlockPos p) {
        var l=viewer.level();
        return l.isInWorldBounds(p) && l.hasChunkAt(p) && Authority.mayChange(l,viewer,p);
    }
    static boolean allowed(ServerPlayer viewer,BlockPos p) {
        var l=viewer.level();
        if (!access(viewer,p)) return false;
        BlockPos master=origin(l,p);
        if (!master.equals(p) && (!access(viewer,master) || !ClaimTransfers.allowed(l,p,master))) return false;
        return !(controller(l,p) instanceof MachineBlockEntity m && m.companionLocked());
    }
    public static Sample read(ServerPlayer viewer,BlockPos p,Direction side,int menu) {
        return read(viewer,p,side,menu,null);
    }
    static Sample read(ServerPlayer viewer,BlockPos p,Direction side,int menu,LineDispatch.Reading sent) {
        if (!allowed(viewer,p)) throw new IllegalArgumentException("Unavailable instrument");
        var l=viewer.level();
        var s=l.getBlockState(p);
        Object node=controller(l,p);
        var report=new LineSurvey();
        report.measure(viewer,p,s,node);
        List<Face> faces=new ArrayList<>();
        for (Direction d:Direction.values()) faces.add(connection(viewer,p,s,node,d));
        return new Sample(menu,l.getGameTime(),p,side,report.state,report.remedy,List.copyOf(report.gauges),List.copyOf(faces),sent);
    }
    private void advise(String title,String next) {
        state=Component.literal(title);
        remedy=Component.literal(next);
    }
    private static String clip(String s,int limit) { return s.length()>limit?s.substring(0,limit-1)+"…":s; }
    private static String word(String id) {
        String s=id.replaceFirst("^(jimta_|factory_)","").replace('_',' ').toLowerCase(Locale.ROOT);
        return s.isBlank()?"Unknown":Character.toUpperCase(s.charAt(0))+s.substring(1);
    }
    private static String fluid(FluidVariant v) {
        return v.isBlank()?"Empty":word(BuiltInRegistries.FLUID.getKey(v.getFluid()).getPath());
    }
    private void gauge(String name,String unit,long amount,long max) {
        if (gauges.size()<32 && max>0) gauges.add(new Gauge(clip(name,90),unit,amount,max));
    }
    private void power(EnergyStorage e) {
        if (e!=null) gauge("Charge","JE",e.getAmount(),e.getCapacity());
    }
    private void tanks(io.github.jimbozoomer.jugcraft.chemistry.FluidTanks tanks) {
        if (tanks==null) return;
        for (int i=0;i<tanks.size();i++) {
            var t=tanks.tank(i);
            gauge((t.isInput()?"In ":"Out ")+(i+1)+" · "+fluid(t.variant),"mB",t.millibuckets(),t.capacityMb());
        }
    }
    private void measure(ServerPlayer viewer,BlockPos p,BlockState s,Object node) {
        if (node instanceof FormMachineBlockEntity m && s.getBlock() instanceof FormMachineBlock b) {
            var status=m.status();
            state=status.title(b.form());
            remedy=status.detail(b.form());
            power(m.energy());
            tanks(m.tanks());
        } else if (node instanceof MachineBlockEntity m) machine(m);
        else if (node instanceof IndustrialHeat.Node m) heat(viewer,p,m);
        else if (node instanceof ElectricPumpBlockEntity pump) pump(pump);
        else if (node instanceof FluidTankBlockEntity t) {
            long amount=t.storage.getAmount(), cap=t.storage.getCapacity();
            gauge(fluid(t.storage.variant),"mB",amount/MB,cap/MB);
            advise(amount==0?"Tank empty":amount>=cap?"Tank full":"Fluid in storage",
                    "Reading this block. To draw fluid, put a pump above a tank or connect an extracting outlet.");
        } else if (s.getBlock() instanceof CableBlock cable) {
            advise(cable.conducts(s)?"Cable open":"Cable closed", "Local limit "+cable.transferRate(s)+" JE/t. Inspect both ends for source direction, reserve and demand.");
        } else if (s.getBlock() instanceof FluidPipeBlock pipe) {
            advise(pipe.carries(s)?"Pipe open":"Pipe closed", "Local limit "+pipe.transferRate()/MB+" mB per tick per push. Check valve direction and the receiving tank.");
        } else if (s.getBlock() instanceof GearboxBlock) {
            advise("Gearbox","All six faces can turn or branch a shaft line. A receiver must have room for work.");
        } else if (s.getBlock() instanceof ShaftBlock) {
            advise("Shaft along "+s.getValue(RotatedPillarBlock.AXIS).getName().toUpperCase(Locale.ROOT),
                    "Align the ends with a drive and a receiver. Select a face to see the joint.");
        } else advise("Missing controller","Check that all parts are present and loaded.");
    }
    private void pump(ElectricPumpBlockEntity m) {
        var t=m.tier();
        gauge("Buffer · "+fluid(m.bufferedFluid()),"mB",m.bufferedMb(),t.bufferBuckets()*1000);
        power(m.energy());
        gauge("Last intake","mB",m.intakeMb(),Math.max(1000,t.pumpMbPerTick()));
        gauge("Last delivery","mB",m.deliveryMb(),t.pumpMbPerTick());
        String path=m.factoryPump()?"The tube checks up to 32 blocks down every five ticks.":"Place the source or tank immediately below.";
        if (m.deliveryMb()>0 || m.intakeMb()>0)
            advise(m.deliveryMb()>0?"Pumping":"Buffer filling", "Last stroke took "+m.intakeMb()+" and sent "+m.deliveryMb()+" mB. Output goes up or sideways.");
        else if (m.energy().getAmount()<t.energyPerTick())
            advise("Pump needs charge","Supply at least "+t.energyPerTick()+" JE per working stroke. Connect power on any face.");
        else if (m.sourceDelay()>0 && m.bufferedMb()==0) advise("Between draws","Waiting for the next source draw. "+path);
        else if (m.bufferedMb()>0) advise("Fluid waiting","Check a matching receiver above or beside the pump. Empty its buffer before changing fluids.");
        else if (m.factoryPump() && m.intakeDepth()==0) advise("No reachable intake","Check the owner's access and a clear path. "+path);
        else advise("Intake idle",path+" Check supply, source depth and permission to transfer.");
    }
    private void machine(MachineBlockEntity m) {
        var k=m.kind();
        var e=m.energyFor(null);
        power(e);
        if (m.processingDuration()>0 && k.isProcessor()) gauge("Cycle","ticks",m.processingProgress(),m.processingDuration());
        tanks(m.tanks());
        var r=m.reservoir();
        if (r!=null) gauge("Store · "+fluid(r.variant),"mB",r.getAmount()/MB,r.getCapacity()/MB);
        if (k.isBattery()) {
            int floor=m.reservePercent();
            long limit=e.getCapacity()*floor/100;
            String front=word(m.getBlockState().getValue(MachineBlock.FACING).getName());
            if (!m.batteryAvailable()) advise("Missing tank capacity","Restore the matched flow modules or remove surplus electrolyte.");
            else if (m.policy()==3) advise("Battery isolated","Change operating mode to enable charging or discharge.");
            else if (m.policy()==1) advise("Charge only","Enable discharge to feed the "+front+" face. Charge enters through the other faces.");
            else if (e.getCapacity()==0) advise("No capacity","Check the electrolyte and matched tank modules.");
            else if (!m.reserveReady() || e.getAmount()<=limit) {
                long resume=limit+(floor==0?1:e.getCapacity()*5/100);
                advise(floor==0?"Out of charge":"Reserve holding at "+floor+"%",
                        (m.policy()==2?"Enable charging. ":"")+"Recharge to "+resume+" JE"+(floor==0?".":" or lower the reserve. The restart band is five percentage points."));
            } else advise(m.policy()==2?"Discharge only":"Battery available",front+" sends up to "+m.outputLimit()+" JE/t. Reserve "+floor+"%. "+(m.policy()==2?"Enable charging to refill.":"Charge through another face."));
            return;
        }
        if (m.getBlockState().getValue(MachineBlock.LIT)) {
            advise("Working","Watch the stored amounts below. A steady level can mean supply and demand are balanced.");
            return;
        }
        if (k.isGenerator()) {
            advise(e.getCapacity()>0 && e.getAmount()>=e.getCapacity()?"Charge full":"Generator idle",
                    "Check supply and a receiving JE socket. Storage accepts charge away from its front.");
            return;
        }
        if (!k.isProcessor()) return;
        switch(m.lastWork()) {
            case "REDSTONE_DISABLED" -> advise("Paused by redstone","Check the signal at the machine, inversion upgrades and the redstone setting ("+word(m.sides().redstone().name())+").");
            case "FULL" -> advise("Output blocked","Clear room for every product and byproduct. Check receiving space, side settings and automatic push.");
            case "MACHINE_TOOL" -> advise("Tool missing","Check the recipe tool and install a usable one.");
            case "NO_POWER" -> advise("Needs charge","Check the JE socket and battery direction. Allow enough charge for a working tick.");
            case "FORBIDDEN" -> advise("Access paused","Check the controller and its permissions.");
            default -> advise("Waiting for work","Check quantities, fluid types and the selected output in Factory lines. Inspect both touching item faces.");
        }
    }
    private void heat(ServerPlayer viewer,BlockPos p,IndustrialHeat.Node m) {
        var info=HeatAdvice.read(m);
        advise(info.title,info.help);
        if (m.heatSource()) gauge("Heat","HU",m.heat,4096);
        if (m.energy.supportsInsertion() || m.energy.supportsExtraction()) power(m.energy);
        if (m.hasFluids()) {
            gauge("Feed · "+fluid(m.input.variant),"mB",m.input.millibuckets(),m.input.capacityMb());
            if (!m.kind().equals("fluid_heat_generator"))
                gauge("Outlet · "+fluid(m.output.variant),"mB",m.output.millibuckets(),m.output.capacityMb());
        }
        if (m.kind().equals("steam_kinetic_generator")) gauge("Held work","KE",m.shaftCredit(),64);
        if (m.isRotor()) gauge("Rotor potential","KE/t",m.rotorRate(),Math.max(64,m.rotorRate()));
    }

    // Channels describe physical directions, not a guarantee that a recipe or fluid matches.
    private static final int JE=1, LIQUID=2, HEAT=4, SHAFT=8, ITEMS=16;
    private static final String[] TYPES={"JE","Fluid","Heat","Shaft","Items"};
    private static final class Port {
        int in,out;
        List<String> parts=new ArrayList<>();
        void channel(int type,boolean receive,boolean send) {
            if (!receive && !send) return;
            if (receive) in|=type;
            if (send) out|=type;
        }
        void energy(EnergyStorage s) {
            if (s!=null) channel(JE,s.supportsInsertion(),s.supportsExtraction());
        }
        String label() {
            for (int i=0;i<TYPES.length;i++) {
                int mask=1<<i;
                if (((in|out)&mask)!=0) parts.add(TYPES[i]+((in&mask)==0?" out":(out&mask)==0?" in":" both"));
            }
            return parts.isEmpty()?"No mapped socket":clip(String.join("  /  ",parts),150);
        }
    }
    private static Port port(BlockState s,Object node,Direction d) {
        Port v=new Port();
        // KineticNetworks forwards from any part to the master, independent of the JE socket map.
        if(node instanceof MachineBlockEntity m && m.kind().usesPower() && !m.kind().isGenerator() && !m.kind().isBattery())
            v.channel(SHAFT,true,false);
        if (s.getBlock() instanceof FormMachineBlock b) {
            var f=b.portAt(s,d);
            if (f!=null) {
                v.parts.add(f.name());
                boolean in=f.kind().name().endsWith("_IN");
                v.channel(f.kind().energy()?JE:f.kind().fluid()?LIQUID:ITEMS,in,!in);
            }
        } else if (s.getBlock() instanceof MachineBlock b && node instanceof MachineBlockEntity m) {
            var front=s.getValue(MachineBlock.FACING);
            v.parts.add(word(SideConfig.Face.of(d,front).name()));
            if (b.acceptsPower(s,d)) v.energy(m.energyFor(d));
            if (m.kind().isProcessor() && !m.kind().isFluidProcessor()) {
                var mode=m.sides().mode(d,front);
                v.channel(ITEMS,mode.input() && m.kind().outputSlot()>0,mode.output());
                if (mode.output()) v.parts.add(m.sides().eject()?"Auto push":"Pull needed");
            }
            var tanks=m.tanks();
            if (tanks!=null) {
                for (int i=0;i<tanks.size();i++) {
                    var t=tanks.tank(i);
                    v.channel(LIQUID,t.isInput(),!t.isInput());
                }
            } else if (m.fluidFor(d)!=null) {
                var store=m.fluidFor(d);
                v.channel(LIQUID,store.supportsInsertion(),store.supportsExtraction());
            }
        } else if (node instanceof IndustrialHeat.Node m) {
            boolean front=d==m.facing(),rear=d==m.facing().getOpposite();
            if (front || rear) v.parts.add(front?"Front":"Back");
            v.energy(m.energy);
            String k=m.kind();
            if (m.heatSource()) v.channel(HEAT,false,front);
            if (k.startsWith("stirling_") || k.equals("steam_generator")) v.channel(HEAT,front,false);
            if (k.endsWith("_kinetic_generator")) v.channel(SHAFT,false,m.isRotor() || k.startsWith("stirling_")?rear:front);
            if (d==Direction.DOWN && m.hasFluids() && !k.equals("fluid_heat_generator"))
                v.parts.add(m.sending()?"Auto down":"Pull needed");
            if (m.hasFluids()) v.channel(LIQUID,d!=Direction.DOWN,d==Direction.DOWN && !k.equals("fluid_heat_generator"));
            if (m.usesFuel()) v.channel(ITEMS,true,false);
        } else if (node instanceof ElectricPumpBlockEntity) {
            v.channel(JE,true,false);
            v.channel(LIQUID,d==Direction.DOWN,true);
            v.parts.add(d==Direction.DOWN?"Draw below, external pull only":"Pump pushes");
        } else if (node instanceof FluidTankBlockEntity) v.channel(LIQUID,true,true);
        else if (s.getBlock() instanceof CableBlock cable && cable.conducts(s)) v.channel(JE,true,true);
        else if (s.getBlock() instanceof FluidPipeBlock pipe && pipe.carries(s)) v.channel(LIQUID,true,true);
        else if (s.getBlock() instanceof GearboxBlock) v.channel(SHAFT,true,true);
        else if (s.getBlock() instanceof ShaftBlock && s.getValue(RotatedPillarBlock.AXIS)==d.getAxis()) v.channel(SHAFT,true,true);
        else if (s.getBlock() instanceof BarrelBlock || s.getBlock() instanceof ChestBlock) v.channel(ITEMS,true,true);
        return v;
    }
    private static String names(int mask) {
        var names=new ArrayList<String>();
        for (int i=0;i<TYPES.length;i++) if ((mask&(1<<i))!=0) names.add(TYPES[i]);
        return String.join(", ",names);
    }
    private static Face connection(ServerPlayer viewer,BlockPos p,BlockState s,Object node,Direction d) {
        var l=viewer.level();
        var next=p.relative(d);
        var a=port(s,node,d);
        String here=a.label();
        if (!l.isInWorldBounds(next) || !l.hasChunkAt(next)) return new Face(here,"Unavailable","","Outside the loaded area.");
        if (!allowed(viewer,next) || !ClaimTransfers.allowed(l,p,next))
            return new Face(here,"Boundary","","Cannot inspect across this boundary.");
        if (!io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments.openEdge(l,p,d))
            return new Face(here,"Attachment","","Check the cover or transport attachment at this joint.");
        var other=l.getBlockState(next);
        if (other.isAir()) return new Face(here,"Open space","","Nothing touches this face.");
        Object peer=controller(l,next);
        String name=clip(word(BuiltInRegistries.BLOCK.getKey(other.getBlock()).getPath()),120);
        if (s.getBlock() instanceof MachineBlock && origin(l,p).equals(origin(l,next)))
            return new Face(here,"Internal","","Another part of this same installation.");
        var b=port(other,peer,d.getOpposite());
        int forward=a.out&b.in, reverse=a.in&b.out;
        if (s.getBlock() instanceof FluidPipeBlock f) {
            if (!f.routesTo(s,d,other)) forward&=~LIQUID;
            if (!f.joins(s,other) && other.getBlock() instanceof FluidPipeBlock) forward=reverse=0;
        }
        if (other.getBlock() instanceof FluidPipeBlock f) {
            if (!f.routesTo(other,d.getOpposite(),s)) reverse&=~LIQUID;
            if (!f.joins(other,s) && s.getBlock() instanceof FluidPipeBlock) forward=reverse=0;
        }
        String tip;
        if ((forward|reverse)!=0) {
            tip="Directions match. "+(forward==0?"":"Send "+names(forward)+". ")+(reverse==0?"":"Receive "+names(reverse)+".");
        } else if (((a.in|a.out)&(b.in|b.out))!=0)
            tip="Directions disagree. Turn a device or change a side setting.";
        else if (a.in+a.out==0 || b.in+b.out==0)
            tip="No mapped pair here. Check the selected faces. Special adapters may have their own rules.";
        else tip="No shared channel on these two faces. Check the transport type.";
        return new Face(here,name,b.label(),tip);
    }
}
