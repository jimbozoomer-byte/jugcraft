package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.ComposerClient;
import io.github.jimbozoomer.jugcraft.client.ComposerScreen;
import io.github.jimbozoomer.jugcraft.client.SpellLessonScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.effect.MobEffects;

/** A new player uses the book, tries a lesson, undoes it, inscribes and casts in the real world. */
public final class SpellLessonClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @a");
            server.runCommand("tp @a ~ ~ ~ 0 -85");
            server.runCommand("item replace entity @a weapon.mainhand with jugcraft:nouveau_novice_spell_book");
            c.waitTicks(25);
            c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            c.waitForScreen(ComposerScreen.class);
            c.waitTicks(120); // Let the first research toast clear the guide.
            c.waitFor(client -> ComposerClient.ready() && ComposerClient.word("jugcraft:nouveau_self") != null, 200);
            c.waitTicks(3);
            c.clickScreenButton("ui.jugcraft.lesson.guide");
            c.waitForScreen(io.github.jimbozoomer.jugcraft.client.GuideAtlas.class);
            c.runOnClient(mc->{
                if(!((io.github.jimbozoomer.jugcraft.client.GuideAtlas)mc.gui.screen()).activate("0.b"))
                    throw new AssertionError("Missing introductory spell branch");
            });
            c.waitForScreen(SpellLessonScreen.class);
            c.clickScreenButton("ui.jugcraft.lesson.next");
            c.waitTicks(4);
            c.takeScreenshot("first_spell");
            c.clickScreenButton("ui.jugcraft.lesson.try");
            c.waitFor(client -> ComposerClient.inscribable(), 200);
            c.clickScreenButton("ui.jugcraft.undo");
            c.waitFor(client -> ComposerClient.draft().isEmpty(), 60);
            c.clickScreenButton("ui.jugcraft.lesson.guide");
            c.waitForScreen(io.github.jimbozoomer.jugcraft.client.GuideAtlas.class);
            c.runOnClient(mc->{
                if(!((io.github.jimbozoomer.jugcraft.client.GuideAtlas)mc.gui.screen()).activate("0.b"))
                    throw new AssertionError("Missing introductory spell branch");
            });
            c.clickScreenButton("ui.jugcraft.lesson.next");
            c.clickScreenButton("ui.jugcraft.lesson.try");
            c.waitFor(client -> ComposerClient.inscribable(), 200);
            c.waitTicks(3);
            c.takeScreenshot("spell_ready");
            c.clickScreenButton("screen.jugcraft.composer.inscribe");
            c.waitFor(client -> ComposerClient.wipeable() && !ComposerClient.writing(), 200);
            c.clickScreenButton("ui.jugcraft.close");
            c.waitTicks(8);
            c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            c.waitFor(client -> client.player.hasEffect(MobEffects.NIGHT_VISION), 120);
        }
    }
}
