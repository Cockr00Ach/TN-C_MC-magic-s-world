package com.tnc.tnc.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.magic.StoneScene;
import com.tnc.tnc.world.yan.YanPrologue;
import net.minecraft.client.Minecraft;
import com.tnc.tnc.client.lightning.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static java.lang.Math.*;
import static com.tnc.tnc.world.yan.DuelRules.*;
import static com.tnc.tnc.client.LithicMesh.*;
import static com.tnc.tnc.client.StoneArt.line;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class DuelArt {
    private static final int[] ELEMENT_INK={0x41caff,0xff823e,0xb796ff,0x78f3d0,0xffc966};
    private static final String[] ELEMENT_SEALS={"water","fire","storm","wind","earth"};
    private static final double[] SEAL_SPIN={.0045,-.011,.018};
    private static final net.minecraft.client.renderer.RenderType[][] SEAL_LAYERS=elementLayers();

    private static net.minecraft.client.renderer.RenderType[][] elementLayers(){
        var layers=new net.minecraft.client.renderer.RenderType[ELEMENT_SEALS.length][3];
        for(int i=0;i<layers.length;i++){
            for(int j=0;j<layers[i].length;j++){
                var texture=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "tnc","textures/astral/"+ELEMENT_SEALS[i]+j+".png");
                layers[i][j]=net.minecraft.client.renderer.RenderType.entityTranslucentEmissive(texture);
            }
        }
        return layers;
    }
    static final String[] WORDS={
        "归衡，还要拦我？","五相合一……你当真要带我回去？",
        "这一式，当年你只敢对着海用。","两道。你还在避开我的心口。","手别抖，归衡。下一击，尽管来。",
        "轮到我了。听，连风都停了。","千夜淬雷，我剥尽了它的声与光。","只余这一瞬。万劫，断！",
        "你说过，看清了就回来。","那片海边，你答应过我什么？","我来带你回家，衍。","好。接住了！",
        "衍，跟我回去。","我若回去，那道雷也会跟着我。","那就冲我来。我接得住。","别再让了。让我看看，你走到了哪一步。"};
    static final Vec3 UP=new Vec3(0,1,0);
    @SubscribeEvent public static void inventory(ScreenEvent.Opening e){
        var player=Minecraft.getInstance().player;
        if(player!=null && player.level().dimension().equals(YanPrologue.WORLD)
            && e.getScreen() instanceof InventoryScreen)e.setCanceled(true);
    }
    @SubscribeEvent public static void movement(MovementInputUpdateEvent e){
        if(e.getEntity().level().dimension().equals(YanPrologue.WORLD)){
            var in=e.getInput();
            float speed=DuelDirector.lens==null?.27f:0;
            in.leftImpulse*=speed;in.forwardImpulse*=speed;in.jumping=false;
            e.getEntity().setSprinting(false);
        }
    }
    static void render(PoseStack p,MultiBufferSource b,StoneScene f,double t,double a,boolean self,Vec3 at,Entity actor){
        Vec3 end=f.point().subtract(at);
        switch(f.key()){
            case "duel_sky" -> sky(p,b,f.start()+t);
            case "duel_shield" -> ward(p,b,t,a,self,0);
            case "duel_charge","duel_strike" -> yanLightning(p,b,f,t,self,at,end);
            case "duel_merge" -> {
                if(t>=DROP)landing(p,b,t,a,end.y);
                else fusion(p,b,end,t,a);
            }
            case "duel_ray" -> {
                Vec3 axis=end.normalize(),side=axis.cross(UP);
                Vec3 center=axis.scale(5.65).add(0,2.12,0);
                double fire=t-FIRE;
                for(int i=0;i<f.tier();i++){
                    double r=f.tier()==1?0:f.tier()==2?1.5:2.08,angle=TAU*i/f.tier()+(f.tier()>2?PI/2:0);
                    Vec3 loc=center.add(side.scale(r*cos(angle))).add(0,.84*r*sin(angle),0);
                    if(r==0)loc=loc.add(side.scale(1.83)).add(0,.72,0);
                    if(t>=CHANT)blackSeal(p,b,loc,axis,(r==0?1.25:.91)*ease((t-CHANT)/7),t,a);
                    else if(i==0)chant(p,b,center,axis,t,a);
                    if(fire>=0)ray(p,b,loc,end.add(0,1.34,0),fire,r==0?1:.58);
                }
            }
            case "duel_end" -> {
                double u=ease((t-RELEASE)/(BREAK-RELEASE));
                Vec3 ball=DuelDirector.ball(end,t);
                if(t<BREAK){
                    double r=(.15+4.7*ease(t/110))*(1-.69*u);
                    if(t<RELEASE+4)for(int i=0;i<6;i++)bolt(p,b,ball.add(pol(i*GOLD,14,32)),ball,(int)t/3+i*271,.06+.08*t/116,2.5);
                    globe(p,b,ball,r,t,at);
                }
                if(t>=VANISH-12)annihilate(p,b,t-VANISH,end,a);
                if(t>BREAK-40)crystal(p,b,end,t);
                if(t>RELEASE)ward(p,b,t,ease((t-RELEASE)/30),self,ease((t-BREAK)/20));
                if(t>=BREAK&&t<BREAK+20)for(int i=0;i<16;i++)
                    bolt(p,b,new Vec3(0,1.3,0),dir(i,16).scale(7).add(0,1,0),i+(int)t,.095*(BREAK+20-t)/20,1);
            }
        }
    }
    private static void yanLightning(PoseStack pose,MultiBufferSource buffers,StoneScene scene,
                                     double age,boolean firstPerson,Vec3 origin,Vec3 boss){
        Vec3 forward=boss.multiply(1,0,1).normalize();
        if(forward.lengthSqr()<.5)return;
        Vec3 side=forward.cross(UP);
        Vec3 camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(origin);
        var out=buffers.getBuffer(LightningRenderTypes.BOLT);
        var matrix=pose.last().pose();
        long seed=scene.start()*7919L+scene.anchor();
        int theme=LightningTheme.DARK;
        if(scene.key().equals("duel_charge")){
            Vec3 hand=boss.subtract(forward.scale(.46)).add(side.scale(.42)).add(0,1.67,0);
            double charge=ease(age/16);
            for(int i=0;i<3;i++){
                double angle=TAU*i/3+age*.13;
                Vec3 tip=hand.add(side.scale(cos(angle)*(.43+charge))).add(0,.6+charge*(1.6+sin(angle)),0);
                LightningBoltGeometry.arc(out,matrix,hand.x,hand.y,hand.z,tip.x,tip.y,tip.z,
                    seed+37*i+(long)(age/3),.032f,(float)(charge*.86),theme,camera.x,camera.y,camera.z);
            }
            return;
        }

        // Both flashes strike the same point on the upper front of the spherical ward.
        Vec3 center=new Vec3(0,1.22,0);
        Vec3 normal=forward.scale(.92).add(0,.392,0).normalize();
        Vec3 hit=center.add(normal.scale(1.24));
        double sign=(seed&1)==0?1:-1;
        Vec3 cloud=hit.add(forward.scale(10)).add(side.scale(sign*8)).add(0,53,0);
        boolean echo=age>=6;
        double pulse=echo?.64*(1-ease((age-6)/4)):1-ease((age-1)/4);
        // The storm's scale 4.5 uses a 4.5 × .072 core half-width.
        float width=.324f;
        if(pulse>.01){
            LightningBoltGeometry.boltTinted(out,matrix,cloud.x,cloud.y,cloud.z,hit.x,hit.y,hit.z,
                seed+(echo?97:0),width*(echo?.68f:1),(float)pulse,
                LightningTheme.mid(theme),LightningTheme.glow(theme),echo?3:6,1.55,
                camera.x,camera.y,camera.z);
            LightningBoltGeometry.billboardFlash(out,matrix,hit.x,hit.y,hit.z,
                firstPerson?.57f:1.38f,LightningTheme.VIOLET,(float)(pulse*.58),camera.x,camera.y,camera.z);
        }

        // Smaller strikes land beside the ward on separate beats.
        for(int i=0;i<2;i++){
            double offset=i==0?3.05:4.3;
            double localAge=age-(2+4*i);
            if(localAge<0||localAge>=6)continue;
            double strength=(1-ease((localAge-1)/5))*.72;
            Vec3 splash=forward.scale(1.6+i*.85).add(side.scale((i==0?sign:-sign)*offset));
            Vec3 source=cloud.lerp(splash,.23).add(side.scale((i==0?sign:-sign)*5));
            LightningBoltGeometry.bolt(out,matrix,source.x,source.y,source.z,splash.x,splash.y,splash.z,
                seed+179+59*i,width*(i==0?.62f:.49f),(float)strength,
                LightningTheme.VIOLET,3,camera.x,camera.y,camera.z);
        }

        Vec3 tangent=side.cross(normal);
        for(int i=0;i<6;i++){
            double angle=TAU*i/6+.22*sign;
            Vec3 along=side.scale(cos(angle)).add(tangent.scale(sin(angle)));
            double progress=age-i*.57;
            if(progress<=0)continue;
            Vec3 last=hit;
            for(int j=1;j<=5;j++){
                double travel=(.19+.035*sin(i))*j;
                Vec3 point=center.add(normal.scale(1.255*cos(travel))).add(along.scale(1.255*sin(travel)));
                double delay=progress-(j-1)*1.12;
                double strength=ease(delay/1.4)*(1-ease((delay-2)/10));
                if(strength>.01){
                    LightningBoltGeometry.arc(out,matrix,last.x,last.y,last.z,point.x,point.y,point.z,
                        seed+i*53+j*11+(long)(age/3),firstPerson?.011f:.022f,
                        (float)(strength*(1-.085*j)),LightningTheme.BLUE,camera.x,camera.y,camera.z);
                }
                last=point;
            }
        }
    }

    static void fusion(PoseStack pose,MultiBufferSource buffers,Vec3 target,double age,double opacity){
        Vec3 axis=target.multiply(1,0,1).normalize();
        if(axis.lengthSqr()<.5)axis=new Vec3(0,0,-1);
        Vec3 right=axis.cross(UP);
        Vec3 center=axis.scale(6.5).add(0,3.65,0);
        double orbit=ease((age-ORBIT_START)/(CONVERGE_START-ORBIT_START));
        double converge=ease((age-CONVERGE_START)/(MERGE_HIT-CONVERGE_START));
        double spread=1-.895*converge;

        for(int i=0;i<5;i++){
            double elapsed=age-summonTick(i);
            if(elapsed<=0)continue;
            double angle=PI/2-i*TAU/5+orbit*.71+converge*.72;
            Vec3 origin=center.add(right.scale(cos(angle)*5.1*spread)).add(0,sin(angle)*3.68*spread,0);
            double dissolve=1-ease((age-MERGE_HIT+14)/14);
            double appear=ease(elapsed/13);
            double radius=1.58*(.58+.42*appear)*(1-.42*converge);
            elementSeal(pose,buffers,origin,right,axis,i,radius,elapsed,opacity*appear*dissolve);
            if(age>CONVERGE_START&&age<MERGE_HIT){
                double pull=sin(PI*converge);
                Vec3 arc=origin.lerp(center,.54).add(right.scale(sin(angle)*.48*pull)).add(0,-cos(angle)*.42*pull,0);
                line(pose,buffers,origin,arc,.047,ELEMENT_INK[i],.72*pull);
                line(pose,buffers,arc,center,.035,ELEMENT_INK[i],.72*pull);
            }
        }
        double formed=ease((age-MERGE_HIT+2)/12);
        if(formed>0){
            double shrink=1-ease((age-DROP+9)/9);
            blackSeal(pose,buffers,center,axis,3.18*formed*shrink,age,opacity);
        }
    }
    private static void elementSeal(PoseStack pose,MultiBufferSource buffers,Vec3 origin,Vec3 right,Vec3 axis,
                                    int element,double radius,double age,double opacity){
        if(opacity<=.01)return;
        for(int layer=0;layer<3;layer++){
            double angle=SEAL_SPIN[layer]*age;
            double size=radius*1.19;
            Vec3 across=right.scale(cos(angle)*size).add(0,sin(angle)*size,0);
            Vec3 up=right.scale(-sin(angle)*size).add(0,cos(angle)*size,0);
            Vec3 center=origin.subtract(axis.scale(.014*layer));
            var out=buffers.getBuffer(SEAL_LAYERS[element][layer]);
            int alpha=(int)(255*min(1,opacity));
            sealVertex(pose,out,center.subtract(across).add(up),0,0,alpha,axis);
            sealVertex(pose,out,center.subtract(across).subtract(up),0,1,alpha,axis);
            sealVertex(pose,out,center.add(across).subtract(up),1,1,alpha,axis);
            sealVertex(pose,out,center.add(across).add(up),1,0,alpha,axis);
        }
    }
    private static void sealVertex(PoseStack pose,com.mojang.blaze3d.vertex.VertexConsumer out,Vec3 pos,
                                   float u,float v,int alpha,Vec3 axis){
        out.vertex(pose.last().pose(),(float)pos.x,(float)pos.y,(float)pos.z)
            .color(255,255,255,alpha).uv(u,v)
            .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
            .uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT)
            .normal(pose.last().normal(),(float)-axis.x,0,(float)-axis.z).endVertex();
    }
    static void landing(PoseStack p,MultiBufferSource b,double t,double a,double ground){
        double hit=t-LAND;
        if(hit<0){
            double dy=elevation(t)+ground;
            for(int i=0;i<15;i++){
                Vec3 v=pol(i*GOLD,.4+noise(i)*.42,dy+.4+noise(i+4));
                line(p,b,v,v.add(0,.4+min(4,-dy)*noise(i+1),0),.022,SPECTRUM[i%5],.75*ease((t-DROP)/7));
            }
            return;
        }
        var mesh=LithicDraw.surface(p,b,1,t,a);
        double u=sat(hit/22),radius=.35+6.4*(1-(1-u)*(1-u));
        for(int i=0;i<72;i++){
            double theta=TAU*i/72;
            double r=radius*(.94+.11*noise(i));
            Vec3 crest=pol(theta,r,.09+noise(i)*.18);
            mesh.face(crest,pol(theta+.09,r,.12),pol(theta+.09,r-.31,.04),
                pol(theta,r-.31,.04),i%4==0?0x997aff:0xe4e3ff,.86*(1-u));
            if(i%2==0){
                double z=sat(hit/(11+noise(i+2)*11));
                if(z>=1)continue;
                double w=.055+noise(i)*.145;
                Vec3 stone=pol(theta,z*(1.6+noise(i)*3.7),.09+z*(1-z)*(2+noise(i+1)*4));
                mesh.chip(stone,w,w*.7,w*1.2,theta+z*6,SLATE[i%5]);
            }
        }
    }
    private static final int[] SPECTRUM={0x61dcff,0xff864a,0xb795ff,0x72ffdd,0xffd87d};
    static void annihilate(PoseStack p,MultiBufferSource b,double t,Vec3 end,double a){
        Vec3 core=new Vec3(0,1.08,0);
        if(t<13){
            double power=ease((t+12)/11)*(1-ease(t/13));
            Vec3 axis=end.add(0,1.4,0).subtract(core).normalize();
            for(int i=0;i<3;i++)bolt(p,b,core.add(axis.scale(7)),core.subtract(axis.scale(3)),
                (int)t+53*i,power*(i==0?.32:.09),i==0?.18:.88);
            for(int i=0;i<12;i++){
                Vec3 rim=core.add(dir(i,12).scale(.35+power*1.5));
                line(p,b,core,rim,.075*power,0xf4edff,power);
            }
        }
        if(t<0)return;
        var mesh=LithicDraw.surface(p,b,1,t,a);
        for(int i=0;i<180;i++){
            double y=1.84*noise(i+512),w=y>1.49?.24:y>.73?.4:.24;
            Vec3 start=pol(i*GOLD,w*sqrt(noise(i+37)),y);
            double u=sat((t-5*noise(i))/(24+20*noise(i+18)));
            if(u>=1)continue;
            Vec3 drift=dir(i*53%180,180).scale((.6+2.8*noise(i+3))*(1-pow(1-u,4)));
            Vec3 v=start.add(drift.x,max(-y+.04,drift.y*.33+2*u*u),drift.z);
            double size=(.034+.073*noise(i+2))*(1-u);
            int rgb=i%5==0?0xffcd86:i%3==0?0xc7afff:0x798dff;
            mesh.chip(v,size,size*1.7,size*.48,i+u*9,rgb);
            line(p,b,v,v.subtract(drift.scale(.14*(1-u))),size*.36,0xe1dfff,1-u);
        }
    }
    static void chant(PoseStack p,MultiBufferSource b,Vec3 center,Vec3 axis,double t,double a){
        Vec3 right=axis.cross(UP).normalize(), up=right.cross(axis);
        for(int j=0;j<24;j++){
            double phase=(j/24.+t*.047)%1,angle=j*GOLD+t*.067;
            Vec3 direction=right.scale(cos(angle)).add(up.scale(sin(angle)));
            Vec3 mote=center.add(direction.scale(.19+2.7*(1-phase)));
            line(p,b,mote,mote.subtract(direction.scale(.08+.29*phase)),.024,
                j%3==0?0xf2deff:0xa073eb,a*sin(PI*phase));
        }
    }
    static void blackSeal(PoseStack p,MultiBufferSource b,Vec3 center,Vec3 axis,double radius,double age,double a){
        if(radius<.02||a<=0)return;
        var mesh=LithicDraw.surface(p,b,1,age,a);
        Vec3 right=axis.cross(UP).normalize(),up=right.cross(axis);
        for(int i=0;i<96;i++){
            double h=i*TAU/96,k=(i+1)*TAU/96;
            int shard=i/4;
            double tremor=sin(1.7*shard+age*.17);
            double edge=1+.13*noise(shard+41)+.043*tremor;
            double jolt=age*.009+.021*tremor;
            double tip=edge+.05+.23*noise(i+89);
            if(i%4!=3){
                double x=h+jolt,y=k+jolt;
                planeArc(mesh,center,right,up,x,y,radius*(edge-.105),radius*(edge+.042),0xafaad7,.42);
                planeArc(mesh,center,right,up,x,y,radius*(edge-.084),radius*edge,0,1);
                Vec3 root=onSeal(center,right,up,x,radius*edge);
                Vec3 blade=onSeal(center,right,up,y+.055,radius*tip);
                mesh.solid(root,blade,onSeal(center,right,up,y+.027,radius*(edge+.024)),
                    onSeal(center,right,up,y,radius*(edge-.025)),0);
                if(i%4==1){
                    double drift=.06+.13*noise(i)+.06*tremor;
                    mesh.chip(blade.add(blade.subtract(center).scale(drift)),radius*.026,radius*.045,radius*.02,x+age*.045,0);
                }
            }
            if(i%12!=0)planeArc(mesh,center,right,up,h,k,radius*.777,radius*.811,0,1);
            planeArc(mesh,center,right,up,h,k,radius*.29,radius*.332,0,1);
            if(i%2==0){
                double spin=age*.019;
                planeArc(mesh,center,right,up,h+spin,h+spin+.033,radius*.824,radius*(i%6==0?.936:.906),0,1);
            }
        }
        for(int j=0;j<5;j++){
            double h=j*TAU/5-age*.027;
            Vec3 from=onSeal(center,right,up,h,radius*.79);
            Vec3 to=onSeal(center,right,up,h+TAU*.4,radius*.79);
            Vec3 across=to.subtract(from).cross(axis).normalize().scale(radius*.012);
            mesh.solid(from.add(across),from.subtract(across),to.subtract(across),to.add(across),0);
        }
    }
    static void planeArc(LithicMesh mesh,Vec3 c,Vec3 x,Vec3 y,double h,double k,double inner,double outer,int rgb,double alpha){
        mesh.face(onSeal(c,x,y,h,inner),onSeal(c,x,y,h,outer),
            onSeal(c,x,y,k,outer),onSeal(c,x,y,k,inner),rgb,alpha);
    }
    static Vec3 onSeal(Vec3 center,Vec3 right,Vec3 up,double angle,double r){
        return center.add(right.scale(r*cos(angle))).add(up.scale(r*sin(angle)));
    }
    static void ray(PoseStack p,MultiBufferSource b,Vec3 from,Vec3 hit,double t,double scale){
        Vec3 d=hit.subtract(from),n=d.normalize(),x=n.cross(UP).normalize(),y=x.cross(n);
        Vec3 to=hit.add(n.scale(8));
        double w=scale*(1-ease((t-4)/11));
        if(w<.002)return;
        for(int i=0;i<4;i++)line(p,b,from,to,w*(1.7-i*.22),0x1e112d,.13);
        var mesh=LithicDraw.surface(p,b,1,t,1);
        for(int j=0;j<32;j++){
            double h=j*TAU/32,k=(j+1)*TAU/32;
            Vec3 l=x.scale(cos(h)*w).add(y.scale(sin(h)*w));
            Vec3 r=x.scale(cos(k)*w).add(y.scale(sin(k)*w));
            mesh.solid(from.add(l),from.add(r),to.add(r),to.add(l),0);
            mesh.solid(from,from.add(l),from.add(r),from,0);
            Vec3 o=l.scale(1.04+.08*noise(j+(int)t));
            Vec3 q=r.scale(1.05+.08*noise(j+(int)t+1));
            mesh.face(from.add(o),from.add(q),to.add(q),to.add(o),0x9463da,.19);
        }
        for(int i=0;i<168;i++){
            double h=GOLD*i,k=noise(i*73+(int)t);
            Vec3 unit=x.scale(sin(h)).add(y.scale(cos(h)));
            Vec3 a=from.lerp(to,(noise(i)+t*.081)%1).add(unit.scale(w*(.89+.54*k)));
            line(p,b,a,a.add(n.scale(.07+k*k*.84)),w*(.012+.026*k),i%3==0?0xfbfaff:0xa385ea,.93);
        }
        for(int i=0;i<28;i++){
            Vec3 a=dir(i,28);line(p,b,hit.add(a.scale(t*.23)),hit.add(a.scale(t*.34+.5)),.052*w,i%2==0?0:0xd7bcff,1);
        }
    }
    static void bolt(PoseStack p,MultiBufferSource b,Vec3 start,Vec3 end,int seed,double r,double amp){
        Vec3 a=start;
        for(int i=1;i<=17;i++){
            Vec3 z=start.lerp(end,i/17.).add(dir(floorMod(seed+i*13,31),31).scale(amp*sin(PI*i/17)*noise(seed+i)));
            line(p,b,a,z,r*2.75,0x5431fe,.26);line(p,b,a,z,r,0x9674ff,.94);
            line(p,b,a,z,r*.41,0xf4ffff,1);
            if(i%5==0)line(p,b,z,z.add(dir(i,18).scale(amp*1.65)),r*.25,0xbcabff,.85);
            a=z;
        }
    }
    static final net.minecraft.resources.ResourceLocation ORB=net.minecraft.resources.ResourceLocation
        .fromNamespaceAndPath("tnc",TNProjectileModels.LIGHTNINGBALL_2);
    static void globe(PoseStack p,MultiBufferSource b,Vec3 at,double r,double t,Vec3 origin){
        Vec3 cam=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(origin).subtract(at);
        p.pushPose();p.translate(at.x,at.y,at.z);
        p.pushPose();
        p.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float)(t*5.6)));
        p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(22));
        float size=(float)(r*32/13);
        p.scale(size,size,size);
        p.translate(-1.5/16.,-3.5/16.,-.5/16.);
        net.spell_engine.api.render.CustomModels.render(LightningRenderTypes.SPELL_MODEL,
            Minecraft.getInstance().getItemRenderer(),ORB,p,b,15728880,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        p.popPose();
        var out=b.getBuffer(LightningRenderTypes.BOLT);
        var mat=p.last().pose();
        LightningBoltGeometry.billboardFlash(out,mat,0,0,0,(float)(r*2.6),LightningTheme.VIOLET,.46f,cam.x,cam.y,cam.z);
        LightningBoltGeometry.billboardFlash(out,mat,0,0,0,(float)(r*1.52),LightningTheme.BLUE,.93f,cam.x,cam.y,cam.z);
        for(int i=0;i<9;i++){
            double v=GOLD*i+t*(i%2==0?.074:-.058);
            Vec3 x=dir(i,9),y=x.cross(UP).normalize();
            Vec3 last=x.scale(cos(v)*r).add(y.scale(sin(v)*r));
            for(int j=1;j<=4;j++){
                double h=v+j*.39;
                Vec3 to=x.scale(cos(h)).add(y.scale(sin(h))).scale(r*(1.03+.15*sin(h*3+t*.3)));
                LightningBoltGeometry.arc(out,mat,last.x,last.y,last.z,to.x,to.y,to.z,
                    (long)(t/2)+97*i+23*j,(float)(r*.021),.92f,i%2==0?LightningTheme.BLUE:LightningTheme.VIOLET,cam.x,cam.y,cam.z);
                last=to;
            }
            if(i%3==0){
                Vec3 tip=last.scale(1.55);
                LightningBoltGeometry.bolt(out,mat,last.x,last.y,last.z,tip.x,tip.y,tip.z,
                    (long)t/3+i*317,(float)(r*.022),.87f,LightningTheme.VIOLET,2,cam.x,cam.y,cam.z);
            }
        }
        p.popPose();
    }
    static void crystal(PoseStack p,MultiBufferSource b,Vec3 end,double t){
        Vec3 n=end.normalize(),side=n.cross(UP),heart=n.scale(.56).add(0,1.34,0);
        double crack=ease((t-BREAK)/29),burst=max(0,(t-SHATTER)/20),a=1-ease((t-SHATTER-11)/19);
        if(a<=0)return;
        if(t>=BREAK&&t<SHATTER){
            for(int j=0;j<4;j++)bolt(p,b,n.scale(2.3).add(0,1.42,0),heart,j*61+(int)t/2,.028,.32);
        }
        var mesh=LithicDraw.surface(p,b,1,t,a);
        for(int i=0;i<12;i++){
            double u=i*TAU/12,v=(i+1)*TAU/12;
            Vec3 x=side.scale(.23*cos(u)).add(n.scale(.18*sin(u)));
            Vec3 z=side.scale(.23*cos(v)).add(n.scale(.18*sin(v)));
            for(int j=0;j<2;j++){
                int k=2*i+j;
                Vec3 fly=dir(k,24).scale((.45+noise(k))*burst*1.7).add(0,-burst*burst*.64,0);
                Vec3 c=heart.add(fly).add(x.scale(.13*crack));
                Vec3 tip=c.add(0,j==0?.34:-.42,0).add(fly.scale(.27));
                int col=mix(j==0?0x7ce5ff:0x1832a2,0xf5fbff,.29*noise(k)+.6*crack);
                mesh.solid(c.add(x),c.add(z),tip,tip,col);
                mesh.solid(c.add(x),c.add(x.scale(.86)),tip,tip,0x163393);
                mesh.face(c.add(x),c.add(z),c.add(z.scale(.89)),c.add(x.scale(.89)),0xffcf78,1);
            }
        }
        if(t>=SHATTER-2&&t<SHATTER+12){
            double u=(t-SHATTER+2)/14;
            for(int i=0;i<52;i++){
                Vec3 v=dir(i,52);
                line(p,b,heart.add(v.scale(u*.75)),heart.add(v.scale(u*1.7+.14)),.016,0x9eeaff,1-u);
            }
        }
    }

    static Vec3 shell(double az,double v){
        v=sat(v);
        double latitude=PI*v;
        return pol(az,1.24*sin(latitude),1.22-1.24*cos(latitude));
    }
    static void ward(PoseStack p,MultiBufferSource b,double t,double a,boolean self,double broken){
        var m=LithicDraw.surface(p,b,1,t,a*(1-broken));
        double step=TAU/16;
        for(int j=0;j<=9;j++)for(int i=0;i<16;i++){
            double h=(i+(j%2)*.5)*step,v=j/9.;
            Vec3 center=shell(h,v);
            Vec3 drift=center.subtract(new Vec3(0,1.1,0)).scale(broken*(1+noise(i+j*16)*3)).add(0,-broken*broken,0);
            if(broken>0)drift=drift.add(pol(i*GOLD,broken*.66,broken*noise(j)*.87));
            double pulse=pow(.5+.5*cos(PI*v*2-t*.36),4);
            for(int k=0;k<6;k++){
                double u=PI/6+k*PI/3,w=u+PI/3;
                Vec3 l=shell(h+cos(u)*step/sqrt(3),v+sin(u)*2/27).add(drift);
                Vec3 r=shell(h+cos(w)*step/sqrt(3),v+sin(w)*2/27).add(drift);
                Vec3 c=center.add(drift);
                m.face(c,l,r,c,0x084dff,(self?.064:.22)+pulse*.1);
                m.face(l,r,r.lerp(c,.06),l.lerp(c,.06),0x458dff,(self?.49:.86)+pulse*.33);
                m.face(l,r,r.lerp(c,.17),l.lerp(c,.17),0x135aff,.14);
            }
        }
    }
    static void sky(PoseStack p,MultiBufferSource b,double t){
        var m=LithicDraw.surface(p,b,1,t,1);
        int pulse=(int)(t%53);double flash=pulse<8?.5+.5*sin(pulse*2):0;
        for(int j=0;j<12;j++)for(int i=0;i<72;i++){
            double h=i*TAU/72,k=(i+1)*TAU/72;
            double shade=.23+.12*j/12+.11*cos(5*h+j*.56+t*.012)+.09*sin(h*11-j*.94)+.12*noise(j*72+i);
            m.face(cloud(h,j,t),cloud(k,j,t),cloud(k,j+1,t),cloud(h,j+1,t),
                mix(0x090919,0x77799b,shade+flash*.34),.92);
        }
        if(pulse<8){
            double h=(floor(t/53)*GOLD);
            Vec3 peak=pol(h,64,12);
            bolt(p,b,peak.add(6,43,-3),peak,(int)(t/53),.24,4);
        }
    }
    static Vec3 cloud(double h,int j,double t){
        return pol(h,j*9,58-j*1.83+2*sin(h*6+j*.7+t*.022)+j*.32*cos(11*h-j*.25+t*.01));
    }
}
