package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.ElementalIntent.*;
import com.tnc.tnc.magic.free.ElementalNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.magic.free.client.ElementalArt.*;

final class WeatherSpellArt {
    private static final float[] AIR={.57f,.93f,.85f}, ION={.56f,.47f,1}, CORE={.86f,.92f,1};
    private static double curve(Ability a,double t){
        return SpellMotion.sample(a.element()==Element.WIND?"wind":"lightning",a.name(),t);
    }
    static boolean draw(PoseStack pose,MultiBufferSource b,ElementalNetwork.Visual p,Intent i,double age,double now,double since){
        Ability a=i.ability();
        if(a.element()!=Element.WIND && a.element()!=Element.LIGHTNING)return false;
        double q=Math.min(1,since/10), loop=(now%20)/20, progress=Math.min(1,age/Math.max(1,p.duration()));
        var v=p.velocity();
        if(p.phase()==ElementalNetwork.FORM){
            WeatherChargeArt.draw(pose,b,p,i,progress,now);
            return true;
        }
        if(p.phase()==ElementalNetwork.ARC){
            switch(a){
                case THUNDER_STRIKE,NINE_THUNDERS,THUNDER_STORM->{
                    double flash=a==Ability.THUNDER_STRIKE?curve(a,12+since):curve(a,q);
                    arc(pose,Vec3.ZERO,v,ION,now,true,flash);
                    long seed=p.id();
                    for(int n=1;n<=3;n++){
                        double t=n*.21,ang=(seed%47)+n*2.4;
                        Vec3 fork=v.scale(t), tip=fork.add(Math.cos(ang)*(1+t),v.y*.12,Math.sin(ang)*(1+t));
                        arc(pose,fork,tip,CORE,now+n,true,flash*(1-q)*.65);
                    }
                    return true;
                }
                case CHAIN_LIGHTNING,MAGNETIC_PULL,THUNDER_DASH,WIND_STEP,ELECTRIC_BIND,THUNDER_PIERCE->{
                    boolean air=a==Ability.WIND_STEP;
                    double t=a==Ability.CHAIN_LIGHTNING||a==Ability.MAGNETIC_PULL?curve(a,q):q;
                    float[] tint=air?AIR:ION;
                    arc(pose,Vec3.ZERO,v,tint,now,!air && a!=Ability.THUNDER_PIERCE,(1-q)*.57);
                    arc(pose,v.scale(Math.max(0,t-.22)),v.scale(t),CORE,now,false,1-q);
                    return true;
                }
                case WIND_WALL->{
                    pose.pushPose();orient(pose,v);pose.mulPose(Axis.YP.rotationDegrees((float)curve(a,q)));
                    for(int n=-1;n<=1;n++)line(pose,new Vec3(n*.16,0,0),new Vec3(n*.28,.13,.9*q),.034,AIR,1-q);
                    pose.popPose();return true;
                }
                default->{}
            }
        }
        if(p.phase()==ElementalNetwork.IMPACT && (a==Ability.WIND_BLADE || a==Ability.THUNDER_BLADE)){
            double alpha=curve(a,q);
            for(int n=-2;n<=2;n++)line(pose,new Vec3(n*.21,-.10,0),new Vec3(n*(.2+q*.5),q*.22,.35+q*.45),
                    .035,a==Ability.WIND_BLADE?AIR:ION,alpha);
            return true;
        }
        if(p.phase()==ElementalNetwork.STATUS){
            var level=Minecraft.getInstance().level;
            var t=level==null?null:level.getEntity(p.target());
            if(t==null)return false;
            switch(a){
                case THUNDER_SPEED,TAILWIND,HEADWIND->{
                    double stride=t.walkDist%1;
                    pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(-t.getYRot()));
                    for(int n=0;n<2;n++){
                        double x=(n==0?-.24:.24)*t.getBbWidth(), y=-t.getBbHeight()*.46;
                        double tail=a==Ability.THUNDER_SPEED?curve(a,(stride+n*.5)%1):.27;
                        line(pose,new Vec3(x,y+.18,.07),new Vec3(x,y,-tail),.034,a==Ability.THUNDER_SPEED?ION:AIR,.88);
                    }
                    pose.popPose();return true;
                }
                case PARALYZE->{
                    double tension=curve(a,loop);
                    for(int sign:new int[]{-1,1}){
                        double x=sign*t.getBbWidth()*.42;
                        arc(pose,new Vec3(x,t.getBbHeight()*.25,0),new Vec3(x,-t.getBbHeight()*.34,.06),ION,now,true,tension);
                    }
                    return true;
                }
                case STORE_CHARGE->{
                    for(int n=0;n<3;n++){
                        double theta=Math.toRadians(curve(a,(now%50)/50))+n*Math.PI*2/3;
                        piece(pose,b,"lightning/charge-node",Math.cos(theta)*.68,.38,Math.sin(theta)*.68,theta,.42,now);
                    }
                    return true;
                }
                default->{return false;}
            }
        }
        if(p.phase()!=ElementalNetwork.ACTIVE)return false;
        switch(a){
            case WIND_BALL,THUNDER_BALL,RETURN_WIND->{
                pose.pushPose();orient(pose,v);
                double rotation=switch(a){case WIND_BALL->curve(a,progress);case THUNDER_BALL->curve(a,loop);default->curve(a,age);};
                pose.mulPose(Axis.ZP.rotationDegrees((float)rotation));
                float radius=(float)(1.4*i.scale());pose.scale(radius,radius,radius);
                ElementalMeshes.draw(pose,b,model(a),1,now);
                for(int n=0;n<3;n++){
                    double ang=n*2.094;
                    Vec3 side=new Vec3(Math.cos(ang)*.36,Math.sin(ang)*.36,0);
                    if(a==Ability.THUNDER_BALL)arc(pose,side,side.scale(-1).add(0,.08,-.35),CORE,now+n,true,.85);
                    else line(pose,side,side.scale(.6).add(0,0,-.9),.022,AIR,.7);
                }
                pose.popPose();return true;
            }
            case TAKEOFF,AIR_JUMP,WIND_LIFT->{
                double y=a==Ability.AIR_JUMP?curve(a,age):a==Ability.WIND_LIFT?curve(a,age):0;
                double radius=a==Ability.TAKEOFF?curve(a,age):.65;
                pose.pushPose();pose.translate(0,y-(a==Ability.WIND_LIFT?.8:0),0);
                horizontal(pose,radius,now,Math.min(1,(12-age)/6),AIR);
                for(int n=0;n<6;n++){
                    double angle=n*Math.PI/3;
                    Vec3 x=new Vec3(radius*Math.cos(angle),0,radius*Math.sin(angle));
                    line(pose,x.scale(.45).add(0,.24,0),x.add(0,-.08,0),.036,AIR,.75);
                }
                pose.popPose();return true;
            }
            case LAUNCH->{
                pose.pushPose();orient(pose,v);
                for(int n=-3;n<=3;n++){
                    double length=curve(a,age),theta=n*.22;
                    line(pose,Vec3.ZERO,new Vec3(Math.sin(theta)*length,length*.27,Math.cos(theta)*length),.04,AIR,Math.min(1,(18-age)/6));
                }
                pose.popPose();return true;
            }
            case THUNDERCLAP,ELECTRIC_PULSE->{
                double radius=curve(a,age)*i.scale();horizontal(pose,radius,now,.86,ION);
                for(int n=0;n<8;n++){
                    double t=n*Math.PI*.25;
                    Vec3 tip=new Vec3(Math.sin(t)*radius,.12,Math.cos(t)*radius);
                    arc(pose,tip.scale(.89),tip,CORE,now+n,true,.55);
                }
                return true;
            }
            case OVERLOAD->{
                piece(pose,b,"lightning/conductive-fork",0,0,0,now*.13,curve(a,Math.min(1,age/12)),now);
                return true;
            }
            case THUNDER_STRIKE->{
                double charge=Math.min(1,age/12);line(pose,new Vec3(0,.5,0),new Vec3(0,.6+charge*.85,0),.028,CORE,charge);
                return true;
            }
            case MAGNETIC_PULL->{
                for(int n=0;n<12;n++){
                    double theta=n*2.4,r=4*curve(a,((age+n*2)%24)/24);
                    Vec3 dust=new Vec3(Math.sin(theta)*r,.04,Math.cos(theta)*r);
                    line(pose,dust,dust.scale(.86).add(0,.04,0),.027,ION,.7);
                }
                return true;
            }
            case THUNDER_PIERCE,THUNDER_DASH,WIND_STEP,CHAIN_LIGHTNING,ELECTRIC_BIND,THUNDER_ARMOR,
                    THUNDER_SPEED,PARALYZE,CONDUCTIVE,THUNDER_RETURN,STORE_CHARGE->{return true;}
            default->{return false;}
        }
    }
    private WeatherSpellArt(){}
}
