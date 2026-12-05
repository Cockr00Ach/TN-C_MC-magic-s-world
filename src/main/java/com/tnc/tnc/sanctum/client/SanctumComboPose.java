package com.tnc.tnc.sanctum.client;

import org.joml.Matrix4f;
import static com.tnc.tnc.sanctum.SanctumTimings.*;
import static com.tnc.tnc.sanctum.client.SanctumPose.ease;

/** Alternating empty-hand diagonal sweeps and a held overhead windup into the heavy palm. */
record SanctumComboPose(float firstWind, float secondWind, float firstCut, float secondCut, float lift, float slam) {
    private static final float RAD=(float)Math.PI/180;
    static SanctumComboPose at(float f){
        return new SanctumComboPose(
                phase(f,0,8,9,CUT_ONE),phase(f,18,25,26,CUT_TWO),
                phase(f,8,CUT_ONE,17,22),phase(f,25,CUT_TWO,34,42),
                phase(f,LOCK_HEAVY,56,60,HEAVY_IMPACT),phase(f,60,HEAVY_IMPACT,76,COMBO));
    }
    private static float phase(float f,float start,float raised,float follow,float end){
        return ease(f,start,raised)*(1-ease(f,follow,end));
    }
    void animate(String bone,int side,Matrix4f m){
        float wind=side<0?firstWind:secondWind, cut=side<0?firstCut:secondCut;
        if(bone.equals("torso")){
            m.rotateYXZ(RAD*(19*(firstWind-secondWind)+21*(secondCut-firstCut)),
                    RAD*(16*(firstCut+secondCut)-6*lift+32*slam),RAD*(5*(firstCut-secondCut)));
        }else if(SanctumPose.armBone(bone)){
            // High and wide during the load; the elbow and palm then descend across the flank.
            float liftAngle=side<0?112:108;
            m.rotateYXZ(RAD*side*(22*wind-6*cut-8*lift+9*slam),
                    RAD*(-72*wind-26*cut-liftAngle*lift-16*slam),
                    RAD*side*(29*wind+5*cut+17*lift+13*slam));
        }else if(SanctumPose.handBone(bone)){
            m.rotateYXZ(RAD*side*(16*wind-25*cut+6*lift),
                    RAD*(-13*wind+22*cut-10*lift+37*slam),RAD*side*(7*wind-15*cut+8*slam));
        }else if(bone.startsWith("angel_wing_")){
            m.rotateY(RAD*side*(14*wind-17*cut-15*lift+18*slam)).rotateZ(RAD*side*(10*lift-15*slam));
        }else if(bone.equals("head")){
            m.rotateY(RAD*(10*(secondWind-firstWind)+12*(firstCut-secondCut)))
                    .rotateX(RAD*(6*(firstCut+secondCut)-7*lift+17*slam));
        }
    }
}
