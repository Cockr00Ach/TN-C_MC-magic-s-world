package com.tnc.tnc.warrior.client;

import com.tnc.tnc.mount.LandMount;
import com.tnc.tnc.mount.MountRiderPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.WeakHashMap;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import com.tnc.tnc.warrior.WarriorWeapons;

/**
 * 把动作角度扣到玩家模型的骨骼上。
 *
 * <p>两条来源：
 *
 * <ul>
 *   <li><b>Blockbench 关键帧</b>（长剑的四个连招）：{@link WarriorComboAnimations} 读
 *       {@code 战士连招/长剑连招.json}，这里把度换算成弧度逐根骨骼赋值 —— 美术改动画不用改代码；</li>
 *   <li><b>程序化曲线</b>（其余武器）：{@link WarriorPoseMath} 里的纯数学，先算再套。</li>
 * </ul>
 *
 * <p><b>只转骨骼、不碰顶点</b>：所以 Steve 和 Alex 两种手臂粗细、任何皮肤、以及手上
 * 拿着的武器都自动跟着动 —— 这就是"适配玩家体型"的做法。骨名（rightArm/leftArm/
 * body/head/legs）来自 {@link HumanoidModel}，不是写死的坐标。
 */
public final class WarriorPose {

    private static final float DEG = (float) (Math.PI / 180.0);
    private static final WeakHashMap<HumanoidModel<?>,BodyFrame> BASES=new WeakHashMap<>();

    private record BodyFrame(PartPose body,PartPose head,PartPose rightArm,PartPose leftArm,PartPose rightLeg,PartPose leftLeg) {
        BodyFrame(HumanoidModel<?> m) {
            this(m.body.storePose(),m.head.storePose(),m.rightArm.storePose(),m.leftArm.storePose(),
                    m.rightLeg.storePose(),m.leftLeg.storePose());
        }
        void restore(HumanoidModel<?> m) {
            set(m.body,body);set(m.head,head);set(m.rightArm,rightArm);set(m.leftArm,leftArm);
            set(m.rightLeg,rightLeg);set(m.leftLeg,leftLeg);
        }
        private static void set(ModelPart p,PartPose pose) {
            p.setPos(pose.x,pose.y,pose.z);
            p.setRotation(pose.xRot,pose.yRot,pose.zRot);
        }
    }

    /** PlayerModel instances are shared across players and between world and hand passes. */
    public static void beforeSetup(HumanoidModel<?> model) {
        var baseline=BASES.remove(model);
        if(baseline!=null) baseline.restore(model);
    }

    private WarriorPose() {
    }

    public static void apply(Player player, HumanoidModel<?> model) {
        if (WarriorGripArms.rendering()) return;
        var active=WarriorAnimationClient.active(player.getId());
        float knee=kneeWeight(player);
        boolean seated=player.isPassenger();
        boolean customSeat=player.getVehicle() instanceof LandMount;
        boolean pair=com.tnc.tnc.bronze.BronzeTwinWeapon.active(player);
        boolean reacting=player.hurtTime>0 && WarriorWeapons.family(player.getMainHandItem())!=null
                && (active==null || active.animation()!=com.tnc.tnc.warrior.WarriorAnimation.ULTIMATE &&
                    com.tnc.tnc.warrior.WarriorActionCue.of(active.slot())==null);
        var carry=carryClip(player);
        var handling=active==null && !seated && !reacting?WarriorHandling.get(player):null;
        if(knee<=0 && active==null && !customSeat && !pair && !reacting && carry==null && handling==null){
            if(!seated && model instanceof PlayerModel<?> skin)staffCarry(player,skin);
            return;
        }
        var before=new BodyFrame(model);
        BASES.put(model,before);
        try {
            if(carry!=null) {
                float overlay=active==null?1:1-active.weight(Minecraft.getInstance().getFrameTime());
                applyCarry(player,model,carry,overlay);
            }
            if(handling!=null)handleWeapon(player,model,handling);
            applyPose(player,model,active);
            if(reacting){
                float age=player.hurtDuration-player.hurtTime+Minecraft.getInstance().getFrameTime();
                float w=(float)Math.sin(Math.PI*Math.min(1,Math.max(0,age)/Math.max(1,player.hurtDuration)));
                model.body.xRot-=.13f*w;
                model.head.xRot-=.065f*w;
            }
            if (player.getVehicle() instanceof LandMount mount) {
                MountRiderPose seat = MountRiderPose.forSpecies(mount.species());
                applyMountedLeg(model.leftLeg, seat);
                applyMountedLeg(model.rightLeg, seat);
            } else if(seated) {
                BodyFrame.set(model.rightLeg,before.rightLeg());
                BodyFrame.set(model.leftLeg,before.leftLeg());
            }
            if(active!=null || reacting || carry!=null || handling!=null) {
                // The seat fixes both legs in space. Allow the chest to pitch about the hip line.
                if(seated) {
                    model.body.yRot=before.body().yRot;
                    model.body.zRot=before.body().zRot;
                }
                if(active!=null)WarriorHandoff.body(player,model,active);
                var stack=player.getMainHandItem();
                var clip=active==null?carry:WarriorMartialClips.clip(active,stack);
                boolean sharedShoulders=WarriorMartialClips.twoHanded(stack)
                        && (clip==null || !clip.moves("bladeAim"));
                connectJoints(model,before.body(),seated,sharedShoulders);
            }
            if(knee>0)kneel(model,knee);
        } finally {
            // Copy both combat and mounted poses to the skin layers after composing them.
            if (model instanceof PlayerModel<?> skin) {
                skin.rightSleeve.copyFrom(model.rightArm);
                skin.leftSleeve.copyFrom(model.leftArm);
                skin.rightPants.copyFrom(model.rightLeg);
                skin.leftPants.copyFrom(model.leftLeg);
                skin.jacket.copyFrom(model.body);
                skin.hat.copyFrom(model.head);
            }
        }
    }

    /** Carry the sockets about the hips while keeping the authored limb and blade directions. */
    static float kneeWeight(Player p){
        if(p==null || !p.isAlive() || p.isPassenger() || p.isSleeping() || p.isSwimming() || p.isFallFlying()
                || p.isSpectator() || p.isVisuallyCrawling())return 0;
        var mc=Minecraft.getInstance();
        if(mc==null || mc.level==null || mc.level!=p.level())return 0;
        var active=WarriorAnimationClient.active(p.getId());
        if(active!=null && (active.animation()==com.tnc.tnc.warrior.WarriorAnimation.ULTIMATE
                || active.animation()==com.tnc.tnc.warrior.WarriorAnimation.EVADE || active.slot()==1))return 0;
        double now=mc.level.getGameTime()+mc.getFrameTime();
        for(var boss:WarriorLineMotifRenderer.champions(mc.level)){
            float weight=boss.kneeWeight(p.getId(),now);
            if(weight>0 && boss.isAlive())return weight;
        }
        return 0;
    }

    private static void kneel(HumanoidModel<?> m,float w){
        // The vanilla leg is a single rigid segment. Lower the hips while folding
        // one shin back and planting the opposite foot ahead of the pelvis.
        float bend=1.04f*w;
        float drop=12*(1-(float)Math.cos(bend));
        m.rightLeg.xRot+=(1.04f-m.rightLeg.xRot)*w;
        m.leftLeg.xRot+=(-1.04f-m.leftLeg.xRot)*w;
        m.rightLeg.y+=drop;
        m.leftLeg.y+=drop;
        m.body.xRot+=(.53f-m.body.xRot)*w;
        m.head.xRot+=(.67f-m.head.xRot)*w;
        m.body.y+=drop+1.6f*w;
        m.head.y+=drop+1.6f*w;
        m.head.z-=6*w;
        m.body.z-=6*w;
        for(var arm:new ModelPart[]{m.rightArm,m.leftArm}){
            arm.y+=drop+1.6f*w;
            arm.z-=5*w;
            arm.xRot+=(-.52f-arm.xRot)*w;
        }
        m.leftArm.zRot-=.22f*w;
    }

    private static void connectJoints(HumanoidModel<?> m,PartPose original,boolean seated,boolean sharedShoulders) {
        var body=m.body;
        if(body.xRot==original.xRot && body.yRot==original.yRot && body.zRot==original.zRot)return;
        var hips=new Vector3f((m.rightLeg.x+m.leftLeg.x)*.5f,(m.rightLeg.y+m.leftLeg.y)*.5f,(m.rightLeg.z+m.leftLeg.z)*.5f);
        var rest=new Quaternionf().rotationZYX(original.zRot,original.yRot,original.xRot);
        var turn=new Quaternionf().rotationZYX(body.zRot,body.yRot,body.xRot).mul(rest.conjugate());
        carry(body,hips,turn);
        carry(m.head,hips,turn);
        if(sharedShoulders) {
            var middle=new Vector3f((m.rightArm.x+m.leftArm.x)*.5f,(m.rightArm.y+m.leftArm.y)*.5f,(m.rightArm.z+m.leftArm.z)*.5f);
            var shift=new Vector3f(middle).sub(hips).rotate(turn).add(hips).sub(middle);
            m.leftArm.offsetPos(shift);
            m.rightArm.offsetPos(shift);
        } else {
            carry(m.rightArm,hips,turn);
            carry(m.leftArm,hips,turn);
        }
        if(!seated) {
            carry(m.rightLeg,hips,turn);
            carry(m.leftLeg,hips,turn);
        }
    }
    private static boolean heldWand(net.minecraft.world.item.ItemStack stack){
        return stack.getItem() instanceof com.tnc.tnc.adventure.ElementWands.Wand
                || stack.is(com.tnc.tnc.TNMod.WAND.get());
    }
    private static void staffCarry(Player p,PlayerModel<?> model){
        boolean main=heldWand(p.getMainHandItem());
        boolean off=heldWand(p.getOffhandItem());
        if((!main && !off) || p.isUsingItem() || p.isFallFlying() || p.isVisuallySwimming()
                || p.isSleeping() || p.isAutoSpinAttack() || p.isSpectator()
                || model.rightArmPose.isTwoHanded() || model.leftArmPose.isTwoHanded()
                || com.tnc.tnc.magic.compat.CombatCasting.current(p)!=null
                || com.tnc.tnc.tavern.client.TavernOpeningScene.active())return;
        boolean right=p.getMainArm()==HumanoidArm.RIGHT;
        BASES.put(model,new BodyFrame(model));
        if(right?main:off)staffArm(model.rightArm,model.rightSleeve,1,model.attackTime);
        if(right?off:main)staffArm(model.leftArm,model.leftSleeve,-1,model.attackTime);
    }

    private static void staffArm(ModelPart arm,ModelPart sleeve,int side,float swing){
        // The weapon points across the fist. Raise the forearm, retaining a small walking arc.
        float blend=1-(float)Math.sin(Math.PI*swing);
        arm.xRot+=blend*(-68*DEG+(arm.xRot+.31416f)*.13f-arm.xRot);
        arm.yRot+=blend*(side*12*DEG-arm.yRot);
        arm.zRot+=blend*(-side*2*DEG-arm.zRot*.86f);
        sleeve.copyFrom(arm);
    }

    private static void carry(ModelPart part,Vector3f pivot,Quaternionf turn) {
        var point=new Vector3f(part.x,part.y,part.z).sub(pivot).rotate(turn).add(pivot);
        part.setPos(point.x,point.y,point.z);
    }

    private static void applyMountedLeg(ModelPart leg, MountRiderPose pose) {
        var initial = leg.getInitialPose();
        float side = Math.copySign(1.0f, initial.x);
        leg.setPos(side * pose.hipWidth(), initial.y - pose.hipTuck(), initial.z);
        leg.xRot = pose.pitch() * DEG;
        leg.yRot = -side * pose.legYaw() * DEG;
        leg.zRot = -side * pose.spread() * DEG;
    }

    // The last recovery frame is also the player's carry stance. Leave the gait and look
    // direction on the vanilla skeleton, including when an item occupies the support hand.
    static WarriorComboAnimations.Clip carryClip(Player player) {
        if(player.isUsingItem() || player.isPassenger() || player.isSwimming() || player.isFallFlying()
                || player.isSleeping() || player.isSpectator() || player.isVisuallyCrawling()
                || player.swinging || !player.isAlive())return null;
        var stack=player.getMainHandItem();
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(id==null || !id.getNamespace().equals("tnc"))return null;
        return WarriorComboAnimations.all().get(id.getPath()+"_signature_STAGGER");
    }

    private static void handleWeapon(Player player,HumanoidModel<?> model,WarriorHandling state) {
        float partial=Minecraft.getInstance().getFrameTime();
        var f=state.frame(partial);
        boolean left=player.getMainArm()==HumanoidArm.LEFT;
        float side=left?-1:1;
        var main=left?model.leftArm:model.rightArm;
        var support=left?model.rightArm:model.leftArm;
        float lift=-f.lift()*2.9f-f.reach()*1.6f+f.pitch()*DEG*.32f;
        float turn=side*(f.yaw()*DEG*.38f-f.inward()*1.2f);
        main.xRot+=lift;
        main.yRot+=turn;
        main.zRot+=side*f.roll()*DEG*.45f;
        if(player.getOffhandItem().isEmpty() && WarriorMartialClips.twoHanded(player.getMainHandItem())){
            float release=state.release(partial);
            support.xRot+=lift*(1-release)+release*.35f;
            support.yRot+=turn*(1-release);
            support.zRot-=side*.27f*release;
            var flower=state.flower(partial);
            if(flower!=StaffFlower.REST){
                float pass=flower.pass();
                support.xRot+=(-1.42f-support.xRot)*pass;
                support.yRot+=(side*.22f-support.yRot)*pass;
                main.xRot+=.28f*pass;
                model.body.yRot+=side*flower.bank()*DEG*.38f;
                model.body.zRot+=side*flower.rise()*.55f;
            }
        }
        model.body.yRot+=turn*.46f;
        model.body.xRot+=f.brace()*.095f;
        model.body.zRot-=side*f.roll()*DEG*.09f;
        if(player.onGround() && !player.isCrouching()){
            model.rightLeg.xRot+=side*.09f*f.brace();
            model.leftLeg.xRot-=side*.09f*f.brace();
        }
    }

    private static void applyCarry(Player p,HumanoidModel<?> m,WarriorComboAnimations.Clip clip,float overlay) {
        boolean left=p.getMainArm()==HumanoidArm.LEFT;
        var main=left?m.leftArm:m.rightArm;
        var support=left?m.rightArm:m.leftArm;
        float sign=left?-1:1;
        var family=WarriorWeapons.family(p.getMainHandItem());
        if(family==com.tnc.tnc.warrior.WarriorWeaponFamily.BOW) {
            main.xRot=WarriorMotionBlend.angle(main.xRot,-.30f,.65f);
            main.zRot=WarriorMotionBlend.angle(main.zRot,-.12f*sign,.65f);
            return;
        }
        float t=clip.lengthSeconds();
        setArm(main,clip.rotation("armRight",t),sign,1);
        boolean paired=WarriorMartialClips.twoHanded(p.getMainHandItem());
        if(paired && p.getOffhandItem().isEmpty())setArm(support,clip.rotation("armLeft",t),sign,1);
        float partial=Minecraft.getInstance().getFrameTime();
        float speed=Math.min(1,p.walkAnimation.speed(partial));
        float breathing=net.minecraft.util.Mth.sin((p.tickCount+partial)*.082f);
        float foot=net.minecraft.util.Mth.cos(p.walkAnimation.position(partial)*.6662f)*speed;
        float pitch=(clip.rotation("bone",t)[0]*DEG + .012f*breathing
                + (p.isSprinting()?.065f:.023f)*speed + .012f*foot)*overlay;
        m.body.xRot+=pitch;
        m.body.yRot+=clip.rotation("chestTurn",t)[1]*DEG*sign*overlay;
    }

    private static void applyPose(Player player, HumanoidModel<?> model,WarriorAnimationClient.Active active) {
        if (active == null) {
            pairedArms(player,model);
            return;
        }
        var clip = WarriorMartialClips.clip(active,player.getMainHandItem());
        if((clip==null || !clip.moves("viewAngles")) && active.hold() && com.tnc.tnc.warrior.WeaponChargeRules.chargingAnimation(active.animation())
                && active.animation()!=com.tnc.tnc.warrior.WarriorAnimation.BOW_CHARGE){
            boolean spear=WarriorWeapons.family(player.getMainHandItem())==com.tnc.tnc.warrior.WarriorWeaponFamily.SPEAR;
            ModelPart main=player.getMainArm()==HumanoidArm.LEFT?model.leftArm:model.rightArm;
            ModelPart support=player.getMainArm()==HumanoidArm.LEFT?model.rightArm:model.leftArm;
            float w=active.weight(Minecraft.getInstance().getFrameTime());
            main.xRot=WarriorMotionBlend.angle(main.xRot,spear?-1.35f:-2.65f,w);
            main.yRot=WarriorMotionBlend.angle(main.yRot,spear?-.55f:0,w);
            support.xRot=WarriorMotionBlend.angle(support.xRot,spear?-1.1f:-2.3f,w);
            model.body.xRot+=.12f*w;
            pairedArms(player,model);return;
        }
        float raw = active.progress(Minecraft.getInstance().getFrameTime());
        var family=WarriorWeapons.family(player.getMainHandItem());
        float t = active.poseProgress(player,raw);
        boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        float weight=active.weight(Minecraft.getInstance().getFrameTime());
        if (clip != null) {
            boolean aiming=active.animation()==com.tnc.tnc.warrior.WarriorAnimation.BOW_CHARGE && (player.isUsingItem() || active.hold());
            var aimRight=aiming?model.rightArm.storePose():null;
            var aimLeft=aiming?model.leftArm.storePose():null;
            boolean meleeClip = clip.moves("chestTurn") || family != com.tnc.tnc.warrior.WarriorWeaponFamily.BOW && clip.moves("viewStrength");
            float walking = player.walkAnimation.speed(Minecraft.getInstance().getFrameTime());
            float stance = meleeClip ? 1f - .85f * Math.max(0f, Math.min(1f, walking)) : 1f;
            applyClip(model, clip, t, leftHanded, weight, stance, meleeClip);
            if(aiming){
                BodyFrame.set(model.rightArm,aimRight);
                BodyFrame.set(model.leftArm,aimLeft);
            }else if(family==com.tnc.tnc.warrior.WarriorWeaponFamily.BOW &&
                     (active.slot()==0 || active.slot()>=3 && active.slot()<=6 ||
                      active.slot()==com.tnc.tnc.warrior.WarriorActionCue.BOW_LOOSE.id)){
                float elevation=player.getXRot()*DEG*weight;
                model.rightArm.xRot+=elevation;
                model.leftArm.xRot+=elevation;
            }
            brace(model,active,family,raw,weight,leftHanded);
            pairedArms(player,model);
            return;
        }
        WarriorPoseMath.Pose pose = family==com.tnc.tnc.warrior.WarriorWeaponFamily.HAMMER
                ?WarriorHammerGrowth.fallbackPose(active.animation(),t,leftHanded)
                :WarriorPoseMath.of(active.animation(), t, leftHanded);

        model.rightArm.xRot = WarriorMotionBlend.angle(model.rightArm.xRot,pose.rightArmX(),weight);
        model.rightArm.yRot = WarriorMotionBlend.angle(model.rightArm.yRot,pose.rightArmY(),weight);
        model.rightArm.zRot = WarriorMotionBlend.angle(model.rightArm.zRot,pose.rightArmZ(),weight);
        model.leftArm.xRot = WarriorMotionBlend.angle(model.leftArm.xRot,pose.leftArmX(),weight);
        model.leftArm.yRot = WarriorMotionBlend.angle(model.leftArm.yRot,pose.leftArmY(),weight);
        model.leftArm.zRot = WarriorMotionBlend.angle(model.leftArm.zRot,pose.leftArmZ(),weight);

        if (active.animation() != com.tnc.tnc.warrior.WarriorAnimation.SPIN_SLASH)
            model.body.yRot += pose.bodyYaw()*weight;
        model.body.xRot += pose.bodyPitch()*weight;
        model.head.yRot += pose.headYaw()*weight;
        model.head.xRot += pose.headPitch()*weight;
        model.rightLeg.xRot += pose.rightLegX()*weight;
        model.leftLeg.xRot += pose.leftLegX()*weight;

        if(weight>=.999f)twoHandedSupport(player, model, pose, leftHanded);
        brace(model,active,family,raw,weight,leftHanded);
        pairedArms(player,model);
    }
    /** The partner blade follows the native arm timeline; damage is still resolved once by the warrior service. */
    private static void pairedArms(Player player,HumanoidModel<?> model){
        if(!com.tnc.tnc.bronze.BronzeTwinWeapon.active(player))return;
        ModelPart main=player.getMainArm()==HumanoidArm.LEFT?model.leftArm:model.rightArm;
        ModelPart partner=player.getMainArm()==HumanoidArm.LEFT?model.rightArm:model.leftArm;
        partner.xRot=main.xRot;partner.yRot=-main.yRot;partner.zRot=-main.zRot;
    }

    private static void brace(HumanoidModel<?> model,WarriorAnimationClient.Active active,
            com.tnc.tnc.warrior.WarriorWeaponFamily family,float raw,float weight,boolean leftHanded){
        if(com.tnc.tnc.warrior.WarriorActionCue.of(active.slot())!=null ||
                !WarriorHeavyMotion.applies(active.animation(),family,active.hold()))return;
        float load=WarriorHeavyMotion.brace(raw)*weight;
        model.body.xRot+=load;
        model.head.xRot-=load*.35f;
        (leftHanded?model.leftLeg:model.rightLeg).xRot+=load*.65f;
        (leftHanded?model.rightLeg:model.leftLeg).xRot-=load*.45f;
    }

    /**
     * 双手武器的副手：让左臂跟着右臂一起动（镜像）。
     *
     * <p>为什么要强制覆盖：程序化姿势里左臂的角度是 0，也就是“垂在腿边”。
     * 长槍/重剑/战锤一出招，副手就掉下去，看起来像单手提着一根长杆子。
     * 镜像是最保守的做法：两只手的动作完全对称，不会出现“一只手在动、
     * 另一只手在抽筋”这种更难看的情况。
     *
     * <p>只在没有 Blockbench 关键帧的动作上生效：有关键帧时左臂是美术手摆的，
     * 不该被代码抢过去。
     */
    private static void twoHandedSupport(Player player, HumanoidModel<?> model,
                                         WarriorPoseMath.Pose pose, boolean leftHanded) {
        if (leftHanded) {
            return;
        }
        if (!WarriorMartialClips.twoHanded(player.getMainHandItem())) {
            return;
        }
        model.leftArm.xRot = pose.rightArmX();
        model.leftArm.yRot = -pose.rightArmY();
        model.leftArm.zRot = -pose.rightArmZ();
    }

    /**
     * 按关键帧摆姿势。
     *
     * <p>左手玩家不是"重新做一套动画"，而是镜像：左右臂互换、绕竖轴（y）和张角（z）
     * 取反 —— 和 {@link WarriorPoseMath} 里 {@code mirror()} 的口径一致。
     *
     * <p>根骨骼 {@code bone} 只取抬头（x）和侧倾（z）落在 {@code body} 上；<b>绕竖轴
     * （y）的整圈转身不在这里</b>，见方法体里的注释和 {@link WarriorPoseRender}。
     */
    static void applyClip(HumanoidModel<?> model, WarriorComboAnimations.Clip clip,
                          float progress, boolean leftHanded, float weight) {
        applyClip(model, clip, progress, leftHanded, weight, 1f, false);
    }

    private static void applyClip(HumanoidModel<?> model, WarriorComboAnimations.Clip clip,
                                  float progress, boolean leftHanded,float weight, float stance, boolean followLook) {
        float seconds = Math.max(0f, Math.min(1f, progress)) * clip.lengthSeconds();
        float sign = leftHanded ? -1f : 1f;

        setArm(model.rightArm, clip.rotation(leftHanded ? "armLeft" : "armRight", seconds), sign,weight);
        setArm(model.leftArm, clip.rotation(leftHanded ? "armRight" : "armLeft", seconds), sign,weight);

        float[] legRight = clip.rotation(leftHanded ? "legLeft" : "legRight", seconds);
        float[] legLeft = clip.rotation(leftHanded ? "legRight" : "legLeft", seconds);
        setLimb(model.rightLeg, legRight, sign,weight * stance);
        setLimb(model.leftLeg, legLeft, sign,weight * stance);

        float[] head = clip.rotation("head", seconds);
        float xTarget = head[0] * DEG + (followLook ? model.head.xRot : 0f);
        model.head.xRot = WarriorMotionBlend.angle(model.head.xRot, xTarget, weight);
        float yTarget = head[1] * DEG * sign + (followLook ? model.head.yRot : 0f);
        model.head.yRot = WarriorMotionBlend.angle(model.head.yRot, yTarget, weight);
        model.head.zRot = WarriorMotionBlend.angle(model.head.zRot,head[2] * DEG * sign,weight);

        if (clip.moves("bone")) {
            float[] root = clip.rotation("bone", seconds);
            // 抬头/侧倾可以落在躯干上；**绕竖轴的那一圈不能**：手臂、腿都挂在模型根上，
            // 只转躯干等于只拧了一下腰（回旋斩看起来"完全不转"就是这个坑）。
            // 竖直方向的整圈转身由 WarriorPoseRender 在渲染前旋转 PoseStack 完成。
            model.body.xRot += root[0] * DEG * weight;
            if (clip.moves("chestTurn")) {
                model.body.yRot += clip.rotation("chestTurn", seconds)[1] * DEG * sign * weight;
            }
            model.body.zRot += root[2] * DEG * sign * weight;
        }
    }

    /**
     * 根骨骼这一帧要转多少度（整只模型一起转，由 {@link WarriorPoseRender} 施加）。
     *
     * <p>单独抽出来的原因：这是**唯一**一处把 {@code bone} 的 yaw 变成可视转身的地方，
     * 单元测试可以直接钉住它（旋身斩 687.5°、左手镜像取反），不用进游戏看。
     */
    public static float rootYaw(WarriorComboAnimations.Clip clip, float seconds, boolean leftHanded) {
        if (clip == null || !clip.moves("bone")) {
            return 0f;
        }
        float yaw = clip.rotation("bone", seconds)[1];
        return leftHanded ? -yaw : yaw;
    }

    private static void setArm(ModelPart arm, float[] degrees, float sign,float weight) {
        arm.xRot = WarriorMotionBlend.angle(arm.xRot,degrees[0] * DEG,weight);
        arm.yRot = WarriorMotionBlend.angle(arm.yRot,degrees[1] * DEG * sign,weight);
        arm.zRot = WarriorMotionBlend.angle(arm.zRot,degrees[2] * DEG * sign,weight);
    }

    private static void setLimb(ModelPart leg, float[] degrees, float sign,float weight) {
        leg.xRot = WarriorMotionBlend.angle(leg.xRot,degrees[0] * DEG,weight);
        leg.yRot = WarriorMotionBlend.angle(leg.yRot,degrees[1] * DEG * sign,weight);
        leg.zRot = WarriorMotionBlend.angle(leg.zRot,degrees[2] * DEG * sign,weight);
    }
}
