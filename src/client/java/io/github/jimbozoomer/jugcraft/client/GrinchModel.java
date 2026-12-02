package io.github.jimbozoomer.jugcraft.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** The Grinch's coat and bent hat follow the same six animated joints as the ordinary apparition. */
final class GrinchModel extends TownsfolkModel {
    GrinchModel() {
        super(createGrinchLayer().bakeRoot());
    }

    private static LayerDefinition createGrinchLayer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO);
        // HumanoidModel also expects the hat joint. Keep it attached to the moving head.
        var hat = head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(0, 40)
                .addBox(-4.5F, -8.8F, -4.45F, 9, 1.75F, 9), PartPose.ZERO);
        var crown = hat.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(40, 40)
                .addBox(-3.85F, -3.3F, -3.5F, 7.7F, 3.8F, 7), PartPose.offsetAndRotation(0, -8.4F, 0, -.035F, 0, -.12F));
        var fold = crown.addOrReplaceChild("fold", CubeListBuilder.create().texOffs(40, 40)
                .addBox(-2.35F, -2.7F, -2.5F, 4.7F, 3, 5), PartPose.offsetAndRotation(-.55F, -2.8F, 0, 0, 0, -.55F));
        fold.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(40, 40)
                .addBox(-3, -1.25F, -1.3F, 3.35F, 2.5F, 2.6F).texOffs(0, 40)
                .addBox(-4.5F, -.4F, -1.45F, 2.6F, 2.6F, 2.9F), PartPose.offsetAndRotation(-1.2F, -1.75F, 0, 0, 0, .28F));
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(78, 54)
                .addBox(-1, -3.4F, -4.8F, 2, 1.05F, 1.1F), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            head.addOrReplaceChild(side < 0 ? "right_cheek" : "left_cheek",
                    CubeListBuilder.create().texOffs(77, 40).addBox(-1, -.9F, -1.5F, 2, 2.25F, 3),
                    PartPose.offsetAndRotation(side * 3.85F, -2.15F, -1.9F, 0, 0, side * .48F));
        }
        var body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 18)
                .addBox(-3.5F, 0, -2, 7, 8, 4).texOffs(24, 18)
                .addBox(-4.5F, 6.9F, -2.6F, 9, 5, 5).texOffs(0, 40)
                .addBox(-4.65F, 11.3F, -2.72F, 9.3F, 1.8F, 5.25F), PartPose.ZERO);
        body.addOrReplaceChild("ruff", CubeListBuilder.create().texOffs(0, 40)
                .addBox(-3.8F, -.2F, -2.2F, 7.6F, 1.7F, 4.4F), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            String limb = side < 0 ? "right" : "left";
            root.addOrReplaceChild(limb + "_arm", CubeListBuilder.create().texOffs(54, 18)
                    .addBox(-1.5F, -1.3F, -1.5F, 3, 8, 3).texOffs(0, 40)
                    .addBox(-1.72F, 6.25F, -1.7F, 3.45F, 1.9F, 3.4F).texOffs(77, 40)
                    .addBox(-1.3F, 8, -1.25F, 2.6F, 2.55F, 2.5F).texOffs(77, 40)
                    .addBox(side * .8F - .55F, 10.3F, -.95F, 1.1F, .95F, 1.6F),
                    PartPose.offset(side * 4.7F, 1.5F, 0));
            root.addOrReplaceChild(limb + "_leg", CubeListBuilder.create().texOffs(68, 18)
                    .addBox(-1.5F, 0, -1.5F, 3, 10, 3).texOffs(80, 18)
                    .addBox(-1.6F, 9.4F, -2.8F, 3.2F, 2.6F, 4.5F).texOffs(80, 18)
                    .addBox(-1.2F, 10.3F, -3.65F, 2.4F, 1.4F, 1.2F), PartPose.offset(side * 1.8F, 12, 0));
        }
        return LayerDefinition.create(mesh, 96, 64);
    }
}
