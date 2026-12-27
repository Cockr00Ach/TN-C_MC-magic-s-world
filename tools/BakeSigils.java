import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** Bake at four times the intended interface size. */
class BakeSigils {
    static Graphics2D g;
    static Color trim,light;
    static final Color black=new Color(0x100c13);
    static void stroke(Shape s, Paint c, float w) {
        g.setPaint(c);
        g.setStroke(new BasicStroke(w,1,1));
        g.draw(s);
    }
    static void shape(int... points){
        Path2D p=new Path2D.Double();
        p.moveTo(points[0],points[1]);
        for(int j=2;j<points.length;j+=2)p.lineTo(points[j],points[j+1]);
        p.closePath();
        stroke(p,black,6);
        g.setPaint(new GradientPaint(-9,-27,light,12,17,trim.darker().darker(),true));
        g.fill(p);stroke(p,trim,1.7f);
    }
    static void gem(int x,int y,int r){
        shape(x-r,y,x,y-r*3/2,x+r,y,x,y+r*3/2);
        g.setColor(Color.WHITE);g.fillOval(x-r/2,y-r/2,Math.max(2,r/2),Math.max(2,r/2));
    }
    static void render(int slot){
        int type=slot<6?slot:6+(slot-6)%7,rank=slot<6?0:(slot-6)/7;
        trim=new Color(new int[]{0xba8861,0xb9d5da,0xc69bea,0xffcf6d}[rank]);
        light=new Color(new int[]{0xe882fd,0x8ea3ff,0xe94885,0xfdf4d5,0xffb844,0x84f2ff,0xc9edff,0xff6548,0xf8ba58,0x80ffdd,0xf38982,0xcd75ff,0xbfed91}[type]);
        g.setPaint(new RadialGradientPaint(0,0,55,new float[]{0,.75f,1},new Color[]{light.darker().darker().darker(),black,trim.darker()}));
        g.fillOval(-54,-54,108,108);
        for(int r:new int[]{45,49,54})stroke(new Ellipse2D.Double(-r,-r,2*r,2*r),r==49?black:trim,r==54?3:1);
        for(int n=0;n<24;n++){
            if(n%6==0)gem(0,-50,8);
            else if(n%3==0)shape(-3,-50,0,-57-rank*2,3,-50,0,-46);
            else stroke(new Line2D.Double(0,-47,0,-51),trim,2);
            g.rotate(Math.PI/12);
        }
        switch(type){
            case 0 -> {
                shape(-35,28,-25,-8,0,-38,25,-8,35,28,0,14);
                g.setColor(black);g.fillOval(-19,-15,38,40);
                for(int s:new int[]{-1,1})stroke(new Line2D.Double(s*4,5,s*13,1),light,4);
                gem(0,-21,6);
            }
            case 1 -> {
                g.setColor(light);g.fillOval(-32,-32,64,64);g.setColor(black);g.fillOval(-20,-32,56,56);
                gem(5,5,10);gem(22,-18,4);
            }
            case 2 -> {
                for(int k=0;k<9;k++){shape(-8,-10,-29,-23,-4,-34,6,-21);g.rotate(2*Math.PI/9);}
                gem(0,0,8);
            }
            case 3 -> {
                shape(-30,31,-24,9,-13,1,-2,11,-11,25);
                shape(-17,1,21,-35,31,-29,-2,12);
                stroke(new QuadCurve2D.Double(-30,32,14,24,29,7),light,3);
            }
            case 4 -> {
                for(int x:new int[]{-21,21})shape(x-10,27,x-10,-15,x,-33,x+10,-15,x+10,27);
                gem(0,1,10);
            }
            case 5 -> {
                for(int j=0;j<6;j++){shape(-10,-21,1,-36,10,-20,0,-9);g.rotate(Math.PI/3);}
                gem(0,0,9);
            }
            default -> {
                g.rotate(.58);
                stroke(new Line2D.Double(0,-21,0,36),trim,5);
                switch(type){
                    case 6,7 -> {
                        int w=type==6?6:12;
                        shape(-w,11,-w,-20,0,-37,w,-20,w,11);
                        stroke(new Line2D.Double(0,-25,0,9),black,2);
                        shape(-21,8,0,12,21,8,15,17,-15,17);gem(0,15,5);
                    }
                    case 8 -> shape(-29,-29,-10,-22,10,-22,25,-29,27,-4,0,-8,-29,-4);
                    case 9 -> {shape(0,-40,11,-9,0,0,-11,-9);shape(-3,-4,-21,20,-8,14);}
                    case 10 -> {shape(0,-39,7,-15,0,-4,-7,-15);shape(9,-28,25,-14,14,8,10,-6,-6,-9);}
                    case 11 -> shape(-16,-21,8,-31,26,-23,34,6,15,-13,-8,-13);
                    case 12 -> {
                        stroke(new Arc2D.Double(-25,-36,45,72,-90,180,Arc2D.OPEN),trim,5);
                        stroke(new Line2D.Double(-30,0,29,0),light,3);
                        shape(32,0,20,-6,20,6);
                    }
                }
            }
        }
    }
    public static void main(String[] args)throws Exception{
        BufferedImage im=new BufferedImage(1024,640,2);
        for(int i=0;i<34;i++){
            g=im.createGraphics();g.translate(i%8*128+64,i/8*128+64);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            render(i);g.dispose();
        }
        ImageIO.write(im,"png",new File("src/main/resources/assets/tnc/textures/gui/boss_hud/sigils.png"));
    }
}
