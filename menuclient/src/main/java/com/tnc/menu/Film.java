package com.tnc.menu;

import java.io.*;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

// Independent JPEG samples allow skipping late frames without buffering the film.
final class Film implements AutoCloseable {
    private final DataInputStream input;
    private final DynamicTexture texture;
    final ResourceLocation id;
    private int current=-1;

    Film() throws IOException {
        var bytes=Film.class.getResourceAsStream("/intro.bin");
        if (bytes==null) throw new FileNotFoundException("intro.bin");
        input=new DataInputStream(new BufferedInputStream(bytes,262144));
        texture=new DynamicTexture(1920,1080,false);
        id=Minecraft.getInstance().getTextureManager().register("tncintro",texture);
    }
    void seek(int target) throws IOException {
        while (current<target) {
            int length=input.readInt();
            if(length<=0 || length>4000000) throw new IOException("Invalid film packet");
            if (++current<target) input.skipNBytes(length);
            else {
                texture.setPixels(NativeImage.read(new ByteArrayInputStream(input.readNBytes(length))));
                texture.upload();
                texture.setFilter(true,false);
            }
        }
    }
    public void close() {
        try { input.close(); } catch(IOException ignored) {}
        Minecraft.getInstance().getTextureManager().release(id);
    }
}
