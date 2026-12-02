package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

public final class ChristmasGuards {
    public static EntityType<ChristmasGuard> GINGERBREAD_MAN;
    public static EntityType<ChristmasGuard> TOY_SOLDIER;

    private ChristmasGuards() {}

    public static void register() {
        GINGERBREAD_MAN = register("gingerbread_man_guard", .80F, 1.55F, 1.23F);
        TOY_SOLDIER = register("toy_soldier_guard", .70F, 1.90F, 1.47F);
    }

    private static EntityType<ChristmasGuard> register(String name, float width, float height, float eyes) {
        var id = Jugcraft.id(name);
        var typeKey = ResourceKey.create(Registries.ENTITY_TYPE, id);
        var type = Registry.register(BuiltInRegistries.ENTITY_TYPE, typeKey,
                EntityType.Builder.<ChristmasGuard>of(ChristmasGuard::new, MobCategory.MISC)
                        .sized(width, height).eyeHeight(eyes).noLootTable().clientTrackingRange(8).build(typeKey));
        FabricDefaultAttributeRegistry.register(type, ChristmasGuard.createAttributes());
        var key = ResourceKey.create(Registries.ITEM, id);
        var item = Registry.register(BuiltInRegistries.ITEM, key, new Figurine(new Item.Properties().setId(key), type));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.accept(item));
        return type;
    }

    private static final class Figurine extends Item {
        private final EntityType<ChristmasGuard> type;

        Figurine(Properties properties, EntityType<ChristmasGuard> type) {
            super(properties);
            this.type = type;
        }

        // Use the actual surface beneath the center of the figure, including slabs, stairs and snow layers.
        private static double top(Level level, BlockPos pos) {
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            return pos.getY() + shape.max(Direction.Axis.Y, .5, .5);
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
            if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            Player player = context.getPlayer();
            BlockPos ground = context.getClickedPos();
            double y = top(level, ground);
            if (!Double.isFinite(y)) {
                // A single layer of snow has selection height but no collision above its supporting block.
                y = top(level, ground.below());
                if (y < ground.getY() || !Double.isFinite(y)) return InteractionResult.FAIL;
            }
            double x = ground.getX() + .5;
            double z = ground.getZ() + .5;
            BlockPos post = BlockPos.containing(x, y, z);
            if (player == null || !player.mayUseItemAt(post, Direction.UP, context.getItemInHand())
                    || !level.mayInteract(player, post) || TownProtection.denies(player, level, post)
                    || !LandRegistry.mayBuild(player, level, post)) return InteractionResult.FAIL;

            var guard = type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
            if (guard == null) return InteractionResult.FAIL;
            guard.snapTo(x, y, z, player.getYRot() + 180, 0);
            var bounds = guard.getBoundingBox();
            if (!level.getWorldBorder().isWithinBounds(bounds) || level.isOutsideBuildHeight(post)
                    || level.isOutsideBuildHeight(BlockPos.containing(x, bounds.maxY - 1e-6, z))
                    || !level.noCollision(guard, bounds)
                    || !level.getEntitiesOfClass(LivingEntity.class, bounds, e -> e.isAlive() && !e.isSpectator()).isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.jugcraft.christmas_guard.no_room"));
                return InteractionResult.FAIL;
            }
            var stack = context.getItemInHand();
            guard.setPost(post);
            guard.setPersistenceRequired();
            if (stack.has(DataComponents.CUSTOM_NAME)) guard.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
            if (!level.addFreshEntity(guard)) return InteractionResult.FAIL;
            stack.consume(1, player);
            level.playSound(null, post, type == TOY_SOLDIER ? SoundEvents.WOODEN_BUTTON_CLICK_ON : SoundEvents.WOOD_PLACE,
                    SoundSource.BLOCKS, .65F, 1.15F);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, post);
            return InteractionResult.SUCCESS;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.translatable("tooltip.jugcraft.christmas_guard.post", ChristmasGuard.POST_RADIUS)
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
