package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasRailway;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ChristmasRailwayGameTests {
    static void place(ServerPlayer player,Block block,BlockPos at) {
        var floor=at.below();
        var stack=new ItemStack(block);
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        stack.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).relative(Direction.UP,.5),Direction.UP,floor,false)));
    }

    @GameTest public void winterDecorationsCraftFromOrdinaryMaterials(GameTestHelper h) {
        var level=h.getLevel();
        var grids=List.of(
                List.of(Items.GOLD_NUGGET,Items.COPPER_INGOT,Items.GOLD_NUGGET,
                        Items.RAIL,Items.MINECART,Items.RAIL,
                        Items.WOOL.red(),Items.WOOL.red(),Items.WOOL.red()),
                List.of(Items.AIR,Items.SNOWBALL,Items.AIR,
                        Items.SUGAR,Items.COOKIE,Items.SUGAR,
                        Items.AIR,Items.SPRUCE_SLAB,Items.AIR));
        var names=List.of(ChristmasRailway.TRAIN,ChristmasRailway.HOUSE);
        for (int i=0;i<grids.size();i++) {
            var input=CraftingInput.of(3,3,grids.get(i).stream().map(ItemStack::new).toList());
            var recipe=level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
            var result=recipe.value().assemble(input);
            h.assertTrue(result.is(BuiltInRegistries.ITEM.getValue(Jugcraft.id(names.get(i)))) && result.getCount()==1,"Workbench crafts one "+names.get(i));
        }
        h.succeed();
    }

    @GameTest public void toyRailwayFitsEachFacingPausesAndDropsOnce(GameTestHelper h) {
        var level=h.getLevel();
        var player=h.makeMockServerPlayerInLevel();
        var train=(ChristmasRailway)BuiltInRegistries.BLOCK.getValue(Jugcraft.id(ChristmasRailway.TRAIN));
        var master=h.absolutePos(new BlockPos(3,2,3));
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(master.getX()+.5,master.getY()+2,master.getZ()+.5);
        for (var facing:Direction.Plane.HORIZONTAL) {
            player.setYRot(facing.getOpposite().toYRot());
            h.assertTrue(player.getDirection().getOpposite()==facing,"Fixture faces the rotating display");
            for(int i=0;i<6;i++)level.setBlockAndUpdate(train.partPos(master,facing,i).below(),Blocks.SPRUCE_PLANKS.defaultBlockState());
            var end=train.partPos(master,facing,5);
            level.setBlockAndUpdate(end,Blocks.STONE.defaultBlockState());
            place(player,train,master);
            h.assertTrue(!player.getMainHandItem().isEmpty() && level.getBlockState(master).isAir(),"Obstruction preserves item and surrounding cells");
            level.removeBlock(end,false);
            place(player,train,master);
            h.assertTrue(player.getMainHandItem().isEmpty(),"Placed using a single inventory item");
            for(int i=0;i<6;i++){
                var pos=train.partPos(master,facing,i);var state=level.getBlockState(pos);
                h.assertTrue(state.is(train) && train.part(state)==i && state.getValue(ChristmasRailway.FACING)==facing
                        && !state.getShape(level,pos).isEmpty(),"Six selectable parts occupy the turned mat");
            }
            var clock=(ChristmasRailway.Clockwork)level.getBlockEntity(master);
            long now=level.getGameTime();
            h.assertTrue(clock!=null && clock.phase(now,0)!=clock.phase(now+40,0) && clock.phase(now,0)==clock.phase(now+320,0),"One circuit every sixteen seconds");
            var hit=new BlockHitResult(Vec3.atCenterOf(end),Direction.UP,end,false);
            player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
            h.assertTrue(clock.phase(now,0)==clock.phase(now+40,0),"The far end pauses the train");
            var copy=new ChristmasRailway.Clockwork(master,level.getBlockState(master));
            copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                    level.registryAccess(),clock.getUpdateTag(level.registryAccess())));
            h.assertTrue(copy.phase(now+600,0)==clock.phase(now,0),"Paused position survives a save and late client update");
            player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
            h.assertTrue(clock.phase(now,0)!=clock.phase(now+40,0),"Using the mat again starts it");
            level.destroyBlock(end,true);
            for(int i=0;i<6;i++)h.assertTrue(level.getBlockState(train.partPos(master,facing,i)).isAir(),"Every mat part came away");
            var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(master).inflate(5),e->e.getItem().is(train.asItem()));
            h.assertTrue(drops.stream().mapToInt(e->e.getItem().getCount()).sum()==1,"Only one display item drops");
            drops.forEach(ItemEntity::discard);
            place(player,train,master);
            level.destroyBlock(end.below(),false);
            h.assertTrue(level.getBlockState(master).isAir() && level.getBlockState(end).isAir(),"Loss of a footing clears the display");
            level.getEntitiesOfClass(ItemEntity.class,new AABB(master).inflate(5),e->e.getItem().is(train.asItem())).forEach(ItemEntity::discard);
        }
        h.succeed();
    }

    @GameTest public void candyCottageSitsOnAShelfAndReturnsItsOwnItem(GameTestHelper h) {
        var level=h.getLevel();var at=h.absolutePos(new BlockPos(2,2,2));
        var p=h.makeMockServerPlayerInLevel();p.setGameMode(GameType.SURVIVAL);
        p.setPos(at.getX()+2,at.getY(),at.getZ());p.setYRot(90);
        var house=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(ChristmasRailway.HOUSE));
        level.setBlockAndUpdate(at.below(),Blocks.SPRUCE_PLANKS.defaultBlockState());
        place(p,house,at);
        var state=level.getBlockState(at);
        h.assertTrue(state.is(house) && state.getValue(FacingDecorationBlock.FACING)==Direction.EAST &&
                state.getShape(level,at).bounds().maxY<1 && p.getMainHandItem().isEmpty(),"Oriented shelf-sized cottage from its own item");
        level.destroyBlock(at,true);
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2),e->e.getItem().is(house.asItem())).size()==1,"Cottage is recoverable");
        h.succeed();
    }
}
