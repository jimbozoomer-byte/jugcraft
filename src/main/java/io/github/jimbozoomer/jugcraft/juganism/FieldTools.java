package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;

final class FieldTools {
    private FieldTools() {}

    static void register() { UseBlockCallback.EVENT.register(FieldTools::inspect); }

    static InteractionResult inspect(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        var tool = player.getItemInHand(hand);
        var item = tool.getItem();
        boolean ports = item instanceof Transport.Configurator;
        if (!ports && !(item instanceof ConfigurationCard || item instanceof Reader || item instanceof Dictionary))
            return InteractionResult.PASS;
        var pos = hit.getBlockPos();
        if (!JugcraftConfig.isFeatureEnabled("machines") || !level.hasChunkAt(pos) || player.isSpectator())
            return InteractionResult.FAIL;
        var state = level.getBlockState(pos);
        if (ports && !(state.getBlock() instanceof WorkshopBlock || state.getBlock() instanceof BinBlock)) return InteractionResult.PASS;
        if (state.getBlock() instanceof PlantingBlock
                && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)
                == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
                && (ports || item instanceof ConfigurationCard)) {
            if (level instanceof ServerLevel server && (!ClaimTransfers.allowed(server, pos, pos.below())
                    || !Juganism.canModify(player, level, pos, hit.getDirection(), tool))) return InteractionResult.FAIL;
            pos = pos.below();
            if (!level.getBlockState(pos).is(state.getBlock())) return InteractionResult.FAIL;
        }
        if (item instanceof Reader && state.getBlock() instanceof EnergyCubeBlock && !player.isShiftKeyDown())
            return InteractionResult.PASS; // normal cube interaction charges the reader
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!player.isWithinBlockInteractionRange(pos, 1.0)) return InteractionResult.FAIL;
        if (item instanceof Dictionary) {
            server.sendSystemMessage(describe(BuiltInRegistries.BLOCK.getKey(state.getBlock()), state.typeHolder()));
            return InteractionResult.SUCCESS;
        }
        var entity = level.getBlockEntity(pos);
        if (!Juganism.canModify(player, level, pos, hit.getDirection(), tool)
                || entity instanceof BaseContainerBlockEntity block && (!block.canOpen(player) || !block.stillValid(player)))
            return InteractionResult.FAIL;
        if (ports && entity instanceof BinEntity bin) {
            server.sendOverlayMessage(Component.literal(bin.toggleLock()));
        } else if (ports) {
            if (!(entity instanceof WorkshopEntity machine)) return InteractionResult.FAIL;
            ConfiguratorMenu.open(server, hand, machine, hit.getDirection());
        } else if (item instanceof ConfigurationCard) {
            server.sendOverlayMessage(Component.literal(ConfigurationCard.configure(tool, entity, player.isShiftKeyDown())));
        } else if (!player.hasInfiniteMaterials() && Chargeable.energy(tool) < Reader.COST) {
            server.sendOverlayMessage(Component.literal("Charge on an Energy Cube first. Each reading costs 400 JE."));
        } else {
            String report = NetworkReader.read(server.level(), pos, state, hit.getDirection());
            if (report == null) {
                String hint = entity instanceof WorkshopEntity machine && !machine.ports.energy(hit.getDirection())
                        ? NetworkReader.closedPort(pos, hit.getDirection())
                        : "Choose a transmission line or a powered face.";
                server.sendOverlayMessage(Component.literal(hint));
            } else {
                if (!player.hasInfiniteMaterials()) Chargeable.drain(tool, Reader.COST);
                server.sendSystemMessage(state.getBlock().getName().copy().append("   ").append(report));
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static Component describe(Identifier id, Holder<?> holder) {
        var names = holder.tags().map(t -> "#" + t.location()).sorted().toList();
        String tags = names.isEmpty() ? "No tags" : names.stream().limit(16).collect(Collectors.joining(", "));
        return Component.literal(id + "   " + tags + (names.size() > 16 ? "  +" + (names.size() - 16) + " more" : ""));
    }

    static final class Dictionary extends Item {
        Dictionary(Properties properties) { super(properties.stacksTo(1)); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!JugcraftConfig.isFeatureEnabled("machines")) return InteractionResult.PASS;
            var sample = hand == InteractionHand.MAIN_HAND ? player.getOffhandItem() : player.getMainHandItem();
            if (player instanceof ServerPlayer server) {
                if (sample.isEmpty()) server.sendOverlayMessage(Component.literal("Hold a sample in your other hand."));
                else server.sendSystemMessage(describe(BuiltInRegistries.ITEM.getKey(sample.getItem()), sample.typeHolder()));
            }
            return InteractionResult.SUCCESS;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.literal("Use on a block to look up its ID and tags."));
            tooltip.accept(Component.literal("Use in air to look up the item in your other hand."));
        }
    }

    static final class Reader extends Item implements EnergyItems.Reservoir {
        private static final int COST = 400;
        Reader(Properties properties) { super(properties.stacksTo(1)); }
        @Override public long baseCapacity() { return 60_000; }
        @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
        @Override public int getBarWidth(ItemStack stack) { return width(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0x42e5b1; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            tooltip.accept(Component.literal("Check line speeds or power ports for 400 JE."));
            tooltip.accept(Component.literal("Read a cable to find sources, receivers and closed ports."));
            tooltip.accept(Component.literal("Use on a cube to charge. Sneak-use to inspect."));
        }
    }
}
