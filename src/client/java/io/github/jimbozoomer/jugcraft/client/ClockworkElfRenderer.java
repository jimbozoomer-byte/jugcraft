package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.clockwork.ClockworkElf;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class ClockworkElfRenderer extends MobRenderer<ClockworkElf,LivingEntityRenderState,ClockworkElfRenderer.Model> {
    private final Identifier texture;

    static void register() {
        HourKeeperRenderer.register();
        HourDial.register();
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack,context,flags,lines) -> {
            var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!id.getNamespace().equals("jugcraft")) return;
            String name=id.getPath();
            String extra=name.startsWith("meridian_chord_")?"keys":name.equals("meridian_dial") || name.equals("meridian_pocket_watch")?"deeper":
                    name.matches("meridian_(vesper|looking_glass|unwound|thirteenth)_box")?"music":null;
            if (extra!=null) lines.add(io.github.jimbozoomer.jugcraft.clockwork.Hours.text(extra).copy().withStyle(net.minecraft.ChatFormatting.GOLD));
            String hint=switch (id.getPath()) {
                case "meridian_dial", "meridian_pocket_watch" -> "crossing";
                case "meridian_gear_press" -> "press";
                case "meridian_tower_clock" -> "tower";
                case "meridian_bearing" -> "craft";
                case "oneiric_imprint" -> "imprint";
                default -> null;
            };
            if (hint!=null) lines.add(net.minecraft.network.chat.Component.translatable(
                    "message.jugcraft.meridian."+hint).withStyle(net.minecraft.ChatFormatting.AQUA));
        });
        for (var shop : ClockworkElf.Shop.values())
            EntityRendererRegistry.register(shop.type,context -> new ClockworkElfRenderer(context,shop.id()));
    }

    private ClockworkElfRenderer(EntityRendererProvider.Context context,String id) {
        super(context,new Model(id),.34F);
        texture=Jugcraft.id("textures/entity/"+id+".png");
    }
    @Override public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }
    @Override public Identifier getTextureLocation(LivingEntityRenderState state) { return texture; }
    @Override protected void scale(LivingEntityRenderState state,PoseStack pose) { pose.scale(.5F,.5F,.5F); }

    static final class Model extends EntityModel<LivingEntityRenderState> {
        private final ModelPart head, key, arm, pendulum;
        Model(String id) {
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(id)));
            var coat=root.getChild("coat");
            head=coat.getChild("head");
            arm=coat.getChild("arm");
            key=coat.getChild("key");
            pendulum=coat.getChild("pendulum");
        }
        @Override public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            float t=state.ageInTicks;
            head.yRot=.27F*Mth.sin(t*.038F);
            head.xRot=.07F*Mth.sin(t*.07F);
            arm.xRot=-.64F+.17F*Mth.sin(t*.115F);
            key.zRot=(float)Math.floor(t/10)*.13F;
            pendulum.zRot=.36F*Mth.sin(t*.15708F);
        }
    }
}
