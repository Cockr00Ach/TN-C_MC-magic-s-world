package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalNetwork.Visual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.magic.free.ElementalNetwork.*;
import static com.tnc.tnc.magic.free.client.DarkInk.*;

final class DarkRitesArt {
    private static final double TAU=Math.PI*2;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final DarkInk ink;
    private final double time;

    private DarkRitesArt(PoseStack p,MultiBufferSource b,double time){
        this.pose=p;this.buffers=b;this.time=time;this.ink=new DarkInk(p,b);
    }
    static boolean draw(PoseStack p,MultiBufferSource b,Visual packet,Intent intent,double age,double now,double since){
        Ability a=intent.ability();
        switch(a){
            case DARK_BALL,DARK_BLADE,SUMMON_WRAITH,SPIRIT_SWARM,COMMAND_SPIRIT,SHADOW_HIDE,SHADOW_SPIKE,
                SHADOW_ASSAULT,SHADOW_SWAP,DARK_RITUAL,SACRIFICE,BLOOD_SACRIFICE,SOUL_DRAIN -> {}
            default -> {return false;}
        }
        var art=new DarkRitesArt(p,b,now);
        p.pushPose();
        if(packet.phase()==ARC)art.arc(a,packet,since);
        else if(packet.phase()==IMPACT)art.contact(a,since);
        else{
            boolean form=packet.phase()==FORM,mark=packet.phase()==STATUS;
            double progress=form?smooth(age/Math.max(1,packet.duration())):1;
            double q=.12+.88*progress;
            var world=Minecraft.getInstance().level;
            Entity target=world==null?null:world.getEntity(packet.target());
            double half=target==null?.92:Math.min(2.3,target.getBbHeight()*.5);
            switch(a){
                case DARK_BALL,DARK_BLADE -> {
                    ElementalArt.orient(p,packet.velocity());
                    art.resize(q*intent.scale());
                    art.projectile(a,form,progress);
                }
                case SUMMON_WRAITH,SPIRIT_SWARM -> {
                    if(form){
                        int number=a==Ability.SPIRIT_SWARM?3:1;
                        for(int i=0;i<number;i++){
                            p.pushPose();
                            double angle=i*TAU/number;
                            if(number>1)p.translate(1.07*Math.cos(angle),.22,1.07*Math.sin(angle));
                            art.threshold(q,angle);
                            p.popPose();
                        }
                    }else{
                        Vec3 facing=target!=null?target.getBoundingBox().getCenter().subtract(packet.at()):packet.velocity();
                        if(facing.horizontalDistanceSqr()<.0001)facing=packet.velocity();
                        p.mulPose(Axis.YP.rotation((float)Math.atan2(facing.x,facing.z)));
                        double clock=ElementalVisuals.wraithStrikeAge(packet,now);
                        art.resize((a==Ability.SPIRIT_SWARM?.73:1)*intent.scale());
                        art.wraith(clock,age+packet.id()%19);
                    }
                }
                case COMMAND_SPIRIT -> {
                    art.command(half,q,form?1:1-smooth(age/8));
                }
                case SHADOW_SPIKE -> {
                    p.translate(0,-half+.045,0);
                    art.spike(form,age,progress,intent.scale());
                }
                case SHADOW_ASSAULT -> {
                    if(form)art.pincers(q,half);
                }
                case SHADOW_HIDE -> {
                    if(form)art.veil(q);
                }
                case SHADOW_SWAP -> {
                    if(form || mark)art.anchor(q,mark);
                }
                case DARK_RITUAL -> art.ritual(progress,intent.scale(),form?progress*34:34+age);
                case SACRIFICE,BLOOD_SACRIFICE -> {
                    if(form)p.translate(0,.84,0);
                    if(form||mark)art.offering(a,q,mark);
                }
                case SOUL_DRAIN -> {
                    if(form){
                        art.pincers(q,half);
                    }else if(packet.phase()==ACTIVE){
                        // The world event is anchored to the caster's eye. Hang the lantern beside the sight line.
                        var caster=world==null?null:world.getPlayerByUUID(packet.owner());
                        Vec3 direction=caster==null?packet.velocity():caster.getLookAngle();
                        ElementalArt.orient(p,direction);
                        p.translate(-.42,-.36,.81);
                        art.lantern(age * (intent.has(com.tnc.tnc.magic.free.ElementalIntent.FAST)?2:1));
                    }
                }
                default -> {}
            }
        }
        p.popPose();
        return true;
    }
    private void projectile(Ability a,boolean form,double q){
        if(a==Ability.DARK_BALL){
            pose.mulPose(Axis.ZP.rotationDegrees((float)(6*Math.sin(time*.09))));
            mesh("shadow-orb",Vec3.ZERO,1.26,0,0,0);
            for(int i=0;i<3;i++){
                pose.pushPose();pose.mulPose(Axis.ZP.rotationDegrees(i*120));
                double gap=form?.54*(1-q):0;
                Vec3 lip=new Vec3(.56+gap,.08,.16);
                ink.bow(lip,lip.add(.32,.63,-.64),new Vec3(.17,.19,form?-.74:-1.53),.090,SILVER,.94);
                mesh("soul-fragment",lip,.8,0,-36,0);pose.popPose();
            }
        }else{
            pose.mulPose(Axis.ZP.rotationDegrees((float)(-33+8*Math.sin(time*.17))));
            mesh("shadow-blade",Vec3.ZERO,1.44,0,0,0);
            for(int side:new int[]{-1,1}){
                Vec3 heel=new Vec3(side*.32,.05,.20),tip=new Vec3(side*1.24,.10,-.45);
                ink.bow(heel,tip.add(-side*.21,.07,.50),tip,.076,SILVER,1);
                if(!form)ink.bow(tip,tip.add(-side*.08,-.06,-.72),new Vec3(side*.58,-.07,-1.48),.085,BLOOD,.82);
            }
        }
    }
    private void threshold(double q,double yaw){
        pose.mulPose(Axis.YP.rotation((float)(yaw+.32)));
        double gape=.49*q;
        for(int side:new int[]{-1,1}){
            Vec3 root=new Vec3(0,-.49,0),lip=new Vec3(side*gape,.10,0),top=new Vec3(0,.96*q,0);
            ink.quad(root,lip,top,new Vec3(0,.17,-.09),IRON,.90*q);
            ink.bow(root,lip.add(side*.34,0,.04),top,.048*q,SILVER,q);
            ink.shard(lip.add(0,.14,.04),.06*q,.21*q,BLOOD,q);
        }
    }
    private void wraith(double clock,double age){
        double idle=Math.sin(age*.17);
        double draw=clock<0?0:smooth(clock/3)*(1-smooth((clock-3)/2));
        double rake=clock<0?0:smooth((clock-2.5)/2)*(1-smooth((clock-5)/5));
        pose.translate(0,.21+.07*idle,.25*rake);
        pose.mulPose(Axis.XP.rotationDegrees((float)(-7-17*draw+36*rake)));
        double sample=clock<0?3+2.5*idle:clock<=4?12+2*clock:Math.min(40,20+2.5*(clock-4));
        LightAssembly.draw("dark/wraith",pose,buffers,sample);
        if(clock>=0 && clock<=8){
            String tip=sample<22?"left_tip":"right_tip";
            Vec3 claw=LightAssembly.socketPosition("dark/wraith",tip,sample);
            if(clock<3){
                ink.shard(claw,.042,.075,BLOOD,.76);
            }else{
                Vec3 previous=LightAssembly.socketPosition("dark/wraith",tip,Math.max(9,sample-5));
                ink.bow(previous,previous.lerp(claw,.5).add(0,.070,.09),claw,.048,EMBER,.86);
            }
        }
    }
    private void command(double h,double q,double strength){
        if(strength<=0)return;
        for(int i=0;i<3;i++){
            double a=i*TAU/3;
            Vec3 peg=polar(a,.36+.22*(1-q),h+.14);
            ink.bow(peg.add(0,.48,0),peg.add(0,.10,0),peg.scale(.62),.045,SILVER,strength);
            ink.shard(peg,.065,.17,BLOOD,strength);
        }
    }
    private void pincers(double q,double half){
        for(int side:new int[]{-1,1}){
            Vec3 low=new Vec3(side*(.50+.27*(1-q)),-half+.04,0);
            ink.bow(low,low.add(side*.20,.40,.25),low.add(-side*.13,.89*q,.09),.064,SILVER,q);
        }
    }
    private void spike(boolean form,double age,double q,double size){
        double rise=form?.14+.12*q:age<16?.24:.24+1.26*smooth((age-16)/3)*(1-smooth((age-21)/6));
        resize(size);
        for(int i=0;i<3;i++){
            double a=i*TAU/3;
            Vec3 foot=polar(a,.46,.025);
            ink.bow(foot.scale(1.8),foot.add(.1,.03,.1),Vec3.ZERO,.05,BLOOD,.9);
            mesh("shadow-spike",foot,rise*(i==0?1.42:1),90-Math.toDegrees(a),-67,0);
        }
    }
    private void veil(double q){
        for(int i=0;i<5;i++){
            double a=i*TAU/5-q*.85;
            Vec3 low=polar(a,.53*q,.04), mid=polar(a+.30,.54,.64*q), top=polar(a+.46,.30,1.49*q);
            ink.quad(low,mid,top,polar(a+.68,.29,.47*q),IRON,.72*q);
            ink.stroke(low,mid,.042,.017,SILVER,q);
        }
    }
    private void anchor(double q,boolean set){
        mesh("shadow-anchor",new Vec3(0,.035,0),q,0,0,0);
        double h=set?.92:.98*q;
        for(int side:new int[]{-1,1}){
            Vec3 foot=new Vec3(side*.38,.05,0);
            ink.bow(foot,foot.add(-side*.08,h*.87,0),new Vec3(0,h,.02),.066,AMETHYST,.90);
        }
        ink.shard(new Vec3(0,h*.51,0),.086,h*.25,SILVER,.89);
    }
    private static final String[] CENSERS={"incense_south","incense_east","incense_north","incense_west"};
    private void ritual(double q,double size,double tick){
        resize(size);
        double spread=.38+.62*q;
        pose.pushPose();
        pose.translate(0,.035,0);resize(spread);
        LightAssembly.draw("dark/altar",pose,buffers,tick);
        for(String socket : CENSERS){
            LightAssembly.atSocket("dark/altar",socket,pose,tick,()->ink.shard(
                    Vec3.ZERO,.092*q,.22*q*(1+.12*Math.sin(time*.14)),BLOOD,q));
        }
        pose.popPose();
        for(int i=0;i<4;i++){
            double a=i*Math.PI/2;
            double bloom=smooth((q-.10-i*.080)/.40);
            ink.rim(5.90*spread,.045,a+.045,Math.PI*.46,12,.039,BLOOD,bloom);
            if(q>.45){
                Vec3 sill=polar(a+.72,3.4*spread,.055);
                Vec3 top=sill.add(0,1.25*smooth((q-.45)/.45),0);
                Vec3 tangent=polar(a+.72+Math.PI/2,.40,0);
                ink.bow(sill.subtract(tangent),top.subtract(tangent),top,.046,AMETHYST,bloom);
                ink.bow(sill.add(tangent),top.add(tangent),top,.046,SILVER,bloom);
            }
        }
    }
    private void offering(Ability a,double q,boolean mark){
        boolean blood=a==Ability.BLOOD_SACRIFICE;
        double r=(mark?.41:.92-.45*q);
        for(int i=0;i<(blood?4:3);i++){
            double angle=i*TAU/(blood?4:3)+time*.026;
            Vec3 heel=polar(angle,r,-.34),head=polar(angle+.42,r*.68,.45*q);
            ink.bow(heel,polar(angle+.32,r*1.14,.26),head,.060,blood?BLOOD:SILVER,.96);
            ink.shard(head,.084,blood?.15:.23,blood?EMBER:AMETHYST,.98);
        }
    }
    private void lantern(double age){
        resize(.77);
        LightAssembly.draw("dark/lantern",pose,buffers,age);
    }
    private void arc(Ability a,Visual v,double since){
        Vec3 end=v.velocity();double t=smooth(since/(a==Ability.SOUL_DRAIN?9.:10.)), alpha=1-t;
        if(alpha<=0||end.lengthSqr()<1e-5)return;
        switch(a){
            case SOUL_DRAIN -> {
                var caster=Minecraft.getInstance().level.getPlayerByUUID(v.owner());
                if(caster==null)return;
                Vec3 axis=caster.getLookAngle().normalize();
                var orientation=new org.joml.Quaternionf().rotationTo(0,0,1,(float)axis.x,(float)axis.y,(float)axis.z);
                Vec3 intake=lampPort("intake",orientation), outlet=lampPort("return",orientation);
                Vec3 bend=intake.lerp(end,.48).add(0,-Math.min(.83,end.length()*.085),0);
                ink.bow(intake,bend,end,.065,SILVER,alpha*.85);
                if(v.power()>0){
                    Vec3 point;
                    if(t<.72){
                        double u=t/.72;
                        point=end.lerp(bend,u).lerp(bend.lerp(intake,u),u);
                    }else{
                        double u=(t-.72)/.28;
                        var lip=outlet.lerp(Vec3.ZERO,.5).add(0,-.09,0);
                        ink.bow(outlet,lip,Vec3.ZERO,.046,EMBER,1-u);
                        point=outlet.lerp(lip,u).lerp(lip.lerp(Vec3.ZERO,u),u);
                    }
                    mesh("soul-fragment",point,1.15,0,-72,0);
                    ink.shard(point,.105,.20,EMBER,alpha);
                }
            }
            case COMMAND_SPIRIT -> {
                Vec3 point=end.scale(t);
                ink.bow(Vec3.ZERO,end.scale(.5).add(0,.66,0),end,.028,AMETHYST,alpha);
                ink.shard(point.add(0,1.32*t*(1-t),0),.08,.17,BLOOD,alpha);
            }
            case SHADOW_HIDE,SHADOW_ASSAULT,SHADOW_SWAP -> {
                int count=Math.max(1,Math.min(8,(int)Math.ceil(end.length()/1.20)));
                for(int i=0;i<=count;i++){
                    double f=i/(double)count;
                    Vec3 at=end.scale(f);
                    double height=(a==Ability.SHADOW_ASSAULT?.59:1)*(.22+.63*Math.sin(Math.PI*f));
                    ink.bow(at.add(0,-.39,0),at.add(.14,height,0),at.add(-.12,height*.81,.14),.12*alpha,SILVER,alpha);
                }
                if(a==Ability.SHADOW_ASSAULT)ink.bow(end.scale(.35),end.scale(.70).add(0,.38,0),end,.070,BLOOD,alpha);
                if(a==Ability.SHADOW_SWAP){
                    mesh("shadow-anchor",end.add(0,-.62,0),alpha,0,0,0);
                }
            }
            case DARK_RITUAL,SACRIFICE -> {
                Vec3 control=end.scale(.46).add(0,a==Ability.SACRIFICE?1.0:.44,0);
                ink.bow(Vec3.ZERO,control,end,.062,a==Ability.SACRIFICE?BLOOD:AMETHYST,alpha);
                Vec3 point=Vec3.ZERO.lerp(control,t).lerp(control.lerp(end,t),t);
                mesh("soul-fragment",point,1.25,0,-65,0);
            }
            default -> {}
        }
    }
    private static Vec3 lampPort(String port,org.joml.Quaternionf orientation){
        Vec3 local=LightAssembly.socketPosition("dark/lantern",port,0).scale(.77).add(-.42,-.36,.81);
        var world=orientation.transform(new org.joml.Vector3f((float)local.x,(float)local.y,(float)local.z));
        return new Vec3(world.x,world.y,world.z);
    }
    private void contact(Ability a,double since){
        double t=smooth(since/12),alpha=1-t;
        if(alpha<=0)return;
        if(a==Ability.DARK_BLADE||a==Ability.SHADOW_ASSAULT||a==Ability.SUMMON_WRAITH||a==Ability.SPIRIT_SWARM){
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            for(int i=-1;i<=1;i++){
                Vec3 heel=new Vec3(-.55+i*.20+t*.27,-.42,0);
                ink.bow(heel,heel.add(.20,.61,0),heel.add(.76,.95-i*.12,0),.067*alpha,SILVER,alpha);
            }
        }else{
            for(int i=0;i<7;i++){
                double angle=i*TAU/7;
                Vec3 chip=polar(angle,.16+t*.75,(i%3-1)*.31*t);
                ink.shard(chip,.085*alpha,.28*alpha,i%2==0?BLOOD:SILVER,alpha);
            }
        }
    }
    private void mesh(String name,Vec3 at,double scale,double yaw,double pitch,double roll){
        if(scale<.01)return;
        pose.pushPose();pose.translate(at.x,at.y,at.z);
        pose.mulPose(Axis.YP.rotationDegrees((float)yaw));
        pose.mulPose(Axis.XP.rotationDegrees((float)pitch));pose.mulPose(Axis.ZP.rotationDegrees((float)roll));
        resize(scale);ElementalMeshes.draw(pose,buffers,"dark/"+name,1,time);pose.popPose();
    }
    private void resize(double value){float s=(float)value;pose.scale(s,s,s);}
    private static double smooth(double x){x=Mth.clamp(x,0,1);return x*x*(3-2*x);}
}
