package com.tnc.tnc.client;

import com.tnc.tnc.magic.StoneScene;
import com.tnc.tnc.world.yan.YanPrologue;
import net.minecraft.client.*;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.tnc.tnc.world.yan.DuelRules.*;
import static com.tnc.tnc.client.LithicMesh.ease;
import static java.lang.Math.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class DuelDirector {
    static ArmorStand lens;
    static CameraType previous;
    static ClientLevel world;
    static StoneScene shot,hero,yan;
    static Vec3 focusPoint;
    static long truceUntil;
    static void receive(StoneScene f){
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.level.dimension()!=YanPrologue.WORLD)return;
        if(world!=mc.level){close();world=mc.level;hero=yan=null;truceUntil=0;}
        if(f.key().equals("duel_word")){
            if(f.anchor()==mc.player.getId())hero=f;else yan=f;
        }
        if(f.anchor()!=mc.player.getId())return;
        if(f.key().equals("duel_intro")){hero=yan=null;truceUntil=f.start()+f.duration();return;}
        if(f.key().equals("duel_merge")||f.key().equals("duel_end")){
            close();shot=f;
            previous=mc.options.getCameraType();
            lens=new ArmorStand(world,mc.player.getX(),mc.player.getY(),mc.player.getZ());
            lens.setInvisible(true);
            move(0,true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setCameraEntity(lens);
        }
    }
    public static void close(){
        var mc=Minecraft.getInstance();
        if(lens!=null){
            if(mc.getCameraEntity()==lens&&mc.player!=null)mc.setCameraEntity(mc.player);
            mc.options.setCameraType(merging()?CameraType.FIRST_PERSON:previous);
        }
        lens=null;shot=null;focusPoint=null;
    }
    static boolean merging(){return shot!=null&&shot.key().equals("duel_merge");}
    private static int held;
    private static boolean fused(){
        var mc=Minecraft.getInstance();
        return mc.player!=null&&mc.level!=null&&mc.level.dimension()==YanPrologue.WORLD
            &&com.tnc.tnc.world.yan.YanPrologueSpells.isFusedWand(mc.player.getMainHandItem());
    }
    @SubscribeEvent public static void use(InputEvent.InteractionKeyMappingTriggered e){
        if((world!=null&&Minecraft.getInstance().level==world&&world.getGameTime()<truceUntil&&(e.isAttack()||e.isUseItem()))||(e.isUseItem()&&fused())){e.setSwingHand(false);e.setCanceled(true);}
    }
    private static void charge(){
        var mc=Minecraft.getInstance();
        if(lens!=null||!fused()||mc.screen!=null||mc.gameMode==null||!mc.options.keyUse.isDown()){
            held=0;return;
        }
        if(held<HOLD&&++held==HOLD)mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND);
    }
    public static boolean duelStaff(net.minecraft.world.entity.LivingEntity player){
        return player instanceof AbstractClientPlayer
            && (com.tnc.tnc.world.yan.YanPrologueSpells.isWand(player.getMainHandItem())
                || (player.level().dimension().equals(YanPrologue.WORLD)
                    && player.getMainHandItem().getItem() instanceof com.tnc.tnc.adventure.ElementWands.Wand));
    }
    private static final java.util.Set<AbstractClientPlayer> grips=
        java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private record Grip(AbstractClientPlayer player) implements dev.kosmx.playerAnim.api.layered.IAnimation {
        public boolean isActive(){return duelStaff(player);}
        public void setupAnim(float partial){}
        public Vec3f get3DTransform(String part,TransformType type,float partial,Vec3f current){
            boolean left=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT;
            if(part.equals(left?"leftItem":"rightItem"))return new Vec3f(0,0,0);
            if(!part.equals(left?"leftArm":"rightArm"))return current;
            if(type==TransformType.BEND)return new Vec3f(0,0,0);
            if(type==TransformType.ROTATION)return new Vec3f(gripAngle(player),0,left?-.105f:.105f);
            return current;
        }
    }
    public static float gripAngle(net.minecraft.world.entity.LivingEntity player){
        return relaxedStaffGrip(player)?-.065f:-.23f;
    }
    @SubscribeEvent public static void grip(RenderPlayerEvent.Pre event){
        if(event.getEntity() instanceof AbstractClientPlayer player && duelStaff(player)&&grips.add(player)){
            PlayerAnimationAccess.getPlayerAnimLayer(player).addAnimLayer(10000,new Grip(player));
        }
    }
    @SubscribeEvent public static void actor(RenderPlayerEvent.Pre e){
        var p=Minecraft.getInstance().player;
        if(shot==null||p==null||e.getEntity()!=p)return;
        double t=world.getGameTime()-shot.start()+e.getPartialTick();
        if(!merging()){
            if(t>=VANISH)e.setCanceled(true);
            return;
        }
        var pose=e.getPoseStack();
        double dy=shot.point().y+elevation(t)-p.getPosition(e.getPartialTick()).y;
        double crouch=ease((t-LAND+2)/4)*(1-ease((t-LAND-3)/13));
        double dive=ease((t-DROP+3)/9)*(1-ease((t-LAND)/9));
        pose.translate(0,dy,0);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-p.yBodyRot));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float)(16*dive+22*crouch)));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(p.yBodyRot));
        pose.scale(1,(float)(1-.21*crouch),1);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        charge();
        if(shot==null)return;
        var mc=Minecraft.getInstance();
        if(world!=mc.level||mc.player==null||mc.getCameraEntity()!=lens){close();return;}
        if(mc.isPaused())return;
        double age=world.getGameTime()-shot.start();
        if(age< -2||age>=shot.duration()-1){close();return;}
        move(age,false);
    }
    static Vec3 ball(Vec3 end,double t){
        double u=ease((t-RELEASE)/(BREAK-RELEASE));
        return end.add(0,7.25,0).lerp(end.normalize().scale(2.55).add(0,1.42,0),u);
    }
    static void move(double t,boolean start){
        var p=Minecraft.getInstance().player;
        Vec3 base=p.position(),end=shot.point().subtract(base);
        Vec3 n=end.normalize(),side=n.cross(new Vec3(0,1,0));
        Vec3 eye,focus;
        if(shot.key().equals("duel_merge")){
            base=new Vec3(base.x,shot.point().y+elevation(t),base.z);
            n=end.multiply(1,0,1).normalize();side=n.cross(new Vec3(0,1,0));
            double a=ease(t/MERGE_HIT),b=ease((t-DROP+19)/22),hit=t-LAND;
            // Frame the bottom seal above the HUD while keeping the full ring in view.
            focus=n.scale(6.5).add(0,2.15,0).lerp(new Vec3(0,1,0),b);
            eye=n.scale(-10.3+1.3*a).add(side.scale(1.6-1.4*a)).add(0,4.35+.35*a,0)
                .lerp(side.scale(5.2).add(n.scale(-3)).add(0,2.2+min(2,elevation(t)*.25),0),b);
            if(hit>=0&&hit<10)eye=eye.add(0,.17*cos(hit*3)*(1-hit/10),0);
        }else{
            Vec3 orb=ball(end,t),heart=n.scale(.56).add(0,1.34,0);
            double push=ease((t-27)/67),chase=ease((t-RELEASE)/55);
            focus=end.add(0,3.1,0).lerp(orb,push);
            eye=orb.add(side.scale(5.2+push*2.5)).add(n.scale(-15+push*10)).add(0,-3+push*5,0);
            eye=eye.lerp(orb.add(side.scale(8.5)).add(n.scale(-1.1)).add(0,2,0),chase);
            double cut=ease((t-BREAK+28)/23);
            eye=eye.lerp(side.scale(4.4).add(n.scale(2.2)).add(0,1.95,0),cut);
            focus=focus.lerp(heart.add(n.scale(.61)),cut);
            double detail=ease((t-BREAK)/23);
            eye=eye.lerp(heart.add(n.scale(1.42)).add(side.scale(.72)).add(0,.21,0),detail);
            focus=focus.lerp(heart,detail);
            double recoil=ease((t-SHATTER-2)/17);
            focus=focus.lerp(new Vec3(0,1,0),recoil);
            eye=eye.lerp(side.scale(4.5).add(n.scale(2.8)).add(0,2.35,0),recoil);
            if(t>=BREAK&&t<BREAK+9)eye=eye.add(0,.074*sin(4*t),0);
        }
        focusPoint=base.add(focus);
        Vec3 look=focus.subtract(eye);
        eye=eye.add(base);
        lens.setOldPosAndRot();
        lens.setPos(eye.x,eye.y-lens.getEyeHeight(),eye.z);
        float yaw=(float)toDegrees(atan2(-look.x,look.z));
        lens.setYRot(lens.yRotO+net.minecraft.util.Mth.wrapDegrees(yaw-lens.yRotO));
        lens.setXRot((float)-toDegrees(atan2(look.y,look.horizontalDistance())));
        if(start)lens.setOldPosAndRot();
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void aim(ViewportEvent.ComputeCameraAngles e){
        if(lens==null||focusPoint==null||Minecraft.getInstance().getCameraEntity()!=lens)return;
        Vec3 d=focusPoint.subtract(e.getCamera().getPosition());
        e.setYaw((float)toDegrees(atan2(-d.x,d.z)));
        e.setPitch((float)-toDegrees(atan2(d.y,d.horizontalDistance())));
        e.setRoll(0);
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void fusionFov(ViewportEvent.ComputeFov event){
        if(merging()&&Minecraft.getInstance().getCameraEntity()==lens)event.setFOV(60);
    }
    public static boolean relaxedStaffGrip(net.minecraft.world.entity.LivingEntity player){
        return player.level().dimension().equals(YanPrologue.WORLD)
            && com.tnc.tnc.world.yan.YanPrologueSpells.isWand(player.getMainHandItem())
            && !player.isUsingItem()
            && (!(player instanceof net.spell_engine.internals.casting.SpellCasterEntity caster)
                || caster.getSpellCastProcess()==null);
    }

    @SubscribeEvent
    public static void hands(RenderHandEvent event){
        if(lens!=null){
            event.setCanceled(true);
            return;
        }
        var player=Minecraft.getInstance().player;
        if(player==null||event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND
            ||!relaxedStaffGrip(player))return;
        float side=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT?-1:1;
        var pose=event.getPoseStack();
        pose.translate(.12*side,-.145,.16);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(6*side));
    }
    @SubscribeEvent public static void bubble(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        if(mc.level!=world||world==null||mc.player==null)return;
        if(lens==null&&fused()&&!mc.options.hideGui){
            var g=e.getGuiGraphics();
            String text="长按右键 释放  「五行归墟·寂世崩解之万象噬灭本源」";
            int w=mc.font.width(text);
            float zoom=min(1f,(g.guiWidth()-24f)/w);
            g.pose().pushPose();g.pose().translate(g.guiWidth()/2,32,0);g.pose().scale(zoom,zoom,1);
            g.fill(-w/2-7,0,w/2+7,18,0xd8100b21);
            g.fill(-w/2,17,-w/2+w*held/HOLD,19,0xffceaeff);
            g.drawString(mc.font,text,-w/2,5,0xfff6eaff,true);
            g.pose().popPose();
        }
        for(int i=0;i<2;i++){
            var f=i==0?yan:hero;
            if(f==null)continue;
            long age=world.getGameTime()-f.start();
            if(age<0||age>=f.duration())continue;
            var g=e.getGuiGraphics();var font=mc.font;
            String msg=(i==0?"衍  ":"归衡  ")+DuelArt.WORDS[f.tier()];
            int W=g.guiWidth(),H=g.guiHeight(),w=font.width(msg)+22;
            int x=(W-w)/2,y=merging()?(i==0?29:H-36):(i==0?max(35,H/5):H*2/3);
            if(i==0&&lens==null){
                var actor=world.getEntity(f.anchor());
                var camera=mc.gameRenderer.getMainCamera();
                if(actor!=null){
                    var rel=actor.position().add(0,3.55,0).subtract(camera.getPosition()).toVector3f();
                    rel.rotate(new org.joml.Quaternionf(camera.rotation()).conjugate());
                    if(rel.z<-.1f){
                        double k=H/(-2*rel.z*tan(toRadians(mc.options.fov().get())*.5));
                        x=max(5,min(W-w-5,(int)((W-w)/2+k*rel.x)));
                        y=max(fused()?58:35,min(H/2,(int)(H/2-k*rel.y-30)));
                    }
                }
            }
            int edge=i==0?0xffb99aff:0xff61b7ff;
            g.fill(x-2,y+2,x+w+2,y+20,0xdb0b1021);
            g.fill(x,y,x+w,y+22,0xeb0d1020);
            g.fill(x+2,y,x+w-2,y+1,edge);
            for(int j=0;j<5;j++){
                int cx=x+w/2,cy=i==0?y+22+j:y-1-j;
                g.fill(cx-5+j,cy,cx+5-j,cy+1,edge);
            }
            g.drawString(font,msg,x+11,y+7,0xfff9f8ff,true);
        }
    }
}
