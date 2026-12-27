import java.io.File;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

// Pack line coverage as a tintable mask for the NEW_ENTITY shader.
class PackGuanInk {
    public static void main(String[] args) throws Exception {
        var ink=ImageIO.read(new File("model-source/traditional-weapons/guan-yu-ink.png"));
        var mask=new BufferedImage(ink.getWidth(),ink.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<ink.getHeight();y++) for(int x=0;x<ink.getWidth();x++) {
            int a=ink.getRGB(x,y)>>>24;
            mask.setRGB(x,y,(a<<24)|0xffffff);
        }
        ImageIO.write(mask,"png",new File("src/main/resources/assets/tnc/textures/entity/guan_yu_ink.png"));
    }
}
