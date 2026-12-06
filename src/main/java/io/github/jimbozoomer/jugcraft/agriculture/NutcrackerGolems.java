package io.github.jimbozoomer.jugcraft.agriculture;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.DropChances;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Dress the existing village defender. Vanilla equipment handles saving, tracking and death drops. */
public final class NutcrackerGolems {
    public static final ResourceKey<Item> UNIFORM = ResourceKey.create(Registries.ITEM,Jugcraft.id("gatehouse_nutcracker"));
    private static final EquipmentSlot HEAD = EquipmentSlot.HEAD;
    private static AttachmentType<Float> formerDropChance;

    private NutcrackerGolems() {}

    static void register() {
        formerDropChance = AttachmentRegistry.<Float>builder().persistent(Codec.FLOAT)
                .buildAndRegister(Jugcraft.id("nutcracker_previous_drop_chance"));
        UseEntityCallback.EVENT.register((player,level,hand,entity,hit) ->
                entity instanceof IronGolem golem ? interact(player,hand,golem) : InteractionResult.PASS);
    }

    public static boolean dressed(IronGolem golem) {
        return golem.getItemBySlot(HEAD).is(UNIFORM);
    }

    public static InteractionResult interact(Player player, InteractionHand hand, IronGolem golem) {
        if (!golem.isAlive() || player.isSpectator() || !player.mayBuild()) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean remove = held.is(Items.SHEARS) && player.isSecondaryUseActive() && dressed(golem);
        if (!remove && !(held.is(UNIFORM) && golem.getItemBySlot(HEAD).isEmpty()
                && JugcraftConfig.isFeatureEnabled(JugcraftAgriculture.FEATURE))) return InteractionResult.PASS;
        if (golem.level() instanceof ServerLevel level) {
            if (remove) {
                ItemStack item = golem.getItemBySlot(HEAD);
                golem.setItemSlot(HEAD,ItemStack.EMPTY);
                golem.setDropChance(HEAD,golem.getAttachedOrElse(formerDropChance,DropChances.DEFAULT_EQUIPMENT_DROP_CHANCE));
                golem.removeAttached(formerDropChance);
                held.hurtAndBreak(1,player,hand);
                if (!player.getInventory().add(item)) player.spawnAtLocation(level,item);
            } else {
                golem.setAttached(formerDropChance,golem.getDropChances().byEquipment(HEAD));
                golem.setItemSlot(HEAD,held.consumeAndReturn(1,player));
                golem.setGuaranteedDrop(HEAD);
            }
            level.playSound(null,golem.blockPosition(),remove ? SoundEvents.SHEEP_SHEAR : SoundEvents.WOOD_PLACE,
                    SoundSource.NEUTRAL,1F,.85F);
        }
        return InteractionResult.SUCCESS;
    }
}
