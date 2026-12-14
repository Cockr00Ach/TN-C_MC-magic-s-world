package com.tnc.tnc.client;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import java.io.*;
import org.joml.Quaternionf;
import static java.lang.Math.*;
final class StoneParts extends RenderType {
    private StoneParts(){super("tnc_sculpt",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
    private static final RenderType BODY=create("tnc_sculpt",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,524288,false,false,
        CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
        .setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));
    // Use the complete vanilla NEW_ENTITY layout even during the world effects pass.
    static final RenderType SCORIA=RenderType.entityTranslucent(
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","textures/scoria12.png"));
    static void normal(org.joml.Vector3f n,org.joml.Matrix3f mat,float x,float y,float z,float a,float b,float c){
        n.set(y*c-z*b,z*a-x*c,x*b-y*a);
        mat.transform(n);
        if(n.lengthSquared()<1e-16f||!n.isFinite())n.set(0,1,0);else n.normalize();
    }
    static void skin(VertexConsumer out,float x,float y,float z,org.joml.Vector3f n){
        out.uv((x+.48f*z)*.133f,(y-.37f*z)*.133f)
            .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
            .uv2(LightTexture.pack(10,12)).normal(n.x,n.y,n.z).endVertex();
    }
    private record Bone(float x,float y,float z,int axis,float amplitude,float phase,int mode,int[] color,float[] xyz){}
    static final String seraph="seraph2",feathers="wings",claw="claw2",horror="horror2",maw="maw2",aegis="aegis2",avatar="avatar";
    private static final java.util.Map<String,Bone[]> cache=new java.util.HashMap<>();
    private static Bone[] read(String key){
        try(var in=new DataInputStream(StoneParts.class.getResourceAsStream("/assets/tnc/models/"+key+".bin"))){
            Bone[] list=new Bone[in.readInt()];
            for(int i=0;i<list.length;i++){
                float x=in.readFloat(),y=in.readFloat(),z=in.readFloat();int axis=(int)in.readFloat();
                float amp=in.readFloat(),phase=in.readFloat();int mode=(int)in.readFloat();
                int count=in.readInt();int[] color=new int[count];float[] xyz=new float[count*12];
                for(int j=0;j<count;j++){
                    color[j]=in.readInt();
                    for(int k=0;k<12;k++)xyz[12*j+k]=in.readFloat();
                }
                list[i]=new Bone(x,y,z,axis,amp,phase,mode,color,xyz);
            }
            return list;
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    static void draw(PoseStack p,MultiBufferSource b,String key,double scale,double age,double alpha){
        if(scale<=0||alpha<.006)return;
        draw(p,b,key,scale,age,alpha,0);
    }
    static void draw(PoseStack p,MultiBufferSource b,String key,double scale,double age,double alpha,double strike){
        if(scale<=.00001||alpha<.006)return;
        var n=new org.joml.Vector3f();
        boolean wing=key.equals(feathers)||key.equals("single")||key.equals("double");
        Bone[] parts=cache.computeIfAbsent(wing?seraph:key,StoneParts::read);
        boolean nightmare=key.startsWith("nightmare"),ruin=key.startsWith("vault")||nightmare||key.equals("leviathan17"),dark=key.startsWith("dusk");
        var out=b.getBuffer(ruin||dark?SCORIA:BODY);
        int opacity=(int)(255*min(1,alpha));
        p.pushPose();float s=(float)scale;p.scale(s,s,s);
        for(Bone bone:parts){
            if(wing&&bone.axis!=1)continue;
            if(key.equals("single")&&abs(bone.phase-.69)>.1)continue;
            if(key.equals("double")&&bone.phase>1)continue;
            p.pushPose();
            if(nightmare&&(bone.mode==200||bone.axis==3)){
                // Tilt the throat and its petals together so observers below see inside it.
                p.translate(0,42,2);
                p.mulPose(Axis.XP.rotation((float)(.62+.06*sin(age*.067)+.17*strike)));
                p.translate(0,-42,-2);
            }
            if(bone.amplitude!=0){
                float a=(float)(bone.amplitude*(bone.mode==1?min(1,max(0,(age-bone.phase)/9)):sin(age*.14+bone.phase)));
                if(nightmare)a=(float)(bone.amplitude*sin(age*.14+bone.phase)+bone.mode*.01*strike);
                else if(key.startsWith("dusk")){
                    double side=bone.x<0?-1:1;
                    a+=strike*(key.equals("dusk5")?sin(bone.phase)*.36:key.equals("dusk2")?side*.61:side*.38-1.04);
                }
                p.translate(bone.x,bone.y,bone.z);
                p.mulPose(switch(bone.axis){
                    case 0->Axis.XP.rotation(a);
                    case 1->Axis.YP.rotation(a);
                    case 2->Axis.ZP.rotation(a);
                    default->new Quaternionf().rotationAxis(a,(float)cos(bone.phase),(float)-sin(bone.phase),0);
                });
                p.translate(-bone.x,-bone.y,-bone.z);
            }
            var matrix=p.last().pose();float[] v=bone.xyz;
            boolean mantle=bone.mode==4&&key.equals("leviathan17");
            float lateral=mantle?(float)sin(age*.103+bone.phase):0;
            float depth=mantle?(float)cos(age*.118+bone.phase):0;
            for(int i=0,k=0;i<bone.color.length;i++){
                int c=bone.color[i];
                int red=c>>16,green=(c>>8)&255,blue=c&255;
                if(dark){
                    int l=(red*3+green*5+blue*2)/10;
                    if(l>130){red=155;green=90;blue=52;}
                    else if(red>green*2){red=(int)(red*.63);green/=3;blue/=4;}
                    else{red=(int)(l*.68);green=(int)(l*.73);blue=(int)(l*.77);}
                }
                if(ruin||dark)normal(n,p.last().normal(),v[k+3]-v[k],v[k+4]-v[k+1],v[k+5]-v[k+2],
                    v[k+6]-v[k],v[k+7]-v[k+1],v[k+8]-v[k+2]);
                for(int j=0;j<4;j++,k+=3){
                    float x=v[k],y=v[k+1],z=v[k+2];
                    if(mantle){
                        float u=min(1,max(0,(bone.y-y)/25));
                        float w=u*u;
                        x+=w*(2.86f*depth-3.75f*(1-u)*lateral);
                        z+=w*(2.24f*lateral+2.12f*(1-u)*depth);
                        y+=.72f*w*lateral;
                    }
                    var vertex=out.vertex(matrix,x,y,z).color(red,green,blue,opacity);
                    if(ruin||dark)skin(vertex,v[k],v[k+1],v[k+2],n);
                    else vertex.endVertex();
                }
            }
            p.popPose();
        }
        p.popPose();
    }
}
