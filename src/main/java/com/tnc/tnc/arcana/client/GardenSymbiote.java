package com.tnc.tnc.arcana.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.arcana.ArcanaContent;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Purely visual plant organs. The held item remains authoritative for attacks. */
@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class GardenSymbiote extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    private static final java.util.Map<String,ResourceLocation> TEXTURES=new java.util.HashMap<>();
    private static String mount(net.minecraft.world.item.ItemStack stack,boolean off){
        if(stack.isEmpty())return null;
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(id==null||!id.getNamespace().equals("tnc"))return null;
        int kind=com.tnc.tnc.arcana.BloomBreed.kind(stack);
        if(kind>=41&&com.tnc.tnc.arcana.BloomMap.foodSlot(kind)==(off?3:2))return "asc_"+kind;
        return switch(id.getPath()){
            case "living_lash" -> off?null:"binding_vine_mount";
            case "pod_shooter" -> off?null:"pea_mount";
            case "jaw_flower" -> off?null:"jaw_mount";
            case "gourd_maul","shade_blade","binding_vine","frenzy_vine" -> off?null:id.getPath()+"_mount";
            case "gas_bloom","mirror_lily","dew_crossbow","sleep_bell","dance_hook" -> off?id.getPath()+"_mount":null;
            default -> null;
        };
    }
    public GardenSymbiote(RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> parent){super(parent);}
    @SubscribeEvent public static void add(EntityRenderersEvent.AddLayers e){
        for(String skin:e.getSkins())if(e.getSkin(skin) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer renderer)
            renderer.addLayer(new GardenSymbiote(renderer));
    }
    private static void organ(ModelPart part,PoseStack pose,VertexConsumer buffer,int light,float x,float y,float z,float pitch,float yaw,float lift,float recoil){
        pose.pushPose();
        pose.translate(x/16,(y-lift)/16,(z+recoil)/16);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
        pose.translate(-x/16,-y/16,-z/16);
        part.render(pose,buffer,light,OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,float walk,float amount,float partial,float age,float yaw,float pitch){
        if(p.isInvisible()||p.isSpectator())return;
        String main=mount(p.getMainHandItem(),false),off=mount(p.getOffhandItem(),true);
        if(main!=null)draw(pose,buffers,light,p,partial,age,yaw,pitch,main,false,false);
        if(off!=null)draw(pose,buffers,light,p,partial,age+17,yaw,pitch,off,true,"jaw_mount".equals(main));
    }
    private void draw(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,float partial,float age,float yaw,float pitch,String key,boolean off,boolean crown){
        var hat=p.getItemBySlot(EquipmentSlot.HEAD);
        String id=hat.isEmpty()?"":ForgeRegistries.ITEMS.getKey(hat.getItem()).getPath();
        float clear=switch(id){
            case "sun_cap","lamp_cap" -> 13.5f;
            case "frost_cap","echo_cap","sprite_cap" -> 12.5f;
            default -> hat.isEmpty()?0:3;
        };
        var model=GardenWardrobe.model(key);
        var buffer=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURES.computeIfAbsent(key,k->ResourceLocation.parse("tnc:textures/item/"+k+".png"))));
        float beat=Mth.sin(age*.115f);
        float strike=Mth.sin(p.getAttackAnim(partial)*Mth.PI);
        int plant=com.tnc.tnc.arcana.BloomBreed.kind(off?p.getOffhandItem():p.getMainHandItem());
        var motion=BloomView.motion(p,plant,partial);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        if(!key.equals("jaw_mount")){
            if((p.getMainArm()==HumanoidArm.LEFT)!=off)pose.scale(-1,1,1);
            float out=crown?7:clear>4?5:key.equals("pea_mount")?0:1.6f;
            if(off){
                float cd=p.getCooldowns().getCooldownPercent(p.getOffhandItem().getItem(),partial);
                strike=Math.max(p.isUsingItem()&&p.getUsedItemHand()==net.minecraft.world.InteractionHand.OFF_HAND?.8f:0,Mth.clamp((cd-.91f)*11,0,1));
            }
            pose.pushPose();
            pose.scale(1+out/12,1,1);
            model.body.render(pose,buffer,light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
            pose.translate(-out/16,0,0);
            float nod=beat*2-strike*9,lift=beat*.38f,kick=strike*2.3f;
            float sweep=Mth.clamp(yaw*(off?-.6f:.6f),-24,24);
            if(key.equals("asc_86")){
                float scale=.71f+com.tnc.tnc.arcana.BloomBreed.size(p.getMainHandItem())*.047f;
                pose.translate(-.75,-.5,0);pose.scale(scale,scale,scale);pose.translate(.75,.5,0);
                kick=-strike*5;nod+=strike*25;
            }
            int variety=com.tnc.tnc.arcana.BloomBreed.kind(p.getMainHandItem());
            if(!off&&com.tnc.tnc.arcana.BloomPower.hammer(variety)){
                float u=BloomView.progress(p,variety,partial);
                if(u<1.45f){
                    float v=u<.7f?-Math.min(1,u/.5f):u<1?(u-.7f)*7-1:1.1f*(1.45f-u)/.45f;
                    nod=44*v;lift=-6*v;kick=-Math.max(0,v)*8;
                }
            }
            switch(key){
                case "gourd_maul_mount" -> sweep+=beat*2;
                case "binding_vine_mount","frenzy_vine_mount" -> {sweep+=beat*6+strike*16;kick=-strike*3;lift+=strike;}
                case "shade_blade_mount","dance_hook_mount" -> {sweep-=strike*31;kick=-strike*3.5f;}
                case "mirror_lily_mount" -> {lift+=strike*1.8f;sweep*=.45f;}
                case "gas_bloom_mount" -> {nod+=strike*23;lift+=beat*.37f;}
                case "sleep_bell_mount" -> {nod+=Mth.sin(age*.21f)*6;sweep+=strike*18;}
            }
            if(off||com.tnc.tnc.arcana.BloomLink.row(plant)>0&&!com.tnc.tnc.arcana.BloomPower.hammer(plant)){
                nod=beat*2+motion.pitch();sweep=Mth.clamp(yaw*(off?-.6f:.6f),-24,24)+motion.yaw();
                lift=beat*.38f+motion.lift();kick=-motion.forward();
            }
            organ(model.head,pose,buffer,light,-12,-8,1,Mth.clamp(pitch*.65f,-28,26)+nod,sweep,lift,kick);
        }else{
            pose.pushPose();
            pose.translate(0,6f/16,0);
            pose.scale(1,1+clear/19,1);
            pose.translate(0,-6f/16,0);
            model.body.render(pose,buffer,light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
            float lift=clear+beat*.34f,turn=Mth.clamp(yaw*.37f,-17,17);
            float tilt=Mth.clamp(pitch*.23f,-6,6);
            organ(model.head,pose,buffer,light,0,-16,4,tilt-7+beat*3+motion.pitch()-motion.jaw(),turn,lift+motion.lift(),-motion.forward());
            organ(model.hat,pose,buffer,light,0,-16,4,tilt+3-beat*2+motion.pitch()+motion.jaw(),turn,lift+motion.lift(),-motion.forward());
        }
        pose.popPose();
    }
}