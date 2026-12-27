package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.*;

/** Exercise both starting points in the packing guide. The equipped shop
 * meters net draw. The new shop crafts the machines and pays for generator
 * fuel. Both use the real recipes and accelerate processing ticks. */
public final class MarsWorkshopGameTests {
    // Fabric can reuse the entry point across tests in the same batch.
    // Each rig owns its player, temporary machine positions and fuel state.
    private ServerPlayer p;
    private BlockPos tool;
    private long power;
    private static Item part(String id){return BuiltInRegistries.ITEM.getValue(Jugcraft.id(id));}
    private ItemStack take(Item item,int count){
        int slot=find(p.inventoryMenu,9,item);
        var stack=p.inventoryMenu.getSlot(slot).remove(count);
        check(stack.getCount()==count,"Need "+count+" "+item);
        return stack;
    }
    // Start one step earlier than the packing list, with smelted
    // materials and a bench. Pay once for each machine. The test rig
    // exchanges machines beside a single generator, losing any residual
    // charge in the outgoing machine. Keep all fuel in the generator.
    private WorkshopEntity generator;
    private final Set<Block> built=new HashSet<>();
    private long runningTicks;
    private void supply(Item item,int n){
        while(n>0){
            int batch=Math.min(item.getDefaultInstance().getMaxStackSize(),n);
            check(p.getInventory().add(new ItemStack(item,batch)),"Room for "+item);
            n-=batch;
        }
    }
    private void bench(Item result,int n,String pattern,Object... keys){
        Map<Character,ItemLike> key=new HashMap<>();
        for(int i=0;i<keys.length;i+=2)key.put((Character)keys[i],(ItemLike)keys[i+1]);
        make(p,result,n,pattern,key);
    }
    void gatherWorkshop(ServerPlayer pilot,BlockPos machine){
        p=pilot;
        tool=machine;
        for(var s:FlightManual.workshop())supply(s.item(),s.needed());
    }
    void workshop(BlockPos table){
        int fuel=FlightManual.GENERATOR_COAL;
        var w=p.level();
        var iron=Items.IRON_INGOT;
        var copper=Items.COPPER_INGOT;
        var zinc=part("zinc_ingot");
        var tin=part("tin_ingot");
        var nickel=part("nickel_ingot");
        var bronze=part("bronze_ingot");
        var red=Items.REDSTONE;
        var bricks=Items.BRICKS;
        var casing=part("machine_casing");
        var cable=part("copper_cable");
        top(p,table);
        for(int i=0;i<8;i++)bench(Items.FURNACE,1,"CCC"+"C C"+"CCC",'C',Items.COBBLESTONE);
        for(int i=0;i<7;i++)bench(part("bronze_blend"),4,"CCCT",'C',copper,'T',tin);
        p.closeContainer();
        // Borrow one of the eight furnaces before it goes into a machine.
        take(Items.FURNACE,1);
        w.setBlockAndUpdate(tool,Blocks.FURNACE.defaultBlockState());
        var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)w.getBlockEntity(tool);
        furnace.setItem(0,take(part("bronze_blend"),28));furnace.setItem(1,take(Items.COAL,4));
        for(int i=0;i<5700 && furnace.getItem(2).getCount()<28;i++)
            net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.serverTick(w,tool,w.getBlockState(tool),furnace);
        check(furnace.getItem(2).is(bronze) && furnace.getItem(2).getCount()==28,"Smelt the bronze blend");
        check(p.getInventory().add(furnace.removeItem(2,28)),"Collect bronze");
        w.removeBlock(tool,false);supply(Items.FURNACE,1);
        top(p,table);
        for(int i=0;i<2;i++)bench(Items.BLAST_FURNACE,1,"III"+"IFI"+"SSS",'I',iron,'F',Items.FURNACE,'S',Items.SMOOTH_STONE);
        bench(Items.CHEST,1,"PPP"+"P P"+"PPP",'P',Items.OAK_PLANKS);
        bench(Items.HOPPER,1,"I I"+"ICI"+" I ",'I',iron,'C',Items.CHEST);
        bench(Items.PISTON,1,"PPP"+"CIC"+"CRC",'P',Items.OAK_PLANKS,'C',Items.COBBLESTONE,'I',iron,'R',red);
        for(int i=0;i<3;i++){
            bench(Items.IRON_BLOCK,1,"IIIIIIIII",'I',iron);
            bench(Items.SHEARS,1," I I",'I',iron);
        }
        bench(Items.ANVIL,1,"BBB"+" I "+"III",'I',iron,'B',Items.IRON_BLOCK);
        for(int i=0;i<5;i++)bench(casing,1,"BZB"+"Z Z"+"BZB",'B',bronze,'Z',zinc);
        for(int i=0;i<2;i++)bench(cable,4,"CTC",'C',copper,'T',tin);
        for(int i=0;i<4;i++)bench(part("arc_furnace_casing"),8,"KNK"+"N N"+"KNK",'N',nickel,'K',bricks);
        bench(part("arc_furnace_controller"),1,"NCNRMRNFN",'N',nickel,'C',cable,'R',red,'M',casing,'F',Items.BLAST_FURNACE);
        bench(part("heat_generator"),1,"IIIWOWCFC",'I',iron,'W',Items.OAK_PLANKS,'O',part("osmium_ingot"),'C',copper,'F',Items.FURNACE);
        bench(part("metallurgic_infuser"),1,"IFIRORIFI",'I',iron,'F',Items.FURNACE,'R',red,'O',part("osmium_ingot"));
        bench(part("coke_oven"),1,"KIKKFKKIK",'K',bricks,'I',iron,'F',Items.FURNACE);
        bench(part("metal_press"),1,"BPBCMCBAB",'B',bronze,'P',Items.PISTON,'C',cable,'M',casing,'A',Items.ANVIL);
        bench(part("alloy_smelter"),1,"BCBFMFBRB",'B',bronze,'C',cable,'F',Items.FURNACE,'M',casing,'R',red);
        p.closeContainer();
        take(part("arc_furnace_casing"),26);
        var gen=tool.north();
        take(part("heat_generator"),1);
        generator=placeWorkshop("heat_generator",gen);
        generator.setItem(0,take(Items.COAL,fuel));
        process("metal_press","iron_plate",2,take(iron,2));
        process("alloy_smelter","brass_ingot",4,take(copper,3),take(zinc,1));
        top(p,table);
        bench(part("steel_foundry"),1,"KHKPFPKKK",'K',bricks,'H',Items.HOPPER,'P',part("iron_plate"),'F',Items.BLAST_FURNACE);
        bench(part("wire_drawer"),1,"ZSZCMCZRZ",'Z',part("brass_ingot"),'S',Items.SHEARS,'C',cable,'M',casing,'R',red);
        p.closeContainer();
        process("coke_oven","coke",4,take(Items.COAL,4));
        process("steel_foundry","steel_ingot",4,take(iron,4),take(part("coke"),4));
        process("metal_press","steel_plate",4,take(part("steel_ingot"),4));
        process("wire_drawer","copper_wire",3,take(copper,1));
        top(p,table);
        bench(part("jimta_extractor"),1,"IPICMCIPI",'I',part("steel_plate"),'P',Items.SHEARS,'C',part("copper_wire"),'M',casing);
        p.closeContainer();
        check(built.size()==5,"Press, smelter, coke oven, foundry and drawer built");

        // Assemble the arc furnace before opening the stock list. In a
        // running world this gives its ordinary structure check time to run.
        var controller=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("arc_furnace_controller"));
        take(controller.asItem(),1);
        built.add(controller);
        shell(JugcraftMachines.ARC_FURNACE_CASING);
        install(controller,tool,Direction.NORTH);
        for(var s:FlightManual.stock())supply(s.item(),s.needed());
    }
    @GameTest public void workbenchSeparatesStarterToolsAndLocalCrafts(GameTestHelper h){
        var w=h.getLevel();
        var table=h.absolutePos(new BlockPos(1,2,1));
        var player=TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(table.south()),180,0);
        w.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
        var wood=part("larch_planks");
        Map<Character,ItemLike> key=Map.of('P',wood,'S',Items.STICK,'I',Items.IRON_INGOT,'C',Items.COBBLESTONE);
        for(var item:key.values())player.getInventory().add(new ItemStack(item,40));
        // Use an empty hand to open a real workbench. Test the normal selected
        // output for both vanilla tools and the local recipes with the same ingredients.
        player.getInventory().setSelectedSlot(8);
        try{
            top(player,table);
            make(player,Items.WOODEN_PICKAXE,1,"PPP S  S ",key);
            make(player,part("wilds_sand_rake"),1,"P  PSSP  ",key);
            make(player,Items.WOODEN_SWORD,1,"P  P  S  ",key);
            make(player,part("furniture_material"),8,"PP S",key);
            make(player,Items.STONE_SHOVEL,1,"C  S  S  ",key);
            make(player,part("jimta_crank"),1,"SSC",key);
            make(player,Items.IRON_PICKAXE,1,"III S  S ",key);
            make(player,Items.IRON_AXE,1,"II IS  S ",key);
            make(player,part("jimta_wire_cutters"),1,"I S I S I",key);
            make(player,Items.IRON_SHOVEL,1,"I  S  S  ",key);
            make(player,part("jimta_weeding_trowel"),1,"ISS",key);
        }finally{
            player.closeContainer();
            w.removeBlock(table,false);
        }
        h.succeed();
    }

    @GameTest public void gatheringCountsCommonMaterialsOnce(GameTestHelper h){
        var amounts=new LinkedHashMap<Item,Integer>();
        for(var row:FlightManual.gathering())
            h.assertTrue(amounts.put(row.item(),row.needed())==null,"Only one line per material");
        var expected=new LinkedHashMap<Item,Integer>();
        for(var list:List.of(FlightManual.stock(),FlightManual.workshop()))
            for(var row:list)expected.merge(row.item(),row.needed(),Integer::sum);
        expected.put(Items.CLAY_BALL,expected.remove(Items.BRICKS)*4);
        h.assertTrue(amounts.equals(expected) && amounts.get(Items.CLAY_BALL)==108 && amounts.get(Items.IRON_INGOT)==89
                && amounts.get(Items.COAL)==74 && amounts.get(part("osmium_ingot"))==6
                && amounts.get(Items.REDSTONE)==22,"The field trip pays for both lists");
        var inv=TestPlayers.survivor(h).getInventory();
        inv.add(new ItemStack(Items.RAW_IRON,3));
        inv.add(new ItemStack(Items.IRON_INGOT,2));
        inv.add(new ItemStack(Items.OAK_PLANKS,4));
        inv.add(new ItemStack(part("larch_planks"),3));
        inv.add(new ItemStack(Items.CLAY_BALL,5));inv.add(new ItemStack(Items.BRICK,3));
        inv.add(new ItemStack(Items.BRICKS,2));inv.add(new ItemStack(Items.CLAY,1));
        h.assertTrue(FlightManual.carried(new FlightManual.Supply(Items.CLAY_BALL,108),inv,true)==20
                && FlightManual.carried(new FlightManual.Supply(Items.BRICKS,27),inv,false)==2,
                "Each form of clay counts once on the field sheet and only completed blocks count at the bench");
        inv.add(new ItemStack(part("raw_osmium"),4));
        inv.add(new ItemStack(part("osmium_ingot"),2));
        var osmium=new FlightManual.Supply(part("osmium_ingot"),6);
        h.assertTrue(FlightManual.carried(osmium,inv,true)==6 && FlightManual.carried(osmium,inv,false)==2,
                "Gathering counts raw osmium, the workshop only counts smelted ingots");
        var iron=new FlightManual.Supply(Items.IRON_INGOT,89);
        h.assertTrue(FlightManual.carried(iron,inv,true)==5 && FlightManual.carried(iron,inv,false)==2,
                "Raw metal counts in the field and finished ingots count in the workshop");
        h.assertTrue(FlightManual.carried(new FlightManual.Supply(Items.OAK_PLANKS,13),inv,true)==7,
                "Mixed planks count for the chest, piston and Heat Generator");
        h.succeed();
    }

    @GameTest(maxTicks=180) public void fuelledWorkshop(GameTestHelper h){
        new MarsWorkshopGameTests().runFuelledWorkshop(h);
    }
    private void runFuelledWorkshop(GameTestHelper h){
        if(h.getLevel().getGameTime()%20!=0){h.runAfterDelay(1,()->runFuelledWorkshop(h));return;}
        var w=h.getLevel();
        p=TestPlayers.survivor(h);
        var pad=h.absolutePos(BlockPos.ZERO).atY(238);
        var table=pad.south(4);
        // Keep the full five-wide pad clear of large machines.
        tool=table.east(7);
        Lander ship=null;
        try{
            p.snapTo(Vec3.atBottomCenterOf(pad.south(3)),180,0);
            w.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
            w.setBlockAndUpdate(pad.below(),Blocks.STONE.defaultBlockState());
            int fuel=FlightManual.GENERATOR_COAL;
            gatherWorkshop(p,tool);
            workshop(table);
            mill(table);
            top(p,table);
            craft(p);
            dress(p);
            ship=launchPad(p,pad);
            System.out.println("[workshop] Started "+(fuel-generator.getItem(0).getCount())+" generator coal in "+runningTicks+" simulated processing ticks");
        }finally{
            p.closeContainer();p.stopRiding();
            if(ship!=null)ship.discard();
            w.removeBlock(tool.north(),false);
            w.removeBlock(tool,false);
            shell(Blocks.AIR);
            for(var q:List.of(table,pad,pad.below()))w.removeBlock(q,false);
        }
        h.succeed();
    }
    private void install(Block block,BlockPos pos,Direction facing){
        var w=p.level();
        var state=block.defaultBlockState().setValue(MachineBlock.FACING,facing);
        if(block instanceof LargeMachineBlock large){
            state=large.formed(state);
            var shape=large.footprint(state);
            for(int i=0;i<shape.size();i++)
                check(w.isEmptyBlock(shape.partPos(pos,facing,i)),"Clear footprint for "+block+" part "+i);
        }
        w.setBlockAndUpdate(pos,state);
        block.setPlacedBy(w,pos,state,p,new ItemStack(block));
    }
    private void shell(Block casing){
        var center=tool.south();
        for(var q:BlockPos.betweenClosed(center.offset(-1,-1,-1),center.offset(1,1,1)))
            if(!q.equals(tool))p.level().setBlockAndUpdate(q,casing.defaultBlockState());
    }
    private WorkshopEntity placeWorkshop(String id,BlockPos pos){
        var w=p.level();
        var block=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
        check(w.isEmptyBlock(pos),"Clear space for "+id);
        w.setBlockAndUpdate(pos,block.defaultBlockState());
        return (WorkshopEntity)w.getBlockEntity(pos);
    }
    private void tickWorkshop(WorkshopEntity machine){
        var state=machine.getBlockState();
        var ticker=Objects.requireNonNull(state.getTicker(p.level(),Juganism.entityType));
        ticker.tick(p.level(),machine.getBlockPos(),state,machine);
    }
    // On a new shop the Heat Generator has to deliver through a real block face.
    // An equipped shop gets metered JE and pays only for completed work.
    private long supplyPower(EnergyStorage energy){
        if(generator!=null){
            runningTicks++;
            tickWorkshop(generator);
        }else if(energy!=null && energy.supportsInsertion()){
            try(var tx=Transaction.openOuter()){
                long added=energy.insert(128,tx);
                tx.commit();
                return added;
            }
        }
        return 0;
    }
    private void circuits(){
        String id="metallurgic_infuser";
        if(generator!=null){
            take(part(id),1);
            built.add(BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id)));
        }
        var infuser=placeWorkshop(id,tool);
        try{
            infuse(infuser,"osmium_ingot","basic_circuit",4,8);
            infuse(infuser,"basic_circuit","advanced_circuit",1,6);
        }finally{
            p.level().removeBlock(tool,false);
        }
    }
    private void infuse(WorkshopEntity infuser,String input,String result,int count,int dust){
        infuser.setItem(WorkshopEntity.INPUT,take(part(input),count));
        infuser.setItem(WorkshopEntity.FEED,take(Items.REDSTONE,dust));
        var energy=infuser.energy();
        long supplied=energy.getAmount();
        for(int i=0;i<count*200+20 && infuser.getItem(WorkshopEntity.OUTPUT).getCount()<count;i++){
            supplied+=supplyPower(energy);
            tickWorkshop(infuser);
        }
        if(generator==null)power+=supplied-energy.getAmount();
        var output=infuser.removeItem(WorkshopEntity.OUTPUT,count);
        check(output.is(part(result)) && output.getCount()==count && infuser.isEmpty(),
                "Metallurgic Infuser should yield "+count+" "+result+", got "+output+" ("+infuser.status()+")");
        check(p.getInventory().add(output),"Room for "+result);
    }
    private void process(String machine,String output,int count,ItemStack... feed){
        var w=p.level();
        var block=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(machine));
        var at=tool;
        if(generator==null){
            w.setBlockAndUpdate(at,block.defaultBlockState().setValue(MachineBlock.FACING,Direction.NORTH));
        }else{
            if(built.add(block))take(block.asItem(),1);
            // Keep the generator fixed. Put the smelter's west input against its east face.
            if(block instanceof LargeMachineBlock large && large.kind().powerPort()!=null){
                var port=large.kind().powerPort();
                var contact=tool.north().relative(port.face().getOpposite());
                at=large.footprint(block.defaultBlockState()).masterPos(contact,Direction.NORTH,port.part());
            }
            if(!w.getBlockState(at).is(block))install(block,at,Direction.NORTH);
        }
        var be=(MachineBlockEntity)w.getBlockEntity(at);
        for(int i=0;i<feed.length;i++)be.setItem(i,feed[i]);
        int out=be.kind().outputSlot();
        var energy=be.energyFor(null);
        long supplied=energy==null ? 0 : energy.getAmount();
        for(int i=0;i<30000 && be.getItem(out).getCount()<count;i++){
            supplied+=supplyPower(energy);
            be.serverTick(w,at,w.getBlockState(at));
        }
        if(generator==null)power+=supplied-(energy==null ? 0 : energy.getAmount());
        var result=be.getItem(out);
        check(result.is(part(output)) && result.getCount()==count,
                machine+" should yield "+count+" "+output+", got "+result+" with "+be.getItem(0)+" remaining");
        for(int i=0;i<out;i++)check(be.getItem(i).isEmpty(),machine+" retained "+be.getItem(i));
        check(p.getInventory().add(be.removeItem(out,count)),"Room for "+output);
        w.removeBlock(at,false);
        if(machine.equals("arc_furnace_controller"))shell(Blocks.AIR);
    }
    void setup(ServerPlayer pilot,BlockPos machine){
        p=pilot;
        tool=machine;
        var w=p.level();
        shell(JugcraftMachines.ARC_FURNACE_CASING);
        for(var s:FlightManual.stock())check(p.getInventory().add(new ItemStack(s.item(),s.needed())),"Room for "+s);
        w.setBlockAndUpdate(tool,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("arc_furnace_controller"))
                .defaultBlockState().setValue(MachineBlock.FACING,Direction.NORTH));
    }
    void mill(BlockPos bench){
        process("arc_furnace_controller","aluminum_ingot",22,take(part("bauxite"),22));
        process("coke_oven","coke",10,take(Items.COAL,10));
        process("steel_foundry","steel_ingot",10,take(Items.IRON_INGOT,10),take(part("coke"),10));
        process("metal_press","aluminum_plate",22,take(part("aluminum_ingot"),22));
        process("metal_press","steel_plate",10,take(part("steel_ingot"),10));
        process("metal_press","iron_plate",8,take(Items.IRON_INGOT,8));
        process("wire_drawer","copper_wire",6,take(Items.COPPER_INGOT,2));
        process("jimta_extractor","rubber",9,take(part("rubber_log"),9));
        circuits();
        top(p,bench);
        make(p,Items.COAL_BLOCK,1,"CCCCCCCCC",Map.of('C',Items.COAL));
        make(p,Items.COAL_BLOCK,1,"CCCCCCCCC",Map.of('C',Items.COAL));
        make(p,part("iron_shaft"),4,"I  I",Map.of('I',Items.IRON_INGOT));
        make(p,part("copper_cable"),4,"CTC",Map.of('C',Items.COPPER_INGOT,'T',part("tin_ingot")));
        for(int i=0;i<2;i++)make(p,part("electric_motor"),1,"PWPWSWPCP",
                Map.of('P',part("iron_plate"),'W',part("copper_wire"),'S',part("iron_shaft"),'C',part("copper_cable")));
        p.closeContainer();
        for(var s:FlightManual.supplies())check(p.getInventory().countItem(s.item())==s.needed(),"Bench count "+s);
        if(generator==null)check(power==FlightManual.STOCK_ENERGY,"Stock should match the packing guide. Net draw "+power+" JE");
        else check(built.size()==8,"Arc furnace, extractor and Metallurgic Infuser built");
    }
    @GameTest public void orbitalRefillUsesAWorkingHeatGenerator(GameTestHelper h){
        new MarsWorkshopGameTests().runOxygenStop(h);
    }
    private void runOxygenStop(GameTestHelper h){
        craftStationKit(TestPlayers.survivor(h),h.absolutePos(BlockPos.ZERO).atY(207));
        // Flat GameTest presets may omit orbit. OrbitalRefillReview requires it.
        var orbit=h.getLevel().getServer().getLevel(ORBIT);
        if(orbit!=null){
            try{
                pressurize(orbit);
                refill(orbit);
            }finally{
                clearCabin(orbit);
            }
        }
        h.succeed();
    }
    void craftStationKit(ServerPlayer pilot,BlockPos table){
        p=pilot;
        var home=p.level();
        check(!p.isCreative() && !p.isSpectator(),"Survival station crew");
        try{
            home.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
            p.snapTo(Vec3.atBottomCenterOf(table.south()),180,0);
            for(var row:FlightManual.supplies())supply(row.item(),row.needed());
            top(p,table);
            craft(p);
            // Use four hull blocks left over from the ship. Bring the extra
            // cylinder for life support so the pilot keeps the standard spare.
            supply(part("aluminum_plate"),3);supply(Items.GLASS,1);supply(part("rubber"),2);
            supply(part("electric_motor"),2);supply(part("basic_circuit"),1);
            supply(Items.COBBLESTONE,8);supply(Items.IRON_INGOT,3);supply(Items.OAK_PLANKS,2);
            supply(part("osmium_ingot"),1);supply(Items.COPPER_INGOT,2);
            supply(Items.WATER_BUCKET,1);supply(Items.COAL,1);
            top(p,table);
            bench(CYLINDER,1," R AGA A ",'R',part("rubber"),'A',part("aluminum_plate"),'G',Items.GLASS);
            bench(Station.SUPPORT.asItem(),1,"HRHMCMHTH",'H',HULL,'R',part("rubber"),
                    'M',part("electric_motor"),'C',part("basic_circuit"),'T',CYLINDER);
            bench(Items.FURNACE,1,"CCCC CCCC",'C',Items.COBBLESTONE);
            bench(part("heat_generator"),1,"IIIWOWCFC",'I',Items.IRON_INGOT,'W',Items.OAK_PLANKS,
                    'O',part("osmium_ingot"),'C',Items.COPPER_INGOT,'F',Items.FURNACE);
            p.closeContainer();
            dress(p);
        }finally{
            p.closeContainer();
            home.removeBlock(table,false);
        }
    }
    private boolean tap(BlockPos vent,Item item){
        hold(p,item);
        var hit=new BlockHitResult(Vec3.atCenterOf(vent).add(.5,0,0),Direction.EAST,vent,false);
        return p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit).consumesAction();
    }
    // The guide's sealed 4 x 3 x 3 cabin. Only the shell is a fixture.
    private static final BlockPos CABIN=new BlockPos(514,160,514);
    static final BlockPos VENT=CABIN.offset(0,1,2);
    void pressurize(ServerLevel orbit){
        var start=CABIN;
        var vent=VENT;
        var gas=Atmosphere.of(orbit);
        orbit.getChunkAt(start);
        for(int x=0;x<6;x++)for(int y=0;y<5;y++)for(int z=0;z<5;z++){
            boolean shell=x==0 || x==5 || y==0 || y==4 || z==0 || z==4;
            Block block=shell?HULL:Blocks.AIR;
            if(y==0)block=RIB;
            else if(y==4 && z==2)block=LAMP;
            else if(y==2 && (z==0 || z==4) && x>0 && x<5)block=WINDOW;
            else if(y==1 && shell)block=StationFittings.BAND;
            else if(y==2 && x==0 && (z==1 || z==3))block=StationFittings.PORTHOLE;
            orbit.setBlockAndUpdate(start.offset(x,y,z),block.defaultBlockState());
        }
        orbit.setBlockAndUpdate(vent.above(),StationFittings.GAUGE.defaultBlockState().setValue(StationFittings.FACE,Direction.WEST));
        p.teleportTo(orbit,vent.getX()+3.5,vent.getY(),vent.getZ()+.5,Set.of(),90,12,true);
        check(p.level()==orbit,"Pilot is in orbit");
        take(Station.SUPPORT.asItem(),1);
        orbit.setBlockAndUpdate(vent,Station.SUPPORT.defaultBlockState().setValue(LifeSupport.FACE,Direction.EAST));
        var unit=(LifeSupport.Unit)orbit.getBlockEntity(vent);
        take(part("heat_generator"),1);
        generator=placeWorkshop("heat_generator",vent.west());
        check(tap(vent,Items.WATER_BUCKET) && p.getMainHandItem().is(Items.BUCKET),"One water bucket paid");
        gas.queue(unit);gas.step(orbit);
        check(unit.air==0 && unit.water.millibuckets()==1000,"No air without electricity");
        var pack=p.getItemBySlot(EquipmentSlot.CHEST);
        for(int i=0;i<Suit.CAPACITY;i++)Suit.breathe(p);
        check(Suit.air(pack)==0,"The unpowered cabin needs a suit");
        use(p,AIR);
        check(Suit.air(pack)==Suit.CAPACITY && p.getMainHandItem().is(CYLINDER),"Use the carried spare");
        generator.setItem(WorkshopEntity.INPUT,take(Items.COAL,1));
        for(int second=1;second<=26;second++){
            for(int i=0;i<20;i++)tickWorkshop(generator);
            gas.queue(unit);gas.step(orbit);
            if(second==14){
                check(gas.safe(p),"The room can supply its pilot");
                check(!tap(vent,CYLINDER) && p.getMainHandItem().is(CYLINDER),"Do not spend the safety reserve");
            }
        }
        check(unit.volume==36 && unit.water.millibuckets()==688 && generator.isEmpty()
                && unit.power.getAmount()+generator.energy().getAmount()==16_000L-312*LifeSupport.COST,
                "Every dose uses 24 JE and one mB from real workshop supplies");
        System.out.println("[refill] "+orbit.dimension()+" - one bucket and one coal, early fill refused, "
                +unit.water.millibuckets()+" mB and "+unit.power.getAmount()+" JE left");
    }
    void refill(ServerLevel orbit){
        var gas=Atmosphere.of(orbit);
        var vent=VENT;
        var unit=(LifeSupport.Unit)orbit.getBlockEntity(vent);
        var pack=p.getItemBySlot(EquipmentSlot.CHEST);
        int before=unit.air;
        check(tap(vent,CYLINDER) && p.getMainHandItem().is(AIR),"Refill at the station in orbit");
        int after=Atmosphere.survey(orbit,unit.outlet()).cells().stream().mapToInt(gas::amount).sum();
        check(before-after==Suit.CAPACITY*Atmosphere.BREATH && gas.safe(p),"Pay for one cylinder and keep the room safe");
        Suit.breathe(p);
        check(Suit.air(pack)==Suit.CAPACITY,"Breathable air preserves suit charge");
        System.out.println("[refill] Paid "+(before-after)+" air from "+unit.volume+" cells, "
                +after+" air left, full cylinder and "+Suit.air(pack)+" s in the suit");
    }
    private static void clearCabin(ServerLevel orbit){
        var gas=Atmosphere.of(orbit);
        orbit.removeBlock(VENT.west(),false);
        orbit.removeBlock(CABIN.offset(2,4,2),false);
        if(orbit.getBlockEntity(VENT) instanceof LifeSupport.Unit unit){
            gas.queue(unit);gas.step(orbit);
        }
        for(var q:BlockPos.betweenClosed(CABIN,CABIN.offset(5,4,4)))orbit.removeBlock(q,false);
    }
    @GameTest(maxTicks=180) public void workshopToLaunch(GameTestHelper h){
        new MarsWorkshopGameTests().runWorkshopToLaunch(h);
    }
    private void runWorkshopToLaunch(GameTestHelper h){
        // The arc controller checks its casing once every twenty world ticks.
        if(h.getLevel().getGameTime()%20!=0){h.runAfterDelay(1,()->runWorkshopToLaunch(h));return;}
        var w=h.getLevel();
        p=TestPlayers.survivor(h);
        var pad=h.absolutePos(BlockPos.ZERO).atY(220);
        var bench=pad.south(4);
        tool=bench.east(4);
        var center=tool.south();
        Lander ship=null;
        try{
            p.snapTo(Vec3.atBottomCenterOf(pad.south(3)),180,0);
            w.setBlockAndUpdate(bench,Blocks.CRAFTING_TABLE.defaultBlockState());
            w.setBlockAndUpdate(pad.below(),Blocks.STONE.defaultBlockState());
            setup(p,tool);
            mill(bench);
            top(p,bench);
            craft(p);
            dress(p);
            ship=launchPad(p,pad);
            System.out.println("[workshop] Both lists paid for one equipped pilot and four legs");
        }finally{
            p.closeContainer();
            p.stopRiding();
            if(ship!=null)ship.discard();
            for(var q:BlockPos.betweenClosed(center.offset(-1,-1,-1),center.offset(1,1,1)))w.removeBlock(q,false);
            for(var q:List.of(bench,pad,pad.below()))w.removeBlock(q,false);
        }
        h.succeed();
    }
}
