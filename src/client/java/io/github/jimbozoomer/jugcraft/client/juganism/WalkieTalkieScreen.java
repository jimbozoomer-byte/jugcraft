package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.juganism.WalkieTalkie;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;

/** The item in the player's hand is the source of truth, including after changing channel. */
public final class WalkieTalkieScreen extends Screen {
    private static final int WIDTH = 242, HEIGHT = 162;
    private static final int INK = 0xFF253339, DIM = 0xFF49565A, MINT = 0xFF94F5B4;
    private final InteractionHand hand;
    private int x, y;
    private EditBox text;
    private Button power, send;

    public WalkieTalkieScreen(InteractionHand hand) {
        super(Component.literal("Walkie-Talkie"));
        this.hand = hand;
    }

    private ItemStack radio() {
        var player = minecraft.player;
        if (player == null || player.isSpectator() || !player.isAlive()) return ItemStack.EMPTY;
        var item = player.getItemInHand(hand);
        if (hand == InteractionHand.OFF_HAND && player.getMainHandItem().getItem() instanceof WalkieTalkie)
            return ItemStack.EMPTY;
        return item.getItem() instanceof WalkieTalkie ? item : ItemStack.EMPTY;
    }

    @Override protected void init() {
        x = (width - WIDTH) / 2;
        y = (height - HEIGHT) / 2;
        String draft = text == null ? "" : text.getValue();
        power = addRenderableWidget(Button.builder(Component.empty(), b ->
                command(WalkieTalkie.powered(radio()) ? "off" : "on")).bounds(x + 166, y + 30, 64, 20).build());
        for (int i = 1; i <= WalkieTalkie.CHANNELS; i++) addRenderableWidget(new DialButton(i));
        text = addRenderableWidget(new EditBox(font, x + 12, y + 103, 218, 19, Component.literal("Radio message")));
        text.setMaxLength(WalkieTalkie.LENGTH);
        text.setHint(Component.literal("Type a message..."));
        text.setValue(draft);
        send = addRenderableWidget(Button.builder(Component.literal("Send"), b -> transmit())
                .bounds(x + 166, y + 130, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(x + 12, y + 130, 51, 20).build());
        refresh();
        setInitialFocus(text);
    }

    private void command(String tail) {
        if (!radio().isEmpty() && minecraft.getConnection() != null)
            minecraft.getConnection().sendCommand("radio " + tail);
        setFocused(text);
    }

    private void refresh() {
        boolean on = WalkieTalkie.powered(radio());
        power.setMessage(Component.literal(on ? "Turn off" : "Turn on"));
        send.active = on && !text.getValue().isBlank() && !minecraft.player.getCooldowns().isOnCooldown(radio());
    }

    private void transmit() {
        refresh();
        if (!send.active) return;
        command("send " + WalkieTalkie.channel(radio()) + " " + text.getValue().strip());
        onClose();
    }

    @Override public void tick() {
        if (radio().isEmpty()) onClose();
        else refresh();
    }

    @Override public boolean keyPressed(KeyEvent key) {
        if (text.isFocused() && (key.input() == InputConstants.KEY_RETURN || key.input() == InputConstants.KEY_NUMPADENTER)) {
            transmit();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        var stack = radio();
        int ch = WalkieTalkie.channel(stack);
        boolean on = WalkieTalkie.powered(stack);
        panel(g, "base", x, y, WIDTH, HEIGHT);
        g.item(stack, x + 10, y + 6);
        g.text(font, title, x + 30, y + 10, INK, false);
        String tag = "Open text channel";
        g.text(font, tag, x + 230 - font.width(tag), y + 10, DIM, false);
        panel(g, "inner_screen", x + 11, y + 26, 148, 28);
        int lit = on ? MINT : 0xFFB6BEC3;
        g.text(font, "CH " + ch, x + 20, y + 36, lit, false);
        for (int i = 0; i < 4; i++)
            g.fill(x + 52 + i * 4, y + 45 - 3 * (i + 1), x + 55 + i * 4, y + 45, on ? lit : 0xFF495357);
        g.text(font, on ? "Listening" : "Power off", x + 79, y + 36, lit, false);
        g.text(font, on ? "Anyone on CH " + ch + " can read this." : "Pick a channel to start listening.",
                x + 12, y + 89, INK, false);
        String count = text.getValue().length() + " / " + WalkieTalkie.LENGTH;
        g.text(font, count, x + 155 - font.width(count), y + 136, DIM, false);
    }

    private final class DialButton extends Button {
        private final int number;
        DialButton(int channel) {
            super(WalkieTalkieScreen.this.x + 12 + 24 * (channel - 1) + (channel - 1) / 3,
                    WalkieTalkieScreen.this.y + 60, 22, 21, Component.literal("Channel " + channel),
                    b -> command("tune " + channel), DEFAULT_NARRATION);
            number = channel;
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int a = getX(), b = getY();
            boolean tuned = WalkieTalkie.channel(radio()) == number && WalkieTalkie.powered(radio());
            boolean hover = isHoveredOrFocused();
            g.fill(a, b, a + 22, b + 21, hover ? 0xFFFFFFFF : 0xFF2A363B);
            g.fill(a + 1, b + 1, a + 21, b + 20, tuned ? 0xFF347459 : 0xFF455158);
            g.fill(a + 1, b + 1, a + 21, b + 18, tuned ? MINT : hover ? 0xFF728B93 : 0xFF5A6D74);
            g.text(font, Integer.toString(number), a + 8, b + 6, tuned ? INK : 0xFFFFFFFF, false);
        }
    }
}
