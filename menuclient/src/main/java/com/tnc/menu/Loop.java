package com.tnc.menu;

import java.io.*;
import java.nio.*;
import java.util.zip.InflaterInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

// Only two CPU buffers and one GPU frame, regardless of loop length.
final class Loop implements AutoCloseable {
    private final byte[] pixels = new byte[1280*720*4], delta = new byte[pixels.length];
    private final IntBuffer rgba = ByteBuffer.wrap(pixels).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
    private final DynamicTexture texture = new DynamicTexture(1280,720,false);
    final ResourceLocation id = Minecraft.getInstance().getTextureManager().register("tncmenu", texture);
    private DataInputStream input;
    private int index = -1;

    void advance() throws IOException {
        if (index == 29 || input == null) {
            if (input != null) input.close();
            var data = Loop.class.getResourceAsStream("/origin.bin");
            if (data == null) throw new FileNotFoundException("origin.bin");
            input = new DataInputStream(new InflaterInputStream(new BufferedInputStream(data,65536)));
            input.readFully(pixels);
            index = 0;
        } else {
            input.readFully(delta);
            for (int i=0;i<pixels.length;i++) pixels[i] ^= delta[i];
            index++;
        }
        var image = texture.getPixels();
        for (int y=0;y<720;y++)
            for (int x=0;x<1280;x++)
                image.setPixelRGBA(x,y,rgba.get(y*1280+x));
        texture.upload();
        texture.setFilter(true,false);
    }

    public void close() {
        if(input != null) try { input.close(); } catch(IOException ignored) {}
        Minecraft.getInstance().getTextureManager().release(id);
    }
}
