import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

class Artwork {
    static final Color ivory=new Color(255,246,217);
    static final Color gold=new Color(225,189,118);
    static final Color shadow=new Color(17,23,52);
    static Graphics2D draw(BufferedImage img) {
        var g=img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
        return g;
    }
    static Path2D diamond(double x,double y,double w,double h) {
        var p=new Path2D.Double();
        p.moveTo(x-w,y);p.lineTo(x,y-h);p.lineTo(x+w,y);p.lineTo(x,y+h);p.closePath();
        return p;
    }
    static Path2D star(double x,double y,double w,double h) {
        var p=new Path2D.Double();p.moveTo(x,y-h);
        p.quadTo(x+.09*w,y-.08*h,x+w,y);p.quadTo(x+.09*w,y+.08*h,x,y+h);
        p.quadTo(x-.09*w,y+.08*h,x-w,y);p.quadTo(x-.09*w,y-.08*h,x,y-h);
        return p;
    }
    static void save(BufferedImage img,String name)throws Exception {
        ImageIO.write(img,"png",new File("art/"+name+".png"));
    }
    static void icon(int size)throws Exception {
        var img=new BufferedImage(size,size,2);
        var g=draw(img);g.scale(size/64.,size/64.);g.translate(32,32);
        g.setPaint(new GradientPaint(0,-31,new Color(0x312864),0,31,new Color(0x0a0925)));
        g.fillRoundRect(-31,-31,62,62,19,19);
        var jewel=diamond(0,0,24,29);
        g.setPaint(new GradientPaint(-16,-20,new Color(0xfff6ba),17,17,new Color(0xc37b28)));
        g.fill(jewel);
        g.setPaint(new GradientPaint(0,-23,new Color(0xa567ff),0,23,new Color(0x2345c9)));
        g.fill(diamond(0,0,19,23));
        g.setColor(new Color(0x5835b8));g.fillPolygon(new int[]{0,19,0,-19},new int[]{-23,0,0,0},4);
        g.setColor(new Color(0xc58aff));g.fillPolygon(new int[]{0,-19,0},new int[]{-23,0,0},3);
        g.setColor(new Color(0x56cbff));g.fillPolygon(new int[]{0,19,0},new int[]{0,0,23},3);
        g.setColor(Color.WHITE);g.fill(star(0,0,17,20));g.fill(star(21,-20,7,9));
        save(img,"star"+size);
    }
    static void row(Graphics2D g,String title,boolean hover,Font font) {
        Color rim=hover?new Color(255,230,163):new Color(237,220,188,210);
        var glass=new Color(20,27,57,0);
        var core=hover?new Color(46,51,89,246):new Color(20,28,57,198);
        g.setPaint(new LinearGradientPaint(-166,0,166,0,new float[]{0,.25f,.5f,.75f,1},
            new Color[]{glass,core,core,core,glass}));
        g.fillRect(-166,-18,332,36);
        g.setPaint(new GradientPaint(0,-18,new Color(233,218,255,hover?80:30),0,8,new Color(125,120,180,0)));
        g.fillRoundRect(-108,-18,216,36,36,36);
        g.setStroke(new BasicStroke(.72f));
        for(int side:new int[]{-1,1}){
            var original=g.getTransform();g.scale(side,1);
            for(int dir:new int[]{-1,1}){
                g.scale(1,dir);
                var curve=new Path2D.Double();curve.moveTo(0,-18);
                curve.lineTo(91,-18);curve.curveTo(112,-18,109,9,133,3);
                curve.curveTo(140,1,149,-8,157,0);
                g.setColor(rim);g.draw(curve);
                var leaf=new Path2D.Double();leaf.moveTo(98,-18);
                leaf.curveTo(117,-17,117,-1,134,-5);leaf.quadTo(118,-4,114,-13);
                g.setStroke(new BasicStroke(.46f));g.draw(leaf);g.scale(1,dir);
            }
            g.setColor(rim);g.drawLine(153,0,181,0);
            g.fill(star(178,0,4,5));g.draw(diamond(137,0,16,8));
            g.setColor(hover?new Color(0x7d5ed7):new Color(0x53557e));g.fill(diamond(137,0,7,5));
            g.setColor(ivory);g.fill(star(137,0,6,5));
            g.setTransform(original);
        }
        g.setColor(rim);g.fill(diamond(0,-18,5,2));g.fill(diamond(0,18,5,2));
        var v=font.createGlyphVector(g.getFontRenderContext(),title);
        var bounds=v.getVisualBounds();
        Shape path=v.getOutline((float)-bounds.getCenterX(),(float)-bounds.getCenterY());
        g.setStroke(new BasicStroke(1.55f,1,1));g.setColor(new Color(7,10,29,205));g.draw(path);
        g.setPaint(new GradientPaint(0,-9,Color.WHITE,0,9,hover?new Color(0xffce75):ivory));g.fill(path);
    }
    public static void main(String[] args)throws Exception {
        icon(16);icon(32);
        String[] labels={"单人游戏","多人游戏","模组与资源包","选项…","退出游戏"};
        var font=Font.createFont(Font.TRUETYPE_FONT,new File("C:/Windows/Fonts/NotoSerifSC-VF.ttf")).deriveFont(Font.BOLD,19f);
        var img=new BufferedImage(384*3,48*10*3,2);
        for(int i=0;i<10;i++){
            var g=draw(img);g.scale(3,3);g.translate(192,24+48*i);
            row(g,labels[i%5],i>=5,font);g.dispose();
        }
        save(img,"rows");
        img=new BufferedImage(96,96,2);
        var g=draw(img);
        g.setPaint(new RadialGradientPaint(48,48,48,new float[]{0,.28f,1},
            new Color[]{Color.WHITE,new Color(255,230,157,126),new Color(255,224,182,0)}));
        g.fillRect(0,0,96,96);g.setColor(ivory);g.fill(star(48,48,35,48));
        save(img,"glint");
    }
}
