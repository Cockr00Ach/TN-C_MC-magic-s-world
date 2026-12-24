package com.tnc.tnc.world.ink.client;

import com.tnc.tnc.world.ink.InkDragonRig;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.HashMap;
import java.util.Map;

/** Two-tone brush light. The same camera-space geometry can be inspected without GL. */
final class InkDragonRadiance {
    interface Vertex {void emit(float x,float y,float z,float tone,float alpha,float u,float v);}
    private final Map<String,Matrix4f> poses=new HashMap<>();
    private final Vector3f point=new Vector3f();
    private final float[] x=new float[64],y=new float[64],z=new float[64],dx=new float[64],dy=new float[64];
    void capture(String group,Matrix4f transform){
        poses.computeIfAbsent(group,k->new Matrix4f()).set(transform);
    }
    void draw(InkDragonRig rig,Vertex out,float age,float roar,float opacity){
        float scale=poses.get("body").getScale(point).x;
        float breath=.5f+.5f*(float)Math.sin(age*.091);
        // One colour-only, depth-tested batch. Dark wash first, silver cutting
        // through it last. No sorting through thousands of solid body faces.
        for(int layer=0;layer<2;layer++)for(var stroke:rig.strokes){
            boolean black=layer==0;
            float width=black?stroke.dark():stroke.silver();
            if(width<=0)continue;
            var pose=poses.get(stroke.group());
            if(pose==null)continue;
            var p=stroke.points();
            int n=stroke.joints().length;
            boolean head=stroke.group().equals("head"),body=stroke.group().equals("body");
            float strength=(float)(.5+.5*Math.cos(stroke.phase()-age*.135));
            float pulse=strength*strength*strength;
            if(body&&stroke.dark()==0&&pulse<.21f)continue;
            boolean eye=head&&stroke.phase()==0;
            float intensity=black?.33f+.09f*breath:body?.24f+.72f*pulse:eye?1:head?.62f+.17f*breath:.41f+.32f*pulse;
            intensity=Math.min(1,intensity+roar*(head?.12f:.09f))*opacity;
            width*=scale*(black?1.15f+.23f*breath+.26f*roar:(eye?.9f:.65f)+.18f*pulse+.19f*roar);
            float nearest=Float.MAX_VALUE;
            for(int i=0;i<n;i++){
                point.set(p[i*4],p[i*4+1],p[i*4+2]);
                int j=stroke.joints()[i];
                if(j>=0)rig.skin(j).transformPosition(point);
                pose.transformPosition(point);
                nearest=Math.min(nearest,point.lengthSquared());
                x[i]=point.x;y[i]=point.y;z[i]=point.z;
            }
            // A close-up must never fill the player's view with a single glow quad.
            if(nearest<2.25f)continue;
            float fade=Math.min(1,(float)Math.sqrt(nearest)/(scale*2.15f));
            if(!black&&eye&&stroke.silver()>.3f)dab(out,x[2],y[2],z[2]+.085f*scale,scale*.62f,1,.76f*intensity*fade);
            for(int i=0;i<n;i++){
                int a=Math.max(0,i-1),b=Math.min(n-1,i+1);
                float tx=x[b]-x[a],ty=y[b]-y[a];
                float inv=1f/(float)Math.sqrt(tx*tx+ty*ty+1e-7f);
                float r=p[4*i+3]*width*fade;
                if(black){
                    float wave=(float)Math.sin(i*1.42-age*.21+stroke.phase());
                    r=Math.min(r*(.32f+.12f*wave),.48f/inv);
                    if(i==0||i==n-1)r=0;
                }
                dx[i]=-ty*inv*r;dy[i]=tx*inv*r;
                if(i>0&&dx[i]*dx[i-1]+dy[i]*dy[i-1]<0){dx[i]*=-1;dy[i]*=-1;}
            }
            float lift=scale*(head?.067f:.047f);
            if(black){
                ribbon(out,n,0,-.025f*scale,Math.min(1,2.1f*intensity)*fade,1);
                continue;
            }
            ribbon(out,n,1,lift,intensity*fade*.67f,1);
            if(!body)ribbon(out,n,1,lift,intensity*fade,.24f);
        }
    }
    private static void dab(Vertex out,float x,float y,float z,float r,float tone,float alpha){
        out.emit(x-r,y-r,z,tone,alpha,.09f,.09f);
        out.emit(x-r,y+r,z,tone,alpha,.09f,.91f);
        out.emit(x+r,y+r,z,tone,alpha,.91f,.91f);
        out.emit(x+r,y-r,z,tone,alpha,.91f,.09f);
    }
    private void ribbon(Vertex out,int n,float tone,float lift,float alpha,float span){
        for(int i=1;i<n;i++){
            vertex(out,i-1,tone,lift,alpha,span,.48f);
            vertex(out,i-1,tone,lift,alpha,-span,.48f);
            vertex(out,i,tone,lift,alpha,-span,.52f);
            vertex(out,i,tone,lift,alpha,span,.52f);
        }
    }
    private void vertex(Vertex out,int i,float tone,float lift,float alpha,float side,float u){
        float edge=tone==0?.045f:.2f;
        out.emit(x[i]+dx[i]*side,y[i]+dy[i]*side,z[i]+lift,tone,alpha,u,side>0?edge:1-edge);
    }
}
