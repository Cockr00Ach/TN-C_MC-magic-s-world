package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.WarriorArrowEntity;
import com.tnc.tnc.warrior.WarriorWaveStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Actual voxel arrow model in flight, with a short, continuous constructed tail. */
public final class WarriorArrowRenderer extends EntityRenderer<WarriorArrowEntity> {
    private final java.util.Map<WarriorArrowEntity,WarriorWaveStyle.Pattern> plumage=new java.util.WeakHashMap<>();

    private static WarriorWaveStyle.Pattern shotPattern(WarriorArrowEntity arrow) {
        if(arrow.getOwner() instanceof net.minecraft.world.entity.LivingEntity shooter) {
            for(var hand:shooter.getHandSlots()){
                var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(hand.getItem());
                if(id==null)continue;
                var pattern=WarriorWaveStyle.select(id.getPath(),"");
                if(pattern.style()==WarriorWaveStyle.BOW)return pattern;
            }
        }
        // The shooter can be outside tracking distance. Arrow type is always synchronized.
        return WarriorWaveStyle.select(switch(arrow.style()){
            case 1 -> "moon_bow"; case 2 -> "ember_bow"; default -> "storm_bow";
        },"BOW");
    }
    public WarriorArrowRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ResourceLocation getTextureLocation(WarriorArrowEntity arrow){return ResourceLocation.parse("tnc:textures/item/"+id(arrow)+".png");}
    private static String id(WarriorArrowEntity a){return a.style()==1?"moon_arrow":a.style()==2?"ember_arrow":"storm_arrow";}
    @Override public void render(WarriorArrowEntity arrow,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial,arrow.yRotO,arrow.getYRot())));
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial,arrow.xRotO,arrow.getXRot())));
            float shake=arrow.shakeTime-partial;
            if(shake>0)pose.mulPose(Axis.ZP.rotationDegrees(-Mth.sin(shake*3)*shake));
            var item=arrow.style()==1?TNMod.MOON_ARROW.get():arrow.style()==2?TNMod.EMBER_ARROW.get():TNMod.STORM_ARROW.get();
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(item),ItemDisplayContext.NONE,light,
                    OverlayTexture.NO_OVERLAY,pose,buffers,arrow.level(),arrow.getId());
            if(arrow.getDeltaMovement().lengthSqr()>.03 && !arrow.onGround()) {
                int kind=arrow.style();
                int tint=kind==1?0xae86ff:kind==2?0xff8638:0x45cdfa;
                boolean detail=arrow.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition())<24*24;
                // Submit complete passes separately: entity buffers may flush when the layer changes.
                var transform=pose.last().pose();
                var pattern=plumage.computeIfAbsent(arrow,WarriorArrowRenderer::shotPattern);
                for(int pass=0;pass<(detail?2:1);pass++){
                    boolean glow=pass==1;
                    var out=glow?WarriorUltimateRadianceRenderType.buffer(buffers):WarriorTrailRenderType.buffer(buffers);
                    var mesh=new WarriorQiMesh((lit,p,rgb,a)->{
                        if(lit==glow)out.vertex(transform,(float)p.x(),(float)p.y(),(float)p.z())
                                .color(rgb>>16&255,rgb>>8&255,rgb&255,(int)(a*255)).endVertex();
                    },null,detail,arrow.tickCount+partial,.82,0xfff9ef,tint);
                    mesh.draw(WarriorQiMesh.Form.CUT,1,pattern);
                }
            }
        } finally {pose.popPose();}
        super.render(arrow,yaw,partial,pose,buffers,light);
    }
}
