package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasRailway;
import java.util.Locale;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ChristmasRailwayClientGameTests implements FabricClientGameTest {
    private static final BlockPos DISPLAY=new BlockPos(1601,81,1600), COTTAGE=DISPLAY.offset(-1,1,3);

    @Override public void runTest(ClientGameTestContext c) {
        boolean hidden=c.computeOnClient(mc->mc.gui.hud.isHidden());
        try (var world=c.worldBuilder().adjustSettings(s->{
            s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            s.setWorldType(new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            var server=world.getServer();
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("tp @p 1600 81 1596");
            c.waitFor(mc->mc.level!=null && mc.player!=null && mc.player.distanceToSqr(1600,81,1596)<16
                    && mc.level.hasChunkAt(DISPLAY) && mc.level.hasChunkAt(COTTAGE),600);
            server.runOnServer(s->{
                var level=s.overworld();var p=s.getPlayerList().getPlayers().getFirst();
                for(int x=-7;x<=7;x++)for(int z=-7;z<=6;z++){
                    var pos=DISPLAY.offset(x,-1,z);
                    level.setBlockAndUpdate(pos,Blocks.SPRUCE_PLANKS.defaultBlockState());
                    if(z==5)for(int y=1;y<=7;y++)level.setBlockAndUpdate(pos.above(y),
                            (x%4==0?Blocks.STRIPPED_DARK_OAK_LOG:Blocks.SPRUCE_PLANKS).defaultBlockState());
                }
                for(int x=-3;x<=3;x++)level.setBlockAndUpdate(COTTAGE.below().offset(x,0,0),Blocks.SPRUCE_PLANKS.defaultBlockState());
                level.setBlockAndUpdate(COTTAGE.below().offset(-2,1,0),Blocks.LANTERN.defaultBlockState());
                level.setBlockAndUpdate(COTTAGE.below().offset(2,1,0),Blocks.LANTERN.defaultBlockState());
                var train=(ChristmasRailway)BuiltInRegistries.BLOCK.getValue(Jugcraft.id(ChristmasRailway.TRAIN));
                var house=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(ChristmasRailway.HOUSE));
                p.setYRot(0);
                ChristmasRailwayGameTests.place(p,house,COTTAGE);
                ChristmasRailwayGameTests.place(p,train,DISPLAY);
                if(!(level.getBlockEntity(DISPLAY) instanceof ChristmasRailway.Clockwork clock) || !level.getBlockState(COTTAGE).is(house))
                    throw new AssertionError("Both decorations must be placed from their ordinary inventory items");
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.gameMode.useItemOn(p,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,new BlockHitResult(
                        Vec3.atCenterOf(DISPLAY),Direction.UP,DISPLAY,false));
                if(clock.phase(level.getGameTime(),0)!=clock.phase(level.getGameTime()+40,0))throw new AssertionError("Parked train should hold its reference arrangement");
                p.getInventory().setItem(1,new ItemStack(train));p.getInventory().setItem(2,new ItemStack(house));
            });
            server.runCommand("gamemode survival @p");
            c.waitFor(mc->mc.level!=null && mc.level.getBlockEntity(DISPLAY) instanceof ChristmasRailway.Clockwork clock
                    && mc.getBlockEntityRenderDispatcher().getRenderer(clock)!=null
                    && mc.level.getBlockState(COTTAGE).is(BuiltInRegistries.BLOCK.getValue(Jugcraft.id(ChristmasRailway.HOUSE))),400);
            c.waitTicks(12);
            c.getInput().pressKey(InputConstants.KEY_E);
            c.waitForScreen(InventoryScreen.class);
            WinterPreview.capture(c,"christmas_toy_railway_inventory");
            c.getInput().pressKey(InputConstants.KEY_ESCAPE);c.waitForScreen(null);
            server.runCommand("gamemode spectator @p");
            c.runOnClient(mc->{if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
            Path parked=shoot(c,world,"display",1599.88,83.03,1598.25,1600.45,81.65,1601.20);
            shoot(c,world,"engine",1597.98,82.07,1601.70,1600.18,81.41,1601.48);
            shoot(c,world,"candy_house",1599.84,82.99,1601.14,1600.51,82.44,1603.48);
            server.runOnServer(s->{
                var level=s.overworld();var p=s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                var hit=new BlockHitResult(Vec3.atCenterOf(DISPLAY),Direction.UP,DISPLAY,false);
                p.gameMode.useItemOn(p,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                var clock=(ChristmasRailway.Clockwork)level.getBlockEntity(DISPLAY);
                if(clock.phase(level.getGameTime(),0)==clock.phase(level.getGameTime()+40,0))throw new AssertionError("Train should be moving again");
            });
            c.waitTicks(48);
            Path moving=shoot(c,world,"moving",1599.88,83.03,1598.25,1600.45,81.65,1601.20);
            try {
                var a=ImageIO.read(parked.toFile());var b=ImageIO.read(moving.toFile());int different=0;
                for(int y=a.getHeight()/4;y<3*a.getHeight()/4;y+=3)for(int x=a.getWidth()/4;x<3*a.getWidth()/4;x+=3)
                    if(a.getRGB(x,y)!=b.getRGB(x,y)) different++;
                if(different<35)throw new AssertionError("The train should visibly advance around the track");
            } catch(java.io.IOException ex) {throw new AssertionError(ex);}
        } finally {
            c.runOnClient(mc->{if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();});
        }
    }

    private static Path shoot(ClientGameTestContext c,TestSingleplayerContext world,String name,double x,double eye,double z,double tx,double ty,double tz) {
        double dx=tx-x,dy=ty-eye,dz=tz-z;
        float yaw=(float)-Math.toDegrees(Math.atan2(dx,dz));
        float pitch=(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)));
        world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.3f %.3f %.3f %.3f %.3f",x,eye-1.62,z,yaw,pitch));
        c.waitFor(mc->mc.player!=null && mc.player.distanceToSqr(x,eye-1.62,z)<.04,200);
        c.waitTicks(16);return WinterPreview.capture(c,"christmas_toy_railway_"+name);
    }
}
