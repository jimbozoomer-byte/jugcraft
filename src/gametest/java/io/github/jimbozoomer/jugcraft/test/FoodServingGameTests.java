package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialCrops;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.Shapes;

public final class FoodServingGameTests {
    @GameTest(maxTicks=40)
    public void everyEdibleHasPlacementAndRoundTrips(GameTestHelper h) {
        var player=h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var floor=h.absolutePos(new BlockPos(3,1,3)); var at=floor.above();
        h.getLevel().setBlock(floor,Blocks.STONE.defaultBlockState(),Block.UPDATE_ALL);
        player.setPos(floor.getX()+.5,floor.getY()+1,floor.getZ()+3);
        var hit=new BlockHitResult(Vec3.atCenterOf(floor).add(0,.5,0),Direction.UP,floor,false);
        for(var item:BuiltInRegistries.ITEM) {
            var id=BuiltInRegistries.ITEM.getKey(item);
            if(!java.util.Set.of("minecraft","jugcraft").contains(id.getNamespace()) || item.getDefaultInstance().get(DataComponents.FOOD)==null)continue;
            boolean old=MenuDishes.PLACED.stream().anyMatch(d->id.toString().equals("jugcraft:"+d.id()));
            // Dishes such as the Moon dairies' wedges and the Sugartea cupcake are their own placeable blocks.
            boolean nativeBlock=item instanceof BlockItem bi && bi.getBlock()!=Blocks.AIR && bi.getBlock().asItem()==item;
            boolean seasonal=ThanksgivingDishes.DISHES.stream().anyMatch(d->id.toString().equals("jugcraft:"+d.id()));
            h.assertTrue(old||seasonal||nativeBlock||item==Items.PUMPKIN_PIE||FoodServings.entries().containsKey(item),"No serving for "+id);
        }
        for(var entry:FoodServings.entries().entrySet()) {
            var stack=new ItemStack(entry.getKey(),2);stack.set(DataComponents.CUSTOM_NAME,Component.literal("Dinner test"));
            var expected=stack.copyWithCount(1);
            player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            player.setShiftKeyDown(false);
            h.assertTrue(FoodServings.place(player,h.getLevel(),InteractionHand.MAIN_HAND,hit)==InteractionResult.PASS,"Normal use unchanged");
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player,h.getLevel(),stack,InteractionHand.MAIN_HAND,hit);
            h.assertTrue(h.getLevel().getBlockState(at).is(entry.getValue()),"Placed "+BuiltInRegistries.ITEM.getKey(entry.getKey()));
            h.assertTrue(stack.getCount()==1,"Exactly one consumed");
            var be=(ShowcaseBlockEntity)h.getLevel().getBlockEntity(at);
            h.assertTrue(ItemStack.isSameItemSameComponents(be.get(0),expected),"Components kept in block");
            player.setShiftKeyDown(false);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            player.gameMode.useItemOn(player,h.getLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
            h.assertTrue(h.getLevel().getBlockState(at).isAir(),"Pickup removes serving");
            h.assertTrue(ItemStack.isSameItemSameComponents(player.getMainHandItem(),expected)&&player.getMainHandItem().getCount()==1,"Exact named item returned");
        }
        h.succeed();
    }
    @GameTest(maxTicks=40)
    public void tabletopDrinksKeepTheirContents(GameTestHelper h) {
        var level = h.getLevel();
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var floor = h.absolutePos(new BlockPos(3, 1, 3));
        var pos = floor.above();
        level.setBlock(floor, Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
        player.setPos(floor.getX() + .5, pos.getY(), floor.getZ() + 3);
        var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, .5, 0), Direction.UP, floor, false);
        var emptyMug = IndustrialCrops.ITEMS.get("jimta_empty_mug");
        for (String name : List.of("coffee", "dark_coffee", "iced_coffee", "beer", "empty")) {
            var item = IndustrialCrops.ITEMS.get("jimta_" + name + "_mug");
            var serving = FoodServings.entries().get(item);
            h.assertTrue(serving != null, name + " has a tabletop model despite lacking a food component");
            var stack = new ItemStack(item);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Counter order"));
            var expected = stack.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
            h.assertTrue(stack.isEmpty() && level.getBlockState(pos).is(serving), name + " places one mug");
            player.setShiftKeyDown(false);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            var recovered = player.getMainHandItem();
            h.assertTrue(level.getBlockState(pos).isAir() && ItemStack.isSameItemSameComponents(expected, recovered),
                    name + " is returned full with its name intact");
            if (item != emptyMug) {
                var effect = name.equals("beer") ? MobEffects.REGENERATION : MobEffects.SPEED;
                player.removeEffect(effect);
                var remainder = recovered.finishUsingItem(level, player);
                var dose = player.getEffect(effect);
                h.assertTrue(remainder.is(emptyMug) && remainder.getCount() == 1 && dose != null
                        && dose.getAmplifier() == (name.equals("dark_coffee") ? 1 : 0), name + " gives its original effect and one empty mug");
            }
        }
        var cocoa = JugcraftAgriculture.block("hot_cocoa").defaultBlockState();
        for (var facing : Direction.Plane.HORIZONTAL) {
            var bounds = cocoa.setValue(PlacedDishBlock.FACING, facing).getShape(level, pos).bounds();
            boolean across = facing.getAxis() == Direction.Axis.Z;
            h.assertTrue(bounds.minX == (across ? 4 : 5) / 16.0 && bounds.maxZ == (across ? 11 : 12) / 16.0
                    && bounds.maxY == 6.5 / 16.0, "The Hot Cocoa selection box fits its rotated mug: " + facing);
        }
        h.succeed();
    }

    @GameTest(maxTicks=40)
    public void cafeDrinksServeAndReturnFromTheCounter(GameTestHelper h) {
        var level = h.getLevel();
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var floor = h.absolutePos(new BlockPos(3, 1, 3));
        var pos = floor.above();
        level.setBlock(floor, Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
        player.setPos(floor.getX() + .5, pos.getY(), floor.getZ() + 3);
        var counterHit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, .5, 0), Direction.UP, floor, false);
        var drinkHit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        for (String name : List.of("mulled_cider", "pumpkin_spice_latte", "mint_tea", "pocket_egg_nog",
                "creamy_corn_drink", "melon_juice", "milk_bottle", "orange_juice", "lemonade", "cavern_hot_chocolate_bottle")) {
            var id = net.minecraft.resources.Identifier.fromNamespaceAndPath("jugcraft", name);
            var item = BuiltInRegistries.ITEM.getValue(id);
            boolean stored = switch (name) {
                case "pumpkin_spice_latte", "mint_tea", "pocket_egg_nog", "cavern_hot_chocolate_bottle" -> true;
                default -> false;
            };
            var blockId = stored ? id.withPath("food_serving/jugcraft/" + name) : id;
            var block = BuiltInRegistries.BLOCK.getValue(blockId);
            h.assertTrue(item != Items.AIR && block != Blocks.AIR, "Registered item and serving: " + id);

            var order = new ItemStack(item);
            if (stored) order.set(DataComponents.CUSTOM_NAME, Component.literal("Counter order"));
            player.setItemInHand(InteractionHand.MAIN_HAND, order.copy());
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, counterHit);
            var placed = level.getBlockState(pos);
            h.assertTrue(placed.is(block) && player.getMainHandItem().isEmpty(), id + " places one serving");
            h.assertTrue(placed.getValue(PlacedDishBlock.FACING) == player.getDirection().getOpposite(),
                    id + " faces the player who placed it");
            if (!stored) {
                var south = switch (name) {
                    case "mulled_cider" -> Block.box(4, 0, 5, 12, 7.5, 11);
                    case "creamy_corn_drink", "melon_juice" -> Block.box(4, 0, 5, 12, 8.5, 11);
                    case "milk_bottle" -> Block.box(5, 0, 5, 11, 9.5, 11);
                    case "orange_juice", "lemonade" -> Block.box(5, 0, 5, 11.5, 9, 11);
                    default -> throw new AssertionError(name);
                };
                // Rotate the expected outline with each drink, including the off-center citrus slices.
                var outlines = Shapes.rotateHorizontal(south);
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    var bounds = placed.setValue(PlacedDishBlock.FACING, facing).getShape(level, pos).bounds();
                    h.assertTrue(bounds.equals(outlines.get(facing.getOpposite()).bounds()),
                            id + " has the expected serving outline when facing " + facing);
                }
            }
            player.setShiftKeyDown(false);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, drinkHit);
            var recovered = player.getMainHandItem();
            h.assertTrue(level.getBlockState(pos).isAir() && recovered.getCount() == 1
                    && ItemStack.isSameItemSameComponents(order, recovered), id + " returns the original serving");
            if (name.equals("pocket_egg_nog") || name.equals("cavern_hot_chocolate_bottle")) {
                int nutrition = name.equals("pocket_egg_nog") ? 6 : 3;
                h.assertTrue(recovered.get(DataComponents.FOOD).nutrition() == nutrition, id + " keeps its native food value");
            } else if (name.equals("milk_bottle")) {
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
                var remainder = recovered.finishUsingItem(level, player);
                h.assertTrue(!player.hasEffect(MobEffects.POISON) && remainder.is(Items.GLASS_BOTTLE)
                        && remainder.getCount() == 1, "Milk clears effects and returns its glass bottle");
            } else {
                record Dose(Holder<MobEffect> effect, int seconds) {}
                var expected = switch (name) {
                    case "mulled_cider" -> new Dose(MobEffects.REGENERATION, 15);
                    case "creamy_corn_drink" -> new Dose(MobEffects.ABSORPTION, 30);
                    case "melon_juice" -> new Dose(MobEffects.SPEED, 45);
                    case "orange_juice" -> new Dose(MobEffects.HEALTH_BOOST, 60);
                    case "mint_tea", "pumpkin_spice_latte", "lemonade" -> new Dose(MobEffects.SPEED, 30);
                    default -> throw new AssertionError(name);
                };
                player.removeEffect(expected.effect());
                var remainder = recovered.finishUsingItem(level, player);
                var dose = player.getEffect(expected.effect());
                h.assertTrue(remainder.is(Items.GLASS_BOTTLE) && remainder.getCount() == 1 && dose != null
                        && dose.getDuration() == expected.seconds() * 20, id + " keeps its native bottle and drink effect");
            }
        }
        h.succeed();
    }

    @GameTest(maxTicks=30)
    public void breakAndSupportLossDropOnce(GameTestHelper h) {
        var level=h.getLevel();var floor=h.absolutePos(new BlockPos(3,1,3));var at=floor.above();
        var block=FoodServings.entries().get(Items.SUSPICIOUS_STEW);
        var stack=new ItemStack(Items.SUSPICIOUS_STEW);stack.set(DataComponents.CUSTOM_NAME,Component.literal("Saved stew"));
        for(boolean support:List.of(false,true)) {
            level.setBlock(floor,Blocks.STONE.defaultBlockState(),Block.UPDATE_ALL);
            level.setBlock(at,block.defaultBlockState(),Block.UPDATE_ALL);
            ((ShowcaseBlockEntity)level.getBlockEntity(at)).put(0,stack);
            level.destroyBlock(support?floor:at,true);
            var drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(2),e->e.getItem().is(Items.SUSPICIOUS_STEW));
            h.assertTrue(drops.stream().mapToInt(e->e.getItem().getCount()).sum()==1,"One drop after "+(support?"support loss":"break"));
            h.assertTrue(ItemStack.isSameItemSameComponents(drops.getFirst().getItem(),stack),"Drop retains components");
            drops.forEach(e->e.discard());
        }
        h.succeed();
    }
    @GameTest(maxTicks=30)
    public void creativeUnsupportedAndSavedComponents(GameTestHelper h) {
        var level=h.getLevel();var floor=h.absolutePos(new BlockPos(3,1,3));var at=floor.above();
        var player=h.makeMockServerPlayerInLevel();player.setGameMode(GameType.CREATIVE);
        player.setPos(floor.getX()+.5,floor.getY()+1,floor.getZ()+3);player.setShiftKeyDown(true);
        var stack=new ItemStack(Items.BREAD,4);stack.set(DataComponents.CUSTOM_NAME,Component.literal("Saved bread"));
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(Vec3.atCenterOf(floor).add(0,.5,0),Direction.UP,floor,false);
        level.setBlock(floor,Blocks.STONE.defaultBlockState(),Block.UPDATE_ALL);
        FoodServings.place(player,level,InteractionHand.MAIN_HAND,hit);
        h.assertTrue(stack.getCount()==4,"Creative placement preserves stack");
        var be=(ShowcaseBlockEntity)level.getBlockEntity(at);
        var saved=be.saveWithFullMetadata(level.registryAccess());
        var restored=new ShowcaseBlockEntity(FoodServings.ENTITY,at,level.getBlockState(at));
        restored.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,level.registryAccess(),saved));
        h.assertTrue(ItemStack.isSameItemSameComponents(restored.get(0),stack)&&restored.get(0).getCount()==1,"Saved serving retains one full item");
        level.removeBlock(at,false);level.removeBlock(floor,false);
        h.assertTrue(FoodServings.place(player,level,InteractionHand.MAIN_HAND,hit)==InteractionResult.FAIL&&stack.getCount()==4,"Unsupported placement loses nothing");
        h.succeed();
    }

}
