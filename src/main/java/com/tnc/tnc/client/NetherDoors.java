package com.tnc.tnc.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.tnc.tnc.client.StoneArt.line;
final class NetherDoors {
    static void panel(PoseStack p,MultiBufferSource b,double x,double y,double w,double h,double z,int color,double a){
        WaterGeometry.quad(b.getBuffer(WaterRenderTypes.geometry()),p.last().pose(),
            new Vec3(x,y,z),new Vec3(x+w,y,z),new Vec3(x+w,y+h,z),new Vec3(x,y+h,z),
            (color>>16)/255f,((color>>8)&255)/255f,(color&255)/255f,(float)a);
    }
    static void draw(PoseStack p,MultiBufferSource b,double age,double dist){
        double a=min(1,age/12)*min(1,max(0,(dist-1.2)/3));
        if(a<=.001)return;
        double k=LithicMesh.ease((age-35)/4);
        p.pushPose();
        p.scale(1,(float)LithicMesh.ease(age/17),1);
        panel(p,b,-6.78,-.4,13.56,11.4,-.74,0x000000,a);
        for(int i=0;i<46;i++){
            double u=i/46.,w=6.78*(1-u*u);
            panel(p,b,-w,11+u*7.3,w*2,.17,-.73,0,a);
        }
        StoneParts.draw(p,b,"vault12",1,age,a);
        for(int s:new int[]{-1,1}){
            if(k>0){
                var m=LithicDraw.surface(p,b,5,age,a*k);
                for(int i=0;i<13;i++){
                    double t=(age*.023+LithicMesh.noise(i))%1;
                    Vec3 v=new Vec3(s*(8.5-7*t),1+i*1.14+sin(t*5+i),4*(1-t));
                    Hollow.cord(m,v,v.add(-s,1,0),v.scale(.74),new Vec3(0,6,0),.031*(1-t),0,0x7d2014,10);
                }
            }
            p.pushPose();p.translate(6.6*s,0,0);p.mulPose(Axis.YP.rotationDegrees((float)(s*k*98)));
            p.scale(-s,1,1);
            StoneParts.draw(p,b,"vaultleaf12",1,age,a);
            p.popPose();
        }
        p.popPose();
    }
}
