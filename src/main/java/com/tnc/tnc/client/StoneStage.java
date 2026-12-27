package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.StoneScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static java.lang.Math.*;
import static com.tnc.tnc.client.StoneArt.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class StoneStage {
    private static final List<StoneScene> active=new ArrayList<>();
    private static final MultiBufferSource.BufferSource batch=MultiBufferSource.immediate(new BufferBuilder(262144));
    private static Object world;
    public static void add(StoneScene fx){
        var level=Minecraft.getInstance().level;
        if(level!=world){world=level;active.clear();}
        if(fx.key().startsWith("duel_")&&level!=null){
            var local=new StoneScene(fx.key(),fx.tier(),fx.anchor(),fx.point(),level.getGameTime(),fx.duration());
            DuelDirector.receive(local);
            if(fx.key().equals("duel_word")||fx.key().equals("duel_intro"))return;
            if(fx.key().equals("duel_end")||fx.key().equals("duel_merge"))
                active.removeIf(v->v.key().equals("duel_ray")||v.key().equals("duel_strike"));
            active.removeIf(v->v.key().equals(local.key())&&v.anchor()==local.anchor());
            active.add(local);
            return;
        }
        if(fx.anchor()>=0)active.removeIf(v->v.anchor()==fx.anchor()&&v.key().equals(fx.key()));
        if(fx.key().equals("wind_bloom"))
            active.removeIf(v->v.key().equals("wind_seed")&&v.point().equals(fx.point()));
        if(active.size()>=96)active.remove(0);
        active.add(fx);
    }
    @SubscribeEvent public static void unyielding(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e){
        if(!e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_HEALTH.id()))return;
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||mc.options.hideGui||p.isCreative()||p.isSpectator()||!p.hasEffect(com.tnc.tnc.magic.TNEffects.BLOOD_GOD.get()))return;
        if(!(mc.gui instanceof net.minecraftforge.client.gui.overlay.ForgeGui))return;
        e.setCanceled(true);
        var g=e.getGuiGraphics();
        var hud=(net.minecraftforge.client.gui.overlay.ForgeGui)mc.gui;
        int x=g.guiWidth()/2-91,y=g.guiHeight()-hud.leftHeight;
        hud.leftHeight+=10;
        int pulse=(p.tickCount%16<8?0xffd188ff:0xff9a53bc);
        for(int i=0;i<10;i++){
            int left=x+i*8;
            for(int v=0;v<8;v++){
                int edge=v<1?1:Math.max(0,v-4);
                int outline=i==0?pulse:0xff543369;
                g.fill(left+edge,y+v,left+8-edge,y+v+1,outline);
                if(v==0)g.fill(left+3,y,left+5,y+1,0xff090512);
                if(v>0&&v<7){
                    g.fill(left+edge+1,y+v,left+7-edge,y+v+1,0xff080512);
                    if(i==0)g.fill(left+edge+1,y+v,left+4,y+v+1,0xff542478);
                }
            }
        }
        g.fill(x+1,y+2,x+3,y+3,0xffebcdff);
    }
    @SubscribeEvent public static void status(net.minecraftforge.client.event.RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.options.hideGui)return;
        var g=e.getGuiGraphics();int x=g.guiWidth()/2-91,y=g.guiHeight()-51;
        if(mc.player.hasEffect(com.tnc.tnc.magic.TNEffects.CONCEALMENT.get()))g.drawString(mc.font,"隐匿",x+150,y,0xffbbabfa);
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_WEATHER)return;
        var mc=Minecraft.getInstance();
        if(mc.level!=world||mc.level==null){active.clear();world=mc.level;return;}
        double now=mc.level.getGameTime()+e.getPartialTick();
        active.removeIf(v->now>=v.start()+v.duration()||now<v.start()-20);
        var camera=e.getCamera().getPosition();PoseStack pose=new PoseStack();
        for(var fx:active){
            if(DuelDirector.merging()&&!fx.key().equals("duel_merge")&&!fx.key().equals("duel_sky"))continue;
            var ent=fx.anchor()<0||fx.key().equals("cloud")?null:mc.level.getEntity(fx.anchor());
            if(fx.anchor()>=0&&(ent==null||!ent.isAlive())){
                if(!fx.key().equals("cloud"))continue;
                ent=null;
            }
            Vec3 at=ent==null?fx.point():ent.getPosition(e.getPartialTick());
            double age=max(0,now-fx.start()),fade=min(1,min((age+1)/6,(fx.duration()-age)/8));
            if(camera.distanceToSqr(at)>128*128)continue;
            boolean self=ent!=null&&ent==mc.getCameraEntity()&&mc.options.getCameraType().isFirstPerson();
            Vec3 delta=at.subtract(camera);pose.pushPose();pose.translate(delta.x,delta.y,delta.z);
            if(fx.key().startsWith("duel_")){
                DuelArt.render(pose,batch,fx,age,fade,self,at,ent);
                pose.popPose();continue;
            }
            if(fx.key().equals("angel_cut")||fx.key().equals("angel_draw")||fx.key().equals("angel_hit")){
                AngelStrike.draw(pose,batch,fx,ent,at,camera,age,e.getPartialTick());
                pose.popPose();continue;
            }
            if(fx.key().equals("hunt")&&ent!=null){
                var prey=mc.level.getEntity(fx.tier());
                Vec3 hit=prey==null?fx.point():prey.getPosition(e.getPartialTick()).add(0,prey.getBbHeight()*.5,0);
                if(ent instanceof com.tnc.tnc.dark.TNDarkSummonEntity actor)
                    Hollow.hunt(LithicDraw.hide(pose,batch,actor.tier(),age,fade),hit.subtract(at),age/(fx.duration()-1));
                pose.popPose();continue;
            }
            if(fx.key().equals("mouth")&&ent!=null){
                var victim=mc.level.getEntity(fx.tier());
                Vec3 hit=victim==null?fx.point().add(0,.94,0):victim.getPosition(e.getPartialTick()).add(0,victim.getBbHeight()*.52,0);
                Vec3 start=at.add(0,1.26,0).add(ent.getLookAngle().scale(1.42));
                var ray=hit.subtract(start);
                double bite=CrimsonFont.ease((age-36)/22);
                Vec3 centre=hit.add(ray.normalize().scale(6.1*(1-bite))).subtract(at);
                pose.translate(centre.x,centre.y,centre.z);
                pose.mulPose(Axis.YP.rotation((float)atan2(-ray.x,-ray.z)));
                pose.mulPose(Axis.XP.rotation((float)atan2(ray.y,ray.horizontalDistance())));
                Hollow.maw(LithicDraw.hide(pose,batch,4,age,fade),age);
                pose.popPose();continue;
            }
            if(ent!=null){
                float yaw=fx.key().equals("mantle")&&ent instanceof net.minecraft.world.entity.LivingEntity living?
                    net.minecraft.util.Mth.rotLerp(e.getPartialTick(),living.yBodyRotO,living.yBodyRot):ent.getYRot();
                pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            }
            draw(pose,fx,fx.key().equals("mana")?now:age,fx.key().equals("mana")?1:fade,self,ent==null?0:ent.getDeltaMovement().horizontalDistance());
            pose.popPose();
        }
        batch.endBatch();
    }
    static void draw(PoseStack p,StoneScene fx,double t,double a,boolean self,double speed){
        int tier=fx.tier();var b=batch;
        switch(fx.key()){
            case "maul_cut","maul_back","maul_slam","maul_hit","maul_spire","maul_reverse","maul_ridge" -> MaulArt.draw(p,b,fx,t);
            case "tear" -> {p.mulPose(Axis.XP.rotationDegrees(90));rift(p,b,19,.77*a,t);}
            case "grace" -> seal(p,b,holy,3.8,t,a);
            case "burnground","blueground" -> CinderField.render(p,b,fx,t,a);
            case "sentence" -> {
                new CrimsonFont(TNWaterFieldRenderer.surface(p,b),t,a).altar();
                p.translate(0,.457,0);seal(p,b,voids,5.92,t,a);
            }
            case "bloodfire" -> new CrimsonFont(TNWaterFieldRenderer.surface(p,b),Minecraft.getInstance().level.getGameTime()+Minecraft.getInstance().getFrameTime(),1).blood(self);
            case "chaos" -> {p.translate(0,2.1,0);seal(p,b,voids,1.2,t,a);}
            case "cloud" -> {} // Thunder field remains active without the storm canopy.
            case "wind_seed","wind_bloom","wind_exposed" -> GaleArcade.draw(p,b,fx.key(),t,a);
            case "gale" -> TempestDraw.surface(p,b,tier,t,a).gale();
            case "breeze" -> {
                double r=.6+tier*.13;
                for(int i=0;i<2+tier;i++)for(int j=0;j<13;j++){
                    double u=i*2.4+t*.18+j*.15,y=.19+i*.32+.17*sin(u*2);
                    line(p,b,polar(u,r,y),polar(u+.15,r,y+.05*cos(u*2)),r*.021*sin(PI*(j+1)/14),air[i%3+1],a*(self?.28:.78));
                }
            }
            case "mantle" -> {if(!self)TempestDraw.mantle(p,b,tier,t,a,min(1,speed*4));}
            case "shield","mana" -> {
                boolean magic=fx.key().equals("mana");int count=magic?tier:tier+1;
                for(int i=0;i<count;i++){
                    double angle=t*.037+i*2*PI/count;
                    p.pushPose();p.mulPose(Axis.YP.rotation((float)angle));p.translate(0,self?.48:.96+.08*sin(t*.12+i),-1.24);
                    p.mulPose(Axis.YP.rotationDegrees(180));
                    if(magic){
                        for(int j=0;j<6;j++){
                            double u=j*PI/3,v=u+PI/3;
                            line(p,b,new Vec3(.36*sin(u),.48*cos(u),0),new Vec3(.36*sin(v),.48*cos(v),0),.025,tide[1],a*(self?.24:.85));
                        }
                        line(p,b,new Vec3(0,.25,0),new Vec3(0,-.24,0),.04,tide[3],a*.52);
                        p.popPose();continue;
                    }
                    float size=(float)(.73+.106*tier);
                    p.scale(size,size,size);
                    LithicDraw.surface(p,b,tier,t,a*(self?.25:.99)).shield();
                    p.popPose();
                }
                // The relic shield gets a restrained soul-like wake: a dark ring,
                // three broken mineral arcs and a few ember motes.  It stays behind
                // the shield instead of becoming a bright circular HUD effect.
                double orbit=.78+.08*sin(t*.08), pulse=.5+.5*sin(t*.17);
                for(int j=0;j<3;j++){
                    double aa=t*.021+j*2*PI/3, bb=aa+.74+.18*sin(t*.13+j);
                    line(p,b,polar(aa,orbit,-.015),polar(bb,orbit,-.015),.018,0x17131f,a*.42);
                    line(p,b,polar(aa,orbit+.045,.005),polar(aa+.27,orbit+.045,.005),.009,
                        j==1?0xc18b4c:0x6e5039,a*(.22+.18*pulse));
                }
                for(int j=0;j<tier+1;j++){
                    double aa=t*.031+j*LithicMesh.GOLD, rr=1.05+.16*sin(t*.11+j*2.7);
                    line(p,b,polar(aa,rr,.03),polar(aa+.09,rr+.08,.12),.012,0x9a6d42,a*.34);
                }
            }
            case "phantom" -> {
                double scale=.246*LithicMesh.ease(t/23)*(1-.18*(1-a));
                p.translate(0,6.06+.21*sin(t*.081),-6.48);
                StoneParts.draw(p,b,"leviathan17",scale,t,.98*a);
            }
            case "sun","thunder","mountain","tempest" -> {
                int[] c=switch(fx.key()){case "sun"->fire;case "thunder"->storm;case "mountain"->rock;case "tempest"->air;default->voids;};
                p.translate(0,0,-3.7);
                if(c==rock)LithicDraw.surface(p,b,tier,t,a*.86).sovereign();
                else mesh(p,b,StoneParts.avatar,c,.42*a,t,a*.84);
                if(c==air){p.pushPose();p.translate(0,5,0);p.scale(4,4,4);StoneArt.wings(p,b,t);p.popPose();}
                else if(c==rock)for(int i=-1;i<=1;i+=2){
                    p.pushPose();p.translate(i*4.5,3,2.5);p.scale(4,4,4);LithicDraw.surface(p,b,tier,t,a).shield();p.popPose();
                }
                else if(c==fire)for(int i=0;i<13;i++){
                    double angle=2*PI*i/13;
                    Vec3 base=polar(angle,3.3,5.7);
                    line(p,b,base,polar(angle+.16,4.4,9+sin(t*.2+i)),.29,c[2],a*.77);
                }
                else for(int i=-1;i<=1;i+=2){
                    Vec3 q=new Vec3(3*i,10,0);
                    for(int k=1;k<8;k++){
                        Vec3 next=new Vec3(i*(3+k*.57),10+sin(k*8+floor(t*.27))*1.4,0);
                        line(p,b,q,next,.15,c[2],a*.7);line(p,b,q,next,.055,c[3],a);q=next;
                    }
                }
                p.translate(0,7,1);p.mulPose(Axis.XP.rotationDegrees(90));seal(p,b,c,5,t,a*.9);
            }
        }
    }
}
