package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.TabletopDrinkClientGameTests.photograph;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class NutcrackerClientGameTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world=context.worldBuilder().adjustSettings(settings->{
            for (var p:settings.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) settings.setWorldType(p);
            settings.setGenerateStructures(false);
        }).create()) {
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 0 73 6 180 0");
            server.runCommand("weather clear");
            server.runCommand("time set noon");
            world.getConnection().waitForChunksRender();
            context.getInput().pressKey(InputConstants.KEY_F1);
            server.runCommand("fill -15 71 -14 15 71 14 minecraft:snow_block");
            server.runCommand("fill -12 72 -5 12 78 -5 minecraft:spruce_planks");
            for (int x:new int[]{-6,-2,2,6}) {
                server.runCommand("fill %d 72 -4 %d 78 -4 minecraft:stripped_dark_oak_log".formatted(x,x));
                server.runCommand("setblock %d 76 -3 minecraft:spruce_log[axis=z]".formatted(x));
                server.runCommand("setblock %d 75 -3 minecraft:lantern[hanging=true]".formatted(x));
            }
            server.runCommand("fill -12 72 -4 12 72 -4 minecraft:stone_bricks");
            server.runCommand("fill -12 77 -4 12 77 -4 minecraft:spruce_leaves[persistent=true]");
            server.runCommand("fill -12 78 -4 12 78 -4 minecraft:snow_block");
            for (int x:new int[]{-4,0,4}) {
                server.runCommand("fill %d 73 -5 %d 75 -5 minecraft:ochre_froglight".formatted(x-1,x+1));
                server.runCommand("fill %d 73 -4 %d 75 -4 minecraft:brown_stained_glass_pane".formatted(x-1,x+1));
                server.runCommand("fill %d 73 -4 %d 75 -4 minecraft:spruce_fence".formatted(x,x));
                server.runCommand("setblock %d 77 -3 minecraft:red_wool".formatted(x));
            }
            var soldier=server.computeOnServer(s->{
                var level=s.overworld();
                var g=EntityTypes.IRON_GOLEM.create(level,EntitySpawnReason.COMMAND);
                var neighbour=EntityTypes.IRON_GOLEM.create(level,EntitySpawnReason.COMMAND);
                g.snapTo(.5,72,.5,0,0);
                neighbour.snapTo(4,72,.5,0,0);
                g.setNoAi(true);
                neighbour.setNoAi(true);
                g.setItemSlot(EquipmentSlot.HEAD,new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("gatehouse_nutcracker"))));
                level.addFreshEntity(g);
                level.addFreshEntity(neighbour);
                return g;
            });
            context.waitTicks(30);
            photograph(context,world,-1.6,72.45,4.15,.5,73.91,.5,"nutcracker_parade");
            photograph(context,world,2.25,72.4,6.4,2.25,73.87,.5,"nutcracker_pair");
            photograph(context,world,2.1,72.7,-3.2,.5,73.88,.5,"nutcracker_back");
            server.runOnServer(s->soldier.offerFlower(true));
            photograph(context,world,-2,72.8,4.5,.5,73.88,.5,"nutcracker_flower");
            server.runOnServer(s->{soldier.offerFlower(false);soldier.setHealth(15);});
            photograph(context,world,.5,72.4,4.3,.5,73.89,.5,"nutcracker_worn");
            server.runOnServer(s->{soldier.setHealth(soldier.getMaxHealth());s.overworld().broadcastEntityEvent(soldier,(byte)4);});
            context.waitTicks(4);
            server.runCommand("tick freeze");
            photograph(context,world,-3.1,72.6,4.3,.5,74,.5,"nutcracker_salute");
            server.runCommand("tick unfreeze");
            server.runOnServer(s->{
                var level=s.overworld();
                var target=EntityTypes.ZOMBIE.create(level,EntitySpawnReason.COMMAND);
                target.setNoAi(true);
                target.setItemSlot(EquipmentSlot.HEAD,new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
                target.snapTo(.5,72,10.5,180,0);
                level.addFreshEntity(target);
                soldier.setNoAi(false);
                soldier.setTarget(target);
            });
            for (int t=0;t<80 && server.computeOnServer(s->soldier.getZ())<1.8;t++) context.waitTicks(1);
            server.runCommand("tick freeze");
            var walking=server.computeOnServer(s->soldier.position());
            if (walking.z<=.7) throw new AssertionError("Dressed golem failed to walk at "+walking+" toward "+server.computeOnServer(s->soldier.getTarget()));
            photograph(context,world,-2,72.6,walking.z+4,.5,73.88,walking.z,"nutcracker_march");
            server.runCommand("tick unfreeze");
            server.runOnServer(s->{
                soldier.getNavigation().stop();
                soldier.setNoAi(true);
                soldier.snapTo(.5,72,.5,0,0);
                soldier.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
            });
            photograph(context,world,.5,72.4,4.3,.5,73.89,.5,"nutcracker_removed");
        }
    }
}
