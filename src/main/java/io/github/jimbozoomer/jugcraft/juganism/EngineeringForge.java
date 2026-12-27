package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** The two Engineering machines share factory sizes, JE connections and a stable inventory layout. */
public final class EngineeringForge extends FacingWorkshopBlock {
    public final boolean circuit;
    public final int lines, cells, tiers, capacity;
    public ExtendedMenuType<ForgeMenu, BlockPos> menu;
    static final int POWER = 4, SPEED = 5, ECONOMY = 6, MUFFLER = 7, FIRST = 8;
    static final Infusion[] FEEDS = {Infusion.REDSTONE, Infusion.DIAMOND, Infusion.OBSIDIAN};

    EngineeringForge(Properties properties, boolean circuit, int lines) {
        super(properties);
        this.circuit = circuit;
        this.lines = lines;
        cells = tiers = circuit ? 4 : 3;
        capacity = Math.max(80_000, 40_000 * lines);
    }
    public int reservoir(int index) { return !circuit ? 1_000 * lines : index == 0 ? 2_000 * lines : 64; }
    public int size() { return FIRST + 2 * lines; }
    public static int input(int line) { return FIRST + 2 * line; }
    public static int output(int line) { return input(line) + 1; }
    public ItemStack product(int tier) { return new ItemStack(ForgeRecipes.of(circuit).output(tier)); }

    int units(int cell, ItemStack stack) {
        if (cell < 0 || cell >= cells || stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return 0;
        if (circuit && cell > 0) return stack.is(ForgeRecipes.alloy(cell)) ? 1 : 0;
        return FEEDS[cell].value(stack);
    }
    boolean accepts(int slot, ItemStack stack) {
        if (slot < POWER) return units(slot, stack) > 0;
        return switch (slot) {
            case POWER -> stack.getItem() instanceof EnergyItems.Reservoir && Chargeable.energy(stack) > 0;
            case SPEED -> stack.is(Juganism.speedUpgrade);
            case ECONOMY -> stack.is(Juganism.energyUpgrade);
            case MUFFLER -> stack.is(Juganism.mufflingUpgrade);
            default -> slot < size() && (slot & 1) == 0 && ForgeRecipes.of(circuit).accepts(stack);
        };
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ForgeEntity(pos, state); }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                             @Nullable Orientation orientation, boolean moved) {
        if (level.getBlockEntity(pos) instanceof ForgeEntity unit) unit.wake();
    }
    @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBlockEntity(pos) instanceof ForgeEntity unit) unit.run(world);
    }

    static final class Portable extends BlockItem {
        Portable(EngineeringForge block, Properties props) { super(block, props.useBlockDescriptionPrefix().stacksTo(1)); }
        @Override public boolean canFitInsideContainerItems() { return false; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                               Consumer<Component> text, TooltipFlag flag) {
            var forge = (EngineeringForge)getBlock();
            text.accept(Component.literal(forge.circuit ? "Choose a circuit. Supply osmium, redstone and alloys."
                    : "Choose an alloy. Feed iron or an unfinished alloy."));
            text.accept(Component.literal(forge.lines + (forge.lines == 1 ? " line" : " lines") + "   100 JE/t per active line"));
            if (stack.has(Juganism.forgeSettings)) text.accept(Component.literal("Saved supplies and settings"));
            if (Chargeable.energy(stack) > 0)
                text.accept(Component.literal(String.format(Locale.ROOT, "%,d JE", Chargeable.energy(stack))));
        }
    }

    static ItemStack upgrade(CraftingInput input, ItemStack result) {
        long power = 0;
        for (ItemStack part : input.items()) {
            if (part.getItem() instanceof Portable) {
                result.copyFrom(DataComponents.CONTAINER, part);
                result.copyFrom(DataComponents.CUSTOM_NAME, part);
                result.copyFrom(Juganism.forgeSettings, part);
            } else if (!(part.getItem() instanceof EnergyItems.Cube)) continue;
            power += Math.clamp(Chargeable.energy(part), 0L, Integer.MAX_VALUE);
        }
        if (power > 0) result.set(JugcraftTools.ENERGY, power);
        return result;
    }
}
