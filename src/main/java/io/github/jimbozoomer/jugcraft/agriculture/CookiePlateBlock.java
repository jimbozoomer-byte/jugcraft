package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A three-cookie setting backed by the same persistent food display inventory as the kitchen plate. */
public final class CookiePlateBlock extends FoodDisplayBlock {
    public static final BooleanProperty WITH_MILK = BooleanProperty.create("with_milk");
    private static final float[][] CENTERS = {{5.65F,5.65F}, {10.6F,7.1F}, {6.8F,10.8F}};
    private static final VoxelShape UNPAIRED = Block.box(2,0,2,14,3.75,14);
    private final Map<Direction,VoxelShape> paired = new EnumMap<>(Direction.class);
    private static final Map<Identifier,Identifier> MODELS = Map.of(
            Identifier.withDefaultNamespace("cookie"), model("chocolate_chip"),
            Jugcraft.id("honey_cookie"), model("honey"), Jugcraft.id("sweet_berry_cookie"), model("sweet_berry"),
            Jugcraft.id("bat_wing_cookie"), model("bat_wing"), Jugcraft.id("gingerbread_cookie"), model("gingerbread"),
            Jugcraft.id("ecology_maple_cookie"), model("maple"), Jugcraft.id("pocket_holiday_cookie"), model("holiday"),
            Jugcraft.id("jugtania_mana_cookie"), model("mana"));
    private static CookiePlateBlock plate;
    private static Item prefilled;

    CookiePlateBlock(Properties properties) {
        super(FoodDisplay.PLATE, SoundEvents.DECORATED_POT_INSERT, properties);
        registerDefaultState(defaultBlockState().setValue(WITH_MILK, false));
        double[][] areas = {{4,0,0,16,3.75,12}, {0,0,10.5,5.5,7,16}};
        for (Direction facing : Direction.Plane.HORIZONTAL) paired.put(facing, LongDecorationBlock.shape(areas, facing));
    }

    static void register() {
        plate = (CookiePlateBlock) ChristmasFurnishings.registerBlock("assorted_cookie_plate", Blocks.CLAY,
                props -> new CookiePlateBlock(props.sound(SoundType.DECORATED_POT)));
        ((FabricBlockEntityType) JugcraftAgriculture.FOOD_DISPLAY_ENTITY).addValidBlock(plate);
        var itemKey = ResourceKey.create(Registries.ITEM, Jugcraft.id("chocolate_chip_cookie_plate"));
        prefilled = Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(plate, new Item.Properties().setId(itemKey)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.accept(prefilled));
    }

    private static Identifier model(String name) { return Jugcraft.id("plated_cookie/" + name); }

    public static @Nullable Identifier cookieModel(ItemStack stack) {
        return MODELS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static float x(int place, boolean milk) { return CENTERS[place][0] + (milk ? 2 : 0); }
    public static float z(int place, boolean milk) { return CENTERS[place][1] - (milk ? 2 : 0); }

    private static Item glass() { return BuiltInRegistries.ITEM.getValue(Jugcraft.id("santa_milk_glass")); }
    private static Block plainPlate() { return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("plate")); }

    @Override public int places() { return CENTERS.length; }
    @Override public boolean accepts(ItemStack stack) { return cookieModel(stack) != null; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WITH_MILK);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(WITH_MILK) ? paired.get(state.getValue(FACING)) : UNPAIRED;
    }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof ShowcaseBlockEntity shown ? shown.count() * 15 / places() : 0;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && stack.is(prefilled) && level.getBlockEntity(pos) instanceof ShowcaseBlockEntity shown) {
            serveChocolateChips(shown);
        }
    }

    private static void serveChocolateChips(ShowcaseBlockEntity shown) {
        for (int i = 0; i < shown.places(); i++) shown.put(i, new ItemStack(Items.COOKIE));
    }

    static boolean canStart(ItemStack held, ShowcaseBlockEntity shown) {
        return (cookieModel(held) != null || held.is(glass())) && (shown.get(0).isEmpty() || cookieModel(shown.get(0)) != null);
    }

    // Transfer the existing plate inventory and companion settings without spilling or reconstructing its items.
    private static @Nullable ShowcaseBlockEntity changeDish(Level level, BlockPos pos, ShowcaseBlockEntity old, BlockState target) {
        var registries = level.registryAccess();
        var saved = old.saveCustomOnly(registries);
        var replacement = new ShowcaseBlockEntity(JugcraftAgriculture.FOOD_DISPLAY_ENTITY, pos, target);
        replacement.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        old.restoreCompanionStock(List.of());
        if (!level.setBlockAndUpdate(pos, target)) {
            old.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
            return null;
        }
        level.setBlockEntity(replacement);
        replacement.companionChanged();
        return replacement;
    }

    static InteractionResult start(BlockState state, Level level, BlockPos pos, ShowcaseBlockEntity old,
                                  ItemStack held, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        boolean milk = held.is(glass());
        var target = plate.defaultBlockState().setValue(FACING, state.getValue(FACING)).setValue(WITH_MILK, milk);
        var shown = changeDish(level, pos, old, target);
        if (shown == null) return InteractionResult.FAIL;
        if (milk) return addedMilk(level, pos, player, held);
        return plate.useItemOn(held, target, level, pos, player, hand, hit);
    }

    static InteractionResult tryPlateOnGlass(ItemStack held, Level level, BlockPos pos, Player player) {
        if ((!held.is(prefilled) && !held.is(plainPlate().asItem())) || !player.mayBuild()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        var target = plate.defaultBlockState().setValue(FACING, player.getDirection().getOpposite()).setValue(WITH_MILK, true);
        if (!level.setBlockAndUpdate(pos, target)) return InteractionResult.FAIL;
        if (held.is(prefilled) && level.getBlockEntity(pos) instanceof ShowcaseBlockEntity shown) serveChocolateChips(shown);
        return addedMilk(level, pos, player, held);
    }

    private static InteractionResult addedMilk(Level level, BlockPos pos, Player player, ItemStack held) {
        held.consume(1, player);
        level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.45F, 1.3F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        return InteractionResult.SUCCESS;
    }

    private int nearest(ShowcaseBlockEntity shown, BlockState state, BlockPos pos, BlockHitResult hit, boolean empty) {
        var point = hit.getLocation();
        var local = ShowcaseBlockEntity.local(state.getValue(FACING), (point.x - pos.getX()) * 16, (point.z - pos.getZ()) * 16);
        boolean milk = state.getValue(WITH_MILK);
        int found = -1;
        double nearest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < places(); i++) {
            if (shown.get(i).isEmpty() != empty) continue;
            double dx = local[0] - x(i, milk), dz = local[1] - z(i, milk);
            double distance = dx * dx + dz * dz;
            if (distance < nearest) { found = i; nearest = distance; }
        }
        return found;
    }

    @Override protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (held.is(glass())) {
            if (state.getValue(WITH_MILK)) return InteractionResult.SUCCESS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!level.setBlockAndUpdate(pos, state.setValue(WITH_MILK, true))) return InteractionResult.FAIL;
            return addedMilk(level, pos, player, held);
        }
        if (held.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!accepts(held) || !(level.getBlockEntity(pos) instanceof ShowcaseBlockEntity shown)) return InteractionResult.PASS;
        int index = nearest(shown, state, pos, hit, true);
        return index < 0 ? InteractionResult.SUCCESS : shown.use(index, held, player, hand, this);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild() || !player.getMainHandItem().isEmpty() || !(level.getBlockEntity(pos) instanceof ShowcaseBlockEntity shown)) return InteractionResult.PASS;
        boolean milk = state.getValue(WITH_MILK);
        if (milk && (player.isSecondaryUseActive() || shown.count() == 0)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!level.setBlockAndUpdate(pos, state.setValue(WITH_MILK, false))) return InteractionResult.FAIL;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(glass()));
            level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.45F, 1.3F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            milk = false;
        } else {
            int index = nearest(shown, state, pos, hit, false);
            if (index < 0) return InteractionResult.PASS;
            var result = shown.use(index, ItemStack.EMPTY, player, InteractionHand.MAIN_HAND, this);
            if (level.isClientSide() || shown.count() > 0) return result;
        }
        if (!milk && shown.count() == 0) changeDish(level, pos, shown, plainPlate().defaultBlockState().setValue(FACING,state.getValue(FACING)));
        return InteractionResult.SUCCESS;
    }
}
