package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.update.JugcraftUpdates;
import io.github.jimbozoomer.jugcraft.client.update.JugcraftUpdates.State;
import io.github.jimbozoomer.jugcraft.client.update.UpdateScreen;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;

/** Exercise both title paths against fixture data. Never call the downloader or launch the installer. */
public class UpdateMenuClientGameTests implements FabricClientGameTest {
    private static final String WAIT="After Minecraft closes, wait about 30 seconds before pressing Play in Modrinth.";

    @Override public void runTest(ClientGameTestContext context) {
        int scale=context.computeOnClient(c->c.options.guiScale().get());
        State original=JugcraftUpdates.state;
        String current=JugcraftUpdates.current, latest=JugcraftUpdates.latest, message=JugcraftUpdates.message;
        float progress=JugcraftUpdates.progress;
        try {
            context.runOnClient(c->{
                c.options.guiScale().set(3);
                c.resizeGui();
                JugcraftUpdates.current="0.1.0-alpha.20261201.1";
                JugcraftUpdates.latest="0.1.0-alpha.20261203.2";
                JugcraftUpdates.progress=.55F;
            });
            for (State state:new State[]{State.AVAILABLE,State.DOWNLOADING,State.READY,State.APPLYING,State.CURRENT,State.ERROR}) {
                var offer=new JugcraftUpdates.MenuOffer();
                context.runOnClient(c->{
                    JugcraftUpdates.state=state;
                    JugcraftUpdates.message=switch(state) {
                        case AVAILABLE -> "Download now. You choose when to close Minecraft and install the update.";
                        case DOWNLOADING -> "Downloading jugcraft.jar";
                        case READY -> "Apply & quit closes Minecraft to install the verified files. Your worlds and settings stay in place.";
                        case APPLYING -> "Minecraft will close automatically. Leave Modrinth open while the update finishes.";
                        case CURRENT -> "You're up to date.";
                        default -> "A managed file has changed. Restore the original file and try again.";
                    };
                    var title=new TitleScreen();
                    c.gui.setScreen(title);
                    offer.addButton(c,title);
                    if (state==State.AVAILABLE) {
                        offer.announce();
                        offer.showIfReady(c);
                        if (!(c.gui.screen() instanceof UpdateScreen)) throw new AssertionError("No automatic offer");
                    } else {
                        Screens.getWidgets(title).stream().filter(w->w.getMessage().getString().equals("JUGCRAFT Updates"))
                                .map(Button.class::cast).findFirst().orElseThrow().onPress(null);
                    }
                    if (!(c.gui.screen() instanceof UpdateScreen screen)) throw new AssertionError("Missing Updates screen");
                    System.out.println("Update menu "+state+" "+screen.width+"x"+screen.height);
                    var widgets=Screens.getWidgets(screen);
                    if (widgets.size()!=2 || widgets.getFirst().active==JugcraftUpdates.busy()
                            || widgets.get(1).active==(state==State.APPLYING)) throw new AssertionError("Incorrect controls");
                    for (var w:widgets) {
                        if (w.getX()<0 || w.getY()<0 || w.getRight()>screen.width || w.getBottom()>screen.height
                                || c.font.width(w.getMessage())>w.getWidth()-4) throw new AssertionError("Clipped control");
                    }
                    String narration=screen.getNarrationMessage().getString();
                    if (state!=State.ERROR && state!=State.CURRENT && (!narration.contains(WAIT)
                            || !narration.contains(JugcraftUpdates.latest))) throw new AssertionError("Missing version or wait reminder");
                    if (state==State.READY && !widgets.getFirst().getMessage().getString().equals("Apply & quit"))
                        throw new AssertionError("Unclear quit action");
                });
                context.waitTicks(6);
                context.takeScreenshot("jugcraft_update_"+state.name().toLowerCase(Locale.ROOT));
                context.runOnClient(c->{
                    c.gui.screen().onClose();
                    offer.showIfReady(c);
                    if ((c.gui.screen() instanceof TitleScreen)!=(state!=State.APPLYING))
                        throw new AssertionError("Unexpected close behavior");
                });
            }
        } finally {
            context.runOnClient(c->{
                JugcraftUpdates.state=original;
                JugcraftUpdates.current=current;
                JugcraftUpdates.latest=latest;
                JugcraftUpdates.message=message;
                JugcraftUpdates.progress=progress;
                c.options.guiScale().set(scale);
                c.resizeGui();
                c.gui.setScreen(new TitleScreen());
            });
        }
    }
}
