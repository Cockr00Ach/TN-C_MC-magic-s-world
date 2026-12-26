package com.tnc.tnc.warrior.client;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Offline orthographic contact sheet, using the actual two mesh passes. */
public class PreviewWarriorHeaven extends PreviewWarriorQi {
    void scene(int kind,double age,String title){
        double pitch=kind==1?.095:kind==2?.36:.32, yaw=kind==1?.10:kind==2?.81:.27;
        double unit=kind==1?48:kind==2?(age<86?49:66):226,base=kind==1?755:kind==2?729:604;
        double shift=kind==1?9:kind==2?6:0;
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            double l=exp(-pow((x-600)/520.,2)-pow((y-410)/320.,2));
            int rgb=kind==2?((int)(18+38*l)<<16)|((int)(16+13*l)<<8)|(int)(25+18*l):
                    ((int)(7+7*l)<<16)|((int)(14+24*l)<<8)|(int)(27+36*l);
            image.setRGB(x,y,rgb);
        }
        var g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(151,187,211,18));
        int span=kind==0?6:18;
        for(int i=-span;i<=span;i++)for(int k=0;k<2;k++){
            double x1=k==0?i:-span,x2=k==0?i:span,z1=k==0?-span:i,z2=k==0?span:i;
            g.drawLine((int)(600+unit*(x1*cos(yaw)+z1*sin(yaw))),(int)(base-unit*sin(pitch)*(z1*cos(yaw)-x1*sin(yaw))),
                    (int)(600+unit*(x2*cos(yaw)+z2*sin(yaw))),(int)(base-unit*sin(pitch)*(z2*cos(yaw)-x2*sin(yaw))));
        }
        WarriorQiMesh.Output sink=(glow,p,rgb,a)->{
            double x=600+unit*(p.x()*cos(yaw)+(p.z()-shift)*sin(yaw));
            double y=base-unit*(p.y()*cos(pitch)+sin(pitch)*(p.z()*cos(yaw)-p.x()*sin(yaw)));
            (glow?light:body).add(new V(x,y,rgb>>16&255,rgb>>8&255,rgb&255,a));
        };
        if(kind==0)new WarriorQiMesh(sink,(x,z)->0,true,age,1,0xc9f5ff,0x3898df).draw(WarriorQiMesh.Form.CRESCENT,1);
        else{
            var mesh=new WarriorHeavenMesh(sink,age,true);
            if(kind==1)mesh.gate();else mesh.mountain();
        }
        pass(body,false);pass(light,true);
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,43));g.setColor(new Color(229,242,244));
        g.drawString(title,54,80);g.setColor(new Color(227,188,102));g.fillRect(56,104,66,4);
        g.dispose();
    }
    public static void main(String[] args)throws Exception {
        var draw=new PreviewWarriorHeaven();
        var page=new BufferedImage(1504,970,BufferedImage.TYPE_INT_RGB);
        var g=page.createGraphics();
        g.setColor(new Color(57,73,86));g.fillRect(0,0,1504,970);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        String[] names={"弯月剑气","一剑开天门","力劈华山 · 蓄势","力劈华山 · 斩落"};
        double[] times={4.6,85.7,82.2,88.4};
        for(int i=0;i<4;i++){
            draw.scene(min(i,2),times[i],names[i]);
            g.drawImage(draw.image,i%2*754,i/2*487,750,483,null);
        }
        g.dispose();ImageIO.write(page,"png",new File(args[0]));
    }
}
