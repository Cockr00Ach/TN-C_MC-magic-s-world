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
        // The cyan crystal and gold astrolabe from the O, simplified for small icons.
        g.setPaint(new GradientPaint(-12,-30,new Color(0x30206d),14,30,new Color(0x090940)));
        g.fillOval(-30,-30,60,60);
        g.setStroke(new BasicStroke(size==16?4:2.6f));
        g.setPaint(new GradientPaint(-8,-28,new Color(0xfff5bb),12,23,new Color(0xde8120)));
        g.drawOval(-27,-27,54,54);
        if(size>16){
            g.setStroke(new BasicStroke(1));
            g.drawOval(-22,-22,44,44);
            for(int i=0;i<4;i++){
                g.fill(diamond(17,17,3,3));
                g.rotate(Math.PI/2);
            }
        }
        for(int i=0;i<4;i++){
            g.setColor(new Color(0xffdf86));g.fill(diamond(0,-26,4,6));
            g.setColor(new Color(0x162473));g.fillPolygon(new int[]{-11,0,11},new int[]{0,-28,0},3);
            g.rotate(Math.PI/2);
        }
        for(int i=0;i<4;i++){
            g.setColor(new Color(0x76ffff));g.fillPolygon(new int[]{-9,0,0},new int[]{0,-25,0},3);
            g.setColor(new Color(i%2==0?0x228de8:0x9968ff));g.fillPolygon(new int[]{9,0,0},new int[]{0,-25,0},3);
            g.rotate(Math.PI/2);
        }
        g.setColor(Color.WHITE);g.fill(star(0,0,17,17));g.dispose();
        save(img,"star"+size);
    }
    static void flare(Graphics2D g,float x,float y,float radius,Color color) {
        g.setPaint(new RadialGradientPaint(x,y,radius,new float[]{0,.36f,1},
            new Color[]{color,new Color(color.getRed(),color.getGreen(),color.getBlue(),90),
                new Color(color.getRed(),color.getGreen(),color.getBlue(),0)}));
        g.fill(new Ellipse2D.Float(x-radius,y-radius,radius*2,radius*2));
    }
    static void row(Graphics2D g,String title,boolean hover,Font font,BufferedImage scroll) {
        // Keep the rolled ends in proportion and fit the writing area to the menu.
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(scroll,-155,-23,-95,23,0,216,400,504,null);
        g.drawImage(scroll,-95,-23,95,23,400,216,1772,504,null);
        g.drawImage(scroll,95,-23,155,23,1772,216,2172,504,null);
        if(hover){
            g.setPaint(new LinearGradientPaint(-125,0,125,0,new float[]{0,.21f,.5f,.79f,1},
                    new Color[]{new Color(42,103,188,0),new Color(0x2864ad),new Color(0x123273),
                                new Color(0x2864ad),new Color(42,103,188,0)}));
            g.fillRect(-125,-11,250,24);
            for(int sign:new int[]{-1,1}){
                flare(g,sign*137,0,17,new Color(255,188,40,236));
                g.setColor(Color.WHITE);g.fill(star(sign*137,0,8,10));
                g.setColor(ivory);g.fill(star(sign*89,1,4,7));
            }
        }
        g.translate(0,1);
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

        elements();icon(16);icon(32);icon(256);
        String[] labels={"单人游戏","多人游戏","模组与资源包","选项","退出游戏"};
        var font=Font.createFont(Font.TRUETYPE_FONT,new File("C:/Windows/Fonts/STXINGKA.TTF")).deriveFont(Font.PLAIN,22f);
        var scroll=ImageIO.read(new File("art/scroll.png"));
        var img=new BufferedImage(384*3,48*10*3,2);
        for(int i=0;i<10;i++){
            var g=draw(img);g.scale(3,3);g.translate(192,24+48*i);
            row(g,labels[i%5],i>=5,font,scroll);g.dispose();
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
