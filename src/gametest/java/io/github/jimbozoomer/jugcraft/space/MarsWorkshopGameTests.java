package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
    private MachineBlockEntity generator;
    private final Set<Block> built=new HashSet<>();
    private long runningTicks;
    private void supply(Item item,int n){
        check(p.getInventory().add(new ItemStack(item,n)),"Room for "+item);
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
        for(int i=0;i<6;i++)bench(Items.FURNACE,1,"CCC"+"C C"+"CCC",'C',Items.COBBLESTONE);
        for(int i=0;i<12;i++)bench(part("bronze_blend"),4,"CCCT",'C',copper,'T',tin);
        p.closeContainer();
        // Borrow one of the six furnaces before it goes into a machine.
        take(Items.FURNACE,1);
        w.setBlockAndUpdate(tool,Blocks.FURNACE.defaultBlockState());
        var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)w.getBlockEntity(tool);
        furnace.setItem(0,take(part("bronze_blend"),48));furnace.setItem(1,take(Items.COAL,6));
        for(int i=0;i<9700 && furnace.getItem(2).getCount()<48;i++)
            net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.serverTick(w,tool,w.getBlockState(tool),furnace);
        check(furnace.getItem(2).is(bronze) && furnace.getItem(2).getCount()==48,"Smelt the bronze blend");
        check(p.getInventory().add(furnace.removeItem(2,48)),"Collect bronze");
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
        for(int i=0;i<7;i++)bench(casing,1,"BZB"+"Z Z"+"BZB",'B',bronze,'Z',zinc);
        for(int i=0;i<3;i++)bench(cable,4,"CTC",'C',copper,'T',tin);
        for(int i=0;i<4;i++)bench(part("arc_furnace_casing"),8,"KNK"+"N N"+"KNK",'N',nickel,'K',bricks);
        bench(part("arc_furnace_controller"),1,"NCNRMRNFN",'N',nickel,'C',cable,'R',red,'M',casing,'F',Items.BLAST_FURNACE);
        bench(part("coal_generator"),1,"BCBBFBBMB",'B',bronze,'C',cable,'F',Items.FURNACE,'M',casing);
        bench(part("coke_oven"),1,"KIKKFKKIK",'K',bricks,'I',iron,'F',Items.FURNACE);
        bench(part("metal_press"),1,"BPBCMCBAB",'B',bronze,'P',Items.PISTON,'C',cable,'M',casing,'A',Items.ANVIL);
        bench(part("alloy_smelter"),1,"BCBFMFBRB",'B',bronze,'C',cable,'F',Items.FURNACE,'M',casing,'R',red);
        p.closeContainer();
        take(part("arc_furnace_casing"),26);
        var gen=tool.north();
        take(part("coal_generator"),1);
        install(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("coal_generator")),gen,Direction.EAST);
        generator=(MachineBlockEntity)w.getBlockEntity(gen);
        generator.setItem(0,take(Items.COAL,fuel));
        process("metal_press","iron_plate",2,take(iron,2));
        process("metal_press","bronze_plate",4,take(bronze,4));
        process("metal_press","tin_plate",4,take(tin,4));
        process("alloy_smelter","brass_ingot",4,take(copper,3),take(zinc,1));
        top(p,table);
        bench(part("bronze_gear"),1," P "+"P P"+" P ",'P',part("bronze_plate"));
        bench(part("steel_foundry"),1,"KHKPFPKKK",'K',bricks,'H',Items.HOPPER,'P',part("iron_plate"),'F',Items.BLAST_FURNACE);
        bench(part("wire_drawer"),1,"ZSZCMCZRZ",'Z',part("brass_ingot"),'S',Items.SHEARS,'C',cable,'M',casing,'R',red);
        bench(part("circuit_assembler"),1,"PGPCMCPRP",'P',part("tin_plate"),'G',part("bronze_gear"),'C',cable,'M',casing,'R',red);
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
        h.assertTrue(amounts.equals(expected) && amounts.get(Items.CLAY_BALL)==108 && amounts.get(Items.IRON_INGOT)==84
                && amounts.get(Items.COAL)==50,"The field trip pays for both lists");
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
        var iron=new FlightManual.Supply(Items.IRON_INGOT,84);
        h.assertTrue(FlightManual.carried(iron,inv,true)==5 && FlightManual.carried(iron,inv,false)==2,
                "Raw metal counts in the field and finished ingots count in the workshop");
        h.assertTrue(FlightManual.carried(new FlightManual.Supply(Items.OAK_PLANKS,11),inv,true)==7,
                "Mixed local planks can make the chest and piston");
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
        // The generator extends west. Leave the full five-wide pad clear.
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
            if(generator!=null){
                runningTicks++;
                generator.serverTick(w,tool.north(),w.getBlockState(tool.north()));
            }else if(energy!=null && energy.supportsInsertion()){
                try(var tx=Transaction.openOuter()){
                    supplied+=energy.insert(128,tx);
                    tx.commit();
                }
            }
            be.serverTick(w,at,w.getBlockState(at));
        }
        if(generator==null)power+=supplied-(energy==null ? 0 : energy.getAmount());
        var result=be.getItem(out);
        check(result.is(part(output)) && result.getCount()==count,
                machine+" should yield "+count+" "+output+", got "+result+" with "+be.getItem(0)+" remaining");
        for(int i=0;i<out;i++)check(be.getItem(i).isEmpty(),machine+" retained "+be.getItem(i));
        check(p.getInventory().add(be.removeItem(out,count)),"Room for "+output);
        if(!output.equals("aluminum_ingot"))w.removeBlock(at,false);
        if(generator!=null && output.equals("silicon"))shell(Blocks.AIR);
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
        process("arc_furnace_controller","silicon",6,take(Items.QUARTZ,3));
        process("coke_oven","coke",10,take(Items.COAL,10));
        process("steel_foundry","steel_ingot",10,take(Items.IRON_INGOT,10),take(part("coke"),10));
        process("metal_press","aluminum_plate",22,take(part("aluminum_ingot"),22));
        process("metal_press","steel_plate",10,take(part("steel_ingot"),10));
        process("metal_press","iron_plate",8,take(Items.IRON_INGOT,8));
        process("wire_drawer","copper_wire",6,take(Items.COPPER_INGOT,2));
        process("alloy_smelter","invar_ingot",3,take(Items.IRON_INGOT,2),take(part("nickel_ingot"),1));
        process("jimta_extractor","rubber",9,take(part("rubber_log"),9));
        top(p,bench);
        make(p,Items.COAL_BLOCK,1,"CCCCCCCCC",Map.of('C',Items.COAL));
        make(p,Items.COAL_BLOCK,1,"CCCCCCCCC",Map.of('C',Items.COAL));
        make(p,part("iron_shaft"),4,"I  I",Map.of('I',Items.IRON_INGOT));
        make(p,part("copper_cable"),4,"CTC",Map.of('C',Items.COPPER_INGOT,'T',part("tin_ingot")));
        for(int i=0;i<5;i++)make(p,part("basic_circuit"),1,"SCT",
                Map.of('S',part("silicon"),'C',Items.COPPER_INGOT,'T',part("tin_ingot")));
        for(int i=0;i<2;i++)make(p,part("electric_motor"),1,"PWPWSWPCP",
                Map.of('P',part("iron_plate"),'W',part("copper_wire"),'S',part("iron_shaft"),'C',part("copper_cable")));
        p.closeContainer();
        process("circuit_assembler","advanced_circuit",1,take(part("basic_circuit"),2),
                take(part("silver_ingot"),1),take(part("invar_ingot"),1));
        for(var s:FlightManual.supplies())check(p.getInventory().countItem(s.item())==s.needed(),"Bench count "+s);
        if(generator==null)System.out.println("[workshop] Matched all bench counts. Net machine draw "+power+" JE");
        else check(built.size()==8,"Arc furnace, extractor and assembler built");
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
