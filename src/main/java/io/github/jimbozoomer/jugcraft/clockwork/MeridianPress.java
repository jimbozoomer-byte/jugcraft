package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.pharmacology.PsychedelicPharmacy;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A one-stroke press. Both inputs stay in the player's hands until the entire order is valid. */
final class MeridianPress {
    private MeridianPress() {}

    static InteractionResult stamp(Player player, BlockPos pos, ItemStack main, ItemStack other) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (!JugcraftConfig.isFeatureEnabled("agriculture") || !p.mayBuild() || p.isSpectator()
                || Authority.isStandIn(p) || !Authority.mayChange(p.level(),p,pos)
                || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos))>36 || p.level().dimension().equals(Clockwork.REALM))
            return InteractionResult.FAIL;
        int box=-1;
        for (int i=0;i<Hours.BOXES.size();i++) if (other.is(Clockwork.BLOCKS.get(Hours.BOXES.get(i)).asItem())) box=i;
        boolean pattern = other.is(PsychedelicPharmacy.item("pattern_imprint"));
        ItemStack output;
        int cost;
        int world=-1;
        for (int i=0;i<Workshop.GIFTS.size();i++) if (other.is(Clockwork.BLOCKS.get(Workshop.GIFTS.get(i)).asItem())) world=i;
        if (world>=0) {
            boolean copy=main.is(Clockwork.bearing);
            cost=copy?1:8;
            if ((!copy && !main.is(Clockwork.BLOCKS.get("enamel").asItem())) || main.getCount()<cost) {
                p.sendSystemMessage(Workshop.text("stamp"));
                return InteractionResult.SUCCESS;
            }
            output=new ItemStack(Clockwork.BLOCKS.get((copy?Workshop.GIFTS:Workshop.TILES).get(world)),cost);
        } else if (box>=0) {
            boolean copy=main.is(Clockwork.bearing);
            boolean glass=main.is(Clockwork.BLOCKS.get("ivory_brick").asItem());
            cost=copy?1:8;
            if ((!copy && !glass && !main.is(Clockwork.BLOCKS.get("enamel").asItem())) || main.getCount()<cost) {
                Hours.tell(p,"stamp");
                return InteractionResult.SUCCESS;
            }
            output=new ItemStack(Clockwork.BLOCKS.get((copy?Hours.BOXES:glass?Hours.GLASS:Hours.INLAYS).get(box)),cost);
        } else if (pattern && main.is(PsychedelicPharmacy.item("lucid_imprint"))) {
            output = new ItemStack(Clockwork.bearing);
            cost = 1;
        } else {
            String design = pattern ? "tide_frieze"
                    : other.is(PsychedelicPharmacy.item("lucid_imprint")) ? "dawn_frieze"
                    : other.is(PsychedelicPharmacy.item("oneiric_imprint")) ? "eclipse_frieze" : null;
            if (design==null || !main.is(Clockwork.BLOCKS.get("enamel").asItem()) || main.getCount()<8) {
                p.sendSystemMessage(Component.translatable("message.jugcraft.meridian.press"));
                return InteractionResult.SUCCESS;
            }
            output = new ItemStack(Clockwork.BLOCKS.get(design),8);
            cost = 8;
        }
        main.consume(cost,p);
        if (box<0 && world<0) other.consume(1,p);
        p.getInventory().placeItemBackInInventory(output,net.minecraft.util.Prediction.SERVER_ONLY);
        p.level().playSound(null,pos,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.32F,1.65F);
        return InteractionResult.SUCCESS;
    }
}
