package io.github.jimbozoomer.jugcraft.lineage;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Keep vanilla mount inheritance intact. The ledger distinguishes raw and modified stats. */
public final class StableCare {
    private StableCare() {}

    static void register() {
        UseEntityCallback.EVENT.register((player,world,hand,target,hit) -> brush(player,world,hand,target));
    }

    private static Component say(String key,Object... args) {
        return Component.translatable("message.jugcraft.lineage."+key,args);
    }

    private static int seconds(long ticks) { return (int)((ticks+19)/20); }

    public static boolean mayHandle(ServerPlayer p, Animal animal) {
        if (animal instanceof MenagerieAnimal pet && pet.owner() != null && !pet.ownedBy(p)) return false;
        return !(animal instanceof OwnableEntity owned) || owned.getOwnerReference() == null
                || owned.getOwnerReference().getUUID().equals(p.getUUID());
    }

    public static Gift harvest(Animal animal) {
        for (var gift : Gift.of(animal.getType())) {
            switch (gift) {
                case SILK_DOWN, WINTER_VELVET, HEARTH_FLEECE, SUNNY_DOWN, PEARL_FLAKE -> { return gift; }
                default -> { }
            }
        }
        return null;
    }

    private static Component waiting(Animal a) {
        long elapsed=a.level().getGameTime()-a.getAttachedOrElse(Lineage.SHORN,0L);
        return say("brush_wait",seconds(Lineage.REGROW_TICKS-elapsed));
    }

    public static InteractionResult brush(Player player,Level world,InteractionHand hand,Entity target) {
        ItemStack tool=player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || !tool.is(Items.BRUSH) || player.isSpectator()
                || !(target instanceof Animal a) || !a.isAlive() || !Lineage.enabled() || !Lineage.bred(a))
            return InteractionResult.PASS;
        Gift gift = harvest(a);
        if (gift == null) return InteractionResult.PASS;
        if (world instanceof ServerLevel level && player instanceof ServerPlayer p) {
            if (!mayHandle(p, a) || !Authority.mayChange(level,p,a.blockPosition()))
                p.sendSystemMessage(say("brush_owner"));
            else if (a.isBaby()) p.sendSystemMessage(say("brush_young"));
            else if (!Lineage.line(a).shows(gift)) p.sendSystemMessage(say("brush_missing",Component.translatable("lineage.jugcraft.gift."+gift.id)));
            else if (!Lineage.grown(a,level.getGameTime())) p.sendSystemMessage(waiting(a));
            else {
                int count=1+Lineage.extra(Lineage.line(a));
                var item = gift == Gift.SILK_DOWN ? Items.STRING : BuiltInRegistries.ITEM.getValue(Jugcraft.id("fair_" + gift.id));
                if (item == Items.AIR) return InteractionResult.FAIL;
                a.setAttached(Lineage.SHORN,level.getGameTime());
                p.getInventory().placeItemBackInInventory(new ItemStack(item,count),net.minecraft.util.Prediction.SERVER_ONLY);
                tool.hurtAndBreak(1,p,hand.asEquipmentSlot());
                level.playSound(null,a,SoundEvents.WOOL_HIT,SoundSource.PLAYERS,.8f,1.2f);
                p.sendSystemMessage(say("brush_bundle",count,new ItemStack(item).getHoverName()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static String number(double v) { return String.format(Locale.ROOT,"%.3f",v).replaceFirst("\\.?0+$",""); }

    /** Bounded player-triggered lookup. No ticking ledger, persistent links or chunk loads. */
    public static List<Component> entries(ServerLevel level,BlockPos pos) {
        Vec3 point=Vec3.atCenterOf(pos);
        var mounts=level.getEntitiesOfClass(AbstractHorse.class,new AABB(pos).inflate(6),
                a -> a.isAlive() && Lineage.bred(a) && a.distanceToSqr(point)<=36);
        if (mounts.isEmpty()) return List.of(say("yard_empty"));
        mounts.sort(Comparator.comparingDouble(a -> a.distanceToSqr(point)));
        List<Component> out=new ArrayList<>();
        for (var a:mounts.subList(0,Math.min(3,mounts.size()))) {
            int age=a.getAge();
            Component status=age<0?say("yard_young",seconds(-age)):age>0?say("yard_rest",seconds(age)):say("yard_adult");
            out.add(Component.translatable("message.jugcraft.lineage.yard_title",a.getDisplayName(),status)
                    .withStyle(ChatFormatting.GOLD));
            out.add(say("yard_stats",number(a.getHealth()),number(a.getMaxHealth()),
                    number(a.getAttributeValue(Attributes.MOVEMENT_SPEED)),number(a.getAttributeValue(Attributes.JUMP_STRENGTH))));
            out.add(say("yard_base",number(a.getAttributeBaseValue(Attributes.MAX_HEALTH)),
                    number(a.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)),number(a.getAttributeBaseValue(Attributes.JUMP_STRENGTH))));
            if (Lineage.enabled() && !a.isBaby() && Lineage.line(a).shows(Gift.SILK_DOWN))
                out.add(Lineage.grown(a,level.getGameTime())?say("yard_brush"):waiting(a));
        }
        if (mounts.size()>3) out.add(say("yard_many",mounts.size()));
        return out;
    }

    public static final class Ledger extends FacingDecorationBlock {
        public Ledger(Properties p,double[] box) { super(p,box); }

        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
            if (world instanceof ServerLevel level) entries(level,pos).forEach(player::sendSystemMessage);
            return InteractionResult.SUCCESS;
        }
    }
}
