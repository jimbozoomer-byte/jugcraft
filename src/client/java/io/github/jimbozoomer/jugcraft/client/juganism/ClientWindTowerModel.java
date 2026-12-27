package io.github.jimbozoomer.jugcraft.client.juganism;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Native model built from the owner's MM ModelLargeWindGenerator part dimensions, pivots and atlas coordinates. */
final class ClientWindTowerModel {
    private ClientWindTowerModel() {}

    static ModelPart bake() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var fan = root.addOrReplaceChild("fan", CubeListBuilder.create()
                .texOffs(256, 480).addBox(-10, -10, -29.02F, 20, 20, 0), PartPose.offset(0, -517, -30));
        var fanBaseConnector = fan.addOrReplaceChild("fan_base_connector", CubeListBuilder.create()
                .texOffs(488, 484).addBox(-4, -15, -6, 8, 15, 3), PartPose.ZERO);
        for (int i = 1; i < 12; i++) {
            fanBaseConnector.addOrReplaceChild("rib" + i, CubeListBuilder.create().texOffs(488, 484).addBox(-4, -15, -2, 8, 15, 3),
                    PartPose.offsetAndRotation(0, 0, -4, 0, 0, -i * (float)(Math.PI / 6)));
        }
        var fanBody = fan.addOrReplaceChild("fan_body", CubeListBuilder.create()
                .texOffs(448, 265).addBox(-6, -22, -26, 12, 22, 20), PartPose.ZERO);
        for (int i = 1; i < 12; i++) {
            float z = i % 2 == 1 ? -17.98F : -18;
            fanBody.addOrReplaceChild("rib" + i, CubeListBuilder.create().texOffs(448, 265).addBox(-6, -22, z, 12, 22, 20),
                    PartPose.offsetAndRotation(0, 0, -8, 0, 0, -i * (float)(Math.PI / 6)));
        }
        var fanEnd = fan.addOrReplaceChild("fan_end", CubeListBuilder.create()
                .texOffs(480, 442).addBox(-5, -18, -23.98F, 10, 18, 3), PartPose.offset(0, 0, -5));
        for (int i = 1; i < 12; i++) {
            float z = i % 2 == 1 ? -16 : -15.98F;
            fanEnd.addOrReplaceChild("rib" + i, CubeListBuilder.create().texOffs(480, 442).addBox(-5, -18, z, 10, 18, 3),
                    PartPose.offsetAndRotation(0, 0, -8, 0, 0, -i * (float)(Math.PI / 6)));
        }
        var fanMain = fan.addOrReplaceChild("fan_main", CubeListBuilder.create(), PartPose.ZERO);
        var fan1 = fanMain.addOrReplaceChild("fan1", CubeListBuilder.create()
                .texOffs(128, 424).addBox(-8, -270, -19.6F, 16, 250, 8), PartPose.ZERO);
        fan1.addOrReplaceChild("fan_b_r1", CubeListBuilder.create()
                .texOffs(176, 424).addBox(0, -246, -3.65F, 15, 240, 8), PartPose.offsetAndRotation(-16, -14, -15.6F, 0, 0, 0.0305F));
        fan1.addOrReplaceChild("base_r1", CubeListBuilder.create()
                .texOffs(448, 307).addBox(-12.5F, -6, -6, 28, 11, 10), PartPose.offsetAndRotation(-4, -18, -14.6F, 0, 0, -0.2182F));
        var fan2 = fanMain.addOrReplaceChild("fan2", CubeListBuilder.create()
                .texOffs(128, 424).addBox(-8, -270, -19.6F, 16, 250, 8), PartPose.offsetAndRotation(0, 0, 0, 0, 0, 2.0944F));
        fan2.addOrReplaceChild("fan_b_r2", CubeListBuilder.create()
                .texOffs(176, 424).addBox(0, -246, -3.65F, 15, 240, 8), PartPose.offsetAndRotation(-16, -14, -15.6F, 0, 0, 0.0305F));
        fan2.addOrReplaceChild("base_r2", CubeListBuilder.create()
                .texOffs(448, 307).addBox(-12.5F, -6, -6, 28, 11, 10), PartPose.offsetAndRotation(-4, -18, -14.6F, 0, 0, -0.2182F));
        var fan3 = fanMain.addOrReplaceChild("fan3", CubeListBuilder.create()
                .texOffs(128, 424).addBox(-8, -270, -19.6F, 16, 250, 8), PartPose.offsetAndRotation(0, 0, 0, 0, 0, -2.0944F));
        fan3.addOrReplaceChild("fan_b_r3", CubeListBuilder.create()
                .texOffs(176, 424).addBox(0, -246, -3.65F, 15, 240, 8), PartPose.offsetAndRotation(-16, -14, -15.6F, 0, 0, 0.0305F));
        fan3.addOrReplaceChild("base_r3", CubeListBuilder.create()
                .texOffs(448, 307).addBox(-12.5F, -6, -6, 28, 11, 10), PartPose.offsetAndRotation(-4, -18, -14.6F, 0, 0, -0.2182F));

        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(128, 342).addBox(-37, 0, -37, 74, 8, 74)
                .texOffs(420, 465).addBox(-8, -32, -30, 16, 32, 2)
                .texOffs(478, 496).addBox(6, -21, -31, 1, 10, 1)
                .texOffs(478, 496).addBox(-7, -21, -31, 1, 10, 1), PartPose.offset(0, -8, 0));
        var pillar1 = body.addOrReplaceChild("pillar1", CubeListBuilder.create(), PartPose.offset(0, 32, 0));
        pillar1.addOrReplaceChild("pillar1_r1", CubeListBuilder.create()
                .texOffs(0, 0).addBox(0, -480, -32, 32, 480, 32), PartPose.offsetAndRotation(-29, -32, 29, 0.0262F, 0, 0.0262F));
        var pillar2 = body.addOrReplaceChild("pillar2", CubeListBuilder.create(), PartPose.offsetAndRotation(0, 32, 0, 0, -1.5708F, 0));
        pillar2.addOrReplaceChild("pillar2_r1", CubeListBuilder.create()
                .texOffs(0, 0).addBox(0.04F, -480, -32.03F, 32, 480, 32), PartPose.offsetAndRotation(-29, -32, 29, 0.0262F, 0, 0.0262F));
        var pillar3 = body.addOrReplaceChild("pillar3", CubeListBuilder.create(), PartPose.offsetAndRotation(0, 32, 0, 0, 3.1416F, 0));
        pillar3.addOrReplaceChild("pillar3_r1", CubeListBuilder.create()
                .texOffs(0, 0).addBox(0, -480, -32, 32, 480, 32), PartPose.offsetAndRotation(-29, -32, 29, 0.0262F, 0, 0.0262F));
        var pillar4 = body.addOrReplaceChild("pillar4", CubeListBuilder.create(), PartPose.offsetAndRotation(0, 32, 0, 0, 1.5708F, 0));
        pillar4.addOrReplaceChild("pillar4_r1", CubeListBuilder.create()
                .texOffs(0, 0).addBox(0.03F, -480, -32.02F, 32, 480, 32), PartPose.offsetAndRotation(-29, -32, 29, 0.0262F, 0, 0.0262F));

        var top = root.addOrReplaceChild("top", CubeListBuilder.create()
                .texOffs(128, 104).addBox(-29, -66, -30, 58, 62, 80)
                .texOffs(384, 465).addBox(-2, -76, 57, 4, 28, 14)
                .texOffs(318, 443).addBox(29, -52, -23, 1, 32, 32)
                .texOffs(318, 443).mirror().addBox(-30, -52, -23, 1, 32, 32).mirror(false)
                .texOffs(500, 463).addBox(15, -67, 27, 1, 1, 8)
                .texOffs(500, 463).addBox(2, -67, 27, 1, 1, 8)
                .texOffs(500, 463).addBox(-3, -67, 27, 1, 1, 8)
                .texOffs(500, 463).addBox(-16, -67, 27, 1, 1, 8), PartPose.offset(0, -482, 0));
        top.addOrReplaceChild("top_top_r1", CubeListBuilder.create()
                .texOffs(384, 443).addBox(-16, 0, 0, 32, 6, 16), PartPose.offsetAndRotation(0, -66, -4, 0.3054F, 0, 0));
        top.addOrReplaceChild("top_top_r2", CubeListBuilder.create()
                .texOffs(384, 443).addBox(-16, 0, 0, 32, 6, 16), PartPose.offsetAndRotation(0, -66, -24, 0.3054F, 0, 0));
        top.addOrReplaceChild("back_fin_r1", CubeListBuilder.create()
                .texOffs(296, 480).addBox(-1.98F, 0, 0, 4, 17, 6), PartPose.offsetAndRotation(0, -76, 57, -0.3927F, 0, 0));
        top.addOrReplaceChild("top_bottom_connector_r1", CubeListBuilder.create()
                .texOffs(404, 176).addBox(-3, -16, -1, 6, 16, 48), PartPose.offsetAndRotation(0, 13, 17, 0.3927F, 0, 0));
        var topBase = top.addOrReplaceChild("top_base", CubeListBuilder.create()
                .texOffs(448, 240).addBox(0, -5.02F, -10, 24, 5, 20), PartPose.offsetAndRotation(0, 1, 0, 0, -0.3927F, 0));
        for (int i = 1; i < 8; i++) {
            float y = i % 2 == 1 ? -5 : -5.02F;
            topBase.addOrReplaceChild("rib" + i, CubeListBuilder.create().texOffs(448, 240).addBox(0, y, -10, 24, 5, 20),
                    PartPose.offsetAndRotation(0, 0, 0, 0, i * (float)(Math.PI / 4), 0));
        }
        var frontBase = top.addOrReplaceChild("front_base", CubeListBuilder.create()
                .texOffs(222, 480).addBox(-7, -26, -2.98F, 14, 26, 3), PartPose.offset(0, -35, -30));
        for (int i = 1; i < 12; i++) {
            float z = i % 2 == 1 ? -2 : -1.98F;
            frontBase.addOrReplaceChild("rib" + i, CubeListBuilder.create().texOffs(222, 480).addBox(-7, -26, z, 14, 26, 3),
                    PartPose.offsetAndRotation(0, 0, -1, 0, 0, -i * (float)(Math.PI / 6)));
        }
        var topBack = top.addOrReplaceChild("top_back", CubeListBuilder.create()
                .texOffs(404, 104).addBox(-24, -56, 0, 48, 56, 16), PartPose.offsetAndRotation(0, -4, 50, 0.0873F, 0, 0));
        topBack.addOrReplaceChild("top_back2_r1", CubeListBuilder.create()
                .texOffs(222, 424).addBox(-16, -40, 0, 32, 40, 16), PartPose.offsetAndRotation(0, -3, 16, 0.1745F, 0, 0));

        var base = root.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(128, 0).addBox(-48, -8, -48, 96, 8, 96)
                .texOffs(128, 246).addBox(-40, -24, -40, 80, 16, 80), PartPose.offset(0, 24, 0));
        var baseConnector3 = base.addOrReplaceChild("base_connector3", CubeListBuilder.create()
                .texOffs(424, 396).addBox(-24, -16, -55, 48, 16, 7), PartPose.offsetAndRotation(0, 0, 0, 0, 1.5708F, 0));
        baseConnector3.addOrReplaceChild("base_connector_r1", CubeListBuilder.create()
                .texOffs(424, 373).addBox(-23, -8, 0, 46, 11, 12), PartPose.offsetAndRotation(0, -8, -48, 0.3927F, 0, 0));
        var baseConnector2 = base.addOrReplaceChild("base_connector2", CubeListBuilder.create()
                .texOffs(424, 396).addBox(-24, -16, -55, 48, 16, 7), PartPose.offsetAndRotation(0, 0, 0, 0, -1.5708F, 0));
        baseConnector2.addOrReplaceChild("base_connector_r2", CubeListBuilder.create()
                .texOffs(424, 373).addBox(-23, -8, 0, 46, 11, 12), PartPose.offsetAndRotation(0, -8, -48, 0.3927F, 0, 0));
        var baseConnector = base.addOrReplaceChild("base_connector", CubeListBuilder.create()
                .texOffs(424, 396).addBox(-24, -16, -55, 48, 16, 7), PartPose.ZERO);
        baseConnector.addOrReplaceChild("base_connector_r3", CubeListBuilder.create()
                .texOffs(424, 373).addBox(-23, -8, 0, 46, 11, 12), PartPose.offsetAndRotation(0, -8, -48, 0.3927F, 0, 0));
        var ports = base.addOrReplaceChild("ports", CubeListBuilder.create(), PartPose.ZERO);
        ports.addOrReplaceChild("ports_1", CubeListBuilder.create()
                .texOffs(456, 496).addBox(-5, -13, -56, 10, 10, 1)
                .texOffs(256, 500).addBox(-20, -12, -56, 8, 8, 1)
                .texOffs(256, 500).addBox(12, -12, -56, 8, 8, 1), PartPose.ZERO);
        ports.addOrReplaceChild("ports_2", CubeListBuilder.create()
                .texOffs(456, 496).addBox(-5, -13, 55, 10, 10, 1)
                .texOffs(256, 500).addBox(-20, -12, 55, 8, 8, 1)
                .texOffs(256, 500).addBox(12, -12, 55, 8, 8, 1), PartPose.offsetAndRotation(0, 0, 0, 0, -1.5708F, 0));
        ports.addOrReplaceChild("ports_3", CubeListBuilder.create()
                .texOffs(456, 496).addBox(-5, -13, 55, 10, 10, 1)
                .texOffs(256, 500).addBox(-20, -12, 55, 8, 8, 1)
                .texOffs(256, 500).addBox(12, -12, 55, 8, 8, 1), PartPose.offsetAndRotation(0, 0, 0, 0, 1.5708F, 0));
        ports.addOrReplaceChild("ports_4", CubeListBuilder.create()
                .texOffs(256, 500).addBox(-20, -12, -56, 8, 8, 1)
                .texOffs(256, 500).addBox(12, -12, -56, 8, 8, 1), PartPose.offsetAndRotation(0, 0, 0, 0, -3.1416F, 0));
        var controller = base.addOrReplaceChild("controller", CubeListBuilder.create()
                .texOffs(474, 335).addBox(-2.5F, -21, 45.5F, 5, 5, 1)
                .texOffs(404, 240).addBox(-8.5F, -25, 45.5F, 17, 4, 1)
                .texOffs(448, 419).addBox(-24, -16, 48, 16, 16, 7)
                .texOffs(448, 419).mirror().addBox(8, -16, 48, 16, 16, 7).mirror(false)
                .texOffs(456, 465).addBox(-8, -13, 48, 16, 13, 6)
                .texOffs(424, 342).addBox(-24, -32, 37, 48, 24, 7)
                .texOffs(318, 424).addBox(-24, -34, 37, 48, 2, 17)
                .texOffs(456, 484).addBox(-7, -28, 46.5F, 14, 10, 2), PartPose.ZERO);
        controller.addOrReplaceChild("screen3_r1", CubeListBuilder.create()
                .texOffs(456, 484).addBox(0.5F, -10, 1, 14, 10, 2)
                .texOffs(448, 335).addBox(0, -7, 0, 12, 4, 1), PartPose.offsetAndRotation(8.5F, -18, 45.5F, 0, -0.3927F, 0));
        controller.addOrReplaceChild("screen1_r1", CubeListBuilder.create()
                .texOffs(456, 484).addBox(-14.5F, -10, 1, 14, 10, 2)
                .texOffs(424, 419).addBox(-11, -7, 0, 11, 4, 1), PartPose.offsetAndRotation(-8.5F, -18, 45.5F, 0, 0.3927F, 0));
        controller.addOrReplaceChild("base_connector_r4", CubeListBuilder.create()
                .texOffs(424, 373).addBox(-23, -8, -12, 46, 11, 12), PartPose.offsetAndRotation(0, -8, 48, -0.3927F, 0, 0));
        controller.addOrReplaceChild("keyboard_r1", CubeListBuilder.create()
                .texOffs(448, 328).addBox(-7, -3.2F, -5, 14, 1, 6), PartPose.offsetAndRotation(0, -12, 51, -0.3927F, 0, 0));
        return LayerDefinition.create(mesh, 1024, 1024).bakeRoot();
    }
}
