package com.tnc.tnc.arcana.client;

import com.google.gson.JsonParser;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Wear the same parts and atlas as the inventory model, with pivots local to the player's bones. */
@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class GardenWardrobe implements IClientItemExtensions {
    private static final Map<String,HumanoidModel<LivingEntity>> CACHE=new HashMap<>();
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent e){
        e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)manager->CACHE.clear());
    }
    @Override @SuppressWarnings({"rawtypes","unchecked"})
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original){
        String id=ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath();
        int kind=com.tnc.tnc.arcana.BloomBreed.kind(stack);
        if(kind>=20)id="asc_"+kind;
        var result=model(id);
        ((HumanoidModel)original).copyPropertiesTo(result);
        return result;
    }
    static HumanoidModel<LivingEntity> model(String id){return CACHE.computeIfAbsent(id,GardenWardrobe::bake);}
    private static HumanoidModel<LivingEntity> bake(String id){
        MeshDefinition mesh=new MeshDefinition();
        var root=mesh.getRoot();
        Map<String,PartDefinition> bones=new HashMap<>();
        for(String name:List.of("head","hat","body","right_arm","left_arm","right_leg","left_leg")){
            var pose=switch(name){
                case "right_arm" -> PartPose.offset(-5,2,0);
                case "left_arm" -> PartPose.offset(5,2,0);
                default -> PartPose.ZERO;
            };
            bones.put(name,root.addOrReplaceChild(name,CubeListBuilder.create(),pose));
        }
        int size=128;
        var path=ResourceLocation.fromNamespaceAndPath("tnc","wardrobe/"+id+".json");
        try(var reader=Minecraft.getInstance().getResourceManager().openAsReader(path)){
            var data=JsonParser.parseReader(reader).getAsJsonObject();
            size=data.get("size").getAsInt();
            int number=0;
            for(var element:data.getAsJsonArray("parts")){
                var p=element.getAsJsonArray();
                int u=p.get(1).getAsInt(),v=p.get(2).getAsInt();
                float w=p.get(3).getAsFloat(),h=p.get(4).getAsFloat(),d=p.get(5).getAsFloat();
                var inset=new CubeDeformation((p.get(9).getAsFloat()-w)/2,(p.get(10).getAsFloat()-h)/2,(p.get(11).getAsFloat()-d)/2);
                var cube=CubeListBuilder.create().texOffs(u,v).addBox(-w/2,-h/2,-d/2,w,h,d,inset);
                var pose=PartPose.offsetAndRotation(p.get(6).getAsFloat(),p.get(7).getAsFloat(),p.get(8).getAsFloat(),
                    (float)Math.toRadians(p.get(12).getAsFloat()),(float)Math.toRadians(p.get(13).getAsFloat()),(float)Math.toRadians(p.get(14).getAsFloat()));
                bones.get(p.get(0).getAsString()).addOrReplaceChild("leaf"+number++,cube,pose);
            }
        }catch(Exception ex){
            com.mojang.logging.LogUtils.getLogger().error("Cannot load garden outfit {}",id,ex);
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh,size,size).bakeRoot());
    }
}