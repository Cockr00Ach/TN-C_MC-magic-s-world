package com.tnc.tnc.world.ink;

import net.minecraft.world.phys.Vec3;

/** Arc-length history of the moving neck. Angles are unwrapped before blending across north. */
public final class InkDragonSpine {
    private static final int SIZE=512;
    private final Vec3[] positions=new Vec3[SIZE];
    private final double[] distance=new double[SIZE], headings=new double[SIZE];
    private int cursor,count;
    private long last=Long.MIN_VALUE;
    private double angle,turn,speed;
    private final float[][] bones=new float[5][2049];
    public static double wrap(double a){return Math.atan2(Math.sin(a),Math.cos(a));}
    public void record(long tick,Vec3 head,float yaw){
        if(last==tick)return;
        double back=Math.toRadians(yaw-90);
        if(count==0||tick<last||tick-last>15||positions[cursor].distanceToSqr(head)>80*80){
            cursor=0;count=1;positions[0]=head;distance[0]=0;headings[0]=angle=back;turn=speed=0;last=tick;return;
        }
        turn=turn*.82+wrap(back-angle)*.18;
        long elapsed=tick-last;
        angle+=wrap(back-angle);last=tick;
        Vec3 delta=positions[cursor].subtract(head);
        double d=delta.horizontalDistance();
        speed+=.12*(Math.min(2.4,d<.45?0:d/elapsed)-speed);
        if(d<.45)return;
        int i=(cursor+1)%SIZE;
        double tangent=angle+Math.max(-.85,Math.min(.85,wrap(Math.atan2(delta.z,delta.x)-angle)));
        headings[i]=headings[cursor]+wrap(tangent-headings[cursor])*.21;
        distance[i]=distance[cursor]+d;positions[i]=head;
        cursor=i;count=Math.min(SIZE,count+1);
    }
    public double turn(){return turn;}
    /** Follow the actual trail at equal arc distances. Limit curvature, not the
     * absolute heading: after a turn the end can still face the old direction. */
    public void trail(float yaw,float spacing,float[] bending,float[] height){
        int j=0;
        double heading=Math.toRadians(yaw-90),bend=0,up=0;
        for(int i=0;i<bending.length;i++){
            double len=i*spacing,wanted=distance[cursor]-len*InkDragonCombatRules.BODY_SCALE;
            while(j+1<count&&distance[(cursor-j-1+SIZE)%SIZE]>wanted)j++;
            int a=(cursor-j+SIZE)%SIZE,b=j+1<count?(a+SIZE-1)%SIZE:a;
            double f=a==b?0:Math.min(1,Math.max(0,(distance[a]-wanted)/(distance[a]-distance[b])));
            double old=headings[a]+(headings[b]-headings[a])*f;
            double gain=count<2?0:InkScrollRules.ease(len/5);
            double change=wrap(old-heading-bend)*gain*.085;
            bend+=Math.max(-.088*spacing,Math.min(.088*spacing,change));
            if(count>1){
                double y=positions[a].y+(positions[b].y-positions[a].y)*f;
                up+=.075*(Math.max(-1.3,Math.min(3.3,(y-positions[cursor].y)/6))-up);
            }
            bending[i]=(float)bend;
            height[i]=(float)(up*gain);
        }
    }
    public float flightSpeed(){return (float)Math.min(1,speed/1.45);}
    /** Offsets in local z/y/x followed by cross-section sine and cosine-minus-one. */
    public float[][] sample(double age,float yaw,boolean grounded,double follow){
        double heading=Math.toRadians(yaw-90),dir=0,x=-4,z=0;
        int j=0;
        for(int i=448;i<2049;i++){
            double len=(i-448)/16.,w=InkScrollRules.ease(len/10),tail=InkScrollRules.ease((len-12)/54);
            double wanted=count==0?0:distance[cursor]-len*InkDragonCombatRules.BODY_SCALE;
            while(j+1<count&&distance[(cursor-j-1+SIZE)%SIZE]>wanted)j++;
            int a=(cursor-j+SIZE)%SIZE,b=j+1<count?(a+SIZE-1)%SIZE:a;
            double f=a==b?0:Math.min(1,Math.max(0,(distance[a]-wanted)/(distance[a]-distance[b])));
            double old=headings[a]+(headings[b]-headings[a])*f;
            double gain=count<2||grounded?0:follow*w;
            double goal=wrap(old-heading);
            // Follow the bend continuously, including a full turn, without folding the neck on itself.
            double next=dir+wrap(goal-dir);
            double amount=Math.min(1,gain);
            double delta=wrap(next-dir)*amount*.12;
            dir+=Math.max(-.011,Math.min(.011,delta));
            double sin=Math.sin(dir),cos=Math.cos(dir);
            if(i>448){x+=cos/16;z+=sin/16;}
            double side=grounded?0:Math.sin(len*.17-age*.085)*w*(1.2+1.6*tail);
            double rise=grounded?0:(Math.sin(len*.13-age*.06)*1.15+Math.sin(len*.27-age*.11)*.25)*w;
            if(gain>0){
                double oldY=positions[a].y+(positions[b].y-positions[a].y)*f;
                rise+=gain*Math.max(-1.8,Math.min(2,(oldY-positions[cursor].y)/6));
            }
            bones[0][i]=(float)(z+side*cos);bones[1][i]=(float)rise;
            bones[2][i]=(float)(x+4-len-side*sin);bones[3][i]=(float)sin;bones[4][i]=(float)(cos-1);
        }
        return bones;
    }
}
