package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class WorkshopBalloonItem extends Item {
    private final int color;

    WorkshopBalloonItem(Properties properties, int color) {
        super(properties);
        this.color = color;
    }

    static void registerDispenser(Item item, int color) {
        DispenserBlock.registerBehavior(item, new OptionalDispenseItemBehavior() {
            @Override protected ItemStack execute(BlockSource source, ItemStack stack) {
                Direction face = source.state().getValue(DispenserBlock.FACING);
                var out = source.pos().relative(face);
                setSuccess(JugcraftConfig.isFeatureEnabled("machines")
                        && WorkshopBalloon.spawn(source.level(), color, Vec3.atCenterOf(out).add(0, -.22, 0),
                                null, null, null));
                if (isSuccess()) stack.shrink(1);
                return stack;
            }
        });
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal("Use to release. Sneak-use on a block or animal to tie."));
        lines.accept(Component.literal("Hit the balloon to pop it."));
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() || !JugcraftConfig.isFeatureEnabled("machines")) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            var point = player.getEyePosition().add(player.getLookAngle().scale(.7));
            if (!WorkshopBalloon.spawn(server, color, point, player, null, null)) return InteractionResult.FAIL;
            player.getItemInHand(hand).consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        var level = context.getLevel();
        if (level instanceof ServerLevel server) {
            var base = context.getClickedPos();
            var stack = context.getItemInHand();
            if (!Juganism.canModify(player, level, base, context.getClickedFace(), stack)
                    || !Block.canSupportCenter(server, base, Direction.UP)
                    || !level.getBlockState(base.above()).isAir() || !level.getBlockState(base.above(2)).isAir()
                    || !WorkshopBalloon.spawn(server, color, Vec3.atBottomCenterOf(base.above(2)), player, base, null))
                return InteractionResult.FAIL;
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    static Vec3 above(Animal animal) { return animal.position().add(0, animal.getBbHeight() + 1, 0); }

    static boolean canLift(Animal animal, @Nullable UUID owner) {
        if (owner == null || animal.isVehicle() || animal.isPassenger() || animal.isLeashed() || animal.isNoGravity())
            return false;
        if (animal instanceof OwnableEntity pet && pet.getOwnerReference() != null)
            return owner.equals(pet.getOwnerReference().getUUID());
        return true;
    }

    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                            LivingEntity target, InteractionHand hand) {
        if (!player.isShiftKeyDown() || !(target instanceof Animal animal)) return InteractionResult.PASS;
        if (target.level() instanceof ServerLevel server) {
            if (!animal.isAlive() || !canLift(animal, player.getUUID())
                    || !Juganism.canModify(player, server, animal.blockPosition(), Direction.UP, stack)
                    || !WorkshopBalloon.spawn(server, color, above(animal), player, null, animal)) return InteractionResult.FAIL;
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
