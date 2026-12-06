package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.NutcrackerGolems;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class NutcrackerGameTests {
    @GameTest
    public void reversibleUniformKeepsTheVillageDefender(GameTestHelper h) {
        var level=h.getLevel();
        var p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var hand=InteractionHand.MAIN_HAND;
        var item=BuiltInRegistries.ITEM.getValue(Jugcraft.id("gatehouse_nutcracker"));
        var stack=new ItemStack(item,2);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal("Grand parade"));
        p.setItemInHand(hand,stack);
        var g=h.spawn(EntityTypes.IRON_GOLEM,BlockPos.ZERO.above());
        g.setPlayerCreated(true);
        g.setCustomName(Component.literal("Pip"));
        g.setHealth(43);
        g.setDropChance(EquipmentSlot.HEAD,.31F);
        g.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.CARVED_PUMPKIN));
        h.assertTrue(NutcrackerGolems.interact(p,hand,g)==InteractionResult.PASS,"Do not replace occupied equipment");
        g.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
        h.assertTrue(UseEntityCallback.EVENT.invoker().interact(p,level,hand,g,null).consumesAction(),"Fits a uniform");
        h.assertTrue(NutcrackerGolems.dressed(g) && g.getItemBySlot(EquipmentSlot.HEAD).getCount()==1,"One uniform equipped");
        h.assertTrue(stack.getCount()==1,"Consumes one decoration in Survival");
        h.assertTrue(NutcrackerGolems.interact(p,hand,g)==InteractionResult.PASS,"Cannot equip twice");
        var save=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,level.registryAccess());
        g.saveWithoutId(save);
        var copy=EntityTypes.IRON_GOLEM.create(level,EntitySpawnReason.LOAD);
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),save.buildResult()));
        h.assertTrue(NutcrackerGolems.dressed(copy) && copy.isPlayerCreated() && copy.getHealth()==43
                && copy.getName().getString().equals("Pip"),"Save preserves equipment, allegiance, health and name");
        h.assertTrue(copy.getDropChances().byEquipment(EquipmentSlot.HEAD)>1,"Uniform drops on death");
        p.setItemInHand(hand,new ItemStack(Items.IRON_INGOT));
        h.assertTrue(NutcrackerGolems.interact(p,hand,g)==InteractionResult.PASS,"Iron still reaches vanilla");
        g.interact(p,hand,Vec3.ZERO);
        h.assertTrue(g.getHealth()>43,"An ingot still repairs the dressed golem");
        var zombie=h.spawn(EntityTypes.ZOMBIE,new BlockPos(1,1,0));
        h.assertTrue(g.canAttack(zombie),"Still defends the village");
        g.doHurtTarget(level,zombie);
        h.assertTrue(g.getAttackAnimationTick()>0 && zombie.getHealth()<20,"Vanilla swing still works");
        p.setItemInHand(hand,new ItemStack(Items.SHEARS));
        h.assertTrue(NutcrackerGolems.interact(p,hand,copy)==InteractionResult.PASS,"Requires intentional crouch");
        p.setShiftKeyDown(true);
        h.assertTrue(NutcrackerGolems.interact(p,hand,copy).consumesAction() && !NutcrackerGolems.dressed(copy),"Undress after reload");
        h.assertTrue(copy.getDropChances().byEquipment(EquipmentSlot.HEAD)==.31F,"Original slot chance restored");
        h.assertTrue(p.getInventory().countItem(item)==1 && p.getInventory().contains(stack),"Original named decoration returned once");
        h.assertTrue(NutcrackerGolems.interact(p,hand,copy)==InteractionResult.PASS,"No second refund");
        h.succeed();
    }
}
