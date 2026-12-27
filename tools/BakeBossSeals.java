import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Bake the sixteen end seals at 4x GUI scale. Run with JDK 17 from the repository root. */
class BakeBossSeals {
    static Graphics2D g;
    static final int[] hues={0xffc958,0xb777fc,0xdca351,0x41d8e7,0xff7435,0xf65295,0x8ac9ad,0x59e3b0,0x89d6eb,0x929dae,0xf5efe3,0xbbc6cc,0xe3ecf4,0xffe3a3,0xd73541,0xff334e};
    static final Color black=new Color(0x191317);
    static Color accent;
    static GradientPaint gold;
    static void draw(Shape s, Paint c,double w){
        g.setPaint(c);
        if(w==0)g.fill(s);
        else {g.setStroke(new BasicStroke((float)w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(s);}
    }
    static Path2D path(double... p){
        var a=new Path2D.Double();a.moveTo(p[0],p[1]);
        for(int i=2;i<p.length;i+=2)a.lineTo(p[i],p[i+1]);
        return a;
    }
    static void blade(double... p){
        var s=path(p);s.closePath();draw(s,black,1.35);draw(s,gold,0);
    }
    static void ring(double x,double y,double r){
        var s=new Ellipse2D.Double(x-r,y-r,r*2,r*2);
        draw(s,black,1.9);draw(s,gold,.83);
    }
    static void jewel(double x,double y,double r){
        blade(x-r,y,x,y-r*1.5,x+r,y,x,y+r*1.5);
        draw(path(x-r*.67,y,x,y-r,x+r*.67,y,x,y+r),accent,0);
        draw(path(x-r*.45,y,x,y-r,x,y+.28),Color.WHITE,0);
    }
    static void seal(int id){
        accent=new Color(hues[id]);
        boolean ink=id>=9&&id<=12;
        int high=switch(id){
            case 1,14,15 -> 0xaba1ab;
            case 5,4 -> 0xc38465;
            case 6,7,8 -> 0xb3bfb7;
            default -> ink?0xdedbd4:0xe0b66b;
        };
        int low=switch(id){
            case 1,14,15 -> 0x261a29;
            case 5,4 -> 0x411d1d;
            case 6,7,8 -> 0x233942;
            default -> ink?0x34343d:0x593416;
        };
        gold=new GradientPaint(-2,-5,new Color(high),1,1,new Color(low),true);
        blade(-29,-4,-7,-5,0,-2,12,0,0,2,-7,5,-29,4,-6,3,-3,0,-6,-3);
        switch(id){
            case 0,13,15 -> {
                int n=id==0?16:id==13?8:12;
                for(int k=0;k<n;k++){
                    int r=k%2==0?14:10;
                    if(id==15)blade(-2,-6,4,-r,2,-6);
                    else blade(-1.4,-6,0,-r,1.4,-6);
                    g.rotate(2*Math.PI/n);
                }
                draw(new Ellipse2D.Double(-7,-7,14,14),black,0);
                ring(0,0,7);ring(0,0,4.8);
                if(id==13){blade(0,-11,1,-1,5,0,1,1,0,11,-1,1,-5,0,-1,-1);}
                if(id==15)draw(new Ellipse2D.Double(-5,-5,10,10),accent.darker(),0);
                jewel(0,0,3);
            }
            case 1 -> {
                for(int sign:new int[]{1,-1}){
                    g.scale(1,sign);
                    blade(-14,-3,-6,-8,-3,-14,-1,-8,6,-10,2,-4,-3,-2);
                    for(int k=0;k<3;k++)ring(5+k*3,-3-k*2,1.9);
                    g.scale(1,sign);
                }
                blade(-8,0,0,-4,11,0,0,4);jewel(0,0,3);
            }
            case 2 -> {
                for(int i=-2;i<=2;i++){
                    int x=i*4,h=12-Math.abs(i)*3;
                    blade(x-2,5,x-2,-h+3,x+1,-h,x+2,4,x,8);
                    draw(path(x,-h+4,x,4),black,.7);
                }
                jewel(0,0,4);
            }
            case 3 -> {
                for(int i=0;i<3;i++){
                    var c=new CubicCurve2D.Double(-24,4+i,-2,14+i,16,-13+i,1,-8+i);
                    draw(c,black,2.6);draw(c,gold,1.35);
                }
                blade(-14,-4,-8,-12,-9,-6,0,-3,8,-12,6,-3,13,-6,4,2);
                jewel(0,0,3.7);
            }
            case 4 -> {
                for(int k=0;k<7;k++){blade(-5,-5,-8,-13,-1,-8,1,-4);g.rotate(Math.PI*2/7);}
                ring(0,0,7);jewel(0,0,5);
            }
            case 5 -> {
                blade(-15,8,-3,-4,-6,-6,9,-14,1,-4,5,-3,-9,14,-4,4);
                blade(-12,-10,-2,-4,6,6,13,8,2,7);
                draw(path(6,-12,-3,-5,1,-3,-8,10),accent,1.4);jewel(0,0,3);
            }
            case 6 -> {
                for(int k=0;k<3;k++)blade(-12,-6+k*4,2,-7+k*4,13,-12+k*6,4,-4+k*4,-7,-3+k*4);
                blade(-5,-10,-2,-10,-6,11,-7,13);jewel(-3,0,3);
            }
            case 7,10 -> {
                for(int i=0;i<6;i++){
                    double x=-15+i*3.4,y=5-i*1.4;
                    blade(x,y,x+2,y-4,x+9,y-(id==7?12:8),x+5,y-2);
                }
                blade(-17,8,-5,1,12,-9,0,1);
                if(id==10){accent=new Color(0xc62a20);blade(-4,3,0,5,9,12,0,9);}
                jewel(0,0,2.8);
            }
            case 8 -> {
                blade(-12,-10,2,0,10,12,-2,2);
                blade(-10,12,1,-5,3,-3,12,-13,6,-2,4,-1);
                blade(-13,0,-6,-6,0,-4,7,-6,4,4,0,10,-5,4);
                jewel(0,0,4.1);
            }
            case 9,12 -> {
                for(int i=0;i<3;i++){
                    var arc=new Arc2D.Double(-9+i,-9+i,18-2*i,18-2*i,20+i*54,245,Arc2D.OPEN);
                    draw(arc,black,2.8);draw(arc,gold,1.4);
                }
                if(id==12)for(int k=0;k<9;k++){blade(-2,-8,6,-14,1,-8);g.rotate(2*Math.PI/9);}
                else blade(-10,2,-3,-1,12,-6,4,1,10,4,-2,3);
                jewel(0,0,3.6);
            }
            case 11 -> {
                for(int i=-1;i<=1;i++){
                    int x=i*5;
                    blade(x-6,11,x-1,-4,x+7,-11,x+2,-2);
                    draw(path(x-4,8,x,-3),accent,.85);
                }
            }
            case 14 -> {
                for(int i=-1;i<=1;i++){
                    int x=i*6,y=i==0?7:1;
                    blade(x,y-12,x+3,y-3,x,y+2,x-3,y-3);
                    jewel(x,y-2,2);
                }
                ring(0,-3,8);
            }
        }
    }
    public static void main(String[] args)throws Exception{
        var atlas=new BufferedImage(256,2048,2);
        for(int i=0;i<16;i++){
            g=atlas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(160,i*128+64);g.scale(4,4);seal(i);g.dispose();
        }
        Random r=new Random(315);
        for(int y=0;y<2048;y++)for(int x=0;x<256;x++){
            int v=atlas.getRGB(x,y);if(v==0)continue;
            int n=(int)(r.nextGaussian()*13),out=v&0xff000000;
            for(int k=0;k<24;k+=8)out|=Math.min(255,Math.max(0,((v>>k)&255)+n))<<k;
            atlas.setRGB(x,y,out);
        }
        ImageIO.write(atlas,"png",new File("src/main/resources/assets/tnc/textures/gui/boss_hud/relics.png"));
    }
}
