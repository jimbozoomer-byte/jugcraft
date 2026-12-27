package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;

/** No remote endpoint is saved as an authority. Last is just an address for a fresh search. */
final class JumpItem extends Item implements Chargeable {
    record Memory(GlobalPos at, int channel) {
        static final Codec<Memory> CODEC = RecordCodecBuilder.create(i -> i.group(
                GlobalPos.CODEC.fieldOf("at").forGetter(Memory::at),
                Codec.intRange(-1, 15).fieldOf("channel").forGetter(Memory::channel)
        ).apply(i, Memory::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Memory> STREAM = StreamCodec.composite(
                GlobalPos.STREAM_CODEC, Memory::at, ByteBufCodecs.VAR_INT, Memory::channel, Memory::new);
    }

    JumpItem(Properties properties) { super(properties.stacksTo(1)); }
    @Override public long baseCapacity() { return 1_000_000_000L; }
    @Override public long chargeLimit() { return 5_000_000L; }
    @Override public boolean acceptsCapacityModules() { return false; }
    @Override public long capacityFor(ItemStack stack) { return baseCapacity(); }
    @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return Math.clamp(Math.round(13.0 * Chargeable.energy(stack) / baseCapacity()), 0, 13); }
    @Override public int getBarColor(ItemStack stack) { return 0x57d4ca; }

    static boolean accepts(CraftingInput input) {
        for (var stack : input.items()) {
            if (stack.is(Juganism.portableTeleporter)) {
                if (stack.getOrDefault(JugcraftTools.CAPACITY, 0) != 0
                        || Chargeable.energy(stack) < 0 || Chargeable.energy(stack) > 1_000_000_000) return false;
            } else if (!stack.isEmpty() && (Chargeable.energy(stack) > 0 || stack.has(DataComponents.CONTAINER))) return false;
        }
        return true;
    }
    static ItemStack upgrade(CraftingInput input, ItemStack output) {
        if (!accepts(input)) return ItemStack.EMPTY;
        for (var stack : input.items()) if (stack.is(Juganism.portableTeleporter)) {
            if (Chargeable.energy(stack) > 0) Chargeable.setEnergy(output, Chargeable.energy(stack));
            if (stack.has(Juganism.teleporterFrequency)) output.set(Juganism.teleporterFrequency, stack.get(Juganism.teleporterFrequency));
            if (stack.has(DataComponents.CUSTOM_NAME)) output.set(DataComponents.CUSTOM_NAME, stack.get(DataComponents.CUSTOM_NAME));
            return output;
        }
        return ItemStack.EMPTY;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!JugcraftConfig.isFeatureEnabled("machines") || player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            int mode = hand == InteractionHand.MAIN_HAND ? 1 : 2;
            server.openMenu(new ExtendedMenuProvider<Integer>() {
                @Override public Component getDisplayName() { return getName(player.getItemInHand(hand)); }
                @Override public Integer getScreenOpeningData(ServerPlayer p) { return mode; }
                @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                    return new JumpMenu(id, inventory, mode);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal(String.format(Locale.ROOT, "%,d / 1,000,000,000 JE", Chargeable.energy(stack))));
        var memory = stack.get(Juganism.jumpMemory);
        if (memory != null) lines.accept(Component.literal(memory.channel >= 0 ? "Last gate   F" + (memory.channel + 1)
                : "Last   " + memory.at.dimension().identifier().getPath() + "   " + memory.at.pos().toShortString()));
        lines.accept(Component.literal("Check a gate, coordinates or a random landing."));
    }
}
