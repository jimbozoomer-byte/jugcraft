package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat;
import io.github.jimbozoomer.jugcraft.juganism.EnergyCubeEntity;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.SolarGeneratorEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.kinetic.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.WorkshopEngines;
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
 * trace pipes, match recipes, or make even a speculative resource transfer.
 * Tank readings follow the same bounded group as a bucket, filtered by viewer access. */
public final class LineSurvey {
    private LineSurvey() {}
    private static final long MB=FluidNetworks.DROPLETS_PER_MB;
    private final List<Gauge> gauges=new ArrayList<>();
    private LineStation station=LineStation.None.INSTANCE;
    private boolean direct;
    private Component state=Component.literal("Local connections");
    private Component remedy=Component.literal("Select a face to compare it with the touching block.");

    static boolean supported(Level l,BlockPos p) {
        Block b=l.getBlockState(p).getBlock();
        if (b instanceof FlywheelBlock || b instanceof SteamEngineBlock || b instanceof HandCrankBlock) return true;
        if (ItemWalk.supports(b) || b instanceof MachineBlock || b instanceof CableBlock || b instanceof FluidPipeBlock || b instanceof ShaftBlock || b instanceof GearboxBlock) return true;
        var node=l.getBlockEntity(p);
        if (node instanceof WorkshopEntity || node instanceof EnergyCubeEntity || node instanceof SolarGeneratorEntity) return true;
        return node instanceof io.github.jimbozoomer.jugcraft.workshop.BatchPressEntity || Conversion.of(node)!=null || node instanceof IndustrialHeat.Node || node instanceof ElectricPumpBlockEntity || node instanceof FluidTankBlockEntity;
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
        var node=controller(l,p);
        if(node instanceof WorkshopEngines.Node e)return e.permitted(viewer);
        if(node instanceof WorkshopEntity shop)return shop.canOpen(viewer);
        return !(node instanceof MachineBlockEntity m && m.companionLocked());
    }
    public static Sample read(ServerPlayer viewer,BlockPos p,Direction side,int menu) {
        return read(viewer,p,side,menu,null,false);
    }
    static Sample read(ServerPlayer viewer,BlockPos p,Direction side,int menu,LineDispatch counter,boolean direct) {
        if (!allowed(viewer,p)) throw new IllegalArgumentException("Unavailable instrument");
        var l=viewer.level();
        var s=l.getBlockState(p);
        Object node=controller(l,p);
        var report=new LineSurvey();
        report.direct=direct;
        report.measure(viewer,p,s,node);
        var kind=Conversion.of(node);
        if(kind!=null) report.station=counter==null?new LineStation.Exchange(kind,0,0,-1,0,0,0,0):counter.exchange(kind);
        var sent=counter==null?null:counter.read();
        List<Face> faces=new ArrayList<>();
        for (Direction d:Direction.values()) faces.add(connection(viewer,p,s,node,d));
        return new Sample(menu,l.getGameTime(),p,side,report.state,report.remedy,List.copyOf(report.gauges),List.copyOf(faces),sent,report.station);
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
        else if (node instanceof WorkshopEntity shop) {
            power(shop.energy());
            var station=shop.workshop.station;
            String advice=switch(shop.status()) {
                case DISABLED -> "Machines are disabled on this server.";
                case PAUSED, NEED_PULSE -> "Check the redstone mode and signal.";
                case NO_POWER -> "Check the cube output direction and the power switch on the receiving face.";
                case OUTPUT_FULL, FULL -> "Make room for the output or connect a receiver with space.";
                case NEED_CHARGE, WRONG_FEED -> "Check the secondary ingredient and the feed side for this recipe.";
                case RUNNING -> "Watch stored charge and the output. Open the machine for progress on each lane.";
                default -> station==Juganism.Station.SMELTER ? "Try one raw iron in the input. A base smelt needs 10,000 JE."
                        : "Check the recipe, quantities and the input face.";
            };
            advise(word(shop.status().name()),advice);
        } else if (node instanceof EnergyCubeEntity cube) {
            power(cube.energy());
            String front=s.getValue(DirectionalBlock.FACING).getName();
            advise("Output "+front,"The other faces take charge. Sneak and use an empty hand on the desired output face.");
        } else if (node instanceof SolarGeneratorEntity generator) {
            power(generator.energy());
            advise("Generator output",s.is(Juganism.solar) ? "Keep the sky above clear. Expect 50 JE/t in clear daylight or 25 in rain."
                    : "Check exposure and connect a receiver to the generator base.");
        } else if (node instanceof IndustrialHeat.Node m) heat(viewer,p,m);
        else if(node instanceof ElectricMotorBlockEntity m) {
            power(m.energy());
            String front=word(s.getValue(ElectricMotorBlock.FACING).name());
            advise(m.energy().getAmount()<2?"Supply charge":"Shaft output   /   "+front,
                    "Feed JE on any face. Run a shaft "+front.toLowerCase(Locale.ROOT)+" to a load with room. The motor spends only what it can turn.");
        } else if(node instanceof DynamoBlockEntity m) {
            power(m.energy());
            advise(m.energy().getAmount()>=m.energy().getCapacity()?"Charge store full":"Shaft to charge",
                    "Drive any side with a shaft. Connect a battery input or cable on another side. Check Sent here for delivery.");
        } else if(node instanceof WorkshopEngines.Node m && Conversion.of(m)==Conversion.WORKSHOP) {
            power(m.energy);
            gauge("Shaft buffer","KE",m.kinetic,4096);
            advise(!viewer.level().hasNeighborSignal(p)?"Switch on redstone":m.energy.getAmount()>=m.energy.getCapacity()?"Charge store full":"Rear shaft to front cable",
                    "Keep the operator available. Feed a shaft on the "+word(m.facing().getOpposite().name())+" face. Draw JE on the "+word(m.facing().name())+" face.");
        }
        else if (node instanceof ElectricPumpBlockEntity pump) pump(viewer,p,pump);
        else if (node instanceof FluidTankBlockEntity t) {
            bank(viewer,p,t);
        } else if (s.getBlock() instanceof CableBlock cable) {
            advise(cable.conducts(s)?"Cable open":"Cable closed", "Local limit "+cable.transferRate(s)+" JE/t. Inspect both ends for source direction, reserve and demand.");
        } else if (s.getBlock() instanceof FluidPipeBlock pipe) {
            advise(pipe.carries(s)?"Pipe open":"Pipe closed", "Local limit "+pipe.transferRate()/MB+" mB per tick per push. Check valve direction and the receiving tank.");
        } else if (node instanceof io.github.jimbozoomer.jugcraft.workshop.BatchPressEntity press) {
            gauge("Press clutch","KE",press.driveReading(),16);
            advise("Batch Metal Press","Supply 16 KE per tick at the "+press.socket().getName()+" brass socket. Fit the die shown in the job. Extract below.");
        } else if (node instanceof FlywheelBlockEntity wheel) {
            gauge("Stored rotation","KE",wheel.stored(),FlywheelBlockEntity.CAPACITY);
            advise("Flywheel","The marked face sends stored rotation. Feed any other face. Some work is lost to friction.");
        } else if (s.getBlock() instanceof SteamEngineBlock) {
            advise("Steam engine","Trace the rear shaft under Connections. Check fuel, water and room at the receiver.");
        } else if (s.getBlock() instanceof HandCrankBlock) {
            advise("Hand crank","Follow the output under Connections. Turn the crank and compare the receiver before and after.");
        } else if (ItemWalk.supports(s.getBlock())) {
            advise("Follow an item","Hold a sample off hand. In Connections choose an output, then Items. You keep the sample.");
        } else if (node instanceof BeltPulleyBlockEntity pulley) {
            advise(pulley.link()==null?"Unlinked pulley":"Belt pulley","Trace from the drive to include the belt. Starting here checks the selected axle end.");
        } else if (s.getBlock() instanceof GearboxBlock) {
            advise("Gearbox","All six faces can turn or branch a shaft line. A receiver must have room for work.");
        } else if (s.getBlock() instanceof ShaftBlock) {
            advise("Shaft along "+s.getValue(RotatedPillarBlock.AXIS).getName().toUpperCase(Locale.ROOT),
                    "Align the ends with a drive and a receiver. Select a face to see the joint.");
        } else advise("Missing controller","Check that all parts are present and loaded.");
    }
    private static List<FluidTankBlockEntity> visibleTanks(ServerPlayer viewer,BlockPos p) {
        return TankGroup.tanks(viewer.level(),p,next->access(viewer,next));
    }
    private void bank(ServerPlayer viewer,BlockPos p,FluidTankBlockEntity local) {
        var cells=new ArrayList<LineStation.Cell>();
        var kinds=new HashSet<FluidVariant>();
        long amount=0,capacity=0;
        for(var tank:visibleTanks(viewer,p)) {
            var store=tank.storage;
            if(store.amount>0) kinds.add(store.variant);
            amount+=store.amount;
            capacity+=store.getCapacity();
            cells.add(new LineStation.Cell(tank.getBlockPos(),clip(fluid(store.variant),90),store.amount,store.getCapacity()));
        }
        if(direct && !cells.isEmpty()) station=new LineStation.Bank(List.copyOf(cells));
        String contents=kinds.isEmpty()?"Empty":kinds.size()>1?"Mixed":fluid(kinds.iterator().next());
        gauge("Here · "+fluid(local.storage.variant),"mB",local.storage.amount/MB,local.storage.getCapacity()/MB);
        gauge("Joined · "+contents,"mB",amount/MB,capacity/MB);
        if(kinds.size()>1) advise("Different liquids joined","Separate the tanks or drain one liquid before refilling. Select each tank to check what it holds.");
        else if(amount>=capacity) advise(contents+" · bank full","Use an empty bucket or extract from any joined tank. A pump above can draw into a new line.");
        else advise(contents+" · "+cells.size()+" visible tank"+(cells.size()==1?"":"s"),
                "Use a bucket on any tank. The bank fills from the bottom and drains from the top. Breaking one keeps its share.");
    }

    private void pump(ServerPlayer viewer,BlockPos p,ElectricPumpBlockEntity m) {
        var t=m.tier();
        var control=m.control();
        var level=viewer.level();
        String liquid=fluid(m.bufferedFluid());
        if(direct) station=new LineStation.Pump(control,level.hasNeighborSignal(p),m.factoryPump(),m.factoryPump()&&m.owner==null,
                m.intakeDepth(),t.energyPerTick(),t.pumpMbPerTick(),clip(liquid,90),m.bufferedDrops());
        gauge("Buffer · "+liquid,"mB",m.bufferedMb(),t.bufferBuckets()*1000);
        power(m.energy());
        gauge("Last intake","mB",m.intakeMb(),Math.max(1000,t.pumpMbPerTick()));
        gauge("Last delivery","mB",m.deliveryMb(),t.pumpMbPerTick());
        String path=m.factoryPump()?"Clear the tube path up to 32 blocks down. The owner needs access.":"Place water, a lava source or a filled tank immediately below.";
        if(!m.running(level)) {
            switch(control.mode()) {
                case STOP -> advise("Paused","Select a running mode at the pump. External equipment can still draw from the buffer.");
                case HIGH -> advise("Waiting for power signal","Apply redstone or select Always. JE supplies energy separately.");
                default -> advise("Held by redstone","Remove the signal or select Always to resume.");
            }
        } else if(control.drain() && m.bufferedDrops()==0)
            advise("Drained","Intake is closed. Change the source safely, then reopen intake.");
        else if(m.energy().getAmount()<t.energyPerTick())
            advise("Pump needs charge","Supply at least "+t.energyPerTick()+" JE per working stroke. Connect power on any face.");
        else if(m.deliveryMb()>0)
            advise("Pumping","Last stroke took "+m.intakeMb()+" and sent "+m.deliveryMb()+" mB. Select Sent here to measure delivery by face.");
        else if(m.bufferedDrops()>0) {
            if(control.mask()==0) advise(liquid+" · external pull only","All automatic outlets are off. Enable an outlet at the pump or use an extractor.");
            else if(!blockedReceiver(viewer,p,m)) advise(liquid+" waiting","Check the enabled outlets. Connect a matching tank or check pipe direction and room at the far end.");
        } else if(m.factoryPump() && m.owner==null)
            advise("Tube needs an operator","Open this pump with an empty hand and choose Bind to me. Inspection alone leaves ownership unchanged.");
        else if(m.sourceDelay()>0) advise("Between source draws","A source takes one bucket at a time. Next draw in up to "+m.sourceDelay()+" ticks.");
        else if(m.factoryPump() && m.intakeDepth()==0) advise("No reachable intake",path);
        else if(!m.factoryPump() && allowed(viewer,p.below()) && ClaimTransfers.allowed(level,p,p.below())
                && level.getBlockEntity(p.below()) instanceof FluidTankBlockEntity
                && visibleTanks(viewer,p.below()).stream().noneMatch(tank->tank.storage.amount>0))
            advise("Supply tank empty","Fill the tank below with a bucket or feed it from a pipe.");
        else advise("Intake idle",path+" Check supply and access.");
    }
    private boolean blockedReceiver(ServerPlayer viewer,BlockPos p,ElectricPumpBlockEntity pump) {
        var level=viewer.level();
        for(var d:Direction.values()) {
            var next=p.relative(d);
            if(!pump.control().sends(d) || !level.hasChunkAt(next)
                    || !(level.getBlockEntity(next) instanceof FluidTankBlockEntity)
                    || !allowed(viewer,next) || !ClaimTransfers.allowed(level,p,next)
                    || !io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments.openEdge(level,p,d)) continue;
            var group=visibleTanks(viewer,next);
            String where=d==Direction.UP?"above":"to the "+d.getName();
            String liquid=fluid(pump.bufferedFluid());
            for(var cell:group) if(cell.storage.amount>0) {
                if(!pump.bufferedFluid().equals(cell.storage.variant)) {
                    advise(liquid+" waiting · different liquid","The tank "+where+" holds "+fluid(cell.storage.variant)+". Drain it or open a matching outlet.");
                    return true;
                }
                break;
            }
            if(!group.isEmpty() && group.stream().allMatch(t->t.storage.amount>=t.storage.getCapacity())) {
                advise(liquid+" waiting · tank full","The tank "+where+" is full. Draw from it, add a joined tank or open another outlet.");
                return true;
            }
        }
        return false;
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
            long limit=BatteryEnergyStorage.cutoff(e.getCapacity(),floor);
            String front=word(m.getBlockState().getValue(MachineBlock.FACING).getName());
            if (!m.batteryAvailable()) advise("Missing tank capacity","Restore the matched flow modules or remove surplus electrolyte.");
            else if (m.policy()==3) advise("Battery isolated","Change operating mode to enable charging or discharge.");
            else if (m.policy()==1) advise("Charge only","Enable discharge to feed the "+front+" face. Charge enters through the other faces.");
            else if (e.getCapacity()==0) advise("No capacity","Check the electrolyte and matched tank modules.");
            else if (!m.reserveReady() || e.getAmount()<=limit) {
                long resume=BatteryEnergyStorage.restart(e.getCapacity(),floor);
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
        if(node instanceof io.github.jimbozoomer.jugcraft.workshop.BatchPressEntity press) {
            if(d==press.socket())v.channel(SHAFT,true,false);
            v.channel(ITEMS,d!=Direction.DOWN,d==Direction.DOWN);
            return v;
        }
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
        } else if (node instanceof WorkshopEntity shop) {
            // Use the live sided lookup so a disabled JE face stays closed on the instrument.
            if (shop.getLevel()!=null) v.energy(EnergyStorage.SIDED.find(shop.getLevel(),shop.getBlockPos(),d));
            int[] slots=shop.getSlotsForFace(d);
            if (slots.length>0) {
                // Each role exposes only inputs or only outputs. No inventory read is needed.
                boolean output=shop.canTakeItemThroughFace(slots[0],net.minecraft.world.item.ItemStack.EMPTY,d);
                v.channel(ITEMS,!output,output);
            }
        } else if (node instanceof EnergyCubeEntity) {
            boolean output=d==s.getValue(DirectionalBlock.FACING);
            v.channel(JE,!output,output);
        } else if (node instanceof SolarGeneratorEntity generator) {
            v.energy(generator.energy());
        } else if(node instanceof ElectricMotorBlockEntity m) {
            v.energy(m.energy());
            v.channel(SHAFT,false,d==s.getValue(ElectricMotorBlock.FACING));
        } else if(node instanceof DynamoBlockEntity m) {
            v.energy(m.energy());
            v.channel(SHAFT,true,false);
        } else if(node instanceof WorkshopEngines.Node m && Conversion.of(m)==Conversion.WORKSHOP) {
            v.channel(JE,false,d==m.facing());
            v.channel(SHAFT,d==m.facing().getOpposite(),false);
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
        } else if (node instanceof ElectricPumpBlockEntity pump) {
            v.channel(JE,true,false);
            v.channel(LIQUID,d==Direction.DOWN,true);
            v.parts.add(d==Direction.DOWN?"Draw below, external pull only":pump.control().sends(d)?"Auto outlet + pull":"External pull only");
        } else if (node instanceof FluidTankBlockEntity) v.channel(LIQUID,true,true);
        else if (s.getBlock() instanceof CableBlock cable && cable.conducts(s)) v.channel(JE,true,true);
        else if (s.getBlock() instanceof FluidPipeBlock pipe && pipe.carries(s)) v.channel(LIQUID,true,true);
        else if (s.getBlock() instanceof FlywheelBlock) {
            boolean sends=d==s.getValue(FlywheelBlock.FACING);
            v.channel(SHAFT,!sends,sends);
        } else if (s.getBlock() instanceof SteamEngineBlock) v.channel(SHAFT,false,d==s.getValue(SteamEngineBlock.FACING).getOpposite());
        else if (s.getBlock() instanceof HandCrankBlock) v.channel(SHAFT,false,d==s.getValue(HandCrankBlock.FACING));
        else if (s.getBlock() instanceof GearboxBlock) v.channel(SHAFT,true,true);
        else if (s.getBlock() instanceof ShaftBlock && s.getValue(RotatedPillarBlock.AXIS)==d.getAxis()) v.channel(SHAFT,true,true);
        else if (s.getBlock() instanceof io.github.jimbozoomer.jugcraft.logistics.ItemPipeBlock) v.channel(ITEMS,true,true);
        else if (s.getBlock() instanceof io.github.jimbozoomer.jugcraft.logistics.PneumaticExtractorBlock) {
            boolean intake=s.getValue(io.github.jimbozoomer.jugcraft.logistics.PneumaticExtractorBlock.FACING)==d;
            v.channel(ITEMS,intake,!intake);
        } else if (s.getBlock() instanceof io.github.jimbozoomer.jugcraft.logistics.ItemSorterBlock) {
            boolean outlet=s.getValue(io.github.jimbozoomer.jugcraft.logistics.ItemSorterBlock.FACING)==d;
            v.channel(ITEMS,!outlet,outlet);
        }
        else if (s.getBlock() instanceof BarrelBlock || s.getBlock() instanceof ChestBlock) v.channel(ITEMS,true,true);
        return v;
    }
    static boolean shaftSide(BlockState s,Object node,Direction face,boolean out) {
        Port v=port(s,node,face);
        return ((out?v.out:v.in)&SHAFT)!=0;
    }
    static boolean itemSide(BlockState s,Object node,Direction face,boolean out) {
        Port v=port(s,node,face);
        return ((out?v.out:v.in)&ITEMS)!=0;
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
        if (((forward&JE)!=0 && (reverse&SHAFT)!=0) || ((reverse&JE)!=0 && (forward&SHAFT)!=0)) {
            tip="Loss loop. Charge can feed the same shaft. Put a shaft between the two machines or turn the motor.";
        } else if ((forward|reverse)!=0) {
            tip="Directions match. "+(forward==0?"":"Send "+names(forward)+". ")+(reverse==0?"":"Receive "+names(reverse)+".");
        } else if (((a.in|a.out)&(b.in|b.out))!=0)
            tip="Directions disagree. Turn a device or change a side setting.";
        else if (a.in+a.out==0 || b.in+b.out==0)
            tip="No mapped pair here. Check the selected faces. Special adapters may have their own rules.";
        else tip="No shared channel on these two faces. Check the transport type.";
        return new Face(here,name,b.label(),tip);
    }
}
