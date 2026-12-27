package io.github.jimbozoomer.jugcraft.client.juganism;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Native model built from the owner's MM ModelSolarHeatGenerator part dimensions, pivots and atlas coordinates. */
final class ClientSolarHeatModel {
    private ClientSolarHeatModel() {}

    static ModelPart bake() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var base = root.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-48, -8, -48, 96, 8, 96)
                .texOffs(0, 104).addBox(-40, -24, -40, 80, 16, 80), PartPose.offset(0, 24, 0));
        var ports = base.addOrReplaceChild("ports", CubeListBuilder.create(), PartPose.ZERO);
        ports.addOrReplaceChild("ports_1", CubeListBuilder.create()
                .texOffs(46, 371).addBox(-5, -29, 55, 10, 10, 1)
                .texOffs(334, 374).addBox(-20, -28, 55, 8, 8, 1)
                .texOffs(352, 374).addBox(12, -28, 55, 8, 8, 1)
                .texOffs(46, 371).addBox(-5, -13, 55, 10, 10, 1)
                .texOffs(284, 375).addBox(12, -12, 55, 8, 8, 1)
                .texOffs(334, 374).addBox(-20, -12, 55, 8, 8, 1), PartPose.ZERO);
        ports.addOrReplaceChild("ports_2", CubeListBuilder.create()
                .texOffs(370, 374).addBox(-20, -12, -56, 8, 8, 1)
                .texOffs(370, 374).addBox(12, -12, -56, 8, 8, 1), PartPose.ZERO);
        var baseSide = base.addOrReplaceChild("base_side", CubeListBuilder.create(), PartPose.ZERO);
        baseSide.addOrReplaceChild("base_connector_r1", CubeListBuilder.create()
                .texOffs(128, 283).addBox(-32, -16, -48, 64, 8, 8)
                .texOffs(272, 224).addBox(-32, -16, -56, 64, 16, 8), PartPose.offsetAndRotation(0, 0, 0, 0, -1.5708F, 0));
        var baseSide2 = base.addOrReplaceChild("base_side2", CubeListBuilder.create(), PartPose.offsetAndRotation(0, 0, 0, 0, 3.1416F, 0));
        baseSide2.addOrReplaceChild("base_connector_r2", CubeListBuilder.create()
                .texOffs(128, 283).addBox(-32, -16, -48, 64, 8, 8)
                .texOffs(272, 224).addBox(-32, -16, -56, 64, 16, 8), PartPose.offsetAndRotation(0, 0, 0, 0, -1.5708F, 0));
        base.addOrReplaceChild("base_connector", CubeListBuilder.create()
                .texOffs(272, 283).addBox(-24, -32, 48, 48, 32, 7)
                .texOffs(0, 283).addBox(-24, -32, 32, 48, 24, 16), PartPose.ZERO);
        var controller = base.addOrReplaceChild("controller", CubeListBuilder.create()
                .texOffs(48, 348).mirror().addBox(-31.5F, -8, -69, 16, 16, 7).mirror(false)
                .texOffs(48, 348).addBox(0.5F, -8, -69, 16, 16, 7)
                .texOffs(208, 363).addBox(-15.5F, -5, -68, 16, 13, 6)
                .texOffs(128, 318).addBox(-31.5F, -24, -58, 48, 24, 7)
                .texOffs(128, 299).addBox(-31.5F, -26, -68, 48, 2, 17), PartPose.offset(7.5F, -8, 14));
        controller.addOrReplaceChild("base_connector_r3", CubeListBuilder.create()
                .texOffs(320, 104).addBox(-23, -8, 0, 46, 11, 12), PartPose.offsetAndRotation(-7.5F, 0, -62, 0.3927F, 0, 0));
        var monitor = controller.addOrReplaceChild("monitor", CubeListBuilder.create()
                .texOffs(364, 248).addBox(-16.5F, -4, -8.5F, 17, 4, 1)
                .texOffs(258, 299).addBox(-10.5F, 0, -8.5F, 5, 5, 1)
                .texOffs(284, 363).addBox(-15, -7, -9.75F, 14, 10, 2), PartPose.offset(0.5F, -12, -53));
        monitor.addOrReplaceChild("screen1_r2", CubeListBuilder.create()
                .texOffs(284, 363).addBox(-14.5F, -7, -2.5F, 14, 10, 2)
                .texOffs(364, 253).addBox(-12, -4, -1, 12, 4, 1), PartPose.offsetAndRotation(-16.5F, 0, -7.5F, 0, -0.3927F, 0));
        monitor.addOrReplaceChild("screen3_r2", CubeListBuilder.create()
                .texOffs(284, 363).addBox(0.5F, -7, -2.5F, 14, 10, 2)
                .texOffs(92, 371).addBox(0, -4, -1, 12, 4, 1), PartPose.offsetAndRotation(0.5F, 0, -7.5F, 0, 0.3927F, 0));
        monitor.addOrReplaceChild("keyboard_r1", CubeListBuilder.create()
                .texOffs(324, 248).addBox(-7, -1, -2, 14, 1, 6), PartPose.offsetAndRotation(-8, 6, -13, 0.3927F, 0, 0));

        var middle = root.addOrReplaceChild("middle", CubeListBuilder.create()
                .texOffs(0, 323).addBox(-3, -3, 12, 6, 3, 20)
                .texOffs(320, 161).addBox(-10, -1, -33, 20, 1, 20), PartPose.ZERO);
        var sideSupport = middle.addOrReplaceChild("side_support", CubeListBuilder.create()
                .texOffs(320, 127).addBox(-52, -18, -16, 12, 2, 32)
                .texOffs(168, 349).addBox(-50, -70, -6, 8, 12, 12), PartPose.offset(0, 24, 0));
        sideSupport.addOrReplaceChild("side_pillar_r1", CubeListBuilder.create()
                .texOffs(100, 323).addBox(-4.05F, -42, 0, 6, 42, 6), PartPose.offsetAndRotation(-45, -18, -12, -0.1745F, 0, 0));
        sideSupport.addOrReplaceChild("side_pillar_r2", CubeListBuilder.create()
                .texOffs(100, 323).addBox(-3, -42, -6, 6, 42, 6), PartPose.offsetAndRotation(-46, -18, 12, 0.1745F, 0, 0));
        var sideSupport2 = middle.addOrReplaceChild("side_support2", CubeListBuilder.create()
                .texOffs(320, 127).addBox(40, -18, -16, 12, 2, 32)
                .texOffs(168, 349).addBox(42, -70, -6, 8, 12, 12), PartPose.offset(0, 24, 0));
        sideSupport2.addOrReplaceChild("side_pillar_r3", CubeListBuilder.create()
                .texOffs(100, 323).addBox(-1.95F, -42, 0, 6, 42, 6), PartPose.offsetAndRotation(45, -18, -12, -0.1745F, 0, 0));
        sideSupport2.addOrReplaceChild("side_pillar_r4", CubeListBuilder.create()
                .texOffs(100, 323).addBox(-3, -42, -6, 6, 42, 6), PartPose.offsetAndRotation(46, -18, 12, 0.1745F, 0, 0));
        middle.addOrReplaceChild("middle_support", CubeListBuilder.create()
                .texOffs(124, 349).addBox(-3, -58, -4, 6, 32, 8)
                .texOffs(168, 349).addBox(-4, -70, -6, 8, 12, 12)
                .texOffs(320, 182).addBox(-7, -26, -7, 14, 2, 14), PartPose.offset(0, 24, 0));
        middle.addOrReplaceChild("tube_a", CubeListBuilder.create()
                .texOffs(252, 363).mirror().addBox(14, -2, 20, 4, 2, 12).mirror(false)
                .texOffs(272, 248).addBox(18, -2, 20, 22, 2, 4)
                .texOffs(68, 371).addBox(40, -2, 20, 8, 4, 4)
                .texOffs(376, 363).addBox(44, 2, 20, 4, 6, 4), PartPose.ZERO);
        middle.addOrReplaceChild("tube_a2", CubeListBuilder.create()
                .texOffs(252, 363).addBox(-18, -2, 20, 4, 2, 12)
                .texOffs(272, 248).mirror().addBox(-40, -2, 20, 22, 2, 4).mirror(false)
                .texOffs(68, 371).mirror().addBox(-48, -2, 20, 8, 4, 4).mirror(false)
                .texOffs(376, 363).mirror().addBox(-48, 2, 20, 4, 6, 4).mirror(false), PartPose.ZERO);
        middle.addOrReplaceChild("tube_b", CubeListBuilder.create()
                .texOffs(252, 377).addBox(44, 2, -24, 4, 6, 4)
                .texOffs(268, 377).addBox(40, 2, -24, 4, 4, 4), PartPose.ZERO);
        middle.addOrReplaceChild("tube_b2", CubeListBuilder.create()
                .texOffs(252, 377).mirror().addBox(-48, 2, -24, 4, 6, 4).mirror(false)
                .texOffs(268, 377).mirror().addBox(-44, 2, -24, 4, 4, 4).mirror(false), PartPose.ZERO);
        middle.addOrReplaceChild("handle", CubeListBuilder.create()
                .texOffs(92, 376).addBox(-30, -1, -27, 1, 1, 8)
                .texOffs(92, 376).addBox(-17, -1, -27, 1, 1, 8)
                .texOffs(92, 376).mirror().addBox(29, -1, -27, 1, 1, 8).mirror(false)
                .texOffs(92, 376).mirror().addBox(16, -1, -27, 1, 1, 8).mirror(false), PartPose.ZERO);

        var top = root.addOrReplaceChild("top", CubeListBuilder.create()
                .texOffs(272, 216).addBox(-56, -48, -2, 112, 4, 4)
                .texOffs(272, 200).addBox(-53, -4, -4, 106, 8, 8), PartPose.offset(0, -40, 0));
        var tubeSupports = top.addOrReplaceChild("tube_supports", CubeListBuilder.create(), PartPose.ZERO);
        var tubeSupportA = tubeSupports.addOrReplaceChild("tube_support_a", CubeListBuilder.create()
                .texOffs(152, 349).addBox(0, -49, -3, 2, 45, 6), PartPose.offset(50, 0, 0));
        tubeSupportA.addOrReplaceChild("connector_r1", CubeListBuilder.create()
                .texOffs(0, 371).addBox(-2, -22, -2, 2, 22, 4), PartPose.offsetAndRotation(3, -4, 0, 0, 0, -0.0436F));
        var tubeSupportA2 = tubeSupports.addOrReplaceChild("tube_support_a2", CubeListBuilder.create()
                .texOffs(152, 349).addBox(-2, -49, -3, 2, 45, 6), PartPose.offset(-50, 0, 0));
        tubeSupportA2.addOrReplaceChild("connector_r2", CubeListBuilder.create()
                .texOffs(12, 371).addBox(0, -22, -2, 2, 22, 4), PartPose.offsetAndRotation(-3, -4, 0, 0, 0, 0.0436F));
        tubeSupports.addOrReplaceChild("tube_support_b", CubeListBuilder.create()
                .texOffs(152, 349).addBox(18, -49, -3, 2, 45, 6), PartPose.ZERO);
        tubeSupports.addOrReplaceChild("tube_support_b2", CubeListBuilder.create()
                .texOffs(152, 349).addBox(-20, -49, -3, 2, 45, 6), PartPose.ZERO);
        var panel = top.addOrReplaceChild("panel", CubeListBuilder.create(), PartPose.offset(0, -48, 0));
        panel.addOrReplaceChild("panel_d_r1", CubeListBuilder.create()
                .texOffs(264, 258).addBox(-55, 39, -11, 110, 3, 22), PartPose.offsetAndRotation(0, 2, 0, 1.0472F, 0, 0));
        panel.addOrReplaceChild("panel_c_r1", CubeListBuilder.create()
                .texOffs(0, 229).addBox(-55.01F, 39, -15, 110, 3, 26), PartPose.offsetAndRotation(0, 2, 0, 0.5236F, 0, 0));
        panel.addOrReplaceChild("panel_b_r1", CubeListBuilder.create()
                .texOffs(0, 200).addBox(-54.99F, 39, -11, 110, 3, 26), PartPose.offsetAndRotation(0, 2, 0, -0.5236F, 0, 0));
        panel.addOrReplaceChild("panel_a_r1", CubeListBuilder.create()
                .texOffs(0, 258).addBox(-55, 39, -11, 110, 3, 22), PartPose.offsetAndRotation(0, 2, 0, -1.0472F, 0, 0));
        var panelSupports = top.addOrReplaceChild("panel_supports", CubeListBuilder.create(), PartPose.ZERO);
        var panelSupportA = panelSupports.addOrReplaceChild("panel_support_a", CubeListBuilder.create()
                .texOffs(238, 322).addBox(-1.01F, -6, -32, 3, 6, 35)
                .texOffs(24, 383).addBox(-0.5F, -6, -35, 2, 2, 3), PartPose.offsetAndRotation(-46.5F, 4, -6, -0.5585F, 0, 0));
        panelSupportA.addOrReplaceChild("support_top", CubeListBuilder.create()
                .texOffs(52, 323).addBox(-1, -4, -21, 3, 4, 21), PartPose.offsetAndRotation(0, 0, -32, -0.5585F, 0, 0));
        var panelSupportA2 = panelSupports.addOrReplaceChild("panel_support_a2", CubeListBuilder.create()
                .texOffs(314, 322).addBox(-1.01F, -6, -3, 3, 6, 35)
                .texOffs(24, 383).addBox(-0.5F, -6, 32, 2, 2, 3), PartPose.offsetAndRotation(-46.5F, 4, 6, 0.5585F, 0, 0));
        panelSupportA2.addOrReplaceChild("support_top2", CubeListBuilder.create()
                .texOffs(0, 346).addBox(-1, -4, 0, 3, 4, 21), PartPose.offsetAndRotation(0, 0, 32, 0.5585F, 0, 0));
        var panelSupportB = panelSupports.addOrReplaceChild("panel_support_b", CubeListBuilder.create()
                .texOffs(238, 322).addBox(-0.99F, -6, -32, 3, 6, 35)
                .texOffs(24, 383).addBox(-46.5F, -6, -35, 2, 2, 3), PartPose.offsetAndRotation(45.5F, 4, -6, -0.5585F, 0, 0));
        panelSupportB.addOrReplaceChild("support_top3", CubeListBuilder.create()
                .texOffs(52, 323).addBox(-1, -4, -21, 3, 4, 21), PartPose.offsetAndRotation(0, 0, -32, -0.5585F, 0, 0));
        var panelSupportB2 = panelSupports.addOrReplaceChild("panel_support_b2", CubeListBuilder.create()
                .texOffs(314, 322).addBox(-0.99F, -6, -3, 3, 6, 35)
                .texOffs(24, 383).addBox(-46.5F, -6, 32, 2, 2, 3), PartPose.offsetAndRotation(45.5F, 4, 6, 0.5585F, 0, 0));
        panelSupportB2.addOrReplaceChild("support_top4", CubeListBuilder.create()
                .texOffs(0, 346).addBox(-1, -4, 0, 3, 4, 21), PartPose.offsetAndRotation(0, 0, 32, 0.5585F, 0, 0));
        var panelSupportC = panelSupports.addOrReplaceChild("panel_support_c", CubeListBuilder.create()
                .texOffs(238, 322).addBox(-1, -6, -32, 3, 6, 35)
                .texOffs(24, 383).addBox(45.5F, -6, -35, 2, 2, 3), PartPose.offsetAndRotation(-0.5F, 4, -6, -0.5585F, 0, 0));
        panelSupportC.addOrReplaceChild("support_top5", CubeListBuilder.create()
                .texOffs(52, 323).addBox(-1, -4, -21, 3, 4, 21), PartPose.offsetAndRotation(0, 0, -32, -0.5585F, 0, 0));
        var panelSupportC2 = panelSupports.addOrReplaceChild("panel_support_c2", CubeListBuilder.create()
                .texOffs(314, 322).addBox(-1, -6, -3, 3, 6, 35)
                .texOffs(24, 383).addBox(45.5F, -6, 32, 2, 2, 3), PartPose.offsetAndRotation(-0.5F, 4, 6, 0.5585F, 0, 0));
        panelSupportC2.addOrReplaceChild("support_top6", CubeListBuilder.create()
                .texOffs(0, 346).addBox(-1, -4, 0, 3, 4, 21), PartPose.offsetAndRotation(0, 0, 32, 0.5585F, 0, 0));
        return LayerDefinition.create(mesh, 1024, 1024).bakeRoot();
    }
}
