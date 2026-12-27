package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class PaintedRoomGameTests {
    private static final List<String> SETS=List.of("nightbloom_","ashcombe_","folio_","den_","orchard_","rosebow_","sugartea_","cider_");
    @GameTest public void householdHeatStatesAreWritableByFurnaceTicks(GameTestHelper h){
        int checked=0;
        for(var b:BuiltInRegistries.BLOCK){
            if(!(b instanceof io.github.jimbozoomer.jugcraft.menagerie.HouseholdBlock appliance)
                    ||!io.github.jimbozoomer.jugcraft.menagerie.HouseholdCooking.KINDS.contains(appliance.kind))continue;
            var s=b.defaultBlockState();
            h.assertTrue(s.hasProperty(BlockStateProperties.LIT),"Furnace cannot change the heat of "+b);
            h.assertTrue(s.cycle(BlockStateProperties.LIT).cycle(BlockStateProperties.LIT)==s,"Heat round trip "+b);
            checked++;
        }
        h.assertTrue(checked>1,"Checked patio and established appliances");
        h.succeed();
    }
    // The Moon also has a Milkglass dairy and an entire pear wood family.
    private static final Set<String> KITCHEN=Set.of("milkglass_upper","milkglass_base","milkglass_drawers",
            "milkglass_fridge","milkglass_range","milkglass_sink","milkglass_kettle","milkglass_toaster",
            "milkglass_press","milkglass_pendant","milkglass_cart","milkglass_dispenser","milkglass_cup","milkglass_water");
    private static List<Block> pieces(){
        return BuiltInRegistries.BLOCK.stream().filter(b->{
            var id=BuiltInRegistries.BLOCK.getKey(b);
            return "jugcraft".equals(id.getNamespace())&&!Set.of("orchard_handcart","orchard_ladder","cider_press","cider_barrel").contains(id.getPath())&&(KITCHEN.contains(id.getPath())||SETS.stream().anyMatch(id.getPath()::startsWith));
        }).toList();
    }
    private static JsonObject recipe(String name){
        try(var in=PaintedRoomGameTests.class.getResourceAsStream("/data/jugcraft/recipe/"+name+".json")){
            return JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(in,name),StandardCharsets.UTF_8)).getAsJsonObject();
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    @GameTest public void realCraftingGridSelectsEachRoomPiece(GameTestHelper h){
        var level=h.getLevel();
        var blocks=pieces();
        h.assertTrue(blocks.stream().filter(b->KITCHEN.contains(BuiltInRegistries.BLOCK.getKey(b).getPath())).count()==KITCHEN.size(),"Every cream kitchen piece is installed");
        var conflicts=new ArrayList<String>();
        for(var b:blocks){
            var name=BuiltInRegistries.BLOCK.getKey(b).getPath();
            if(name.equals("milkglass_water"))continue;
            var recipe=recipe(name);
            var keys=recipe.getAsJsonObject("key");
            var pattern=recipe.getAsJsonArray("pattern");
            var inputs=new ArrayList<ItemStack>();
            for(var row:pattern)for(char k:row.getAsString().toCharArray()){
                if(k==' '){inputs.add(ItemStack.EMPTY);continue;}
                var raw=keys.get(String.valueOf(k)).getAsString();
                var id=net.minecraft.resources.Identifier.parse(raw);
                var item=BuiltInRegistries.ITEM.getValue(id);
                h.assertTrue(item!=null&&item!=Items.AIR,"Missing "+raw+" for "+name);
                inputs.add(item.getDefaultInstance());
            }
            var grid=CraftingInput.of(pattern.get(0).getAsString().length(),pattern.size(),inputs);
            var match=level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,level);
            h.assertTrue(match.isPresent(),"Missing recipe "+name);
            var result=match.orElseThrow().value().assemble(grid);
            if(!result.is(b.asItem()))conflicts.add("Crafting "+name+" gave "+result);
            else h.assertTrue(result.getCount()==recipe.getAsJsonObject("result").get("count").getAsInt(),"Yield "+name);
        }
        h.assertTrue(conflicts.isEmpty(),String.join(", ",conflicts));
        h.succeed();
    }
    @GameTest public void allRoomShapesAndPartMappings(GameTestHelper h){
        var level=h.getLevel();
        var origin=h.absolutePos(BlockPos.ZERO);
        for(var b:pieces()){
            h.assertTrue(b.asItem()!=Items.AIR,"Missing item "+b);
            for(var s:b.getStateDefinition().getPossibleStates()){
                h.assertTrue(!s.getShape(level,origin).isEmpty(),"Cannot target "+s);
                h.assertTrue(s.rotate(Rotation.CLOCKWISE_90).rotate(Rotation.COUNTERCLOCKWISE_90)==s,"Rotation "+s);
                for(var m:Mirror.values())h.assertTrue(s.mirror(m).mirror(m)==s,"Mirror "+s);
                if(!(b instanceof MultiDecorationBlock multi))continue;
                var f=s.getValue(BlockStateProperties.HORIZONTAL_FACING);
                int part=multi.part(s);
                var cell=multi.partPos(origin,f,part);
                h.assertTrue(multi.masterPos(cell,s).equals(origin),"Lost anchor "+s);
                var drops=Block.getDrops(s,level,cell,null);
                int count=drops.stream().filter(i->i.is(b.asItem())).mapToInt(ItemStack::getCount).sum();
                h.assertTrue(count==(part==0?1:0),"Expected a single master drop "+s+" got "+drops);
            }
        }
        h.succeed();
    }
}
