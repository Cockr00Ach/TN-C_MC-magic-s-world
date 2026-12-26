package com.tnc.tnc.world.ink.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.world.ink.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Sparse ink penumbra and silver highlights, in the same space as the spell. */
final class InkAttackLight {
    private final Matrix4f matrix;
    private final Vector3f pos=new Vector3f();
    private final float scale;
    private final InkDragonRadiance.Vertex pen;
    private VertexConsumer out;

    InkAttackLight(PoseStack pose,MultiBufferSource buffers){
        matrix=pose.last().pose();
        scale=InkShaderPass.shadow()?0:matrix.getScale(pos).x;
        pen=(x,y,z,c,a,u,v)->{
            if(out==null)out=buffers.getBuffer(InkPaintingRenderTypes.DRAGON_LIGHT);
            out.vertex(x,y,z,c,c,c,a,u,v,OverlayTexture.NO_OVERLAY,LightTexture.FULL_BRIGHT,0,1,0);
        };
    }

    InkAttackLight(Matrix4f view,InkDragonRadiance.Vertex sink){
        matrix=view;scale=view.getScale(pos).x;pen=sink;
    }

    static float span(float size,float depth){
        return depth<=1?0:Math.min(size,(depth-1)*.16f);
    }

    // Join neighbouring samples in view space. A narrowing wet edge, a dark nib and
    // an off-centre silver cut share one path instead of stacking round sprites.
    private float px,py,pz,rx,ry,offset;
    private void brush(boolean start,float x,float y,float z,float nx,float ny,float cut,float alpha){
        if(!start&&z<-1&&pz<-1){
            if(nx*rx+ny*ry<0){nx=-nx;ny=-ny;}
            strip(x,y,z,nx,ny,0,0,1,0,alpha*.54f,.47f);
            strip(x,y,z,nx,ny,0,0,.56f,0,alpha,.22f);
            strip(x,y,z,nx,ny,offset,cut,.074f,1,alpha,.08f);
        }
        px=x;py=y;pz=z;rx=nx;ry=ny;offset=cut;
    }
    private void strip(float x,float y,float z,float nx,float ny,float a,float b,float w,float c,float alpha,float uv){
        pen.emit(px+rx*(a-w),py+ry*(a-w),pz,c,alpha,.48f,.5f-uv);
        pen.emit(px+rx*(a+w),py+ry*(a+w),pz,c,alpha,.48f,.5f+uv);
        pen.emit(x+nx*(b+w),y+ny*(b+w),z,c,alpha,.52f,.5f+uv);
        pen.emit(x+nx*(b-w),y+ny*(b-w),z,c,alpha,.52f,.5f-uv);
    }

    void spark(Vec3 p,double size,double power,double age){
        if(scale==0||power<=0)return;
        matrix.transformPosition((float)p.x,(float)p.y,(float)p.z,pos);
        float r=span((float)size*scale,-pos.z);
        if(r<.005f)return;
        for(int j=-1;j<=1;j++){
            for(int i=0;i<=7;i++){
                float t=i/7f, w=r*(1-t)*(.10f+.17f*(float)Math.sin(t*4))*(i==0?0:1);
                double phase=age*.28+j*2.2-t*7;
                float x=pos.x+r*(j*(.14f+.35f*t)+.18f*t*(float)Math.sin(phase));
                float y=pos.y+r*(t*(1.25f-.38f*Math.abs(j))-.2f);
                brush(i==0,x,y,pos.z,w,-w*j*.32f,.25f*(float)Math.sin(i*8.3+phase),(float)power);
            }
        }
    }

    void orbit(Vec3 center,double radius,double age,double power){
        if(radius<.05||scale==0||power<=0)return;
        for(int j=0;j<3;j++)for(int k=0;k<2;k++)for(int i=0;i<=16;i++){
            double t=i/16.,angle=j*Math.PI*2/3+age*.065+(k==0?1.99*t:.64+1.23*t);
            double wave=Math.sin(t*11-age*.21+j),r=radius*(1+.03*wave+k*.14*t);
            sample(center.add(r*Math.cos(angle),radius*(.085*Math.sin(2*angle+age*.07)+k*.13*t),r*Math.sin(angle)),
                i,radius*(k==0?.137:.044)*Math.sin(Math.PI*t)*(.82+.24*wave),age+j*12,power);
        }
    }

    private void sample(Vec3 point,int i,double width,double age,double power){
        matrix.transformPosition((float)point.x,(float)point.y,(float)point.z,pos);
        float dx=pos.x-px,dy=pos.y-py;
        float w=Math.min(1.15f,span((float)width*scale,-pos.z)/(float)Math.sqrt(dx*dx+dy*dy+1e-7));
        float cut=(float)(.21*Math.sin(i*2.53-age*.24)+.11*Math.sin(i*.8+age*.33));
        brush(i==0,pos.x,pos.y,pos.z,-dy*w,dx*w,cut,(float)Math.min(1,power));
    }

    void trail(java.util.List<Vec3> path,Vec3 origin,double width,double age){
        if(scale==0)return;
        int count=Math.min(16,path.size());
        for(int i=0;i<count;i++){
            double fade=1-i/(count-1.);
            sample(path.get(i).subtract(origin),i,width*fade*(.75+.25*Math.sin(age*.4-i)),age,fade+.25);
        }
    }

    void stream(Vec3 from,Vec3 to,double age,double width){
        if(scale==0)return;
        for(int j=-1;j<=1;j++)for(int i=0;i<=24;i++){
            double t=i/24.,a=t*13-age*.36+j*2.1, taper=Math.sin(t*Math.PI);
            double r=taper*width*(j==0?.14:.55);
            sample(from.lerp(to,t).add(r*Math.cos(a),r*Math.sin(a),r*Math.sin(a*.8)),
                i,width*(j==0?.91:.32)*Math.sqrt(taper)*(.85+.18*Math.sin(a*1.8)),age+5*j,1);
        }
    }

    // A projected brush has no width when viewed down its axis. Build a real
    // cross-section for the compact pass, sharing the same colour-only batch.
    void column(Vec3 from,Vec3 to,double radius,double age,double opacity){
        if(scale==0||opacity<=0||from.distanceToSqr(to)<1.e-6)return;
        Vec3 axis=to.subtract(from).normalize();
        Vec3 u=axis.cross(Math.abs(axis.y)>.95?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        Vec3 v=axis.cross(u);
        // Use the view transform itself: distant dragons can use an independent camera pass.
        matrix.transformPosition((float)from.x,(float)from.y,(float)from.z,pos);
        float x=pos.x,y=pos.y,z=pos.z;
        matrix.transformPosition((float)to.x,(float)to.y,(float)to.z,pos);
        double dx=pos.x-x,dy=pos.y-y,dz=pos.z-z;
        double t=Math.max(0,Math.min(1,-(x*dx+y*dy+z*dz)/(dx*dx+dy*dy+dz*dz+1.e-9)));
        double distance=Math.sqrt((x+t*dx)*(x+t*dx)+(y+t*dy)*(y+t*dy)+(z+t*dz)*(z+t*dz));
        float alpha=(float)(opacity*Math.min(.93,.085+Math.max(0,distance/(radius*scale)-1)*.8));
        int sides=12,rows=8;
        Vec3[] a=new Vec3[sides],b=new Vec3[sides];
        for(int row=0;row<=rows;row++){
            Vec3 center=from.lerp(to,row/(double)rows);
            double roll=.095*row+.08*Math.sin(age*.15-row);
            for(int i=0;i<sides;i++){
                double angle=i*Math.PI*2/sides+roll;
                double r=radius*(.95+.044*Math.sin(i*3.1+row*.8-age*.27));
                b[i]=center.add(u.scale(r*Math.cos(angle))).add(v.scale(r*Math.sin(angle)));
            }
            if(row>0)for(int i=0;i<sides;i++){
                int j=(i+1)%sides;
                float ink=.018f+.014f*(i%3);
                surface(a[i],ink,alpha);surface(a[j],ink,alpha);
                surface(b[j],ink,alpha);surface(b[i],ink,alpha);
                if(i%4==0){
                    // Hairline glints on the surface, not buried in the core.
                    float silver=alpha*(float)(.68+.29*Math.sin(age*.32-row+i));
                    surface(a[i],1,silver);surface(a[i].lerp(a[j],.065),1,silver);
                    surface(b[i].lerp(b[j],.065),1,silver);surface(b[i],1,silver);
                }
            }
            Vec3[] swap=a;a=b;b=swap;
        }
    }
    private void surface(Vec3 p,float tone,float alpha){
        matrix.transformPosition((float)p.x,(float)p.y,(float)p.z,pos);
        pen.emit(pos.x,pos.y,pos.z,tone,alpha,.5f,.5f);
    }

    static void dragon(InkCelestialDragonEntity e,float partial,PoseStack pose,MultiBufferSource buffers,boolean compact){
        int move=e.inkMove();
        if(move==0)return;
        double age=e.moveAge()+partial;
        var fx=new InkAttackLight(pose,buffers);
        Vec3 target=e.effectVector("point").subtract(e.position());
        switch(move){
            case 1,5 -> {
                Vec3 mouth=e.mouthPosition().subtract(e.position());
                boolean drain=move==5;
                if(age>=(drain?136:106))return;
                fx.spark(mouth,9+2*Math.sin(age*.5),Math.min(1,age/22),age);
                if(age<(drain?36:34))return;
                if(drain)fx.stream(target,mouth,age,2.3);
                else {
                    if(compact)fx.column(mouth,target,4.5,age,1);
                    fx.stream(mouth,target,age,5);
                }
                if(drain||e.breathHit())fx.orbit(target.add(0,.55,0),drain?3:8,age,1);
            }
            case 2 -> {
                if(age<InkDragonDiveRules.FORM)return;
                double elapsed=age-InkDragonDiveRules.HIT;
                if(elapsed<0){
                    var frame=InkDragonDiveRules.sample(age,e.effectVector("high").subtract(e.position()),target);
                    fx.orbit(frame.orb(),frame.radius()*1.04,age,1);
                }else fx.orbit(target.add(0,1,0),5+elapsed*2,age,1-elapsed/32);
            }
            case 3 -> {
                if(age<InkDragonStormRules.LOCK)return;
                for(int i=0;i<InkDragonStormRules.PILLARS;i++){
                    double t=age-InkDragonStormRules.hitTick(i);
                    if(t>18)continue;
                    Vec3 base=e.effectVector("pillar"+i).subtract(e.position());
                    fx.orbit(base.add(0,.75,0),InkDragonStormRules.PILLAR_RADIUS,age,t<0?.55:1-t/18);
                    if(t>=0){
                        Vec3 top=base.add(0,80,0);
                        if(compact)fx.column(top,base,5.7,age,Math.min(1,(18-t)/9));
                        if(t<10)fx.stream(top,base,age,5);
                    }
                }
            }
            case 4 -> {
                if(age>=InkDragonEruptionRules.RISE&&age<InkDragonEruptionRules.ORB)
                    fx.stream(target,target.add(0,InkDragonEruptionRules.LIFT*InkDragonEruptionRules.rise(age),0),age,4);
            }
        }
    }
}
