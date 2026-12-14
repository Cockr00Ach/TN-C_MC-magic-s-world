package com.tnc.tnc.client;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;
import static java.lang.Math.*;
import static com.tnc.tnc.client.LithicMesh.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class LithicDraw {
    private static final WeakHashMap<EarthAttackEntity,WindEarthGroundSurface> floors=new WeakHashMap<>();
    static LithicMesh surface(PoseStack p,MultiBufferSource b,int rank,double t,double opacity){
        var out=b.getBuffer(WaterRenderTypes.geometry());var m=p.last().pose();
        return new LithicMesh((x,y,z,w,c,f)->{
            int a=(int)(255*f);
            vertex(out,m,x,c,a);vertex(out,m,y,c,a);vertex(out,m,z,c,a);vertex(out,m,w,c,a);
        },rank,t,opacity);
    }
    static LithicMesh hide(PoseStack p,MultiBufferSource b,int rank,double t,double opacity){
        var out=b.getBuffer(StoneParts.SCORIA);var m=p.last().pose();
        var n=new org.joml.Vector3f();var normal=p.last().normal();
        return new LithicMesh((x,y,z,w,c,f)->{
            int a=(int)(255*f);
            StoneParts.normal(n,normal,(float)(y.x-x.x),(float)(y.y-x.y),(float)(y.z-x.z),
                (float)(z.x-x.x),(float)(z.y-x.y),(float)(z.z-x.z));
            skin(out,m,x,c,a,n);skin(out,m,y,c,a,n);skin(out,m,z,c,a,n);skin(out,m,w,c,a,n);
        },rank,t,opacity);
    }
    private static void skin(VertexConsumer out,org.joml.Matrix4f m,Vec3 v,int c,int a,org.joml.Vector3f n){
        StoneParts.skin(out.vertex(m,(float)v.x,(float)v.y,(float)v.z).color(c>>16,c>>8&255,c&255,a),
            (float)v.x,(float)v.y,(float)v.z,n);
    }
    private static void vertex(VertexConsumer out,org.joml.Matrix4f m,Vec3 v,int c,int a){
        out.vertex(m,(float)v.x,(float)v.y,(float)v.z).color(c>>16,c>>8&255,c&255,a).endVertex();
    }
    static boolean render(EarthAttackEntity e,float partial,PoseStack p,MultiBufferSource b){
        if(e.model().startsWith("stone_lancer_"))return false;
        double t=e.age(partial),age=t-e.waitTicks(),burst=e.done()?max(0,t-e.burstAge()):-1;
        if(e.meteor()||e.tectonic()){
            double lift=5+31*FaultRules.rise(t);
            var mesh=surface(p,b,5,t,burst<0?1:1-ease((burst-28)/14));
            if(e.tectonic()){
                var floor=floors.computeIfAbsent(e,k->new WindEarthGroundSurface(k.level(),k.position().add(0,-lift,0),34));
                mesh.satellite(t,burst,lift,floor::y);
            }else if(!e.done()){
                p.pushPose();
                double q=FaultRules.descent(age*104/148),r=36*max(.002,ease(t/25));
                double yaw=toRadians(e.getYRot());
                Vec3 path=new Vec3(-sin(yaw)*78*(1-q),34+41*(1-q),cos(yaw)*78*(1-q));
                double dist=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(e.position().add(path));
                p.translate(path.x,path.y,path.z);
                p.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
                p.mulPose(Axis.XP.rotationDegrees(59));
                mesh=surface(p,b,5,t,ease((dist-r*.86)/max(2,r*.22)));
                mesh.entry(r);
                p.mulPose(Axis.YP.rotationDegrees((float)(t*.51)));
                surface(p,b,5,t,mesh.alpha).meteor(r);
                p.popPose();
            }
            if(e.done())mesh.blast(burst,e.meteor()?62:30,e.meteor());
            return true;
        }
        if(e.done()&&(e.mode()==0||e.mode()==5||e.mode()==7)){
            if(!e.model().startsWith("earth_"))return false;
            var m=surface(p,b,3,t,1-ease(burst/14));
            for(int i=0;i<28;i++){
                double f=sat(burst/14),s=.075+.145*noise(i);
                Vec3 v=pol(i*GOLD,(1+noise(i+14)*3)*f,(.75+noise(i+9)*2.35)*4*f*(1-f));
                m.chip(v,s,2*s,s,i+f*6,SHALE[1+i%4]);
            }
            if(e.mode()==7)m.spire(e.scale(),e.height(),e.getId()%83);
            return true;
        }
        if(e.done())return false;
        if(e.mode()==5&&e.model().equals("earth_shell")){
            if(age<0)return true;
            p.pushPose();p.mulPose(Axis.YP.rotationDegrees((float)(age*14)));
            p.mulPose(Axis.XP.rotationDegrees((float)(age*9)));
            p.scale(e.scale(),e.scale(),e.scale());surface(p,b,3,t,1).missile();p.popPose();
            return true;
        }
        if(!e.model().equals("earth_spike_sharp")&&!e.model().equals("earth_spear_sharp")&&!e.model().equals("earth_pillar"))return false;
        if(age<0&&e.mode()!=0)return true;
        double h=e.height(),w=e.scale(),fade=1;
        p.pushPose();
        if(e.mode()==0){
            p.mulPose(Axis.YP.rotationDegrees(e.getYRot()));p.mulPose(Axis.XP.rotationDegrees(90+e.getXRot()));
            p.translate(0,-h,0);fade=ease(t/5);
        }else if(e.mode()==8){
            h*=EarthLaunchLayout.grow(age/45);w*=1.48;fade=1-ease((age-77)/8);
        }else if(e.mode()==1){
            h*=EarthRuptureLayout.rise(sat(age/8));fade=1-ease((t-70)/18);
        }else if(e.mode()!=7){p.popPose();return false;}
        if(h>.01)surface(p,b,h>10?5:3,t,fade).spire(w,h,e.getId()%83);
        p.popPose();return true;
    }
    private static float tint;
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> scene=new java.lang.ref.WeakReference<>(null);
    private static boolean active(){
        var mc=Minecraft.getInstance();
        return tint>0&&mc.level!=null&&scene.get()==mc.level&&mc.player!=null
            &&mc.gameRenderer.getMainCamera().getFluidInCamera()==net.minecraft.world.level.material.FogType.NONE;
    }
    @SubscribeEvent public static void sky(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
        var mc=Minecraft.getInstance();tint=0;
        if(mc.level==null||mc.player==null)return;
        if(scene.get()!=mc.level)scene=new java.lang.ref.WeakReference<>(mc.level);
        var eye=mc.gameRenderer.getMainCamera().getPosition();
        for(var who:mc.level.players()){
            double distance=eye.distanceTo(who.position());
            if(distance>112)continue;
            if(who instanceof net.spell_engine.internals.casting.SpellCasterEntity caster){
                var cast=caster.getSpellCastProcess();
                if(cast!=null&&cast.id()!=null&&"tnc:star_quake".equals(cast.id().toString())){
                    double u=(cast.spellCastTicksSoFar(mc.level.getGameTime())+e.getPartialTick())/max(1,cast.length());
                    tint=max(tint,(float)(.43*ease(u)*ease((112-distance)/40)));
                }
            }
        }
        for(var rock:mc.level.getEntitiesOfClass(EarthAttackEntity.class,new net.minecraft.world.phys.AABB(eye,eye).inflate(166),EarthAttackEntity::meteor)){
            double age=rock.age(e.getPartialTick()),range=eye.distanceTo(rock.getPosition(e.getPartialTick()));
            double power=rock.done()?1-ease((age-rock.burstAge())/42):.43+.57*ease(age/102);
            tint=max(tint,(float)(power*ease((166-range)/48)));
        }
    }
    // No sky shell, camera transform or world time changes. Fade the atmosphere before HUD text.
    @SubscribeEvent public static void afterWorld(RenderGuiEvent.Pre event){
        if(!active()||Minecraft.getInstance().screen!=null)return;
        var g=event.getGuiGraphics();
        int top=((int)(tint*54)<<24)|0xb91d0a;
        int bottom=((int)(tint*12)<<24)|0xff5719;
        g.fillGradient(0,0,g.guiWidth(),g.guiHeight(),top,bottom);
    }
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e){
        if(!active())return;
        float a=tint*.63f;
        e.setRed(e.getRed()*(1-a)+.99f*a);
        e.setGreen(e.getGreen()*(1-a)+.265f*a);
        e.setBlue(e.getBlue()*(1-a)+.114f*a);
    }
}
