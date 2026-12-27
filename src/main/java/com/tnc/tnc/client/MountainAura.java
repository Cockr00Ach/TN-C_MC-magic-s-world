package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.tnc.tnc.adventure.ElementWands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import java.util.UUID;

/** Wand-local geometry, using the same perspective transform as the held model. */
public final class MountainAura {
    private static final UUID SOUL=UUID.fromString("a1aba201-104b-44ac-bf05-ddc38da6f023");
    private static final ResourceLocation WHITE=ResourceLocation.parse("tnc:textures/entity/beam_white.png");
    private static final float[] HEIGHT={16,35.9f,44,43,45,43};
    private static final float[] X={1,.71f,0,-.71f,-1,-.71f,0,.71f,1};
    private static final float[] Y={0,.71f,1,.71f,0,-.71f,-1,-.71f,0};
    private static final int[] BASALT={0x504137,0x332634,0x191524,0x30212b,0x573c31,0x866043,0xc1894f,0x715548};
    private static final int[] AMBER={0xffd678,0xd78930,0x834221,0xad591e,0xd79442,0xffdf86,0xffffce,0xffed83};

    public static void draw(LivingEntity e,ItemStack stack,ItemDisplayContext context,boolean left,
                            PoseStack pose,MultiBufferSource buffers,float swing,boolean armored) {
        var armor=e.getAttribute(Attributes.ARMOR);
        var modifier=armor==null?null:armor.getModifier(SOUL);
        if(modifier==null && !armored)return;
        int tier=modifier==null?2:Math.max(1,Math.min(5,(int)modifier.getAmount()));
        int wand=stack.getItem() instanceof ElementWands.Wand w?w.design.tier():0;
        var mc=Minecraft.getInstance();
        float time=e.tickCount+mc.getFrameTime();
        float beat=.5f+.5f*(float)Math.sin(time*.115f);
        float hit=(float)Math.pow(Math.sin(Math.PI*swing),4);
        float power=Math.min(1,.1f+beat*.26f+hit*.85f+(armored?.16f:0));
        pose.pushPose();
        try {
            var model=mc.getItemRenderer().getModel(stack,e.level(),e,e.getId()+context.ordinal());
            model.applyTransform(context,pose,left);
            pose.translate(0,(HEIGHT[Math.min(5,wand)]-8)/16,0);
            float k=(context.firstPerson()?.8f:1f)*(wand==0?.55f:1f)/16;
            pose.scale(k,k,k);
            var out=buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
            float radius=6+tier*.65f+beat*.55f;
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(18+beat*13));
            pose.mulPose(Axis.YP.rotationDegrees(time*(2.1f+tier*.24f)));
            int count=modifier==null?0:tier+3;
            for(int i=0;i<count;i++) {
                pose.mulPose(Axis.YP.rotationDegrees(360f/count));
                pose.pushPose();
                pose.translate(radius,Math.sin(time*.09+i*2)*1.35,0);
                pose.mulPose(Axis.XP.rotationDegrees(time*4+i*63));
                pose.mulPose(Axis.ZP.rotationDegrees(i*73+time*1.3f));
                float size=.8f+(i%3)*.3f;
                pose.scale(size,size*.85f,size);
                band(out,pose,-1.45f,-.1f,.27f,1.1f,BASALT,245);
                band(out,pose,-.1f,.12f,1.1f,1.05f,AMBER,255);
                band(out,pose,.12f,1.55f,1.05f,.06f,BASALT,245);
                pose.popPose();
            }
            pose.popPose();
            // Two translucent, stepped striking faces leave the gemstone exposed.
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            float width=(armored?8:5)+tier*.65f+hit*1.6f;
            float r=(armored?4.4f:3.3f)+tier*.32f;
            int alpha=(int)((armored?155:42)+power*45);
            if(context.firstPerson())alpha=alpha*2/3;
            for(int side=0;side<2;side++) {
                pose.mulPose(Axis.XP.rotationDegrees(180));
                band(out,pose,1,width-1,2.3f,r,BASALT,alpha);
                band(out,pose,width-1,width-.58f,r,r+.2f,AMBER,alpha+55);
                band(out,pose,width-.58f,width+.8f,r+.2f,r-.24f,BASALT,alpha);
                band(out,pose,width+.8f,width+1,r-.24f,0,AMBER,(int)(alpha*power));
                for(int j=0;j<3;j++) {
                    float edge=r+.7f+j*.55f;
                    band(out,pose,width-1.2f,width+1.1f,edge,edge,AMBER,(int)((3-j)*22*power));
                }
            }
        } finally { pose.popPose(); }
    }
    private static void band(VertexConsumer out,PoseStack pose,float a,float b,float r,float s,int[] palette,int alpha) {
        for(int i=0;i<8;i++) {
            int c=palette[i];
            point(out,pose,a,r,i,c,alpha); point(out,pose,b,s,i,c,alpha);
            point(out,pose,b,s,i+1,c,alpha); point(out,pose,a,r,i+1,c,alpha);
        }
    }
    private static void point(VertexConsumer out,PoseStack pose,float y,float r,int i,int c,int alpha) {
        out.vertex(pose.last().pose(),X[i]*r,y,Y[i]*r).color(c>>16,(c>>8)&255,c&255,alpha)
            .uv(.5f,.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
            .normal(0,1,0).endVertex();
    }
}
