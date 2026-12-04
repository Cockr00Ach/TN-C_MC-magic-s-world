package com.tnc.tnc.magic.free.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/** Mechanical light forms exported as independent rigid meshes and local pivot tracks. */
final class LightAssembly {
    private record Joint(String model, Vec3 attach, Vec3 pivot, Axis axis, float yaw, float roll) {}
    private record Frame(float tick, float[] angles) {}
    private record Socket(int joint, Vec3 point, Vec3 direction) {}
    private record Clip(Joint[] joints, Frame[] frames, float loopStart, float loopEnd, Map<String,Socket> sockets) {}
    private static final Map<String,Clip> CLIPS=new HashMap<>();

    static void clear(){ CLIPS.clear(); }

    static void draw(String name, PoseStack pose, MultiBufferSource buffers, double tick){
        Clip clip=CLIPS.computeIfAbsent(name,LightAssembly::read);
        float[] angles=angles(clip,tick);
        for(int i=0;i<clip.joints.length;i++){
            Joint j=clip.joints[i];
            pose.pushPose();
            move(pose,j,angles[i]);
            ElementalMeshes.draw(pose,buffers,j.model,1,tick);
            pose.popPose();
        }
    }

    static void atSocket(String name,String socket,PoseStack pose,double tick,Runnable draw){
        var clip=CLIPS.computeIfAbsent(name,LightAssembly::read);
        Socket port=clip.sockets.get(socket);
        pose.pushPose();
        move(pose,clip.joints[port.joint],angles(clip,tick)[port.joint]);
        pose.translate(port.point.x,port.point.y,port.point.z);
        draw.run();
        pose.popPose();
    }

    static Vec3 socketPosition(String name,String socket,double tick){
        var clip=CLIPS.computeIfAbsent(name,LightAssembly::read);
        Socket port=clip.sockets.get(socket);
        PoseStack local=new PoseStack();
        move(local,clip.joints[port.joint],angles(clip,tick)[port.joint]);
        var location=local.last().pose().transformPosition((float)port.point.x,(float)port.point.y,(float)port.point.z,new org.joml.Vector3f());
        return new Vec3(location.x,location.y,location.z);
    }

    static void prismPorts(PoseStack pose, double tick){
        var clip=CLIPS.computeIfAbsent("prism",LightAssembly::read);
        var angles=angles(clip,tick);
        for(var entry:clip.sockets.entrySet()){
            if(!entry.getKey().startsWith("out_"))continue;
            Socket port=entry.getValue();
            pose.pushPose();
            move(pose,clip.joints[port.joint],angles[port.joint]);
            // Each cut bevel lights along its own normal and then folds light toward the axial outlet.
            Vec3 lip=port.point.add(port.direction.scale(.14));
            ElementalVisuals.line(pose,port.point,lip,.040,.65f,.86f,.97f,.93);
            ElementalVisuals.line(pose,lip,new Vec3(0,0,.60),.021,1f,.83f,.51f,.81);
            pose.popPose();
        }
    }

    private static float[] angles(Clip clip,double tick){
        if(clip.loopEnd>clip.loopStart && tick>clip.loopEnd)
            tick=clip.loopStart+(tick-clip.loopStart)%(clip.loopEnd-clip.loopStart);
        Frame[] keys=clip.frames;
        int hi=0;
        while(hi<keys.length-1 && keys[hi].tick<tick)hi++;
        Frame a=keys[Math.max(0,hi-1)], b=keys[hi];
        float mix=a==b?0:Mth.clamp((float)((tick-a.tick)/(b.tick-a.tick)),0,1);
        float[] result=new float[clip.joints.length];
        for(int i=0;i<result.length;i++)result[i]=Mth.lerp(mix,a.angles[i],b.angles[i]);
        return result;
    }
    private static void move(PoseStack pose,Joint j,float angle){
        pose.mulPose(Axis.ZP.rotationDegrees(j.roll));
        pose.mulPose(Axis.YP.rotationDegrees(j.yaw));
        pose.translate(j.attach.x+j.pivot.x,j.attach.y+j.pivot.y,j.attach.z+j.pivot.z);
        pose.mulPose(j.axis.rotationDegrees(angle));
        pose.translate(-j.pivot.x,-j.pivot.y,-j.pivot.z);
    }

    private static Clip read(String name){
        String path=name.startsWith("dark/")?"dark_reforge/"+name.substring(5):"light_reforge/"+name;
        var resource=ResourceLocation.fromNamespaceAndPath("tnc","free_magic_motion/"+path+".json");
        try(var reader=Minecraft.getInstance().getResourceManager().getResourceOrThrow(resource).openAsReader()){
            JsonObject data=JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray nodes=data.getAsJsonArray("joints"), keys=data.getAsJsonArray("frames");
            Joint[] joints=new Joint[nodes.size()];
            String[] ids=new String[nodes.size()];
            for(int i=0;i<joints.length;i++){
                var node=nodes.get(i).getAsJsonObject();
                ids[i]=node.get("id").getAsString();
                Axis axis=switch(node.get("axis").getAsString()){
                    case "x" -> Axis.XP; case "y" -> Axis.YP; case "z" -> Axis.ZP;
                    default -> throw new IllegalArgumentException("Unknown axis in "+resource);
                };
                joints[i]=new Joint(node.get("model").getAsString(),vector(node,"attach"),vector(node,"pivot"),
                        axis,node.get("yaw").getAsFloat(),node.get("roll").getAsFloat());
            }
            Frame[] frames=new Frame[keys.size()];
            for(int f=0;f<frames.length;f++){
                var key=keys.get(f).getAsJsonObject();
                var degrees=key.getAsJsonObject("degrees");
                float[] angles=new float[joints.length];
                for(int i=0;i<angles.length;i++)angles[i]=degrees.get(ids[i]).getAsFloat();
                frames[f]=new Frame(key.get("tick").getAsFloat(),angles);
            }
            var sockets=new java.util.LinkedHashMap<String,Socket>();
            for(var entry:data.getAsJsonObject("sockets").entrySet()){
                var port=entry.getValue().getAsJsonObject();
                int joint=java.util.Arrays.asList(ids).indexOf(port.get("joint").getAsString());
                if(joint<0)throw new IllegalArgumentException("Invalid socket in "+resource);
                sockets.put(entry.getKey(),new Socket(joint,vector(port,"point"),port.has("direction")?vector(port,"direction"):Vec3.ZERO));
            }
            var loop=data.get("repeat");
            return loop==null || loop.isJsonNull()?new Clip(joints,frames,0,0,sockets)
                    :new Clip(joints,frames,loop.getAsJsonArray().get(0).getAsFloat(),loop.getAsJsonArray().get(1).getAsFloat(),sockets);
        }catch(IOException ex){throw new UncheckedIOException("Missing light assembly "+resource,ex);}
    }
    private static Vec3 vector(JsonObject o,String key){
        var v=o.getAsJsonArray(key);
        return new Vec3(v.get(0).getAsDouble(),v.get(1).getAsDouble(),v.get(2).getAsDouble());
    }
    private LightAssembly(){}
}
