package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.client.WindBladeQi;
import com.tnc.tnc.client.FreeWindStoneShapes;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;

/** Feather vanes with the jade midtone and pale cutting edge of the stone's wind chain. */
final class StoneWindMovementArt {
    private static final RenderType INK=RenderType.entityTranslucent(
            ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/eclipse/white.png"));
    private static final int DEEP=0x185E65, VIRIDIAN=0x288B78, MINT=rgb(WindBladeQi.MID),
            EDGE=0xE6FBE5, SAGE=0x87995B, LEAF_EDGE=0xCAD28A;
    private static final double TAU=Math.PI*2;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final double age,phaseTime,scale,rangeScale;
    private final Entity caster,target;
    private final Vec3 origin, camera;
    private final float partial;
    private final double yaw;
    private final boolean forming;
    private double alpha;

    private StoneWindMovementArt(PoseStack pose,MultiBufferSource buffers,ElementalNetwork.Visual packet,
                                 Intent intent,double age,double now,double since){
        this.pose=pose;this.buffers=buffers;this.age=age;this.phaseTime=since;
        var mc=Minecraft.getInstance();
        partial=mc.getFrameTime();rangeScale=intent.scale();scale=Math.sqrt(rangeScale);forming=packet.phase()==ElementalNetwork.FORM;
        caster=mc.level.getPlayerByUUID(packet.owner());
        target=packet.target()<0?null:mc.level.getEntity(packet.target());
        boolean attached=packet.phase()==ElementalNetwork.STATUS ||
                packet.phase()==ElementalNetwork.ACTIVE && ElementalArt.anchors(intent.ability());
        origin=target!=null && attached?target.getPosition(partial).add(0,target.getBbHeight()*.5,0):packet.at();
        Vec3 heading=packet.velocity();
        if(packet.phase()==ElementalNetwork.STATUS && target!=null && target.getDeltaMovement().horizontalDistanceSqr()>.003)
            heading=target.getDeltaMovement().scale(intent.ability()==Ability.HEADWIND?-1:1);
        if((intent.ability()==Ability.GLIDE && caster!=null) || heading.horizontalDistanceSqr()<.001)
            heading=caster==null?new Vec3(0,0,1):caster.getViewVector(partial);
        yaw=Math.atan2(heading.x,heading.z);
        camera=local(mc.gameRenderer.getMainCamera().getPosition());
        alpha=forming?.25+.72*unit((age+.5)/Math.max(1,packet.duration())):1;
    }
    static boolean draw(PoseStack pose,MultiBufferSource buffers,ElementalNetwork.Visual p,Intent i,
                        double age,double now,double since){
        switch(i.ability()){
            case TAKEOFF,UPDRAFT,WIND_STEP,LAUNCH,GLIDE,AIR_JUMP,TAILWIND,HEADWIND,WIND_LIFT,DOWNDRAFT -> {}
            default -> { return false; }
        }
        if(Minecraft.getInstance().level==null)return true;
        var art=new StoneWindMovementArt(pose,buffers,p,i,age,now,since);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float)art.yaw));
        art.paint(p,i);
        pose.popPose();
        return true;
    }
    private void paint(ElementalNetwork.Visual p,Intent i){
        double q=forming?ease((age+.5)/Math.max(1,p.duration())):1;
        Ability a=i.ability();
        if(p.phase()==ElementalNetwork.ARC){
            if(a==Ability.WIND_STEP)dashPath(local(p.at().add(p.velocity())));
            return;
        }
        if(p.phase()==ElementalNetwork.STATUS){
            if((a==Ability.TAILWIND||a==Ability.HEADWIND)&&target!=null)
                ankleTrace(a==Ability.TAILWIND);
            return;
        }
        if(p.phase()==ElementalNetwork.IMPACT){
            contact(a);return;
        }
        if(!forming && p.phase()!=ElementalNetwork.ACTIVE)return;
        switch(a){
            case TAKEOFF -> takeoff(q);
            case AIR_JUMP -> airJump(q);
            case UPDRAFT -> risingUppercut(q);
            case LAUNCH -> forwardThrow(q);
            case WIND_STEP -> {if(forming)dashGather(q);}
            case WIND_LIFT -> liftCradle(q);
            case DOWNDRAFT -> downstroke(q);
            case GLIDE -> wings(q);
            case TAILWIND,HEADWIND -> currentField(a==Ability.TAILWIND,q);
            default -> {}
        }
    }
    private static double unit(double x){return Math.max(0,Math.min(1,x));}
    private static double ease(double x){x=unit(x);return x*x*(3-2*x);}
    private static double frac(double x){return x-Math.floor(x);}
    private static Vec3 polar(double angle,double r,double y){
        return new Vec3(Math.cos(angle)*r,y,Math.sin(angle)*r);
    }
    private Vec3 local(Vec3 world){
        Vec3 delta=world.subtract(origin);
        double c=Math.cos(yaw),s=Math.sin(yaw);
        return new Vec3(delta.x*c-delta.z*s,delta.y,delta.x*s+delta.z*c);
    }
    private static int rgb(float[] c){return Math.round(255*c[0])<<16 | Math.round(255*c[1])<<8 | Math.round(255*c[2]);}
    private void vertex(VertexConsumer out,Vec3 at,int tint,double opacity){
        out.vertex(pose.last().pose(),(float)at.x,(float)at.y,(float)at.z)
                .color(tint>>16&255,tint>>8&255,tint&255,(int)(255*unit(alpha*opacity)))
                .uv(.5f,.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0x00D000D0)
                .normal(pose.last().normal(),0,1,0).endVertex();
    }

    // A single tapered sheet has a dark underside, a broad mint face and a sliver of foam.
    // Build adjoining segments with a shared normal and coordinates so turning curves never gap.
    private void vane(int steps,double width,double opacity,DoubleFunction<Vec3> path){
        if(opacity*alpha<.035||width<.007)return;
        VertexConsumer out=buffers.getBuffer(INK);
        Vec3 center=path.apply(0),prev=center,next=path.apply(1.0/steps);
        Vec3 edge0=center,keel0=center,lip0=center,top0=center,previousSide=Vec3.ZERO;
        for(int n=0;n<=steps;n++){
            double u=n/(double)steps;
            Vec3 side=next.subtract(prev).cross(camera.subtract(center)).normalize();
            if(side.lengthSqr()<.1)side=previousSide;
            if(side.dot(previousSide)<0)side=side.scale(-1);
            previousSide=side;
            double w=width*Math.pow(Math.sin(Math.PI*u),.64);
            Vec3 edge=center.subtract(side.scale(w));
            Vec3 keel=center.subtract(side.scale(w*.35));
            Vec3 lip=center.add(side.scale(w*.74)),top=center.add(side.scale(w));
            if(n>0){
                vertex(out,edge0,DEEP,opacity*.64);vertex(out,edge,DEEP,opacity*.64);
                vertex(out,keel,VIRIDIAN,opacity);vertex(out,keel0,VIRIDIAN,opacity);
                vertex(out,keel0,VIRIDIAN,opacity);vertex(out,keel,VIRIDIAN,opacity);
                vertex(out,lip,MINT,opacity*.88);vertex(out,lip0,MINT,opacity*.88);
                vertex(out,lip0,MINT,opacity*.88);vertex(out,lip,MINT,opacity*.88);
                vertex(out,top,EDGE,opacity);vertex(out,top0,EDGE,opacity);
            }
            edge0=edge;keel0=keel;lip0=lip;top0=top;prev=center;center=next;
            if(n<steps-1)next=path.apply((n+2.0)/steps);
        }
    }
    private void sweep(Vec3 base,double angle,double turn,double inner,double outer,double height,
                       double width,double opacity){
        vane(16,width,opacity,u->base.add(polar(angle+turn*u,inner+(outer-inner)*u,height*u)));
    }
    private void leaf(Vec3 center,double spin,double size,double opacity){
        if(opacity*alpha<.04)return;
        double c=Math.cos(spin)*size,s=Math.sin(spin)*size;
        Vec3 a=center.add(-c,.04,-s),b=center.add(c,.14,s);
        Vec3 left=center.add(s*.34,.10,-c*.34),right=center.add(-s*.32,-.03,c*.32);
        var out=buffers.getBuffer(INK);
        vertex(out,a,SAGE,opacity);vertex(out,left,LEAF_EDGE,opacity);vertex(out,b,LEAF_EDGE,opacity);vertex(out,right,SAGE,opacity);
    }
    private Vec3 casterFeet(){
        return caster==null?Vec3.ZERO:local(caster.getPosition(partial));
    }
    private void rotor(Vec3 base,double radius,double spin,double width,double opacity){
        for(int blade=0;blade<3;blade++)
            sweep(base,spin+blade*TAU/3,-1.52,radius*.58,radius,.11*radius,width,opacity);
    }

    private void takeoff(double q){
        double spin=age*(forming?.095:.24);
        FreeWindStoneShapes.seal(pose,buffers,scale*(forming?.65+.75*q:1.40+.035*age),age,
                (float)(forming?.64*alpha:Math.max(0,.68*(1-age/8))));
        rotor(Vec3.ZERO,scale*(forming?1.75-.93*q:.82+.16*age),spin,.16,forming?.83:unit(1-age/12));
        if(forming){
            for(int n=0;n<3;n++)sweep(Vec3.ZERO,n*TAU/3+spin,-1.55,.35,1.4-q*.4,.32+.16*q,.10,q);
            return;
        }
        Vec3 feet=casterFeet(); double height=Math.max(.34,feet.y);
        double fade=unit((12-age)/5);
        for(int n=0;n<3;n++){
            double phase=n*TAU/3+spin;
            vane(16,.15*scale,fade,u->feet.scale(u).add(polar(phase-3.2*u,scale*(1.0-.74*u),.08+(height-feet.y)*u)));
        }
        for(int n=0;n<6;n++){
            double t=unit((age-n*.45)/12),angle=n*2.4;
            leaf(polar(angle,.8+t*1.8,.16+1.8*t*(1-t)),angle+t*4,.13,fade);
        }
    }
    private void airJump(double q){
        double t=forming?q:ease(age/8),fade=forming?.85:unit((12-age)/5);
        for(int side:new int[]{-1,1}){
            // Two successive air steps fold beneath the heel and snap away like inverted wings.
            vane(14,.18*scale,fade,u->new Vec3(side*(.18+u*(forming?.92:1.6)*t),
                    -.08+.23*Math.sin(u*Math.PI)-(forming?.15:1.15*t)*u*u,
                    -.12-.76*u+.25*Math.sin(u*Math.PI)));
            vane(9,.085*scale,fade,u->new Vec3(side*(.21+u*.83*t),-.15-u*(forming?.13:.7*t),-.18-u*.72));
        }
    }
    private void risingUppercut(double q){
        double lift=forming?.22+.7*q:.7+2.9*ease((age-3)/7),r=scale*(forming?.8+.5*q:1.15);
        double spin=age*(forming?.13:.29),fade=forming?.88:unit((21-age)/8);
        for(int n=0;n<3;n++)sweep(new Vec3(0,-.48,0),n*TAU/3+spin,4.65,r*(forming?1.12:.5),r,lift,.17*scale,fade);
    }
    private void forwardThrow(double q){
        double attack=forming?.18+.58*q:.6+1.5*ease((age-4)/6);
        double fade=forming?.82:unit((21-age)/8);
        for(int n=-2;n<=2;n++){
            int lane=n;double offset=lane*.26;
            vane(14,(.17-Math.abs(lane)*.018)*scale,fade,u->new Vec3(
                    offset+lane*(.18+.32*u)*u*scale,
                    -.55+.21*Math.sin(u*Math.PI)+attack*.79*u*u,
                    -.63+attack*(1.28-Math.abs(lane)*.13)*u));
        }
    }
    private void dashGather(double q){
        for(int side:new int[]{-1,1}){
            vane(13,.13+.035*q,.9,u->new Vec3(side*(.38+Math.sin(Math.PI*u)*.35),.2+.5*u,
                    -.9+.8*q+1.7*u));
        }
    }
    private void dashPath(Vec3 end){
        double q=unit(phaseTime/10),fade=1-q;
        Vec3 right=new Vec3(1,0,0);
        for(int n=-1;n<=1;n++){
            int lane=n;double from=q*.68,to=Math.min(1,.49+q*1.5);
            vane(15,(lane==0?.16:.09)*scale,fade,u->{
                double t=from+(to-from)*u;
                return end.scale(t).add(right.scale(lane*(.27+.14*Math.sin(t*Math.PI))))
                        .add(0,lane*.17+.17*Math.sin(t*TAU+lane),0);
            });
        }
        rotor(end.add(0,-.54,0),.55+q*.7,q*1.4,.085,fade);
    }
    private void liftCradle(double q){
        double half=target==null?.85:target.getBbHeight()/2;
        Vec3 base=new Vec3(0,-half+.10,0);
        double beat=forming?q:ease(age/6),fade=forming?.85:unit((15-age)/5);
        for(int n=0;n<4;n++){
            double angle=n*Math.PI*.5+age*.06;
            sweep(base,angle,-1.45,.20,.62+.36*beat,.36+.25*beat,.145*scale,fade);
        }
        rotor(base.add(0,-.11,0),.74+.24*beat,-age*.10,.07,fade*.9);
    }
    private void downstroke(double q){
        double height=target==null?1.8:Math.max(.75,target.getBbHeight());
        double t=forming?q:frac(age/9),radius=.65+.34*(1-t);
        for(int n=0;n<4;n++){
            double phase=n*Math.PI*.5+age*.07;
            sweep(new Vec3(0,height*.85-.46*t,0),phase,2.15,radius,.34,
                    -(forming?.35+.82*q:height*.85),.17,1);
        }
    }
    private void contact(Ability a){
        if(a!=Ability.UPDRAFT&&a!=Ability.LAUNCH&&a!=Ability.DOWNDRAFT)return;
        double t=unit(phaseTime/10),fade=1-t;
        if(a==Ability.DOWNDRAFT){
            for(int n=0;n<5;n++)sweep(new Vec3(0,.09,0),n*TAU/5,-.62,.38+t*.9,.60+t*1.65,.13*fade,.12,fade);
        }else if(a==Ability.UPDRAFT){
            for(int n=0;n<3;n++)sweep(new Vec3(0,.05,0),n*TAU/3+t*2.9,2.1,.60,.28,.42+t*1.55,.10,fade);
        }else{
            for(int n=-1;n<=1;n++){
                int lane=n;
                vane(9,.13,fade,u->new Vec3(lane*(.17+.38*u),.17+.69*u+t*.31,u*(.55+t*1.45)));
            }
        }
    }

    private void wings(double q){
        Vec3 base=casterFeet();
        double flap=Math.sin(age*.16),spread=forming?.25+.75*q:1;
        double pitch=forming?.36*(1-q):.08*flap;
        pose.pushPose();
        pose.translate(base.x,base.y,base.z);
        FreeWindStoneShapes.flight(pose,buffers,age,(float)(forming?q:1));
        pose.popPose();
        for(int side:new int[]{-1,1}){
            // Scapular wind vane and four tapered primaries bend from the same leading spar.
            for(int feather=0;feather<5;feather++){
                int k=feather;
                double root=.30+.35*k*spread;
                double end=(1.04+.43*k)*spread;
                vane(14,.13+.06*spread,1,u->base.add(side*(root+end*.45*u+Math.sin(Math.PI*u)*.17),
                        1.22+k*.14+(pitch+flap*.10)*(k*.2+u)+.22*Math.sin(u*Math.PI)-.37*u*u,
                        -.17-k*.12-u*(.64+.19*k)*spread));
            }
            vane(18,.12,.95,u->base.add(side*(.24+2.42*u*spread),1.29+.52*Math.sin(u*2.05)+flap*.12*u,
                    -.16-.74*u*u));
            if(!forming)for(int n=0;n<2;n++){
                int k=n;
                vane(12,.065,.76,u->base.add(side*(1.45+k*.58+u*.19),1.18+k*.16+.12*Math.sin(3*u-age*.12),
                        -.98-k*.36-u*1.65));
            }
        }
    }
    private void currentField(boolean following,double q){
        double r=(following?6:5)*rangeScale,f=forming?.35+.65*q:1;
        double clock=age*(following?.042:.055);
        int lanes=forming?3:5;
        for(int n=0;n<lanes;n++){
            int lane=n;
            double x=((n+.5)/lanes*2-1)*r*.82,inset=Math.sqrt(Math.max(.1,r*r-x*x))*.89;
            double t=frac(clock+n*.351), length=forming?.29+.28*q:.46;
            double alphaLane=forming?.50+.45*q: .6+.4*Math.sin(Math.PI*t);
            int sign=following?1:-1;
            vane(15,(following?.12:.16)*scale,alphaLane,u->{
                double travel=(1-length)*t+u*length, phase=travel*Math.PI*2+lane;
                double y=following?.15+.34*Math.pow(u,2):.22+.8*Math.sin(Math.PI*u);
                return new Vec3(f*x+.22*Math.sin(phase),y,f*sign*inset*(2*travel-1));
            });
            if(!forming){
                double z=sign*f*inset*(2*t-1);
                leaf(new Vec3(x+.15*Math.cos(t*TAU+lane),.28+.28*Math.sin(Math.PI*t),z),lane+t*TAU,.18,Math.sin(Math.PI*t));
            }
        }
        // Directional endcaps show the playable radius even when the lanes cross empty ground.
        double rotation=following?Math.PI/2:-Math.PI/2;
        for(int side:new int[]{-1,1})
            sweep(new Vec3(0,.08,0),rotation+side*.82,side*.75,r*f*.87,r*f,.05,.10,forming?.55*q:.65);
    }
    private void ankleTrace(boolean following){
        double half=target.getBbHeight()*.5,width=Math.max(.25,target.getBbWidth()*.49);
        for(int side:new int[]{-1,1}){
            double dir=following?-1:1;
            vane(10,.09,.89,u->new Vec3(side*(width+.14*Math.sin(u*Math.PI)),
                    -half+.13+.24*(following?1-u:u),dir*u*(following?.83:.47)));
        }
    }
}
