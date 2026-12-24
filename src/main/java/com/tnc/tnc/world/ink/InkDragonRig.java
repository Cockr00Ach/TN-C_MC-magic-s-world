package com.tnc.tnc.world.ink;

import java.io.*;
import java.util.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Arc-length bind pose shared by every LOD. Render-thread scratch is reused across draws. */
public final class InkDragonRig {
    public record Stroke(String group,float dark,float silver,float phase,short[] joints,float[] points) {}
    private final Matrix4f[] inverse,skin,frames;
    private final float[] bends,heights;
    private final short[][] weights=new short[3][];
    private final float step;
    public final List<Stroke> strokes;
    private final Vector3f root=new Vector3f();
    private float pace,lean;

    public InkDragonRig(InputStream stream)throws IOException{
        var in=new DataInputStream(new BufferedInputStream(stream));
        if(in.readInt()!=0x49445231)throw new IOException("Bad dragon rig");
        int count=bounded(in,32,1024);
        step=number(in)/(count-1);
        if(step<.05f||step>1)throw new IOException("Invalid dragon bone spacing");
        inverse=new Matrix4f[count];skin=new Matrix4f[count];frames=new Matrix4f[count];
        bends=new float[count];heights=new float[count];
        for(int i=0;i<count;i++){
            var p=new Vector3f(number(in),number(in),number(in));
            if(i==0)root.set(p);
            var m=new Matrix4f(number(in),number(in),number(in),0,
                    number(in),number(in),number(in),0,number(in),number(in),number(in),0,
                    p.x,p.y,p.z,1);
            if(Math.abs(m.determinant()-1)>.01)throw new IOException("Invalid dragon bind basis");
            inverse[i]=m.invert();skin[i]=new Matrix4f();frames[i]=new Matrix4f();
        }
        for(int lod=0;lod<3;lod++){
            var ids=weights[lod]=new short[bounded(in,1,300000)];
            for(int i=0;i<ids.length;i++){
                ids[i]=in.readShort();
                if(ids[i]<0||ids[i]>=count)throw new IOException("Invalid skin index");
            }
        }
        var lines=new ArrayList<Stroke>();
        int total=0;
        for(int j=bounded(in,1,512);j>0;j--){
            String group=in.readUTF();
            float dark=number(in),silver=number(in),phase=number(in);
            int n=bounded(in,2,64);
            if(group.length()>32||dark<0||dark>5||silver<0||silver>2||(total+=n)>4096)
                throw new IOException("Invalid dragon radiance");
            short[] ids=new short[n];float[] points=new float[n*4];
            for(int i=0;i<n;i++){
                ids[i]=in.readShort();
                if(ids[i]>=count||ids[i]<-1||group.equals("body")!=(ids[i]>=0))throw new IOException("Invalid light anchor");
                for(int k=0;k<4;k++)points[i*4+k]=number(in);
            }
            lines.add(new Stroke(group,dark,silver,phase,ids,points));
        }
        strokes=List.copyOf(lines);
        if(in.read()!=-1)throw new IOException("Unexpected dragon rig data");
    }
    private static int bounded(DataInputStream in,int min,int max)throws IOException{
        int n=in.readInt();if(n<min||n>max)throw new IOException("Invalid dragon rig count");return n;
    }
    private static float number(DataInputStream in)throws IOException{
        float v=in.readFloat();if(!Float.isFinite(v)||Math.abs(v)>256)throw new IOException("Invalid rig coordinate");return v;
    }
    public short[] weights(int lod,int vertices){
        if(weights[lod].length!=vertices)throw new IllegalArgumentException("Dragon mesh and rig are out of sync");
        return weights[lod];
    }
    public int count(){return skin.length;}
    public Matrix4f skin(int i){return skin[i];}
    public Matrix4f frame(int i){return frames[i];}

    /** Integrate unit tangents instead of displacing a baked coil. The head leads,
     * the tail lags, and the wave changes direction without stretching scales. */
    public void pose(InkDragonSpine spine,float yaw,float age,float look,float pitch,boolean coiled){
        if(coiled){
            for(var matrix:skin)matrix.identity();
            return;
        }
        spine.trail(yaw,step,bends,heights);
        double speed=spine.flightSpeed(),loose=1-speed;
        pace=(float)speed;
        lean=(float)Math.max(-.48,Math.min(.48,-spine.turn()*11));
        double x=root.x,y=root.y,z=root.z,lastY=0;
        for(int i=0;i<skin.length;i++){
            double s=i*step,fade=InkScrollRules.ease(s/8),end=InkScrollRules.ease((s-66)/35);
            double phase=s*.174-age*.074;
            double front=1-InkScrollRules.ease(s/10);
            double direction=bends[i]+front*look*.75+end*.19*Math.sin(phase*1.65-.85)
                    +fade*((.225+.31*loose+.19*end)*Math.sin(phase)
                    +loose*.69*Math.sin(.083*s-age*.026));
            double h=heights[i]+fade*(1.9+(1.67+.75*loose)*Math.sin(.144*s-age*.058)
                    +.53*Math.sin(phase*1.28)+end*1.86);
            double tilt=front*(pitch*.79+.23)+Math.asin(Math.max(-.58,Math.min(.58,(h-lastY)/step)));
            lastY=h;
            // Bank into the bend as it arrives, not simultaneously from shoulder to tail.
            double curve=(bends[Math.min(i+7,bends.length-1)]-bends[Math.max(0,i-7)])/(14*step);
            double bank=fade*(.19*Math.sin(phase-.84)+lean*Math.exp(-s*.065)
                    +Math.max(-.36,Math.min(.36,curve*4.5)));
            if(i>0){
                double horizontal=step*Math.cos(tilt);
                x+=horizontal*Math.cos(direction);z+=horizontal*Math.sin(direction);y+=step*Math.sin(tilt);
            }
            frames[i].translation((float)x,(float)y,(float)z).rotateY((float)-direction)
                    .rotateZ((float)tilt).rotateX((float)bank);
            frames[i].mul(inverse[i],skin[i]);
        }
    }
    /** Rigid limb roots travel with the matching shoulder/hip. The original legs
     * were planted vertically in the coil, not in its twisting dorsal frame. */
    public void mount(Matrix4f pose,String name,float x,float y,float z,float age){
        float s=switch(name){
            case "fore_leg_1"->9.9f;
            case "fore_leg_-1"->6.4f;
            case "hind_leg_1"->59.2f;
            case "hind_leg_-1"->68.4f;
            case "tail"->step*(count()-1)-.77f;
            default->-1;
        };
        if(s<0)return;
        int j=Math.round(s/step);
        if(name.equals("tail")){
            pose.mul(skin[j]).translate(x,y,z)
                    .rotateY(.19f*(float)Math.sin(age*.093-2.6))
                    .rotateZ(.13f*(float)Math.sin(age*.071-1.7)).translate(-x,-y,-z);
            return;
        }
        var joint=frames[j];
        float side=name.endsWith("-1")?-1:1;
        boolean fore=name.startsWith("fore");
        double phase=age*.084+(fore?0:Math.PI*.81)+side*1.57;
        float reach=(float)Math.sin(phase),fold=(float)Math.cos(phase);
        pose.mul(joint).rotateY(side*(.41f+.095f*fold)+.24f*lean)
                .rotateZ((fore?.55f:.49f)+pace*.12f+.25f*reach)
                .rotateX(side*(.16f*fold+.065f)).translate(-x,-y,-z);
    }
}
