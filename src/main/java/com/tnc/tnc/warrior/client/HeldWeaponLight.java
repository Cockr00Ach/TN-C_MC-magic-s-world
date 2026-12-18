package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.WarriorWeaponOrnaments.Box;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

import static java.lang.Math.*;

/** Transient light in model pixels. No particle entities or retained per-player state. */
final class HeldWeaponLight {
    private final Matrix4f matrix;
    private final VertexConsumer out;
    private final double t, power;

    static boolean standalone(String id) {
        return com.tnc.tnc.warrior.WarriorWeaponRanks.entry(id)!=null;
    }

    HeldWeaponLight(PoseStack pose, MultiBufferSource buffers, double ticks, boolean active) {
        matrix=pose.last().pose();
        out=WarriorUltimateRadianceRenderType.buffer(buffers);
        t=ticks;
        power=active?1.45:1;
    }

    void draw(String id,List<Box> boxes) {
        switch(id) {
            case "crimson_warblade","mythic_zhulong" -> fire(id.equals("mythic_zhulong"));
            case "ashwood_jian" -> drift(7,.5,7,9,0xDBEFA1,6,.59);
            case "yue_bronze_jian" -> drift(7,.5,6,10,0x50E6AC,12,.73);
            case "ring_pommel_dao" -> drift(7,.5,5,12,0xFF9942,14,.89);
            case "han_iron_jian" -> drift(7,.5,6,13,0xCFEEFF,16,.65);
            case "willow_leaf_dao" -> leaves(7,9,0xA9F583);
            case "cloudridge_jian" -> curl(7,.5,7,13,0x8CEBFF,2);
            case "bronze_greatsword","bronze_spear" -> {
                for(int i=0;i<18;i++) {
                    double a=i*.58+t*.06;
                    glow(8+1.7*cos(a),12+i,8+1.25*sin(a),.46,.56,0xFFBD54,.37+.2*cos(a));
                }
            }
            case "greatsword","hammer","stone_anvil_maul" -> {
                int c=id.equals("stone_anvil_maul")?0xFF7535:0xFFE6AF;
                for(int i=0;i<18;i++) {
                    double u=(i*.618+t*.021)%1;
                    glow(9+i%5+sin(t*.1+i)*.45,9+5*u,8+1.36*cos(i),.3,.41,c,.77*(1-u));
                }
            }
            case "monk_spade" -> leaves(7,11,0xFFCB66);
            case "ironwood_mallet" -> drift(7.5,.5,8,5,0xFFD497,9,1.86);
            case "iron_jian_mace" -> curl(7,.5,5,10,0xFFF2BC,1);
            case "militia_spear" -> drift(7,.5,12,5,0xE5FAFF,6,.52);
            case "red_tassel_spear" -> {
                for(int j=-1;j<=1;j++)for(int i=0;i<21;i++) {
                    double u=i*.05;
                    glow(7+j*(.5+u)+u*sin(t*.17+u*6),.5+.85*cos(t*.12+j+u*4),
                            14-6*u,.34,.64,j==0?0xFF923C:0xFF1827,.72*(1-u));
                }
            }
            case "spear" -> curl(8,8,9,15,0x80FFDA,2);
            case "silver_hook_spear" -> crescent(7,17,0xB3EDFF,1);
            case "bronze_ge_halberd" -> drift(7,.5,12,6,0x87DCB1,14,1.36);
            case "single_crescent_halberd" -> crescent(7,17,0xFFCB68,1);
            case "fangtian_ji" -> crescent(7,17,0xFF4636,2);
            case "black_iron_halberd" -> curl(7,.5,11,11,0xAC65FF,3);
            case "sky_halberd" -> crescent(7.5,16,0x67DBFF,2);
            case "field_scythe" -> leaves(6,8,0xFFCA58);
            case "iron_crescent_scythe" -> spirits(0x99EEFF,1);
            case "laminated_horn_bow","storm_bow","moon_bow","ember_bow","mythic_solar_bow" -> {
                int c=switch(id) {
                    case "storm_bow" -> 0x66DFFF;
                    case "moon_bow" -> 0xCA93FF;
                    case "ember_bow" -> 0xFF5419;
                    default -> 0xFFCF62;
                };
                for(int side=-1;side<=1;side+=2)for(int i=0;i<14;i++) {
                    double a=i*.45-t*.12;
                    glow(8+.7*cos(a),8+side*(1+i*.38),8+.85*sin(a),.35,.59,c,.41+.32*cos(a));
                }
            }
            case "doom_scythe" -> spirits(0xBA65FF,3);
            case "white_bone_scythe" -> spirits(0x84FFDA,2);
            case "eclipse_scythe" -> spirits(0xFF509A,4);
            case "earthshaker_hammer" -> storm(13,3.9,3.4,0xFFAC38);
            case "ring_flange_hammer" -> storm(15,4.4,1.85,0x9A7CFF);
            case "thunder_bronze_hammer" -> storm(13,5.45,2.25,0x459AFF);
            case "mythic_thunder" -> storm(12,3.55,1.9,0x72EFFF);
            case "coiled_dragon_spear" -> {
                for(int i=0;i<50;i++) {
                    double u=i/50., a=t*.11+u*12, r=1.35*(1-u*u);
                    glow(7+r*cos(a),.5+r*sin(a),11+u*12,.38,.55,0x60FFBA,.4+.3*cos(a*2));
                }
            }
        }
        // Follow the actual jewellery positions even when the rings expand.
        for(Box b:boxes) {
            int c=b.color();
            if(c!=0x77E5FF && c!=0xFFF394 && c!=0xFFD477 && c!=0xFFE297 && c!=0x9CFFDC && c!=0xF7BE53 && c!=0xC38742 && c!=0x9FE8FF
                    && c!=0xFFE9A0 && c!=0xFFD789 && c!=0xC2F1FF && c!=0xFFAE66 && c!=0xD5BDFF)continue;
            glow(b.x()+b.w()/2,b.y()+b.h()/2,b.z()+b.d()/2,.62,.79,c,.41+.18*sin(t*.16+b.z()));
        }
    }

    private void drift(double x,double y,double start,double length,int c,int count,double radius) {
        for(int i=0;i<count;i++) {
            double u=(i*.618+t*.018)%1, a=i*4.1+t*.06;
            glow(x+radius*cos(a),y+radius*sin(a),start+length*u,.19,.73,c,.71*sin(PI*u));
        }
    }

    private void leaves(double x,double z,int c) {
        for(int i=0;i<8;i++) {
            double a=i*2.4+t*.05, u=(i*.382+t*.012)%1;
            for(int j=-2;j<=2;j++)
                glow(x+1.6*cos(a)+.18*j*sin(a),.5+sin(a),z+6*u+j*.2,.29-.07*abs(j),.38,c,.6*sin(u*PI));
        }
    }

    private void curl(double x,double y,double z,double length,int c,int strands) {
        for(int j=0;j<strands;j++)for(int i=0;i<34;i++) {
            double u=i/34., a=u*9-t*.105+j*2*PI/strands, r=.6+1.08*sin(PI*u);
            glow(x+r*cos(a),y+r*sin(a),z+length*u,.26,.58,c,.46+.32*cos(10*u-t*.2));
        }
    }

    private void crescent(double x,double z,int color,int count) {
        for(int j=0;j<count;j++)for(int i=-17;i<=17;i++) {
            double a=i*.082, angle=t*.06+j*PI, radius=1.1+2.1*cos(a);
            glow(x+radius*cos(angle),.5+radius*sin(angle),z+3.14*sin(a),
                    .16+.29*cos(a),.52,color,.72*cos(a));
        }
    }

    private void fire(boolean narrow) {
        for(int side=-1;side<=1;side+=2)for(int i=0;i<21;i++) {
            double z=7+i*.62, phase=t*.21+i*2.41+side;
            double x=(narrow?7:6.98)+side*(narrow?.62:1.65)*(1-.42*max(0,z-18));
            double y=.5+.48*sin(phase*.6);
            double h=(1.35+.55*sin(phase)+.36*cos(phase*1.72))*power;
            glow(x,y,z,.88,1.22,0xFF3607,.49);
            for(int j=0;j<6;j++) {
                double u=j/6., v=(j+1)/6.;
                double a=x+side*(u*h+.22*sin(phase+5*u)), b=x+side*(v*h+.22*sin(phase+5*v));
                double za=z+u*u*1.26, zb=z+v*v*1.26;
                int c=j<2?0xFFB12E:0xFF3808;
                point(a,y,za-.43*(1-u),c,.86-u*.78);
                point(a,y,za+.43*(1-u),c,.86-u*.78);
                point(b,y,zb+.43*(1-v),c,.86-v*.78);
                point(b,y,zb-.43*(1-v),c,.86-v*.78);
            }
            double life=(t*.037+i*.618+side+2)%1;
            glow(x+side*(.7+life*2.1),y+sin(phase)*life,z+life*3,.11,.32,0xFFB339,1-life);
        }
    }

    private void spirits(int color,int count) {
        for(int i=0;i<count;i++) {
            double a=t*.055+2*PI*i/count;
            double x=5.7+3.2*cos(a), y=.5+2*sin(a), z=12+1.6*sin(2*a+t*.04);
            glow(x,y,z,1.3,1.55,color,.28);
            // Split the face around two hollow eyes.
            for(int s=-1;s<=1;s+=2) {
                glow(x+s*.42,y,z,.19,.48,color,.85);
                glow(x+s*.19,y,z-.22,.27,.23,0xCAECFF,.73);
            }
            glow(x,y,z+.32,.64,.36,color,.97);
            glow(x,y,z,.1,.31,color,.9);
            for(int j=0;j<16;j++) {
                double u=j/16., b=a-u*.85;
                glow(5.7+3.2*cos(b)+u*.34*sin(t*.23+j*.5),.5+2*sin(b),z-.43-u*2.8,
                        .51*(1-u),.45,color,.54*(1-u));
            }
        }
    }

    private void storm(double z,double width,double depth,int c) {
        double flash=pow(max(0,cos(t*.31)),7);
        for(int side=-1;side<=1;side+=2) {
            double y=.5+side*depth;
            glow(7.5,y,z,1.45,1.45,c,.46+.53*flash);
            for(int sign=-1;sign<=1;sign+=2) {
                double last=z;
                for(int i=1;i<=11;i++) {
                    double x=7.5+sign*i*width/11;
                    double next=z+.52*sin(i*34.7+sign*floor(t/2))+.24*cos(i*4.);
                    bolt(x-sign*width/11,y,last,x,next,.085,c,.54+flash);
                    if(i%4==0)bolt(x,y,next,x+sign*.68,next+(i==4?1.1:-1.1),.052,c,.35+flash);
                    glow(x,y,next,.43,.51,c,.24+.41*flash);
                    last=next;
                }
            }
        }
    }

    private void bolt(double x,double y,double z,double X,double Z,double w,int c,double alpha) {
        point(x,y,z-w,c,alpha); point(x,y,z+w,c,alpha);
        point(X,y,Z+w,c,alpha); point(X,y,Z-w,c,alpha);
    }

    // Crossed diamond fans keep the glow visible when looking along the blade.
    private void glow(double x,double y,double z,double r,double h,int c,double alpha) {
        if(alpha*power<1.0/255 || r<=0 || h<=0)return;
        for(int i=0;i<4;i++) {
            double dx=i==0?r:i==1?-r:0, dy=i==2?r:i==3?-r:0;
            point(x,y,z,c,alpha); point(x,y,z+h,c,0);
            point(x+dx,y+dy,z,c,0); point(x,y,z-h,c,0);
        }
    }

    private void point(double x,double y,double z,int c,double alpha) {
        out.vertex(matrix,(float)x/16,(float)y/16,(float)z/16)
                .color((c>>16&255)/255f,(c>>8&255)/255f,(c&255)/255f,(float)min(1,alpha*power)).endVertex();
    }
}
