package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.client.TNProjectileModels;
import com.tnc.tnc.client.lightning.LightningBoltGeometry;
import com.tnc.tnc.client.lightning.LightningRenderTypes;
import com.tnc.tnc.client.lightning.LightningTheme;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalNetwork.Visual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static com.tnc.tnc.magic.free.ElementalIntent.FAST;
import static com.tnc.tnc.magic.free.ElementalNetwork.*;

/** Each discharge is drawn in packet-local coordinates; ARC.velocity is the measured end minus start. */
final class ThunderAttackArt {
    private static final int GOLD=LightningTheme.GOLD, BLUE=LightningTheme.BLUE, VIOLET=LightningTheme.VIOLET;
    private static final float[] CHANNEL_RIM={.105f,.09f,.35f};
    private static final double TAU=Math.PI*2;
    private static final ResourceLocation STONE_ORB=ResourceLocation.fromNamespaceAndPath("tnc",TNProjectileModels.LIGHTNINGBALL_2);
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final Visual packet;
    private final Intent intent;
    private final double age,time,elapsed,scale;
    private final long seed;

    private ThunderAttackArt(PoseStack pose, MultiBufferSource buffers, Visual p, Intent intent, double age,double time,double since){
        this.pose=pose;this.buffers=buffers;this.packet=p;this.intent=intent;
        this.age=age;this.time=time;elapsed=Math.max(0,since);scale=intent.scale();seed=p.id()*7919L;
    }

    static boolean draw(PoseStack pose,MultiBufferSource buffers,Visual p,Intent i,double age,double now,double since){
        switch(i.ability()){
            case THUNDER_BALL,THUNDER_BLADE,THUNDER_STRIKE,NINE_THUNDERS,CHAIN_LIGHTNING,THUNDER_DASH,
                    THUNDERCLAP,OVERLOAD,THUNDER_STORM,ELECTRIC_PULSE,THUNDER_PIERCE -> {}
            default -> {return false;}
        }
        var art=new ThunderAttackArt(pose,buffers,p,i,age,now,since);
        pose.pushPose();
        switch(p.phase()){
            case ARC -> art.discharge();
            case IMPACT -> art.impact();
            case ACTIVE,FORM -> art.cast(p.phase()==FORM);
            default -> {}
        }
        pose.popPose();
        return true;
    }

    private void cast(boolean forming){
        double charge=forming?clamp(age/Math.max(1,packet.duration())):1;
        double size=(.19+.81*charge)*scale;
        switch(intent.ability()){
            case THUNDER_BALL -> orb(size,forming);
            case THUNDER_BLADE -> blade(size,forming);
            case THUNDER_STRIKE -> {
                if(forming || age<12)leader(size,forming?.25+.35*charge:.60+.4*clamp(age/12));
            }
            case NINE_THUNDERS -> {
                double beat=intent.has(FAST)?10:18;
                int next=forming?0:(int)Math.min(9,1+Math.max(0,age-1)/beat);
                for(int j=next;j<9;j++){
                    double t=j*TAU/9;
                    Vec3 tip=polar(t,1.6*size,.48*size);
                    path(.09*size,.93,GOLD,polar(t-.11,1.34*size,.23*size),tip,tip.add(0,.47*size,0));
                }
                if(forming || next<9)leader(size*.78,forming?.32:clamp(((age-1+beat)%beat)/beat));
            }
            case CHAIN_LIGHTNING -> {
                if(forming){
                    for(int j=0;j<3;j++){
                        double t=j*TAU/3+time*.07;
                        bolt(polar(t,1.55*size,.36),polar(t+.36,.54*size,.16),.078,.76,j);
                    }
                }
            }
            case OVERLOAD -> {
                if(forming){
                    for(int j=0;j<4;j++){
                        double t=j*TAU/4+time*.075, r=(1.65-.86*charge)*scale;
                        Vec3 a=polar(t,r,1.42*scale), b=polar(t+.32,r,.06);
                        path(.12*size,.91,VIOLET,a,b,polar(t+.71,r*.5,-.39*scale));
                        bolt(a,polar(t+.94,.34*scale,.76),.066,.85,52+j);
                    }
                }
            }
            case THUNDER_DASH -> {
                if(forming){
                    ElementalArt.orient(pose,packet.velocity());
                    for(int side:new int[]{-1,1})bolt(new Vec3(side*.48,.2,-1.34*charge),new Vec3(side*.19,.52,.22),.11,.85,96+side);
                }
            }
            case THUNDERCLAP -> {
                if(forming || age<6){
                    for(int j=0;j<5;j++){
                        double t=j*TAU/5+time*.08;
                        bolt(polar(t,(1.77-.7*charge)*scale,.25),new Vec3(0,1.05,0),.088,.79,38+j);
                    }
                }
            }
            case THUNDER_STORM -> storm(size,charge,forming);
            case ELECTRIC_PULSE -> {
                double radius=(forming?.4+.48*charge:Math.max(.18,age*.3))*scale;
                double fade=forming?.62:clamp((packet.duration()-age)/6);
                if(fade>.015)wave(radius,fade,forming?3:7,BLUE);
            }
            case THUNDER_PIERCE -> {
                if(forming || age<=5){
                    ElementalArt.orient(pose,packet.velocity());
                    spear(size,charge);
                }
            }
            default -> {}
        }
    }

    private void orb(double size,boolean forming){
        pose.pushPose();
        ElementalArt.orient(pose,packet.velocity());
        pose.scale((float)size,(float)size,(float)size);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float)(time*.16)));
        var mc=Minecraft.getInstance();
        var model=mc.getModelManager().getModel(STONE_ORB);
        if(model!=mc.getModelManager().getMissingModel()){
            pose.scale(.96f,.96f,.96f);pose.translate(-9.5/16.,-11.5/16.,-8.5/16.);
            mc.getItemRenderer().renderModelLists(model,ItemStack.EMPTY,LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,pose,buffers.getBuffer(LightningRenderTypes.SPELL_MODEL));
        }else ElementalMeshes.draw(pose,buffers,"lightning/electric-core",1,time);
        pose.popPose();
        for(int j=0;j<3;j++){
            double t=time*.19+j*TAU/3;
            Vec3 a=new Vec3(.52*Math.cos(t),.52*Math.sin(t),.21);
            Vec3 b=new Vec3(.71*Math.cos(t+1.28),.71*Math.sin(t+1.28),-.23);
            bolt(a,b,.077,.92,5+j);
            bolt(b,new Vec3(.29*Math.cos(t+1.9),.29*Math.sin(t+1.9),forming?-.53:-1.38),.061,.73,9+j);
        }
        pose.popPose();
    }

    private void blade(double s,boolean forming){
        ElementalArt.orient(pose,packet.velocity());
        pose.mulPose(Axis.ZP.rotation((float)(-.48+.17*Math.sin(time*.15))));
        pose.scale((float)s,(float)s,(float)s);
        // A recurved conductive edge, not a bolt standing in for a sword.
        for(int side:new int[]{-1,1}){
            Vec3 heel=new Vec3(0,-.10,-.22);
            Vec3 hook=new Vec3(side*.82,.08,-.13);
            Vec3 tip=new Vec3(side*1.42,.32,-.90);
            path(.125,.98,BLUE,heel,hook,tip);
            path(.069,.84,VIOLET,tip,new Vec3(side*.78,.02,-.51),new Vec3(side*.54,-.07,-.39),heel);
            bolt(hook,new Vec3(side*.39,-.13,-(forming?.57:1.65)),.074,.79,side+32);
        }
    }

    private void leader(double s,double growth){
        Vec3 tip=new Vec3(0,1.08*s,0);
        bolt(tip,tip.add(.33*s,1.5*s*growth,.13),.092,.64,14);
        Vec3 cloud=new Vec3(.62*s,8.1*s,-.42*s);
        bolt(cloud,cloud.add(-.45*s,-(1+3.25*growth)*s,.19*s),.092,.55,17);
    }

    private void storm(double size,double charge,boolean forming){
        // Three drifting banks of different lengths read as one suspended storm front.
        double height=(forming?2.7+2*charge:4.7)*scale;
        for(int j=0;j<3;j++){
            double t=j*2.15+time*.015;
            Vec3 bank=polar(t,(j==0?.31:1.62)*size,height+Math.sin(t)*.27);
            ElementalArt.piece(pose,buffers,"lightning/storm-canopy",bank.x,bank.y,bank.z,t,
                    size*(j==0?1.17:.69),time);
            if(j<2){
                bolt(bank.add(-.93*size,-.25,0),bank.add(.92*size,-.43,.27),.084,.66,12+j);
            }
        }
    }

    private void spear(double s,double charge){
        pose.scale((float)s,(float)s,(float)s);
        ThunderAssembly.lance(pose,buffers,packet.phase()==FORM?15*charge:15+Math.min(5,age),time);
        for(int j=0;j<3;j++){
            double t=j*TAU/3+time*.035;
            Vec3 heel=new Vec3(Math.cos(t)*.19,Math.sin(t)*.19,-1.92);
            Vec3 ridge=new Vec3(Math.cos(t)*.47,Math.sin(t)*.47,.51);
            path(.122,.97,BLUE,heel,ridge,new Vec3(0,0,1.72));
            bolt(heel,ridge,.075,.48+.39*charge,j+61);
        }
    }

    private void discharge(){
        Vec3 end=packet.velocity();
        if(end.lengthSqr()<.001)return;
        double q=clamp(elapsed/11);
        if(q>=1)return;
        double energy=1-q*q;
        switch(intent.ability()){
            case THUNDER_STRIKE,NINE_THUNDERS,THUNDER_STORM,THUNDERCLAP -> {
                boolean nine=intent.ability()==Ability.NINE_THUNDERS;
                boolean clap=intent.ability()==Ability.THUNDERCLAP;
                Vec3 crown=clap?end.add(0,3*scale,0):Vec3.ZERO;
                double second=Math.exp(-Math.pow((elapsed-3.2)/1.1,2));
                bolt(crown,end,(clap?.24:nine?.29:.26)*scale,energy*(.65+.35*second),11);
                Vec3 fork=crown.lerp(end,.46).add((nine?-1.8:.94)*scale,.3,.29*scale);
                bolt(fork,end,.121*scale,energy*(.49+.5*second),72);
                Vec3 root=end.add(0,.075,0);
                pose.translate(root.x,root.y,root.z);
                if(clap)wave(scale*(.62+3.38*(1-Math.pow(1-q,3))),energy,6,GOLD);
                else scatter(Vec3.ZERO,scale*(nine?2.2:1.78),q,nine?7:5,GOLD);
            }
            case CHAIN_LIGHTNING,OVERLOAD -> {
                boolean ruptured=intent.ability()==Ability.OVERLOAD;
                bolt(Vec3.ZERO,end,(ruptured?.16:.21)*scale,energy,10);
                Vec3 bead=end.scale(clamp(elapsed/2.5));
                flare(bead,.34*scale,energy,ruptured?VIOLET:BLUE);
                scatter(end,.84*scale,q,3,ruptured?VIOLET:BLUE);
            }
            case THUNDER_DASH -> {
                Vec3 across=crossAxis(end).scale(.46*scale);
                Vec3 middle=end.scale(.52);
                bolt(Vec3.ZERO,middle.add(across),.16*scale,energy,22);
                bolt(middle.add(across),end,.13*scale,energy,23);
                bolt(across.scale(-.3),end.add(across.scale(-.45)),.07*scale,energy*.65,24);
                scatter(end,.96*scale,q,4,BLUE);
            }
            case THUNDER_PIERCE -> {
                if(elapsed<5 && end.length()>4){
                    pose.pushPose();
                    Vec3 front=end.scale(Math.min(.96,.10+elapsed*.20));
                    pose.translate(front.x,front.y,front.z);
                    ElementalArt.orient(pose,end);
                    pose.scale((float)scale,(float)scale,(float)scale);
                    ThunderAssembly.lance(pose,buffers,18+elapsed,time);
                    pose.popPose();
                }
                Vec3 rail=crossAxis(end).scale(.27*scale);
                bolt(Vec3.ZERO,end,.26*scale,energy,41);
                Vec3 shoulder=end.scale(.81).add(rail);
                path(.16*scale,energy,BLUE,rail.scale(.33),shoulder,end);
                path(.13*scale,energy,VIOLET,rail.scale(-.33),end.scale(.84).subtract(rail),end);
                flare(end,.62*scale,energy,BLUE);
            }
            default -> {}
        }
    }

    private void impact(){
        double q=clamp(elapsed/12);
        if(q>=1)return;
        switch(intent.ability()){
            case OVERLOAD -> {
                for(int j=0;j<6;j++){
                    double t=j*TAU/6+.36;
                    Vec3 s=polar(t,(.78+1.48*q)*scale,(.5-q)*scale);
                    bolt(s,s.add(Math.cos(t)*.5,.62-q,Math.sin(t)*.5),.108*scale,1-q,j+79);
                }
                flare(Vec3.ZERO,1.15*scale,1-q,VIOLET);
            }
            case THUNDER_BALL -> {
                scatter(Vec3.ZERO,2.05*scale,q,6,GOLD);
                flare(Vec3.ZERO,(.85+.58*q)*scale,1-q,GOLD);
            }
            case THUNDER_BLADE -> {
                ElementalArt.orient(pose,packet.velocity());
                pose.mulPose(Axis.ZP.rotationDegrees(-24));
                for(int side:new int[]{-1,1}){
                    double d=side*scale;
                    path(.13*scale,1-q,BLUE,new Vec3(d*.12,0,0),new Vec3(d*(.66+q),.18,0),new Vec3(d*(1.17+q),.42,-.35));
                }
            }
            case THUNDER_PIERCE,ELECTRIC_PULSE -> {
                scatter(Vec3.ZERO,1.14*scale,q,4,BLUE);
                flare(Vec3.ZERO,.47*scale,1-q,BLUE);
            }
            default -> {}
        }
    }

    private void wave(double radius,double alpha,int arcs,int theme){
        for(int j=0;j<arcs;j++){
            double start=TAU*j/arcs+seed%13*.047;
            Vec3[] teeth=new Vec3[7];
            for(int k=0;k<teeth.length;k++){
                double t=k/(double)(teeth.length-1),angle=start+t*TAU/arcs*.82;
                double r=radius*(1+.065*Math.sin(k*2.72+j));
                teeth[k]=polar(angle,r,(.09+.22*Math.sin(Math.PI*t))*scale);
            }
            path(.10*scale,alpha,theme,teeth);
        }
    }

    private void scatter(Vec3 center,double radius,double q,int rays,int theme){
        for(int k=0;k<rays;k++){
            double t=k*TAU/rays+seed%97*.061;
            double length=radius*(.51+.49*Math.abs(Math.sin(k*2.14+1)))*(.36+.64*q);
            Vec3 tip=center.add(polar(t,length,.09+Math.sin(Math.PI*q)*(.16+k%3*.22)));
            bolt(center.lerp(tip,.1+.52*q),tip,.105*scale,1-q,33+k);
        }
        if(q<.62)flare(center,radius*.42,1-q/.62,theme);
    }

    private void path(double width,double alpha,int theme,Vec3... points){
        double[][] verts=new double[points.length][3];
        for(int n=0;n<points.length;n++){
            Vec3 p=points[n];verts[n][0]=p.x;verts[n][1]=p.y;verts[n][2]=p.z;
        }
        Vector3f eye=localEye();
        LightningBoltGeometry.polyline(buffers.getBuffer(LightningRenderTypes.DARK),pose.last().pose(),verts,
                (float)width*2.6f,(float)clamp(alpha),CHANNEL_RIM,CHANNEL_RIM,LightningTheme.mid(theme),eye.x,eye.y,eye.z);
        LightningBoltGeometry.polyline(buffers.getBuffer(LightningRenderTypes.BOLT),pose.last().pose(),verts,
                (float)width,(float)clamp(alpha),LightningTheme.WHITE,LightningTheme.mid(theme),LightningTheme.glow(theme),eye.x,eye.y,eye.z);
    }

    private void flare(Vec3 at,double radius,double energy,int theme){
        Vector3f eye=localEye();
        LightningBoltGeometry.billboardFlash(buffers.getBuffer(LightningRenderTypes.BOLT),pose.last().pose(),
                at.x,at.y,at.z,(float)radius,theme,(float)(clamp(energy)*.71),eye.x,eye.y,eye.z);
    }

    private Vector3f localEye(){
        return new Matrix4f(pose.last().pose()).invertAffine().transformPosition(new Vector3f());
    }
    private void bolt(Vec3 a,Vec3 b,double width,double alpha,int salt){
        ThunderStroke.bolt(pose,buffers,a,b,width,clamp(alpha),seed+salt*283L,time);
    }
    private static Vec3 crossAxis(Vec3 v){
        Vec3 axis=v.normalize();
        return axis.cross(Math.abs(axis.y)>.86?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
    }
    private static Vec3 polar(double angle,double radius,double y){return new Vec3(Math.cos(angle)*radius,y,Math.sin(angle)*radius);}
    private static double clamp(double x){return Math.max(0,Math.min(1,x));}
}
