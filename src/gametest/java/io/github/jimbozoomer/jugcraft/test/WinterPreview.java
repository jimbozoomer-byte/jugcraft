package io.github.jimbozoomer.jugcraft.test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Chunk replication can succeed even when a resource-reload error leaves the world framebuffer blank. */
final class WinterPreview {
    private WinterPreview() {}

    static Path capture(ClientGameTestContext context, String name) {
        Path image = context.takeScreenshot(name);
        checkScene(image);
        return image;
    }

    static void checkScene(Path path) {
        try {
            var image = ImageIO.read(path.toFile());
            if (image == null) throw new AssertionError("Unreadable Minecraft capture: " + path);
            var colors = new HashSet<Integer>();
            // Sample the scene itself. HUD icons and the hotbar can render over an empty world.
            for (int y = image.getHeight() / 4; y < 3 * image.getHeight() / 4; y += 5) {
                for (int x = image.getWidth() / 4; x < 3 * image.getWidth() / 4; x += 5) {
                    colors.add(image.getRGB(x, y));
                    if (colors.size() >= 16) return;
                }
            }
            throw new AssertionError("Minecraft rendered a blank scene: " + path);
        } catch (IOException e) {
            throw new AssertionError("Could not read Minecraft capture: " + path, e);
        }
    }
}
