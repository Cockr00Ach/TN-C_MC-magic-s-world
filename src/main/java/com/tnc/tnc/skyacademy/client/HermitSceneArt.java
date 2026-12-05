package com.tnc.tnc.skyacademy.client;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.life.pasture.client.PastureSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class HermitSceneArt {
    static ResourceLocation asset(String path) { return ResourceLocation.fromNamespaceAndPath("tnc",path); }
    static final String[] HUMAN = {"head","body","right_arm","left_arm","right_leg","left_leg"};
    private record Key(float tick,Map<String,Vector3f> joints) {}
    static final class Track {
        private final List<Key> keys = new ArrayList<>();
        Track(String name) throws IOException {
            try (var in=Minecraft.getInstance().getResourceManager().getResourceOrThrow(asset("cinematics/"+name+".json")).openAsReader()) {
                for (var raw : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("frames")) {
                    var frame=raw.getAsJsonObject();
                    var rotations=new HashMap<String,Vector3f>();
                    frame.getAsJsonObject("joints").entrySet().forEach(e->{
                        var a=e.getValue().getAsJsonArray();
                        rotations.put(e.getKey(),new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()));
                    });
                    keys.add(new Key(frame.get("tick").getAsFloat(),rotations));
                }
            }
            if (keys.isEmpty()) throw new IOException("Empty cinematic pose track "+name);
        }
        void apply(float tick,Map<String,ModelPart> parts) {
            int index=0;
            while (index+1<keys.size() && keys.get(index+1).tick<=tick) index++;
            var from=keys.get(index);
            var to=keys.get(Math.min(keys.size()-1,index+1));
            float t=from==to?0:Mth.clamp((tick-from.tick)/(to.tick-from.tick),0,1);
            for (var entry : parts.entrySet()) {
                var a=from.joints.get(entry.getKey());
                var b=to.joints.get(entry.getKey());
                entry.getValue().setRotation(Mth.lerp(t,a==null?0:a.x,b==null?0:b.x),
                        Mth.lerp(t,a==null?0:a.y,b==null?0:b.y),Mth.lerp(t,a==null?0:a.z,b==null?0:b.z));
            }
        }
    }
    static final class Crane {
        private final PastureSkin skin;
        private final Track track;
        private final Map<String,ModelPart> parts=new HashMap<>();
        private final Map<String,String> parent=new HashMap<>();

        Crane() throws IOException {
            var mesh=new MeshDefinition();
            var defs=new HashMap<String,PartDefinition>();
            defs.put("root",mesh.getRoot());
            var parents=new ArrayList<String[]>();
            try(var in=Minecraft.getInstance().getResourceManager().getResourceOrThrow(asset("skywild/binds/arena_crane.json")).openAsReader()) {
                for(var raw : JsonParser.parseReader(in).getAsJsonArray()) {
                    var joint=raw.getAsJsonObject();
                    var pivot=joint.getAsJsonArray("pivot");
                    String name=joint.get("name").getAsString(), up=joint.get("parent").getAsString();
                    var rest=PartPose.offset(pivot.get(0).getAsFloat(),pivot.get(1).getAsFloat(),pivot.get(2).getAsFloat());
                    defs.put(name,defs.get(up).addOrReplaceChild(name,CubeListBuilder.create(),rest));
                    parents.add(new String[]{name,up});
                    parent.put(name,up);
                }
            }
            if (!parent.containsKey("beak_grip")) throw new IOException("Missing crane beak socket");
            skin=new PastureSkin("skywild/arena_crane",LayerDefinition.create(mesh,128,128).bakeRoot(),parents.toArray(String[][]::new));
            skin.bindArticulatedParts(parts);
            track=new Track("arena_crane_pose");
        }
        void pose(float tick) { track.apply(tick,parts); }
        Vec3 grip(PoseStack transform) {
            var chain=new ArrayList<ModelPart>();
            for (String name="beak_grip"; name!=null; name=parent.get(name)) chain.add(parts.get(name));
            transform.pushPose();
            for (int i=chain.size()-1;i>=0;i--) chain.get(i).translateAndRotate(transform);
            var p=transform.last().pose().transformPosition(new Vector3f());
            transform.popPose();
            return new Vec3(p.x,p.y,p.z);
        }
        void draw(PoseStack stack,MultiBufferSource buffers,int light) {
            var layer=RenderType.entityCutoutNoCull(asset("textures/entity/skywild/arena_crane.png"));
            skin.draw(stack,buffers.getBuffer(layer),light,OverlayTexture.NO_OVERLAY,1,1,1,1,false);
        }
    }
    static final class Master {
        private static final List<ResourceLocation> ROBES=List.of(
                ResourceLocation.parse("minecraft:textures/entity/villager/villager.png"),
                ResourceLocation.parse("minecraft:textures/entity/villager/type/snow.png"),
                ResourceLocation.parse("minecraft:textures/entity/villager/profession/cleric.png"),
                ResourceLocation.parse("minecraft:textures/entity/villager/profession_level/diamond.png"));
        private final ModelPart body;
        private final ModelPart arms;
        private final Map<String,ModelPart> parts=new HashMap<>();
        private final Track track;
        Master() throws IOException {
            body=Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.VILLAGER);
            body.getChild("arms").visible=false;
            for (String name : List.of("head","body","right_leg","left_leg")) parts.put(name,body.getChild(name));
            var mesh=new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(44,22)
                    .addBox(-2,-2,-2,4,8,4),PartPose.offset(-6,3,0));
            mesh.getRoot().addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(44,22).mirror()
                    .addBox(-2,-2,-2,4,8,4),PartPose.offset(6,3,0));
            arms=LayerDefinition.create(mesh,64,64).bakeRoot();
            parts.put("right_arm",arms.getChild("right_arm"));
            parts.put("left_arm",arms.getChild("left_arm"));
            track=new Track("hermit_strike_pose");
        }
        void draw(float tick,PoseStack stack,MultiBufferSource buffers,int light) {
            track.apply(tick,parts);
            for (var texture : ROBES) {
                var out=buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
                body.render(stack,out,light,OverlayTexture.NO_OVERLAY);
                arms.render(stack,out,light,OverlayTexture.NO_OVERLAY);
            }
        }
    }
    private HermitSceneArt() {}
}
