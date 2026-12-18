package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.warrior.WarriorLineMotifs.smooth;

/** Visual deformation about the server projectile, never moves its hit volume. */
public final class SpiritMotion {
    private SpiritMotion(){}

    public static int light(Motif m){
        return switch(m){
            case DRAGON -> 0x54ffce;
            case CRANE -> 0xffdfb2;
            case FALCON -> 0x82ceff;
            case PHOENIX -> 0xff8d43;
            case FOX -> 0xff9cda;
            case TIGER -> 0xffedaf;
            case STAG -> 0xaeffb1;
            case TORTOISE -> 0x68baf8;
            case MANTIS -> 0xc2ff68;
            case LUNA -> 0xc59bff;
            case GUAN_YU -> 0xffc672;
        };
    }

    public static double beat(Motif m,double age,boolean shot){
        double strike=shot?0:1-smooth(Math.abs(age-12)/4);
        double cycle=.5-.5*Math.cos(age*switch(m){
            case CRANE -> .34;
            case LUNA -> .89;
            case FALCON -> .66;
            case PHOENIX -> .47;
            default -> .51;
        });
        return switch(m){
            case FALCON -> cycle*(1-.83*strike)+.76*strike;
            case PHOENIX -> cycle*(1-strike)+.94*strike;
            case MANTIS -> .12+.75*smooth((age-8)/4)-.46*smooth((age-14)/5)+.18*cycle;
            case TORTOISE -> .17+.28*cycle+.46*strike;
            case TIGER, STAG, FOX -> .2+.39*(shot?1:smooth((age-8)/5))+.11*cycle;
            default -> cycle;
        };
    }

    public static Vec3 body(Motif m,Vec3 v,double age,boolean shot){
        double spring=shot?0:1-smooth(Math.abs(age-9)/4);
        double drive=shot?0:1-smooth(Math.abs(age-13)/3);
        // The shoulders lead the hips and tails. Keep the dragon nose on its flight axis.
        double lag=smooth(-v.z/1.7);
        double phase=age*.49-lag*1.4;
        double follow=Math.sin(phase)*lag;
        double breath=Math.sin(age*.31)*.045*(1-.55*drive);
        if(m!=Motif.DRAGON && m!=Motif.TORTOISE && m!=Motif.GUAN_YU)
            v=v.add(.12*follow,.10*lag*Math.cos(phase)+breath,-.08*lag*drive);
        return switch(m){
            case DRAGON -> {
                double tail=smooth(-v.z/3);
                double wave=age*.52+v.z*1.85;
                yield v.add(.16*tail*Math.sin(wave)*smooth((age-12)/5),
                        .18*tail*Math.cos(wave),0);
            }
            case TIGER -> v.xRot((float)(.14*spring-.15*drive)).multiply(1,1-.3*spring,1+.21*drive).add(0,-.16*spring,.1*drive);
            case STAG -> v.xRot((float)(.22*Math.sin(phase)-.26*drive));
            case FOX -> v.zRot((float)(.23*Math.sin(phase))).add(0,.08*Math.sin(phase*2),0);
            case TORTOISE -> v.yRot((float)(Math.PI*2*smooth((age-10)/10))).add(0,-.14*spring,0);
            case MANTIS -> v.xRot((float)(.19*spring-.32*drive));
            case PHOENIX -> v.xRot((float)(.17*spring-.19*drive)).zRot((float)(.24*Math.sin(phase*.65))).add(0,.13*Math.sin(age*.47),0);
            case CRANE -> v.xRot((float)(.14*Math.cos(age*.34))).add(0,.14*Math.sin(age*.34),0);
            case FALCON -> v.zRot((float)(-.48*drive+.18*Math.sin(phase)));
            case LUNA -> v.zRot((float)(.38*Math.sin(age*.46))).add(0,.13*Math.cos(age*.89),0);
            default -> v;
        };
    }
}
