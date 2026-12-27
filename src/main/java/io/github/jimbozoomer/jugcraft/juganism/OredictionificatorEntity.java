package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Store one preferred output per specific material tag. Recheck tag membership after a datapack reload. */
public final class OredictionificatorEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    public static final int FILTERS = 4;
    private static final Set<String> FORMS = Set.of("ingots", "ores", "dusts", "nuggets", "storage_blocks", "raw_materials");
    private static final int[] INPUT = {0}, OUTPUT = {1};
    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private final NonNullList<ItemStack> filters = NonNullList.withSize(FILTERS, ItemStack.EMPTY);

    OredictionificatorEntity(BlockPos pos, BlockState state) { super(Juganism.oreType, pos, state); }

    static @Nullable TagKey<Item> material(ItemStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty() || stack.getMaxStackSize() <= 1) return null;
        TagKey<Item> match = null;
        var tags = stack.typeHolder().tags().iterator();
        while (tags.hasNext()) {
            var tag = tags.next();
            var id = tag.location();
            if (!id.getNamespace().equals("c")) continue;
            String path = id.getPath();
            int slash = path.indexOf('/');
            if (slash < 1 || slash == path.length() - 1 || path.lastIndexOf('/') != slash
                    || !FORMS.contains(path.substring(0, slash))) continue;
            if (match != null) return null;
            match = tag;
        }
        return match;
    }

    static List<ItemStack> choices(ItemStack input) {
        var tag = material(input);
        if (tag == null) return List.of();
        var result = new ArrayList<ItemStack>();
        for (var item : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            var candidate = item.value().getDefaultInstance();
            if (tag.equals(material(candidate))) result.add(candidate);
        }
        return result;
    }
    ItemStack filter(int row) { return filters.get(row); }
    private int find(TagKey<Item> tag) {
        for (int i = 0; i < FILTERS; i++) if (tag.equals(material(filters.get(i)))) return i;
        return -1;
    }
    boolean configure(ItemStack output) {
        var tag = material(getItem(0));
        if (tag == null || !tag.equals(material(output))) return false;
        int index = find(tag);
        if (index == -1) index = filters.indexOf(ItemStack.EMPTY);
        if (index < 0) return false;
        filters.set(index, output.copyWithCount(1));
        setChanged();
        return true;
    }
    boolean clear(int index) {
        if (index < 0 || index >= FILTERS || filters.get(index).isEmpty()) return false;
        filters.set(index, ItemStack.EMPTY);
        setChanged();
        return true;
    }
    void wake() {
        if (level instanceof ServerLevel world && !isRemoved() && !getItem(0).isEmpty())
            world.scheduleTick(worldPosition, getBlockState().getBlock(), 2);
    }
    @Override public void setChanged() { super.setChanged(); wake(); }
    void convert() {
        if (!(level instanceof ServerLevel world) || isRemoved() || !JugcraftConfig.isFeatureEnabled("machines")
                || world.hasNeighborSignal(worldPosition)) return;
        var input = getItem(0);
        var tag = material(input);
        if (tag == null) return;
        int row = find(tag);
        if (row < 0) return;
        var result = filters.get(row);
        var current = getItem(1);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, result)) return;
        int moved = Math.min(input.getCount(), result.getMaxStackSize() - current.getCount());
        if (moved <= 0) return;
        items.set(1, result.copyWithCount(current.getCount() + moved));
        input.shrink(moved);
        super.setChanged();
    }

    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override protected Component getDefaultName() { return Juganism.oredictionificator.getName(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
    @Override public int getContainerSize() { return 2; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && material(stack) != null; }
    @Override public int[] getSlotsForFace(@Nullable Direction side) { return side == Direction.DOWN ? OUTPUT : INPUT; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        var tag = material(stack);
        return slot == 0 && side != Direction.DOWN && tag != null && find(tag) >= 0;
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 1 && side == Direction.DOWN;
    }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new OredictionificatorMenu(id, inventory, this);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        for (int i = 0; i < FILTERS; i++) if (!filters.get(i).isEmpty())
            out.store("preferred_" + i, Identifier.CODEC, BuiltInRegistries.ITEM.getKey(filters.get(i).getItem()));
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        for (int i = 0; i < FILTERS; i++)
            filters.set(i, in.read("preferred_" + i, Identifier.CODEC).flatMap(BuiltInRegistries.ITEM::getOptional)
                    .map(ItemStack::new).orElse(ItemStack.EMPTY));
    }
}
