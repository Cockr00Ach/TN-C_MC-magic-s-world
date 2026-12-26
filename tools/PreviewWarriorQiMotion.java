package com.tnc.tnc.warrior.client;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;
public class PreviewWarriorQiMotion {
    static int width=1108,height=714,count=48;
    static DataOutputStream file;
    static void chunk(String name,byte[] bytes)throws Exception{
        CRC32 crc=new CRC32();
        crc.update(name.getBytes("US-ASCII"));crc.update(bytes);
        file.writeInt(bytes.length);file.writeBytes(name);file.write(bytes);file.writeInt((int)crc.getValue());
    }
    public static void main(String[] args)throws Exception{
        var draw=new PreviewWarriorQi();
        var image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        g.setColor(new Color(57,73,86));g.fillRect(0,0,width,height);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        String[] names={"一    立剑波","二    横波","三    剑气斩","四    碎地波"};
        file=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(args[0])));
        file.writeLong(0x89504e470d0a1a0aL);
        int seq=0;
        for(int f=0;f<count;f++){
            for(var form:WarriorQiMesh.Form.values()){
            if(form==WarriorQiMesh.Form.CRESCENT)continue;
                int i=form.ordinal(), col=i%2,row=i/2;
                double age=(f+6)%count*.42;
                draw.panel(form,age,col,row,names[i]);
                g.drawImage(draw.image,2+col*553,2+row*356,551,354,null);
            }
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            ImageIO.write(image,"png",bytes);
            ByteBuffer buf=ByteBuffer.wrap(bytes.toByteArray());
            buf.getLong();
            while(buf.hasRemaining()){
                int len=buf.getInt(),code=buf.getInt();byte[] data=new byte[len];buf.get(data);buf.getInt();
                if(code==0x49484452){
                    if(f==0){
                        chunk("IHDR",data);
                        chunk("acTL",ByteBuffer.allocate(8).putInt(count).putInt(0).array());
                    }
                    chunk("fcTL",ByteBuffer.allocate(26).putInt(seq++).putInt(width).putInt(height).putLong(0)
                            .putShort((short)1).putShort((short)20).putShort((short)0).array());
                }
                if(code==0x49444154){
                    if(f==0)chunk("IDAT",data);
                    else chunk("fdAT",ByteBuffer.allocate(len+4).putInt(seq++).put(data).array());
                }
            }
        }
        chunk("IEND",new byte[0]);file.close();g.dispose();
    }
}
