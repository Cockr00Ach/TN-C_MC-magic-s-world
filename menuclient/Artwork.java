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
        g.setPaint(new GradientPaint(0,-31,new Color(0x57baff),0,31,new Color(0x173a93)));
        g.fillRoundRect(-31,-31,62,62,19,19);
        var jewel=diamond(0,0,24,29);
        g.setPaint(new GradientPaint(-16,-20,new Color(0xfff6ba),17,17,new Color(0xc37b28)));
        g.fill(jewel);
        g.setPaint(new GradientPaint(0,-23,new Color(0xffdf94),0,23,new Color(0x31556b)));
        g.fill(diamond(0,0,19,23));
        g.setColor(new Color(0xe54b44));g.fillPolygon(new int[]{0,19,0,-19},new int[]{-23,0,0,0},4);
        g.setColor(new Color(0xffe1a3));g.fillPolygon(new int[]{0,-19,0},new int[]{-23,0,0},3);
        g.setColor(new Color(0x49aaff));g.fillPolygon(new int[]{0,19,0},new int[]{0,0,23},3);
        g.setColor(Color.WHITE);g.fill(star(0,0,17,20));g.fill(star(21,-20,7,9));
        save(img,"star"+size);
    }
    static void flare(Graphics2D g,float x,float y,float radius,Color color) {
        g.setPaint(new RadialGradientPaint(x,y,radius,new float[]{0,.36f,1},
            new Color[]{color,new Color(color.getRed(),color.getGreen(),color.getBlue(),90),
                new Color(color.getRed(),color.getGreen(),color.getBlue(),0)}));
        g.fill(new Ellipse2D.Float(x-radius,y-radius,radius*2,radius*2));
    }
    static void row(Graphics2D g,String title,boolean hover,Font font) {
        var plate=new Path2D.Double();
        plate.moveTo(-152,0);plate.lineTo(-126,-8);plate.quadTo(-118,-10,-112,-18);
        plate.lineTo(112,-18);plate.quadTo(118,-10,126,-8);plate.lineTo(152,0);
        plate.lineTo(126,8);plate.quadTo(118,10,112,18);plate.lineTo(-112,18);
        plate.quadTo(-118,10,-126,8);plate.closePath();
        Color brass=new Color(hover?0xffdb68:0xe5ac40);
        Color edge=new Color(hover?0xfffbdc:0xfff6d4);
        g.setColor(new Color(21,66,147,195));g.setStroke(new BasicStroke(2.4f,1,1));
        g.draw(plate);
        g.setPaint(new LinearGradientPaint(0,-18,0,18,new float[]{0,.12f,.54f,1},
                hover?new Color[]{new Color(0x65cbff),new Color(0x318ee6),new Color(0x2254b2),new Color(0x143685)}
                     :new Color[]{new Color(255,255,255,255),new Color(255,254,246,251),
                                  new Color(242,250,255,244),new Color(183,219,255,248)}));
        g.fill(plate);
        g.setPaint(new LinearGradientPaint(0,-18,0,18,new float[]{0,.38f,.65f,1},
                new Color[]{edge,brass,new Color(0xbf7d22),brass}));
        g.setStroke(new BasicStroke(hover?1.2f:.82f,1,1));g.draw(plate);
        for(int sign:new int[]{-1,1}){
            var h=(Graphics2D)g.create();
            h.scale(sign,1);h.setStroke(new BasicStroke(.56f,1,1));
            for(int dy:new int[]{1,-1}){
                var line=(Graphics2D)h.create();
                line.scale(1,dy);
                line.setPaint(new GradientPaint(0,0,new Color(224,168,75,0),112,0,brass));
                var tracery=new Path2D.Double();
                tracery.moveTo(0,15.5);tracery.lineTo(110,15.5);
                tracery.quadTo(116,7,123,6);tracery.lineTo(143,0);
                tracery.moveTo(90,15.5);tracery.quadTo(109,14,117,5);
                tracery.quadTo(112,10,109,7);tracery.quadTo(107,4,111,4);
                line.draw(tracery);
                line.setColor(brass);line.fill(diamond(112,18,3,1.55));line.dispose();
            }
            var wing=new Path2D.Double();
            wing.moveTo(130,-3);wing.quadTo(151,-4,164,-14);
            wing.quadTo(161,-6,152,-3);wing.lineTo(159,-4);
            wing.quadTo(154,2,145,2);wing.lineTo(151,4);
            wing.quadTo(142,8,130,4);wing.closePath();
            h.setPaint(new GradientPaint(0,-9,Color.WHITE,0,6,new Color(0x9ddcff)));
            h.fill(wing);h.setColor(brass);h.draw(wing);
            h.setColor(new Color(0xdc384a));
            h.fillPolygon(new int[]{131,153,147,149,130},new int[]{1,9,10,15,4},5);
            h.setColor(edge);h.fill(star(168,-4,3,5));
            h.setColor(new Color(hover?0xe74244:0x2366ca));h.fill(diamond(127,0,11,10));
            h.setColor(edge);h.draw(diamond(127,0,11,10));
            h.setColor(brass);h.draw(diamond(127,0,8,7));
            if(hover)flare(h,127,0,19,new Color(255,195,89,235));
            h.setColor(hover?Color.WHITE:ivory);h.fill(star(127,0,6,8));
            h.dispose();
        }
        if(font.canDisplayUpTo(title)!=-1) throw new IllegalArgumentException(title);
        var run=font.createGlyphVector(g.getFontRenderContext(),title);
        var word=new Path2D.Double();
        for(int i=0;i<run.getNumGlyphs();i++){
            var tr=AffineTransform.getTranslateInstance(i*.85,0);
            word.append(tr.createTransformedShape(run.getGlyphOutline(i)),false);
        }
        var bounds=word.getBounds2D();
        var path=AffineTransform.getTranslateInstance(-bounds.getCenterX(),-bounds.getCenterY())
                .createTransformedShape(word);
        g.translate(0,.9);
        g.setStroke(new BasicStroke(1.2f,1,1));g.setColor(hover?new Color(0x142d65):Color.WHITE);
        g.draw(path);g.fill(path);g.translate(0,-.9);
        var light=hover?new Color(0xffedbd):new Color(0x163581);
        g.setPaint(new LinearGradientPaint(0,-10,0,10,new float[]{0,.37f,.77f,1},
                new Color[]{light,hover?Color.WHITE:new Color(0x194d98),hover?new Color(0xffdf88):new Color(0x102e66),light}));
        g.setStroke(new BasicStroke(.46f,1,1));g.draw(path);g.fill(path);
    }
    // The order matches the grimoire in book.py.
    static void sigil(Graphics2D g,int i) {
        g.setStroke(new BasicStroke(1.28f,1,1));
        var p=new Path2D.Double();
        switch(i) {
            case 0 -> {
                p.moveTo(0,-7);p.curveTo(-15,10,15,10,0,-7);g.draw(p);
                g.draw(new Arc2D.Double(-2.4,-.3,5,4,180,77,Arc2D.OPEN));
            }
            case 1 -> {
                p.moveTo(-1,-7);p.curveTo(3,-2,-10,0,-2,6);p.lineTo(0,1);
                p.lineTo(2,6);p.curveTo(8,3,4,-4,-1,-7);g.draw(p);
            }
            case 2 -> g.fillPolygon(new int[]{3,-5,-1,-3,5,1},new int[]{-8,1,1,8,-1,-1},6);
            case 3 -> {
                for(int k=0;k<3;k++){g.draw(new Arc2D.Double(-5.6,-4.5,11.2,7.4,-8,158,Arc2D.OPEN));g.rotate(Math.PI*2/3);}
            }
            case 4 -> {
                g.drawPolygon(new int[]{0,-6,6},new int[]{-6,5,5},3);
                g.drawLine(-5,1,5,1);
            }
            case 5 -> {
                g.fillOval(-3,-3,6,6);
                for(int k=0;k<8;k++){g.drawLine(0,-5,0,-7);g.rotate(Math.PI/4);}
            }
            case 6 -> {
                var moon=new Area(new Ellipse2D.Double(-5.7,-5.7,11.4,11.4));
                moon.subtract(new Area(new Ellipse2D.Double(-2.1,-7.5,10.6,10.6)));
                g.fill(moon);g.fill(star(3,-2,2,3));
            }
        }
    }
    static void elements()throws Exception{
        int[] colors={0x63deff,0xff8852,0xb8a2ff,0x71ffcf,0xffbd65,0xffefab,0xe798ff};
        var img=new BufferedImage(7*160,320,2);
        for(int i=0;i<7;i++)for(int j=0;j<2;j++){
            var h=draw(img);h.translate(80+i*160,80+j*160);h.scale(4,4);
            var c=new Color(colors[i]);
            if(j==0){
                h.setStroke(new BasicStroke(.7f));h.setColor(new Color(0xffdda2));
                if(i>0)h.drawLine(-20,0,-11,0);
                if(i<6)h.drawLine(11,0,20,0);
                h.setColor(new Color(22,59,132,243));h.fillOval(-11,-11,22,22);
                h.setColor(new Color(0xffdd83));h.drawOval(-11,-11,22,22);
                h.fill(diamond(0,11,1.45,2.6));h.fill(diamond(0,-11,1.45,2.6));
                h.setColor(c);sigil(h,i);
            }else{
                flare(h,0,0,19,new Color(c.getRed(),c.getGreen(),c.getBlue(),164));
                h.setColor(c);h.setStroke(new BasicStroke(1));h.drawOval(-11,-11,22,22);
                h.setColor(ivory);h.fill(star(0,-11,3,5));h.fill(star(0,11,2,3));sigil(h,i);
            }
            h.dispose();
        }
        save(img,"elements");
    }
    public static void main(String[] args)throws Exception {

        elements();icon(16);icon(32);
        String[] labels={"单人游戏","多人游戏","模组与资源包","选项","退出游戏"};
        var font=Font.createFont(Font.TRUETYPE_FONT,new File("C:/Windows/Fonts/STXINGKA.TTF")).deriveFont(Font.PLAIN,24f);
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
