package com.tnc.tnc.library.mentor;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class MentorSigils {
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(ResourceLocation.parse("tnc:textures/particle/mana_glow.png"));
    private static final MultiBufferSource.BufferSource GEOMETRY = MultiBufferSource.immediate(new BufferBuilder(65536));
    private static final Vec3 X = new Vec3(1,0,0), Y = new Vec3(0,1,0), Z = new Vec3(0,0,1);
    private static final int GOLD = 0xffd297, PEARL = 0xfff3d3, BLUE = 0x7de7eb;
    private static final double TAU = Math.PI*2;
    private static ReturnTrace trace;

    // World-space ink stays in place after the mage lifts the quill (or a viewer moves the camera).
    private record Stroke(double age, Vec3 tip, Vec3 palm) {}
    private static final class ReturnTrace {
        final MentorNetwork.Scene scene;
        final ArrayList<Stroke> ink = new ArrayList<>(80);
        Vec3 previousHeel, contact;
        double previousAge;
        ReturnTrace(MentorNetwork.Scene scene) { this.scene = scene; }
        void sample(double age, Vec3 tip, Vec3 palm, LibraryArchmage mage) {
            if (age >= 24 && age < 55 && (ink.isEmpty() || age - ink.get(ink.size()-1).age() >= .4))
                ink.add(new Stroke(age, tip, palm));
            if (age < 64 || contact != null) return;
            Vec3 heel = MentorClient.visibleSocket(mage, "return", (int)age, "staff_heel");
            if (age >= 70) {
                contact = previousHeel != null && previousAge < 70 && age - previousAge <= 2
                        ? previousHeel.lerp(heel, (70 - previousAge) / (age - previousAge)) : heel;
            } else {
                previousHeel = heel;
                previousAge = age;
            }
        }
        void draw(Pen f, double alpha) {
            for (int i=1; i<ink.size(); i++) {
                var before=ink.get(i-1); var after=ink.get(i);
                f.line(before.tip(),after.tip(),.035,GOLD,alpha);
                f.line(before.palm(),after.palm(),.022,BLUE,alpha);
            }
        }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        var mc=Minecraft.getInstance();
        MentorClient.releaseFrame();
        var scene=MentorClient.active;
        if (trace!=null && trace.scene!=scene) trace=null;
        var hit=MentorClient.impact;
        if(mc.level==null || (scene==null && hit==null)) return;
        var f=new Pen(GEOMETRY.getBuffer(GLOW),e.getCamera().getPosition());
        double now=mc.level.getGameTime()+e.getPartialTick();
        if(scene!=null && mc.level.getEntity(scene.actor()) instanceof LibraryArchmage mage) {
            double age=Math.max(0,now-scene.start());
            if (scene.cue().equals("return")) transfer(f,mage,scene,age);
            else {
                int hue=hue(scene.element());
                disc(f,MentorLessons.STAR,now,hue);
                if(scene.cue().equals("demo")) {
                    int release=MentorClient.releaseTick(scene.stage());
                    if(age<release){
                        var tip=MentorClient.visibleSocket(mage,MentorClient.clip(scene.stage()),(int)age,"staff_tip");
                        double radius=.055+(scene.stage()==1?.46:.22)*smooth(age/release);
                        f.ring(tip,X,Y,radius,age*.09,1,24,.023,hue,.92);
                        f.ring(tip,Z,Y,radius*.89,-age*.07,1,24,.020,PEARL,.86);
                        if(scene.stage()==2) f.ring(tip,X,Z,radius*1.6,age*.13,.83,32,.026,GOLD,.88);
                    }
                } else if(scene.cue().equals("charge") && mc.player!=null) {
                    var pupil=mc.player;
                    var look=pupil.getLookAngle();
                    var tip=pupil.getEyePosition().add(look.scale(1.25));
                    var side=look.cross(Y).normalize();
                    f.ring(tip,side,side.cross(look),Math.min(.24,.04+age*.025),now*.15,.86,28,.013,hue,.85);
                }
            }
        }
        if(hit!=null) {
            double u=Mth.clamp((now-hit.start())/19,0,1);
            f.ring(MentorLessons.STAR,X,Y,.45+u*1.15,u,.96,44,.045*(1-u),PEARL,1-u);
        }
        GEOMETRY.endBatch(GLOW);
    }

    private static void disc(Pen f,Vec3 at,double time,int color) {
        f.ring(at,X,Y,.83,time*.018,1,56,.023,color,.94);
        f.ring(at,X,Y,.65,-time*.032,1,44,.014,PEARL,.72);
        for(int i=0;i<8;i++) {
            double a=i*TAU/8 + time*.018;
            f.ring(at,X,Y,.94,a,.074,8,.018,GOLD,.85);
            f.line(point(at,X,Y,.75,a),point(at,X,Y,1.0,a),.020,GOLD,.92);
        }
        f.polygon(at,X,Y,.43,-time*.027,4,.019,color,.85);
        f.polygon(at,X,Y,.12,Math.PI/4,4,.023,PEARL,1);
    }

    private static void transfer(Pen f,LibraryArchmage mage,MentorNetwork.Scene s,double age) {
        Vec3 floor=s.point().add(0,.065,0);
        int tick=Math.min(95,(int)age);
        Vec3 tip=MentorClient.visibleSocket(mage,"return",tick,"staff_tip");
        Vec3 palm=MentorClient.visibleSocket(mage,"return",tick,"left_palm");
        if (trace==null) trace=new ReturnTrace(s);
        trace.sample(age,tip,palm,mage);
        double shine=smooth(age/24);
        f.ring(tip,X,Y,.14+.08*shine,age*.09,1,25,.021,PEARL,.92);
        if(age<24) return;
        trace.draw(f,Math.min(1,(85-age)/18.0));
        double drawn=smooth((age-24)/30);
        f.ring(floor,X,Z,1.66,Math.PI/2,drawn,64,.037,GOLD,.98);
        f.ring(floor,X,Z,1.50,-Math.PI/2,-drawn,64,.020,BLUE,.94);
        if(age>=44){
            double u=smooth((age-44)/20);
            f.ring(floor,X,Z,1.12,age*.025,u,48,.019,PEARL,.87);
            for(int i=0;i<12;i++) {
                double a=i*TAU/12+Math.PI/12;
                if (i+1>u*12+.5) continue;
                var root=point(floor,X,Z,1.27,a);
                Vec3 side=new Vec3(-Math.sin(a),0,Math.cos(a));
                Vec3 ray=new Vec3(Math.cos(a),0,Math.sin(a));
                f.line(root,root.add(ray.scale(.16)).add(side.scale(.065)),.019,GOLD,.93);
                f.line(root.add(ray.scale(.12)),root.add(ray.scale(.045)).subtract(side.scale(.06)),.014,PEARL,.9);
            }
        }
        if(age>=54){
            double seal=smooth((age-54)/16);
            for(int i=0;i<2;i++) f.polygon(floor,X,Z,1.07*seal,age*.012+i*Math.PI,3,.018,BLUE,.84);
            f.ring(palm,X,Y,.13,-age*.06,1,28,.017,BLUE,.83);
        }
        if(age>=70){
            Vec3 heel=trace.contact;
            double pulse=smooth((age-70)/10);
            f.ring(heel.add(0,.04,0),X,Z,.1+1.35*pulse,0,1,48,.039,PEARL,1-pulse*.22);
            for(int i=0;i<8;i++) {
                double a=i*TAU/8+age*.035;
                Vec3 prev=point(floor,X,Z,1.47,a);
                for(int j=1;j<=8;j++) {
                    double t=j/8d;
                    Vec3 next=point(floor.add(0,2.65*t*pulse,0),X,Z,1.47-.55*t,a+t*1.85*pulse);
                    f.line(prev,next,.018+.014*(1-t),i%2==0?GOLD:BLUE,.9-.4*t);prev=next;
                }
            }
        }
    }
    private static double smooth(double t){t=Mth.clamp(t,0,1);return t*t*(3-2*t);}
    private static Vec3 point(Vec3 o,Vec3 a,Vec3 b,double r,double angle){
        return o.add(a.scale(r*Math.cos(angle))).add(b.scale(r*Math.sin(angle)));
    }
    private static int hue(String id){return switch(id){case "water"->0x6acfff;case "fire"->0xff8754;case "earth"->0xd4b36f;
        case "wind"->0x9ae3b4;case "lightning"->0xc397ff;case "dark"->0xc889d9;default->0xffdf94;};}
    private record Pen(VertexConsumer out,Vec3 eye) {
        void ring(Vec3 p,Vec3 a,Vec3 b,double r,double start,double fraction,int steps,double width,int color,double alpha){
            int count=Math.max(1,(int)Math.ceil(Math.abs(fraction)*steps));
            Vec3 prev=point(p,a,b,r,start);
            for(int i=1;i<=count;i++){Vec3 next=point(p,a,b,r,start+TAU*fraction*i/count);line(prev,next,width,color,alpha);prev=next;}
        }
        void polygon(Vec3 p,Vec3 a,Vec3 b,double r,double start,int n,double w,int color,double alpha){
            ring(p,a,b,r,start,1,n,w,color,alpha);
        }
        void line(Vec3 a,Vec3 b,double w,int color,double alpha){
            if(w<=0 || alpha<=0 || a.distanceToSqr(b)<.000001) return;
            Vec3 side=b.subtract(a).cross(eye.subtract(a)).normalize().scale(w);
            vertex(a.subtract(side),.4f,.85f,color,alpha);vertex(b.subtract(side),.6f,.85f,color,alpha);
            vertex(b.add(side),.6f,.15f,color,alpha);vertex(a.add(side),.4f,.15f,color,alpha);
        }
        void vertex(Vec3 p,float u,float v,int color,double alpha){
            out.vertex(p.x-eye.x,p.y-eye.y,p.z-eye.z).color(color>>16&255,color>>8&255,color&255,Mth.clamp((int)(alpha*255),0,255))
                    .uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0,1,0).endVertex();
        }
    }
    private MentorSigils(){}
}
