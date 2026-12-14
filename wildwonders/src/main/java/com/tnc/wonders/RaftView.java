package com.tnc.wonders;

import com.mojang.math.Axis;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.tnc.tnc.life.pasture.PastureAnimal;

@Mod.EventBusSubscriber(modid="tncwonders",value=Dist.CLIENT)
public final class RaftView {
    static boolean paired(RenderLivingEvent<?,?> e){
        return e.getEntity() instanceof PastureAnimal m&&m.isInWater()&&m.hasEffect(OtterRaft.FLOAT.get());
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void pre(RenderLivingEvent.Pre<?,?> e){
        if(!paired(e))return;
        var pose=e.getPoseStack();pose.pushPose();
        pose.translate(0,e.getEntity().getBbHeight()+.06,0);
        float yaw=e.getEntity().yBodyRot;
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }
    @SubscribeEvent public static void post(RenderLivingEvent.Post<?,?> e){if(paired(e))e.getPoseStack().popPose();}
}
