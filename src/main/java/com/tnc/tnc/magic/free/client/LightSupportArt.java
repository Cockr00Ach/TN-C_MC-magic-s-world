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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.magic.free.ElementalNetwork.*;

final class LightSupportArt {
    private static final double TAU=Math.PI*2;
    private static final int BRONZE=0x97632e, GOLD=0xf0bd69, IVORY=0xfff6d0, ROSE=0xe5a093, MINT=0x9dd8b3;
    private static final RenderType GLASS=WaterEffectPass.create(ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/eclipse/white.png"));
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final double now;

    private LightSupportArt(PoseStack pose,MultiBufferSource buffers,double now){
        this.pose=pose;this.buffers=buffers;this.now=now;
    }

    static boolean draw(PoseStack pose,MultiBufferSource buffers,Visual packet,Intent intent,double age,double now,double since){
        Ability a=intent.ability();
        switch(a){
            case PURIFY,HEAL,HEAL_FIELD,LIGHT_BOON,LIGHT_SHIELD,GUARD_LINK,LIGHT_CURTAIN,LIGHT_PATH,SANCTUARY,REFLECT_LIGHT -> {}
            default -> {return false;}
        }
        var art=new LightSupportArt(pose,buffers,now);
        int p=packet.phase();
        if(p==ARC){art.contact(a,packet.velocity(),Math.max(0,since),packet.power());return true;}
        if(p==IMPACT){art.impact(a,Math.max(0,since));return true;}
        if(p!=FORM && p!=ACTIVE && p!=STATUS)return true;
        double q=p==FORM?Mth.clamp(age/Math.max(1,packet.duration()),.03,1):1;
        q=q*q*(3-2*q);
        pose.pushPose();
        boolean field=a==Ability.LIGHT_PATH||a==Ability.LIGHT_CURTAIN||a==Ability.SANCTUARY||a==Ability.HEAL_FIELD;
        if(field && p!=STATUS){
            double size=intent.scale(),grow=.12+.88*q;
            if(a==Ability.LIGHT_CURTAIN || a==Ability.LIGHT_PATH)
                pose.mulPose(Axis.YP.rotation((float)Math.atan2(packet.velocity().x,packet.velocity().z)));
            switch(a){
                case LIGHT_CURTAIN -> art.curtain(4*size*Math.sqrt(intent.power()),3.5*size,grow);
                case LIGHT_PATH -> art.causeway(4*size,1.25*size,grow);
                case HEAL_FIELD -> art.garden(4*size*grow,p==FORM?0:age);
                case SANCTUARY -> art.vault(5*size,grow,p==FORM?22*q:22+age);
                default -> {}
            }
        }else{
            // Once marks exist, the STATUS packets follow the actual wearer and outlive the cast.
            if(p!=ACTIVE || a==Ability.HEAL || a==Ability.PURIFY){
                if(a==Ability.GUARD_LINK && p==STATUS && packet.velocity().lengthSqr()>.05)
                    art.braid(ElementalVisuals.guardSpan(packet,(float)(now-Math.floor(now))),.61,false);
                var mc=Minecraft.getInstance();
                Entity target=mc.level==null?null:mc.level.getEntity(packet.target());
                if(target==null && a==Ability.REFLECT_LIGHT && mc.level!=null)target=mc.level.getPlayerByUUID(packet.owner());
                if(a==Ability.REFLECT_LIGHT && p==FORM)pose.translate(0,.80,0);
                if(target!=null){
                    float yaw=target instanceof LivingEntity l?Mth.rotLerp((float)(now-Math.floor(now)),l.yBodyRotO,l.yBodyRot):target.getYRot();
                    pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                    float w=Mth.clamp(target.getBbWidth()/.65f,.72f,2.4f),h=Mth.clamp(target.getBbHeight()/1.8f,.65f,2.5f);
                    pose.scale(w,h,w);
                }
                switch(a){
                    case HEAL -> art.blossom(new Vec3(0,-.54,0),.67+.31*q,9,.18+.78*q);
                    case PURIFY -> art.sweep(q,p==ACTIVE?Math.min(1,age/12):0);
                    case LIGHT_BOON -> art.mantle(q);
                    case LIGHT_SHIELD -> art.guard(q,false,p==FORM?18*q:22+now, target==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson());
                    case GUARD_LINK -> art.guard(q,true,0,false);
                    case REFLECT_LIGHT -> art.mirrors(q);
                    case LIGHT_PATH -> art.walkPrint();
                    default -> {}
                }
            }
        }
        pose.popPose();
        return true;
    }

    private void garden(double r,double age){
        double pulse=(age%30)/30;
        blossom(new Vec3(0,.035,0),r*.30,7,.62+.28*Math.cos(pulse*TAU));
        for(int i=0;i<7;i++){
            double a=i*TAU/7;
            Vec3 heel=polar(a,r*.36,.052),tip=polar(a+.27,r,.11),bend=polar(a+.52,r*.67,.065);
            curve(heel,bend,tip,.042*r,.68,GOLD);
            Vec3 point=bezier(heel,bend,tip,pulse);
            diamond(point,.035*r,.058*r,MINT,.90);
            Vec3 side=bend.add(polar(a+1.45,r*.15,.13));
            curve(bend,bend.lerp(side,.4).add(0,.13,0),side,.022*r,.70,MINT);
            mesh("heal-petal",tip,a+Math.PI,.31*r,-23,0);
        }
    }

    private void blossom(Vec3 at,double size,int leaves,double opening){
        for(int i=0;i<leaves;i++){
            double a=i*TAU/leaves;
            mesh("heal-petal",at.add(polar(a,.11*size,.03)),a,size,-75+68*opening,0);
        }
        diamond(at.add(0,.24*size,0),.13*size,.38*size,IVORY,.91);
    }

    private void mantle(double q){
        for(int side:new int[]{-1,1}){
            pose.pushPose();pose.scale(side,1,1);
            Vec3 root=new Vec3(.27,.29,-.21);
            for(int i=0;i<4;i++){
                double spread=((i*11+9)*q+6*Math.sin(now*.095+i*.24));
                mesh("boon-feather",root.add(i*.13,.03*i,-i*.025),.27,.95-.09*i,-18,-spread);
            }
            curve(root,root.add(.37,.34,-.08),root.add(.72,.28,-.10),.055,.84,GOLD);
            pose.popPose();
        }
    }

    private void guard(double q,boolean link,double tick,boolean firstPerson){
        if(link){
            for(int side:new int[]{-1,1}){
                Vec3 socket=new Vec3(side*.34,.09,.17);
                diamond(socket,.16*q,.32*q,GOLD,.90);
                mesh("boon-feather",socket.add(0,-.09,-.05),side*.85,.67*q,-28,side*31);
            }
            return;
        }
        pose.pushPose();
        // Leave the crosshair clear for the wearer. Viewed from outside the shield sits on the lead arm.
        pose.translate(firstPerson?.57:.22,firstPerson?-.20:.05,.66);
        float wheel=(float)((firstPerson?.48:.72)*q);
        pose.scale(wheel,wheel,wheel);
        LightAssembly.draw("shield",pose,buffers,tick);
        pose.popPose();
        for(int i=0;i<3;i++){
            double a=i*TAU/3+now*.015;
            Vec3 peak=polar(a,.62*q,.63*q),edge=polar(a+.44,.80*q,.02);
            curve(peak,edge.add(0,.32,0),edge,.046,.90,GOLD);
            curve(edge,edge.add(0,-.40,0),polar(a+.22,.59*q,-.74*q),.043,.83,IVORY);
            diamond(edge,.095,.13,GOLD,.88);
        }
    }

    private void sweep(double q,double progression){
        // Twin halves of the cleansing comb pass from the ankles to the shoulders.
        double y=-.71+q*.24+progression*1.40;
        for(int side:new int[]{-1,1}){
            Vec3 point=new Vec3(side*.64,y,.08);
            mesh("boon-feather",point,side*.5,.71*q,-21,side*41);
            curve(point,point.add(0,.13,-.68),new Vec3(0,y,-.55),.052,.91,IVORY);
            curve(point,point.add(0,.15,.68),new Vec3(0,y+.01,.55),.034,.77,MINT);
        }
    }

    private void mirrors(double q){
        mesh("reflection-plates",Vec3.ZERO,now*.029,1.39*q,0,0);
        for(int i=0;i<3;i++){
            double a=i*TAU/3+now*.029;
            Vec3 at=polar(a,.79*q,.09+.16*Math.sin(a));
            pose.pushPose();pose.translate(at.x,at.y,at.z);pose.mulPose(Axis.YP.rotation((float)a));
            mirrorPane(.25*q,.45*q);pose.popPose();
        }
    }

    private void mirrorPane(double w,double h){
        Vec3 top=new Vec3(0,h,0),bottom=new Vec3(0,-h,0),left=new Vec3(-w,0,0),right=new Vec3(w,0,0);
        quad(top,right,bottom,left,0x8cd4e7,.36);
        beam(top,right,.035,.97,GOLD);beam(right,bottom,.035,.97,BRONZE);
        beam(bottom,left,.035,.97,GOLD);beam(left,top,.035,.97,IVORY);
    }

    private void curtain(double half,double height,double growth){
        double w=half*growth,h=height*(.08+.92*growth*growth);
        for(int j=0;j<8;j++){
            double x0=(j/4.-1)*w,x1=((j+1)/4.-1)*w,x=(x0+x1)/2;
            double crown=h*(.86+.11*Math.cos(j*.9+now*.042));
            Vec3 l=new Vec3(x0,.04,0),r=new Vec3(x1,.04,0),head=new Vec3(x,crown,0);
            Vec3 mid=new Vec3(x,.4*h+.14*h*Math.sin(j+now*.09),.075);
            quad(l,mid,head,new Vec3(x0,crown*.77,0),0xf5cf79,.19);
            quad(r,new Vec3(x1,crown*.79,0),head,mid,0xb4cbef,.23);
            curve(l.add(0,.17*h,0),mid.add(-w*.07,0,.08),head,.040,.70,GOLD);
            curve(r.add(0,.34*h,0),mid.add(w*.07,.15*h,.06),head,.034,.82,IVORY);
            diamond(head,.074,.17,IVORY,.83);
        }
        for(int side:new int[]{-1,1})
            mesh("curtain-shards",new Vec3(side*(w-.25*growth),.035,0),side*.12,h*.58,0,side*8);
    }

    private void causeway(double halfLength,double halfWidth,double q){
        double z=halfLength*q,w=halfWidth;
        for(int side:new int[]{-1,1}){
            Vec3 start=new Vec3(side*w,.045,-z),end=new Vec3(side*w,.045,z);
            beam(start,end,.038,.77,GOLD);
            for(int j=0;j<6;j++){
                double at=(j/3.-.86)*z,t=(now*.037+j*.39)%1;
                Vec3 tip=new Vec3(side*.16*w,.05,at+z*.16),wing=new Vec3(side*w*.87,.05,at-z*.09);
                beam(wing,tip,.056,.42+.45*t,IVORY);
                diamond(wing,.065,.10,GOLD,.78);
            }
        }
    }

    private void walkPrint(){
        for(int side:new int[]{-1,1}){
            double beat=.5+.5*Math.sin(now*.35+side*1.57);
            Vec3 heel=new Vec3(side*.18,-.86,-.28*beat);
            curve(heel,heel.add(side*.18,.10,-.12),heel.add(side*.12,.26,-.36),.043,.65,GOLD);
        }
    }

    private void vault(double r,double growth,double tick){
        double boundary=r*(.35+.65*growth);
        for(int i=0;i<2;i++){
            pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(i*180));
            pose.translate(0,.035,boundary*.83);
            float size=(float)(r*.205*growth);
            pose.scale(size,size,size);
            LightAssembly.draw("arch",pose,buffers,tick);
            pose.popPose();
        }
        double height=r*.84*growth;
        for(int i=0;i<4;i++){
            double a=(i+.5)*TAU/4;
            Vec3 foot=polar(a,boundary,.055), cap=new Vec3(0,height,0);
            curve(foot,polar(a,boundary*.84,height*.85),cap,.052,.83,GOLD);
            Vec3 next=polar(a+TAU/4,boundary,.055);
            curve(foot,polar(a+TAU/8,boundary*1.36,.10),next,.048,.76,BRONZE);
        }
        diamond(new Vec3(0,height,0),.20*growth,.33*growth,IVORY,.86);
    }

    private void braid(Vec3 span,double alpha,boolean pulse){
        if(span.lengthSqr()<.03)return;
        Vec3 side=span.normalize().cross(new Vec3(0,1,0)).normalize();
        if(side.lengthSqr()<.001)side=new Vec3(1,0,0);
        for(int arm:new int[]{-1,1}){
            Vec3 prev=Vec3.ZERO;
            for(int i=1;i<=12;i++){
                double t=i/12., arch=Math.sin(Math.PI*t);
                Vec3 pt=span.scale(t).add(side.scale(arm*.14*arch*Math.cos(t*TAU+now*.075))).add(0,-arch*.17,0);
                beam(prev,pt,pulse?.047:.030,alpha,arm>0?GOLD:IVORY);prev=pt;
            }
        }
        double t=now*.068-Math.floor(now*.068);
        diamond(span.scale(t).add(0,-.17*Math.sin(Math.PI*t),0),.075,.105,IVORY,alpha);
    }

    private void contact(Ability a,Vec3 span,double since,int power){
        double t=Math.min(1,since/8),alpha=1-t;
        if(alpha<=0)return;
        switch(a){
            case LIGHT_SHIELD,LIGHT_CURTAIN -> {
                // Shield contacts arrive as centre → impact. Curtains send impact → outgoing arrow.
                Vec3 at=a==Ability.LIGHT_SHIELD?span:Vec3.ZERO;
                pose.pushPose();pose.translate(at.x,at.y,at.z);ElementalArt.orient(pose,span);
                for(int i=0;i<5;i++){
                    double angle=i*TAU/5, radius=.16+.67*t;
                    Vec3 root=new Vec3(Math.cos(angle)*radius,Math.sin(angle)*radius,.04);
                    Vec3 tip=root.scale(1.45).add(0,0,.24*(1-t));
                    beam(root,tip,.068,alpha,IVORY);
                }
                mirrorPane(.13+.29*t,.18+.40*t);pose.popPose();
            }
            case GUARD_LINK -> braid(span,alpha,true);
            case REFLECT_LIGHT -> {
                if(power==255){
                    Vec3 pt=span.scale(t);diamond(pt,.24*(1-t),.41*(1-t),GOLD,alpha);
                    beam(pt,span,.072,alpha,IVORY);
                }else{
                    beam(Vec3.ZERO,span,.16*alpha,alpha,GOLD);beam(Vec3.ZERO,span,.055,alpha,IVORY);
                    diamond(span.scale(t),.27*(1-t),.31*(1-t),IVORY,alpha);
                }
            }
            default -> {}
        }
    }

    private void impact(Ability a,double since){
        double q=Math.min(1,since/12);
        if(q>=1)return;
        if(a==Ability.HEAL||a==Ability.HEAL_FIELD){
            for(int i=0;i<5;i++){
                double angle=i*TAU/5+q*.75;
                Vec3 p=polar(angle,(.23+.55*(1-q)),q*.96-.32);
                diamond(p,.085*(1-q),.21*(1-q),i%2==0?(a==Ability.HEAL?ROSE:MINT):IVORY,1-q);
            }
        }else if(a==Ability.LIGHT_PATH){
            for(int side:new int[]{-1,1}){
                Vec3 foot=new Vec3(side*(.14+.19*q),.08+.43*q,0);
                diamond(foot,.068*(1-q),.16*(1-q),IVORY,1-q);
            }
        }else if(a==Ability.PURIFY||a==Ability.SANCTUARY){
            for(int i=0;i<6;i++){
                Vec3 at=polar(i*TAU/6,.20+.78*q,.16+q*.49);
                beam(at,at.add(0,.24*(1-q),0),.067,1-q,IVORY);
                diamond(at,.08*(1-q),.12*(1-q),MINT,1-q);
            }
        }
    }

    private void mesh(String key,Vec3 at,double yaw,double size,double pitch,double roll){
        if(size<.01)return;
        pose.pushPose();pose.translate(at.x,at.y,at.z);
        pose.mulPose(Axis.YP.rotation((float)yaw));pose.mulPose(Axis.XP.rotationDegrees((float)pitch));pose.mulPose(Axis.ZP.rotationDegrees((float)roll));
        pose.scale((float)size,(float)size,(float)size);
        ElementalMeshes.draw(pose,buffers,"light/"+key,1,now);
        pose.popPose();
    }

    private void diamond(Vec3 at,double w,double h,int color,double alpha){
        Vec3 top=at.add(0,h,0),low=at.add(0,-h,0);
        for(int j=0;j<4;j++){
            Vec3 l=at.add(polar(j*Math.PI/2,w,0)),r=at.add(polar((j+1)*Math.PI/2,w,0));
            quad(top,l,low,r,j%2==0?color:GOLD,alpha);
        }
    }

    private void curve(Vec3 a,Vec3 control,Vec3 b,double width,double alpha,int color){
        Vec3 prev=a;
        for(int i=1;i<=8;i++){
            double t=i/8.;Vec3 next=bezier(a,control,b,t);
            beam(prev,next,width*(.64+.36*Math.sin(Math.PI*(t-.0625))),alpha,color);prev=next;
        }
    }

    private void beam(Vec3 a,Vec3 b,double width,double alpha,int color){
        if(alpha<.012||width<.001)return;
        Vec3 span=b.subtract(a);if(span.lengthSqr()<1e-6)return;
        Vec3 axis=span.normalize(),side=axis.cross(Math.abs(axis.y)<.92?new Vec3(0,1,0):new Vec3(1,0,0)).normalize().scale(width);
        Vec3 crest=axis.cross(side).scale(.66);
        // Faceted raised metal. One shaded face remains legible on clouds; the opposing face catches the light.
        quad(a.subtract(side),b.subtract(side),b.add(crest),a.add(crest),color,alpha);
        quad(a.add(crest),b.add(crest),b.add(side),a.add(side),IVORY,alpha*.88);
        quad(a.add(side),b.add(side),b.subtract(side),a.subtract(side),BRONZE,alpha*.72);
    }

    private void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int tint,double alpha){
        VertexConsumer out=buffers.getBuffer(GLASS);
        vertex(out,a,tint,alpha);vertex(out,b,tint,alpha);vertex(out,c,tint,alpha);vertex(out,d,tint,alpha);
    }
    private void vertex(VertexConsumer out,Vec3 at,int tint,double alpha){
        out.vertex(pose.last().pose(),(float)at.x,(float)at.y,(float)at.z).color((tint>>16)&255,(tint>>8)&255,tint&255,(int)(255*Mth.clamp(alpha,0,1)))
            .uv(.5f,.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(),0,1,0).endVertex();
    }
    private static Vec3 bezier(Vec3 a,Vec3 control,Vec3 b,double t){return a.lerp(control,t).lerp(control.lerp(b,t),t);}
    private static Vec3 polar(double a,double r,double y){return new Vec3(Math.cos(a)*r,y,Math.sin(a)*r);}
}
