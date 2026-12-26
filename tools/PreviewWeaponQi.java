package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorWaveStyle;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Software proof of the in-game triangle stream. No game window or shader pack required. */
public final class PreviewWeaponQi extends PreviewWarriorQi {
    record Example(String name,String id,int colour,double yaw,double pitch,double scale,double baseline) {}
    static final Example[] EXAMPLES={
        new Example("长剑    云脊剑","cloudridge_jian",0x89bea3,.19,.16,197,698),
        new Example("轻刀    霜月太刀","frost_katana",0x62cfff,.07,.31,196,544),
        new Example("重剑    赤霄斩马刀","crimson_warblade",0xe86b39,-.21,.28,187,540),
        new Example("长刀    青龙偃月刀","crescent_guandao",0x8ab59c,.08,.28,200,541),
        new Example("战锤    雷纹铜锤","thunder_bronze_hammer",0xe5ba61,.12,.46,210,472),
        new Example("长枪    盘龙金枪","coiled_dragon_spear",0xe9be69,-1.04,.29,266,640),
        new Example("战戟    破天戟","sky_halberd",0x43cad5,.19,.24,223,665),
        new Example("战镰    蚀月玄镰","eclipse_scythe",0xcd7cc3,-.06,.19,202,627),
        new Example("弓箭    烬羽重弓","ember_bow",0xff8638,-.57,.56,286,269)
    };
    void render(Example e, double age,boolean rear){
        var pattern=WarriorWaveStyle.select(e.id,"");
        boolean arrow=pattern.style()==WarriorWaveStyle.BOW, spear=pattern.style()==WarriorWaveStyle.SPEAR;
        double yaw=rear?0:e.yaw,pitch=rear?.22:e.pitch, scale=e.scale;
        double mid=W*.5+(spear?-1.61:arrow?-1.14:0)*sin(-yaw)*scale;
        double base=e.baseline+(arrow&&rear?86:0);
        var g=image.createGraphics();
        g.setPaint(new RadialGradientPaint(W*.5f,H*.53f,709,new float[]{0,1},
                new Color[]{new Color(27,47,65),new Color(5,12,24)}));
        g.fillRect(0,0,W,H);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(145,191,221,12));
        for(int i=-11;i<=11;i++){
            int y=(int)(base+scale*(arrow?1:0)+i*scale*.32);
            g.drawLine(0,y,W,y);
            g.drawLine((int)(mid+i*scale*.86),0,(int)(mid+i*scale*.86+H*.33),H);
        }
        WarriorQiMesh mesh=new WarriorQiMesh((glow,p,rgb,a)->{
            double x=mid+scale*(p.x()*cos(yaw)+p.z()*sin(yaw));
            double y=base-scale*(p.y()*cos(pitch)+sin(pitch)*(p.z()*cos(yaw)-p.x()*sin(yaw)));
            (glow?light:body).add(new V(x,y,rgb>>16&255,rgb>>8&255,rgb&255,a));
        },null,true,age,arrow?.82:1,arrow?0xfff9ef:WarriorQiMesh.mix(e.colour,0xffffff,.62),e.colour);
        var form=spear||e.id.equals("cloudridge_jian")?WarriorQiMesh.Form.VERTICAL:
                e.id.equals("frost_katana")?WarriorQiMesh.Form.CRESCENT:WarriorQiMesh.Form.CUT;
        mesh.draw(form,1,pattern);
        pass(body,false);pass(light,true);
        g.setColor(new Color(225,233,238));g.setFont(new Font("Microsoft YaHei",Font.PLAIN,42));
        g.drawString(e.name,61,87);
        g.setColor(new Color(e.colour));g.fillRect(63,112,73,4);
        g.dispose();
    }
    public static void main(String[] args)throws Exception{
        var preview=new PreviewWeaponQi();
        var page=new BufferedImage(1628,1049,BufferedImage.TYPE_INT_RGB);
        var g=page.createGraphics();
        g.setColor(new Color(52,69,81));g.fillRect(0,0,page.getWidth(),page.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        for(int i=0;i<EXAMPLES.length;i++){
            preview.render(EXAMPLES[i],3.35,args.length>1);
            g.drawImage(preview.image,2+i%3*542,2+i/3*349,540,347,null);
        }
        g.dispose(); ImageIO.write(page,"png",new File(args[0]));
    }
}
