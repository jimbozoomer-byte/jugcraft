package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.blueprint.Blueprint;
import io.github.jimbozoomer.jugcraft.client.MerchantBoardScreen;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.PersonalWorkshops;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** A disposable shopping street. Build from the very plans printed by the Blueprint Table. */
public final class MerchantYardClientTests implements FabricClientGameTest {
    private static void build(ServerLevel level,String shop,BlockPos stake,Rotation turn) {
        var plan=Blueprint.get("yard_"+shop,false);
        if (plan==null) throw new AssertionError("Missing "+shop);
        for (int i=0;i<plan.size();i++) {
            var pos=stake.offset(plan.offset(i,turn));
            level.setBlock(pos,plan.state(i,turn),2);
        }
        for (int i=0;i<plan.size();i++) {
            var pos=stake.offset(plan.offset(i,turn));
            var state=level.getBlockState(pos);
            if (!state.is(plan.state(i,turn).getBlock()) || !state.canSurvive(level,pos))
                throw new AssertionError(shop+" unsupported "+plan.state(i,turn)+" at "+pos);
        }
    }

    private static void click(ClientGameTestContext c,String label) {
        c.runOnClient(mc->{
            var button=mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b->b.visible && b.active && b.getMessage().getString().startsWith(label)).findFirst().orElseThrow();
            button.onPress(new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
        });
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().adjustSettings(s->{
            for (var p:s.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode spectator @p");
            host.runCommand("tp @p 7 110 7");
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            world.getConnection().waitForChunksRender();
            host.runOnServer(s->{
                var level=s.overworld();
                for (int x=-42;x<=57;x++) for (int z=-42;z<=57;z++)
                    level.setBlock(new BlockPos(x,99,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                // Four shops and a crossroads on adjoining, separately ownable plots.
                for(int x=0;x<16;x++) for(int z=0;z<16;z++)
                    level.setBlock(new BlockPos(x,99,z),Blocks.POLISHED_ANDESITE.defaultBlockState(),2);
                for(int i=-16;i<=31;i++) for(int j=6;j<10;j++) {
                    level.setBlock(new BlockPos(i,99,j),Blocks.STONE_BRICKS.defaultBlockState(),2);
                    level.setBlock(new BlockPos(j,99,i),Blocks.STONE_BRICKS.defaultBlockState(),2);
                }
                build(level,"bread",new BlockPos(7,100,-1),Rotation.NONE);
                build(level,"thread",new BlockPos(8,100,16),Rotation.CLOCKWISE_180);
                build(level,"clock",new BlockPos(-1,100,8),Rotation.COUNTERCLOCKWISE_90);
                build(level,"sail",new BlockPos(16,100,7),Rotation.CLOCKWISE_90);
            });
            c.getInput().pressKey(o->o.keyToggleGui);
            c.runOnClient(mc->mc.options.fov().set(68));
            for (String view:new String[]{"bakery 14 103 9 156 -11",
                    "tailor 2 103 7 -21 -11","clock 11 103 1 68 -17","sail 4 103 14 -111 -14",
                    "inside 7.55 101.3 -5.4 178 12","loft 10 106.2 26 -147 7",
                    "exchange 18 103 19 139 -14","lane 11 101 -1 23 -7","street 23 129 25 140 48"}) {
                if(view.startsWith("exchange ")) host.runOnServer(s->build(s.overworld(),"exchange",new BlockPos(7,100,15),Rotation.NONE));
                var parts=view.split(" ",2);
                host.runCommand("tp @p "+parts[1]);
                c.waitTicks(8);
                world.getConnection().waitForChunksRender();
                c.waitTicks(4);
                c.takeScreenshot("yard_"+parts[0]);
            }
            c.getInput().pressKey(o->o.keyToggleGui);
            host.runCommand("tp @p 7 101 -5 180 8");
            host.runCommand("gamemode creative @p");
            host.runOnServer(s->{
                var level=s.overworld();
                var owner=level.players().getFirst();
                var goods=java.util.List.of(Items.BREAD,Items.CLOCK,Items.STRING,Items.HONEY_BOTTLE,
                    Items.BOOK,Items.GLOW_BERRIES,Items.PAPER,Items.LANTERN);
                for(int i=0;i<goods.size();i++) {
                    var pos=new BlockPos(3+i,101,-10);
                    level.setBlock(pos,PersonalWorkshops.BLOCKS.get("barter_station").defaultBlockState(),3);
                    var shop=(PersonalWorkshops.Node)level.getBlockEntity(pos);
                    shop.owner=owner.getUUID();
                    shop.price=new ItemStack(Items.EMERALD,i%3+1);
                    shop.offer=new ItemStack(goods.get(i));
                    if(i!=2) shop.setItem(0,shop.offer.copy());
                    shop.published=true;
                }
            });
            host.runCommand("execute as @p run workshops browse");
            c.waitFor(mc->mc.gui.screen() instanceof MerchantBoardScreen);
            c.waitTicks(4);
            c.takeScreenshot("local_offers");
            click(c,">");
            click(c,"<");
            click(c,"All stalls");
            int scale=c.computeOnClient(mc->mc.options.guiScale().get());
            c.runOnClient(mc->{mc.options.guiScale().set(4);mc.resizeGui();});
            c.waitTicks(5);
            c.takeScreenshot("local_compact");
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue("bread"));
            click(c,"Pin 1 × Bread");
            c.waitTicks(4);
            c.takeScreenshot("local_pin");
            c.runOnClient(mc->{mc.options.guiScale().set(scale);mc.resizeGui();});
        }
    }
}
