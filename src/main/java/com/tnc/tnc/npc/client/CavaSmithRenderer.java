package com.tnc.tnc.npc.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.npc.DwarfResident;
import com.tnc.tnc.npc.TnDialogueNpc;
import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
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
        if (model.forgeStroke != null) {
            // The commission also equips an actual hammer. Render just the articulated
            // hammer while this rig holds it; other held items still use the vanilla layer.
            layers.removeIf(layer -> layer.getClass() == ItemInHandLayer.class);
            addLayer(new ItemInHandLayer<TnDialogueNpc, SmithModel>(this, ctx.getItemInHandRenderer()) {
                @Override protected void renderArmWithItem(LivingEntity entity, ItemStack stack,
                        ItemDisplayContext display, HumanoidArm arm, PoseStack pose,
                        MultiBufferSource buffers, int light) {
                    if (model.forgeStroke.holdingHammer() && entity instanceof DwarfResident
                            && arm == entity.getMainArm() && stack.is(WarriorForgeContent.HAMMER)) return;
                    super.renderArmWithItem(entity, stack, display, arm, pose, buffers, light);
                }
            });
        }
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
        private final DwarfForgeStroke forgeStroke;

        SmithModel(ModelPart root) {
            super(root);
            hammer = rightArm.getChild("smithHammer");
            forgeStroke = DwarfForgeStroke.from(rightArm, body);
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
            byte stage=npc instanceof com.tnc.tnc.npc.DwarfResident smith ? smith.forgeStage() : 0;
            if (rightArm.hasChild("workToolRight")) rightArm.getChild("workToolRight").visible = stage==0;
            if (leftArm.hasChild("workToolLeft")) leftArm.getChild("workToolLeft").visible = stage==0;
            if (stage!=0) {
                float stroke=Mth.sin(phase*.20f);
                head.xRot=.36f; head.yRot*=.25f;
                switch (stage) {
                    case 1 -> { body.xRot=.10f+.08f*stroke; rightArm.xRot=leftArm.xRot=-.85f+.32f*stroke; }
                    case 2 -> {
                        if (forgeStroke == null) {
                            rightArm.xRot=-.36f-1.96f*Math.max(0,stroke); leftArm.xRot=-.69f; body.zRot=.09f*stroke;
                        }
                    }
                    case 3 -> { body.xRot=.22f; leftArm.xRot=-.55f; rightArm.xRot=-.65f+.30f*Mth.sin(phase*.085f); }
                    case 4 -> { leftArm.xRot=-.83f; rightArm.xRot=-.91f; rightArm.zRot=.10f+.19f*stroke; }
                }
            } else if (npc instanceof com.tnc.tnc.npc.DwarfResident worker && worker.working()) {
                float swing = Mth.sin(phase * .18f);
                head.xRot += .18f;
                switch (worker.trade()) {
                    case ORE_SORTER -> { leftArm.xRot = rightArm.xRot = -.85f; leftArm.zRot = rightArm.zRot = swing * .14f; }
                    case CHARCOAL_BURNER -> { rightArm.xRot = -.75f + .38f * swing; leftArm.xRot = -.45f; }
                    case HAFT_CARVER -> { leftArm.xRot = -.74f; rightArm.xRot = -.82f + .35f * swing; }
                    case LEATHERWORKER -> { leftArm.xRot = -.83f; rightArm.yRot = -.22f * swing; rightArm.xRot = -.78f; }
                    case PORTER -> { leftArm.xRot = -1.1f; rightArm.xRot = -.58f; body.zRot = .04f * swing; }
                    case RIVET_SMITH -> { leftArm.xRot = -.70f; rightArm.xRot = -.80f + .20f * swing; }
                }
            }
            if (forgeStroke != null && npc instanceof DwarfResident worker) {
                forgeStroke.apply(this, worker, stage, speed, age, step);
            }
            hammer.visible = npc.getItemInHand(npc.getMainArm() == HumanoidArm.RIGHT
                    ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).isEmpty();
            hat.copyFrom(head);
        }
    }
}
