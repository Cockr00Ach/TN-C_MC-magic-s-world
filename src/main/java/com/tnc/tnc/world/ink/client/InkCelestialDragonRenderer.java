package com.tnc.tnc.world.ink.client;


import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.tnc.tnc.world.ink.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.*;
import java.util.*;

/** Shared decoded free mesh, submitted through the shader-compatible entity pipeline. */
@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class InkCelestialDragonRenderer extends EntityRenderer<InkCelestialDragonEntity> {
    private static final ResourceLocation MESH=ResourceLocation.fromNamespaceAndPath("tnc","meshes/ink_celestial_dragon.mesh");
    private static final ResourceLocation RIG=ResourceLocation.fromNamespaceAndPath("tnc","meshes/ink_celestial_dragon.rig");
    private static InkDragonMeshData data;
    private static InkDragonRig skeleton;
    private static InkDragonRadiance radiance;
    private final org.joml.Matrix4f mount=new org.joml.Matrix4f();
    private final org.joml.Matrix3f rotation=new org.joml.Matrix3f();
    private static long cameraPasses,shadowPasses;
    private static final Map<Integer,List<InkDragonBufferedMesh.Batch>> MESHES=new HashMap<>();
    private final Map<InkCelestialDragonEntity,InkDragonFilaments> motion=new WeakHashMap<>();
    private final InkDragonSpine ghostSpine=new InkDragonSpine();
    private static final ResourceLocation WHITE=ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/ink_crane_primitive.png");
    private static final Set<String> HEAD_GROUPS=Set.of("head","jaw","mane","beard","whiskers");
    public InkCelestialDragonRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public boolean shouldRender(InkCelestialDragonEntity e,net.minecraft.client.renderer.culling.Frustum f,double x,double y,double z){
        // Cull using the full animated dragon, never its small vanilla entity box.
        // In particular, do not submit an off-screen dragon to every shadow pass.
        if(InkDragonDistantView.ownsTrackedPass())return false;
        var bounds=e.getBoundingBoxForCulling();
        // The uncoiled tail can be ~620 blocks away from the entity's origin.
        // This expansion is visual only; don't enlarge server chunk tickets.
        return f.isVisible(e.isGroundedForObservation()?bounds:bounds.inflate(192,0,192));
    }
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent event){
        event.registerReloadListener((ResourceManagerReloadListener)resources->Minecraft.getInstance().execute(()->{
            MESHES.clear();data=null;skeleton=null;radiance=null;
        }));
    }
    static void warmUp(){mesh(2);}
    private static List<InkDragonBufferedMesh.Batch> mesh(int lod){
        return MESHES.computeIfAbsent(lod,key->{
            try{
                if(data==null)try(var input=Minecraft.getInstance().getResourceManager().open(MESH)){data=InkDragonMeshData.read(input);}
                if(skeleton==null)try(var input=Minecraft.getInstance().getResourceManager().open(RIG)){
                    skeleton=new InkDragonRig(input);
                    radiance=new InkDragonRadiance();
                }
                return data.groups().stream().map(g->InkDragonBufferedMesh.decode(g,lod,skeleton)).toList();
            }catch(Exception e){throw new IllegalStateException("Cannot read ink dragon mesh",e);}
        });
    }
    public static Map<String,Object> diagnostics(){return Map.of("fullDetailTriangles",data==null?0:data.triangles(0),
        "middleDetailTriangles",data==null?0:data.triangles(1),"farDetailTriangles",data==null?0:data.triangles(2),
        "gpuBatchUploads",0,"loadedLods",MESHES.size(),"sharedStaticVertexBuffers",false,
        "continuousWaveShader",false,"standardEntityPipeline",true,"bodyScale",InkDragonCombatRules.BODY_SCALE);}
    public static Map<String,Object> structureDiagnostics(){
        var batches=mesh(0);int corners=0,unique=0,paired=0;
        for(var b:batches){corners+=b.mesh().corners().length;unique+=b.mesh().vertices();paired+=b.mesh().pairedQuads();}
        return Map.of("originalVisibleTriangles",data.triangles(0),"submittedCorners",corners,"animatedUniqueVertices",unique,
                "pairedQuads",paired,"cameraPasses",cameraPasses,"oculusShadowPasses",shadowPasses,"shadowTriangles",data.triangles(2));
    }
    @Override public void render(InkCelestialDragonEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        renderDragon(entity,yaw,partial,pose,buffers,light,1,false);
    }
    public void renderWorld(InkCelestialDragonEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers){
        renderDragon(entity,yaw,partial,pose,buffers,LightTexture.FULL_BRIGHT,1,false);
    }
    /** Reuse the silhouette LOD for large translucent duplicates. */
    void phantom(InkCelestialDragonEntity entity,PoseStack pose,MultiBufferSource buffers,float alpha){
        renderDragon(entity,90,0,pose,buffers,LightTexture.FULL_BRIGHT,Mth.clamp(alpha,0,1),true);
    }
    private void renderDragon(InkCelestialDragonEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light,float opacity,boolean phantom){
        float age=entity.tickCount+partial;
        boolean shadow=InkShaderPass.shadow();
        boolean shaderPack=InkShaderPass.shaderPack();
        if(shadow&&phantom)return;
        if(!phantom){if(shadow)shadowPasses++;else cameraPasses++;}
        if(entity.inkMove()==4&&InkDragonEruptionRules.hidden(entity.moveAge()))return;
        boolean audit=Boolean.getBoolean("tnc.inkDragonAudit");
        boolean fullEffects=audit||Boolean.getBoolean("tnc.inkDragonFullEffects");
        boolean compact=!fullEffects;
        // Entity origin can be hundreds of blocks from its tail or head. Select facial
        // detail by the actual head, not by this unrelated origin distance.
        var head=entity.position().add(InkDragonFlightRules.HEAD.scale(InkDragonCombatRules.BODY_SCALE)
                .yRot((float)Math.toRadians(90-yaw))).add(0,InkDragonCombatRules.BODY_SCALE,0);
        double headDistance=head.distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var rig=motion.computeIfAbsent(entity,k->new InkDragonFilaments());
        var spine=phantom?ghostSpine:rig.spine;
        if(!phantom)spine.record(entity.level().getGameTime(),head,yaw);
        boolean grounded=entity.isGroundedForObservation();
        double lift=grounded?1-InkDragonFlightRules.GROUND_MODEL_DROP/InkDragonCombatRules.BODY_SCALE:1.0+Math.sin(age*.025)*.16;
        var localEye=camera.subtract(entity.position()).yRot((float)Math.toRadians(yaw-90)).scale(1./InkDragonCombatRules.BODY_SCALE).subtract(0,lift,0);
        float dying=entity.deathTime==0?1:1-InkScrollRules.ease((entity.deathTime+partial)/20.);
        opacity*=dying;
        var batches=mesh(2);
        boolean coiled=grounded||phantom;
        float look=entity.inkMove()==0?Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partial,entity.yHeadRotO,entity.yHeadRot)-yaw),-85,85):0;
        float pitch=switch(entity.inkMove()){
            case 0->Mth.lerp(partial,entity.xRotO,entity.getXRot());
            case 4->InkDragonEruptionRules.pitch(entity.moveAge()+partial);
            case 5->InkDragonDrainRules.pitch(entity.moveAge()+partial);
            default->entity.breathPitch();
        };
        skeleton.pose(spine,yaw,age,look*Mth.DEG_TO_RAD,pitch*Mth.DEG_TO_RAD,coiled);
        boolean glow=!phantom&&!shadow&&opacity>0;
        InkDragonMeshData.Group tail=null;
        double bodyDistance=compact||shadow?0:InkDragonFilaments.distance(skeleton,localEye,batches.get(0));
        var out=buffers.getBuffer(phantom||dying<1?RenderType.entityTranslucent(WHITE):RenderType.entityCutoutNoCull(WHITE));
        pose.pushPose();
        try{
            pose.scale(InkDragonCombatRules.BODY_SCALE,InkDragonCombatRules.BODY_SCALE,InkDragonCombatRules.BODY_SCALE);
            pose.translate(0,lift,0);pose.mulPose(Axis.YP.rotationDegrees(90-yaw));
            float breath=1+(float)Math.sin(age*.04)*.002F;pose.scale(breath,breath,breath);
            for(int index=0;index<batches.size();index++){
                var base=batches.get(index);
                String part=base.group().name();
                if(part.equals("tail"))tail=base.group();
                double detailDistance=compact||shadow?0:HEAD_GROUPS.contains(part)?headDistance:
                        part.equals("body")?bodyDistance:InkDragonFilaments.distance(skeleton,localEye,base);
                int lod=shadow?2:compact?InkDragonRenderBudget.compactLod(base.group().name(),detailDistance,phantom)
                        :audit?0:InkDragonRenderBudget.lod(base.group().name(),detailDistance,phantom,shaderPack);
                var batch=lod==2?base:mesh(lod).get(index);
                var group=batch.group();pose.pushPose();
                if(HEAD_GROUPS.contains(group.name())){
                    pose.translate(-4,5,0);
                    pose.mulPose(Axis.YP.rotationDegrees(-look));
                    pose.mulPose(Axis.ZP.rotationDegrees(pitch));pose.translate(4,-5,0);
                }else if(!coiled&&!part.equals("body")){
                    skeleton.mount(mount.identity(),part,group.x(),group.y(),group.z(),age);
                    pose.last().pose().mul(mount);
                    pose.last().normal().mul(rotation.set(mount));
                }
                if(group.name().equals("jaw")||group.name().equals("beard")){
                    var hinge=InkDragonFlightRules.JAW;
                    pose.translate(hinge.x,hinge.y,hinge.z);
                    float breathJaw=coiled?0:(float)(2.4+2.4*Math.sin(age*.085-.7));
                    float open=entity.jawOpen(partial);
                    pose.mulPose(Axis.ZP.rotationDegrees(-7+39*open+breathJaw*(1-open)));
                    pose.translate(-hinge.x,-hinge.y,-hinge.z);
                }
                pose.translate(group.x(),group.y(),group.z());
                float sway=(float)Math.sin(age*.035+group.name().hashCode()%9);
                switch(group.name()){
                    case "head"->{}
                    case "mane","beard","whiskers"->{
                        float lag=part.equals("whiskers")?1.4F:part.equals("mane")?.74F:1F;
                        pose.mulPose(Axis.YP.rotationDegrees(lag*(sway*3.2F+Mth.clamp((float)spine.turn()*112,-10,10))));
                        pose.mulPose(Axis.ZP.rotationDegrees((float)Math.sin(age*.082+lag*4)*2.35F*lag));
                    }
                    default->{} // Legs and tail already follow their own articulated roots.
                }
                pose.translate(-group.x(),-group.y(),-group.z());
                InkDragonBufferedMesh.draw(batch,skeleton,pose.last(),out,light,opacity);
                if(glow)radiance.capture(part,pose.last().pose());
                pose.popPose();
            }
            if(!compact&&!phantom&&!shadow&&!grounded&&dying==1&&tail!=null)
                rig.render(entity,skeleton,pose,buffers,age,yaw,bodyDistance,shaderPack,batches.get(0),tail);
            if(glow){
                var halo=buffers.getBuffer(InkPaintingRenderTypes.DRAGON_LIGHT);
                radiance.draw(skeleton,(x,y,z,c,a,u,v)->halo.vertex(x,y,z,c,c,c,a,u,v,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,LightTexture.FULL_BRIGHT,0,1,0),
                        age,entity.jawOpen(partial),opacity);
            }
        }finally{pose.popPose();}
        // The light pass gets only the independent solid silhouette, not spell
        // ribbons, translucent impact clouds or another giant ghost dragon.
        if(phantom||shadow||dying<1)return;
        InkTraces.sample(entity,3,entity.inkMove(),entity.inkMove()==1&&entity.moveAge()>=34
                ?entity.effectVector("point"):entity.position());
        InkAttackLight.dragon(entity,partial,pose,buffers,compact);
        if(compact){super.render(entity,yaw,partial,pose,buffers,light);return;}
        if(entity.inkMove()==3||entity.inkMove()==4)InkDragonStormVisuals.render(entity,partial,pose,buffers);
        if(entity.inkMove()==5)InkDragonDrainVisuals.render(entity,partial,pose,buffers);
        if(entity.inkMove()==1&&entity.moveAge()>=34&&entity.moveAge()<106){
            float scale=InkDragonCombatRules.BODY_SCALE;pose.pushPose();
            try{pose.scale(scale,scale,scale);
                InkDragonBreathVisuals.aimed(age,entity.mouthPosition().subtract(entity.position()).scale(1/scale),entity.effectVector("point").subtract(entity.position()).scale(1/scale),
                    entity.effectVector("normal"),entity.breathHit(),pose,buffers);
            }finally{pose.popPose();}
        }
        if(entity.inkMove()==2&&entity.moveAge()>=40){
            InkDragonDiveVisuals.render(entity.moveAge()+partial,entity.effectVector("high").subtract(entity.position()),
                    entity.effectVector("point").subtract(entity.position()),entity,pose,buffers);
        }
        // A few long ink ribbons; no continuously spawning particle cloud.
        if(shaderPack&&bodyDistance>220)return;
        for(int side:new int[]{-1,1}){
            List<Vec3> ribbon=new ArrayList<>();
            int samples=shaderPack?14:28;
            for(int i=0;i<samples;i++){
                Vec3 local=new Vec3(-6.3+i*.09,3.6-i*.055,side*(.2+i*.035)+Math.sin(age*.045-i*.25)*i*.004)
                        .scale(InkDragonCombatRules.BODY_SCALE).yRot((float)Math.toRadians(90-yaw));ribbon.add(entity.position().add(local).add(0,InkDragonCombatRules.BODY_SCALE-(entity.isGroundedForObservation()?InkDragonFlightRules.GROUND_MODEL_DROP:0),0));
            }
            InkCraneRitualVisuals.brushTrail(ribbon,entity.position(),age,.065,pose,buffers);
        }
        super.render(entity,yaw,partial,pose,buffers,light);
    }
    @Override public ResourceLocation getTextureLocation(InkCelestialDragonEntity entity){return WHITE;}
}
