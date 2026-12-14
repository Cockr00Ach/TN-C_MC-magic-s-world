package com.tnc.tnc.client;
import java.io.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
final class TideBlade extends RenderType {
    private TideBlade(){super("tnc_tide",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
    private static final RenderType BODY=create("tnc_tide",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,262144,false,false,
        CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
        .setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));
    private record Face(int rgb,float[] xyz){}
    private static Face[] load(){
        try(var in=new DataInputStream(TideBlade.class.getResourceAsStream("/assets/tnc/models/tide.bin"))){
            Face[] faces=new Face[in.readInt()];
            for(int i=0;i<faces.length;i++){
                int rgb=in.readInt(); float[] xyz=new float[12];
                for(int k=0;k<12;k++)xyz[k]=in.readFloat();
                faces[i]=new Face(rgb,xyz);
            }
            return faces;
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    private static final Face[] FACES=load();
    static void draw(PoseStack stack,MultiBufferSource buffers,double scale,double opacity){
        if(opacity<=.001)return;
        var m=stack.last().pose();var out=buffers.getBuffer(BODY);float s=(float)scale;
        for(Face f:FACES){
            int c=f.rgb;float[] v=f.xyz;
            for(int k=0;k<12;k+=3)
                out.vertex(m,v[k]*s,v[k+1]*s,v[k+2]*s).color(c>>16,(c>>8)&255,c&255,(int)(255*Math.min(opacity,1))).endVertex();
        }
    }
}
