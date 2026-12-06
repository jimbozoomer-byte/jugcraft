package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Place the street and tabletop stock from inventory, then inspect both scenes at player height. */
public final class ChristmasStreetClientGameTests implements FabricClientGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1600,81,1600);

    @Override public void runTest(ClientGameTestContext client) {
        boolean hidden = client.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = client.worldBuilder().adjustSettings(s -> {
            s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            s.setWorldType(new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("tp @p 1600 81 1596 0 0");
            client.waitFor(mc -> mc.level != null && mc.player != null && mc.level.hasChunkAt(ORIGIN)
                    && mc.player.distanceToSqr(1600,81,1596)<2, 600);
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                for (int x=-22;x<=22;x++) for (int z=-12;z<=16;z++) {
                    var ground = ORIGIN.offset(x,-1,z);
                    level.setBlockAndUpdate(ground, (z==0 ? Blocks.POLISHED_ANDESITE : z<0 ? Blocks.STONE_BRICKS : Blocks.SNOW_BLOCK).defaultBlockState());
                }
                for (int x=-18;x<=18;x++) {
                    // A dressed counter and a street of snow-capped timber gables provide scale behind the collection.
                    int bay = Math.floorMod(x+3,7);
                    int front = x < -2 ? 5 : 8;
                    int eaves = x < -2 ? 4 : 5;
                    for(int y=0;y<=eaves;y++) {
                        boolean window = x>=-2 && bay>=2 && bay<=4 && (y==2 || y==3);
                        var wall = bay==0 ? Blocks.STRIPPED_DARK_OAK_LOG
                                : y==0 ? Blocks.STONE_BRICKS : window ? Blocks.GLASS
                                : x < -2 ? Blocks.SPRUCE_PLANKS : y==4 ? Blocks.DARK_OAK_PLANKS : Blocks.CALCITE;
                        level.setBlockAndUpdate(ORIGIN.offset(x,y,front),wall.defaultBlockState());
                        if (window) level.setBlockAndUpdate(ORIGIN.offset(x,y,front+1),Blocks.SHROOMLIGHT.defaultBlockState());
                    }
                    int rise=3-Math.abs(3-bay);
                    for(int y=1;y<=rise;y++) level.setBlockAndUpdate(ORIGIN.offset(x,eaves+y,front),
                            (bay==3 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.SPRUCE_PLANKS).defaultBlockState());
                    for(int z=front-1;z<=front+3;z++) {
                        var roof=ORIGIN.offset(x,eaves+rise+1,z);
                        level.setBlockAndUpdate(roof,Blocks.DEEPSLATE_TILES.defaultBlockState());
                        level.setBlockAndUpdate(roof.above(),Blocks.SNOW.defaultBlockState());
                    }
                }
                // A joinable counter swag runs under the six independent shelf pieces.
                for (int x=-10;x<=-3;x++)
                    level.setBlockAndUpdate(ORIGIN.offset(x,0,4), Blocks.SPRUCE_PLANKS.defaultBlockState());
                player.setYRot(0); player.setXRot(0);
                place(player,"ribboned_parcel_stack",-10,1,4,Direction.UP);
                place(player,"woven_yuletide_runner",-9,1,4,Direction.UP);
                place(player,"ribboned_table_fir",-8,1,4,Direction.UP);
                place(player,"copper_chamberstick",-7,1,4,Direction.UP);
                place(player,"iced_gingerbread_plate",-6,1,4,Direction.UP);
                place(player,"woven_yuletide_runner",-5,1,4,Direction.UP);
                place(player,"red_bow_panel_wreath",-8,3,4,Direction.NORTH);
                for(int x=-9;x<=-5;x++) place(player,"evergreen_light_swag",x,0,3,Direction.NORTH);
                var taper = ORIGIN.offset(-7,1,4);
                var lighter = new ItemStack(Items.FLINT_AND_STEEL);
                player.setItemInHand(InteractionHand.MAIN_HAND, lighter);
                player.gameMode.useItemOn(player,level,lighter,InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(taper),Direction.UP,taper,false));

                place(player,"starlight_parcel_fir",0,0,2,Direction.UP);
                place(player,"gingerbread_bench",3,0,2,Direction.UP);
                place(player,"top_hat_snowman",5,0,3,Direction.UP);
                place(player,"candy_cane_postbox",7,0,2,Direction.UP);
                for(int x=1;x<=4;x++) place(player,"candy_cane_hedgerow",x,0,4,Direction.UP);
                place(player,"lantern_hedge_post",0,0,4,Direction.UP);
                place(player,"lantern_hedge_post",5,0,4,Direction.UP);
                place(player,"garland_boulevard_lamp",9,0,2,Direction.UP);
            });
            server.runCommand("gamemode spectator @p");
            server.runCommand("summon minecraft:mannequin 1602.2 81 1602.1 {immovable:true,hide_description:true,Rotation:[175f,0f]}");
            client.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            shoot(client, world, "winter_square", 1606,83.60,1595.7,1604.4,82.65,1603);
            shoot(client, world, "parcel_fir_scale", 1603.2,83.12,1596.4,1601.7,83.36,1602.5);
            server.runCommand("tp @e[type=minecraft:mannequin,limit=1] 1618 81 1605");
            shoot(client, world, "gingerbread_bench", 1602.0,82.45,1599.3,1604.1,81.78,1603.0);
            shoot(client, world, "christmas_counter", 1591.2,83.60,1599.6,1593.35,82.56,1604.7);
            server.runCommand("time set midnight");
            shoot(client, world, "garland_lamp_dusk", 1606,83.25,1597.1,1609.4,83.55,1602.3);
        } finally {
            client.runOnClient(mc -> { if (mc.gui.hud.isHidden()!=hidden) mc.gui.hud.toggle(); });
        }
    }

    private static void place(ServerPlayer player, String name, int x, int y, int z, Direction clickedFace) {
        var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
        if (block == Blocks.AIR) throw new AssertionError("Missing block "+name);
        var target = ORIGIN.offset(x,y,z);
        var support = target.relative(clickedFace.getOpposite());
        var stack = new ItemStack(block);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).relative(clickedFace,.5),clickedFace,support,false)));
        var placedBlock = ((BlockItem)block.asItem()).getBlock();
        if (!player.level().getBlockState(target).is(placedBlock)) throw new AssertionError("Could not place "+name+" at "+target);
    }

    private static void shoot(ClientGameTestContext client, TestSingleplayerContext world, String name,
            double x,double eye,double z,double tx,double ty,double tz) {
        double yaw = -Math.toDegrees(Math.atan2(tx-x,tz-z));
        double pitch = -Math.toDegrees(Math.atan2(ty-eye,Math.hypot(tx-x,tz-z)));
        world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.3f %.3f %.3f %.3f %.3f",x,eye-1.62,z,yaw,pitch));
        client.waitFor(mc -> mc.player!=null && mc.player.distanceToSqr(x,eye-1.62,z)<.04,200);
        client.waitTicks(24);
        WinterPreview.capture(client,name);
    }
}

