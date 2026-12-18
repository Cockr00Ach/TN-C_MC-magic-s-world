package com.tnc.tnc.warrior.client;

/** Unwrapped rotation and palm path for a short recovery or extended idle flourish. */
record StaffFlower(float spin,float bank,float cross,float rise,float push,float release,float pass) {
    static final StaffFlower REST=new StaffFlower(0,0,0,0,0,0,0);
    static final int SHORT=28, LONG=46;

    private static float ease(float x){
        x=Math.max(0,Math.min(1,x));
        return x*x*(3-2*x);
    }

    static StaffFlower sample(int tick,boolean extended,int variant){
        int length=extended?LONG:SHORT;
        if(tick<=0 || tick>=length)return REST;
        float direction=(variant&1)==0?1:-1;
        float u=ease((tick-2f)/(length-4));
        float weight=ease(tick/5f)*ease((length-tick)/5f);
        float release=ease(tick/3f)*ease((length-tick)/3f);
        double phase=u*Math.PI*(extended?4:2);
        float swing=(float)Math.sin(phase)*direction;
        float loop=(float)Math.sin(2*phase)*direction;
        float across=(1-(float)Math.cos(phase))*.5f;
        // Catch at the opposite shoulder. The other hand takes the centre as the
        // pole tips through vertical and yields again on the outward sweep.
        float pass=ease((across-.62f)/.34f)*weight;
        return new StaffFlower(direction*(extended?1800:1080)*u,
                weight*(44*swing-12*loop),weight*(.045f+.31f*across-.09f*swing),
                weight*(.055f+.095f*loop+.04f*across),weight*(.11f+.055f*swing),
                release,pass);
    }

    StaffFlower blend(StaffFlower b,float t){
        if(this==REST && b==REST)return REST;
        // The final sample is an exact number of revolutions. Never interpolate
        // that number back to zero through the preceding turns.
        float angle=b==REST?0:spin+(b.spin-spin)*t;
        return new StaffFlower(angle,bank+(b.bank-bank)*t,cross+(b.cross-cross)*t,
                rise+(b.rise-rise)*t,push+(b.push-push)*t,
                release+(b.release-release)*t,pass+(b.pass-pass)*t);
    }
}
