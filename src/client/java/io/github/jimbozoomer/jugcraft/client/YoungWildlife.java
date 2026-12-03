package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Juvenile poses from the owner's October Beasts and Caves model render methods.
 * Scale the shared mesh after animation so the eyes, jaws and equipment follow
 * the animated parent. Model.setupAnim resets the parts before the next animal.
 */
record YoungWildlife(float size, float floor, float forward, String primary, float factor) {
    private static YoungWildlife head(float factor) {
        return new YoungWildlife(.5f, 1.5f, 0, "head", factor);
    }

    static YoungWildlife forModel(String id) {
        return switch (id) {
            case "recovered/beasts_modelanteater", "recovered/beasts_modelbaldeagle",
                 "recovered/beasts_modelbluejay", "recovered/beasts_modelgorilla",
                 "recovered/beasts_modelsugarglider", "recovered/beasts_modelterrapin" -> head(1.35f);
            case "recovered/beasts_modelcrow", "recovered/beasts_modelseagull",
                 "recovered/beasts_modelsnowleopard" -> head(1.45f);
            case "recovered/beasts_modelfroststalker", "recovered/beasts_modeltiger",
                 "recovered/caves_grottoceratopsmodel", "recovered/caves_gummybearmodel",
                 "recovered/caves_raycatmodel", "recovered/caves_vallumraptormodel" -> head(1.5f);
            case "recovered/beasts_modelkangaroo", "recovered/beasts_modelplatypus",
                 "recovered/beasts_modelraccoon", "recovered/beasts_modelseal",
                 "recovered/beasts_modeltasmaniandevil" -> head(1.65f);
            case "recovered/beasts_modeltoucan" -> head(1.24f);
            case "recovered/beasts_modelcosmaw" -> new YoungWildlife(.5f,1.5f,0,"eyesBase",1.5f);
            case "recovered/beasts_modelroadrunner" -> new YoungWildlife(.5f,1.5f,.125f,"neck",1.75f);
            case "recovered/beasts_modelcachalotwhale" -> new YoungWildlife(.5f,1.5f,.125f,"head",1.25f);
            case "recovered/beasts_modellaviathan" -> new YoungWildlife(.5f,1.5f,.125f,"head",1.45f);
            case "recovered/beasts_modelleafcutterant", "recovered/beasts_modelleafcutterantqueen" ->
                    new YoungWildlife(.5f,1.5f,.125f,"head",1.5f);
            case "recovered/beasts_modelgazelle", "recovered/beasts_modelcapuchinmonkey" ->
                    new YoungWildlife(.5f,1.5f,.125f,"head",1.75f);
            case "recovered/beasts_modelmantisshrimp" -> new YoungWildlife(.5f,1.5f,.125f,"eye_left",1.15f);
            case "recovered/beasts_modelpotoo", "recovered/beasts_modelrainfrog" ->
                    new YoungWildlife(.5f,1.5f,.125f,"left_eye",1.25f);
            case "recovered/beasts_modelmungus" -> new YoungWildlife(.5f,1.5f,.125f,"eye",1.5f);
            case "recovered/beasts_modelmudskipper" -> new YoungWildlife(.5f,1.4f,0,"head",1.45f);
            case "recovered/beasts_modelrhinoceros" -> new YoungWildlife(.5f,1.3f,0,"head",1.35f);
            case "recovered/beasts_modelmanedwolf" -> new YoungWildlife(.65f,1,.125f,"head",1.35f);
            case "recovered/beasts_modelskunk", "recovered/beasts_modelcockroach" ->
                    new YoungWildlife(.65f,.815f,.125f,"head",1.5f);
            case "recovered/beasts_modeltusklin" -> new YoungWildlife(.45f,1.6f,.125f,"head",1.6f);
            case "recovered/caves_candicornmodel" -> new YoungWildlife(.45f,1.25f,.125f,"head",1.35f);
            case "recovered/beasts_modelmoose" -> new YoungWildlife(.35f,2.25f,.125f,"head",1.35f);
            case "recovered/beasts_modelelephant", "recovered/beasts_modelemu" ->
                    new YoungWildlife(.35f,2.8f,0,"head",1.5f);
            case "recovered/beasts_modelendergrade", "recovered/beasts_modelgrizzlybear",
                 "recovered/beasts_modelhummingbird", "recovered/beasts_modelkomododragon",
                 "recovered/beasts_modelrattlesnake" -> new YoungWildlife(.35f,2.75f,.125f,"head",1.75f);
            case "recovered/caves_subterranodonmodel" -> new YoungWildlife(.35f,2.75f,.125f,"head",1.5f);
            case "recovered/beasts_modelcaiman" -> new YoungWildlife(.25f,4.5f,.125f,"head",1.25f);
            case "recovered/beasts_modelalligatorsnappingturtle" -> new YoungWildlife(.25f,4.5f,.125f,"head",1.5f);
            case "recovered/caves_relicheirusmodel", "recovered/caves_tremorsaurusmodel" ->
                    new YoungWildlife(.25f,4.5f,0,"head",1.5f);
            case "recovered/beasts_modelcrocodile" -> new YoungWildlife(.15f,8.5f,.125f,"head",1.5f);
            case "recovered/caves_atlatitanmodel" -> new YoungWildlife(.15f,8.55f,0,"head",2);
            case "recovered/caves_tremorzillamodel" -> new YoungWildlife(.15f,8.55f,0,"head",1.5f);
            default -> null;
        };
    }

    void scale(PoseStack pose) {
        // The original transforms ran *after* the renderer shifted the mesh
        // up 24 pixels. Minecraft now calls scale before that shift.
        pose.scale(size, size, size);
        pose.translate(0, floor + 1.5f - 1.5f / size, forward);
    }

    private static void enlarge(ModelPart part, float amount) {
        part.xScale *= amount;
        part.yScale *= amount;
        part.zScale *= amount;
    }

    private static void legs(Map<String, ModelPart> parts, float height, String a, String b, String c, String d) {
        parts.get(a).yScale *= height;
        parts.get(b).yScale *= height;
        parts.get(c).yScale *= height;
        parts.get(d).yScale *= height;
    }

    void apply(String id, Map<String, ModelPart> parts) {
        enlarge(parts.get(primary), factor);
        switch (id) {
            case "recovered/beasts_modelpotoo", "recovered/beasts_modelrainfrog" -> enlarge(parts.get("right_eye"), factor);
            case "recovered/beasts_modelmantisshrimp" -> enlarge(parts.get("eye_right"), factor);
            case "recovered/beasts_modelmungus" -> enlarge(parts.get("nose"), factor);
            case "recovered/beasts_modelfroststalker" -> parts.get("horn").visible = false;
            case "recovered/beasts_modelgazelle" -> {
                enlarge(parts.get("hornL"), .4f);
                enlarge(parts.get("hornR"), .4f);
            }
            case "recovered/beasts_modelelephant" -> {
                parts.get("head").y = -10;
                enlarge(parts.get("tail"), 1.5f);
                enlarge(parts.get("trunk1"), .75f);
                parts.get("left_tusk").visible = parts.get("right_tusk").visible = false;
                parts.get("left_megatusk").visible = parts.get("right_megatusk").visible = false;
            }
            case "recovered/beasts_modelrhinoceros" -> {
                parts.get("horns").visible = false;
                legs(parts,1.3f,"leftArm","rightArm","leftLeg","rightLeg");
            }
            case "recovered/beasts_modelmoose" -> legs(parts,1.45f,"left_arm","right_arm","left_leg","right_leg");
            case "recovered/beasts_modelmanedwolf" -> legs(parts,.8f,"left_arm","right_arm","left_leg","right_leg");
            case "recovered/beasts_modeltusklin" -> {
                enlarge(parts.get("ear_left"), 2.2f);
                enlarge(parts.get("ear_right"), 2.2f);
                parts.get("tusk_left").visible = parts.get("tusk_right").visible = false;
                legs(parts,1.4f,"arm_left","arm_right","leg_left","leg_right");
            }
            case "recovered/caves_candicornmodel" -> {
                parts.get("horn").visible = false;
                legs(parts,1.5f,"left_backLeg","right_backLeg","left_frontLeg","right_frontLeg");
            }
            case "recovered/caves_atlatitanmodel" -> parts.get("head").y = 3;
        }
    }
}
