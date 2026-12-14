package com.tnc.tnc.client;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import java.io.*;
import org.joml.Quaternionf;
import static java.lang.Math.*;
public final class ChoirArt extends RenderType {
    private ChoirArt(){super("tnc_choir",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
    private static final RenderType BODY=create("tnc_choir",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,524288,false,false,
        CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
        .setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));
    private static final RenderType MARBLE=RenderType.entityCutoutNoCull(
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","textures/marble17.png"));
    private record Bone(float x,float y,float z,int axis,float amplitude,float phase,int mode,int[] color,float[] xyz){}
    private static final java.util.Map<String,Bone[]> cache=new java.util.HashMap<>();
    private static Bone[] read(String key){
        try(var in=new DataInputStream(ChoirArt.class.getResourceAsStream("/assets/tnc/models/"+key+".bin"))){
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
    public static void player(PoseStack p,MultiBufferSource b,int tier,double age,double alpha,double flight){
        double scale=.077+.010*tier;
        p.pushPose();
        p.scale(1,(float)Math.min(1,1.04/(scale*new double[]{1,7.2,9.4,9.6,10,11.8}[tier])),1);
        draw(p,b,"plume"+tier,scale,age,alpha>0?pow(alpha,.24):0,flight,0);
        p.popPose();
    }
    public static void angel(PoseStack p,MultiBufferSource b,int tier,double size,double age,float yaw,double action,boolean statue){
        p.pushPose();
        p.mulPose(Axis.YP.rotationDegrees(-yaw));
        p.translate(0,size*(.043+.022*sin(age*.096)),0);
        double scale=size/23;
        double power=abs(action);
        p.translate(0,scale*(1.06*sin(age*.14)+power*(tier==4?4.8:1)),scale*power*(tier<=2?5:1.6));
        p.mulPose(Axis.XP.rotation((float)(action*(tier<=2?.37:-.17))));
        p.mulPose(Axis.YP.rotation((float)(action*(tier==5?.87:tier==1?.65:.12))));
        draw(p,b,(statue?"choir":"cathedral")+tier,scale,age,1,.6+.7*power,action);
        if(power>.02&&!statue){
            var m=LithicDraw.surface(p,b,tier,age,min(1,power));
            for(int i=0;i<5;i++){
                double a=i*1.256+age*.12;
                Vec3 base=new Vec3(0,14*scale,5*scale);
                if(tier==3||tier==4){
                    Vec3 orb=base.add(LithicMesh.pol(a,scale*(6-3*power),scale*(tier==4?4:9)));
                    Hollow.cord(m,base,base.add(LithicMesh.pol(a,scale*8,0)),orb,orb.add(0,scale*4,0),.31*scale,0,0xffe697,8);
                }else if(tier==2){
                    Vec3 rim=new Vec3(cos(a),sin(a),0).scale(scale*6).add(base);
                    m.chip(rim,.5*scale,scale,scale,a,0xffda67);
                }else{
                    double r=scale*(tier==5?19:12);
                    Vec3 mid=base.add(0,(i-2)*scale*.52,0);
                    Hollow.cord(m,mid.add(-r,0,0),mid.add(-r,r*.3,r),mid.add(r,0,r),mid.add(r,-r*.24,0),scale*.36,0,0xffedb2,9);
                }
            }
        }
        if(statue||tier==5){
            p.translate(0,18*scale,-10*scale);
            p.mulPose(Axis.XP.rotationDegrees(90));
            StoneArt.seal(p,b,StoneArt.holy,scale*(statue?14:11),age,.71);
        }
        p.popPose();
    }
    private static void draw(PoseStack p,MultiBufferSource b,String key,double scale,double age,double alpha,double flight,double action){
        if(scale<=0||alpha<.006)return;
        Bone[] parts=cache.computeIfAbsent(key,ChoirArt::read);
        boolean battle=key.startsWith("cathedral");
        var n=new org.joml.Vector3f();
        var out=b.getBuffer(battle?MARBLE:BODY);
        int opacity=(int)(255*min(1,alpha));
        p.pushPose();float s=(float)scale;p.scale(s,s,s);
        for(Bone bone:parts){
            p.pushPose();
            if(bone.amplitude!=0){
                double beat=age*.14+bone.phase;
                float a=(float)(bone.amplitude*sin(beat));
                p.translate(bone.x,bone.y,bone.z);
                if(bone.axis==1){
                    float side=Math.signum(bone.amplitude);
                    a=(float)(bone.amplitude*(.32+flight*.84)*sin(beat)+side*(.11+.27*flight));
                    p.mulPose(Axis.ZP.rotation((float)(side*(.037+.115*flight)*sin(beat-.86))));
                }else if(bone.mode==2){
                    a+=(key.equals("choir4")||key.equals("cathedral4"))?action*1.65:action;
                    p.mulPose(Axis.ZP.rotation((float)(signum(bone.x)*abs(action)*.53)));
                }else if(bone.axis==0)a-=action*.64;
                p.mulPose(switch(bone.axis){
                    case 0->Axis.XP.rotation(a);
                    case 1->Axis.YP.rotation(a);
                    case 2->Axis.ZP.rotation(a);
                    default->new Quaternionf().rotationAxis(a,(float)cos(bone.phase),(float)-sin(bone.phase),0);
                });
                p.translate(-bone.x,-bone.y,-bone.z);
            }
            var matrix=p.last().pose();float[] v=bone.xyz;
            for(int i=0,k=0;i<bone.color.length;i++){
                int c=bone.color[i];
                if(battle)StoneParts.normal(n,p.last().normal(),v[k+3]-v[k],v[k+4]-v[k+1],v[k+5]-v[k+2],
                    v[k+6]-v[k],v[k+7]-v[k+1],v[k+8]-v[k+2]);
                for(int j=0;j<4;j++,k+=3){
                    var vertex=out.vertex(matrix,v[k],v[k+1],v[k+2]).color(c>>16,(c>>8)&255,c&255,opacity);
                    if(battle)StoneParts.skin(vertex,v[k],v[k+1],v[k+2],n);
                    else vertex.endVertex();
                }
            }
            p.popPose();
        }
        p.popPose();
    }
}

