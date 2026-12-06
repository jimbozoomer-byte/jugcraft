package io.github.jimbozoomer.jugcraft.test;
import io.github.jimbozoomer.jugcraft.pets.*;
import io.github.jimbozoomer.jugcraft.client.PetInventoryScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import java.util.UUID;

/**
 * The companion stable screen (client/PetInventoryScreen): the empty stable, a roster of two, recall and deploy of the
 * exact pet through the screen's keys, a behaviour change, keyboard selection and Enter, a knocked-out companion whose
 * Deploy key waits out its recovery, and the screen fitting a 640 x 480 window. The same world adds a parrot and
 * a horse to check search, collection tabs, status filters and three persistent favorite slots.
 */
public final class PetInventoryClientTests implements FabricClientGameTest {
    private static final String CAT = "Biscuit the Long-Named Cat of the Harvest Fair";
    private static final String HORSE = "Bracken";
    private static final String PARROT = "Marigold";
    public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(s->s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()){
            world.getConnection().waitForChunksRender(); var server=world.getServer();
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var level=p.level();
                var a=net.minecraft.world.entity.EntityTypes.HORSE.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                var b=net.minecraft.world.entity.EntityTypes.HORSE.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                a.snapTo(p.getX(),p.getY(),p.getZ(),0,0);
                b.snapTo(p.getX(),p.getY(),p.getZ(),0,0);
                level.addFreshEntity(a);
                level.addFreshEntity(b);
                var cargo=new net.minecraft.world.SimpleContainer(27);
                p.openMenu(new net.minecraft.world.SimpleMenuProvider((n,inv,who)->new PetCargoMenu(n,inv,cargo,3,b),
                    net.minecraft.network.chat.Component.literal("Other mount")));
                var open=p.containerMenu;
                if(open==p.inventoryMenu || !Pets.store(a,new net.minecraft.nbt.CompoundTag(),false) || p.containerMenu!=open)
                    throw new AssertionError("Recalling the first mount interrupted another inventory");
                if(!Pets.store(b,new net.minecraft.nbt.CompoundTag(),false) || p.containerMenu!=p.inventoryMenu)
                    throw new AssertionError("Stored mount left a live menu behind");
            });
            UUID[] id=new UUID[4];
            // The empty stable first.
            server.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();Pets.view(p,"");});
            c.waitForScreen(PetInventoryScreen.class);c.waitTicks(10);c.takeScreenshot("pets_empty_stable");
            server.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();var l=p.level();var at=p.blockPosition().above(3);
                for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++){l.setBlock(at.offset(x,-1,z),Blocks.STONE_BRICKS.defaultBlockState(),3);for(int y=0;y<5;y++)l.removeBlock(at.offset(x,y,z),false);}
                p.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
                var wolf=EntityTypes.WOLF.create(l,EntitySpawnReason.COMMAND);wolf.tame(p);wolf.setCustomName(Component.literal("Juniper"));wolf.snapTo(p.getX()+2,p.getY(),p.getZ(),0,0);l.addFreshEntity(wolf);id[0]=wolf.getUUID();Pets.enroll(wolf);
                var cat=EntityTypes.CAT.create(l,EntitySpawnReason.COMMAND);cat.tame(p);cat.setCustomName(Component.literal(CAT));cat.snapTo(p.getX()-2,p.getY(),p.getZ(),0,0);l.addFreshEntity(cat);id[1]=cat.getUUID();Pets.enroll(cat);
                Pets.view(p,"");
            });
            c.waitTicks(10);c.takeScreenshot("pets_active_roster");
            // Recall and deploy the exact pet through the big key.
            c.clickScreenButton("Recall to stable");c.waitTicks(10);c.takeScreenshot("pets_stored");
            server.runOnServer(s->{if(!PetRoster.get(s).entries.get(id[0]).getStringOr("state","").equals("STORED"))throw new AssertionError("UI did not recall pet");});
            c.clickScreenButton("Deploy");c.waitTicks(10);
            server.runOnServer(s->{if(s.overworld().getEntity(id[0])==null)throw new AssertionError("UI did not deploy the exact pet");});
            // A behaviour key.
            c.clickScreenButton("Stay");c.waitTicks(10);c.takeScreenshot("pets_stay");
            server.runOnServer(s->{if(!PetRoster.get(s).entries.get(id[0]).getStringOr("mode","").equals("STAY"))throw new AssertionError("UI did not set STAY");});
            // The keyboard: Down picks the cat, Enter recalls it.
            c.getInput().pressKey(InputConstants.KEY_DOWN);c.waitTicks(5);
            c.getInput().pressKey(InputConstants.KEY_RETURN);c.waitTicks(10);c.takeScreenshot("pets_keyboard");
            server.runOnServer(s->{if(!PetRoster.get(s).entries.get(id[1]).getStringOr("state","").equals("STORED"))throw new AssertionError("Enter did not recall the chosen pet");});
            // A knocked-out companion: its key counts down and cannot deploy it yet.
            server.runOnServer(s->{var p=s.getPlayerList().getPlayers().getFirst();
                if(s.overworld().getEntity(id[0]) instanceof Mob wolf){var entry=PetRoster.get(s).entries.get(id[0]);Pets.store(wolf,entry,true);}
                Pets.view(p,"Juniper was knocked out.");});
            c.waitTicks(10);c.getInput().pressKey(InputConstants.KEY_UP);c.waitTicks(5);c.takeScreenshot("pets_knocked_out");
            c.runOnClient(mc->{boolean waiting=Screens.getWidgets(mc.gui.screen()).stream().anyMatch(w->w.getMessage().getString().startsWith("Recovering")&&!w.active);
                if(!waiting)throw new AssertionError("A knocked-out pet's Deploy key waits for its recovery");});
            server.runOnServer(s->{if(!PetRoster.get(s).entries.get(id[0]).getStringOr("state","").equals("KNOCKED_OUT"))throw new AssertionError("The knock-out is recorded");});
            journalCollection(c,server,id);
            // The smallest usual window, at its largest GUI scale, with the populated journal open.
            int oldScale=c.computeOnClient(mc->mc.options.guiScale().get());
            int oldWidth=c.computeOnClient(mc->mc.getWindow().getWidth());
            int oldHeight=c.computeOnClient(mc->mc.getWindow().getHeight());
            try {
                c.getInput().resizeWindow(1280,720);
                c.runOnClient(mc->{mc.options.guiScale().set(2);mc.resizeGui();});
                parkPointer(c);c.takeScreenshot("pets_journal_populated");
                click(c,HORSE);
                parkPointer(c);c.takeScreenshot("pets_journal_mount");
                search(c,"llama");
                waitForButton(c,"Recall to stable");
                parkPointer(c);c.takeScreenshot("pets_journal_llama");
                search(c,"not in the collection");
                expectNoOrder(c);
                parkPointer(c);c.takeScreenshot("pets_journal_stage_background");
                c.getInput().resizeWindow(640,480);
                c.runOnClient(mc->{mc.options.guiScale().set(0);mc.resizeGui();});
                parkPointer(c);c.takeScreenshot("pets_compact_stage_background");
                search(c,"llama");
                waitForButton(c,"Recall to stable");
                parkPointer(c);c.takeScreenshot("pets_compact_llama");
                click(c,HORSE);
                parkPointer(c);c.takeScreenshot("pets_compact_mount");
                click(c,CAT);
                parkPointer(c);c.takeScreenshot("pets_compact");
                c.runOnClient(mc->{var screen=(PetInventoryScreen)mc.gui.screen();var area=screen.panelArea();
                    if(screen.width!=320 || screen.height!=240)throw new AssertionError("Expected a 320x240 journal, got "+screen.width+"x"+screen.height);
                    if(area.left()<0||area.top()<0||area.right()>screen.width||area.bottom()>screen.height)throw new AssertionError("The stable does not fit a 640x480 window: "+area);
                    for(var widget:Screens.getWidgets(screen)) if(widget.visible &&
                            (widget.getX()<0 || widget.getY()<0 || widget.getRight()>screen.width || widget.getBottom()>screen.height))
                        throw new AssertionError("Compact control outside the window: "+widget.getMessage().getString());});
                click(c,"Done");c.waitForScreen(null);
            } finally {
                c.getInput().resizeWindow(oldWidth,oldHeight);
                c.runOnClient(mc->{mc.options.guiScale().set(oldScale);mc.resizeGui();});
            }
        }
    }

    private static void journalCollection(ClientGameTestContext c, TestServerContext server, UUID[] id) {
        server.runOnServer(s->{
            var player=s.getPlayerList().getPlayers().getFirst();
            var level=player.level();
            var horse=EntityTypes.HORSE.create(level,EntitySpawnReason.COMMAND);
            var parrot=EntityTypes.PARROT.create(level,EntitySpawnReason.COMMAND);
            if(horse==null || parrot==null)throw new AssertionError("Could not create journal companions");
            horse.tameWithName(player);
            parrot.tame(player);
            horse.setCustomName(Component.literal(HORSE));
            parrot.setCustomName(Component.literal(PARROT));
            horse.snapTo(player.getX()+3,player.getY(),player.getZ()+3,0,0);
            parrot.snapTo(player.getX()-3,player.getY(),player.getZ()+3,0,0);
            if(!level.addFreshEntity(horse) || !level.addFreshEntity(parrot))
                throw new AssertionError("Could not place the journal companions");
            id[2]=horse.getUUID();
            id[3]=parrot.getUUID();
            Pets.enroll(horse);Pets.enroll(parrot);
            var llama=EntityTypes.LLAMA.create(level,EntitySpawnReason.COMMAND);
            if(llama==null) throw new AssertionError("Could not create long-neck mount");
            llama.tameWithName(player);
            llama.setCustomName(Component.literal("Clover"));
            llama.snapTo(player.getX()+3,player.getY(),player.getZ()-3,0,0);
            if(!level.addFreshEntity(llama)) throw new AssertionError("Could not place long-neck mount");
            Pets.enroll(llama);
            for(var pet:id){
                var entry=PetRoster.get(s).entries.get(pet);
                if(entry==null || !entry.getStringOr("owner","").equals(player.getUUID().toString()))
                    throw new AssertionError("Missing player-owned fixture record "+pet);
            }
            Pets.view(player,"");
        });
        c.waitTicks(10);
        // A species query selects the parrot even though the pet has a different name.
        search(c,"parrot");
        click(c,"Passive");
        expectValue(server,id[3],"mode","PASSIVE");

        // The same name has no match in Deployed, becomes deployable in Stabled, and disappears in Recovering.
        search(c,"HARVEST FAIR");
        click(c,"All states");
        expectNoOrder(c);
        click(c,"Deployed");
        waitForButton(c,"Deploy");
        click(c,"Pin slot 2");
        expectSlot(server,id[1],2);
        click(c,"Stabled");
        expectNoOrder(c);
        search(c,"Juniper");
        c.waitFor(mc->Screens.getWidgets(mc.gui.screen()).stream().anyMatch(w->w.visible && !w.active
                && w.getMessage().getString().startsWith("Recovering")));
        click(c,"Pin slot 1");
        expectSlot(server,id[0],1);
        click(c,"Recovering");
        waitForButton(c,"All states");

        // Mounts exclude an otherwise matching parrot and can find the horse by species or part of its name.
        click(c,"Mounts");
        search(c,"parrot");
        expectNoOrder(c);
        search(c,"horse");
        click(c,"Defend");
        expectValue(server,id[2],"mode","DEFEND");
        search(c,"rack");
        click(c,"Pin slot 3");
        expectSlot(server,id[2],3);

        // The quick slots navigate out of the current collection and query to the exact assigned companion.
        click(c,CAT);
        waitForButton(c,"Unpin slot 2");
        click(c,"Deploy");
        expectValue(server,id[1],"state","ACTIVE");
        click(c,"Stay");
        expectValue(server,id[1],"mode","STAY");
        click(c,HORSE);
        waitForButton(c,"Unpin slot 3");
        click(c,"Follow");
        expectValue(server,id[2],"mode","FOLLOW");

        // Reopen from an owner-filtered server snapshot. All three favorites must still be navigable.
        click(c,"Done");
        c.waitForScreen(null);
        server.runOnServer(s->Pets.view(s.getPlayerList().getPlayers().getFirst(),""));
        c.waitForScreen(PetInventoryScreen.class);
        click(c,"Juniper");
        waitForButton(c,"Unpin slot 1");
        c.waitFor(mc->Screens.getWidgets(mc.gui.screen()).stream().anyMatch(w->w.visible && !w.active
                && w.getMessage().getString().startsWith("Recovering ")));
        click(c,CAT);
        waitForButton(c,"Unpin slot 2");
        click(c,"Defend");
        expectValue(server,id[1],"mode","DEFEND");
        click(c,HORSE);
        waitForButton(c,"Unpin slot 3");
        click(c,"Passive");
        expectValue(server,id[2],"mode","PASSIVE");
        click(c,"Unpin slot 3");
        expectSlot(server,id[2],0);
        expectSlot(server,id[0],1);
        expectSlot(server,id[1],2);
        click(c,"Pin slot 3");
        expectSlot(server,id[2],3);

        click(c,"Pet journal");
        search(c,"");
        click(c,CAT);
        waitForButton(c,"Unpin slot 2");
    }

    private static void parkPointer(ClientGameTestContext c) {
        c.getInput().setCursorPos(2,2);
        c.runOnClient(mc->mc.gui.screen().setFocused(null));
        c.waitTicks(6);
    }

    private static void search(ClientGameTestContext c,String query) {
        c.runOnClient(mc->{
            var box=mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                    .filter(w->w.getMessage().getString().equals("Search collection")).findFirst().orElseThrow();
            box.setValue(query);
        });
        c.waitTicks(12);
    }

    private static void waitForButton(ClientGameTestContext c,String label) {
        c.waitFor(mc->mc.gui.screen() instanceof PetInventoryScreen && Screens.getWidgets(mc.gui.screen()).stream()
                .anyMatch(w->w.visible && w.active && w.getMessage().getString().equals(label)));
    }

    private static void click(ClientGameTestContext c,String label) {
        waitForButton(c,label);
        c.clickScreenButton(label);
        c.waitTicks(5);
    }

    private static void expectNoOrder(ClientGameTestContext c) {
        c.waitFor(mc->Screens.getWidgets(mc.gui.screen()).stream().noneMatch(w->w.visible &&
                w.getMessage().getString().equals("Follow")));
    }

    private static void expectValue(TestServerContext server,UUID id,String key,String expected) {
        server.waitFor(s->PetRoster.get(s).entries.get(id).getStringOr(key,"").equals(expected));
    }

    private static void expectSlot(TestServerContext server,UUID id,int slot) {
        server.waitFor(s->PetRoster.get(s).entries.get(id).getIntOr("favorite",0)==slot);
    }
}
