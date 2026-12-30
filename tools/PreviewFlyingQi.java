package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorQiFlight;
import com.tnc.tnc.warrior.WarriorWaveStyle;
import static com.tnc.tnc.warrior.WarriorQiFlight.*;
import static com.tnc.tnc.warrior.client.WarriorQiMesh.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.IIOImage;
import javax.imageio.metadata.IIOMetadataNode;
import static java.lang.Math.*;

/** Uses the game's projectile vertices and trajectory equations in an orthographic view. */
public final class PreviewFlyingQi extends PreviewWarriorQi {
    record Panel(String label,String id,int color,double age,double range,double yaw,double pitch,double zoom,
                 WarriorQiFlight... flights){}
    static final Panel[] PANELS={
            new Panel("三剑齐飞","cloudridge_jian",0x47eacb,6.8,16,.47,.35,163,JIAN,SPLIT_LEFT,SPLIT_RIGHT),
            new Panel("回旋双刃","eclipse_scythe",0xbd79ff,8.8,18,-.38,.44,140,RETURN_LEFT,RETURN_RIGHT),
            new Panel("三线贯穿","coiled_dragon_spear",0xffac36,6.3,16,.82,.39,210,PIN_LEFT,PIN_RIGHT),
            new Panel("交叉飞刃","crescent_guandao",0x36df96,4.05,14,-.43,.32,180,CROSS_LEFT,CROSS_RIGHT),
            new Panel("剑羽合击","dragon_sword",0xff6952,8.8,12,.21,.38,166,FEATHER_LEFT,FEATHER_RIGHT),
            new Panel("弯月分锋","mythic_zhulong",0x78adff,6.7,16,-.28,.42,187,SPLIT_LEFT,SPLIT_RIGHT)
    };
    static P point(WarriorQiFlight f,double t,double range){
        var p=f.at(max(0,t),range);
        return new P(p.side(),p.up(),p.forward());
    }
    static P unit(P p){return p.mul(1/sqrt(p.x()*p.x()+p.y()*p.y()+p.z()*p.z()));}
    void panel(Panel panel,int index,boolean motion){
        var g=image.createGraphics();
        g.setPaint(new RadialGradientPaint(W*.54f,H*.57f,728,new float[]{0,1},
                new Color[]{new Color(23,42,61),new Color(5,10,21)}));
        g.fillRect(0,0,W,H);
        var style=WarriorWaveStyle.select(panel.id,"");
        double yaw=panel.yaw,pitch=panel.pitch,zoom=panel.zoom;
        int edge=panel.color,core=mix(edge,0xffffff,.62);
        double center=point(panel.flights[0],panel.age,panel.range).z()-(index==2?1.5:.86);
        double midZ=motion?.57*center+.43*(index==1?3.0:4.6):center;
        double midY=index==4?.69:index==1?.45:0;
        Output sink=(glow,p,rgb,alpha)->{
            double z=p.z()-midZ;
            double x=W*.5+zoom*(p.x()*cos(yaw)+z*sin(yaw));
            double y=H*.56-zoom*((p.y()-midY)*cos(pitch)+sin(pitch)*(z*cos(yaw)-p.x()*sin(yaw)));
            (glow?light:body).add(new V(x,y,rgb>>16&255,rgb>>8&255,rgb&255,alpha));
        };
        for(var f:panel.flights){
            double tick=min(panel.range,panel.age*(f==JIAN?1.16/.91:1));
            P pos=point(f,tick,panel.range);
            P dir=unit(point(f,tick+.25,panel.range).add(point(f,tick-.25,panel.range).mul(-1)));
            P side=unit(new P(dir.z(),0,-dir.x()));
            P up=new P(-side.x()*dir.y(),hypot(dir.z(),dir.x()),-side.z()*dir.y());
            double scale=(f==JIAN?1.18:f.returning()?1:.81)*(.25+.75*ease(tick/1.75));
            double fade=clamp((panel.range-tick)/1.35);
            var shape=new WarriorQiMesh((glow,p,rgb,a)->sink.vertex(glow,pos.add(side.mul(p.x()*scale))
                    .add(up.mul(p.y()*scale)).add(dir.mul(p.z()*scale)),rgb,a),null,true,tick,fade,core,edge);
            new WarriorFlyingQi(shape,true,tick,core,edge,style,f.hand).draw(f);
            var m=new WarriorQiMesh(sink,null,true,tick,fade,core,edge);
            P last=null,w=null;
            for(int j=0;j<=20;j++){
                double u=j/20.,t=tick-min(tick,f.returning()?6:4.5)*u;
                P p=point(f,t,panel.range);
                double k=(1-u)*(f==JIAN?.16:.11),theta=t*.64+u*.58;
                P v=new P(cos(theta)*k,(.83+.33*sin(theta))*k,0);
                if(j>0) {
                    m.band(false,last.add(w),p.add(v),p.add(v.mul(-1)),last.add(w.mul(-1)),core,edge,.57,.1,1.05-u,1-u);
                    m.stroke(last,p,w.mul(.17),v.mul(.17),core,.75*(1-u));
                    m.stroke(last.add(w.mul(1.8)),p.add(v.mul(1.8)),w.mul(.065),v.mul(.065),edge,.79*(1-u));
                }
                last=p;w=v;
            }
        }
        if(index==2 || index==5){
            double scale=index==2?1:1.04;
            var m=new WarriorQiMesh((glow,p,rgb,a)->sink.vertex(glow,p.mul(scale)
                    .offset(0,-1.1,panel.age+(index==5?.7:0)),rgb,a),null,true,panel.age,1,core,edge);
            m.draw(index==2?Form.VERTICAL:Form.CRESCENT,1,style);
        }
        pass(body,false);pass(light,true);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(edge));g.fillRect(54,58,6,45);
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,46));g.setColor(new Color(230,239,245));
        g.drawString(panel.label,85,97);
        g.dispose();
    }

    void movie(File target)throws Exception {
        var writer=ImageIO.getImageWritersByFormatName("gif").next();
        try(var stream=ImageIO.createImageOutputStream(target)){
            writer.setOutput(stream);
            writer.prepareWriteSequence(null);
            for(int frame=0;frame<48;frame++){
                var canvas=new BufferedImage(1004,646,BufferedImage.TYPE_INT_RGB);
                var g=canvas.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int cell=0;
                for(int i:new int[]{0,1,3,4}){
                    Panel p=PANELS[i];
                    double time=max(.02,min(.999,frame/44.))*p.range;
                    panel(new Panel(p.label,p.id,p.color,time,p.range,i==0?.32:i==1?-.17:-.19,
                            .38,i==1?131:149,p.flights),i,true);
                    g.drawImage(image,(cell%2)*503,(cell/2)*324,501,322,null);
                    cell++;
                }
                g.dispose();
                var meta=writer.getDefaultImageMetadata(new ImageTypeSpecifier(canvas),null);
                var name=meta.getNativeMetadataFormatName();
                var tree=(IIOMetadataNode)meta.getAsTree(name);
                var control=(IIOMetadataNode)tree.getElementsByTagName("GraphicControlExtension").item(0);
                control.setAttribute("delayTime","5");
                if(frame==0){
                    var apps=new IIOMetadataNode("ApplicationExtensions");
                    var loop=new IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID","NETSCAPE");
                    loop.setAttribute("authenticationCode","2.0");
                    loop.setUserObject(new byte[]{1,0,0});
                    apps.appendChild(loop);tree.appendChild(apps);
                }
                meta.setFromTree(name,tree);
                writer.writeToSequence(new IIOImage(canvas,null,meta),null);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }
    public static void main(String[] args)throws Exception{
        var preview=new PreviewFlyingQi();
        var sheet=new BufferedImage(1568,1514,BufferedImage.TYPE_INT_RGB);
        var g=sheet.createGraphics();
        g.setColor(new Color(39,55,71));g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        for(int i=0;i<PANELS.length;i++){
            preview.panel(PANELS[i],i,false);
            g.drawImage(preview.image,2+i%2*783,2+i/2*504,780,501,null);
        }
        g.dispose();ImageIO.write(sheet,"png",new File(args[0]));
        if(args.length>1)preview.movie(new File(args[1]));
    }
}
