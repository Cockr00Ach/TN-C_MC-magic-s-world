package com.tnc.tnc.npc.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.tnc.tnc.npc.TnDialogueNpc;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Vector3f;
import java.io.IOException;
import java.util.HashMap;

/** Cava's box-UV workshop outfit is baked once per model reload, in vanilla's lit entity pipeline. */
public final class CavaSmithRenderer extends HumanoidMobRenderer<TnDialogueNpc, CavaSmithRenderer.SmithModel> {
    private static final ResourceLocation GEOMETRY = ResourceLocation.fromNamespaceAndPath("tnc", "geo/entity/cava.geo.json");
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/cava_bedrock.png");

    static EntityRenderer<TnDialogueNpc> create(EntityRendererProvider.Context context) {
        return create(context, SKIN, GEOMETRY);
    }

    /**
     * 同一个矮人模型、换一张皮 —— 新增矮人 NPC 时只需要给一个 {@code textures/entity/<id>_bedrock.png}，
     * 模型（{@code cava.geo.json} 烘出来的方块 UV）完全共用，不用再复制一份几何。
     */
    static EntityRenderer<TnDialogueNpc> create(EntityRendererProvider.Context context, ResourceLocation skin,
                                                ResourceLocation geometry) {
        try {
            return new CavaSmithRenderer(context, new SmithModel(bake(context.getResourceManager(), geometry)), skin);
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().warn("Could not bake the dwarven workshop outfit; falling back to the standard skin", ex);
            return new TnNpcRenderer(context);
        }
    }

    /** 这张皮肤（矮人烘焙模型用 256×256 的那张）。 */
    private final ResourceLocation skin;

    private CavaSmithRenderer(EntityRendererProvider.Context ctx, SmithModel model, ResourceLocation skin) {
        super(ctx, model, .42f);
        this.skin = skin;
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)),
                net.minecraft.client.Minecraft.getInstance().getModelManager()));
    }

    @Override public ResourceLocation getTextureLocation(TnDialogueNpc npc) { return skin; }

    private static String partName(String bone) {
        return switch (bone) {
            case "armRight" -> "right_arm";
            case "armLeft" -> "left_arm";
            case "legRight" -> "right_leg";
            case "legLeft" -> "left_leg";
            case "hat" -> "goggles";
            default -> bone;
        };
    }

    private static Vector3f vector(JsonObject obj, String key) {
        JsonArray v = obj.getAsJsonArray(key);
        return new Vector3f(v.get(0).getAsFloat(), v.get(1).getAsFloat(), v.get(2).getAsFloat());
    }

    private static ModelPart bake(ResourceManager resources, ResourceLocation model) throws IOException {
        JsonObject geometry;
        try (var reader = resources.openAsReader(model)) {
            geometry = JsonParser.parseReader(reader).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        }
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        // Native armor/head layers expect a hat part. The actual goggles are children of the head.
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        var parents = new HashMap<String, PartDefinition>();
        var pivots = new HashMap<String, Vector3f>();
        parents.put("", root);
        pivots.put("", new Vector3f(0, 24, 0));
        for (JsonElement entry : geometry.getAsJsonArray("bones")) {
            JsonObject bone = entry.getAsJsonObject();
            String name = bone.get("name").getAsString();
            String parent = bone.has("parent") ? bone.get("parent").getAsString() : "";
            Vector3f pivot = vector(bone, "pivot"), origin = pivots.get(parent);
            var boxes = CubeListBuilder.create();
            for (JsonElement element : bone.getAsJsonArray("cubes")) {
                var cube = element.getAsJsonObject();
                Vector3f corner = vector(cube, "origin"), size = vector(cube, "size");
                var uv = cube.getAsJsonArray("uv");
                boxes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt())
                        .addBox(corner.x - pivot.x, pivot.y - corner.y - size.y, corner.z - pivot.z,
                                size.x, size.y, size.z);
            }
            var pose = PartPose.offset(pivot.x - origin.x, origin.y - pivot.y, pivot.z - origin.z);
            parents.put(name, parents.get(parent).addOrReplaceChild(partName(name), boxes, pose));
            pivots.put(name, pivot);
        }
        var desc = geometry.getAsJsonObject("description");
        return LayerDefinition.create(mesh, desc.get("texture_width").getAsInt(), desc.get("texture_height").getAsInt()).bakeRoot();
    }

    static final class SmithModel extends HumanoidModel<TnDialogueNpc> {
        private final ModelPart hammer;

        SmithModel(ModelPart root) {
            super(root);
            hammer = rightArm.getChild("smithHammer");
        }

        @Override
        public void setupAnim(TnDialogueNpc npc, float stride, float speed, float age, float yaw, float pitch) {
            // Reset the authored pivots before posing: the renderer shares the model between individuals.
            head.resetPose(); body.resetPose(); hat.resetPose();
            rightArm.resetPose(); leftArm.resetPose(); rightLeg.resetPose(); leftLeg.resetPose();
            float phase = age + (npc.getId() & 31) * 7;
            float breath = Mth.sin(phase * .068f);
            float step = Mth.cos(stride * .6662f) * speed;
            // Between breaths he turns his wrist to inspect the face of his hammer.
            float glance = Math.max(0, Mth.sin(phase * .025f));
            glance *= glance * Math.max(0, 1 - speed * 3);
            head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -.80f, .80f) - glance * .13f;
            head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -.50f, .55f) + glance * .12f;
            head.zRot = -.025f + glance * .035f;
            head.y += .055f * breath;
            body.y += .055f * breath;
            rightArm.xRot = -.16f - glance * .46f + step * .45f;
            rightArm.zRot = .058f + glance * .055f;
            leftArm.xRot = -.075f - step * .55f - .016f * breath;
            leftArm.zRot = -.065f;
            rightLeg.xRot = -step * .95f;
            leftLeg.xRot = step * .95f;
            hammer.visible = npc.getItemInHand(npc.getMainArm() == HumanoidArm.RIGHT
                    ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).isEmpty();
            hat.copyFrom(head);
        }
    }
}
