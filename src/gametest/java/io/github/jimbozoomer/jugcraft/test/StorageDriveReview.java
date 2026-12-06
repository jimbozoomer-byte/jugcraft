package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.TabletopDrinkClientGameTests.photograph;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.jimtafacts.network.*;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** The chassis and the ten removable bay models use separate rendering paths. Inspect their alignment together. */
public final class StorageDriveReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world=context.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamemode creative @p");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("weather clear");
            world.getServer().runOnServer(server -> {
                var level=server.overworld();
                var player=server.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying=true;
                player.onUpdateAbilities();
                var owner=server.getPlayerList().getPlayers().getFirst().getUUID();
                for (var face:Direction.values()) {
                    var origin=new BlockPos(8*face.ordinal(),80,0);
                    for (int i=0;i<3;i++) {
                        var at=origin.relative(face.getAxis().isVertical() ? Direction.EAST : face.getCounterClockWise(),i-1);
                        String kind=i==2 ? "me_chest" : "drive";
                        level.setBlockAndUpdate(at,DigitalStorage.BLOCKS.get(kind).defaultBlockState().setValue(DigitalNodeBlock.FACING,face));
                        var node=(DigitalNode)level.getBlockEntity(at);
                        node.owner(owner);
                        if (i==0) continue;
                        if (i==1) {
                            var power=at.relative(face.getOpposite());
                            level.setBlockAndUpdate(power,DigitalStorage.BLOCKS.get("controller").defaultBlockState());
                            var controller=(DigitalNode)level.getBlockEntity(power);
                            controller.owner(owner);
                            controller.energy.setAmount(10000);
                        }
                        for (int slot=0;slot<(i==2 ? 1 : 10);slot++) {
                            String cell=(slot%2==0 ? "item" : "fluid")+"_storage_cell_"+(1<<((slot/2)*2))+"k";
                            var stack=new ItemStack(DigitalStorage.ITEMS.get(cell));
                            if (slot%4==0) {
                                int capacity=((DigitalStorage.CellItem)stack.getItem()).capacity;
                                stack.set(DigitalStorage.CONTENTS,new CellContents(List.of(
                                        new CellContents.Entry(new ItemStack(Items.DIAMOND),slot==4 ? 1 : capacity))));
                            }
                            node.setItem(slot,stack);
                        }
                        level.sendBlockUpdated(at,level.getBlockState(at),level.getBlockState(at),3);
                    }
                }
            });
            world.getServer().runCommand("tp @p 20 80 2");
            context.waitTicks(60);
            context.getInput().pressKey(InputConstants.KEY_F1);
            for (var face:Direction.values()) {
                double x=8*face.ordinal()+.5;
                photograph(context,world,x+face.getStepX()*2.65,78.88+face.getStepY()*2.65,
                        .5+face.getStepZ()*2.65,x,80.5,.5,"storage_"+face.getSerializedName());
            }
            double x=8*Direction.SOUTH.ordinal()+.5;
            photograph(context,world,x+.74,79.36,1.92,x,80.45,.94,"storage_bays");
            context.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
