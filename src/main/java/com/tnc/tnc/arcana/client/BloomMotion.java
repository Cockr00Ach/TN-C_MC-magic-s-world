package com.tnc.tnc.arcana.client;

/** Pose offsets in model pixels and degrees, sampled at fractional client ticks. */
public record BloomMotion(float pitch,float yaw,float lift,float forward,float jaw) {
    private static final BloomMotion IDLE=new BloomMotion(0,0,0,0,0);
    static float ramp(float t,float a,float b){
        float f=Math.max(0,Math.min(1,(t-a)/(b-a)));
        return f*f*(3-2*f);
    }
    static float pulse(float t,float a,float b,float c){return ramp(t,a,b)-ramp(t,b,c);}
    public static BloomMotion at(int family,float t){
        if(t<0||t>=32)return IDLE;
        float reach=pulse(t,0,3,10),snap=pulse(t,1,3,6),coil=pulse(t,0,1.2f,3);
        float cut=pulse(t,1,3.6f,9),sway=(float)Math.sin(t*1.24)*pulse(t,0,2,15);
        return switch(family){
            case 1->new BloomMotion(-17*coil+15*snap,0,2*coil-2*snap,8*reach,
                32*coil-6*snap+6*pulse(t,4,6,10));
            case 3->{
                float recoil=pulse(t,0,1,5)-.24f*pulse(t,4,6,10);
                yield new BloomMotion(-14*recoil,0,1.6f*recoil,-5*recoil,0);
            }
            case 4->new BloomMotion(-24*coil+19*cut,36*coil-61*cut,3*coil-3*cut,5*snap,0);
            case 5->new BloomMotion(-24*coil+33*reach,12*sway,3*coil,5*reach,0);
            case 6->{
                float guard=pulse(t,0,2,5)+ramp(t,2,5)-ramp(t,15,21);
                yield new BloomMotion(-8*guard,-36*guard,4*guard,7*guard,0);
            }
            case 7->{
                float kick=pulse(t,0,1,5)+pulse(t,12,13,17)+pulse(t,24,25,29);
                yield new BloomMotion(-12*kick,0,2*kick,-4*kick,0);
            }
            case 8->new BloomMotion(16*sway,25*sway,4*reach,2*reach,0);
            case 9->new BloomMotion(18*reach,28*coil-34*snap,3*coil,11*reach-3*pulse(t,7,10,15),0);
            default->IDLE;
        };
    }
}
