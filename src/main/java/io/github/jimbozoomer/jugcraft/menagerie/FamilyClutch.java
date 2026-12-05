package io.github.jimbozoomer.jugcraft.menagerie;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.sky.StarManger;
import io.github.jimbozoomer.jugcraft.lineage.Line;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Only a bred egg has a family. Plain stacked eggs still hatch independently as before. */
final class FamilyClutch extends BlockEntity {
    private static BlockEntityType<FamilyClutch> type;
    private static final String KEY = "jugcraft_clutch";
    private record Family(Line line, int variant, Optional<UUID> owner) {
        static final Codec<Family> CODEC = RecordCodecBuilder.create(i -> i.group(
                Line.CODEC.fieldOf("line").forGetter(Family::line),
                Codec.INT.fieldOf("variant").forGetter(Family::variant),
                UUIDUtil.CODEC.optionalFieldOf("keeper").forGetter(Family::owner)
        ).apply(i, Family::new));
    }
    private Family family;
    private boolean single;

    static void register() {
        var blocks = Menagerie.BLOCKS;
        type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("family_clutch"),
                FabricBlockEntityTypeBuilder.create(FamilyClutch::new, blocks.get("wildlife_ostrich_egg"),
                        blocks.get("wildlife_tortoise_egg"), blocks.get("wildlife_snail_eggs")).build());
    }

    FamilyClutch(BlockPos pos, BlockState state) { super(type, pos, state); }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (family != null) out.store(KEY, Family.CODEC, family);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        family = in.read(KEY, Family.CODEC).orElse(null);
        single = family != null || in.getBooleanOr("single", false);
    }

    // Clients need to predict stacking. Keep the actual family on the server.
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
        var tag = new CompoundTag();
        tag.putBoolean("single", single);
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void assign(Family value) {
        family = value;
        single = true;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    static void lay(ServerLevel level, BlockPos pos, MenagerieAnimal a, MenagerieAnimal b) {
        if (!(level.getBlockEntity(pos) instanceof FamilyClutch clutch) || !Lineage.enabled()
                || !Lineage.bred(a) || !Lineage.bred(b)) return;
        UUID keeper = a.owner();
        var random = level.getRandom();
        clutch.assign(new Family(Lineage.lay(a, b, random), random.nextBoolean() ? a.variant() : b.variant(),
                keeper != null && keeper.equals(b.owner()) ? Optional.of(keeper) : Optional.empty()));
    }

    static boolean mayStack(BlockPlaceContext context) {
        if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof FamilyClutch nest && nest.single) return false;
        var tag = context.getItemInHand().get(DataComponents.CUSTOM_DATA);
        return tag == null || !tag.copyTag().contains(KEY);
    }

    static void placed(Level level, BlockPos pos, ItemStack stack) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof FamilyClutch nest) {
            var data = stack.get(DataComponents.CUSTOM_DATA);
            if (data != null) data.copyTag().read(KEY, Family.CODEC).ifPresent(nest::assign);
        }
    }

    /** Preserve the original loot conditions, including Silk Touch. Transfer to at most one dropped egg. */
    static List<ItemStack> drops(LootParams.Builder params, List<ItemStack> drops) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FamilyClutch nest && nest.family != null) {
            for (var stack : drops) if (stack.is(nest.getBlockState().getBlock().asItem())) {
                CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.store(KEY, Family.CODEC, nest.family));
                stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Family clutch   /   Keep this egg separate"))));
                break;
            }
        }
        return drops;
    }

    static boolean hatch(ServerLevel level, BlockPos pos, MenagerieAnimal baby) {
        if (!level.noCollision(baby)) return false;
        if (!(level.getBlockEntity(pos) instanceof FamilyClutch nest) || nest.family == null) return level.addFreshEntity(baby);
        var f = nest.family;
        baby.variant(f.variant);
        f.owner.ifPresent(baby::tame);
        var sign = Lineage.hatch(level, baby, f.line);
        if (!level.addFreshEntity(baby)) return false;
        if (sign != null) StarManger.witness(level, baby, sign);
        return true;
    }
}
