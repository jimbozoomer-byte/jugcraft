package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.jimbozoomer.jugcraft.test.MockPlayerChannels;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

public final class JuganismRadioGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    @GameTest(structure = ROOM)
    public void radioGridAndDialSurvivePowerCycle(GameTestHelper h) {
        var s = item("steel_ingot");
        var e = ItemStack.EMPTY;
        var radio = craft(h, e, e, item("osmium_ingot"), s, item("basic_circuit"), s, e, s, e);
        h.assertTrue(radio.getItem() instanceof WalkieTalkie && radio.getMaxStackSize() == 1, "Unstackable radio");
        h.assertTrue(!WalkieTalkie.powered(radio) && WalkieTalkie.channel(radio) == 1, "Off from factory");
        var player = TestPlayers.survivor(h);
        player.setItemInHand(InteractionHand.OFF_HAND, radio);
        for (int ch = 1; ch <= 9; ch++) {
            h.assertTrue(command(player, "tune " + ch) == 1 && WalkieTalkie.listening(player, ch), "Offhand " + ch);
        }
        h.assertTrue(command(player, "tune 10") == 0 && command(player, "tune 0") == 0, "Reject invalid channels");
        player.setShiftKeyDown(true);
        radio.use(h.getLevel(), player, InteractionHand.OFF_HAND);
        h.assertTrue(!WalkieTalkie.listening(player, 9) && WalkieTalkie.channel(radio.copy()) == 9, "Retain channel");
        radio.use(h.getLevel(), player, InteractionHand.OFF_HAND);
        h.assertTrue(WalkieTalkie.listening(player, 9), "Sneak-use toggles");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void noTransmissionWithoutMatchingHeldRadio(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var radio = item("walkie_talkie");
        WalkieTalkie.tune(radio, 4, true);
        player.getInventory().setItem(35, radio);
        h.assertTrue(WalkieTalkie.listening(player, 4) && !WalkieTalkie.listening(player, 3), "Inventory reception");
        h.assertTrue(command(player, "say Hello") == 0 && command(player, "tune 5") == 0, "Must hold radio");
        var second = item("walkie_talkie");
        player.setItemInHand(InteractionHand.MAIN_HAND, second);
        h.assertTrue(command(player, "send 4 Hello") == 0, "No sending while off");
        command(player, "tune 6");
        h.assertTrue(command(player, "send 4 Hello") == 0 && command(player, "say " + "a".repeat(201)) == 0,
                "Reject stale channel or overlong message");
        h.assertTrue(WalkieTalkie.channel(radio) == 4 && WalkieTalkie.channel(second) == 6, "Independent dials");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void radioDeliversOncePerListenerAndNeverToGlobalChat(GameTestHelper h) {
        var sender = TestPlayers.survivor(h);
        var tuned = TestPlayers.survivor(h);
        var other = TestPlayers.survivor(h);
        sender.setItemInHand(InteractionHand.MAIN_HAND, item("walkie_talkie"));
        command(sender, "tune 7");
        var radio = sender.getMainHandItem().copy();
        tuned.getInventory().setItem(28, radio);
        tuned.setItemInHand(InteractionHand.OFF_HAND, radio.copy());
        other.getInventory().setItem(18, radio.copy());
        WalkieTalkie.tune(other.getInventory().getItem(18), 7, false);
        var wrong = radio.copy();
        WalkieTalkie.tune(wrong, 8, true);
        other.setItemInHand(InteractionHand.MAIN_HAND, wrong);
        h.assertTrue(command(sender, "send 7 Field check") == 1, "Transmit current channel");
        h.assertTrue(command(sender, "say Again") == 0, "Rate limit");
        h.assertTrue(packets(sender) == 1 && packets(tuned) == 1 && packets(other) == 0,
                "Only sender and tuned receiver hear CH 7. Got " + packets(sender) + "/" + packets(tuned) + "/" + packets(other));
        h.succeed();
    }

    private static long packets(ServerPlayer player) {
        return MockPlayerChannels.pendingPackets(player).stream().filter(p ->
                p instanceof ClientboundDisguisedChatPacket d && d.chatType().name().getString().startsWith("CH 7 ")
                || p instanceof ClientboundPlayerChatPacket c && c.chatType().name().getString().startsWith("CH 7 ")).count();
    }

    private static int command(ServerPlayer player, String text) {
        try {
            return player.level().getServer().getCommands().getDispatcher()
                    .execute("radio " + text, player.createCommandSourceStack());
        } catch (CommandSyntaxException ex) {
            return 0;
        }
    }
}
