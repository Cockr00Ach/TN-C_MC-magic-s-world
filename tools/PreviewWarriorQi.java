package com.tnc.tnc.warrior.client;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** CPU preview of the production vertex stream, with orthographic projection and no shader pack. */
public class PreviewWarriorQi {
    static final int W=1200,H=770;
    record V(double x,double y,double r,double g,double b,double a) {}
    final BufferedImage image=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
    final ArrayList<V> body=new ArrayList<>(),light=new ArrayList<>();

    void triangle(V a,V b,V c,boolean glow){
        double d=(b.y-c.y)*(a.x-c.x)+(c.x-b.x)*(a.y-c.y);
        if(abs(d)<1e-6)return;
        int l=max(0,(int)min(a.x,min(b.x,c.x))),r=min(W-1,(int)max(a.x,max(b.x,c.x)));
        int top=max(0,(int)min(a.y,min(b.y,c.y))),bottom=min(H-1,(int)max(a.y,max(b.y,c.y)));
        for(int y=top;y<=bottom;y++)for(int x=l;x<=r;x++){
            double i=((b.y-c.y)*(x-c.x)+(c.x-b.x)*(y-c.y))/d;
            double j=((c.y-a.y)*(x-c.x)+(a.x-c.x)*(y-c.y))/d,k=1-i-j;
            if(i<0||j<0||k<0)continue;
            double alpha=a.a*i+b.a*j+c.a*k, remain=glow?1:1-alpha;
            int old=image.getRGB(x,y);
            int red=(int)min(255,(old>>16&255)*remain+(i*a.r+j*b.r+k*c.r)*alpha);
            int green=(int)min(255,(old>>8&255)*remain+(i*a.g+j*b.g+k*c.g)*alpha);
            int blue=(int)min(255,(old&255)*remain+(i*a.b+j*b.b+k*c.b)*alpha);
            image.setRGB(x,y,red<<16|green<<8|blue);
        }
    }
    void pass(ArrayList<V> list,boolean glow){
        for(int i=0;i<list.size();i+=4){
            triangle(list.get(i),list.get(i+1),list.get(i+2),glow);
            triangle(list.get(i),list.get(i+2),list.get(i+3),glow);
        }
        list.clear();
    }
    void panel(WarriorQiMesh.Form form,double age,int col,int row,String label) {
        double size=switch(form){case VERTICAL->198;case SWEEP->252;case CUT,CRESCENT->267;case QUAKE->198;};
        double base=switch(form){case VERTICAL->685;case SWEEP->651;case CUT,CRESCENT->705;case QUAKE->458;};
        int mid=W/2;
        double pitch=form==WarriorQiMesh.Form.QUAKE?.39:form==WarriorQiMesh.Form.SWEEP?.32:.18;
        double yaw=form==WarriorQiMesh.Form.VERTICAL?.28:-.12;
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            double f=exp(-pow((x-mid)/480.,2)-pow((y-410)/360.,2));
            int rgb=((int)(9+11*f)<<16)|((int)(16+23*f)<<8)|(int)(27+31*f);
            image.setRGB(x,y,rgb);
        }
        var g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(151,187,211,18));
        for(int i=-8;i<=8;i++){
            for(int k=0;k<2;k++){
                double x1=k==0?i:-8, x2=k==0?i:8,z1=k==0?-8:i,z2=k==0?8:i;
                g.drawLine((int)(mid+size*(x1*cos(yaw)+z1*sin(yaw))),(int)(base-size*pitch*(z1*cos(yaw)-x1*sin(yaw))),
                        (int)(mid+size*(x2*cos(yaw)+z2*sin(yaw))),(int)(base-size*pitch*(z2*cos(yaw)-x2*sin(yaw))));
            }
        }
        var mesh=new WarriorQiMesh((glow,p,rgb,a)->{
            double x=mid+size*(p.x()*cos(yaw)+p.z()*sin(yaw));
            double y=base-size*(p.y()*cos(pitch)+sin(pitch)*(p.z()*cos(yaw)-p.x()*sin(yaw)));
            (glow?light:body).add(new V(x,y,rgb>>16&255,rgb>>8&255,rgb&255,a));
        },(x,z)->0,true,age,WarriorQiMesh.clamp((form.ticks-age)/(.72*form.ticks)),0xc9f5ff,0x3898df);
        mesh.draw(form,1); pass(body,false);pass(light,true);
        g.setFont(new Font("Microsoft YaHei",Font.PLAIN,33));g.setColor(new Color(216,235,240));
        g.drawString(label,54,78);g.setColor(new Color(222,181,98));g.fillRect(55,101,55,3);
        g.dispose();
    }
    public static void main(String[] args)throws Exception {
        var draw=new PreviewWarriorQi();
        var page=new BufferedImage(1508,974,BufferedImage.TYPE_INT_RGB);
        var g=page.createGraphics();
        g.setColor(new Color(57,73,86));g.fillRect(0,0,1508,974);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        String[] names={"一    立剑波","二    横波","三    剑气斩","四    碎地波"};
        double[] times={3.1,2.65,2.45,5.8};
        for(var form:WarriorQiMesh.Form.values()){
            if(form==WarriorQiMesh.Form.CRESCENT)continue;
            int i=form.ordinal(),col=i%2,row=i/2;
            draw.panel(form,times[i],col,row,names[i]);
            g.drawImage(draw.image,2+col*753,2+row*486,751,484,null);
        }
        g.dispose();ImageIO.write(page,"png",new File(args[0]));
    }
}
