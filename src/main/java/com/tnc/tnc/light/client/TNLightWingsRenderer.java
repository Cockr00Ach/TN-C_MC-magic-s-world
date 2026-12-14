package com.tnc.tnc.light.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.light.LightWingOwners;
import com.tnc.tnc.magic.TNEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * 光翼的渲染 —— 挂在 Forge 的 {@code RenderPlayerEvent.Post} 上，在玩家背后画两片发光半透明翅膀 ✓。
 *
 * <p><b>飞的时候会动</b> ✓：扇动频率与幅度由"是否在飞"决定（飞 = 快而大 ✓，站着/走路 = 慢而小 ✓），
 * 再按竖直速度加一点俯仰 ✓ —— 纯代码算，不需要关键帧 ✓。
 *
 * <p>★ <b>位置/大小/朝向/透明度全部挪进了 {@link TNLightWingsPlacement}</b> ✓ ——
 * 也就是 {@code config/tnc/light_wings_placement.json}：改完存盘**1 秒内生效** ✓，
 * 不用重装、不用重启 ✗（作者 2026-10-01："出现了但是模型有点不对吧" —— 贴着看才知道对不对 ✓，
 * 所以这些数不该写死在代码里 ✗）。代码里剩下的只有"扇动"这条动画逻辑 ✓。
 */
@Mod.EventBusSubscriber(modid = TNMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TNLightWingsRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            TNMod.MODID, "textures/entity/light_wings.png");

    /** 作者 geo 模型的贴图（和 {@code light_wings.geo.json} 一套的 64×64 图 ✓）。 */
    private static final ResourceLocation GEO_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            TNMod.MODID, "textures/entity/light_wings_bedrock.png");

    /** 只打一次"我在这儿画了"的日志 ✓（下次"没翅膀"能一眼分清是渲染没跑还是模型没读进来 ✓）。 */
    private static boolean announced;

    /**
     * 每个玩家"这次起飞是从哪一 tick 开始的" ✓ —— 用来让 waving 动画**从起飞那一刻从头播** ✓
     * （不然会接着上次的相位继续 ✗，作者要的是"一起飞就播那个 waving"✓）。
     */
    private static final java.util.Map<java.util.UUID, Long> FLIGHT_START = new java.util.HashMap<>();

    /** 备用（程序化）翅膀的形状：半展宽 / 高 ✓（作者 geo 读不进来时才会用到 ✓）。 */
    private static final float SPAN = 0.95F;
    private static final float RISE = 1.15F;

    private TNLightWingsRenderer() {
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        // ★ 先让配置有机会重载（内部一秒只查一次文件 ✓）—— 放在最前面，
        //   这样"没有翅膀 buff"的时候也会把默认配置文件写出来 ✓
        TNLightWingsPlacement.tick();
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        // ★ 2026-11-07 作者："升到光法 t5 的玩家可以永久有这个翅膀" ✓
        //   ⇒ 两条来源：① 光耀 buff（t4+ 放的，限时 ✓）；② 光耀链点满 t5（永久 ✓）。
        //   永久那条只改"看不看得见" ✗ 飞行——mayfly 还挂在 buff 上 ✓。
        if(com.tnc.tnc.client.FirstPersonSpellView.own(player))return;
        int tier=player.hasEffect(TNEffects.LIGHT_MERCY.get())?5:
                player.hasEffect(TNEffects.LIGHT_DESCENT.get())?4:
                player.hasEffect(TNEffects.LIGHT_DIVINE.get())?3:
                player.hasEffect(TNEffects.LIGHT_HOLY.get())?2:
                player.hasEffect(TNEffects.LIGHT_RADIANCE.get())?1:0;
        if(tier==0&&LightWingOwners.hasPermanentWings(player))tier=5;
        if(tier==0&&player.hasEffect(TNEffects.LIGHT_WINGS.get()))tier=4;
        if(tier==0)return;
        float partial=event.getPartialTick();
        boolean flying=player.getAbilities().flying||player.isFallFlying();
        var pose=event.getPoseStack();
        var buffers=event.getMultiBufferSource();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-net.minecraft.util.Mth.rotLerp(partial,player.yBodyRotO,player.yBodyRot) + TNLightWingsPlacement.yawOffset));
        if (TNLightWingsPlacement.mirrorX) {
            // ★ 左右镜像（作者 2026-10-01："翅膀的左右反了" ✗）—— 只换左右，不动前后 ✓。
            //   渲染是正反两面都提交的 ✓，所以负缩放不会因为背面剔除把翅膀弄没 ✓。
            pose.scale(-1.0F, 1.0F, 1.0F);
        }
        pose.translate(0.0F, TNLightWingsPlacement.backY, TNLightWingsPlacement.backZ);
        if (TNLightWingsPlacement.scale != 1.0F) {
            float s = TNLightWingsPlacement.scale;
            pose.scale(s, s, s);
        }
        double angle=player.tickCount+partial;
        double rate=TNLightWingsPlacement.animationSpeed;
        if(flying)pose.mulPose(Axis.XP.rotationDegrees((float)Math.max(-16,Math.min(16,player.getDeltaMovement().y*30))));
        double effort=flying?1:Math.min(.52,player.getDeltaMovement().horizontalDistance()*1.55);
        if(player.isCrouching())pose.translate(0,-.17,-.12);
        com.tnc.tnc.client.ChoirArt.player(pose,buffers,tier,angle*rate,TNLightWingsPlacement.alpha,effort);
        pose.popPose();
    }

    /** 画一片翅膀（right = true 右翼 ✓ 左翼镜像 ✓）。 */
    private static void drawWing(VertexConsumer vc, Matrix4f m, boolean right, float flap, float pitch) {
        float s = right ? 1.0F : -1.0F;
        // 从肩点向外上展开；flap 让它上下扇，pitch 让它前后仰 ✓
        float ax = 0.0F, ay = 0.0F;
        float bx = s * SPAN, by = RISE * 0.72F;
        float cx = s * SPAN * 0.55F, cy = RISE * -0.28F;
        float dx = s * SPAN * 0.18F, dy = RISE * -0.42F;
        // ★ 正反各一份 ✓：geo 那条路踩过"绕序反了 ⇒ 被背面剔除吃光"✗，备用路径也照这个来 ✓
        wingVertex(vc, m, ax, ay, 0.92F, 0.0F, 1.0F);
        wingVertex(vc, m, bx, by, 0.70F, 1.0F, 0.06F);
        wingVertex(vc, m, cx, cy, 0.55F, 0.72F, 0.62F);
        wingVertex(vc, m, dx, dy, 0.35F, 0.32F, 0.9F);
        wingVertex(vc, m, dx, dy, 0.35F, 0.32F, 0.9F);
        wingVertex(vc, m, cx, cy, 0.55F, 0.72F, 0.62F);
        wingVertex(vc, m, bx, by, 0.70F, 1.0F, 0.06F);
        wingVertex(vc, m, ax, ay, 0.92F, 0.0F, 1.0F);
    }

    private static void wingVertex(VertexConsumer vc, Matrix4f m, float x, float y, float alpha, float u, float v) {
        vc.vertex(m, x, y, 0.0F).color(1.0F, 1.0F, 1.0F, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(0.0F, 0.0F, 1.0F).endVertex();
    }
}