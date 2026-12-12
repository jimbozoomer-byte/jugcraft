package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.AlchemyPatternScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import io.github.jimbozoomer.jugcraft.concordance.*;
import io.github.jimbozoomer.jugcraft.concordance.assay.*;
import io.github.jimbozoomer.jugcraft.concordance.rules.ResearchState;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.nio.file.*;

/**
 * Default to a save and reopen on this build. Explicit save/resume phases test
 * compatibility across two actual mod builds. Use the same offline
 * profile in a disposable instance on both runs. Only open our marked test save.
 * Keep this fixture compatible with the last build before the Moon was added.
 */
public final class TabletUpgradeReview implements FabricClientGameTest {
    private static final String KEY="minecraft:waxed_copper_door";
    private static final int STACK_PRICE=288*64;
    private static final BlockPos MARK=new BlockPos(4,82,4);
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static ItemStack item(String id){return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)));}
    private static AlchemyPatternMenu menu(ServerPlayer p){
        p.openMenu(new SimpleMenuProvider((id,inv,who)->new AlchemyPatternMenu(id,inv),net.minecraft.network.chat.Component.literal("Upgrade")));
        return (AlchemyPatternMenu)p.containerMenu;
    }
    @Override public void runTest(ClientGameTestContext ctx){
        String phase=System.getProperty("jugcraft.tabletUpgradeReview","");
        if ("resume".equals(phase)){resume(ctx);return;}
        boolean legacy="save".equals(phase);
        check(legacy || phase.isEmpty(),"Unknown tablet upgrade phase");
        Path save;
        try(var world=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
        }).create()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.setGameMode(GameType.SURVIVAL);
                check((server.getLevel(ResourceKey.create(Registries.DIMENSION,Jugcraft.id("moon")))==null)==legacy,"Moon registration must match test build");
                var sample=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(KEY)));
                check(TabletOutputs.allowed(sample)!=legacy,"Door availability must match test build");
                ConcordanceProgress.grant(p,"jugcraft:first_light",ResearchState.UNDERSTOOD);
                ConcordanceProgress.grant(p,Assaying.RESEARCH,ResearchState.UNDERSTOOD);
                p.getInventory().setItem(0,item("transmutation_tablet"));
                var m=menu(p);
                m.getSlot(0).set(sample);
                m.broadcastChanges();
                m.transfer(p,m.transfer(0));
                check(AlchemyPatterns.known(p).contains(KEY),"Learn door from tablet");
                AlchemyPatterns.favorite(p,KEY);
                Assaying.setBalance(p,STACK_PRICE);
                p.closeContainer();
                p.level().setBlockAndUpdate(MARK,Blocks.EMERALD_BLOCK.defaultBlockState());
                System.out.println("Tablet save "+p.getUUID()+" learned the door, legacy="+legacy);
            });
            ctx.waitTicks(20);
            save=world.getWorldSave().getSaveDirectory();
        }
        if (!legacy){reopen(ctx,save);return;}
        try{Files.writeString(save.resolve(".pre-space"),"upgrade",StandardOpenOption.CREATE_NEW);}catch(Exception e){throw new AssertionError(e);}
    }
    private void resume(ClientGameTestContext ctx){
        Path saves=ctx.computeOnClient(mc->mc.gameDirectory.toPath().resolve("saves"));
        Path dir;
        try(var paths=Files.list(saves)){
            var found=paths.filter(p->Files.isDirectory(p,LinkOption.NOFOLLOW_LINKS)
                    && Files.isRegularFile(p.resolve(".pre-space"),LinkOption.NOFOLLOW_LINKS)).toList();
            check(found.size()==1,"Expected isolated save");
            dir=found.getFirst();
            check("upgrade".equals(Files.readString(dir.resolve(".pre-space"))),"Invalid disposable save marker");
        }catch(Exception e){throw new AssertionError(e);}
        reopen(ctx,dir);
    }
    private void reopen(ClientGameTestContext ctx,Path dir){
        ctx.runOnClient(mc->mc.createWorldOpenFlows().openWorld(dir.getFileName().toString(),()->{throw new AssertionError("Reopen failed");}));
        ctx.waitFor(mc->mc.player!=null&&mc.getSingleplayerServer()!=null,2400);
        ctx.waitTicks(40);
        var server=ctx.computeOnClient(mc->mc.getSingleplayerServer());
        var opened=server.submit(()->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(p.level().getBlockState(MARK).is(Blocks.EMERALD_BLOCK),"Old construction survived");
            check(AlchemyPatterns.known(p).contains(KEY)&&AlchemyPatterns.favorites(p).contains(KEY),"Knowledge and favorite survived");
            check(Assaying.balance(p)==STACK_PRICE,"Wallet survived");
            menu(p);
        });
        ctx.waitFor(mc->opened.isDone(),800);
        opened.join();
        ctx.waitFor(mc->mc.gui.screen() instanceof AlchemyPatternScreen,400);
        ctx.runOnClient(mc->{
            var screen=(AlchemyPatternScreen)mc.gui.screen();
            var box=(EditBox)screen.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow();
            box.setValue("waxed copper door");
        });
        int slot=AlchemyPatternMenu.GHOST_START;
        var door=BuiltInRegistries.ITEM.getValue(Identifier.parse(KEY));
        ctx.waitFor(mc->mc.player.containerMenu instanceof AlchemyPatternMenu m
                && m.getSlot(slot).getItem().is(door) && m.directCount(slot)==64,400);
        ctx.waitTicks(12);
        ctx.takeScreenshot("saved_door");
        ctx.runOnClient(mc->{
            var screen=(AlchemyPatternScreen)mc.gui.screen();
            var s=mc.player.containerMenu.getSlot(slot);
            var mouse=new MouseButtonEvent((screen.width-318)/2+s.x+8,(screen.height-236)/2+s.y+8,
                    new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.MOD_SHIFT));
            check(screen.mouseClicked(mouse,false),"Shift-click was ignored");
            screen.mouseReleased(mouse);
        });
        ctx.waitFor(mc->mc.player.getInventory().countItem(door)==64,400);
        ctx.waitTicks(12);
        ctx.takeScreenshot("paid_stack");
        var result=server.submit(()->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(Assaying.balance(p)==0&&p.getInventory().countItem(door)==64,"One paid stack");
            p.closeContainer();
            for(String key:new String[]{"orbit","moon"}){
                var target=server.getLevel(ResourceKey.create(Registries.DIMENSION,Jugcraft.id(key)));
                check(target!=null,"Dimension registered "+key);
                target.getChunk(0,0);
                System.out.println("UPGRADED generated "+key);
            }
            System.out.println("UPGRADED "+p.getUUID()+" retained construction, wallet, favorite and knowledge. Paid 18432 for 64 doors.");
            return true;
        });
        ctx.waitFor(mc->result.isDone(),800);
        result.join();
        ctx.runOnClient(mc->mc.disconnect(new TitleScreen(),false));
        ctx.waitFor(mc->server.isStopped()&&!mc.hasSingleplayerServer()&&mc.gui.screen() instanceof TitleScreen,1200);
        ctx.waitTicks(3);
    }
}