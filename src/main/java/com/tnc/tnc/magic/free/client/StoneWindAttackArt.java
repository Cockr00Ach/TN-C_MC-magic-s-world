package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.client.WindBallLines;
import com.tnc.tnc.client.WindBladeQi;
import com.tnc.tnc.client.WindConstructModels;
import com.tnc.tnc.client.lightning.LightningRenderTypes;
import com.tnc.tnc.magic.TornadoLineShape;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.ClipContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.List;
import java.util.UUID;
import static com.tnc.tnc.magic.free.ElementalNetwork.*;

final class StoneWindAttackArt {
    private static final double TAU=Math.PI*2;
    private static final int SHADE=0x12646b, JADE=0x319e8a, FOAM=0x9ee8c9, EDGE=0xeaffee;
    private static final RenderType FILM=WaterEffectPass.create(LightningRenderTypes.WHITE_TEXTURE);

    private static final RenderType WIND_MIST=WaterEffectPass.create(ResourceLocation.fromNamespaceAndPath(
            "tnc","textures/effects/free_wind/wall_shear.png"));

    // These are the magic stone's actual wind-ball filaments and tornadic shell contours.
    // Keep one unrotated local mesh. Moving a pose is cheaper than rebuilding the seeded paths per frame.
    private static final List<WindBallLines.Line> ORB=WindBallLines.vortex(1,1,0,17);
    private static final List<double[][]> OUTER=TornadoLineShape.strands(0,.31,1,1,17,TornadoLineShape.OUTER);
    private static final List<double[][]> INNER=TornadoLineShape.strands(0,.31,1,1,17,TornadoLineShape.INNER);
    private record GustHit(long id,long tick,UUID owner,Vec3 at){}
    private static final GustHit[] WALL_CONTACTS=new GustHit[12];
    private static int nextContact;

    private final PoseStack pose;
    private final MultiBufferSource buffer;
    private final ElementalNetwork.Visual packet;
    private final double age,time,scale;

    private StoneWindAttackArt(PoseStack pose,MultiBufferSource buffer,ElementalNetwork.Visual packet,
                               double age,double time,double scale){
        this.pose=pose;this.buffer=buffer;this.packet=packet;this.age=age;this.time=time;this.scale=scale;
    }

    static boolean draw(PoseStack pose,MultiBufferSource buffer,ElementalNetwork.Visual p,Intent i,
                        double age,double now,double since){
        Ability a=i.ability();
        switch(a){
            case WIND_BALL,WIND_BLADE,RETURN_WIND,WIND_PRESSURE,TORNADO,GATHER,VACUUM,
                    WIND_WALL,WIND_CORRIDOR,AIR_BURST -> {}
            default -> {return false;}
        }
        if(p.phase()!=FORM && p.phase()!=ACTIVE && p.phase()!=IMPACT && p.phase()!=ARC)return false;
        var art=new StoneWindAttackArt(pose,buffer,p,age,now,i.scale());
        pose.pushPose();
        if(p.phase()==IMPACT || p.phase()==ARC){
            art.contact(a,i,since);
        }else{
            boolean form=p.phase()==FORM;
            double q=form?smooth(age/Math.max(1,p.duration())):1;
            double fade=form?Math.min(1,q*4):Math.min(1,Math.max(.12,(p.duration()-age)/7));
            art.shape(a,i,form,q,fade);
        }
        pose.popPose();
        return true;
    }

    private void shape(Ability a,Intent intent,boolean form,double q,double fade){
        Vec3 heading=packet.velocity();
        switch(a){
            case WIND_BALL -> orb(form?.25+.72*q:.83,fade);
            case WIND_BLADE,RETURN_WIND -> {
                ElementalArt.orient(pose,heading);
                double spin=a==Ability.RETURN_WIND?age*.23:-.45+.14*Math.sin(age*.17);
                pose.mulPose(Axis.ZP.rotation((float)spin));
                blade((a==Ability.WIND_BLADE?1.46:1.28)*scale*(.12+.88*q),fade);
                if(a==Ability.RETURN_WIND){
                    pose.translate(0,.04,-.21*scale);pose.mulPose(Axis.ZP.rotationDegrees(145));
                    blade(.80*scale*q,fade*.76);
                }
            }
            case WIND_PRESSURE -> {
                ElementalArt.orient(pose,heading);
                pressure(2*scale*(.22+.78*q),fade,form);
            }
            case GATHER -> drawGather(5*scale*(.30+.7*q),fade);
            case TORNADO -> tornado(form?.13+.87*q:smooth((age+2)/8),fade);
            case WIND_WALL -> wall(intent,form,q,fade);
            case VACUUM -> vacuum(form,q,fade);
            case WIND_CORRIDOR -> corridor(intent,form,q,fade);
            case AIR_BURST -> {
                if(form || age<6){
                    double compression=form?1-.56*q:.45-age*.04;
                    orb(compression,fade);
                    drawGather(1.8*scale*compression,fade);
                }
            }
            default -> {}
        }
    }

    private void orb(double size,double alpha){
        float s=(float)(size*scale);
        pose.pushPose();pose.scale(s,s,s);pose.translate(0,-.16,0);
        WindConstructModels.orb(2,time,pose,buffer);
        pose.translate(0,.16,0);pose.mulPose(Axis.YP.rotation((float)(-time*.19)));
        for(int n=0;n<ORB.size();n+=2){
            var filament=ORB.get(n);
            ribbon(filament.points(),.075*filament.widthScale(),alpha,
                    n%3==0?SHADE:JADE,n%3==0?FOAM:EDGE);
        }
        pose.popPose();
    }

    private void blade(double half,double alpha){
        if(half<.01 || alpha<.01)return;
        // Two intersecting swept skins keep the leading edge readable end-on and from the side.
        for(int sweep=0;sweep<2;sweep++){
            double[][] keel=new double[17][];
            for(int i=0;i<keel.length;i++){
                double t=i/8.0-1,bulge=1-t*t;
                keel[i]=point(t*half,-.34*half*bulge+sweep*.052*half,bulge*(.16-sweep*.22)*half);
            }
            ribbon(keel,(sweep==0?.113:.061)*half,alpha*(1-.3*sweep),SHADE,sweep==0?FOAM:JADE);
        }
        WindBladeQi.draw(buffer.getBuffer(LightningRenderTypes.BOLT),pose.last().pose(),half,(float)(.78*alpha));
    }

    private void pressure(double r,double alpha,boolean form){
        // A curved cap travels convex side first; the wake opens backwards from its outer lip.
        for(int sector=0;sector<7;sector++){
            double angle=sector*TAU/7+time*.025;
            double[][] sail=new double[13][];
            for(int n=0;n<sail.length;n++){
                double t=n/12.,theta=angle+.95*t;
                double ring=r*(.30+.68*t);
                sail[n]=point(Math.cos(theta)*ring,Math.sin(theta)*ring,r*(.59-.82*t*t));
            }
            ribbon(sail,.12*r,alpha*.83,JADE,FOAM);
            double[][] tail=new double[7][];
            for(int n=0;n<tail.length;n++){
                double t=n/6.,theta=angle+.95+.37*t;
                tail[n]=point(r*(1-.21*t)*Math.cos(theta),r*(1-.21*t)*Math.sin(theta),
                        -r*(.23+(form?.25:.84)*t));
            }
            ribbon(tail,.066*r,alpha*.78,SHADE,EDGE);
        }
    }

    private void drawGather(double reach,double alpha){
        // Tips run inwards along six flattened spirals, arriving in the same four-tick cadence as suction.
        for(int arm=0;arm<6;arm++){
            double step=fract(age*.065+arm*.173),head=.09+.75*step;
            double[][] line=new double[15][];
            for(int n=0;n<line.length;n++){
                double t=n/14.,u=head+.34*(1-t);
                double r=reach*Math.min(1,Math.max(.045,1-u));
                double theta=arm*TAU/6+u*2.2+age*.012;
                line[n]=polar(theta,r,.09+.19*Math.sin(t*Math.PI)+.09*u);
            }
            ribbon(line,.115*scale,alpha,SHADE,FOAM);
        }
        double[][] eye=new double[21][];
        for(int n=0;n<eye.length;n++){double t=n/20.;eye[n]=polar(age*.14+TAU*.88*t,scale*(.6-.42*t),.1+.28*t);}
        ribbon(eye,.092*scale,alpha,JADE,EDGE);
    }

    private void tornado(double grow,double alpha){
        double h=4.7*scale*grow,r=2.35*scale*grow;
        if(h<.03)return;
        pose.pushPose();pose.scale((float)r,(float)h,(float)r);
        pose.mulPose(Axis.YP.rotation((float)(-age*.165)));
        for(var path:OUTER)ribbon(path,.054,alpha*.94,SHADE,FOAM);
        pose.mulPose(Axis.YP.rotation((float)(-age*.055)));
        for(var path:INNER)ribbon(path,.036,alpha*.82,JADE,EDGE);
        pose.popPose();
        for(int n=0;n<5;n++){
            double t=fract(age*.023+n*.201),theta=age*.165+n*1.91+t*TAU;
            double radius=r*(.43+.65*t);
            ElementalArt.piece(pose,buffer,"wind/lifted-debris",radius*Math.cos(theta),t*h*.77+.04,
                    radius*Math.sin(theta),-theta,.24+.21*Math.sin(t*Math.PI),time);
        }
    }

    private void vacuum(boolean form,double q,double alpha){
        if(!form && age>=32)return;
        double pull=form?0:smooth(age/30);
        double radius=scale*(form?(.35+1.4*q):(1.76-1.35*pull));
        pose.pushPose();pose.translate(0,.75*scale,0);
        for(int k=0;k<6;k++){
            pose.pushPose();pose.mulPose(Axis.YP.rotation((float)(k*TAU/6+age*.024)));
            double[][] rib=new double[16][];
            for(int n=0;n<16;n++){
                double t=n/15.,theta=.18*Math.PI+t*Math.PI*.72;
                rib[n]=point(Math.sin(theta)*radius,radius*(.28-.68*Math.cos(theta)),.16*radius*Math.sin(t*TAU));
            }
            ribbon(rib,.105*radius,alpha,JADE,FOAM);pose.popPose();
        }
        pose.popPose();
        drawGather(Math.max(radius*1.65,scale),alpha*.84);
    }

    private void corridor(Intent i,boolean form,double q,double alpha){
        Vec3 axis=packet.velocity().multiply(1,0,1);
        if(axis.horizontalDistanceSqr()<1e-8)return;
        yaw();
        double half=1.2*scale;
        double length=form?previewLength(axis.normalize())*smooth(q):axis.horizontalDistance();
        if(length<.05)return;
        for(int side=-1;side<=1;side+=2){
            double[][] verge=new double[16][];
            for(int n=0;n<16;n++){double t=n/15.;verge[n]=point(side*half,.10+.13*Math.sin(Math.PI*t),t*length);}
            ribbon(verge,.075*scale,alpha*.88,SHADE,JADE);
        }
        if(form)return;
        double beat=i.has(com.tnc.tnc.magic.free.ElementalIntent.FAST)?10:20;
        for(int n=0;n<3;n++){
            double progress=fract(age/beat+n/3.);
            pose.pushPose();pose.translate(0,(.4+.35*progress)*scale,progress*length);
            pose.mulPose(Axis.ZP.rotationDegrees(n%2==0?27:-33));blade(half*.89,alpha*.78);pose.popPose();
        }
    }

    private double previewLength(Vec3 heading){
        var client=Minecraft.getInstance();
        if(client.level==null||client.player==null)return 0;
        Vec3 start=packet.at().add(0,.8,0),end=start.add(heading.scale(10));
        var hit=client.level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,client.player));
        return hit.getLocation().distanceTo(start);
    }

    private void yaw(){
        Vec3 v=packet.velocity();pose.mulPose(Axis.YP.rotation((float)Math.atan2(v.x,v.z)));
    }

    private void wall(Intent intent,boolean form,double q,double alpha){
        Vec3 v=packet.velocity().multiply(1,0,1).normalize();
        if(v.lengthSqr()<.01)v=new Vec3(0,0,1);
        yaw();
        double half=4*scale*Math.sqrt(intent.power()),height=3.5*scale;
        double reach=form?smooth(Math.min(1,q*1.32)):1;
        double rise=form?0:Math.min(1,(Math.max(0,age)+1)/5);
        double w=half*reach,h=height*rise;
        if(w<.05)return;
        for(int side=-1;side<=1;side+=2){
            double[][] foot=new double[13][];
            for(int n=0;n<13;n++){
                double t=n/12.;
                double y=form?.035+.02*t*t:.055+.10*t*t*scale;
                foot[n]=point(side*t*w,y,(.12*Math.sin(t*5-time*.09)-.10)*scale);
            }
            ribbon(foot,form?.035:.12*scale,alpha,SHADE,FOAM);
        }
        if(h<.06)return;
        var sideVec=new Vec3(v.z,0,-v.x);
        GustHit hit=null;
        for(var c:WALL_CONTACTS){
            if(c==null||!c.owner().equals(packet.owner())||time-c.tick()<0||time-c.tick()>12)continue;
            if(Math.abs(c.at().subtract(packet.at()).dot(v))<.9 && Math.abs(c.at().subtract(packet.at()).dot(sideVec))<=half+.6
                    && (hit==null||c.tick()>hit.tick()))hit=c;
        }
        double cx=0,cy=0,recoil=0;
        if(hit!=null){Vec3 d=hit.at().subtract(packet.at());cx=d.dot(sideVec);cy=d.y;recoil=Math.sin(Math.PI*saturate((time-hit.tick())/12));}
        var surface=new WallSurface(w,h,scale,time,cx,cy,recoil);
        wallAir(surface,alpha);
        wallStreams(surface,alpha);
        wallRoll(surface,-.74,.61,.28,.43,-1,alpha);
        wallRoll(surface,.65,.56,.35,.51,1,alpha);
        wallRoll(surface,-.23,.26,.20,.22,-1,alpha*.67);
        groundDrift(surface,alpha);
    }

    // Normalized horizontal and vertical coordinates describe one wind front. All currents,
    // the thin veil, and local deflection share its depth, so contact separates the whole flow.
    private record WallSurface(double width,double height,double scale,double time,double cx,double cy,double recoil){
        double aperture(double x,double y){
            double dx=x-cx,dy=y-cy;
            return recoil*saturate(1-(dx*dx+dy*dy)/(1.48*scale*scale));
        }
        double[] sample(double u,double v,double depth){
            double x=u*width;
            double crown=.95+.034*Math.sin(u*6.2-time*.067)+.016*Math.sin(u*13+time*.041);
            double y=.035+(height-.035)*saturate(v)*crown;
            double z=scale*(.32*Math.sin(u*3.5+v*3.3-time*.083)+.11*Math.sin(u*8-v*5+time*.056)
                    +.32*v*v+depth);
            double bend=aperture(x,y);
            if(bend>0){
                double dx=x-cx,dy=y-cy,length=Math.max(.08,Math.hypot(dx,dy));
                x+=dx/length*bend*.60*scale;
                y+=dy/length*bend*.39*scale;
                z+=bend*.72*scale;
            }
            return point(x,y,z);
        }
    }

    private void wallAir(WallSurface s,double alpha){
        var out=buffer.getBuffer(WIND_MIST);
        var matrix=pose.last().pose();
        double[][] lower=null;
        for(int j=0;j<=10;j++){
            double v=j/10.;
            double[][] upper=new double[25][];
            for(int k=0;k<upper.length;k++){
                double u=k/12.-1;
                double rim=v-.065*v*v*(1+Math.sin(5.7*u-time*.082));
                double[] p=s.sample(u,rim,.03);
                double side=Math.abs(u), shoulder=smooth((side-.38)/.48);
                double foot=1-smooth(v/.50);
                // Keep the folds at the sides and foot more opaque than the sightline through the middle.
                double density=(.64+.13*foot+.12*shoulder)*smooth((1-side)/.17)
                        *smooth((1-v)/.19)*(.68+.32*smooth(v/.14));
                double opening=s.aperture(u*s.width,rim*s.height);
                double scroll=fract(time*.016);
                double texU=(u+1)*.66-scroll+.075*Math.sin(6*v+u*2.5-time*.055);
                double pull=shoulder*.115*Math.sin(u*7.8+v*4.5-time*.074);
                double texV=.13+v*.96-.13*u+.055*Math.sin(u*5.6-time*.059)+pull;
                upper[k]=new double[]{p[0],p[1],p[2],texU,texV,alpha*density*(1-opening)};
            }
            if(lower!=null)for(int k=1;k<upper.length;k++){
                for(int i=0;i<4;i++){
                    double[] p=(i<2?lower:upper)[i==0||i==3?k-1:k];
                    out.vertex(matrix,(float)p[0],(float)p[1],(float)p[2])
                            .color(255,255,255,(int)(255*saturate(p[5])))
                            .uv((float)p[3],(float)p[4]).overlayCoords(OverlayTexture.NO_OVERLAY)
                            .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(),0,1,0).endVertex();
                }
            }
            lower=upper;
        }
    }

    private void wallStreams(WallSurface s,double alpha){
        // Long diagonal jets overtake the leading crest. Short return currents skim below it.
        for(int n=0;n<10;n++){
            boolean backwash=n==2||n==6||n==9;
            double direction=backwash?-1:1;
            double reach=switch(n){case 0,4,7->1.29;case 1,5,8->.87;default->.49;};
            double cycle=fract(time*(.017+.002*(n%4))+n*.38197);
            double tip=-1+(2+reach)*cycle;
            double start=Math.max(-1,tip-reach),end=Math.min(1,tip);
            if(end-start<.035)continue;
            double[][] plume=new double[22][];
            double base=.10+.77*fract(.19+n*.61803);
            for(int k=0;k<plume.length;k++){
                double t=k/(plume.length-1.);
                double u=direction*(start+(end-start)*t);
                double v=base+.16*u*direction+.106*Math.sin(u*3.8+n*1.79-time*.065)
                        +.045*Math.sin(u*8.8-n*.7+time*.053);
                plume[k]=s.sample(u,.06+.90*saturate(v),-.19+.046*(n%5));
            }
            double envelope=Math.min(1,(end-start)/(.38*reach));
            double pigment=alpha*envelope*(backwash?.60:.86);
            ribbon(plume,(backwash?.042:.059+.023*(n%3))*scale,pigment,
                n%3==0?SHADE:0x497f77,n%3==0?0xd2ebcc:0xa7c9ae);
        }
        // A high crest never closes into a rectangular edge. Two brush strokes feather into the rolls.
        for(int k=0;k<2;k++){
            double[][] crest=new double[23][];
            for(int j=0;j<crest.length;j++){
                double t=j/(crest.length-1.);
                double u=(k==0?-.96:-.12)+t*(k==0?1.26:1.09);
                double v=.76+.155*Math.sin(t*Math.PI)+.071*Math.sin(u*6-time*.098+k)
                        +.035*Math.sin(u*13+time*.087);
                crest[j]=s.sample(u,v,.08+.16*Math.sin(t*Math.PI));
            }
            ribbon(crest,.066*scale,alpha*.82,SHADE,0xd3e4c9);
        }
    }

    private void wallRoll(WallSurface s,double center,double level,double rx,double ry,int handed,double alpha){
        // The curl turns in the wall's frontal plane: its broad outside limb rolls into a fine hooked tip.
        // The second stroke peels from the outside and rejoins the current without forming a closed ring.
        for(int stroke=0;stroke<2;stroke++){
            double[][] curl=new double[27][];
            for(int j=0;j<curl.length;j++){
                double t=j/(curl.length-1.);
                double phase=time*.088+center*4;
                double theta=-1.53+(stroke==0?7.36:4.46)*t+(stroke==0?0:.58)
                        +.19*Math.sin(phase+t*3.3);
                double radius=(1-.87*t)*(1+.065*Math.sin(3*theta+phase));
                double u=center+handed*rx*Math.cos(theta)*radius+.041*Math.sin(phase+t*2);
                double v=level+ry*Math.sin(theta)*radius+.025*Math.cos(phase+t*4);
                curl[j]=s.sample(Math.max(-1,Math.min(1,u)),v,stroke==0?-.07:.12);
            }
            ribbon(curl,(stroke==0?.103:.042)*scale,alpha*(stroke==0?.88:.66),
                    stroke==0?0x315f59:JADE,stroke==0?0xb8dcc1:FOAM);
        }
    }

    private void groundDrift(WallSurface s,double alpha){
        var out=buffer.getBuffer(FILM);
        var matrix=pose.last().pose();
        for(int n=0;n<10;n++){
            double phase=fract(time*(.026+.004*(n%4))+n*.38197);
            double u=2*phase-1;
            double hop=Math.sin(Math.PI*phase);
            double level=(.035+(.045+.105*(n%3))*hop)*Math.abs(Math.sin(phase*4.8+n))+ .015;
            double[] at=s.sample(u,level,-.17+.17*Math.sin(phase*7+n));
            double lean=time*.19+n*1.71,dx=.095*scale*Math.cos(lean),dy=.078*scale*Math.sin(lean);
            double width=(.021+.014*(n%2))*scale;
            int dry=n%3==0?0x755f40:0x75866a,pale=n%3==0?0xc7ab73:0xb6c994;
            double a=alpha*hop;
            vertex(out,matrix,at[0]-dx,at[1]-dy,at[2],dry,a);
            vertex(out,matrix,at[0]+width,at[1]-width,at[2]-.04*scale,dry,a);
            vertex(out,matrix,at[0]+dx,at[1]+dy,at[2]+.03*scale,pale,a);
            vertex(out,matrix,at[0]-width,at[1]+width,at[2],pale,a);
        }
    }

    private void contact(Ability a,Intent i,double since){
        double t=saturate(since/(a==Ability.WIND_WALL?11:10)),alpha=1-t;
        if(alpha<=0)return;
        if(a==Ability.WIND_WALL){
            if(packet.phase()!=ARC)return;
            boolean known=false;for(var h:WALL_CONTACTS)if(h!=null && h.id()==packet.id() && h.tick()==packet.started())known=true;
            if(!known){WALL_CONTACTS[nextContact]=new GustHit(packet.id(),packet.started(),packet.owner(),packet.at());nextContact=(nextContact+1)%WALL_CONTACTS.length;}
            ElementalArt.orient(pose,packet.velocity());
            for(int k=0;k<4;k++){double[][] hook=new double[9][];
                for(int n=0;n<9;n++){double u=n/8.,a0=k*Math.PI/2+u;hook[n]=point(Math.cos(a0)*u*(.5+t),Math.sin(a0)*u*(.5+t),u*.8);}
                ribbon(hook,.065,alpha,SHADE,EDGE);}
        }else if(a==Ability.WIND_CORRIDOR && packet.phase()==ARC){
            double length=packet.velocity().length();ElementalArt.orient(pose,packet.velocity());
            pose.translate(0,0,t*length);pose.mulPose(Axis.ZP.rotationDegrees((float)(-35+70*t)));
            blade(1.27*scale,alpha);
        }else if(a==Ability.WIND_BLADE||a==Ability.RETURN_WIND){
            ElementalArt.orient(pose,packet.velocity());
            for(int side=-1;side<=1;side+=2){pose.pushPose();pose.translate(side*t*.95,t*.32,0);pose.mulPose(Axis.ZP.rotationDegrees((float)(side*(22+43*t))));
                blade(.67*scale*(1-.48*t),alpha);pose.popPose();}
        }else if(a==Ability.WIND_PRESSURE){
            ElementalArt.orient(pose,packet.velocity());pressure(scale*(.4+1.65*t),alpha,false);
        }else{
            double radius=(a==Ability.VACUUM||a==Ability.AIR_BURST?4:1.45)*scale;
            for(var path:WindBallLines.shockRings(radius,t))ribbon(path,.10*scale,alpha,SHADE,EDGE);
            for(var path:WindBallLines.streaks(radius,t,packet.id()))ribbon(path,.075*scale,alpha,JADE,FOAM);
        }
    }

    // A pigmented shadow flank plus an off-centre pale edge retain their silhouette both against
    // the sky and underground. Both bands use one translucent pass, with no additive overdraw.
    private void ribbon(double[][] path,double width,double alpha,int flank,int edge){
        if(alpha<.015||width<.003||path.length<2)return;
        var matrix=pose.last().pose();
        Vector3f eye=new Matrix4f(matrix).invertAffine().transformPosition(new Vector3f());
        var out=buffer.getBuffer(FILM);
        int end=path.length-1;
        double lx=0,ly=0,lz=0,wx=0,wy=0,wz=0;
        for(int n=0;n<=end;n++){
            var p=path[n];var a=path[Math.max(0,n-1)];var b=path[Math.min(end,n+1)];
            double dx=b[0]-a[0],dy=b[1]-a[1],dz=b[2]-a[2];
            double ex=eye.x-p[0],ey=eye.y-p[1],ez=eye.z-p[2];
            double nx=dy*ez-dz*ey,ny=dz*ex-dx*ez,nz=dx*ey-dy*ex;
            double inv=1/Math.sqrt(Math.max(.000001,nx*nx+ny*ny+nz*nz));
            double taper=.06+.94*Math.sin(Math.PI*n/end);
            double magnitude=width*inv*taper;
            nx*=magnitude;ny*=magnitude;nz*=magnitude;
            if(n>0){
                strip(out,matrix,lx,ly,lz,wx,wy,wz,p,nx,ny,nz,-1,.55,flank,alpha*.84);
                strip(out,matrix,lx,ly,lz,wx,wy,wz,p,nx,ny,nz,.55,1,edge,alpha);
            }
            lx=p[0];ly=p[1];lz=p[2];wx=nx;wy=ny;wz=nz;
        }
    }
    private void strip(VertexConsumer out,Matrix4f m,double x,double y,double z,double w,double h,double d,
                       double[] tip,double nx,double ny,double nz,double low,double high,int color,double alpha){
        vertex(out,m,x+w*low,y+h*low,z+d*low,color,alpha);
        vertex(out,m,x+w*high,y+h*high,z+d*high,color,alpha);
        vertex(out,m,tip[0]+nx*high,tip[1]+ny*high,tip[2]+nz*high,color,alpha);
        vertex(out,m,tip[0]+nx*low,tip[1]+ny*low,tip[2]+nz*low,color,alpha);
    }
    private void vertex(VertexConsumer out,Matrix4f m,double x,double y,double z,int color,double alpha){
        out.vertex(m,(float)x,(float)y,(float)z).color(color>>16&255,color>>8&255,color&255,(int)(255*saturate(alpha)))
            .uv(.5f,.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
            .normal(pose.last().normal(),0,1,0).endVertex();
    }
    private static double[] point(double x,double y,double z){return new double[]{x,y,z};}
    private static double[] polar(double theta,double r,double y){return point(Math.cos(theta)*r,y,Math.sin(theta)*r);}
    private static double fract(double t){return t-Math.floor(t);}
    private static double saturate(double x){return Math.max(0,Math.min(1,x));}
    private static double smooth(double x){x=saturate(x);return x*x*(3-2*x);}
}
