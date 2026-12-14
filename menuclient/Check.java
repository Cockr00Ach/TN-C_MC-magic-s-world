package com.tnc.menu;

import java.io.*;
import java.nio.ByteBuffer;
import java.util.zip.*;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;

// Run against the installed jar and Minecraft's own LWJGL libraries.
public class Check {
    public static void main(String[] args) throws Exception {
        var data=MemoryUtil.memAlloc(4_000_000);
        var stream=Check.class.getResourceAsStream("/intro.bin");
        try(var film=new DataInputStream(stream)) {
            for(int i=0;i<180;i++) {
                int size=film.readInt();
                data.clear().put(film.readNBytes(size)).flip();
                int[] w={0},h={0},n={0};
                ByteBuffer image=STBImage.stbi_load_from_memory(data,w,h,n,4);
                if(image==null || w[0]!=1280 || h[0]!=720)throw new IOException("bad frame "+i);
                STBImage.stbi_image_free(image);
            }
            if(film.read()!=-1)throw new IOException("unexpected trailing bytes");
        }
        MemoryUtil.memFree(data);
        try(var menu=new DataInputStream(new InflaterInputStream(Check.class.getResourceAsStream("/origin.bin")))){
            byte[] pix=new byte[1280*720*4],delta=new byte[pix.length];
            for(int i=0;i<30;i++){
                menu.readFully(delta);
                for(int j=0;j<pix.length;j++)pix[j]^=delta[j];
                if(pix[3]!=-1)throw new IOException("bad alpha");
            }
            if(menu.read()!=-1)throw new IOException("unexpected menu data");
        }
        int total=0;
        for(int[] wh:new int[][]{{854,480},{1280,720},{1920,1080},{3840,2160},{1024,768},{3440,1440},{900,1440},{1366,768},{2560,1600}}) {
            for(int scale=1;scale<=8;scale++){
                int w=(wh[0]+scale-1)/scale,h=(wh[1]+scale-1)/scale;
                if(w<320 || h<240)continue;
                var l=Layout.fit(w,h);
                if(l.left()<0 || l.right()>w || l.top(0)<0 || l.bottom(4)>h)throw new AssertionError();
                for(int i=0;i<5;i++) {
                    double center=l.y()+l.scale()*(368+i*48);
                    if(center<l.top(i)||center>=l.bottom(i)||l.bottom(i)>=l.top(i+1))throw new AssertionError();
                }
                total++;
            }
        }
        System.out.println("Verified 180 STB samples, 30 menu frames, "+total+" layout/GUI scale combinations");
    }
}
