package com.tnc.tnc.world.ink.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.world.phys.Vec3;

/** Pressure-shaped cubic brushwork in paper coordinates. Reused on the ground and upright in the sky. */
final class InkBestiary {
    private final VertexConsumer out;
    private final PoseStack.Pose pose;
    private final float alpha;
    InkBestiary(VertexConsumer out,PoseStack stack,float alpha){this.out=out;pose=stack.last();this.alpha=alpha;}
    private void line(double x,double y,double u,double v,double a,double b,double endX,double endY,
                      double weight,double gray){
        Vec3 last=new Vec3(x,0,y),left=last,right=last;
        for(int i=1;i<=14;i++){
            double t=i/14.,s=1-t;
            Vec3 p=new Vec3(s*s*s*x+3*s*s*t*u+3*s*t*t*a+t*t*t*endX,0,
                    s*s*s*y+3*s*s*t*v+3*s*t*t*b+t*t*t*endY);
            double width=weight*Math.pow(Math.sin(t*Math.PI),.71)*(1.16-.42*t);
            Vec3 n=new Vec3(p.z-last.z,0,last.x-p.x).normalize().scale(width);
            Vec3 l=p.add(n),r=p.subtract(n);
            InkCraneRitualVisuals.quad(out,pose,left,l,r,right,(float)gray,alpha);
            left=l;right=r;last=p;
        }
    }
    void crane(){
        // Lifted primaries and the white gaps between them are part of the silhouette.
        for(int i=0;i<10;i++){
            line(1,1,2,-2,4+i*.32,-3,1.7+i*.82,-9+i*.83,.55,.055+i*.016);
            line(0,1,-2,.8,-5,-1,-9+i*.56,-4+i*.52,.41,.14+i*.012);
        }
        line(-2,1,0,.2,2,2,6,2,1.4,.02);
        line(-1,1,-4,.6,-.8,-4,-4,-4,.42,.02);
        line(-3,-3.6,-4,-4.6,-5,-3.6,-7,-3,.24,.02);
        line(-4,-4,-3,-4.8,-3,-4.8,-2,-5,.14,.19);
        line(1,1,4,3,7,3,10,4,.11,.05);
        line(2,1,4,2,6,3,10,3,.09,.06);
        for(int i=0;i<4;i++)line(.2,.6,1,-i,3,-1-i,4,-2-i,.07,.92);
    }
    void tiger(){
        // Leaping profile: two reaching paws, trailing hocks, shoulder stripes and a hooked tail.
        line(-5,-.4,-3,-4,3,-2,6,0,2.25,.045);
        line(-7,0,-6,-2,-5,-2,-3,-1,1.44,.025);
        line(-6,-1,-6,-4,-5,-2,-4,-1,.46,.02);
        line(-4,0,-5,2,-9,1,-10,3,.65,.045);
        line(-3,0,-3,2,-6,3,-7,4,.46,.08);
        line(2,-1,6,0,3,2,9,3,.85,.04);
        line(3,-1,5,1,6,-.6,10,1,.57,.12);
        line(4,-1,10,1,11,-6,7,-4,.29,.07);
        line(7,-4,6,-3,7,-2,8,-3,.2,.08);
        for(int i=0;i<7;i++){
            line(-2,-2,-2,-4,1,-4,2+i*1.07,-8+i*.77,.64,.04+i*.019);
            line(-2+i,-2.3,-2+i,-1.5,-1+i,-1,-2+i,.24,.17,.88);
        }
        line(-6.4,-1.25,-6,-1,-5.9,-1,-5.6,-1.4,.124,1);
        for(int i=0;i<3;i++)line(-9,2.4,-9,2.7,-9.8+i*.25,3,-10+i*.36,3.6,.104,.04);
    }
    void dragon(){
        line(-8,-1,-1,-11,9,-6,6,0,1.32,.03);
        line(6,-.22,4,5,-4,-1,-4,4,1.08,.045);
        line(-4,3.8,-4,9,9,7,12,1,.56,.09);
        line(-10,1,-9,-1,-7,-1,-5,-3,1.18,.018);
        line(-10,1,-8,1,-8,2,-6,-.7,.33,.03);
        for(int i=0;i<8;i++){
            line(-8,-1,-7,-2,-7+i*.35,-3,-8+i*.77,-5.5+.4*i,.29,.045+i*.022);
            line(-5+i*1.36,-4-Math.sin(i*.4),-5+i*1.36,-5.4,-4+i*1.36,-6,-4+i*1.36,-7.2+.5*Math.cos(i),.18,.08);
        }
        for(int s:new int[]{-1,1}){
            line(-9,.4,-13,s*3,-12,-s*4,-14,-s*2,.073,.045);
            line(-7,-2,-7,-3,-9+s,-4,-8+s,-5.9,.14,.03);
            line(3,-1,5,3,7,4,8,3,.27,.07);
        }
        line(-8.8,-.6,-8,-.1,-8,-.3,-7.5,-1,.125,1);
        line(-6,-2,.4,-7,7,-5,5,0,.13,.87);
        line(6,.2,3,3,-3,.3,-3,3,.084,.84);
        for(int i=0;i<5;i++)line(8,5,10,4,11,3,10+i,1-i*.55,.23,.1+i*.05);
    }
    void eye(double open){
        for(int s:new int[]{-1,1}){
            line(-12,-1,-4,-open*5*s,4,-open*5*s,12,-1,.56,.022);
            line(-10,-1,-3,-open*4*s,3,-open*4*s,10,-1,open*1.13,.92);
            for(int i=0;i<5;i++)line(-9+i*4,-open*2.3,-8+i*4,-open*4,-6+i*4,-open*4,-5+i*4,-open*6,.2,.09);
        }
        line(0,-open*3.6,1,0,-1,0,0,open*3.6,open*1.25,.004);
        line(-.7,-open*1.6,-.6,-open,-.7,-open,-.6,-open*.5,.19,1);
    }
    void pine(){
        line(0,0,-1,-3,1.5,-4,.5,-7,.19,.045);
        for(int j=0;j<6;j++){
            double side=j%2==0?1:-1,y=-2-j*.77,end=(3.5-j*.36)*side;
            line(.25,y,.8*side,y+.2,end*.8,y-.25,end,y-.7,.12,.09);
            for(int k=0;k<3;k++){
                double x=end*(.55+.2*k);
                line(x-.87,y-.46,x-.37,y-1.25,x+.44,y-1.13,x+.91,y-.7,.35-k*.061,.08+k*.06);
            }
        }
    }
}
