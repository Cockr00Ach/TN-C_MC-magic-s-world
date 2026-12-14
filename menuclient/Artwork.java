import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

class Artwork {
    static final Color ivory=new Color(255,246,217);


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
    static void flare(Graphics2D g,float x,float y,float radius,Color color) {
        g.setPaint(new RadialGradientPaint(x,y,radius,new float[]{0,.36f,1},
            new Color[]{color,new Color(color.getRed(),color.getGreen(),color.getBlue(),90),
                new Color(color.getRed(),color.getGreen(),color.getBlue(),0)}));
        g.fill(new Ellipse2D.Float(x-radius,y-radius,radius*2,radius*2));
    }
    static void row(Graphics2D g,String title,boolean hover,Font font,BufferedImage enamel) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setColor(new Color(7,9,30,108));
        g.fillRoundRect(-135,-17,270,38,32,32);
        // Use the transparent plate as the base layer of the widget.
        g.drawImage(enamel,-158,-20,158,20,0,257,enamel.getWidth(),475,null);
        if(hover) {
            g.setPaint(new GradientPaint(0,-13,new Color(75,158,255,115),0,12,new Color(129,64,237,84)));
            g.fillRoundRect(-118,-12,236,24,20,20);
            g.setPaint(new LinearGradientPaint(-120,0,120,0,new float[]{0,.5f,1},
                new Color[]{new Color(255,200,116,0),ivory,new Color(255,200,116,0)}));
            g.setStroke(new BasicStroke(1f));g.drawLine(-120,-18,120,-18);g.drawLine(-120,18,120,18);
        }
        var v=font.createGlyphVector(g.getFontRenderContext(),title);
        if(font.canDisplayUpTo(title)!=-1) throw new IllegalArgumentException(title);
        var lettering=new Path2D.Double();
        for(int i=0;i<v.getNumGlyphs();i++){
            var glyph=v.getGlyphOutline(i);
            var box=glyph.getBounds2D();
            var transform=AffineTransform.getTranslateInstance(i*1.35,0);
            // Keep the opening brush stroke tall and the trailing characters airy.
            transform.translate(box.getCenterX(),box.getCenterY());
            if(i==0) transform.scale(1.09,1.09);
            transform.translate(-box.getCenterX(),-box.getCenterY());
            lettering.append(transform.createTransformedShape(glyph),false);
        }
        var extent=lettering.getBounds2D();
        var fit=AffineTransform.getScaleInstance(Math.min(1,152/extent.getWidth()),20.6/extent.getHeight());
        var type=fit.createTransformedShape(lettering);
        var bounds=type.getBounds2D();
        for(int side:new int[]{-1,1}){
            var original=g.getTransform();g.scale(side,1);
            double start=bounds.getWidth()*.5+12;
            g.setPaint(new GradientPaint((float)start,0,hover?ivory:new Color(227,193,128,192),114,0,new Color(206,176,116,0)));
            g.setStroke(new BasicStroke(.62f));
            g.draw(new Line2D.Double(start,0,114,0));
            g.fill(star(start,0,3.5,3.5));
            g.draw(diamond(start+8,0,4,2));
            if(hover){
                flare(g,128,0,19,new Color(203,121,255,210));
                g.setColor(ivory);g.fill(star(128,0,4,6));
                g.fill(star(110,-10,2,3));
            }
            g.setTransform(original);
        }
        Shape path=AffineTransform.getTranslateInstance(-bounds.getCenterX(),-bounds.getCenterY())
                .createTransformedShape(type);
        var raised=(Graphics2D)g.create();
        raised.translate(.18,1.0);
        raised.setColor(new Color(0x05081e));raised.setStroke(new BasicStroke(1.6f,1,1));
        raised.draw(path);raised.fill(path);
        raised.translate(0,-.35);
        raised.setColor(new Color(0x9c571a));raised.setStroke(new BasicStroke(.62f,1,1));
        raised.draw(path);raised.fill(path);raised.dispose();
        g.setPaint(new LinearGradientPaint(0,-11,0,11,new float[]{0,.22f,.51f,.56f,.84f,1},
                new Color[]{new Color(0xffd07e),ivory,Color.WHITE,
                        new Color(hover?0xffe598:0xf0bb65),new Color(0xffe6a8),ivory}));
        g.setStroke(new BasicStroke(.28f,1,1));g.draw(path);g.fill(path);
    }
    public static void main(String[] args)throws Exception {
        var enamel=ImageIO.read(new File("art/enchanted.png"));
        icon(16);icon(32);
        String[] labels={"单人游戏","多人游戏","模组与资源包","选项","退出游戏"};
        var font=Font.createFont(Font.TRUETYPE_FONT,new File("C:/Windows/Fonts/STXINWEI.TTF")).deriveFont(Font.PLAIN,23f);
        var img=new BufferedImage(384*3,48*10*3,2);
        for(int i=0;i<10;i++){
            var g=draw(img);g.scale(3,3);g.translate(192,24+48*i);
            row(g,labels[i%5],i>=5,font,enamel);g.dispose();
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
