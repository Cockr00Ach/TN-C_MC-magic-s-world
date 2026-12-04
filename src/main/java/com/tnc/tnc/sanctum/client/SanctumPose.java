package com.tnc.tnc.sanctum.client;

import org.joml.Matrix4f;
import static com.tnc.tnc.sanctum.SanctumTimings.*;

/** The model files store pivots in blocks. No camera-space imitation of a moving limb. */
record SanctumPose(String form,String action,float t,float age,float speed,boolean handOnly,boolean hideHead) {
    SanctumPose(String form,String action,float t,float age,float speed,boolean handOnly){
        this(form,action,t,age,speed,handOnly,false);
    }
    static float ease(float value,float lo,float hi){
        float v=Math.max(0,Math.min(1,(value-lo)/(hi-lo)));return v*v*(3-2*v);
    }
    private static float sin(double x){return (float)Math.sin(x);}
    private static float radians(float degrees){return (float)Math.toRadians(degrees);}
    private boolean is(String s){return action.equals(s);}
    static boolean armBone(String b){return b.equals("arm_L")||b.equals("arm_R");}
    static boolean handBone(String b){return b.equals("hand_L")||b.equals("hand_R");}
    boolean visible(String bone){
        if(hideHead && bone.equals("head"))return false;
        if(is("awaken")&&form.equals("bleeding")&&bone.equals("head_tears")&&t*AWAKEN<TEARS_START)return false;
        return !bone.equals("relic_steps")||!form.equals("demon");
    }
    void animate(String b,Matrix4f m){
        if(is("gaze_lunge") && b.equals("head_jaw"))m.translate(0,-.37F*t,.22F*t).rotateX(radians(-14*t));
        if(SanctumSentinelPose.animate(this,b,m))return;
        float side=(b.endsWith("_L")||b.endsWith("_-1")||b.startsWith("左"))?-1:1;
        float slow=sin(age*.055);
        float rise=ease(t,0,.32F)*(1-ease(t,.76F,1));
        switch(form){
            case "angel","bleeding","bleeding_feral" -> {
                if(is("combo"))SanctumComboPose.at(t*COMBO).animate(b,(int)side,m);
                if(form.equals("angel"))cast(b,side,m);
                if(armBone(b)){
                    m.rotateZ(radians(side*slow*1.4F));
                    if(is("tears")||is("scream"))m.rotateZ(radians(-side*rise*24));
                }
                if(handBone(b))m.rotateX(radians(slow*2));
                if(b.equals("head"))m.rotateX(radians(is("tears")?-16*rise:is("scream")?-9*rise:0));
                if(is("gaze")&&b.equals("head_oculus"))m.scale(1+rise*.10F);
                if(is("scream")&&b.equals("head_jaw"))m.rotateX(radians(-11*rise));
                if(is("awaken")&&form.equals("bleeding")){
                    if(b.equals("head_oculus"))m.scale(1,.025F+.975F*ease(t*AWAKEN,EYES_START,EYES_OPEN),1);
                    if(b.equals("head_jaw")) {
                        float split = ease(t * AWAKEN, MOUTH_START, SMILE_OPEN);
                        // Fold the lips, cavity and both rows of teeth into the same seam.
                        m.translate(0, 1.68F, .055F * (1 - split))
                                .scale(.66F + .34F * split, .028F + .972F * split, 1)
                                .translate(0, -1.68F, 0);
                    }
                    if(b.contains("plumage")&&b.endsWith("cheek"))m.rotateZ(radians(side*8*(1-ease(t,.35F,.71F))));
                }
                if(is("rupture")){
                    float split=ease(t*RUPTURE,ARM_OUT,SHELL_SPLIT);
                    float breath=ease(t*RUPTURE,0,FINGERS)*(1-ease(t*RUPTURE,ARM_OUT,SHELL_SPLIT));
                    if(b.equals("torso"))m.rotateY(radians(sin(age*.67)*split*3));
                    if(b.equals("pectorale"))m.translate(2.4F*split,2*split,3*split).rotateZ(radians(-17*split));
                    if(b.startsWith("angel_wing_"))m.rotateZ(radians(side*25*split));
                    if(b.startsWith("arm_")){
                        float recoil=ease(t*RUPTURE,10,48);
                        m.rotateY(radians(side*12*recoil)).rotateZ(radians(side*(16*recoil+18*split)));
                    }
                    if(b.equals("head"))m.rotateX(radians(-15*breath+21*split)).rotateZ(radians(-8*split));
                }
            }
            case "demon" -> {
                if(!handOnly)SanctumDemonMotion.pose(this,b,m);
            }
        }
    }

    private static float window(float frame,float start,float peak,float hold,float end){
        return ease(frame,start,peak)*(1-ease(frame,hold,end));
    }

    private void cast(String bone,float side,Matrix4f m){
        boolean left=side<0, arm=armBone(bone), hand=handBone(bone);
        boolean wing=bone.startsWith("angel_wing_");
        switch(action){
            case "pillars" -> {
                // Gather over the left palm, suspend, then release on the pillar hit at tick 30.
                float frame=t*44;
                float gather=window(frame,left?1:4,left?17:19,23,35);
                float release=window(frame,24,30,32,44);
                if(arm) m.rotateYXZ(radians((left?22:-11)*gather),
                        radians((left?-58:-24)*gather+(left?12:7)*release),
                        radians(side*(8*gather+4*release)));
                else if(hand) m.rotateYXZ(radians((left?-15:14)*gather),
                        radians(-18*gather+28*release),radians(-side*10*gather));
                else if(bone.equals("head")) m.rotateY(radians(-8*gather)).rotateX(radians(9*gather+6*release));
            }
            case "prayer" -> {
                // Keep the bow through the three rings. Each wrist answers the shockwave on its launch tick.
                float frame=t*107;
                float bow=window(frame,0,12,61,102);
                float ring=window(frame,11,14,15,22)+window(frame,32,35,36,43)+window(frame,53,56,57,64);
                if(arm) m.rotateYXZ(radians((left?10:-5)*bow),
                        radians(-36*bow+6*ring),radians((left?6:7)*bow+side*4*ring));
                else if(hand) m.rotateYXZ(radians(side*9*bow),
                        radians(14*bow+21*ring),radians(-side*11*bow));
                else if(bone.equals("head")) m.rotateX(radians(18*bow+4*ring));
                else if(wing) m.rotateZ(radians(-side*(6*bow+3*ring)));
            }
            case "wings" -> {
                float frame=t*85;
                float guard=window(frame,0,15,50,82);
                // The server starts the sweep on the model's +X side and finishes on its -X side.
                float sweep=window(frame,left?27:16,left?37:24,left?43:26,left?51:34);
                float volley=window(frame,47,52,53,56);
                float thrust=window(frame,53,55,57,71);
                if(wing) {
                    // The first wing leads the t16–43 sweep, then both feathers snap at t55.
                    m.rotateY(radians(side*(19*guard-56*sweep+15*volley-16*thrust)))
                            .rotateZ(radians(side*(16*guard-16*sweep+10*volley-13*thrust)));
                } else if(arm) m.rotateYXZ(radians(-side*8*guard),
                        radians(-47*guard-6*thrust),radians(side*5*guard));
                else if(hand) m.rotateX(radians(15*thrust));
                else if(bone.equals("head")) m.rotateY(radians(12*window(frame,10,17,20,28)
                        -12*window(frame,24,37,42,50))).rotateX(radians(6*thrust));
            }
        }
    }
}
