package io.github.jimbozoomer.jugcraft.menagerie;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;

/** Cosmetic poses only. Rest never sets a bed, alters navigation or suppresses a goal. */
public final class WildlifeGestures {
    static boolean tracks(String id) {
        return switch(id) {
            case "wildlife_bear","wildlife_black_bear","wildlife_lion","wildlife_tiger","wildlife_rat",
                    "wildlife_hippo","wildlife_capybara","wildlife_snake","wildlife_deer","wildlife_turkey",
                    "wildlife_rhino","wildlife_hedgehog","wildlife_snail","wildlife_crab","wildlife_giant_isopod",
                    "wildlife_clam","wildlife_tortoise" -> true;
            default -> false;
        };
    }

    static boolean bear(String id) {
        return id.equals("wildlife_bear") || id.equals("wildlife_black_bear");
    }

    // Only called after the area's interaction check. A taste has no breeding,
    // taming, healing or loot effect. The existing action channel times the pose.
    static InteractionResult offer(MenagerieAnimal animal,Player player,InteractionHand hand) {
        if (!bear(animal.species().id()) || !player.isShiftKeyDown() || player.isSpectator()
                || animal.isBaby() || !animal.isAlive() || animal.owner()!=null && !animal.ownedBy(player))
            return InteractionResult.PASS;
        var held=player.getItemInHand(hand);
        boolean honey=held.is(Items.HONEY_BOTTLE);
        if (!honey && !held.is(Items.SWEET_BERRIES)) return InteractionResult.PASS;
        if (!animal.level().isClientSide() && animal.getTarget()==null && animal.recoveredActionTime(0)<0) {
            animal.recoveredAction(honey?"taste_honey":"taste_berries");
            if (honey) player.setItemInHand(hand,ItemUtils.createFilledResult(held,player,Items.GLASS_BOTTLE.getDefaultInstance()));
            else held.consume(1,player);
        }
        return InteractionResult.SUCCESS;
    }

    private int previousHurt,quiet,startled=-1;
    private boolean supported;
    private float previousRest,rest;
    void tick(MenagerieAnimal a) {
        if (a.hurtTime>previousHurt) startled=0;
        else if (startled>=0 && ++startled>=80) startled=-1;
        previousHurt=a.hurtTime;
        previousRest=rest;
        // A stationary remote mob can arrive without a grounded movement packet.
        // Check the one supporting cell occasionally, including slab-height feet.
        if (a.onGround()) supported=true;
        else if (Math.abs(a.getY()-a.yo)>.005) supported=false;
        else if (a.tickCount%20==1) {
            var pos=net.minecraft.core.BlockPos.containing(a.getX(),a.getY()-.02,a.getZ());
            supported=!a.level().getBlockState(pos).getCollisionShape(a.level(),pos).isEmpty();
        }
        boolean settled=supported && !a.isInWater() && !a.isVehicle() && !a.isPassenger()
                && !a.sitting() && !a.isAggressive() && a.hurtTime==0 && a.getSwingAnimation(1)==0 && a.isAlive()
                && a.recoveredActionTime(0)<0 && a.musicBlend(0)<.05f
                && a.getDeltaMovement().horizontalDistanceSqr()<.0004 && a.walkAnimation.speed()<.06f;
        quiet=settled?Math.min(240,quiet+1):0;
        boolean nap=quiet>65+Math.floorMod(a.getId(),60) && a.level().isDarkOutside();
        rest=nap?Math.min(1,rest+.05f):Math.max(0,rest-.25f);
    }
    public float rest(float partial) { return previousRest+(rest-previousRest)*partial; }
    public float startled(float partial) { return startled<0?-1:startled+partial; }
    public boolean still() { return quiet>=24; }
}
