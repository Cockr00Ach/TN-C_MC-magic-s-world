package com.tnc.tnc.sanctum.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static com.tnc.tnc.sanctum.SanctumTimings.*;
import static com.tnc.tnc.sanctum.client.SanctumPose.ease;

/** Air displacement follows the striking hand and resolves at the same floor marks as damage. */
final class SanctumProjectedBlade {
    private record Lock(long start,Vec3 point){}
    record Strike(Vec3 first,Vec3 second,Vec3 heavy){}
    private static final Map<UUID,Lock[]> locks=new HashMap<>();
    private static final ResourceLocation IVORY=ResourceLocation.fromNamespaceAndPath("minecraft","textures/block/white_concrete.png");
    static final RenderType EDGE=RenderType.entityTranslucentEmissive(IVORY);
    static void clear(){locks.clear();}
    static void lock(UUID owner,String key,Vec3 point,long start){
        int slot=switch(key){case "wing_cut_0_4"->0;case "wing_cut_1_4"->1;case "heavy_hand"->2;default->-1;};
        if(slot<0)return;
        locks.entrySet().removeIf(e->{for(Lock old:e.getValue())if(old!=null&&start-old.start<140)return false;return true;});
        locks.computeIfAbsent(owner,id->new Lock[3])[slot]=new Lock(start,point);
    }
    static Strike target(UUID owner,Vec3 feet,float yaw,long started){
        Lock[] saved=locks.get(owner);
        Vec3[] result=new Vec3[3];
        for(int i=0;i<3;i++){
            Lock value=saved==null?null:saved[i];
            result[i]=value==null||value.start<started||value.start>started+COMBO?null
                    :value.point.subtract(feet).yRot((float)Math.toRadians(yaw));
        }
        return new Strike(result[0],result[1],result[2]);
    }
    private static Vec3 from(Matrix4f m,float x,float y,float z){
        var v=m.transformPosition(new Vector3f(x,y,z));return new Vec3(v.x,v.y,v.z);
    }
    private static Vec3 direction(Vec3 point) {
        var forward=new Vec3(point.x,0,point.z).normalize();
        return forward.lengthSqr()>.1?forward:new Vec3(0,0,1);
    }
    static void draw(MultiBufferSource buffers, Matrix4f base, Matrix4f hand,int side,float frame,Strike target) {
        var local=new Matrix4f(base).invert().mul(hand);
        var palm=from(local,side*.37F,-.32F,1.1F);
        if(frame>=LOCK_HEAVY){
            if(side<0&&target.heavy!=null)slam(buffers,base,palm,target.heavy,frame);
            return;
        }
        Vec3 mark=side<0?target.first:target.second;
        int hit=side<0?CUT_ONE:CUT_TWO;
        if(mark==null||frame<=hit-6||frame>=hit+7)return;
        if(frame<hit+.2F)fallingArc(buffers,base,palm,mark,side,frame,hit);
        else shock(buffers,base,mark,frame-hit,false);
    }
    private static void fallingArc(MultiBufferSource buffers,Matrix4f base,Vec3 palm,Vec3 mark,
                                   int side,float frame,float hit) {
        float travel=ease(frame,hit-6,hit);
        if(travel<=0)return;
        var ahead=direction(mark);
        var tangent=new Vec3(ahead.z,0,-ahead.x);
        var control=palm.lerp(mark,.46).add(tangent.scale(side*7.8)).add(0,-2.0,0);
        var out=buffers.getBuffer(EDGE);
        Vec3 previous=null;
        for(int i=0;i<=16;i++){
            float t=Math.max(0,travel-.37F)+Math.min(travel,.37F)*i/16;
            Vec3 point=bezier(palm,control,mark.add(0,.27,0),t);
            if(previous!=null){
                double spread=(.19+1.3*Math.sin(Math.PI*i/18))*(.56+.44*t);
                var inner=point.subtract(tangent.scale(spread*side));
                var outer=point.add(tangent.scale(spread*side)).add(0,.46,0);
                var lastInner=previous.subtract(tangent.scale(spread*side*.9));
                var lastOuter=previous.add(tangent.scale(spread*side*.90)).add(0,.37,0);
                int alpha=24+i*10;
                face(out,base,lastInner,lastOuter,outer,0xB9294B,alpha/2);
                face(out,base,lastInner,outer,inner,0xF15B6A,alpha);
                face(out,base,previous,point,inner,0xFFBAC1,alpha);
            }
            previous=point;
        }
    }
    private static Vec3 bezier(Vec3 a,Vec3 middle,Vec3 b,float t){
        return a.lerp(middle,t).lerp(middle.lerp(b,t),t);
    }
    private static void slam(MultiBufferSource buffers,Matrix4f base,Vec3 wrist,Vec3 mark,float f){
        float active=ease(f,62,HEAVY_IMPACT);
        if(active<=0)return;
        if(f>=HEAVY_IMPACT){
            shock(buffers,base,mark,f-HEAVY_IMPACT,true);
            return;
        }
        var out=buffers.getBuffer(EDGE);
        var center=wrist.lerp(mark.add(0,.22,0),active);
        var ahead=direction(mark);
        var across=new Vec3(ahead.z,0,-ahead.x);
        double scale=1.13+.32*active;
        var heel=center.subtract(ahead.scale(1.38*scale)).add(0,.80,0);
        var left=center.subtract(across.scale(1.64*scale)).subtract(ahead.scale(.32));
        var right=center.add(across.scale(1.64*scale)).subtract(ahead.scale(.32));
        int alpha=(int)(145*active);
        face(out,base,heel,left,right,0xF65253,alpha);
        for(int i=0;i<4;i++){
            var root=center.add(across.scale((i-1.5)*.79*scale));
            var tip=root.add(ahead.scale((i==1||i==2?2.55:2.08)*scale)).add(0,-.13,0);
            face(out,base,root.subtract(across.scale(.30*scale)),tip,root.add(across.scale(.30*scale)),0xFFB18B,alpha);
            face(out,base,heel,root.add(across.scale(.34*scale)),root.subtract(across.scale(.34*scale)),0xD0424B,alpha);
        }
        var thumb=left.subtract(across.scale(.79)).add(ahead.scale(.56));
        face(out,base,left,thumb,heel,0xF46161,alpha);
        for(int i=0;i<5;i++){
            var root=center.add(across.scale((i-2)*.49));
            var trace=root.lerp(wrist,.26+.039*i);
            var traceEnd=root.lerp(wrist,.43+.049*i);
            face(out,base,root,trace.add(across.scale(.38)),traceEnd,0xE4344B,(int)(74*active));
        }
    }
    private static void shock(MultiBufferSource buffers,Matrix4f base,Vec3 mark,float age,boolean heavy){
        float life=heavy?16:7;
        if(age>=life)return;
        float progress=Math.min(1,age/life);
        float fade=1-ease(progress,.23F,1);
        double wave=heavy?1+6.5*ease(progress,0,.92F):.32+3.2*ease(progress,0,1);
        var out=buffers.getBuffer(EDGE);
        for(int ring=0;ring<(heavy?2:1);ring++){
            double radius=wave-ring*.79;
            if(radius<.18)continue;
            int count=heavy?38:22;
            for(int i=0;i<count;i++){
                double a=i*Math.PI*2/count,b=(i+1)*Math.PI*2/count;
                double shape=.92+.13*Math.sin(4*a+.37);
                double nextShape=.92+.13*Math.sin(4*b+.37);
                Vec3 here=mark.add(radius*shape*Math.cos(a),.18+.014*(i%3),radius*shape*Math.sin(a));
                Vec3 next=mark.add(radius*nextShape*Math.cos(b),.17,radius*nextShape*Math.sin(b));
                Vec3 inside=mark.lerp(here,.79).add(0,.14+Math.sin(progress*Math.PI)*.42,0);
                int alpha=(int)((ring==0?162:95)*fade);
                face(out,base,here,next,inside,heavy?0xF35C49:0xDA3657,alpha);
                if(ring==0)face(out,base,here,here.add(0,.13,0),next.add(0,.12,0),0xFFBA88,alpha);
            }
        }
        if(!heavy)return;
        // First contact punches up a brief crown of hot dust. Its core disappears
        // before the wider ground wave reaches the rim, leaving broken fragments.
        float flash=1-ease(age,1,6.4F);
        if(flash>0){
            for(int i=0;i<16;i++){
                double a=i*2.399963;
                var radial=new Vec3(Math.sin(a),0,Math.cos(a));
                var spread=new Vec3(radial.z,0,-radial.x);
                double radius=.64+(i%4)*.38+age*.19;
                var root=mark.add(radial.scale(radius)).add(0,.13,0);
                double height=(2.6+.48*(i%7))*(.73+.27*ease(age,0,3.6F));
                var shoulder=root.add(radial.scale(.53)).add(0,height*.55,0);
                var tip=shoulder.add(radial.scale((i%5)*.24+.29)).add(0,height*.45,0);
                face(out,base,root.subtract(spread.scale(.41)),shoulder.add(spread.scale(.25)),tip,
                        i%3==0?0xFFBA82:0xE75043,(int)(121*flash));
                face(out,base,root.add(spread.scale(.46)),tip,shoulder.add(spread.scale(.25)),
                        0xFF7057,(int)(100*flash));
            }
        }
        for(int i=0;i<23;i++){
            double a=i*2.399963, d=.85+(i%5)*.48+2.7*progress;
            double hop=Math.sin(progress*Math.PI)*(2.3+.39*(i%6));
            Vec3 chip=mark.add(Math.sin(a)*d,hop+.15,Math.cos(a)*d);
            Vec3 tip=chip.add(.16*Math.sin(a),.13+.24*(i%4),.16*Math.cos(a));
            face(out,base,chip,chip.add(-.14,0,.19),tip,i%3==1?0xFFD193:0xCF4C55,(int)(164*fade));
            if(i%3!=0)continue;
            Vec3 crack=mark.add(Math.sin(a)*.33,.10,Math.cos(a)*.62);
            Vec3 split=mark.add(Math.sin(a+.19)*(2.2+progress),.105,Math.cos(a+.19)*(2.2+progress));
            Vec3 end=mark.add(Math.sin(a)*(4.65+progress),.10,Math.cos(a)*(4.1+progress));
            face(out,base,crack,split,split.add(.15,.026,.12),0xFFC789,(int)(184*fade));
            face(out,base,split,end,split.add(.15,.026,.12),0xDD3C45,(int)(159*fade));
        }
    }
    static void face(VertexConsumer out,Matrix4f view,Vec3 a,Vec3 b,Vec3 c,int rgb,int alpha){
        Vec3 n=b.subtract(a).cross(c.subtract(a));
        if(n.lengthSqr()<1e-9)return;
        n=n.normalize();
        Vector3f normal=view.transformDirection(new Vector3f((float)n.x,(float)n.y,(float)n.z)).normalize();
        vertex(out,view,a,0,0,rgb,alpha,normal);vertex(out,view,b,1,0,rgb,alpha,normal);
        vertex(out,view,c,1,1,rgb,alpha,normal);vertex(out,view,c,1,1,rgb,alpha,normal);
    }
    private static void vertex(VertexConsumer out,Matrix4f m,Vec3 p,float u,float v,int c,int alpha,Vector3f n){
        out.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(c>>16&255,c>>8&255,c&255,alpha).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n.x,n.y,n.z).endVertex();
    }
    private SanctumProjectedBlade(){}
}
