package com.tnc.tnc.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.magic.TNMagicCircleEntity;
import com.tnc.tnc.magic.fire.PyreSeal;
import com.tnc.tnc.magic.water.GlacierFall;
import com.tnc.tnc.magic.water.TNWaterFieldEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import java.util.WeakHashMap;
import static java.lang.Math.*;
import static com.tnc.tnc.client.LithicMesh.*;
import static com.tnc.tnc.client.RitualMesh.UP;

final class RitualDraw {
    private static final WeakHashMap<TNMagicCircleEntity,WindEarthGroundSurface> floors=new WeakHashMap<>();
    static void pyre(TNMagicCircleEntity e,float partial,PoseStack p,MultiBufferSource b){
        boolean sky=e.style()==PyreSeal.SKY;
        double t=e.tickCount+partial, fade=ease((t+1)/6)*ease((e.life()-t)/13);
        if(fade<.005)return;
        double r=e.radius()*(.78+.22*ease(t/7));
        var floor=sky?null:floors.computeIfAbsent(e,k->new WindEarthGroundSurface(k.level(),k.position(),k.radius()*1.16));
        PyreGlyphs.emit(TNWaterFieldRenderer.surface(p,b),r,t,fade,floor);
    }
    static void eye(PoseStack p,MultiBufferSource b,double age,double r,double maxR){
        double u=min(1,age/com.tnc.tnc.magic.wind.WindChainRules.compressionTicks(5));
        var m=TempestDraw.surface(p,b,5,age,1);
        m.pressure(maxR,r,u,false);
        double size=min(29,r*.61+2)*(1+.025*sin(age*.32));
        RitualMesh.iris(LithicDraw.surface(p,b,5,age,1),size);
        // Retain a clear, dark pupil. The inscription is behind the throat.
        AstralSeals.draw(b,p.last().pose(),new Vec3(0,.031*size,0),UP,size*.91,age,.46,"wind");
    }
    static void snow(TNWaterFieldEntity e,PoseStack p,MultiBufferSource b,float fade,double age){
        double t=age%GlacierFall.PERIOD;
        int wave=(int)(age/GlacierFall.PERIOD);
        if(wave*GlacierFall.PERIOD+GlacierFall.CONTACT>e.life())return;
        for(int i=0;i<GlacierFall.COUNT;i++){
            var v=GlacierFall.site(wave,i,e.radius());
            p.pushPose();
            p.translate(v.x,0,v.z);
            double eye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(e.position().add(v));
            AstralSeals.water(b,p.last().pose(),new Vec3(0,.157,0),UP,GlacierFall.reach(i),-age,
                fade*ease(t/5)*ease((GlacierFall.PERIOD-t)/8)*.89,5);
            double opacity=fade*(.28+.72*ease((eye-1)/5));
            if(t<GlacierFall.CONTACT){
                double h=SnowGlobe.centre(i,t,e.height());
                double dist=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(e.position().add(v).add(0,h,0));
                SnowGlobe.draw(TNWaterFieldRenderer.surface(p,b),i,t,h,(float)(opacity*ease((dist/GlacierFall.size(i)-.85)/.42)),eye>64);
            }
            RitualMesh.powder(LithicDraw.surface(p,b,5,age,opacity),i,t,e.height());
            p.popPose();
        }
    }
}
