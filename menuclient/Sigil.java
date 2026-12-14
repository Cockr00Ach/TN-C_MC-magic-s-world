import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

class Sigil {
    static final Color gold = new Color(255,228,171);
    static final int[] colors = {0x44caff,0xff6538,0xab88ff,0x5effcd,0xffb546,0xfff4ad,0xda65ff};
    static Graphics2D canvas(BufferedImage image) {
        var g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(image.getWidth()/2.,image.getHeight()/2.);
        return g;
    }
    static void gem(Graphics2D g,int r,int color) {
        g.setPaint(new RadialGradientPaint(0,0,r*3,new float[]{0,1},
                new Color[]{new Color(color),new Color(color&0xffffff,true)}));
        g.fillOval(-3*r,-3*r,6*r,6*r);
        g.setColor(Color.WHITE);
        g.fillPolygon(new int[]{0,r/2,0,-r/2},new int[]{-r,0,r,0},4);
        g.setColor(new Color(color));
        g.fillPolygon(new int[]{0,r/2,0},new int[]{-r,0,r},3);
    }
    static void save(BufferedImage image,String file) throws Exception {
        ImageIO.write(image,"png",new File("art/"+file+".png"));
    }
    public static void main(String[] args) throws Exception {
        var bg=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
        var g=canvas(bg);
        g.setPaint(new RadialGradientPaint(0,-60,710,new float[]{0,.6f,1},
                new Color[]{new Color(0x344869),new Color(0x161c37),new Color(0x080d1f)}));
        g.fillRect(-640,-360,1280,720);
        var random=new Random(727);
        for(int i=0;i<640;i++) {
            int x=random.nextInt(1280)-640,y=random.nextInt(720)-360;
            g.setColor(new Color(220,233,255,random.nextInt(170)+35));
            g.fillOval(x,y,2,2);
            if(i%25==0){g.drawLine(x-2,y,x+2,y);g.drawLine(x,y-4,x,y+4);}
        }
        save(bg,"night");
        var seal=new BufferedImage(1089,729,BufferedImage.TYPE_INT_ARGB);
        g=canvas(seal);
        g.setPaint(new RadialGradientPaint(0,0,355,new float[]{0,.72f,1},new Color[]{
                new Color(7,13,36,220),new Color(12,18,45,184),new Color(12,18,45,0)}));
        g.fillOval(-355,-355,710,710);
        for(int r:new int[]{232,240,280,296}) {
            g.setColor(new Color(255,226,172,r==280?210:100));
            g.setStroke(new BasicStroke(r==280?2:1));
            g.drawOval(-r,-r,r*2,r*2);
        }
        for(int i=0;i<140;i++) {
            g.setColor(gold);
            g.drawLine(0,-274,0,i%5==0?-253:-269);
            if(i%20==0){
                g.translate(0,-280);
                g.drawPolygon(new int[]{0,19,0,-19},new int[]{-42,0,42,0},4);
                gem(g,28,colors[i/20]);
                g.translate(0,280);
            }
            g.rotate(Math.PI/70);
        }
        for(int sign:new int[]{-1,1}){
            g.setPaint(new GradientPaint(300*sign,0,gold,525*sign,0,new Color(255,226,172,0)));
            g.drawLine(300*sign,0,525*sign,0);
            g.translate(347*sign,0); gem(g,15,0xffeac0); g.translate(-347*sign,0);
        }
        g.setPaint(new GradientPaint(0,-90,new Color(0xfff7dd),0,52,new Color(0xeac88a)));
        g.setFont(new Font("Serif",Font.PLAIN,140));
        g.drawString("TN-C",-g.getFontMetrics().stringWidth("TN-C")/2,43);
        g.setFont(new Font("Serif",Font.PLAIN,23));
        String sub="O R I G I N    M I R A C L E";
        g.drawString(sub,-g.getFontMetrics().stringWidth(sub)/2,103);
        g.translate(0,-116); gem(g,36,0xffdf9e);
        save(seal,"seal");
        for(int size:new int[]{16,32}){
            var icon=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
            g=canvas(icon);g.scale(size/32.,size/32.);
            g.setColor(new Color(0x101939));g.fillOval(-16,-16,32,32);
            g.setColor(gold);g.drawOval(-13,-13,26,26);
            gem(g,12,0xffcf75);save(icon,"star"+size);
        }
    }
}
