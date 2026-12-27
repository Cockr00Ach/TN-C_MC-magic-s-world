package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.SpiritMotion;
import com.tnc.tnc.warrior.WarriorLineMotifs;
import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import com.tnc.tnc.warrior.WarriorWeaponRanks;
import com.tnc.tnc.warrior.forge.ForgeSpirit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import static java.lang.Math.*;
import static com.tnc.tnc.warrior.WarriorLineMotifs.smooth;

/** Both hand cameras supply the final grip transform, including wrist roll and weapon growth. */
final class BoundSpirit {
    private BoundSpirit(){}

    static void render(ResourceLocation id,ItemStack stack,net.minecraft.client.resources.model.BakedModel model,Matrix4f matrix,VertexConsumer out,
                       WarriorAnimationClient.Active action,double time,float partial,boolean first,int points,boolean second){
        var pearl=ForgeSpirit.weapon(stack);
        int stage=points>=10000?4:points>=5000?3:points>=3000?2:points>=1000?1:0;
        if(action==null && pearl==null && stage==0)return;
        if(action!=null && action.slot()==1)return;
        var kind=pearl!=null?pearl.motif:WarriorLineMotifs.appearance(WarriorWeaponRanks.branch(stack),id.getPath());
        if(kind==null)return;
        if(kind==Motif.GUAN_YU)kind=Motif.DRAGON;
        var axis=WarriorModelBlade.find(id).orElse(null);
        if(axis==null)axis=WarriorModelBlade.fromBaked(id,model,WarriorBladeJoint.fallbackGrip(id));
        var g=matrix.transformPosition(axis.grip().toVector3f());
        var h=matrix.transformPosition(axis.tip().toVector3f());
        Vec3 grip=new Vec3(g.x,g.y,g.z),tip=new Vec3(h.x,h.y,h.z);
        Vec3 along=tip.subtract(grip);
        double length=along.length();
        if(!Double.isFinite(length) || length<.04 || grip.lengthSqr()>24*24)return;
        Vec3 front=along.scale(1/length);
        Vec3 side=front.cross(grip).normalize();
        if(side.lengthSqr()<.01)side=front.cross(abs(front.y)<.9?new Vec3(0,1,0):new Vec3(1,0,0)).normalize();
        Vec3 up=front.cross(side);
        double t=action==null?0:action.progress(partial);
        double burst=action==null?0:action.hold()?smooth(t):smooth(t/.27)*smooth((1-t)/.34);
        double size=min(length,first?.94:2.4);
        int light=second?0xff5222:SpiritMotion.light(kind);
        if(stage>0) {
            double clock=time*.095+(id.getPath().hashCode()&31);
            // Facets follow the real grip-to-tip axis, including asymmetric relics.
            int count=stage==1?1:stage==2?5:stage==3?7:10;
            for(int j=0;j<count;j++){
                double f=count==1?.87:.28+.66*j/count;
                double angle=clock+f*8;
                Vec3 radial=side.scale(cos(angle)).add(up.scale(sin(angle)));
                double r=size*(.031+stage*.006+(stage>=3?.017*sin(angle*2):0));
                Vec3 a=grip.add(along.scale(f)).add(radial.scale(r));
                Vec3 b=a.add(front.scale(size*.043)).add(side.scale(size*.022));
                float shine=(float)(.39+.23*sin(angle-time*.22));
                WarriorLineMotifRenderer.strip(out,a,b,size*.012,light,shine);
                WarriorLineMotifRenderer.strip(out,b,a.add(front.scale(.084*size)),size*.005,0xfff5ca,shine);
                if(stage==4)WarriorLineMotifRenderer.strip(out,b,b.add(radial.scale(size*.052)),size*.013,light,shine*.63f);
            }
            if(stage==1 && action==null && pearl==null)return;
            if(stage>=3 && action==null && grip.lengthSqr()<144) {
                Vec3 orbit=grip.add(along.scale(.55+.29*sin(clock*.54)))
                        .add(side.scale(size*.14*cos(clock))).add(up.scale(size*.14*sin(clock)));
                WarriorLineMotifRenderer.bound(out,kind,orbit,front,side,size*(stage==4?.15:.10),
                        first?.25f:.39f,10+5*sin(clock));
            }
        }
        int strands=burst>.15 && grip.lengthSqr()<144?3:1;
        double advance=smooth((t-.04)/.64);
        double phase=time*.17+advance*4;
        for(int k=0;k<strands;k++){
            Vec3 last=grip;
            for(int i=1;i<=14;i++){
                double u=i/14.,a=phase+k*2.094-7*u;
                double envelope=sin(PI*u);
                double radius=(.038+.074*burst)*size*envelope;
                Vec3 at=grip.add(along.scale(u)).add(side.scale(radius*cos(a))).add(up.scale(radius*sin(a)));
                float alpha=(float)((.11+.34*burst)*envelope*(.7+.3*cos(10*u-phase)));
                WarriorLineMotifRenderer.strip(out,last,at,size*(.006+.009*burst),light,alpha);
                last=at;
            }
        }
        if(burst<.04 || grip.lengthSqr()>16*16)return;
        // The beast emerges along the actual cutting edge rather than a fixed camera offset.
        Vec3 center=grip.add(along.scale(.23+.62*advance)).add(side.scale(.065*size*sin(phase)));
        double scale=size*(.055+.16*burst)*(kind==Motif.DRAGON?.75:1);
        WarriorLineMotifRenderer.bound(out,kind,center,front,side,scale,(float)(burst*(first?.34:.48)),
                action.hold()?10+5*sin(time*.14):t*20);
    }

}
