package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

final class ConnectorItem extends Item {
    ConnectorItem(Properties props) { super(props.stacksTo(1)); }

    static Line mode(ItemStack tool) {
        var model = tool.get(DataComponents.CUSTOM_MODEL_DATA);
        int id = model == null || model.floats().isEmpty() ? 0 : model.floats().getFirst().intValue();
        return id >= 0 && id < TransmissionEntity.LINES.length ? TransmissionEntity.LINES[id] : Line.ENERGY;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isSpectator() || !JugcraftConfig.isFeatureEnabled("machines")) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer server) {
            var tool = player.getItemInHand(hand);
            if (player.isShiftKeyDown()) {
                tool.remove(Juganism.connectorSource);
                server.sendOverlayMessage(Component.literal("Connector cleared. Existing links kept."));
            } else {
                int next = (mode(tool).ordinal() + 1) % TransmissionEntity.LINES.length;
                tool.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float)next), List.of(), List.of(), List.of()));
                server.sendOverlayMessage(Component.literal(TransmissionMenu.name(mode(tool)) + " mode"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    static InteractionResult connect(Player actor, Level level, InteractionHand hand, BlockHitResult hit) {
        var tool = actor.getItemInHand(hand);
        if (!(tool.getItem() instanceof ConnectorItem)) return InteractionResult.PASS;
        var pos = hit.getBlockPos();
        if (!JugcraftConfig.isFeatureEnabled("machines") || actor.isSpectator() || !level.hasChunkAt(pos))
            return InteractionResult.FAIL;
        if (!(actor instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!player.isWithinBlockInteractionRange(pos, 1.0) || !Juganism.canModify(player, level, pos, hit.getDirection(), tool))
            return InteractionResult.FAIL;
        var state = level.getBlockState(pos);
        var source = tool.get(Juganism.connectorSource);
        var line = mode(tool);
        String message;
        if (state.is(Juganism.transmissionStation)) {
            var base = pos.below(state.getValue(WirelessBlock.PART));
            if (level.getBlockEntity(base) instanceof TransmissionEntity unit && unit.assign(player)) {
                tool.set(Juganism.connectorSource, GlobalPos.of(level.dimension(), base.immutable()));
                message = TransmissionMenu.name(line) + " from " + base.toShortString() + ". Click an input face.";
            } else message = "Only the owner can link this station.";
        } else if (source == null) message = "Click a Wireless Transmission Station first.";
        else if (!source.dimension().equals(level.dimension())) message = "Choose a station in this dimension.";
        else if (!level.hasChunkAt(source.pos())) message = "Station unloaded. Move closer.";
        else if (!(level.getBlockEntity(source.pos()) instanceof TransmissionEntity unit))
            message = "Station missing. Select a new one.";
        else {
            String target = state.getBlock().getName().getString() + " (" + hit.getDirection().getName() + ")";
            message = switch (unit.toggle(player, line, pos, hit.getDirection())) {
                case LINKED -> TransmissionMenu.name(line) + " linked to " + target
                        + (unit.route(line).rate == 0 ? ". Set a rate at the station." : "");
                case REMOVED -> TransmissionMenu.name(line) + " disconnected from " + target;
                case DENIED -> "Check ownership and land permissions at both ends.";
                case NO_PORT -> "No " + TransmissionMenu.name(line) + " input on this face.";
                case FULL -> "All 16 links in this mode are in use.";
                case SELF -> "Choose a machine input.";
            };
        }
        player.sendOverlayMessage(Component.literal(message));
        return InteractionResult.SUCCESS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        var source = stack.get(Juganism.connectorSource);
        tooltip.accept(Component.literal(TransmissionMenu.name(mode(stack)) + " mode. Use in air to change."));
        if (source == null) tooltip.accept(Component.literal("Click the station, then a machine input."));
        else {
            tooltip.accept(Component.literal("From " + source.pos().toShortString() + " in " + source.dimension().identifier().getPath()));
            tooltip.accept(Component.literal("Repeat to unlink. Sneak-use in air to clear the selection."));
        }
    }
}
