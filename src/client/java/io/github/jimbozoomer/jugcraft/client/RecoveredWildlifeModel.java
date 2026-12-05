package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.*;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.animation.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

/** Native model data recovered from the owner's October 19 exports, without UV reinterpretation. */
public final class RecoveredWildlifeModel extends EntityModel<RecoveredWildlifeRenderer.State> {
    private final String name;
    final YoungWildlife young;
    private final boolean suppliedLook;
    private final Map<String, ModelPart> parts;
    private final Map<String,String> parents=new HashMap<>();
    private final Map<String, KeyframeAnimation> actions = new HashMap<>();
    private final ModelPart look;
    private final JsonArray motions;
    private final JsonArray expressions;
    private final JsonArray poses;

    public static JsonObject read(String name) {
        try (var reader = Minecraft.getInstance().getResourceManager()
                .getResourceOrThrow(Jugcraft.id(name.startsWith("recovered/")
                        ? "recovered_creatures/" + name.substring(10) + ".json"
                        : "wildlife_models/" + name + ".json")).openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read supplied wildlife model " + name, exception);
        }
    }

    public RecoveredWildlifeModel(String name) { this(name, read(name)); }

    private RecoveredWildlifeModel(String name, JsonObject data) {
        super(bake(data), Set.of("jellyfish","recovered/beasts_modelspectre","recovered/beasts_modelcosmicjelly","recovered/caves_gummybearmodel").contains(name)
                ? net.minecraft.client.renderer.rendertype.RenderTypes::entityTranslucent
                : net.minecraft.client.renderer.rendertype.RenderTypes::entityCutout);
        this.name = name;
        young = YoungWildlife.forModel(name);
        motions = data.has("motions") ? data.getAsJsonArray("motions") : new JsonArray();
        expressions = data.has("expressions") ? data.getAsJsonArray("expressions") : new JsonArray();
        poses = data.has("poses") ? data.getAsJsonArray("poses") : new JsonArray();
        // The expression tree is immutable. Avoid serializing it for every animal on every frame.
        suppliedLook = expressions.asList().stream().anyMatch(e -> {
            String text = e.getAsJsonObject().get("value").toString();
            return text.contains("\"pitch\"") || text.contains("\"yaw\"");
        });
        parts = new HashMap<>();
        var lookup = root.createPartLookup();
        for (var element : data.getAsJsonArray("parts")) {
            String bone = element.getAsJsonObject().get("name").getAsString();
            parts.put(bone, lookup.apply(bone));
            parents.put(bone,element.getAsJsonObject().get("parent").getAsString());
        }
        // Vanilla's lookup reserves "root" for the part on which it is called.
        // The authored animation root is the child named root, not the mesh wrapper.
        String rootName = data.get("animationRoot").getAsString();
        var animationRoot = rootName.equals("root") && root.hasChild("root") ? root.getChild("root") : root;
        if (root.hasChild("root")) parts.put("root", root.getChild("root"));
        look = parts.get(data.get("headLook").getAsString());
        var animationLookup = animationRoot.createPartLookup();
        data.getAsJsonObject("actions").entrySet().forEach(entry -> {
            var definition = animation(entry.getValue().getAsJsonObject());
            var present = new LinkedHashMap<String, List<AnimationChannel>>();
            definition.boneAnimations().forEach((bone, channels) -> {
                if (animationLookup.apply(bone) != null) present.put(bone, channels);
            });
            actions.put(entry.getKey(), new AnimationDefinition(definition.lengthInSeconds(),
                    definition.looping(), present).bake(animationRoot));
        });
    }

    private static float f(JsonArray array, int index) { return array.get(index).getAsFloat(); }

    static ModelPart bake(JsonObject data) {
        var mesh = new MeshDefinition();
        var definitions = new HashMap<String, PartDefinition>();
        definitions.put("$mesh", mesh.getRoot());
        for (var element : data.getAsJsonArray("parts")) {
            var part = element.getAsJsonObject();
            var cubes = CubeListBuilder.create();
            for (var cubeElement : part.getAsJsonArray("cubes")) {
                var cube = cubeElement.getAsJsonObject();
                var box = cube.getAsJsonArray("box");
                var uv = cube.getAsJsonArray("uv");
                var inflate = cube.getAsJsonArray("inflate");
                cubes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt())
                        .mirror(cube.get("mirror").getAsBoolean())
                        .addBox(f(box, 0), f(box, 1), f(box, 2), f(box, 3), f(box, 4), f(box, 5),
                                new CubeDeformation(f(inflate, 0), f(inflate, 1), f(inflate, 2)));
            }
            var pose = part.getAsJsonArray("pose");
            var parent = definitions.get(part.get("parent").getAsString());
            String name = part.get("name").getAsString();
            definitions.put(name, parent.addOrReplaceChild(name, cubes,
                    PartPose.offsetAndRotation(f(pose, 0), f(pose, 1), f(pose, 2), f(pose, 3), f(pose, 4), f(pose, 5))));
        }
        var size = data.getAsJsonArray("textureSize");
        var layer=LayerDefinition.create(mesh, size.get(0).getAsInt(), size.get(1).getAsInt());
        if(data.has("vanillaCreeperMinion"))layer=layer.apply(new net.minecraft.client.model.BabyModelTransform(false,9,0,Set.of("head")));
        return layer.bakeRoot();
    }

    /** Keep authored root channels on the real bone, without losing sibling controller bones. */
    static KeyframeAnimation recoveredAnimation(JsonObject clip,ModelPart mesh){
        var definition=animation(clip);
        if(!mesh.hasChild("root"))return definition.bake(mesh);
        var channels=new LinkedHashMap<String,List<AnimationChannel>>();
        definition.boneAnimations().forEach((name,track)->channels.put(name.equals("root")?"jugcraft_authored_root":name,track));
        var lookup=new ModelPart(List.of(),Map.of("jugcraft_authored_root",mesh.getChild("root"),"jugcraft_source_mesh",mesh));
        return new AnimationDefinition(definition.lengthInSeconds(),definition.looping(),channels).bake(lookup);
    }
    static java.util.function.Function<String,ModelPart> recoveredLookup(ModelPart mesh){
        var lookup=mesh.createPartLookup();return name->name.equals("root")&&mesh.hasChild("root")?mesh.getChild("root"):lookup.apply(name);
    }

    static AnimationDefinition animation(JsonObject clip) {
        var builder = AnimationDefinition.Builder.withLength(clip.get("length").getAsFloat());
        // Several supplied poses are marked looping with a zero-length timeline.
        // Treat them as static poses; modulo zero would otherwise produce NaN transforms.
        if (clip.get("loop").getAsBoolean() && clip.get("length").getAsFloat() > 0) builder.looping();
        for (var element : clip.getAsJsonArray("channels")) {
            var channel = element.getAsJsonObject();
            String target = channel.get("target").getAsString();
            var frames = new ArrayList<Keyframe>();
            for (var frameElement : channel.getAsJsonArray("frames")) {
                var frame = frameElement.getAsJsonObject();
                var v = frame.getAsJsonArray("vector");
                var vector = switch (target) {
                    case "POSITION" -> KeyframeAnimations.posVec(f(v, 0), f(v, 1), f(v, 2));
                    case "ROTATION" -> KeyframeAnimations.degreeVec(f(v, 0), f(v, 1), f(v, 2));
                    case "SCALE" -> KeyframeAnimations.scaleVec(f(v, 0), f(v, 1), f(v, 2));
                    default -> throw new IllegalArgumentException(target);
                };
                frames.add(new Keyframe(frame.get("time").getAsFloat(), vector,
                        frame.get("interpolation").getAsString().equals("CATMULLROM")
                                ? AnimationChannel.Interpolations.CATMULLROM : AnimationChannel.Interpolations.LINEAR));
            }
            var destination = switch (target) {
                case "POSITION" -> AnimationChannel.Targets.POSITION;
                case "ROTATION" -> AnimationChannel.Targets.ROTATION;
                case "SCALE" -> AnimationChannel.Targets.SCALE;
                default -> throw new IllegalArgumentException(target);
            };
            builder.addAnimation(channel.get("bone").getAsString(),
                    new AnimationChannel(destination, frames.toArray(Keyframe[]::new)));
        }
        return builder.build();
    }

    private void visible(String name, boolean visible) {
        var part = parts.get(name);
        if (part != null) part.visible = visible;
    }

    public boolean poseHand(com.mojang.blaze3d.vertex.PoseStack pose, boolean left) {
        String bone=null;
        for(String candidate:left?List.of("left_arm","arm_left","leftArm"):List.of("right_arm","arm_right","rightArm"))
            if(parts.containsKey(candidate)){bone=candidate;break;}
        if(bone==null)return false;
        var chain=new ArrayList<ModelPart>();
        for(int i=0;bone!=null&&!bone.equals("$mesh")&&i<64;i++){var part=parts.get(bone);if(part==null)return false;chain.add(part);bone=parents.get(bone);}
        for(int i=chain.size()-1;i>=0;i--)chain.get(i).translateAndRotate(pose);
        return true;
    }

    @Override public void setupAnim(RecoveredWildlifeRenderer.State state) {
        super.setupAnim(state);
        for (var part : allParts()) { part.visible = true; part.skipDraw = false; }
        if (name.startsWith("recovered/")) {
            recovered(state);
            return;
        }
        // These are alternate meshes, not decoration: showing both destroys the face/shell.
        for (String hidden : List.of("asleep", "sleep", "angry", "angrySnout", "head_angry", "snout_angry",
                "shearedBody", "saucyArm", "honeyArm", "berryArm", "snout_berries", "snout_honey",
                "left_arm_berries", "right_arm_berries", "left_arm_honey", "right_arm_honey", "rolled", "mound")) visible(hidden, false);
        for (String saddle : List.of("saddle", "saddleFront", "bridle")) visible(saddle, state.saddled);
        for (String chest : List.of("chest", "chests", "leftChest", "rightChest")) visible(chest, state.chested);
        visible("reinsR", state.saddled && state.ridden);
        visible("reinsL", state.saddled && state.ridden);
        if (name.equals("catfish")) { visible("hat", false); visible("open", false); }
        if (name.equals("rhino")) {
            visible("big_horn", !state.isBaby); visible("small_horn", !state.isBaby); visible("baby_horn", state.isBaby);
        }
        if (name.equals("snake")) visible("tail4", state.skin.contains("rattle"));
        boolean biting=state.combat>.03f;
        boolean angry=state.alert || biting;
        boolean honey=state.actionTime>=0 && state.action.equals("taste_honey");
        boolean berries=state.actionTime>=0 && state.action.equals("taste_berries");
        boolean eating=(honey || berries) && !angry;
        float rest=actions.containsKey("sleep") && !angry && !eating ? state.rest : 0;
        boolean asleep=rest>.55f;
        visible("awake",!asleep && !angry);
        visible("sleep",asleep);
        visible("asleep",asleep);
        visible("angry",angry);
        if (!parts.containsKey("angry")) visible("awake",!asleep);
        if (name.startsWith("bear") || name.startsWith("blackbear")) visible("bell",false);
        if (name.equals("bear")) {
            visible("normalSnout",!angry);
            visible("angrySnout",angry);
            visible("normalArm",!eating);
            visible("saucyArm",eating);
            visible("honeyArm",honey);
            visible("berryArm",berries);
        }
        if (name.equals("blackbear")) {
            visible("head_angry",angry);
            visible("snout_angry",angry);
            for (String part:List.of("snout","left_arm","right_arm")) {
                // The variant meshes are children. Hide only the plain cubes.
                parts.get(part).skipDraw=eating || (angry && part.equals("snout"));
                visible(part+"_berries",eating && berries);
                visible(part+"_honey",eating && honey);
            }
        }
        if (name.equals("snake")) {
            boolean wide=state.skin.contains("rattle");
            visible("awake",!wide && !asleep);
            visible("awakeWide",wide && !asleep);
            visible("asleep",!wide && asleep);
            visible("asleepWide",wide && asleep);
        }
        if (name.equals("catfish")) { visible("normal",!biting); visible("open",biting); }
        if (name.equals("snail") && state.isBaby && parts.containsKey("eyes")) {
            var eyes = parts.get("eyes"); eyes.xScale = eyes.yScale = eyes.zScale = 1.5F;
        }
        String moving = state.flying ? "fly" : state.isInWater && actions.containsKey("swim") ? "swim" : "walk";
        if (state.aquatic && !state.isInWater && actions.containsKey("flop")) moving = "flop";
        float movement = Mth.clamp(state.walkAnimationSpeed * 4, 0, 1);
        if (state.flying || moving.equals("flop")) movement = 1;
        if (state.aquatic && state.isInWater) movement = Math.max(Math.max(0.2F, state.fastSwim), movement);
        long time = (long)(state.ageInTicks * 50);
        if (startle(state.startled)) return;
        if (habitatPose(state)) return;
        if (eating && actions.containsKey("eat")) {
            actions.get("eat").apply((long)(state.actionTime*50),1);
            return;
        }
        if (movement>.75f && moving.equals("walk") && actions.containsKey("run")
                && (state.running || state.walkAnimationSpeed>.4f)) moving="run";
        if (rest>0) {
            String sleep=(state.visualSeed&1)==1 && actions.containsKey("sleep2")?"sleep2":"sleep";
            actions.get(sleep).apply(time,rest);
            if (rest>=1) return;
        }
        if (state.sitting && actions.containsKey("sit")) {
            actions.get("sit").apply(time, 1);
        } else {
            var motion = actions.get(moving);
            var idle = actions.get(name.equals("clam")?"idle_open":"idle");
            float weight=1-rest;
            if (idle != null) idle.apply(time, weight*(motion == null ? 1 : 1 - movement));
            float fast=state.isInWater && actions.containsKey("swim_fast")?state.fastSwim:0;
            if (motion != null) motion.apply(time, weight*movement*(1-fast));
            if (fast>0) actions.get("swim_fast").apply(time,weight*movement*fast);
            if (state.still && !angry && rest==0 && movement<.05f) fidget(time,state.visualSeed);
            if (name.equals("snake") && angry && state.skin.contains("rattle")) actions.get("rattle").apply(time,1);
            if (biting && actions.containsKey("attack")) {
                actions.get("attack").apply((long)(state.strike*500),state.combat);
            }
        }
        if (look != null && !state.sitting) {
            look.xRot += (1-rest)*Mth.clamp(state.xRot, -35, 35) * Mth.DEG_TO_RAD;
            look.yRot += (1-rest)*Mth.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD;
        }
    }

    private boolean habitatPose(RecoveredWildlifeRenderer.State state) {
        if(state.habitatWeight<=0 || state.isBaby)return false;
        long t=(long)(50*state.habitatTime);
        float w=state.habitatWeight;
        switch(state.habitat) {
            case BURROW -> {
                if(!actions.containsKey("dig_down")||!actions.containsKey("dig_up"))return false;
                // The mound is a sibling mesh. The source shrinks the mole while raising the soil.
                visible("mound",true);
                if(t<1600)actions.get("dig_down").apply(Math.min(t,1000),1);
                else actions.get("dig_up").apply(Math.min(1000,t-1600),1);
                return true;
            }
            case BURY -> {
                if(!actions.containsKey("bury_head"))return false;
                actions.get("bury_head").apply(Math.clamp(Math.min(t,2900-t),0L,790L),1);
                return true;
            }
            case FLAP -> {
                if(actions.containsKey("flap"))actions.get("flap").apply(t,w);
                return false;
            }
            case BASK, DIG, STRANDED, FIN -> {
                String clip=switch(state.habitat) {
                    case BASK -> "bask";
                    case DIG -> "dig";
                    case STRANDED -> "land";
                    default -> "swim_idle_event";
                };
                if(!actions.containsKey(clip))return false;
                actions.get(clip).apply(t,w);
                var base=actions.get(state.isInWater?"swim":"idle");
                if(w<1 && base!=null)base.apply(t,1-w);
                return true;
            }
            default -> { return false; }
        }
    }

    // Offset the short gestures so a herd does not move in unison.
    private void fidget(long time,long seed) {
        long t=Math.floorMod(time+seed,11200L);
        String key=switch(name) {
            case "bear","bearbaby","blackbear","blackbearbaby" -> "sniff";
            case "snake" -> "tongue";
            case "rat" -> "standing";
            case "deer","deerbaby" -> "eat";
            case "turkey" -> "picking_on_ground";
            case "rhino" -> "foot";
            case "hedgehog" -> "idle_event";
            default -> "";
        };
        long end=switch(key) {
            case "tongue","idle_event" -> 900;
            case "standing","eat","picking_on_ground" -> 2600;
            default -> 1550;
        };
        if (t<end && actions.containsKey(key))
            actions.get(key).apply(t,Math.min(1,Math.min(t,end-t)/180f));
    }

    // The hedgehog curves scale both meshes through the handoff. For shells
    // without a held loop, the last frame keeps the animal tucked inside.
    private boolean startle(float ticks) {
        if (ticks<0) return false;
        long t=(long)(ticks*50);
        switch(name) {
            case "hedgehog" -> {
                visible("rolled",true);
                if (t<3450) actions.get("hide").apply(Math.min(t,500),1);
                else actions.get("unhide").apply(t-3450,1);
            }
            case "crab" -> {
                if (t<900) actions.get("hide").apply(t,1);
                else if (t<1600) actions.get("hide_loop").apply(t,1);
                else if (t<2800) actions.get("hide_peek").apply(t-1600,1);
                else if (t<3500) actions.get("hide_loop").apply(t,1);
                else actions.get("unhide").apply(t-3500,1);
            }
            case "snail","giantisopod" -> {
                if (name.equals("giantisopod")) visible("rolled",true);
                if (t<3200) actions.get("hide_start").apply(t,1);
                else actions.get("hide_end").apply(t-3200,1);
            }
            case "clam" -> {
                if (t<500) actions.get("close").apply(t,1);
                else if (t<2750) actions.get("idle_closed").apply(t,1);
                else actions.get("open").apply(t-2750,1);
            }
            case "tortoise" -> actions.get("hide").apply(Math.min(t,4000-t),1);
            default -> { return false; }
        }
        return true;
    }

    private void recovered(RecoveredWildlifeRenderer.State state) {
        // Equipment geometry is part of several original meshes, but must not
        // appear until the corresponding equipment is actually installed.
        if (name.endsWith("modelelephant")) {
            visible("cabin", state.saddled);
            visible("left_chest", state.chested);
            visible("right_chest", state.chested);
        }
        if (name.endsWith("candicornmodel")) visible("saddle", state.saddled);
        if (name.endsWith("modelgrizzlybear")) {
            visible("hat", state.skin.contains("freddy"));
            visible("microphone", state.skin.contains("freddy"));
        }
        for(var element:poses){
            var pose=element.getAsJsonObject();var part=parts.get(pose.get("bone").getAsString());if(part==null)continue;
            if(pose.has("when") && expression(pose.get("when"),state,0)==0)continue;
            float weight=pose.has("weight")?Mth.clamp(expression(pose.get("weight"),state,0),0,1):switch(pose.get("state").getAsString()){case "sit" -> state.sitProgress;case "swim" -> state.isInWater?1:0;case "fly" -> state.flying?1:0;default -> 0;};
            var v=pose.getAsJsonArray("value");
            if(pose.get("target").getAsString().equals("rotation")){part.xRot+=f(v,0)*weight;part.yRot+=f(v,1)*weight;part.zRot+=f(v,2)*weight;}
            else{part.x+=f(v,0)*weight;part.y+=f(v,1)*weight;part.z+=f(v,2)*weight;}
        }
        float amount = state.sitting ? 0 : Mth.clamp(state.walkAnimationSpeed, 0, 1);
        if (state.flying || state.aquatic && state.isInWater) amount = Math.max(.3F, amount);
        for (var element : motions) {
            var motion = element.getAsJsonObject();
            if (motion.has("when") && expression(motion.get("when"), state, 0) == 0) continue;
            var part = parts.get(motion.get("bone").getAsString());
            if (part == null) continue;
            float clock = expression(motion.get("clock"),state,0);
            float weight = expression(motion.get("amount"),state,0);
            float speed = expression(motion.get("speed"),state,0), degree = expression(motion.get("degree"),state,0);
            boolean invert = motion.get("invert").getAsBoolean();
            String kind = motion.get("kind").getAsString();
            if (kind.equals("bob")) {
                float value = Mth.sin(clock * speed) * degree * weight;
                part.y += invert ? -Math.abs(value) : value - degree * weight;
            } else {
                float value = Mth.cos(clock * speed + expression(motion.get("phase"),state,0)) * degree * weight;
                value += expression(motion.get("bias"),state,0) * weight;
                if(invert)value=-value;
                switch (kind) { case "walk" -> part.xRot += value; case "swing" -> part.yRot += value; case "flap" -> part.zRot += value; }
            }
        }
        for (var element : expressions) {
            var e = element.getAsJsonObject(); var part = parts.get(e.get("bone").getAsString());
            if (part == null) continue;
            if(e.has("when") && expression(e.get("when"),state,0)==0)continue;
            String target = e.get("target").getAsString(), op = e.get("op").getAsString();
            float old = switch (target) { case "xRot" -> part.xRot; case "yRot" -> part.yRot; case "zRot" -> part.zRot; case "xScale" -> part.xScale; case "yScale" -> part.yScale; case "zScale" -> part.zScale; case "x" -> part.x; case "y" -> part.y; default -> part.z; };
            float value = expression(e.get("value"), state, 0);
            if (op.equals("+=")) value += old; else if (op.equals("-=")) value = old - value;
            if (!Float.isFinite(value)) continue;
            switch (target) { case "xRot" -> part.xRot=value; case "yRot" -> part.yRot=value; case "zRot" -> part.zRot=value; case "xScale" -> part.xScale=value; case "yScale" -> part.yScale=value; case "zScale" -> part.zScale=value; case "x" -> part.x=value; case "y" -> part.y=value; case "z" -> part.z=value; }
        }
        var clip = actions.get(state.action);
        if (clip != null && state.actionTime >= 0) clip.apply((long)(state.actionTime * 50), 1);
        RecoveredMutantPoses.apply(name,state,parts);
        if (state.musicBlend>0) WildlifeMusic.pose(name,state,parts);
        if (name.endsWith("modelmurmurhead")) {
            // Keep the source's paired rest rotations together. Applying only Z
            // inverts the hair; the entity-specific lag solver is not bound yet.
            for (String bone : java.util.List.of("backHair", "rightHair", "leftHair")) {
                var hair = parts.get(bone);
                if (hair == null) continue;
                if (state.ageInTicks > 5) {
                    hair.xRot += 174 * Mth.DEG_TO_RAD;
                    hair.zRot -= Mth.PI;
                }
                if (bone.equals("backHair")) hair.xRot += Mth.cos(state.ageInTicks * .05F) * .05F - .05F;
                else hair.zRot += (Mth.cos(state.ageInTicks * .05F + 1) * .05F + .05F) * (bone.equals("leftHair") ? -1 : 1);
            }
        }
        if (state.isBaby && young != null) young.apply(name, parts);
        if (look != null && !state.sitting && !suppliedLook) {
            look.xRot += Mth.clamp(state.xRot, -35, 35) * Mth.DEG_TO_RAD;
            look.yRot += Mth.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD;
        }
    }

    private static float expression(JsonElement value, RecoveredWildlifeRenderer.State state, int depth) {
        if (depth > 32) return 0;
        if (value.isJsonPrimitive()) {
            var p=value.getAsJsonPrimitive(); if (p.isNumber()) return p.getAsFloat();
            return switch(p.getAsString()) { case "flap" -> state.flap; case "swoop" -> state.swoop; case "motion_pitch" -> state.motionPitch; case "charge" -> state.charge; case "combat" -> state.combat; case "jump" -> state.jump; case "squish" -> state.squish; case "propeller" -> state.propeller; case "body_yaw" -> state.sourceYaw; case "ground" -> state.onGround ? 1 : 0; case "stand" -> state.onGround && state.isInWater ? 1 : 0; case "sleep" -> state.sleeping ? 1 : 0; case "run" -> state.running ? 1 : 0; case "land" -> state.isInWater ? 0 : 1; case "segment" -> state.segmentIndex; case "walk" -> state.walkAnimationPos; case "move" -> state.sitting ? 0 : state.walkAnimationSpeed; case "age" -> state.ageInTicks; case "pitch" -> state.xRot; case "yaw" -> state.yRot; case "sit" -> state.sitProgress; case "swim" -> state.isInWater ? 1 : 0; case "fly" -> state.flying ? 1 : 0; case "baby" -> state.isBaby ? 1 : 0; case "freddy" -> state.skin.contains("freddy") ? 1 : 0; case "eat" -> state.actionTime >= 0 && (state.action.contains("eat") || state.action.contains("chew")) ? 1 : 0; default -> 0; };
        }
        var a=value.getAsJsonArray();float left=expression(a.get(1),state,depth+1);
        if(a.get(0).getAsString().equals("select"))return expression(a.get(left!=0?2:3),state,depth+1);
        float right=a.size()>2?expression(a.get(2),state,depth+1):0;
        return switch(a.get(0).getAsString()) { case "+" -> left+right; case "-" -> left-right; case "*" -> left*right; case "/" -> right==0?0:left/right; case "cos" -> Mth.cos(left); case "sin" -> Mth.sin(left); case "abs" -> Math.abs(left); case "min" -> Math.min(left,right); case "max" -> Math.max(left,right); case "!" -> left==0?1:0; case "&&" -> left!=0&&right!=0?1:0; case "||" -> left!=0||right!=0?1:0; case "==" -> left==right?1:0; case "!=" -> left!=right?1:0; case ">" -> left>right?1:0; case "<" -> left<right?1:0; case ">=" -> left>=right?1:0; case "<=" -> left<=right?1:0; default -> 0; };
    }
}
