package com.tnc.tnc.warrior.forge;

/** The authored billet mesh section, shared by world geometry, target markers and impact particles. */
public record ForgeBilletSection(ForgeBilletSection.Point far, ForgeBilletSection.Point back,
                                 ForgeBilletSection.Point ridge, ForgeBilletSection.Point belly,
                                 ForgeBilletSection.Point near, ForgeBilletSection.Point underNear,
                                 ForgeBilletSection.Point underFar) {
    public static final float ANVIL_FACE = 13f / 16;
    public static final float ANVIL_TOP = ANVIL_FACE + .002f;
    private static final float[] STATIONS = {0, .09f, .18f, .24f, .32f, .42f, .54f, .66f, .77f, .87f, .94f, 1};

    public record Point(float x, float y, float z) {
        Point towards(Point next, float t) {
            return new Point(lerp(x,next.x,t), lerp(y,next.y,t), lerp(z,next.z,t));
        }
    }

    public static int stationCount() { return STATIONS.length; }
    public static float station(int index) { return STATIONS[index]; }
    private static float clamp(float value) { return Math.max(0, Math.min(1, value)); }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    private static float smooth(float t) { t = clamp(t); return t * t * (3 - 2 * t); }

    public static float height(ForgePattern type, float phase) {
        phase = clamp(phase);
        return type == ForgePattern.MACE ? lerp(.195f,.165f,phase)
                : type == ForgePattern.SPEAR ? lerp(.121f,.084f,phase) : lerp(.127f,.062f,phase);
    }

    public static float impactScale(boolean heavy, float age) {
        return age >= 0 && age < 4 ? 1 - (1 - smooth(age / 4)) * (heavy ? .22f : .10f) : 1;
    }

    /** Interpolate the actual authored station mesh, rather than a second analytic curve between stations. */
    public static ForgeBilletSection at(ForgeSession session, float u) {
        u = clamp(u);
        for (int i = 1; i < STATIONS.length; i++) {
            if (u <= STATIONS[i]) {
                var a = profile(session,STATIONS[i-1]);
                var b = profile(session,STATIONS[i]);
                return a.towards(b,(u-STATIONS[i-1])/(STATIONS[i]-STATIONS[i-1]));
            }
        }
        return profile(session,1);
    }

    public static Point strikeContact(ForgeSession session, int zone, boolean heavy) {
        Point ridge = at(session,(Math.max(0,Math.min(2,zone))+.5f)/3).ridge;
        return new Point(ridge.x,ANVIL_TOP + ridge.y * impactScale(heavy,0),ridge.z);
    }

    private ForgeBilletSection towards(ForgeBilletSection next, float t) {
        return new ForgeBilletSection(far.towards(next.far,t),back.towards(next.back,t),ridge.towards(next.ridge,t),
                belly.towards(next.belly,t),near.towards(next.near,t),underNear.towards(next.underNear,t),underFar.towards(next.underFar,t));
    }

    private static ForgeBilletSection profile(ForgeSession s, float u) {
        float length = (float)s.pattern.workLength(s.profileStep());
        float x = (float)s.pattern.workStart(s.profileStep()) + length*u;
        float phase = clamp(s.profileStep()/12f), h = height(s.pattern,phase);
        float stock = switch(s.pattern) {
            case MACE -> .115f;
            case GUANDAO -> .137f;
            case SPEAR -> .081f;
            default -> .102f;
        };
        float far=stock,near=stock,curve=0,spine=.5f,bevel=.24f;
        float leaf=(float)Math.sin(Math.PI*clamp((u-.18f)/.82f));
        switch(s.pattern) {
            case JIAN -> {
                float shoulder=smooth((u-.16f)/.11f),taper=1-.97f*smooth((u-.71f)/.29f);
                far=near=(.046f+shoulder*(.046f-.017f*u))*taper;
                h*=1-phase*.74f*smooth((u-.67f)/.33f);
            }
            case GUANDAO -> {
                float shoulder=smooth((u-.13f)/.18f),hook=1-smooth(Math.abs(u-.32f)/.12f);
                float point=1-.975f*smooth((u-.76f)/.24f);
                far=(.055f+.041f*shoulder+hook*.036f)*point;
                near=(.046f+.238f*leaf*shoulder)*point;
                curve=-.155f*phase*u*u;spine=.30f;bevel=.42f;
                h*=1-phase*.77f*smooth((u-.72f)/.28f);
            }
            case SPEAR -> {
                float socket=1-smooth((u-.17f)/.13f);
                far=near=.040f*socket+(.018f+.135f*leaf)*(1-socket);
                far*=1-.84f*smooth((u-.84f)/.16f);near=far;
                h*=1-phase*.78f*smooth((u-.45f)/.55f);bevel=.31f;
            }
            case MACE -> {
                far=near=.093f-.033f*u+.014f*smooth((u-.83f)/.11f);
                bevel=.085f;h*=1-.29f*phase*u;
            }
        }
        if (s.handForged) {
            float position = Math.max(0,Math.min(s.worked.length-1,u*s.worked.length-.5f));
            int index = (int)position;
            float local = lerp(s.worked[index],s.worked[Math.min(index+1,s.worked.length-1)],position-index) / 100f;
            phase = local;
            h = lerp(.17f, h * .68f, local);
            stock *= 1 - .23f * local;
        }
        float shape=.32f+.68f*phase;
        far=lerp(stock,far,shape);near=lerp(stock,near,shape);
        float region=Math.max(0,Math.min(2,u*3-.5f));int zone=(int)region;
        float error=lerp((float)s.deviation[zone],(float)s.deviation[Math.min(2,zone+1)],smooth(region-zone))*.00048f;
        float left=.5f+curve+error-far,right=.5f+curve+error+near;
        float mid=lerp(left,right,lerp(.5f,spine,shape)),lip=s.pattern==ForgePattern.MACE?.46f:.32f;
        return new ForgeBilletSection(new Point(x,h*lip,left),new Point(x,h*.78f,lerp(left,mid,bevel)),new Point(x,h,mid),
                new Point(x,h*.72f,lerp(right,mid,bevel)),new Point(x,h*lip,right),
                new Point(x,0,lerp(right,mid,.45f)),new Point(x,0,lerp(left,mid,.45f)));
    }
}
