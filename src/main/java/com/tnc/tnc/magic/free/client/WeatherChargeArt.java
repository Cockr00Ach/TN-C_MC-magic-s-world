package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalIntent.Target;
import com.tnc.tnc.magic.free.ElementalNetwork;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.magic.free.client.ElementalArt.*;

final class WeatherChargeArt {
    private static final float[] AIR={.36f,.81f,.72f}, EDGE={.81f,.97f,.90f};
    private static final float[] ION={.57f,.37f,.97f}, SPARK={.80f,.88f,1f};
    private final PoseStack pose;
    private final MultiBufferSource buffer;
    private final double q,time,alpha;
    private WeatherChargeArt(PoseStack pose,MultiBufferSource buffer,double progress,double time){
        this.pose=pose;this.buffer=buffer;this.time=time;
        q=progress*progress*(3-2*progress);
        alpha=Math.min(1,progress*5);
    }
    static void draw(PoseStack pose,MultiBufferSource buffer,ElementalNetwork.Visual p,Intent i,double q,double time){
        if(q<=0)return;
        var art=new WeatherChargeArt(pose,buffer,q,time);
        var a=i.ability();
        pose.pushPose();
        var v=p.velocity();
        if(a.target==Target.PROJECTILE || a==Ability.THUNDER_PIERCE)orient(pose,v);
        else pose.mulPose(Axis.YP.rotation((float)Math.atan2(v.x,v.z)));
        float scale=(float)i.scale();
        pose.scale(scale,scale,scale);
        if(a.element()==Element.WIND)art.wind(a);else art.thunder(a);
        if(i.has(com.tnc.tnc.magic.free.ElementalIntent.EMPOWER))
            horizontal(pose,.85+.45*art.q,time,.45*art.alpha,new float[]{1f,.71f,.21f});
        pose.popPose();
    }
    private void mesh(String name,double x,double y,double z,double size,double yaw){
        pose.pushPose();pose.translate(x,y,z);pose.mulPose(Axis.YP.rotation((float)yaw));
        pose.scale((float)size,(float)size,(float)size);
        ElementalMeshes.draw(pose,buffer,name,Math.min(1,q*1.4),time);
        pose.popPose();
    }
    private static Vec3 point(double angle,double r,double y){
        return new Vec3(r*Math.cos(angle),y,r*Math.sin(angle));
    }
    private void stroke(Vec3 a,Vec3 b,boolean electric){
        if(electric)arc(pose,a,b,ION,time,true,alpha);
        else line(pose,a,b,.035,AIR,alpha);
    }
    private void coil(double base,double top,double height,double twist,double angle){
        Vec3 previous=point(angle,base,.04);
        for(int n=1;n<=15;n++){
            double t=n/15.0;
            Vec3 next=point(angle+twist*t,base+(top-base)*t,.04+height*t);
            line(pose,previous,next,.018+.017*(1-t),n<12?AIR:EDGE,alpha);
            previous=next;
        }
    }
    private void chevron(double x,double y,double z,double width,double length){
        Vec3 tip=new Vec3(x,y,z+length);
        stroke(new Vec3(x-width,y,z),tip,false);
        stroke(new Vec3(x+width,y,z),tip,false);
    }
    private void wind(Ability a){
        double spin=time*.055, open=.22+.78*q;
        switch(a){
            case WIND_BALL -> {
                mesh("wind/wind-core",0,0,0,.75*open,spin);
                for(int n=0;n<3;n++)coil(1.1-.6*q,.26,.35,2.4,spin+n*2.094);
            }
            case WIND_BLADE -> {
                mesh("wind/wind-blade",0,0,0,open,0);
                for(int side:new int[]{-1,1})stroke(new Vec3(side*1.4,0,-.4),new Vec3(side*.34*open,0,.5*q),false);
            }
            case WIND_PRESSURE -> {
                pose.scale(1.35f,.86f,(float)(.15+.85*q));
                mesh("wind/pressure-head",0,0,0,1,0);
            }
            case RETURN_WIND -> {
                mesh("wind/return-arc",0,0,0,open,-.8+q);
                coil(.72,.74,.10,Math.PI*(1+q),spin);
            }
            case TAKEOFF -> {
                for(int n=0;n<4;n++)coil(.28,.55+.9*q,-.48*q,1.2,n*Math.PI/2);
                horizontal(pose,.7+.8*q,time,alpha*.6,AIR);
            }
            case UPDRAFT -> {
                for(int n=0;n<2;n++)coil(.76,.52,2.2*q,4.4,spin+n*Math.PI);
            }
            case GATHER -> {
                for(int n=0;n<7;n++)coil(2.7,.3+.45*(1-q),.15,1.2+.4*q,spin*.3+n*.898);
            }
            case WIND_STEP -> {
                for(int n=0;n<3;n++)chevron(0,.09,n*.64,.33+.13*q,.32*q);
            }
            case LAUNCH -> {
                for(int n=-2;n<=2;n++)stroke(new Vec3(n*.10,-.28,0),new Vec3(n*.47*q,.25+.25*q,1.7*q),false);
            }
            case GLIDE -> {
                for(int side:new int[]{-1,1}){
                    pose.pushPose();pose.scale(side,1,1);pose.mulPose(Axis.ZP.rotationDegrees((float)(24-20*q)));
                    mesh("wind/glide-wing",.28,.20,0,.8*open,0);pose.popPose();
                }
            }
            case AIR_JUMP -> {
                for(int n=0;n<4;n++){
                    Vec3 tail=point(n*Math.PI/2,.38,.13);
                    stroke(tail,tail.scale(1.7).add(0,-.76*q,0),false);
                }
                horizontal(pose,.42+.23*q,time,alpha,EDGE);
            }
            case TAILWIND,HEADWIND -> {
                boolean back=a==Ability.HEADWIND;
                for(int n=0;n<4;n++){
                    double z=((time*.03+n*.48)%1.9)-.95;
                    chevron((n%2-.5)*.93,.12+.10*(n%2),back?-z:z,.23,(back?-.57:.62)*open);
                }
            }
            case WIND_WALL -> {
                mesh("wind/deflection-curtain",0,0,0,.83*open,0);
                for(int side:new int[]{-1,1})stroke(new Vec3(side*1.18,.03,0),new Vec3(side*1.18,1.8*q,0),false);
            }
            case TORNADO -> {
                mesh("wind/tornado-ribbon",0,.03,0,open,spin);
                for(int n=0;n<3;n++){Vec3 v=point(spin+n*2.09,.7+.35*q,.15+.24*q);mesh("wind/lifted-debris",v.x,v.y,v.z,.4,spin+n);}
            }
            case VACUUM -> {
                for(int n=0;n<4;n++)coil(1.7-.8*q,.22,.31,-2.1,-spin+n*Math.PI/2);
                mesh("wind/air-burst-shell",0,.18,0,.65-.35*q,-spin);
            }
            case WIND_CORRIDOR -> {
                for(int side:new int[]{-1,1})stroke(new Vec3(side*.57,.05,-.35),new Vec3(side*.57,.08,2.7*q),false);
                chevron(0,.09,1.8*q,.40,.55*q);
            }
            case WIND_LIFT -> {
                for(int n=0;n<3;n++)coil(.26,.88,.48*q,.9,spin*.4+n*2.094);
            }
            case DOWNDRAFT -> {
                for(int n=0;n<4;n++)coil(.91,.4,-1.45*q,-1.6,n*Math.PI/2-spin*.4);
            }
            case AIR_BURST -> {
                mesh("wind/air-burst-shell",0,.25,0,open,0);
                for(int n=0;n<6;n++)stroke(point(n*Math.PI/3,.42,.24),point(n*Math.PI/3,.55+.65*q,.33),false);
            }
            default -> throw new IllegalArgumentException(a.name());
        }
    }
    private void node(Vec3 at,double size){mesh("lightning/charge-node",at.x,at.y,at.z,size,0);}
    private void prong(double angle,double radius,double y){
        Vec3 v=point(angle,radius,y);
        mesh("lightning/conductive-fork",v.x,v.y,v.z,.45+.25*q,-angle);
    }
    private void thunder(Ability a){
        double spin=time*.085,open=.25+.75*q;
        switch(a){
            case THUNDER_BALL -> {
                mesh("lightning/electric-core",0,0,0,open,spin);
                for(int n=0;n<3;n++)stroke(point(spin+n*2.094,.38+.3*q,.12),new Vec3(0,0,-.36),true);
            }
            case THUNDER_BLADE -> {
                mesh("lightning/electric-blade",0,0,0,open,0);
                stroke(new Vec3(-.77*open,0,-.11),new Vec3(.71*open,0,.21),true);
            }
            case THUNDER_SPEED,THUNDER_DASH -> {
                boolean dash=a==Ability.THUNDER_DASH;
                for(int side:new int[]{-1,1}){
                    Vec3 base=new Vec3(side*.4,.22,0);
                    Vec3 tip=base.add(dash?side*.3:0,dash?.06:-.14,dash?2.6*q:-.88*q);
                    stroke(base,tip,true);if(dash)stroke(tip,tip.add(-side*.35,0,.35),true);
                }
            }
            case PARALYZE -> {
                for(int side:new int[]{-1,1}){prong(side*Math.PI/2,.66-.29*q,.08);stroke(point(side*Math.PI/2,.52,.06),new Vec3(0,-.52*q,0),true);}
            }
            case THUNDER_STRIKE,NINE_THUNDERS,THUNDER_STORM -> {
                boolean single=a==Ability.THUNDER_STRIKE;
                int count=single?1:a==Ability.NINE_THUNDERS?3:4;
                for(int n=0;n<count;n++){
                    Vec3 cloud=point(n*6.283/count,single?0:a==Ability.NINE_THUNDERS?1.3:2.1,2.8+n*.14);
                    mesh("lightning/storm-canopy",cloud.x,cloud.y,cloud.z,single?.72:.59,n*2.4);
                    Vec3 tip=cloud.add(.18*Math.sin(n),-.28-(single?1.65:.65)*q,0);
                    stroke(cloud,tip,true);
                }
                if(single)horizontal(pose,.42+.12*q,time,alpha,ION);
            }
            case CHAIN_LIGHTNING -> {
                Vec3 last=new Vec3(-.8,-.1,-.15);node(last,.25);
                for(int n=1;n<=3;n++){Vec3 next=new Vec3(-.8+n*.56,(n%2)*.32,(n%2)*.28);node(next,.25);if(q>n*.17)stroke(last,next,true);last=next;}
            }
            case CONDUCTIVE,OVERLOAD -> {
                boolean collapse=a==Ability.OVERLOAD;
                for(int n=0;n<3;n++){double angle=n*2.094, radius=collapse?1.28-.88*q:.48;prong(angle,radius,0);if(collapse)stroke(point(angle,radius,0),Vec3.ZERO,true);}
            }
            case THUNDER_RETURN -> {
                mesh("lightning/return-anchor",0,0,0,open,0);
                stroke(new Vec3(-1.3,.1,1.5),new Vec3(0,.05,0),true);
            }
            case THUNDERCLAP,ELECTRIC_PULSE -> {
                boolean low=a==Ability.ELECTRIC_PULSE;
                for(int n=0;n<(low?8:4);n++){double angle=n*6.283/(low?8:4);Vec3 from=point(angle,low?.5:1.25,low?.05:.65);
                    stroke(from,point(angle+.15,low?.5+.85*q:.32,low?.05:.15),true);}
            }
            case STORE_CHARGE -> {
                for(int n=0;n<3;n++){Vec3 tip=point(spin+n*2.094,.74-.29*q,.52);node(tip,.5*open);if(n==1)stroke(tip,new Vec3(0,.24,0),true);}
            }
            case ELECTRIC_BIND -> {
                for(int n=0;n<7;n++){Vec3 x=point(n*.9,.57,.05+n*.09);stroke(x,point((n+1)*.9,.57,.14+n*.09),true);}
            }
            case ELECTRIC_NET -> {
                for(int n=0;n<4;n++){Vec3 at=point(Math.PI*.25+n*Math.PI/2,1.7*open,.06);
                    mesh("lightning/grid-node",at.x,at.y,at.z,.52,0);
                    stroke(at,point(Math.PI*.25+(n+1)*Math.PI/2,1.7*open,.06),true);}
            }
            case THUNDER_ARMOR -> {
                for(int side:new int[]{-1,1})mesh("lightning/armor-electrode",side*(.67-.25*q),.72,0,.63*open,side*.5);
            }
            case MAGNETIC_PULL -> {
                for(int n=0;n<6;n++){double angle=n*1.047;Vec3 t=point(angle,1.65-q,.14+.08*Math.cos(angle));
                    node(t,.32);stroke(t,t.scale(.60),true);}
            }
            case THUNDER_PIERCE -> {
                for(int n=0;n<3;n++){Vec3 v=new Vec3((n-1)*.3,.07*(n%2),-.65);stroke(v,new Vec3(0,0,1.6*q),true);}
            }
            default -> throw new IllegalArgumentException(a.name());
        }
    }
}
