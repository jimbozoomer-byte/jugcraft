package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** One dial per device. A radio only inspects inventories when someone transmits. */
public final class WalkieTalkie extends Item {
    public static final int CHANNELS = 9;
    public static final int LENGTH = 200;
    public static Consumer<InteractionHand> open = hand -> {};

    WalkieTalkie(Properties properties) { super(properties.stacksTo(1)); }

    public static boolean powered(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return stack.getItem() instanceof WalkieTalkie && data != null && Boolean.TRUE.equals(data.getBoolean(0));
    }

    public static int channel(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        Float number = data == null ? null : data.getFloat(0);
        return number != null && number >= 1 && number <= CHANNELS ? number.intValue() : 1;
    }

    static void tune(ItemStack stack, int channel, boolean on) {
        if (!(stack.getItem() instanceof WalkieTalkie) || channel < 1 || channel > CHANNELS) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
                List.of((float) channel), List.of(on), List.of(), List.of()));
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal((powered(stack) ? "Listening" : "Off") + "  /  Channel " + channel(stack))
                .withStyle(powered(stack) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        lines.accept(Component.literal("Use to tune or send text. Sneak-use to switch power."));
        lines.accept(Component.literal("Open channels. Carry a powered radio to listen.").withStyle(ChatFormatting.GRAY));
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!enabled(player)) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                var stack = player.getItemInHand(hand);
                tune(stack, channel(stack), !powered(stack));
                player.sendOverlayMessage(Component.literal("Radio " + (powered(stack) ? "on" : "off")
                        + "  /  Channel " + channel(stack)));
            }
        } else if (level.isClientSide()) open.accept(hand);
        return InteractionResult.SUCCESS;
    }

    private static boolean enabled(Player player) {
        return JugcraftConfig.isFeatureEnabled("machines") && player.isAlive() && !player.isSpectator();
    }

    static ItemStack held(Player player) {
        if (!enabled(player)) return ItemStack.EMPTY;
        if (player.getMainHandItem().getItem() instanceof WalkieTalkie) return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof WalkieTalkie) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    static boolean listening(Player player, int channel) {
        if (!enabled(player)) return false;
        if (matches(player.getOffhandItem(), channel)) return true;
        var inventory = player.getInventory();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (matches(inventory.getItem(i), channel)) return true;
        }
        return false;
    }

    private static boolean matches(ItemStack stack, int channel) {
        return stack.getItem() instanceof WalkieTalkie && powered(stack) && channel(stack) == channel;
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((commands, access, environment) ->
                commands.register(literal("radio")
                        .requires(src -> src.isPlayer() && JugcraftConfig.isFeatureEnabled("machines"))
                        .then(literal("on").executes(c -> dial(c, 0, true)))
                        .then(literal("off").executes(c -> dial(c, 0, false)))
                        .then(literal("tune").then(argument("channel", IntegerArgumentType.integer(1, CHANNELS))
                                .executes(c -> dial(c, IntegerArgumentType.getInteger(c, "channel"), true))))
                        .then(literal("say").then(argument("message", MessageArgument.message())
                                .executes(c -> send(c, 0))))
                        .then(literal("send").then(argument("channel", IntegerArgumentType.integer(1, CHANNELS))
                                .then(argument("message", MessageArgument.message())
                                        .executes(c -> send(c, IntegerArgumentType.getInteger(c, "channel"))))))));
    }

    private static int dial(CommandContext<CommandSourceStack> context, int number, boolean on)
            throws CommandSyntaxException {
        var player = context.getSource().getPlayerOrException();
        var radio = held(player);
        if (radio.isEmpty()) return fail(player, "Hold a Walkie-Talkie to tune it.");
        tune(radio, number == 0 ? channel(radio) : number, on);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return 1;
    }

    private static int send(CommandContext<CommandSourceStack> context, int requested) throws CommandSyntaxException {
        var source = context.getSource();
        var player = source.getPlayerOrException();
        var radio = held(player);
        if (!powered(radio)) return fail(player, "Hold a powered Walkie-Talkie to transmit.");
        int number = channel(radio);
        if (requested != 0 && requested != number) return fail(player, "Channel changed. Check your dial.");
        if (player.getCooldowns().isOnCooldown(radio)) return fail(player, "Wait a moment before transmitting.");
        String text = context.getArgument("message", MessageArgument.Message.class).text();
        if (text.isBlank() || text.length() > LENGTH) return fail(player, "Send 1 to " + LENGTH + " characters.");
        player.getCooldowns().addCooldown(radio, 10);
        MessageArgument.resolveChatMessage(context, "message", message -> deliver(source, player, number, message));
        return 1;
    }

    private static int fail(ServerPlayer player, String reason) {
        player.sendSystemMessage(Component.literal(reason).withStyle(ChatFormatting.RED));
        return 0;
    }

    // Recheck after asynchronous filtering. Never redirect radio text to global chat.
    private static void deliver(CommandSourceStack source, ServerPlayer player, int number, PlayerChatMessage message) {
        if (!matches(held(player), number)) return;
        var name = Component.literal("CH " + number + " ").withStyle(ChatFormatting.AQUA)
                .append(player.getDisplayName().copy().withStyle(ChatFormatting.WHITE));
        var type = ChatType.bind(ChatType.CHAT, player.registryAccess(), name);
        if (!ServerMessageEvents.ALLOW_COMMAND_MESSAGE.invoker().allowCommandMessage(message, source, type)) return;
        ServerMessageEvents.COMMAND_MESSAGE.invoker().onCommandMessage(message, source, type);
        var outgoing = OutgoingChatMessage.create(message);
        for (var listener : source.getServer().getPlayerList().getPlayers()) {
            if (listening(listener, number)) {
                listener.sendChatMessage(outgoing, player.shouldFilterMessageTo(listener), type);
            }
        }
    }
}
