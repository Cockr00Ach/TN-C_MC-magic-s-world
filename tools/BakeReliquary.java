import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;

// Run from the repository root with java tools/BakeReliquary.java
class BakeReliquary {
    // Deep pigment, enamel, luminous vein, aged metal.
    static final String[] schemes={
        "4c1410 c66b16 fff1a1 ffc973","180a26 782591 f36696 c7b1a7","361710 aa4621 ffb637 d2a358",
        "06182e 086fa4 54ffdb fece81","290505 c82a0a ffc742 af7954","230317 b20c34 ce76ff cb9171",
        "092333 15757b cbf39a dfb980","042124 008669 7fffe2 b7ddae","09162d 306696 7af6fc e0b570",
        "141122 50455f 9ddddf 9fa4ae","231d27 958b86 fff6e3 bfb7a8","120d16 716574 eda080 cabba6",
        "0e1019 566675 e2f2ff e9cd96","3c2111 b78844 fffbc7 fce09f","220511 8a102b ff9253 ba8b68","17000d 870c18 f64878 9e826a"};
    static Random rng=new Random(801);
    static Graphics2D g;
    static Color dark=new Color(0x0b090c),iron=new Color(0x29232a),metal,fire;
    static int id;
    static double clamp(double x){return Math.max(0,Math.min(1,x));}
    static Color mix(Color a,Color b,double t){
        double k=clamp(t);
        return new Color((int)(a.getRed()*(1-k)+b.getRed()*k),(int)(a.getGreen()*(1-k)+b.getGreen()*k),(int)(a.getBlue()*(1-k)+b.getBlue()*k));
    }
    static Path2D p(double... v){
        var a=new Path2D.Double();a.moveTo(v[0],v[1]);
        for(int j=2;j<v.length;j+=2)a.lineTo(v[j],v[j+1]);
        return a;
    }
    static void draw(Shape s,Paint c,double w){
        g.setPaint(c);
        if(w==0)g.fill(s);
        else{g.setStroke(new BasicStroke((float)w,1,1));g.draw(s);}
    }
    static void rim(Shape s,double w){
        draw(s,dark,w+4);draw(s,mix(metal,dark,.52),w+1);draw(s,metal,w);
    }
    static void leaf(double... a){
        var s=p(a);s.closePath();draw(s,dark,5);draw(s,iron,0);draw(s,metal,1.45);
        draw(p(a[0],a[1],a[2],a[3],a[4],a[5]),mix(metal,dark,.42),0);
    }
    static void gem(double x,double y,double r){
        leaf(x-r,y,x,y-r*1.3,x+r,y,x,y+r*1.3);
        draw(p(x-r*.6,y,x,y-r*.85,x+r*.6,y,x,y+r*.85),fire,0);
        draw(p(x-r*.6,y,x,y-r*.85,x,y),Color.WHITE,0);
    }
    static void ornaments(){
        // Coordinates run from the lip toward the spine. Mirror on both axes.
        draw(p(-48,0,-44,34,0,53,100,37,258,33,590,32,653,49,653,16,-2,16),dark,0);
        for(int i=0;i<3;i++){
            int y=17+i*7;
            rim(p(-22,y,652,y),i==0?2.6:1.4);
        }
        for(int i=0;i<27;i++){
            int x=i*24;
            draw(p(x,27,x+12,21,x+24,27,x+12,30,x,27),mix(metal,dark,.4),1.6);
            draw(new Ellipse2D.Double(x+10,24,3,3),metal,0);
        }
        for(int k=0;k<3;k++){
            int x=k*163;
            leaf(x-34,31,x,37,x+35,31,x+9,32,x,23,x-9,32);
            gem(x,30,4);
        }
        for(int k=0;k<5;k++){
            int x=18+k*31;
            switch(id){
                case 0,13 -> {
                    leaf(x,30,x+14,57-k*5,x+18,31,x+10,38);
                    rim(new Arc2D.Double(x-4,22,35,21,180,180,Arc2D.OPEN),1.8);
                }
                case 1,14,15 -> {
                    leaf(x-20,25,x+18,60-k*5,x+10,33,x+34,40-k*2,x+6,21);
                    rim(new Ellipse2D.Double(x,27,25,10),2.1);
                }
                case 2,4 -> leaf(x-12,26,x+5,55-4*k,x+24,44-k*2,x+10,24);
                case 3,9,12 -> {
                    var curl=new CubicCurve2D.Double(x-24,25,x+45,75-k*7,x+24,20,x+6,40);
                    rim(curl,3);
                    leaf(x,24,x+50,50-4*k,x+15,23,x+8,26);
                }
                case 5,11 -> leaf(x-18,21,x+30,59-5*k,x+19,37,x+48,43-k*2,x+7,21);
                default -> leaf(x-14,19,x+64,57-5*k,x+23,29,x+39,29,x+18,20);
            }
        }
        for(int k=0;k<3;k++){
            int x=640-k*36;
            leaf(x+10,31,x-13,51-k*6,x-67,33,x-23,36,x-16,26);
        }
        for(int k=0;k<2;k++){
            int x=12+k*20;
            rim(new CubicCurve2D.Double(-10,4,x,73,130,4,232,33),2.2);
        }
        leaf(-40,0,-15,49,32,19,10,21,-10,0);
        gem(-5,23,9);
    }
    static double wave(double x,double y){
        return Math.sin(x*.016+id+y*.08)+.52*Math.sin(x*.044-y*.26+id)+.31*Math.sin(x*.14+y*.29)+.14*Math.cos(x*.33-y*.74);
    }
    static void bake(BufferedImage frame,BufferedImage blood){
        String[] colors=schemes[id].split(" ");
        Color low=Color.decode("#"+colors[0]),mid=Color.decode("#"+colors[1]);
        fire=Color.decode("#"+colors[2]);metal=Color.decode("#"+colors[3]);
        for(int y=0;y<32;y++)for(int x=0;x<1304;x++){
            double t=y/31.,v=wave(x,y),light=.58+.18*v+.18*Math.sin(x*.009+id*3);
            double vein=Math.exp(-Math.abs(v+.38*Math.sin(x*.006)-.55)*9);
            double glitter=Math.pow(rng.nextDouble(),45);
            Color c=mix(low,mid,light+.2);
            c=mix(c,fire,.11+.24*Math.sin(t*Math.PI)+vein*.52+glitter*.65+.13*v);
            c=mix(c,low,.55*Math.pow(t,3)+.6*Math.exp(-t*16));
            if(y==2||y==29)c=mix(c,fire,.45);
            blood.setRGB(x,id*32+y,c.getRGB());
        }
        for(int sx:new int[]{1,-1})for(int sy:new int[]{1,-1}){
            g=frame.createGraphics();g.setClip(0,id*128,1536,128);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(sx==1?116:1420,id*128+64);g.scale(sx,sy);
            ornaments();g.dispose();
        }
        g=frame.createGraphics();g.translate(768,id*128+64);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        gem(0,35,12);gem(0,-24,7);g.dispose();
        for(int y=0;y<128;y++)for(int x=0;x<1536;x++){
            int sy=id*128+y,c=frame.getRGB(x,sy);if(c==0)continue;
            double spec=Math.pow(.5+.5*Math.sin(x*.051+y*.08+id),8);
            double lum=.68+.16*wave(x,y)+spec*.51+.2*Math.cos(y*1.46)+rng.nextGaussian()*.15;
            int out=c&0xff000000;
            for(int k=0;k<24;k+=8)out|=(int)Math.min(255,Math.max(0,((c>>k)&255)*lum))<<k;
            frame.setRGB(x,sy,out);
        }
    }
    public static void main(String[] args)throws Exception{
        var frame=new BufferedImage(1536,2048,2);var blood=new BufferedImage(1304,512,2);
        for(id=0;id<16;id++)bake(frame,blood);
        String root="src/main/resources/assets/tnc/textures/gui/boss_hud/";
        ImageIO.write(frame,"png",new File(root+"reliquary.png"));
        ImageIO.write(blood,"png",new File(root+"ichor.png"));
    }
}
