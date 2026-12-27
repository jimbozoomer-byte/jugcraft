package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class FormulaEntity extends FluidWorkshopEntity {
    public static final int CARD = 2, GRID = 3, STOCK = 12, OUT = 30, END = 36;
    public static final int POWER = 100, DURATION = 40, FULL = 1000000;
    private static final int[] INPUTS = IntStream.range(STOCK, OUT).toArray();
    private static final int[] OUTPUTS = IntStream.range(OUT, END).toArray();
    private final int[] take = new int[OUT];
    private final ItemStack[] staged = new ItemStack[END - OUT];
    private @Nullable CraftingFormula current;
    private CraftingFormula.@Nullable Job job;
    private @Nullable List<ItemStack> products;
    private int generation = -1, progress;
    private boolean auto, once, stockControl;
    private ItemStack[] reserved = new ItemStack[0];
    private Status status = Status.NO_CARD;

    public enum Status {
        NO_CARD, BLANK, BAD_RECIPE, READY, RUNNING, NO_POWER, MISSING, WRONG_GRID, FULL_OUTPUT, PAUSED, DISABLED
    }

    FormulaEntity(BlockPos pos, BlockState state) {
        super(Juganism.formulaType, pos, state, 40000, POWER, END);
    }

    @Override public int[] getSlotsForFace(@Nullable Direction side) {
        return side == Direction.DOWN ? OUTPUTS : INPUTS;
    }
    // Repeat the occupied recipe cells in reading order. Only whole groups fit, so
    // a large delivery of one ingredient cannot take another ingredient's space.
    static ItemStack[] reservations(CraftingFormula pattern) {
        ItemStack[] cells = new ItemStack[OUT - STOCK];
        int size = 0;
        for (int i = 0; i < STOCK - GRID; i++) {
            var sample = pattern.sample(i);
            if (!sample.isEmpty()) cells[size++] = sample;
        }
        int used = size == 0 ? 0 : cells.length / size * size;
        for (int i = size; i < used; i++) cells[i] = cells[i % size];
        Arrays.fill(cells, used, cells.length, ItemStack.EMPTY);
        return cells;
    }

    // A pipe can query us between a card change (or recipe reload) and the next tick.
    // Reject that request rather than authorizing it with the previous recipe.
    private boolean stockReady() {
        var card = getItem(CARD);
        return job != null && generation == Juganism.recipeGeneration && current != null
                && card.is(Juganism.craftingFormula) && card.getCount() == 1
                && current.equals(card.get(Juganism.formulaData));
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < STOCK || slot >= OUT || stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return false;
        return !stockControl || stockReady() && ItemStack.isSameItemSameComponents(stack, reserved[slot - STOCK]);
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= OUT && slot < END && side == Direction.DOWN;
    }

    private void select(ServerLevel level) {
        var card = getItem(CARD);
        var pattern = card.is(Juganism.craftingFormula) ? card.get(Juganism.formulaData) : null;
        if (!java.util.Objects.equals(current, pattern)) {
            auto = once = false;
            progress = 0;
            generation = -1;
            current = pattern;
            setChanged();
        }
        if (generation != Juganism.recipeGeneration) {
            generation = Juganism.recipeGeneration;
            job = pattern == null ? null : pattern.resolve(level);
            if (job != null) reserved = reservations(pattern);
            products = null;
        }
    }

    boolean control(int command) {
        if (!(level instanceof ServerLevel server) || !JugcraftConfig.isFeatureEnabled("machines")) return false;
        if (command == FormulaMenu.STOCK_CONTROL) {
            stockControl = !stockControl;
            setChanged();
            return true;
        }
        var card = getItem(CARD);
        if (!card.is(Juganism.craftingFormula) || card.getCount() != 1) return false;
        select(server);
        switch (command) {
            case FormulaMenu.RECORD -> {
                if (current != null) return false;
                var samples = new ArrayList<ItemStack>(9);
                for (int i = GRID; i < STOCK; i++) samples.add(getItem(i).copyWithCount(1));
                var pattern = CraftingFormula.record(server, samples);
                if (pattern == null) {
                    status = Status.BAD_RECIPE;
                    return false;
                }
                card.set(Juganism.formulaData, pattern);
                select(server);
            }
            case FormulaMenu.ERASE -> {
                if (current == null) return false;
                card.remove(Juganism.formulaData);
                select(server);
            }
            case FormulaMenu.ONCE -> {
                if (job == null || auto) return false;
                once = !once;
            }
            case FormulaMenu.AUTO -> {
                if (job == null) return false;
                auto = !auto;
                once = false;
            }
            default -> { return false; }
        }
        setChanged();
        return true;
    }

    void tick(ServerLevel level, BlockState state) {
        select(level);
        if (!JugcraftConfig.isFeatureEnabled("machines")) status = Status.DISABLED;
        else if (!getItem(CARD).is(Juganism.craftingFormula)) status = Status.NO_CARD;
        else if (current == null) {
            if (status != Status.BAD_RECIPE) status = Status.BLANK;
        } else if (job == null) status = Status.BAD_RECIPE;
        else if (!once && !auto) status = Status.READY;
        else if (level.hasNeighborSignal(worldPosition)) status = Status.PAUSED;
        else status = craft(job);
        boolean lit = status == Status.RUNNING;
        if (state.getValue(LIT) != lit) level.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    private Status craft(CraftingFormula.Job work) {
        // The grid holds real items. Prefer them, then reserve repeated inputs separately from stock.
        Arrays.fill(take, 0);
        for (int i = GRID; i < STOCK; i++) {
            var expected = work.inputs().get(i - GRID);
            var at = getItem(i);
            if (!at.isEmpty()) {
                if (!ItemStack.isSameItemSameComponents(at, expected)) return Status.WRONG_GRID;
                take[i] = 1;
            } else if (!expected.isEmpty()) {
                int k = STOCK;
                // Older or mismatched supplies stay in place for the player to retrieve.
                while (k < OUT && (take[k] >= getItem(k).getCount()
                        || stockControl && !ItemStack.isSameItemSameComponents(expected, reserved[k - STOCK])
                        || !ItemStack.isSameItemSameComponents(expected, getItem(k)))) k++;
                if (k == OUT) return Status.MISSING;
                take[k]++;
            }
        }
        if (products == null) {
            var input = CraftingInput.of(3, 3, work.inputs().stream().map(ItemStack::copy).toList());
            var result = work.recipe().assemble(input);
            if (result.isEmpty()) return Status.BAD_RECIPE;
            var returns = new ArrayList<ItemStack>();
            returns.add(result);
            for (var item : work.recipe().getRemainingItems(input)) if (!item.isEmpty()) returns.add(item);
            products = returns;
        }
        for (int k = 0; k < staged.length; k++) staged[k] = getItem(OUT + k);
        for (var item : products) if (!stage(item)) return Status.FULL_OUTPUT;
        var rates = WorkshopUpgrades.rates(getItem(0), getItem(1));
        int cost = rates.usage(POWER);
        if (energy.getAmount() < cost) return Status.NO_POWER;
        energy.setAmount(energy.getAmount() - cost);
        progress += Math.ceilDiv(FULL, rates.ticks(DURATION));
        if (progress >= FULL) {
            // Publish the result and every crafting remainder together on the server thread.
            for (int i = GRID; i < OUT; i++) if (take[i] != 0) getItem(i).shrink(take[i]);
            for (int i = 0; i < staged.length; i++) getItems().set(OUT + i, staged[i]);
            products = null;
            progress = 0;
            once = false;
        }
        setChanged();
        return Status.RUNNING;
    }

    private boolean stage(ItemStack product) {
        int count = product.getCount();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < staged.length; i++) {
                var before = staged[i];
                if (pass == 0 ? !ItemStack.isSameItemSameComponents(before, product) : !before.isEmpty()) continue;
                int moved = Math.min(count, getMaxStackSize(product) - before.getCount());
                if (moved <= 0) continue;
                staged[i] = product.copyWithCount(before.getCount() + moved);
                count -= moved;
                if (count == 0) return true;
            }
        }
        return false;
    }

    int field(int i) {
        return switch (i) {
            case 0 -> status.ordinal();
            case 1 -> auto ? 2 : once ? 1 : 0;
            case 2 -> progress / 100;
            case 3 -> (int)energy.getAmount() & 65535;
            case 4 -> (int)(energy.getAmount() >>> 16);
            case 5 -> !stockControl ? 0 : stockReady() ? 2 : 1;
            default -> 0;
        };
    }
    @Override protected AbstractContainerMenu createMenu(int sync, Inventory player) {
        return new FormulaMenu(sync, player, this);
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (stockControl) out.putBoolean("stock_control", true);
        if (current != null && (progress > 0 || once || auto)) {
            out.store("working", CraftingFormula.CODEC, current);
            out.putInt("work", progress);
            out.putBoolean("automatic", auto);
            out.putBoolean("once", once);
        }
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        stockControl = in.getBooleanOr("stock_control", false);
        current = in.read("working", CraftingFormula.CODEC).orElse(null);
        progress = current == null ? 0 : Math.clamp(in.getIntOr("work", 0), 0, FULL - 1);
        auto = current != null && in.getBooleanOr("automatic", false);
        once = current != null && !auto && in.getBooleanOr("once", false);
        generation = -1;
        job = null;
        products = null;
    }
}
