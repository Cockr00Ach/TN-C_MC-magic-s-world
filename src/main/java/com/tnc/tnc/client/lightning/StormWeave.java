package com.tnc.tnc.client.lightning;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.magic.TNEffects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class StormWeave {
    private static final UUID MARK=UUID.fromString(TNEffects.CHARGE_MARK);
    private static final double TAU=2*Math.PI;
    // Reuse scratch space on the render thread; nine orbiting spheres can be visible at once.
    private static final double[][] SMALL=new double[21][3], LARGE=new double[53][3];
    private static final float[] TAPER=profile(SMALL.length), LONG=profile(LARGE.length);
    private static float[] profile(int n) {
        float[] widths=new float[n];
        for(int i=0;i<n;i++)widths[i]=.08f+.92f*(float)Math.sin(Math.PI*i/(n-1));
        return widths;
    }
    public static void orb(VertexConsumer out,Matrix4f m,double x,double y,double z,float radius,
                           int theme,float alpha,double age,double cx,double cy,double cz) {
        if(radius<.001f || alpha<=.01f)return;
        double d=(cx-x)*(cx-x)+(cy-y)*(cy-y)+(cz-z)*(cz-z);
        boolean large=radius>1 && d<10000;
        int paths=large?8:d>1024?3:5;
        double[][] pts=large?LARGE:SMALL;
        for(int j=0;j<paths;j++) {
            double tilt=(j%3-1)*.64+.21*Math.sin(age*.05+j);
            double sin=Math.sin(tilt),cos=Math.cos(tilt);
            double phase=age*(j%3==2?-.19:.15)+TAU*j/paths;
            for(int i=0;i<pts.length;i++) {
                double u=(double)i/(pts.length-1);
                double lat=Math.PI*(u-.5),angle=phase+TAU*u*(j%3==2?-1.36:1.52);
                double r=radius*(.96+.035*Math.sin(i*16+j*21+age*.47));
                double h=r*Math.sin(lat),a=r*Math.cos(lat);
                double px=a*Math.cos(angle);
                pts[i][0]=x+px*cos-h*sin;
                pts[i][1]=y+h*cos+px*sin;
                pts[i][2]=z+a*Math.sin(angle);
            }
            int hue=j%3==2?LightningTheme.BLUE:theme;
            LightningBoltGeometry.polylineTapered(out,m,pts,large?LONG:TAPER,radius*(large?.037f:.065f),
                alpha,LightningTheme.WHITE,LightningTheme.mid(hue),LightningTheme.glow(hue),cx,cy,cz);
        }
        LightningBoltGeometry.billboardFlash(out,m,x,y,z,radius*1.18f,theme,.32f*alpha,cx,cy,cz);
        LightningBoltGeometry.billboardFlash(out,m,x,y,z,radius*(.36f+.07f*(float)Math.sin(age*.51)),theme,alpha,cx,cy,cz);
    }
    @SubscribeEvent public static void charge(RenderLivingEvent.Post<?,?> event) {
        var target=event.getEntity();
        var armor=target.getAttribute(Attributes.ARMOR);
        if(armor==null || armor.getModifier(MARK)==null || target.isInvisible())return;
        var cam=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(target.getPosition(event.getPartialTick()));
        if(cam.lengthSqr()>64*64)return;
        var out=event.getMultiBufferSource().getBuffer(LightningRenderTypes.BOLT);
        var m=event.getPoseStack().last().pose();
        double age=target.tickCount+event.getPartialTick(),r=target.getBbWidth()*.58+.12,h=target.getBbHeight();
        for(int i=0;i<3;i++) {
            double angle=age*.15+target.getId()+i*TAU/3;
            double y=h*(.25+.23*i+.09*Math.sin(angle));
            LightningBoltGeometry.arc(out,m,r*Math.cos(angle),y,r*Math.sin(angle),
                r*Math.cos(angle+.95),y+.16*h,r*Math.sin(angle+.95),
                target.getId()*31L+i*17L+target.tickCount/3,.022f,.94f,LightningTheme.BLUE,cam.x,cam.y,cam.z);
        }
    }
}
