package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.ElementalIntent.*;
import com.tnc.tnc.magic.free.ElementalNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/** Short-lived ground fractures are drawn at the successive positions confirmed by the server. */
final class EarthCastDetails {
    static boolean draw(PoseStack pose,MultiBufferSource buffers,ElementalNetwork.Visual packet,
                        Intent intent,double age,double now,double since){
        Ability a=intent.ability();
        if(a.element()!=Element.EARTH)return false;
        if(packet.phase()==ElementalNetwork.FORM){
            formation(pose,buffers,packet,intent,Math.min(1,age/Math.max(1,packet.duration())),now);
            return true;
        }
        double scale=intent.scale();
        if(packet.phase()==ElementalNetwork.IMPACT){
            if(a==Ability.EARTH_SPIKE || a==Ability.FISSURE){
                double t=Math.min(1,since/16);
                double height=Math.min(1,t*6)*Math.min(1,(1-t)*3);
                pose.pushPose();
                Vec3 heading=packet.velocity();
                pose.mulPose(Axis.YP.rotation((float)Math.atan2(heading.x,heading.z)));
                pose.scale((float)scale,(float)(height*scale),(float)scale);
                if(a==Ability.EARTH_SPIKE) {
                    pose.mulPose(Axis.XP.rotationDegrees(16));
                    ElementalMeshes.draw(pose,buffers,"earth/ground-spike",1,now);
                } else {
                    for(int sign:new int[]{-1,1}){
                        pose.pushPose();
                        pose.translate(sign*.28*t,0,0);
                        pose.mulPose(Axis.ZP.rotationDegrees((float)(sign*height*23)));
                        pose.scale(sign,1,1);
                        ElementalMeshes.draw(pose,buffers,"earth/fissure-plate",1,now);
                        pose.popPose();
                    }
                }
                pose.popPose();return true;
            }
            if(a==Ability.ROCK_BALL || a==Ability.ROCK_BLADE || a==Ability.ROCK_CRUSH){
                debris(pose,buffers,packet.id(),since,scale,now,a==Ability.ROCK_BLADE?5:9);
                return true;
            }
        }
        if(packet.phase()==ElementalNetwork.STATUS && (a==Ability.ROCK_GRASP||a==Ability.QUICKSAND)){
            var level=Minecraft.getInstance().level;
            var entity=level==null?null:level.getEntity(packet.target());
            if(entity!=null && a==Ability.ROCK_GRASP){
                pose.pushPose();pose.translate(0,-entity.getBbHeight()*.5,0);
                float size=Math.min(2,.55f+entity.getBbWidth()*.4f);
                pose.scale(size,size,size);
                ElementalMeshes.draw(pose,buffers,"earth/stone-grasp",Math.min(1,packet.duration()/6.0),now);
                pose.popPose();return true;
            }
        }
        if(packet.phase()!=ElementalNetwork.ACTIVE)return false;
        if(a==Ability.EARTH_SPIKE||a==Ability.FISSURE)return true;
        if(a==Ability.QUICKSAND){
            double radius=4*scale;
            for(int n=0;n<16;n++){
                double theta=n*2.39996+now*.017, t=(age*.021+n/16.0)%1;
                double r=radius*(1-t);
                Vec3 edge=new Vec3(r*Math.cos(theta),.065,r*Math.sin(theta));
                Vec3 inner=new Vec3(r*.9*Math.cos(theta+.28),.06,r*.9*Math.sin(theta+.28));
                ElementalVisuals.line(pose,edge,inner,.026f,.63f,.44f,.25f,Math.sin(Math.PI*t)*.8);
            }
        }
        return false;
    }
    private static void formation(PoseStack pose,MultiBufferSource b,ElementalNetwork.Visual packet,
                                  Intent intent,double q,double now){
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        var caster=mc.level.getPlayerByUUID(packet.owner());
        var target=mc.level.getEntity(packet.target());
        Vec3 at=packet.at();
        boolean groundedTarget=target!=null && intent.ability().target==Target.ENEMY;
        Vec3 origin=groundedTarget?target.getPosition(mc.getFrameTime()):at;
        Vec3 heading=packet.velocity();
        double yaw=Math.atan2(heading.x,heading.z);
        boolean structure=switch(intent.ability()){
            case ROCK_RISE,ROCK_WALL,ROCK_BRIDGE,STONE_ARCH,STONE_STEPS->true;
            default->false;
        };
        if(structure){
            yaw=Math.round(yaw/(Math.PI/2))*(Math.PI/2);
            var cell=net.minecraft.core.BlockPos.containing(at);
            origin=new Vec3(cell.getX()+.5,cell.getY()+.02,cell.getZ()+.5);
        }
        if(caster!=null && (intent.ability().target==Target.GROUND || groundedTarget))
            groundTrail(pose,mc,caster.position(),origin,at,q);
        pose.pushPose();
        pose.translate(origin.x-at.x,origin.y-at.y,origin.z-at.z);
        pose.mulPose(Axis.YP.rotation((float)yaw));
        double grow=.18+.82*q*q*(3-2*q), size=Math.min(1.5,intent.scale());
        double span, angle;
        switch(intent.ability()){
            case ROCK_BALL,ROCK_BLADE->{
                boolean blade=intent.ability()==Ability.ROCK_BLADE;
                for(int n=0;n<5;n++){
                    angle=n*2.4+q*(blade?.4:1.7);
                    span=(1-q)*.78+.08;
                    part(pose,b,"rock-rise-chip",Math.sin(angle)*span,(n%3-1)*span*.5,Math.cos(angle)*span,
                            .25*(1-q),.25*(1-q),angle,now);
                }
                pose.mulPose(Axis.XP.rotation((float)-Math.asin(Math.max(-1,Math.min(1,heading.y)))));
                part(pose,b,blade?"rock-blade":"rock-ball",0,0,0,grow*.85*size,grow*.85*size,blade?0:q*1.9,now);
            }
            case ROCK_RISE->{
                part(pose,b,"rock-rise-skirt",0,-.16*(1-q),0,.78,.22+.28*q,0,now);
                part(pose,b,"rock-rise-deck",0,.035,0,.65*grow,.09,0,now);
            }
            case ROCK_WALL->{
                int half=intent.has(com.tnc.tnc.magic.free.ElementalIntent.GIANT)?4:2;
                for(int x=-half;x<=half;x++){
                    double front=Math.max(0,Math.min(1,3*q-Math.abs(x)/(double)half));
                    part(pose,b,"rock-wall-panel",x,0,0,.7,.03+.38*front,0,now);
                }
            }
            case STONE_STEPS->{
                int count=intent.has(com.tnc.tnc.magic.free.ElementalIntent.EMPOWER)?7:5;
                for(int z=1;z<=count;z++)
                    part(pose,b,"stone-step",0,z-.08,z,.58*Math.min(1,Math.max(0,q*count-z+1)),.12,0,now);
            }
            case ROCK_BRIDGE->{
                int max=intent.has(com.tnc.tnc.magic.free.ElementalIntent.EMPOWER)?16:12;
                var base=net.minecraft.core.BlockPos.containing(origin).below();
                int dx=(int)Math.round(Math.sin(yaw)),dz=(int)Math.round(Math.cos(yaw));
                int end=3;
                for(;end<=max;end++){
                    var cell=base.offset(dx*end,0,dz*end);
                    if(mc.level.hasChunkAt(cell) && mc.level.getBlockState(cell).isFaceSturdy(mc.level,cell,net.minecraft.core.Direction.UP))break;
                }
                if(end<=max)for(int z=1;z<end;z++){
                    double progress=Math.max(0,Math.min(1,q*end-z+1));
                    for(int side:new int[]{-1,1})part(pose,b,"rock-bridge-deck",side*.95,0,z,.45*progress,.12,0,now);
                }
            }
            case STONE_ARCH->{
                for(int side:new int[]{-1,1}){
                    part(pose,b,"stone-arch-abutment",side*2,0,0,.7,3*grow,0,now);
                    for(int n=0;n<=1;n++)part(pose,b,"stone-arch-crown",side*(2-n),3,0,
                            .6*Math.max(0,Math.min(1,q*3-1-n*.6)),.24,0,now);
                }
                part(pose,b,"stone-arch-crown",0,3+.4*(1-q),0,.72*Math.max(0,(q-.7)/.3),.35,0,now);
            }
            case ROCK_CRUSH->{
                for(int side:new int[]{-1,1})part(pose,b,"crush-jaw",side*(2.1-.55*q)*size,0,0,.62*size,grow*size,side<0?0:Math.PI,now);
            }
            case ROCK_GRASP->part(pose,b,"stone-grasp",0,-.12*(1-q),0,.85*size,.08+.5*q,0,now);
            case EARTH_SPIKE,FISSURE->{
                boolean spike=intent.ability()==Ability.EARTH_SPIKE;
                for(int n=0;n<5;n++){
                    double front=Math.max(0,Math.min(1,q*5-n));
                    part(pose,b,spike?"ground-spike":"fissure-plate",0,.02,n*1.2,front*.65,(spike?.45:.14)*front,0,now);
                }
            }
            case ROCK_ARRAY,QUICKSAND,QUAKE,EARTH_SENSE->{
                String mesh=switch(intent.ability()){
                    case ROCK_ARRAY->"rock-array-pylon";case QUICKSAND->"quicksand-lip";
                    case QUAKE->"quake-ridge";default->"earth-sense-tracer";
                };
                double radius=switch(intent.ability()){
                    case ROCK_ARRAY->4;case QUICKSAND->4-.45*q;case QUAKE->.7+1.8*q;default->.85+(now%16)*.11;
                };
                for(int n=0;n<8;n++){
                    angle=n*Math.PI/4;
                    part(pose,b,mesh,radius*size*Math.sin(angle),.04,radius*size*Math.cos(angle),.68*size,
                            grow*(intent.ability()==Ability.ROCK_ARRAY?.65:.18),angle,now);
                }
            }
            case STONE_ARMOR,ROOTED->{
                boolean armor=intent.ability()==Ability.STONE_ARMOR;
                for(int n=0;n<4;n++){
                    angle=n*Math.PI/2+Math.PI/4;
                    span=.62+(1-q)*.35;
                    part(pose,b,armor?"stone-armor-plate":"rooted-keel",span*Math.sin(angle),armor?.2+.6*q:.02,
                            span*Math.cos(angle),grow*.42,armor?.48:.32,angle,now);
                }
            }
            case FALLING_ROCK->{
                part(pose,b,"falling-rock",0,8+.9*(1-q),0,.8*grow*size,.8*grow*size,q*.6,now);
                for(int n=0;n<5;n++){angle=n*2.4;part(pose,b,"rock-rise-chip",Math.sin(angle)*grow,.03,Math.cos(angle)*grow,.25,.08,angle,now);}
            }
            case GRAVEL_FLOW->{
                for(int n=0;n<9;n++){
                    double z=(n*.7+q*1.8)%4.6;
                    part(pose,b,"gravel-flow-clast",Math.sin(n*2.4)*(.25+.36*z),.1,z,.25+.12*(n%3),.2,q*4+n,now);
                }
            }
            case SHATTER_ROCK->{
                for(int n=0;n<6;n++){angle=n*2.4;span=1.8-q*1.35;
                    part(pose,b,"shatter-chip",span*Math.sin(angle),.18*(n%3),span*Math.cos(angle),.4,.55,angle+q,now);}
            }
            default->{}
        }
        pose.popPose();
    }

    private static void part(PoseStack pose,MultiBufferSource buffers,String mesh,double x,double y,double z,
                             double width,double height,double turn,double now){
        if(width<=.005||height<=.005)return;
        pose.pushPose();
        pose.translate(x,y,z);
        pose.mulPose(Axis.YP.rotation((float)turn));
        pose.scale((float)width,(float)height,(float)width);
        ElementalMeshes.draw(pose,buffers,"earth/"+mesh,1,now);
        pose.popPose();
    }

    private static void groundTrail(PoseStack pose,Minecraft mc,Vec3 feet,Vec3 target,Vec3 packetOrigin,double progress){
        Vec3 delta=target.subtract(feet);
        double distance=delta.horizontalDistance();
        if(distance<1 || distance>32)return;
        Vec3 side=new Vec3(-delta.z,0,delta.x).normalize();
        Vec3 previous=null;
        int count=Math.min(12,(int)Math.ceil(distance/.85));
        for(int n=0;n<=count;n++){
            double fraction=Math.min(progress,n/(double)count);
            Vec3 sample=feet.lerp(target,fraction).add(side.scale(n==0?0:.12*Math.sin(n*3.9)));
            var cell=net.minecraft.core.BlockPos.containing(sample.add(0,.65,0));
            Vec3 next=null;
            for(int down=0;down<=2;down++,cell=cell.below()){
                if(!mc.level.hasChunkAt(cell))break;
                var shape=mc.level.getBlockState(cell).getCollisionShape(mc.level,cell);
                if(shape.isEmpty())continue;
                next=new Vec3(sample.x,cell.getY()+shape.max(net.minecraft.core.Direction.Axis.Y)+.025,sample.z).subtract(packetOrigin);
                break;
            }
            if(next!=null&&previous!=null&&Math.abs(next.y-previous.y)<.65)
                ElementalVisuals.line(pose,previous,next,.027,.84f,.56f,.32f,.7);
            previous=next;
            if(fraction>=progress)break;
        }
    }
    private static void debris(PoseStack pose,MultiBufferSource b,long id,double age,double scale,double now,int count){
        double t=Math.min(1,age/14);
        if(t>=1)return;
        for(int n=0;n<count;n++){
            double angle=(id%37)*.17+n*2.39996;
            double radius=(.1+t*(.8+n%3*.4))*scale;
            pose.pushPose();
            pose.translate(radius*Math.sin(angle),scale*(.13+3.3*t*(1-t)),radius*Math.cos(angle));
            pose.mulPose(Axis.XP.rotation((float)(angle+t*5)));
            float size=(float)((.5+n%3*.12)*(1-t)*scale);pose.scale(size,size,size);
            ElementalMeshes.draw(pose,b,"earth/rock-rise-chip"+(n%3==0?"":"-"+(n%3+1)),1,now);
            pose.popPose();
        }
    }
    private EarthCastDetails(){}
}
