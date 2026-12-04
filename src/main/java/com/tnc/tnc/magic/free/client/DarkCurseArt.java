package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalNetwork.Visual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.tnc.tnc.magic.free.ElementalNetwork.*;

/** The cut steel is visible in daylight. Only the etched veins receive a second emissive pass. */
final class DarkCurseArt {
    private static ResourceLocation texture(String path){return ResourceLocation.fromNamespaceAndPath("tnc",path);}
    private static final RenderType IRON=RenderType.entityTranslucent(texture("textures/effects/free_dark/curse_dies.png"));
    private static final RenderType VEINS=WaterEffectPass.create(texture("textures/effects/free_dark/curse_veins.png"));
    private static final RenderType INK=RenderType.entityTranslucent(texture("textures/entity/eclipse/white.png"));
    private static final double TAU=Math.PI*2;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final Vec3 right,up,front;
    private final double now;
    private final int slot;

    static int index(Ability a){
        return switch(a){
            case SHADOW_BIND -> 0; case BLIND -> 1; case WEAKNESS_CURSE -> 2; case SLOW_CURSE -> 3;
            case EROSION -> 4; case DEVOUR_CURSE -> 5; case FEAR -> 6; case MISFORTUNE -> 7;
            case HEAL_LOCK -> 8; case SILENCE -> 9; case PAIN_LINK -> 10; case DELAYED_CURSE -> 11;
            case ARMOR_EROSION -> 12; case EXPOSURE -> 13; case WEARINESS -> 14;
            default -> -1;
        };
    }
    private DarkCurseArt(PoseStack pose,MultiBufferSource buffers, double now,int slot){
        this.pose=pose;this.buffers=buffers;this.now=now;this.slot=slot;
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
        right=new Vec3(camera.getLeftVector()).scale(-1);
        up=new Vec3(camera.getUpVector());
        front=new Vec3(camera.getLookVector()).scale(-1);
    }
    static boolean draw(PoseStack pose,MultiBufferSource buffers,Visual p,Intent intent,double age,double now,double since){
        int slot=index(intent.ability());
        if(slot<0)return false;
        var art=new DarkCurseArt(pose,buffers,now,slot);
        var mc=Minecraft.getInstance();
        Entity target=mc.level==null?null:mc.level.getEntity(p.target());
        boolean wearer=target!=null && target==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        double size=intent.scale();
        if(p.phase()==ARC){
            if(p.velocity().lengthSqr()>.02 && intent.ability()==Ability.PAIN_LINK)art.thread(p.velocity(),1-clamp(since/9),true);
            else art.breakSeal(Vec3.ZERO,since,false);
            return true;
        }
        if(p.phase()==IMPACT){
            art.breakSeal(Vec3.ZERO,since,true);
            return true;
        }
        if(p.phase()!=FORM && p.phase()!=STATUS)return true;
        if(wearer)return true;
        if(p.phase()==STATUS && !ElementalVisuals.primaryDie(p.id())){
            if(intent.ability()==Ability.PAIN_LINK && p.velocity().lengthSqr()>.07)art.thread(p.velocity(),.66,false);
            return true;
        }
        var a=intent.ability();
        double h=target==null?.95:target.getBbHeight()*.5;
        double w=target==null?.35:target.getBbWidth()*.5;
        int mask=(p.target()<0?0:ElementalVisuals.curseMask(p.target()))|(1<<slot);
        int count=Integer.bitCount(mask);
        double progress=clamp(age/Math.max(1,p.duration()));
        double envelope=progress*progress*(3-2*progress);
        pose.pushPose();
        if(p.phase()==FORM){
            Vec3 wax=art.front.scale(w+.11).add(0,h*.22,0);
            double radius=(.66+.30*envelope)*Math.min(1.7,Math.sqrt(size))*(.85+.15*Math.min(1.6,h));
            art.die(wax,radius,.98,.20+.80*envelope,.82,.09*(1-envelope),p);
            art.press(wax,radius,envelope);
        }else{
            double pulse=.5+.5*Math.sin(now*.14+slot*.83);
            int rank=Integer.bitCount(mask&((1<<slot)-1));
            double radius=count==1?.54:count<=4?.41:.31;
            radius*=Mth.clamp(.82+h*.19,.82,1.34);
            int column=rank/2;
            double side=rank%2==0?1:-1;
            double band=count<=4?h*.26-column*radius*1.36:h*.69-(column%4)*radius*1.65;
            double shoulder=Math.min(2.1,w)+radius*(.72+(column/4)*1.55);
            Vec3 lock=art.right.scale(side*shoulder).add(art.front.scale(w*.63+.035)).add(0,band,0);
            art.die(lock,radius,.95,1,.44+.29*pulse,0,p);
            art.fillet(lock,side,radius,pulse);
            if(a==Ability.DELAYED_CURSE && mc.level!=null){
                double remaining=p.started()+p.duration()-mc.level.getGameTime();
                art.fuse(lock,radius,clamp(remaining/Math.max(1,p.duration())));
            }
            if(a==Ability.PAIN_LINK && p.velocity().lengthSqr()>.07)art.thread(p.velocity(),.66,false);
            // The mark remains readable when several spells share a carrier. Large body pieces
            // are reserved for isolated casts; they otherwise intersect each other at the face.
            if(count==1 && target!=null)art.attachment(a,target,h,w,p.power());
        }
        pose.popPose();
        return true;
    }

    private void die(Vec3 center,double r,double alpha,double ink,double heat,double split,Visual p){
        // Interrupted halves bite into one another at the end of the chant. The atlas keeps
        // a continuous image through the seam and the same steel profile after application.
        Vec3 wedge=right.scale(split*r);
        tile(IRON,center.subtract(wedge),r,0,.5,0,1,alpha,0);
        tile(IRON,center.add(wedge),r,.5,1,0,1,alpha,0);
        double top=1-clamp(ink);
        if(ink>.005){
            tile(VEINS,center.subtract(wedge),r,0,.5,top,1,heat,.010);
            tile(VEINS,center.add(wedge),r,.5,1,top,1,heat,.010);
        }
        if(p.phase()==STATUS && slot==4){
            for(int n=0;n<Math.min(3,p.power());n++){
                Vec3 thorn=point(center,(n-1)*r*.28,-r*.82,.016);
                shard(thorn,r*.052,r*.12,0xd988ac,alpha);
            }
        }
    }
    private void tile(RenderType pass,Vec3 at,double r,double left,double rightEdge,double top,double bottom,double alpha,double depth){
        if(alpha<=.01)return;
        double u=(slot%4)*.25, v=(slot/4)*.25;
        // Half-texel gutter prevents bleeding into the next die at oblique viewing angles.
        double unit=255./1024, inset=.5/1024;
        var out=buffers.getBuffer(pass);
        double x0=(2*left-1)*r,x1=(2*rightEdge-1)*r,y0=(1-2*bottom)*r,y1=(1-2*top)*r;
        vertex(out,point(at,x0,y0,depth),0xffffff,alpha,u+inset+left*unit,v+inset+bottom*unit);
        vertex(out,point(at,x1,y0,depth),0xffffff,alpha,u+inset+rightEdge*unit,v+inset+bottom*unit);
        vertex(out,point(at,x1,y1,depth),0xffffff,alpha,u+inset+rightEdge*unit,v+inset+top*unit);
        vertex(out,point(at,x0,y1,depth),0xffffff,alpha,u+inset+left*unit,v+inset+top*unit);
    }
    private void press(Vec3 center,double r,double q){
        // Inward-crooking dark claws borrow the cadence of the magic stone's DarkSealRenderer.
        double scale=r*(1.45-.45*q);
        for(int i=0;i<3;i++){
            double a=i*TAU/3+.45*(1-q)+slot*.19;
            Vec3 tip=polar(center,scale*.79,a+.23),hinge=polar(center,scale*1.03,a),tail=polar(center,scale*1.08,a-.44);
            triangle(tail,hinge,polar(center,scale*.93,a),0x513148,.90);
            triangle(hinge,tip,polar(center,scale*.93,a),0xbe94a7,.96);
        }
    }
    private void fillet(Vec3 mark,double side,double r,double pulse){
        Vec3 root=point(mark,-side*r*.86,-r*.08,-.09);
        Vec3 elbow=point(mark,-side*r*.69,-r*.31,-.01);
        Vec3 socket=point(mark,-side*r*.38,-r*.19,0);
        wire(root,elbow,.022,.68,0x44283f);wire(elbow,socket,.022,.76,0x9b728c);
        shard(elbow,.031,.043+.013*pulse,0xbc83a2,.85);
    }
    private void fuse(Vec3 center,double r,double remaining){
        for(int i=0;i<5;i++){
            double a= -2.85+i*.52;
            Vec3 tick=polar(center,r*.88,a);
            shard(tick,.039,.066,i<Math.ceil(remaining*5)?0xdf7396:0x423241,.92);
        }
    }
    private void breakSeal(Vec3 center,double since,boolean large){
        double q=clamp(since/(large?13.:8.));
        if(q>=1)return;
        double r=large?.77:.48,drift=r*q*(large?1.6:.65);
        Vec3 rise=up.scale(drift*.35);
        tile(IRON,center.subtract(right.scale(drift)).add(rise),r,0,.5,0,1,1-q,0);
        tile(IRON,center.add(right.scale(drift)).subtract(rise),r,.5,1,0,1,1-q,0);
        for(int n=0;n<(large?8:4);n++){
            double a=n*TAU/(large?8:4)+slot+.37;
            Vec3 p=polar(center,(.23+q)*r*(n%2==0?1.3:.78),a);
            shard(p,.062*(1-q),.12*(1-q),n%2==0?0xba6086:0xdac2c8,1-q);
        }
    }
    private void thread(Vec3 span,double alpha,boolean lash){
        if(alpha<=.02 || span.lengthSqr()<.01)return;
        Vec3 side=span.normalize().cross(front);
        if(side.lengthSqr()<.001)side=right;
        else side=side.normalize();
        for(int strand=0;strand<2;strand++){
            Vec3 old=Vec3.ZERO;
            for(int j=1;j<=14;j++){
                double t=j/14.,bend=Math.sin(Math.PI*t);
                double braid=Math.sin(t*TAU*2-now*.13+Math.PI*strand);
                Vec3 p=span.scale(t).add(side.scale((lash?.13:.084)*braid*bend)).add(0,-.22*bend,0);
                wire(old,p,lash?.030:.016,alpha,strand==0?0xc17892:0x593851);
                if(j%4==0 && strand==0)wire(p,p.add(side.scale(.12)).add(0,.10,0),.017,alpha,0xbba1b0);
                old=p;
            }
        }
    }
    private void attachment(Ability a,Entity carrier,double h,double w,int power){
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(-carrier.getYRot()));
        switch(a){
            case SHADOW_BIND -> {
                for(int n=0;n<3;n++){
                    double angle=n*TAU/3;
                    mesh("ankle-shadow-hooks",w*Math.sin(angle),-.84*h,w*Math.cos(angle),.64,angle);
                }
            }
            case BLIND -> mesh("blind-visor",0,h*.60,.06,.72,0);
            case EROSION -> mesh("erosion-fissures",0,-.08*h,w*.80,.45+.12*Math.min(3,power),0);
            case HEAL_LOCK -> mesh("heal-lock",0,.08*h,w*.77,.48,0);
            case SILENCE -> mesh("silence",0,.49*h,w*.78,.41,0);
            case ARMOR_EROSION -> mesh("armor-erosion",w*.85,.23*h,.03,.57,-.18);
            default -> {}
        }
        pose.popPose();
    }
    private void mesh(String id,double x,double y,double z,double s,double yaw){
        ElementalArt.piece(pose,buffers,"dark/"+id,x,y,z,yaw,s,now);
    }
    private Vec3 point(Vec3 origin,double x,double y,double z){
        return origin.add(right.scale(x)).add(up.scale(y)).add(front.scale(z));
    }
    private Vec3 polar(Vec3 center,double r,double angle){
        return point(center,r*Math.cos(angle),r*Math.sin(angle),.012);
    }
    private void wire(Vec3 a,Vec3 b,double width,double alpha,int color){
        Vec3 normal=b.subtract(a).cross(front);
        if(normal.lengthSqr()<1e-9)normal=right;
        Vec3 edge=normal.normalize().scale(width);
        quad(a.subtract(edge),b.subtract(edge),b.add(edge),a.add(edge),color,alpha);
    }
    private void shard(Vec3 p,double w,double h,int color,double alpha){
        Vec3 top=p.add(up.scale(h)),bot=p.subtract(up.scale(h));
        triangle(top,p.add(right.scale(w)),bot,color,alpha);
        triangle(top,bot,p.subtract(right.scale(w)),0x714558,alpha);
    }
    private void triangle(Vec3 a,Vec3 b,Vec3 c,int color,double alpha){
        quad(a,b,c,c,color,alpha);
    }
    private void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double alpha){
        var out=buffers.getBuffer(INK);
        vertex(out,a,color,alpha,0,0);vertex(out,b,color,alpha,1,0);
        vertex(out,c,color,alpha,1,1);vertex(out,d,color,alpha,0,1);
    }
    private void vertex(VertexConsumer out,Vec3 p,int color,double alpha,double u,double v){
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z)
                .color(color>>16&255,color>>8&255,color&255,(int)(255*clamp(alpha)))
                .uv((float)u,(float)v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(),(float)front.x,(float)front.y,(float)front.z).endVertex();
    }
    private static double clamp(double x){return Math.max(0,Math.min(1,x));}
}
