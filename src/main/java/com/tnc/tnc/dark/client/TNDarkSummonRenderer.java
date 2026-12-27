package com.tnc.tnc.dark.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.dark.TNDarkSummonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 暗系召唤物渲染器 ✓ —— 五档共用（模型类自己按档位挑文件 ✓）。
 *
 * <p>★ 不走自发光 ✗（作者 2026-10-04 对暗系的要求："不要自发光" ✓）：暗影就该是暗的 ✓，
 * 正常吃场景光照、黑处就是一团黑 ✓。缩放由法术写进实体（默认 1.0 ✓）。
 */
public class TNDarkSummonRenderer extends GeoEntityRenderer<TNDarkSummonEntity> {

    public TNDarkSummonRenderer(EntityRendererProvider.Context context) {
        super(context, new TNDarkSummonGeoModel());
        this.shadowRadius = 0.4F;
    }

    @Override
    public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack,
                                    TNDarkSummonEntity animatable, BakedGeoModel model, boolean isReRender,
                                    float partialTick, int packedLight, int packedOverlay) {
        super.scaleModelForRender(widthScale, heightScale, poseStack, animatable, model,
                isReRender, partialTick, packedLight, packedOverlay);
        float s = (float) animatable.scale();
        if (s != 1.0F) {
            poseStack.scale(s, s, s);
        }
    }

    @Override public void render(TNDarkSummonEntity e,float yaw,float partial,PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffers,int light){
        if(e.isInvisible())return;
        if(SoulVisual.draw(e,yaw,partial,pose,buffers,light))return;
        pose.pushPose();
        double strike=e.motion(partial),t=e.tickCount+partial;
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
        pose.translate(0,(.07+.01*e.tier())*Math.sin(t*.16)+strike*(e.tier()==4?.76:e.tier()==5?-3:.15),strike*(e.tier()==5?2:.49));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float)(strike*(e.tier()==5?5:18))));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw+(float)(e.tier()==3?strike*65:0)));
        com.tnc.tnc.client.StoneArt.dusk(pose,buffers,e.tier(),e.scale(),t,yaw,strike);
        pose.popPose();
    }
    @Override public boolean shouldRender(TNDarkSummonEntity e,net.minecraft.client.renderer.culling.Frustum f,double x,double y,double z){
        if(e.tier()!=5)return super.shouldRender(e,f,x,y,z);
        return e.distanceToSqr(x,y,z)<320*320&&f.isVisible(e.getBoundingBoxForCulling());
    }
}
