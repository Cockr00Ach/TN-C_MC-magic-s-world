package com.tnc.tnc.world.ink.client;

import com.tnc.tnc.world.ink.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadataNode;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;

/** Offline orthographic turntable using the shipped skin, jaw pivots and light vertices. */
public final class PanlongPreview {
    final InkDragonRig rig;
    final InkDragonMeshData data;
    final InkDragonRadiance lights=new InkDragonRadiance();
    final InkDragonSpine trail=new InkDragonSpine();
    final Map<String,InkDragonTopology.Mesh> meshes=new HashMap<>();
    final BufferedImage glow;
    final Path out=Path.of("model-source/ink-panlong");
    int w,h;
    float scale,ox,oy;
    float[] z,gray;
    final float[][] quad=new float[4][7];
    int corners;
    PanlongPreview()throws Exception{
        rig=InkDragonRigTest.load();data=InkDragonRigTest.mesh();
        glow=ImageIO.read(Path.of("src/main/resources/assets/tnc/textures/particle/mana_glow.png").toFile());
        for(var group:data.groups())meshes.put(group.name(),InkDragonTopology.build(group,2));
    }
    void triangle(float[] a,float[] b,float[] c,boolean halo){
        float vx=b[0]-a[0],vy=b[1]-a[1],wx=c[0]-a[0],wy=c[1]-a[1],den=vx*wy-vy*wx;
        if(Math.abs(den)<.00001)return;
        float vz=b[2]-a[2],wz=c[2]-a[2];
        float light=1;
        if(!halo){
            var n=new Vector3f(vy*wz-vz*wy,vz*wx-vx*wz,den).normalize();
            light=.52f+.48f*Math.max(0,n.dot(-.35f,-.72f,.6f)*Math.signum(n.z));
        }
        int minX=Math.max(0,(int)Math.min(a[0],Math.min(b[0],c[0]))),maxX=Math.min(w-1,(int)Math.max(a[0],Math.max(b[0],c[0])));
        int minY=Math.max(0,(int)Math.min(a[1],Math.min(b[1],c[1]))),maxY=Math.min(h-1,(int)Math.max(a[1],Math.max(b[1],c[1])));
        for(int y=minY;y<=maxY;y++)for(int x=minX;x<=maxX;x++){
            float dx=x+.5f-a[0],dy=y+.5f-a[1];
            float u=(dx*wy-dy*wx)/den,v=(dy*vx-dx*vy)/den,t=1-u-v;
            if(u<0||v<0||t<0)continue;
            int k=x+y*w;
            float depth=a[2]+u*vz+v*wz;
            if(depth<z[k])continue;
            if(!halo){z[k]=depth;gray[k]=(a[3]*t+b[3]*u+c[3]*v)*light;continue;}
            int tex=glow.getRGB((int)((a[5]*t+b[5]*u+c[5]*v)*glow.getWidth()),(int)((a[6]*t+b[6]*u+c[6]*v)*glow.getHeight()));
            float alpha=(tex>>>24)/255f*a[4];
            gray[k]+=(a[3]*(tex&255)-gray[k])*alpha;
        }
    }
    void emit(float x,float y,float depth,float tone,float alpha,float u,float v){
        var q=quad[corners++%4];
        q[0]=ox+x*scale;q[1]=oy-y*scale;q[2]=depth;q[3]=tone;q[4]=alpha;q[5]=u;q[6]=v;
        if(corners%4==0){triangle(quad[0],quad[1],quad[2],true);triangle(quad[0],quad[2],quad[3],true);}
    }
    BufferedImage frame(int width,int height,float age,boolean portrait,float yaw,float open){
        w=width*2;h=height*2;
        gray=new float[w*h];z=new float[w*h];Arrays.fill(z,-Float.MAX_VALUE);
        for(int k=0;k<w*h;k++)gray[k]=219+22f*(k/w)/h;
        var eye=portrait?new Vector3f(-.48f,.04f,1):new Vector3f(-.37f,.43f,1);
        var view=new Matrix4f().lookAt(eye.normalize().mul(300),new Vector3f(),new Vector3f(0,1,0));
        float look=portrait?-.08f:0,pitch=portrait?.08f:0;
        rig.pose(trail,yaw,age,look,pitch,false);
        float minX=999,maxX=-999,minY=999,maxY=-999;
        for(int j=0;j<rig.count();j++){
            var p=view.transformPosition(rig.frame(j).getTranslation(new Vector3f()));
            minX=Math.min(minX,p.x);maxX=Math.max(maxX,p.x);minY=Math.min(minY,p.y);maxY=Math.max(maxY,p.y);
        }
        scale=portrait?w/18f:Math.min(w/(maxX-minX+22),h/(maxY-minY+21));
        var aim=view.transformPosition(new Vector3f(-4.65f,5.6f,0));
        ox=w*.5f-scale*(portrait?aim.x:(minX+maxX)*.5f);
        oy=h*.5f+scale*(portrait?aim.y:(minY+maxY)*.5f);
        for(var g:data.groups()){
            var m=meshes.get(g.name());
            var pose=new Matrix4f(view);
            boolean face=Set.of("head","jaw","whiskers","mane","beard").contains(g.name());
            if(face)pose.translate(-4,5,0).rotateY(-look).rotateZ(pitch).translate(4,-5,0);
            else rig.mount(pose,g.name(),g.x(),g.y(),g.z(),age);
            if(g.name().equals("jaw")||g.name().equals("beard"))
                pose.translate(-5.7f,4.15f,0).rotateZ((float)Math.toRadians(-7+39*open)).translate(5.7f,-4.15f,0);
            lights.capture(g.name(),pose);
            short[] ids=g.name().equals("body")?rig.weights(2,m.vertices()):null;
            var vs=new float[m.vertices()][4];var p=new Vector3f();
            for(int i=0;i<m.vertices();i++){
                p.set(m.xyz()[i*3],m.xyz()[i*3+1],m.xyz()[i*3+2]);
                if(ids!=null)rig.skin(ids[i]).transformPosition(p);
                pose.transformPosition(p);
                vs[i][0]=ox+scale*p.x;vs[i][1]=oy-scale*p.y;vs[i][2]=p.z;vs[i][3]=m.rgba()[i]>>>24;
            }
            var q=m.corners();
            for(int i=0;i<q.length;i+=4){
                triangle(vs[q[i]],vs[q[i+1]],vs[q[i+2]],false);
                triangle(vs[q[i]],vs[q[i+2]],vs[q[i+3]],false);
            }
        }
        corners=0;lights.draw(rig,this::emit,age,open,1);
        var img=new BufferedImage(width,height,BufferedImage.TYPE_BYTE_GRAY);
        for(int y=0;y<height;y++)for(int x=0;x<width;x++){
            int k=2*(x+y*w);
            int val=(int)(.25f*(gray[k]+gray[k+1]+gray[k+w]+gray[k+w+1]));
            img.getRaster().setSample(x,y,0,val);
        }
        return img;
    }
    void run()throws Exception{
        Files.createDirectories(out);
        for(int i=0;i<=440;i++)trail.record(i,new Vec3(-i*1.5,0,0),90);
        ImageIO.write(frame(1350,910,440,true,90,1),"png",out.resolve("radiance.png").toFile());
        ImageIO.write(frame(1740,570,440,false,90,0),"png",out.resolve("flight.png").toFile());
        var writer=ImageIO.getImageWritersByFormatName("gif").next();
        try(var output=ImageIO.createImageOutputStream(out.resolve("flight.gif").toFile())){
            writer.setOutput(output);writer.prepareWriteSequence(null);
            Vec3 head=new Vec3(-660,0,0);
            for(int i=0;i<120;i++){
                float yaw=90;
                for(int j=0;j<2;j++){
                    int tick=i*2+j;
                    yaw=90+(float)(104*(.5-.5*Math.cos(Math.PI*Math.min(1,Math.max(0,(tick-32)/112.)))));
                    double a=Math.toRadians(yaw-90);
                    head=head.add(-1.5*Math.cos(a),0,-1.5*Math.sin(a));trail.record(441+tick,head,yaw);
                }
                var image=frame(960,420,442+i*2,false,yaw,0);
                var meta=writer.getDefaultImageMetadata(new ImageTypeSpecifier(image),writer.getDefaultWriteParam());
                String format=meta.getNativeMetadataFormatName();
                var root=(IIOMetadataNode)meta.getAsTree(format);
                ((IIOMetadataNode)root.getElementsByTagName("GraphicControlExtension").item(0)).setAttribute("delayTime","10");
                if(i==0){
                    var apps=new IIOMetadataNode("ApplicationExtensions");
                    var app=new IIOMetadataNode("ApplicationExtension");
                    app.setAttribute("applicationID","NETSCAPE");app.setAttribute("authenticationCode","2.0");
                    app.setUserObject(new byte[]{1,0,0});apps.appendChild(app);root.appendChild(apps);
                }
                meta.setFromTree(format,root);
                writer.writeToSequence(new IIOImage(image,null,meta),writer.getDefaultWriteParam());
                if(i==80)ImageIO.write(image,"png",out.resolve("turn.png").toFile());
            }
            writer.endWriteSequence();
        }finally{writer.dispose();}
    }
    public static void main(String[] args)throws Exception{new PanlongPreview().run();}
}
