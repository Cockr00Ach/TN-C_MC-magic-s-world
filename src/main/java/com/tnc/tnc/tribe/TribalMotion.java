package com.tnc.tnc.tribe;

/** Travel is in world X/Z. Minecraft measures yaw clockwise from positive Z. */
final class TribalMotion {
    private TribalMotion() {}
    record Step(double x,double z) {}

    static float yaw(double x,double z,float still){
        return x*x+z*z<1e-7 ? still : (float)Math.toDegrees(Math.atan2(-x,z));
    }

    // Only break stride for an incoming shot passing near this lane.
    static Step evade(double x,double z,double vx,double vz,int side){
        double speed=Math.hypot(vx,vz);
        if(speed<.25)return null;
        double along=(x*vx+z*vz)/speed;
        double cross=(z*vx-x*vz)/speed;
        if(along<=0||along>speed*22||Math.abs(cross)>3.5)return null;
        double sign=Math.abs(cross)<.35?side:Math.signum(cross);
        return new Step(-vz/speed*sign,vx/speed*sign);
    }

    // Cut off a galloping rider, vary the orbit and push away from the rail before hitting it.
    static Step choose(double x,double z,double dx,double dz,double vx,double vz,int half,
                       int side,double target,boolean aiming,Step dodge){
        double range=Math.hypot(dx,dz);
        double lead=Math.min(6,Math.max(0,range-9));
        double fx=dx+Math.max(-1,Math.min(1,vx))*lead;
        double fz=dz+Math.max(-1,Math.min(1,vz))*lead;
        double norm=Math.hypot(fx,fz);
        if(norm<.001){fx=0;fz=1;}else{fx/=norm;fz/=norm;}
        double radial=Math.max(-1.7,Math.min(1.8,(range-target)*.24));
        double ux=fx*radial-fz*side,uz=fz*radial+fx*side;
        if(dodge!=null){ux=dodge.x;uz=dodge.z;}
        double speed=dodge!=null?.57:aiming?.285:range<7||range>19?.45:.395;
        // Redirect the outward component instead of running repeatedly into a corner.
        double margin=half-4;
        if(Math.abs(x)>margin)ux=Math.copySign(Math.max(.45,Math.abs(ux)),-x);
        if(Math.abs(z)>margin)uz=Math.copySign(Math.max(.45,Math.abs(uz)),-z);
        double scale=speed/Math.max(.001,Math.hypot(ux,uz));
        return new Step(ux*scale,uz*scale);
    }
}
