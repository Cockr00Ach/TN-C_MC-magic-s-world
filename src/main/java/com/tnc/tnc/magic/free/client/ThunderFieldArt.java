package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalNetwork.Visual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.magic.free.ElementalNetwork.*;

/** Short live discharges connect electrodes. Persistent geometry describes what carries the current. */
final class ThunderFieldArt {
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final double clock;
    private final long seed;
    private final double strength;

    private ThunderFieldArt(PoseStack pose, MultiBufferSource buffers, double clock, long seed, double strength) {
        this.pose=pose; this.buffers=buffers; this.clock=clock; this.seed=seed; this.strength=strength;
    }

    static boolean draw(PoseStack pose,MultiBufferSource buffers,Visual packet,Intent intent,double age,double now,double since) {
        Ability ability=intent.ability();
        switch(ability){
            case THUNDER_SPEED,PARALYZE,CONDUCTIVE,THUNDER_RETURN,STORE_CHARGE,ELECTRIC_BIND,
                 ELECTRIC_NET,THUNDER_ARMOR,MAGNETIC_PULL -> {}
            default -> { return false; }
        }
        int phase=packet.phase();
        double charge=phase==FORM?Math.min(1,age/Math.max(1,packet.duration())):1;
        double fade=phase==FORM?.35+.65*charge:Math.min(1,Math.max(0,(packet.duration()-age)/5));
        var art=new ThunderFieldArt(pose,buffers,now,packet.id(),fade);
        if(phase==ARC){
            art.contact(ability,packet.velocity(),since);
            return true;
        }
        if(phase==IMPACT){
            art.discharge(packet.velocity(),since);
            return true;
        }
        if(phase!=FORM&&phase!=ACTIVE&&phase!=STATUS)return true;
        // Body effects are taken over by their live status packets one tick after release.
        if(phase==ACTIVE && ability!=Ability.ELECTRIC_NET && ability!=Ability.MAGNETIC_PULL)return true;
        pose.pushPose();
        if(ability==Ability.MAGNETIC_PULL || (ability==Ability.ELECTRIC_NET && phase!=STATUS)){
            double spread=(.15+.85*charge)*intent.scale();
            if(ability==Ability.ELECTRIC_NET)art.lattice(spread);else art.poles(spread);
        }else if(ability==Ability.THUNDER_RETURN){
            art.returnAnchor(charge);
        }else{
            var mc=Minecraft.getInstance();
            Entity target=mc.level==null?null:mc.level.getEntity(packet.target());
            boolean self=ability==Ability.THUNDER_SPEED||ability==Ability.THUNDER_ARMOR||ability==Ability.STORE_CHARGE;
            if(self && target==null && mc.level!=null)target=mc.level.getPlayerByUUID(packet.owner());
            if(phase==FORM && self)pose.translate(0,.80,0);
            if(target!=null){
                float partial=(float)(now-Math.floor(now));
                float yaw=target instanceof LivingEntity l ? net.minecraft.util.Mth.rotLerp(partial,l.yBodyRotO,l.yBodyRot) : target.getYRot();
                pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                float width=(float)Math.max(.65,Math.min(2.5,target.getBbWidth()/.60));
                float height=(float)Math.max(.55,Math.min(2.8,target.getBbHeight()/1.80));
                pose.scale(width,height,width);
            }
            switch(ability){
                case THUNDER_SPEED -> art.greaves(charge,target==null?0:target.getDeltaMovement().horizontalDistance());
                case PARALYZE -> art.paralysis(charge);
                case CONDUCTIVE -> art.brand(charge);
                case STORE_CHARGE -> art.capacitor(charge);
                case ELECTRIC_BIND -> art.shackles(charge);
                case ELECTRIC_NET -> art.ankleSpark();
                case THUNDER_ARMOR -> art.mantle(charge);
                default -> {}
            }
        }
        pose.popPose();
        return true;
    }

    private void contact(Ability a,Vec3 span,double age){
        double duration=a==Ability.ELECTRIC_BIND?4:a==Ability.MAGNETIC_PULL?5:9;
        double t=Math.max(0,age)/duration;
        if(t>=1 || span.lengthSqr()<.01)return;
        double energy=1-t;
        if(a==Ability.MAGNETIC_PULL){
            // A traveling leader runs from the marked victim back to the magnetic sink.
            zap(span.scale(1-t),span.scale(Math.max(0,.57-t)),.078,energy,7);
        }else if(a==Ability.THUNDER_RETURN){
            zap(Vec3.ZERO,span,.12,energy,8);
            zap(span.scale(Math.max(0,t-.25)),span.scale(t),.13,energy,9);
            if(t>.45)discharge(span,t*6);
        }else if(a==Ability.THUNDER_ARMOR){
            zap(Vec3.ZERO,span,.115,energy,10);
            discharge(span,age);
        }else{
            double droop=Math.min(.55,span.length()*.13);
            Vec3 middle=span.scale(.5).add(0,-droop,0);
            zap(Vec3.ZERO,middle,.060,energy,11);
            zap(middle,span,.060,energy,12);
        }
    }

    private void discharge(Vec3 end,double age){
        double q=Math.max(0,age)/8;
        if(q>=1)return;
        for(int i=0;i<4;i++){
            Vec3 tip=end.add(radial(i*1.57+.5,.30+.72*q,.30+.22*(i%2)));
            zap(end,tip,.067,1-q,14+i);
        }
    }

    private void greaves(double q,double motion){
        for(int side:new int[]{-1,1}){
            double beat=.5+.5*Math.sin(clock*.54+side*1.6);
            Vec3 heel=new Vec3(side*.25,-.75,.04);
            Vec3 knee=new Vec3(side*.30,-.26,-.06);
            zap(knee,heel,.054,.68,21+side);
            Vec3 end=heel.add(side*(.16+.12*beat),.16+.15*beat,-(.45+Math.min(1.7,motion*7)+beat*.45)*q);
            zap(heel,end,.078,.75,24+side);
            zap(end,end.add(side*.12,.15,-.24*q),.042,.51,29+side);
        }
    }

    private void paralysis(double q){
        double pulse=.36+.64*Math.pow(.5+.5*Math.sin(clock*1.19),4);
        for(int side:new int[]{-1,1}){
            double squeeze=.25+(1-q)*.56;
            Vec3 upper=new Vec3(side*squeeze,.58,.11), elbow=new Vec3(side*(squeeze+.15),.02,-.1);
            Vec3 hip=new Vec3(side*.20,-.30,.19), foot=new Vec3(side*.19,-.84,-.05);
            zap(upper,elbow,.071,pulse,30+side);zap(elbow,hip,.065,pulse,33+side);
            zap(hip,foot,.056,pulse,36+side);
        }
    }

    private void brand(double q){
        // Three inward-facing tips form an open crown; the floating fork stays visible from either side.
        double y=1.08+.05*Math.sin(clock*.12), r=.39+.36*(1-q);
        model("conductive-fork",new Vec3(0,y+.13,0),clock*.045,.95);
        for(int i=0;i<3;i++){
            double a=i*Math.PI*2/3+clock*.055;
            Vec3 tip=radial(a,r,y), shoulder=radial(a+.24,r*1.15,y+.22);
            zap(shoulder,tip,.052,.70,40+i);zap(tip,radial(a,.10,y+.10),.045,.58,44+i);
        }
    }

    private void returnAnchor(double q){
        model("return-anchor",new Vec3(0,.03,0),clock*.024,.96*q);
        for(int i=0;i<3;i++){
            double a=i*2*Math.PI/3, r=.44+.48*q;
            Vec3 toe=radial(a,r+.32,.06), near=radial(a,r*.72,.075);
            zap(toe,near,.058,.66,50+i);
            zap(near,near.add(radial(a+.9,.18,.14)),.037,.6,54+i);
        }
    }

    private void capacitor(double q){
        double pulse=.5+.5*Math.sin(clock*.24);
        Vec3 tank=new Vec3(0,.03,-.63);
        model("charge-node",tank.add(0,-.29,0),-clock*.06,.70+.21*q);
        for(int i=0;i<3;i++){
            double a=i*Math.PI*2/3+clock*.11;
            Vec3 shoe=tank.add(Math.cos(a)*(.35+.20*q),Math.sin(a)*.39,.03);
            zap(shoe,tank,.068,.47+.48*pulse,59+i);
            zap(shoe,shoe.add(-.13*Math.sin(a),.13*Math.cos(a),-.19),.04,.7,62+i);
        }
    }

    private void shackles(double q){
        for(int side:new int[]{-1,1}){
            Vec3 cuff=new Vec3(side*(.40+(1-q)*.24),.06,.03);
            for(int i=0;i<4;i++){
                double a=i*Math.PI/2+.78, b=a+Math.PI/2;
                zap(cuff.add(Math.cos(a)*.14,Math.sin(a)*.11,.06*Math.sin(a)),
                    cuff.add(Math.cos(b)*.14,Math.sin(b)*.11,.06*Math.sin(b)),.045,.8,70+side*5+i);
            }
            zap(cuff,cuff.add(side*.15,-.29,.06),.061,.74,88+side);
        }
    }

    private void ankleSpark(){
        for(int i=0;i<2;i++){
            double a=clock*.18+i*Math.PI;
            zap(radial(a,.39,-.86),radial(a+.92,.31,-.45),.058,.87,90+i);
        }
    }

    private void mantle(double q){
        for(int side:new int[]{-1,1}){
            double offset=.365+.38*(1-q);
            Vec3 shoulder=new Vec3(side*offset,.58,0);
            pose.pushPose();pose.translate(shoulder.x,shoulder.y,shoulder.z);
            if(side<0)pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.mulPose(Axis.ZP.rotationDegrees((float)((1-q)*26+3*Math.sin(clock*.13))));
            ThunderAssembly.armor(pose,buffers,(clock+(side<0?2:0))%32,clock);
            pose.popPose();
            Vec3 forearm=new Vec3(side*.38,-.06,.18);
            zap(shoulder.add(0,.16,-.02),forearm,.071,.77,95+side);
            zap(shoulder,new Vec3(side*.10,.15,.24),.052,.49,98+side);
        }
    }

    private void lattice(double s){
        double radius=4.8*s;
        int sector=(int)Math.floor(clock/5)%6;
        for(int i=0;i<6;i++){
            double a=i*Math.PI/3;
            Vec3 node=radial(a,radius,.06), next=radial(a+Math.PI/3,radius,.06);
            pose.pushPose();
            pose.translate(node.x,node.y,node.z);
            pose.mulPose(Axis.YP.rotation((float)a));
            pose.scale((float)s,(float)s,(float)s);
            ThunderAssembly.net(pose,buffers,(clock+i*2)%32,clock);
            pose.popPose();
            Vec3 hub=radial(a+.44,radius*.33,.12);
            Vec3 nextHub=radial(a+Math.PI/3+.44,radius*.33,.12);
            double hot=i==sector?1:.49;
            zap(node.add(0,.14,0),next.add(0,.14,0),.049*s,hot,111+i);
            zap(node.add(0,.14,0),hub,.074*s,hot,120+i);
            zap(hub,nextHub,.055*s,hot,130+i);
        }
    }

    private void poles(double s){
        double phase=(clock%18)/18;
        model("charge-node",new Vec3(0,.04,0),clock*.055,.86*s);
        for(int side:new int[]{-1,1}){
            Vec3 pole=new Vec3(side*.83*s,.23*s,0);
            model("conductive-fork",pole,side*Math.PI*.5,.87*s);
            // Closed returning field lines; the bright segment travels inwards on alternate lobes.
            for(int i=0;i<2;i++){
                double a=phase*Math.PI+.16*i;
                Vec3 from=new Vec3(side*(.83+Math.sin(a)*(1.36+.48*i))*s,.16+(1-Math.cos(a))*.43*s,Math.sin(a)*.62*(i==0?1:-1)*s);
                zap(from,pole,.057*s,.84,140+i*2+side);
            }
        }
    }

    private void model(String name,Vec3 at,double yaw,double scale){
        if(scale>.01)ElementalArt.piece(pose,buffers,"lightning/"+name,at.x,at.y,at.z,yaw,scale,clock);
    }

    private void zap(Vec3 from,Vec3 to,double width,double light,int salt){
        if(strength*light>.025)ThunderStroke.bolt(pose,buffers,from,to,width,strength*light,seed+salt*67L,clock);
    }

    private static Vec3 radial(double angle,double radius,double y){
        return new Vec3(Math.cos(angle)*radius,y,Math.sin(angle)*radius);
    }
}
