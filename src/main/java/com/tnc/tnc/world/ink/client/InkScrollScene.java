package com.tnc.tnc.world.ink.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.tnc.tnc.world.ink.*;
import com.tnc.tnc.world.ink.InkEncounterNetwork.Scroll;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.tnc.tnc.world.ink.InkScrollRules.*;
import static com.tnc.tnc.world.ink.client.InkPaintingRenderTypes.*;
import static com.tnc.tnc.world.ink.client.InkCraneRitualVisuals.*;

/** World-local snapshot, refreshed for spectators and late joiners. No entity or chunk ownership. */
@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class InkScrollScene {
    private static ClientLevel world;
    private static Scroll state;
    private static long received;
    private static double age,time;
    private static Vec3 camera;
    public static void accept(Scroll s){
        var level=Minecraft.getInstance().level;
        if(level==null||!level.dimension().equals(InkRealmTravel.INK_REALM))return;
        world=level;received=level.getGameTime();state=s;
    }
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e){
        if(e.getLevel()==world){state=null;world=null;}
    }
    static void begin(Vec3 eye,float partial){
        camera=eye;time=Minecraft.getInstance().level.getGameTime()+partial;
        if(world!=Minecraft.getInstance().level||time-received>45)state=null;
        age=Math.max(0,time-received);
    }
    static float density(double x,double z){
        int phase=state==null?0:state.phase();
        float a=paper(Math.hypot(x-camera.x,z-camera.z),phase);
        if(state==null)return a;
        if(state.victoryAge()>=0){
            double d=Math.hypot(x-state.mural().x,z-state.mural().z);
            a*=1-.87F*ease((60-d)/20);
            a*=1-ease(victory()/36)*(1-ease((victory()-84)/72));
        }
        if(phase==3){
            double n=Math.sin(x*.047+time*.008)+Math.sin(z*.061-time*.012);
            a*=.67F+.33F*ease(.56+n*.34);
            if(state.pending()>0)a*=1-.72F*ease(progress()*1.7);
        }
        return a;
    }
    private static double progress(){return Math.min(1,1-(state.pending()-age)/transition(state.phase()));}
    private static double victory(){return state.victoryAge()+age;}
    private static Vec3 at(double a,double r){return new Vec3(r*Math.cos(a),0,r*Math.sin(a));}
    static void draw(PoseStack pose,MultiBufferSource buffers,double floor){
        InkTraces.draw(pose,buffers,camera,time,floor);
        if(state==null)return;
        Vec3 a=state.anchor();
        if(state.phase()==3)mountains(pose,buffers,a,floor);
        if(state.pending()>0&&state.phase()>1)transitionArt(pose,buffers,a,floor);
        if(state.victoryAge()>=0)lastPage(pose,buffers,floor);
        if(state.warning()>=0)warning(pose,buffers,floor);
    }
    private static void disc(VertexConsumer out,PoseStack.Pose pose,double radius,float gray,float alpha){
        for(int i=0;i<48;i++)quad(out,pose,Vec3.ZERO,at(i*Math.PI/24,radius),at((i+1)*Math.PI/24,radius),Vec3.ZERO,gray,alpha);
    }
    private static void warning(PoseStack pose,MultiBufferSource buffers,double floor){
        double t=state.warning()+age;if(t>=WARNING+AFTER)return;
        float fade=ease((WARNING+AFTER-t)/AFTER);
        pose.pushPose();pose.translate(state.center().x,floor+.025,state.center().z);
        var out=buffers.getBuffer(INK);
        disc(out,pose.last(),RADIUS,.02F,.17F*fade);
        disc(out,pose.last(),RADIUS*ease(t/WARNING),.01F,.47F*fade);
        ring(out,pose.last(),RADIUS,.115,.001,0,.01F,fade,false);
        for(int i=0;i<3;i++){
            Vec3 v=island(state.phase(),i);
            pose.pushPose();pose.translate(v.x,.002,v.z);
            disc(out,pose.last(),ISLAND,1,fade);
            ring(out,pose.last(),ISLAND,.14,.002,t*.022,.02F,fade,false);
            ring(out,pose.last(),ISLAND-.32,.095,.002,t*.06,.32F,fade,true);
            for(int j=0;j<8;j++){
                Vec3 q=at(j*Math.PI/4+t*.035,ISLAND-.44);
                stroke(out,pose.last(),q,q.add(.015,.4+((j*7+t)%20)*.065,.02),.08,1,fade*.8F);
            }
            pose.popPose();
        }
        pose.popPose();
    }
    private static void mountains(PoseStack pose,MultiBufferSource buffers,Vec3 a,double floor){
        var out=buffers.getBuffer(paint());
        double t=state.pending()>0?ease(progress()*1.55):1;
        for(int i=0;i<10;i++){
            double angle=i*Math.PI/5+.04*Math.sin(time*.006);
            Vec3 v=at(angle,100+i%3*17);
            pose.pushPose();
            pose.translate(a.x+v.x,floor+9+t*(68+11*Math.sin(i*5+time*.009)),a.z+v.z);
            pose.mulPose(Axis.YP.rotation((float)(-angle+Math.PI/2)));
            pose.scale(1,-1,1);
            InkPaintingRenderer.upright(out,pose.last(),i%2,88,33+i%3*7,.36F*(float)t);
            pose.popPose();
        }
    }
    private static void transitionArt(PoseStack pose,MultiBufferSource buffers,Vec3 a,double floor){
        double t=progress();boolean feathers=state.phase()==2;
        int count=InkTraces.budget(feathers?248:172);
        Vec3 dest=new Vec3(a.x,floor+(feathers?6:11),a.z);
        float fade=ease(t*10)*(1-ease((t-.9)*10));
        if(!feathers){
            // A torn seam advances along three diverging faults, then the paper peels upwards.
            var paper=buffers.getBuffer(paint());
            for(int i=0;i<6;i++){
                double angle=i*Math.PI/3;
                Vec3 v=at(angle,35*(1-ease(t*1.4)));
                pose.pushPose();pose.translate(dest.x+v.x,floor+ease(t*1.6)*23,dest.z+v.z);
                pose.mulPose(Axis.YP.rotation((float)(-angle+Math.PI/2)));
                pose.mulPose(Axis.XP.rotationDegrees(90*(1-ease(t*2))));
                InkPaintingRenderer.upright(paper,pose.last(),i%2,35,18,fade*(1-ease((t-.32)*4))*.64F);
                pose.popPose();
            }
            var rip=buffers.getBuffer(DRY);
            for(int i=0;i<3;i++){
                Vec3 last=Vec3.ZERO;
                for(int j=1;j<=32*ease(t*3);j++){
                    Vec3 q=at(i*2.094+Math.sin(j*3.9+i)*.073,j*1.65);
                    stroke(rip,pose.last(),last.add(a.x,floor,a.z),q.add(a.x,floor,a.z),
                            (1.2-j*.025)*fade,.012F,fade);
                    last=q;
                }
            }
        }
        for(int i=0;i<count;i++){
            double s=i/(double)count,theta=i*2.399963+4*t;
            double r=(feathers?19:38)*Math.sin(t*Math.PI)*(.26+.74*s);
            Vec3 start=feathers?state.source().add(0,5,0):dest.add(at(theta,45*s)).add(0,-28,0);
            Vec3 v=start.lerp(dest,ease(t*1.15)).add(at(theta,r)).add(0,Math.sin(Math.PI*t)*(s*23-4),0);
            InkWashVisuals.fleck(pose,buffers,v,feathers?.62+s:1+s*2,i,time,i%4==0?.94F:.012F,fade*.87F);
        }
        pose.pushPose();pose.translate(dest.x,dest.y,dest.z);
        pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        pose.mulPose(Axis.XP.rotationDegrees(90));
        float scale=feathers?1.1F:2.35F;pose.scale(scale,scale,scale);
        var shape=new InkBestiary(buffers.getBuffer(INK),pose,fade*ease((t-.35)*4));
        if(feathers)shape.tiger();else shape.eye(ease((t-.43)*5));
        pose.popPose();
    }
    private static void lastPage(PoseStack pose,MultiBufferSource buffers,double floor){
        Vec3 site=state.mural();double t=victory();
        if(camera.subtract(site).horizontalDistanceSqr()>300*300)return;
        if(t<115){
            int count=InkTraces.budget(270);
            for(int i=0;i<count;i++){
                double s=i/(double)count,k=Math.max(0,Math.min(1,(t-i%33)/80));
                Vec3 target=site.add(at(i*2.399963,47*Math.sqrt(s)));
                Vec3 start=state.source().add(new Vec3(s*115-18,28+6*Math.sin(i*.7),Math.sin(i*.24)*11)
                        .yRot((float)Math.toRadians(90-state.yaw())));
                Vec3 drop=start.lerp(new Vec3(target.x,floor+.08,target.z),k*k);
                InkWashVisuals.fleck(pose,buffers,drop,.6+s*.8,i,time*1.4,i%7==0?.84F:.018F,ease(k*6)*ease((1-k)*9));
            }
        }
        if(t<48)return;
        pose.pushPose();pose.translate(site.x,floor,site.z);
        InkPaintingRenderer.landscape(pose,buffers,new InkPaintingPattern.Stamp(0,0,90,68,1,ease((t-48)/54)*.69F,false));
        InkPaintingRenderer.landscape(pose,buffers,new InkPaintingPattern.Stamp(0,9,84,29,3,ease((t-64)/58)*.42F,true));
        var out=buffers.getBuffer(INK);
        for(int i=0;i<3;i++){
            pose.pushPose();pose.translate(i==0?-21:i==1?16:3,.013,i==0?-3:i==1?12:-14);
            float s=i==2?1.55F:1.1F;pose.scale(s,s,s);
            var brush=new InkBestiary(out,pose,ease((t-68-26*i)/42)*.93F);
            if(i==0)brush.crane();else if(i==1)brush.tiger();else brush.dragon();
            pose.popPose();
        }
        pose.popPose();
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(state==null||world==null||world!=mc.level||mc.player==null||mc.options.hideGui||!mc.player.isAlive())return;
        var g=event.getGuiGraphics();int w=mc.getWindow().getGuiScaledWidth(),h=mc.getWindow().getGuiScaledHeight();
        if(state.phase()==3&&state.pending()>0){
            int opacity=(int)(142*ease(progress()*3)*ease((1-progress())*4));
            g.fill(0,0,w,h,opacity<<24);
        }
        if(state.stain()<=0&&state.warning()<0)return;
        double f=state.stain()/(double)LIMIT;
        for(int i=0;i<36;i++){
            int y=i*h/36,b=(i+1)*h/36+1;
            int size=(int)(w*.052*f*(.76+.19*Math.sin(i*1.3+time*.08)+.16*Math.cos(i*5)));
            if(size<1)continue;
            for(int j=1;j<=3;j++){
                int r=size*j/3;
                g.fill(0,y,r,b,0x46040404);g.fill(w-r,y,w,b,0x46040404);
            }
        }
        String label="墨染  "+state.stain()+" / 100";
        if(state.warning()>=0){
            Vec3 d=mc.player.position().subtract(state.center());
            label=state.warning()+age>=WARNING?"墨散":!exposed(state.phase(),d.x,d.z)?"留白 · 安全":
                    "踏入白圈  "+(int)Math.ceil((WARNING-state.warning()-age)/20.)+" 秒";
        }
        g.drawCenteredString(mc.font,label,w/2,h/2+32,0xFFFFFFFF);
    }
}
