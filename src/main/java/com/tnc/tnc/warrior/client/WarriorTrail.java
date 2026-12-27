package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.warrior.*;
import java.util.*;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

/** Attack-only, weapon-bound swept volume, with a strict per-player geometry budget. */
public final class WarriorTrail {
    record Profile(double outerStart, float outerAlpha, double coreStart, float coreAlpha,
                           boolean tipStreak, float tipStreakAlpha, long life, long finisherLife,
                           int samples, int finisherSamples, float headBoost, boolean edgeLine) {
    }

    /** 长剑：细、快、脆，尾巴短但亮，剑尖一条锐利的剑影。 */
    private static final Profile LONGSWORD_PROFILE =
            new Profile(0.18, 0.50f, 0.54, 1.00f, true, 0.60f, 200, 320, 16, 26, 1.24f, true);
    /** 重剑：宽、厚、慢，斩气从几乎整把剑开始铺，尾巴留得久，像一个"风压面"。 */
    private static final Profile GREATSWORD_PROFILE =
            new Profile(0.02, 0.66f, 0.24, 0.82f, true, 0.66f, 280, 440, 20, 30, 1.12f, true);
    /** 战锤：钝器，没有刃口、没有剑影，只有一大片暖色的"闷"光，短促。 */
    private static final Profile HAMMER_PROFILE =
            new Profile(0.00, 0.78f, 0.62, 0.62f, false, 0f, 165, 250, 14, 20, 1.32f, false);
    /** 长枪：又长又细，亮芯收得紧、尾巴掉得快 —— 突刺要"一道白光穿过去"的观感。 */
    private static final Profile SPEAR_PROFILE =
            new Profile(0.30, 0.46f, 0.64, 1.00f, true, 0.54f, 185, 290, 18, 26, 1.28f, true);

    static Profile profile(WarriorWeaponFamily family) {
        if (family == null) {
            return HAMMER_PROFILE;
        }
        return switch (family) {
            case LONGSWORD -> LONGSWORD_PROFILE;
            case GREATSWORD -> GREATSWORD_PROFILE;
            case HAMMER -> HAMMER_PROFILE;
            case SPEAR -> SPEAR_PROFILE;
            default -> LONGSWORD_PROFILE;
        };
    }

    private static final class State {
        String weapon;
        boolean firstPerson;
        boolean leftHand;
        final Deque<WarriorTrailVolume.Point> history=new ArrayDeque<>();
        List<WarriorTrailVolume.Point> curve=List.of();
        long version,cachedVersion=-1;
        int budget;
        double lastSeen,lastAttack=-10000,start;
        boolean attacking,compact;
        float speed=6;
        State(String weapon){this.weapon=weapon;}
    }
    private static final Map<Integer,State> STATES=new HashMap<>();
    /** 软边贴图的亮度补偿：贴图平均 alpha 0.63 → 补 1.30（不补满，留下渐隐的层次）。 */
    private static final float PLUME_GAIN=1.30f;

    /** 重心档位：贴图有三张（均衡 / 边缘重 / 中心重），见 {@code tools/gen_trail_texture.py}。 */
    static final int PLUME_BALANCED=0,PLUME_EDGE=1,PLUME_CORE=2;

    /**
     * 哪把武器用哪一档重心。
     *
     * <p>用户的要求：**镰刀的刀光重边缘**（刃在两头，光跟着刃走）、**锤子重中心**
     * （钝器是一团闷光、重量在中间），其余武器保持均衡。
     *
     * <p>镰刀按<b>武器 id</b> 认，不按家族认：`doom_scythe` 在数据上挂在重剑 tag 下
     * （`WarriorUltimateEffects` 里也是"poller identity takes priority"），按家族挑会把它
     * 和普通重剑混在一起。
     */
    static int plumeVariant(String weapon,WarriorWeaponFamily family){
        String id=weapon==null?"":weapon;
        if(id.contains("scythe") || id.contains("sickle"))return PLUME_EDGE;
        if(family==WarriorWeaponFamily.HAMMER)return PLUME_CORE;
        return PLUME_BALANCED;
    }

    /**
     * 三张贴图的平均 alpha 不同（均衡 0.459 / 边缘 0.363 / 中心 0.514），
     * 这里按"和均衡一样亮"折算，免得换个重心就整体暗一档。
     */
    static float plumeGain(int variant){
        return switch(variant){
            case PLUME_EDGE->1.26f;
            case PLUME_CORE->0.89f;
            default->1f;
        };
    }

    /**
     * 沿轨迹每格多少个贴图周期 —— 丝线的疏密。除了颜色，这是第二条"一眼认出是哪把武器"的线索：
     * 锤/重剑的丝又长又疏（一大片风压），长剑中等，长枪又细又密（一道快光）。
     * 改这个数只影响花纹密度，不影响亮度或判定。
     */
    static double plumeFrequency(WarriorWeaponFamily family){
        if(family==null)return .30;
        return switch(family){
            case HAMMER->.18;
            case GREATSWORD->.22;
            case SPEAR->.46;
            default->.30;
        };
    }
    private static Object world;
    private static double nextCleanup;
    private WarriorTrail() {}
    private static double now(){return Util.getNanos()/1_000_000.0;}
    static boolean finisher(int id){var a=WarriorAnimationClient.active(id);return a!=null && a.animation().finisher();}
    static boolean attacking(AbstractClientPlayer p){
        var a=WarriorAnimationClient.active(p.getId());
        if(a!=null && a.progress(Minecraft.getInstance().getFrameTime())>=1 && !a.hold())a=null;
        return WarriorTrailAppearance.attacking(a==null?null:a.animation(),a!=null&&a.hold(),p.swinging);
    }
    private static boolean attacking(LivingEntity wielder) {
        if (wielder instanceof AbstractClientPlayer player) return attacking(player);
        var boss = (WeaponChampionEntity) wielder;
        double now = boss.level().getGameTime() + Minecraft.getInstance().getFrameTime();
        var warning = boss.warning();
        var impact = boss.impactCue();
        return warning != null && warning.progress(now) >= .65
            || impact != null && now < impact.start() + impact.ticks();
    }

    private static boolean finishing(LivingEntity wielder) {
        if (!(wielder instanceof WeaponChampionEntity boss)) return finisher(wielder.getId());
        var cue = boss.warning();
        if (cue == null) cue = boss.impactCue();
        return cue != null && (cue.strike().isUltimate() || cue.strike() == WeaponChampion.Strike.COMBO_FINISH);
    }

    /** Called before the ghost from the same actual held-item draw. */
    public static void capture(LivingEntity wielder,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack mount){
        if(!(wielder instanceof AbstractClientPlayer || wielder instanceof WeaponChampionEntity) || (!context.firstPerson() && context!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND && context!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                || left!=(wielder.getMainArm()==HumanoidArm.LEFT))return;
        var mc=Minecraft.getInstance();
        // A local player may also be drawn by a body/shadow mod. Never mix view-space and world-space history.
        if(wielder==mc.player && context.firstPerson()!=mc.options.getCameraType().isFirstPerson())return;
        var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
        var family=WarriorWeapons.family(stack);
        if(world!=wielder.level()){clear();world=wielder.level();}
        if(key==null || family==null || family==WarriorWeaponFamily.BOW || !wielder.isAlive() || wielder.isSpectator()){
            STATES.remove(wielder.getId());return;
        }
        // Travelling cuts track the real edge without enlarging the player's model.
        boolean compact=false;
        if (wielder instanceof AbstractClientPlayer player
                && (family==WarriorWeaponFamily.LONGSWORD || family==WarriorWeaponFamily.GREATSWORD)) {
            var active=WarriorAnimationClient.active(player.getId());
            if (active!=null || player.swinging) {
                var action=active==null?com.tnc.tnc.warrior.WarriorAnimation.SLASH_LEFT:active.animation();
                var clip=active==null?WarriorMartialClips.clip(action,stack):WarriorMartialClips.clip(active,stack);
                compact=clip!=null && clip.moves("bodyTravel");
            }
        }
        Vec3 camera=mc.gameRenderer.getMainCamera().getPosition();
        if(camera.distanceToSqr(wielder.position())>1024){STATES.remove(wielder.getId());return;}
        double time=now();
        if(time>nextCleanup){STATES.values().removeIf(s->time-s.lastSeen>2000);nextCleanup=time+1000;}
        String identity=key.toString();State state=STATES.get(wielder.getId());
        if(state==null || !state.weapon.equals(identity) || state.firstPerson!=context.firstPerson() || state.leftHand!=left){state=new State(identity);STATES.put(wielder.getId(),state);}
        state.firstPerson=context.firstPerson();
        state.leftHand=left;
        state.lastSeen=time;
        boolean attack=attacking(wielder);
        double life=finishing(wielder)?profile(family).finisherLife():profile(family).life();
        while(!state.history.isEmpty() && time-state.history.peekFirst().at()>life){state.history.removeFirst();state.version++;}
        if(!attack){state.attacking=false;return;}
        if(state.compact!=compact){
            state.compact=compact;state.start=time;state.history.clear();state.version++;state.speed=0;
        }
        if(!state.attacking && time-state.lastAttack>140){state.start=time;state.history.clear();state.version++;}
        state.attacking=true;state.lastAttack=time;
        var previous=state.history.peekLast();
        if(previous!=null && time-previous.at()<7.5)return;
        var model=mc.getItemRenderer().getModel(stack,wielder.level(),wielder,wielder.getId()+context.ordinal());
        PoseStack pose=new PoseStack();pose.last().pose().set(mount.last().pose());
        model.getTransforms().getTransform(context).apply(left,pose);
        var authored=WarriorModelBlade.find(key);
        Vec3 grip=authored.isPresent()?authored.get().grip():WarriorModelGrip.find(key).orElse(new Vec3(3/16.0,3/16.0,.5));
        Vec3 tip=authored.isPresent()?authored.get().tip():WarriorModelBlade.fromBaked(key,model,grip).tip();
        Vec3 origin=context.firstPerson()?Vec3.ZERO:camera;
        Vec3 hiltWorld=world(pose,grip,origin),tipWorld=world(pose,tip,origin);
        if(previous!=null){
            double elapsed=time-previous.at();
            if(elapsed>160 || previous.hilt().distanceToSqr(hiltWorld)>4){state.history.clear();state.version++;}
            else {
                double distance=previous.tip().distanceTo(tipWorld);
                if(distance<.0005)return;
                float target=(float)(distance*1000/Math.max(1,elapsed));
                state.speed+=(target-state.speed)*(float)(1-Math.exp(-elapsed/45));
            }
        }
        state.history.addLast(new WarriorTrailVolume.Point(hiltWorld,tipWorld,time));state.version++;
        while(state.history.size()>WarriorTrailVolume.HISTORY)state.history.removeFirst();
    }
    private static Vec3 world(PoseStack pose,Vec3 p,Vec3 camera){
        var v=pose.last().pose().transformPosition(new Vector3f((float)p.x-.5f,(float)p.y-.5f,(float)p.z-.5f));
        return new Vec3(v.x,v.y,v.z).add(camera);
    }
    static float ghostVisibility(AbstractClientPlayer player){
        State s=STATES.get(player.getId());if(s==null || s.compact)return 0;
        double t=now();
        return WarriorTrailAppearance.visibility(t-s.start,t-s.lastAttack,s.attacking && attacking(player));
    }
    public static void renderHeldTrail(LivingEntity entity,ItemDisplayContext context,boolean left,MultiBufferSource buffer){
        if (entity instanceof WeaponChampionEntity boss) {
            var mainHand = boss.getMainArm() == HumanoidArm.LEFT ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            if (context == mainHand) render(boss, buffer, false);
        }
        if(context.firstPerson() && entity instanceof AbstractClientPlayer player
                && left==(player.getMainArm()==HumanoidArm.LEFT))render(player,buffer,true);
    }
    static void render(AbstractClientPlayer player,MultiBufferSource buffer){render(player,buffer,false);}
    private static void render(LivingEntity wielder,MultiBufferSource buffer,boolean firstPerson){
        State state=STATES.get(wielder.getId());if(state==null || state.firstPerson!=firstPerson || state.history.size()<2)return;
        var mc=Minecraft.getInstance();Vec3 camera=mc.gameRenderer.getMainCamera().getPosition();
        double distance=camera.distanceToSqr(wielder.position());if(distance>1024)return;
        var family=WarriorWeapons.family(wielder.getMainHandItem());if(family==null || family==WarriorWeaponFamily.BOW)return;
        double time=now(),life=finishing(wielder)?profile(family).finisherLife():profile(family).life();
        if(state.compact)life=Math.min(life,155);
        if(time-state.history.peekLast().at()>life){state.history.clear();state.curve=List.of();state.version++;return;}
        int budget=distance>144?WarriorTrailVolume.FAR_POINTS:WarriorTrailVolume.NEAR_POINTS;
        if(state.cachedVersion!=state.version || state.budget!=budget){
            state.curve=WarriorTrailVolume.resample(new ArrayList<>(state.history),budget);state.cachedVersion=state.version;state.budget=budget;
        }
        var stack=wielder.getMainHandItem();var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
        String element=stack.hasTag()?stack.getTag().getString(WindInfusion.ELEMENT_KEY):"";
        // ★ 2026-11-08 领域法术（作者："战士的刀光剑影变成黑色"）——
        //   领域开着的时候，刀光按领域元素重上色：雷＝紫电、暗＝近黑 ✓
        //   走效果读状态（客户端本来就有），不需要额外发包 ✓
        String domain=com.tnc.tnc.warrior.WarriorDomainLink.activeElementId(wielder);
        if(domain!=null)element=domain;
        var style=WarriorTrailAppearance.of(key==null?"":key.getPath(),family,element);
        double scale=!state.compact && wielder instanceof AbstractClientPlayer player && !WarriorPhantomRenderer.disabled()
                ? Math.max(1,WarriorPhantomRenderer.scaleFor(player)) : 1;
        int variant=plumeVariant(key==null?"":key.getPath(),family);
        var out=WarriorTrailRenderType.plume(buffer,plumeFrequency(family),variant);
        Vec3 origin=firstPerson?Vec3.ZERO:camera;
        float ramp=(float)Math.max(0,Math.min(1,(time-state.start)/40));
        // 贴图软边的平均 alpha 只有 ~0.46（中间最实、两侧渐隐），所以整体补一点亮度，
        // 不然换成软边之后整条会显得"淡了一圈"；三档重心本身的平均亮度也不一样，再按档折算一次。
        float intensity=ramp*(.40f+.22f*Math.min(1,state.speed/12))*(firstPerson?.78f:1f)*PLUME_GAIN*plumeGain(variant);
        WarriorTrailVolume.Sink sink=new WarriorTrailVolume.Sink(){
                    @Override public void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,float aa,float ab,float ac,float ad){
                        gradient(a,b,c,d,color,color,color,color,aa,ab,ac,ad);
                    }
                    @Override public void gradient(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int ca,int cb,int cc,int cd,float aa,float ab,float ac,float ad){
                        vertex(out,a,origin,ca,aa);vertex(out,b,origin,cb,ab);vertex(out,c,origin,cc,ac);vertex(out,d,origin,cd,ad);
                    }
                };
        WarriorTrailVolume.emit(state.curve,time,life,state.compact?.46:profile(family).outerStart(),scale,style,intensity,sink);
        if(family==WarriorWeaponFamily.GREATSWORD && !state.compact && (firstPerson || wielder.distanceToSqr(camera)<24*24))
            WarriorBladeEcho.emit(state.curve,time,life,scale,style.core(),sink);
        // 战锤下砸的"扩散影"：只看几何（最后 120 ms 锤尖掉了多少），所以任何下砸动作都会出。
        // 第一人称不画 —— 那是给别人看的、也怕和手持视图的矩阵打架。
        if(!firstPerson){
            WarriorSlamRipple.sample(wielder.getId(),key==null?"":key.getPath(),family,state.curve,(long)time,style.shell());
            WarriorSlamRipple.render(wielder.getId(),buffer,camera,(long)time);
        }
    }
    private static void vertex(VertexConsumer out,Vec3 p,Vec3 camera,int color,float alpha){
        out.vertex(p.x-camera.x,p.y-camera.y,p.z-camera.z).color((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,alpha).endVertex();
    }
    static void clear(){STATES.clear();WarriorSlamRipple.clear();world=null;}
}
