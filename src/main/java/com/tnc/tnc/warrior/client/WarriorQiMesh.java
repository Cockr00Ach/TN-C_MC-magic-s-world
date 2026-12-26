package com.tnc.tnc.warrior.client;

import static java.lang.Math.*;
import com.tnc.tnc.warrior.WarriorWaveStyle;

/** Local axes are across, up and along the attack. The preview uses this same vertex stream. */
final class WarriorQiMesh {
    enum Form {
        VERTICAL(13), SWEEP(11), CUT(8), QUAKE(18), CRESCENT(12);
        final int ticks;
        Form(int ticks) { this.ticks=ticks; }
    }
    record P(double x, double y, double z) {
        P add(P b) { return offset(b.x,b.y,b.z); }
        P offset(double a,double b,double c) { return new P(x+a,y+b,z+c); }
        P mul(double s) { return new P(x*s,y*s,z*s); }
    }
    interface Output { void vertex(boolean light,P point,int rgb,double opacity); }
    interface Floor { double height(double x,double z); }
    private final Output out;
    private final Floor floor;
    private final boolean detail;
    private final double age, fade;
    private final int edge, jade, white, core, shell;
    private static final int GOLD=0xff9f31, HOT=0xffcf6f;
    private static final P X=new P(1,0,0), Y=new P(0,1,0);

    WarriorQiMesh(Output out,Floor floor,boolean detail,double age,double fade,int core,int shell) {
        this.out=out; this.floor=floor; this.detail=detail; this.age=age; this.fade=clamp(fade);
        this.core=core; this.shell=shell;
        edge=mix(shell,0x134770,.34);
        jade=mix(mix(shell,core,.32),0x52e9ff,.42);
        white=mix(core,0xf2ffff,.76);
    }
    void draw(Form form,int sign,WarriorWaveStyle.Pattern pattern) {
        if(fade<=0)return;
        if(pattern==null || form==Form.QUAKE) {
            draw(form,sign);
            return;
        }
        if(pattern.style()==WarriorWaveStyle.SWORD)draw(form,sign);
        new WarriorWeaponQi(this,detail,age,core,shell,pattern.variant()).draw(pattern.style(),form,sign);
    }
    void draw(Form form, int sign) {
        if(fade<=0)return;
        switch(form) {
            case VERTICAL -> spire();
            case SWEEP, CUT -> arc(form==Form.SWEEP,sign);
            case CRESCENT -> crescent(sign);
            case QUAKE -> quake();
        }
    }
    static double clamp(double v) {return max(0,min(1,v));}
    static double ease(double t) {return 1-pow(1-clamp(t),3);}
    static int mix(int a,int b,double f) {
        int rgb=0;
        for(int i=0;i<=16;i+=8)rgb|=(int)round(((a>>i)&255)*(1-f)+((b>>i)&255)*f)<<i;
        return rgb;
    }
    private void v(boolean light,P p,int c,double a) {out.vertex(light,p,c,clamp(a*fade));}
    void band(boolean light,P a,P b,P c,P d,int first,int last,
                      double near,double far,double left,double right) {
        v(light,a,first,near*left); v(light,b,first,near*right);
        v(light,c,last,far*right); v(light,d,last,far*left);
    }
    /** Tapered line, with a separate soft skirt on each side of the cutting edge. */
    void stroke(P a,P b,P wa,P wb,int color,double power) {
        band(true,a.add(wa),b.add(wb),b.add(wb.mul(-1)),a.add(wa.mul(-1)),color,color,power,power,1,1);
    }
    void shine(P p,double r,int c) {
        for(int i=0;i<8;i++){
            double t=PI*i/4, u=t+PI/4;
            band(true,p,p,p.offset(r*cos(t),r*sin(t),0),p.offset(r*cos(u),r*sin(u),0),c,c,.42,0,1,1);
        }
        stroke(p.offset(-r*1.6,0,0),p,Y.mul(0),Y.mul(.032*r),white,.95);
        stroke(p,p.offset(r*1.6,0,0),Y.mul(.032*r),Y.mul(0),white,.95);
        stroke(p.offset(0,-r,0),p,X.mul(0),X.mul(.043*r),white,.95);
        stroke(p,p.offset(0,r,0),X.mul(.043*r),X.mul(0),white,.95);
    }

    // Each half has a folded face, a bevel and a trailing sheet. The point opens before the wisps.
    private void spire() {
        double h=3.12*(.32+.68*ease(age/2.1));
        int n=detail?32:14;
        for(int s=-1;s<=1;s+=2){
            P spine=null,lip=null,veil=null;
            double last=0;
            for(int i=0;i<=n;i++){
                double t=(double)i/n, k=clamp((1-t)*7), belly=sin(PI*t);
                double width=(.14+.085*belly+.09*clamp((t-.8)*7)+.23*pow(1-t,8))*k;
                P p=new P(0,h*t,.13*belly);
                P q=new P(s*width,h*t,-.09*belly);
                P r=q.offset(s*(.24+.11*cos(t*11+s+age*.5)+.67*pow(1-t,5))*k,0,
                        -k*(.45+.16*sin(t*19-age*.7+s)));
                if(i>0){
                    band(false,lip,q,r,veil,jade,edge,.52,0,last,k);
                    band(false,spine,p,q,lip,white,s>0?jade:edge,.94,.6,1,1);
                    band(true,spine,p,r,veil,jade,edge,.32,0,1,1);
                    stroke(spine,p,X.mul(.024*last),X.mul(.024*k),white,.96);
                    stroke(lip,q,X.mul(.016*last),X.mul(.016*k),white,.88);
                }
                spine=p;lip=q;veil=r;last=k;
            }
            if(!detail)continue;
            // Asymmetric updrafts and two curling waves peeling away from the foot.
            for(int j=0;j<8;j++){
                P a=null,aw=null;
                for(int i=0;i<=18;i++){
                    double u=i/18., t=u*(.4+.5*abs(sin(j*7.1+s)));
                    double x=(.18+.075*j)*(1-t)+.105*sin(8*t+j*.92+s-age*.43)+.64*pow(1-u,6);
                    P b=new P(s*x,h*t,-.15-.11*j-.14*cos(9*t+s));
                    P w=X.mul((j%3==0?.046:.013)*pow(sin(PI*u),1.5));
                    if(i>0)stroke(a,b,aw,w,j%3==0?jade:white,.50);
                    a=b;aw=w;
                }
            }
            for(int j=0;j<2;j++){
                P a=null,aw=null;
                for(int i=0;i<=24;i++){
                    double u=i/24., t=u*4.75, k=1-.64*u;
                    double x=(1-cos(t)*k)*(.67+j*.37)*(.6+.4*ease(age/4));
                    double curl=(.24+.16*j)*(1.12-sin(t)*k)+u*.22;
                    P b=new P(s*x,curl+.08*sin(u*10+age*.52+s)-.15,-j*.44-.28*u);
                    P w=new P(.038*s*cos(t),.053+.029*sin(u*13+s),.03).mul(sin(u*PI));
                    if(i>0){
                        band(false,a,b,b.add(w.mul(-3)),a.add(aw.mul(-3)),jade,edge,.55,0,1,1);
                        stroke(a,b,aw,w,j==0?white:jade,.52);
                    }
                    a=b;aw=w;
                }
            }
        }
        shine(new P(0,.09,0),.64,white);
        if(detail)shine(new P(0,h-.04,0),.17,jade);
    }

    private P curve(double t,boolean sweep,int sign) {
        double k=1-t*t;
        return sweep ? new P(sign*1.94*t,1.1-.21*k+.12*t,.52-1.09*k)
                : new P(sign*1.56*t,1.12+.97*t-.31*k,.42*k-.18);
    }
    private void arc(boolean sweep,int sign){
        P across=sweep?new P(0,.46,.89):new P(-.45*sign,.76,-.52);
        int n=detail?42:18;
        double reach=ease(age/1.75), start=-1+.46*clamp((age-3)/5), end=-.4+1.4*reach;
        P[] a=new P[6],b=new P[6];
        double prev=0;
        for(int i=0;i<=n;i++){
            double u=(double)i/n, t=start+(end-start)*u, k=pow(sin(PI*u),.78)*(.52+.82*u);
            P p=curve(t,sweep,sign);
            b[0]=p.add(across.mul(-.18*k)); b[1]=p;
            b[2]=p.add(across.mul(.055*k)); b[3]=p.add(across.mul(.23*k));
            b[4]=p.add(across.mul(k*(.49+.07*sin(17*t-age))));
            b[5]=p.add(across.mul(k*(.87+.13*cos(t*21+age)+.11*sin(t*37-age))));
            double alpha=pow(k,.38);
            if(i>0){
                band(true,a[1],b[1],b[0],a[0],jade,edge,.62,0,prev,alpha);
                band(false,a[1],b[1],b[2],a[2],white,white,1,1,prev,alpha);
                band(false,a[2],b[2],b[3],a[3],white,jade,.96,.73,prev,alpha);
                band(false,a[3],b[3],b[4],a[4],jade,edge,.73,.32,prev,alpha);
                band(false,a[4],b[4],b[5],a[5],edge,edge,.32,0,prev,alpha);
                band(true,a[1],b[1],b[4],a[4],white,jade,.63,0,prev,alpha);
            }
            P[] swap=a;a=b;b=swap;prev=alpha;
        }
        if(!detail)return;
        // Split ends of a brush stroke. All filaments follow the moving blade, never the camera.
        for(int j=0;j<14;j++){
            double lo=start+(end-start)*(.02+.44*(.5+.5*sin(j*3.82)));
            double hi=end-(end-start)*(.02+.29*(.5+.5*cos(j*1.74)));
            P p=null,w=null;
            for(int i=0;i<=16;i++){
                double u=i/16.,t=lo+(hi-lo)*u;
                double offset=(j<3?-.11-j*.09:.05*j)*(1-t*t)+.065*sin(9*t+j-age*.7);
                P q=curve(t,sweep,sign).add(across.mul(offset)).offset(0,.043*cos(t*12+j),-.05*(j%4));
                P width=across.mul((j%4==0?.027:.011)*sin(u*PI));
                if(i>0)stroke(p,q,w,width,j%3==0?white:jade,.63);
                p=q;w=width;
            }
        }
        if(sweep){
            // A broken return stroke curls round the back of the crescent.
            for(int j=0;j<3;j++){
                P last=null,w=null;
                for(int i=0;i<=26;i++){
                    double u=i/26.,angle=.3+u*(1.87+.24*j)+age*.048;
                    double r=1.83-.12*j+.065*sin(7*u+j);
                    P p=new P(-sign*r*cos(angle),1.01+.05*j+.09*sin(6*u+j),.32+r*.49*sin(angle));
                    P width=across.mul((j==0?.058:.016)*sin(PI*u));
                    if(i>0)stroke(last,p,w,width,j==1?white:jade,.39);
                    last=p;w=width;
                }
            }
        }
        shine(curve(end-.18,sweep,sign),.24,white);
    }

    /**
     * A thrown scimitar-shaped blade.  The mesh is a thick crescent with a bright
     * cutting lip, so its silhouette remains readable while it travels edge-on.
     */
    private void crescent(int sign) {
        int n=detail?44:22;
        double roll=sign*(.25+.27*sin(age*.56)), spread=.65+.35*ease(age/1.45);
        P across=new P(cos(roll),sin(roll),0), up=new P(-sin(roll),cos(roll),0);
        P edge0=null,ridge0=null,back0=null,halo0=null,flare0=null;
        double prev=0;
        for(int i=0;i<=n;i++){
            double t=2.0*i/n-1, belly=1-t*t, width=pow(max(0,belly),.88);
            // The two points trail the convex cutting edge, even from overhead.
            P lip=across.mul(2.06*t*spread).offset(0,.87+.81*belly,.19-1.75*t*t);
            P ridge=lip.add(up.mul(-.105*width)).offset(0,0,-.14*width);
            P back=lip.add(up.mul(-.54*width)).offset(0,0,-.86*width);
            P halo=lip.add(up.mul(.27*width)).offset(0,0,.24*width);
            P flare=back.add(up.mul(-.26*width)).offset(0,0,-.75*width);
            double power=pow(max(0,belly),.22);
            if(i>0){
                band(false,back0,back,ridge,ridge0,edge,jade,.43,.94,prev,power);
                band(false,ridge0,ridge,lip,edge0,white,white,1,.96,prev,power);
                band(true,edge0,lip,halo,halo0,jade,jade,.85,0,prev,power);
                band(true,back0,back,flare,flare0,edge,jade,.44,0,prev,power);
                band(true,ridge0,ridge,back,back0,white,jade,.65,0,prev,power);
            }
            prev=power;edge0=lip;ridge0=ridge;back0=back;halo0=halo;flare0=flare;
        }
        if(!detail)return;
        for(int j=-2;j<=2;j++){
            double t=j*.38;
            P a=null,wa=null;
            for(int i=0;i<=14;i++){
                double u=i/14.0;
                P p=across.mul(2*t*(1-.24*u)).offset(0,1.44-.62*t*t,-.31-1.7*t*t)
                        .offset(.12*u*sin(age+j),-.28*u+.11*sin(6*u+age+j),-(2.3+.8*cos(j*3))*u);
                P w=up.mul(.012*pow(1-u,.8));
                if(i>0)stroke(a,p,wa,w,j%2==0?white:jade,.34);
                a=p;wa=w;
            }
        }
        shine(new P(0,1.66,.15),.29,white);
    }

    private P surface(double x,double z) {
        double y=floor.height(x,z);
        return Double.isFinite(y)?new P(x,y+.032,z):null;
    }
    private P polar(double angle,double radius) {return surface(cos(angle)*radius,sin(angle)*radius);}
    private static boolean joined(P a,P b) {return a!=null && b!=null && abs(a.y-b.y)<.36;}
    private void quake(){
        double radius=.18+3.25*(1-pow(1-clamp(age/16),2));
        int n=detail?84:36;
        P a=null,b=null,c=null;
        for(int i=0;i<=n;i++){
            double t=2*PI*i/n, wobble=.039*sin(t*7+age*.7)+.023*cos(t*13-age*.4);
            double r=radius*(1+wobble*.31);
            P p=polar(t,r),q=polar(t,r*.79),s=polar(t,r*1.055);
            if(p!=null)p=p.offset(0,.07+wobble,0);
            if(joined(a,p)&&joined(b,q)&&joined(p,q)&&joined(a,b)){
                band(false,a,p,q,b,white,edge,.93,0,1,1);
                band(true,a,p,q,b,jade,jade,.68,0,1,1);
                if(joined(c,s)&&joined(p,s)&&joined(a,c))band(true,a,p,s,c,white,jade,1,0,1,1);
            }
            a=p;b=q;c=s;
        }
        for(int j=0;j<(detail?11:7);j++){
            double angle=j*2*PI/(detail?11:7)+.13*sin(j*17.);
            double length=2.6+.6*cos(j*3.6);
            P last=surface(0,0);
            P across=new P(-sin(angle),0,cos(angle));
            for(int i=1;i<=12;i++){
                double d=min(radius,i*length/12.);
                P p=polar(angle+.15*sin(i*4.3+j*7)/(1+d),d);
                if(joined(last,p)){
                    double w=.034*(1-d/(length+.2));
                    stroke(last,p,across.mul(w*1.4),across.mul(w),HOT,1);
                    stroke(last,p,across.mul(w*4),across.mul(w*3),GOLD,.32);
                    if(detail && i%4==2){
                        P fork=polar(angle+.24*sin(i+j*8.),d+.23);
                        if(joined(p,fork))stroke(p,fork,across.mul(w),across.mul(0),GOLD,.9);
                    }
                }
                last=p;
                if(d>=radius)break;
            }
        }
        if(detail){
            for(int i=0;i<22;i++)rock(i);
            // Broken arcs of spray lift off the moving rim. Leave the gaps between them open.
            for(int j=0;j<9;j++){
                P prev=null,tail=null;
                for(int i=0;i<=12;i++){
                    double u=i/12., angle=j*.698+u*.62+age*.023;
                    double r=radius*(.88+.17*u+.026*sin(7*u+j));
                    P base=polar(angle,r);
                    if(base==null){prev=null;continue;}
                    double h=sin(PI*u)*(.16+.105*cos(8*u+j+age*.44));
                    P tip=base.offset(0,h+.045,0);
                    if(joined(prev,tip) && joined(base,tail)){
                        band(false,prev,tip,base,tail,jade,edge,.52,0,1,1);
                        stroke(prev,tip,Y.mul(.017*sin(PI*(i-1)/12)),Y.mul(.017*sin(PI*u)),white,.63);
                    }
                    prev=tip;tail=base;
                }
            }
        }
        if(age<9 && surface(0,0)!=null)shine(new P(0,.12,0),.86*(1-age/9),HOT);
    }
    private void rock(int i){
        double t=(age-i%4*.78)/(8+i%6);
        if(t<=0||t>=1)return;
        double angle=i*2.39996, radius=.39+.23*(i%5)+t*1.73;
        P base=polar(angle,radius);
        if(base==null)return;
        double lift=4*t*(1-t), size=(.056+.033*(i%5))*sqrt(lift);
        P center=base.offset(0,lift*(.42+.22*(i%4)),0);
        double roll=angle+t*4;
        P axis=new P(cos(roll),sin(roll),.4).mul(size);
        P crown=new P(-sin(roll),cos(roll),0).mul(size*1.37);
        P top=center.add(crown), bottom=center.add(crown.mul(-.78)), front=center.offset(0,0,-size*.68);
        P left=center.add(axis.mul(-.66)),right=center.add(axis.mul(.81));
        band(false,top,top,left,front,0xbca57b,0x435368,1,1,1,1);
        band(false,top,top,front,right,0x869ab1,0x25374c,1,1,1,1);
        band(false,left,front,bottom,bottom,0x485060,0x151c28,1,1,1,1);
        band(false,front,right,bottom,bottom,0x26364f,0x121d2f,1,1,1,1);
        stroke(left,top,X.mul(.008),X.mul(.016),GOLD,.9);
        stroke(top,right,Y.mul(.012),Y.mul(0),HOT,.86);
    }
}
