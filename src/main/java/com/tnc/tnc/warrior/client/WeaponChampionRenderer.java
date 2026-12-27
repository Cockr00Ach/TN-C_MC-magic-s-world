package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.warrior.WeaponChampion;
import com.tnc.tnc.warrior.WeaponChampionDuel;
import com.tnc.tnc.warrior.WeaponChampionCue;
import com.tnc.tnc.warrior.WeaponChampionEntity;
import com.tnc.tnc.warrior.WarriorWeaponRanks.Branch;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeaponChampionRenderer extends HumanoidMobRenderer<WeaponChampionEntity, HumanoidModel<WeaponChampionEntity>> {
    private final ResourceLocation skin;

    private WeaponChampionRenderer(EntityRendererProvider.Context context, WeaponChampion style) {
        super(context, new Model(context, style), .45f * style.scale());
        skin = ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/champions/" + style.id() + ".png");
        // Equipment attributes remain server-side. The visible armor is built into each outfit.
    }

    @Override
    protected void scale(WeaponChampionEntity entity, PoseStack pose, float partialTick) {
        float scale = entity.champion().scale();
        float breadth = entity.champion().width() / .76f;
        pose.scale(breadth, scale, breadth);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (var style : WeaponChampion.values()) {
            event.registerEntityRenderer(WeaponChampionDuel.type(style), context -> new WeaponChampionRenderer(context, style));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(WeaponChampionEntity entity) {
        return skin;
    }

    private static final class Model extends HumanoidModel<WeaponChampionEntity> {
        private final WeaponChampion style;
        private final List<WeaponChampionOutfit.Joint> joints;
        private final WeaponChampionOutfit.Beast beast;
        private final ModelPart weaponJoint;
        private final WeaponChampionHead headSurface;
        private int expression;
        private float flourish;
        // Model instances are shared by all champions of a style. Interrupted windups
        // need an entity-local pose even when two bosses render in alternating order.
        private final java.util.Map<WeaponChampionEntity, OpeningBlend> openings = new java.util.WeakHashMap<>();
        private final ModelPart[] humanParts;
        private final org.joml.Quaternionf chest = new org.joml.Quaternionf();
        private final org.joml.Vector3f pivot = new org.joml.Vector3f();

        private Model(EntityRendererProvider.Context context, WeaponChampion style) {
            this(WeaponChampionOutfit.bake(context.getResourceManager(), style), style);
        }

        private Model(WeaponChampionOutfit.Baked outfit, WeaponChampion style) {
            super(outfit.root());
            this.style = style;
            this.joints = outfit.joints();
            this.beast = outfit.beast();
            this.weaponJoint = beast == null ? null : outfit.root().getChild(beast.gripBone());
            this.headSurface = outfit.headSurface();
            this.humanParts = beast == null ? new ModelPart[6 + joints.size()] : null;
            if (humanParts != null) {
                ModelPart[] bones = {body, head, rightArm, leftArm, rightLeg, leftLeg};
                System.arraycopy(bones, 0, humanParts, 0, bones.length);
                for (int i = 0; i < joints.size(); i++) humanParts[6+i] = joints.get(i).part();
            }
        }

        @Override
        public void renderToBuffer(PoseStack poses, VertexConsumer out, int light, int overlay,
                                   float red, float green, float blue, float alpha) {
            super.renderToBuffer(poses, out, light, overlay, red, green, blue, alpha);
            if (headSurface == null || !head.visible) return;
            poses.pushPose();
            head.translateAndRotate(poses);
            headSurface.render(poses.last(), out, light, overlay, red, green, blue, alpha, expression);
            poses.popPose();
        }

        @Override
        public void translateToHand(HumanoidArm arm, PoseStack pose) {
            if (beast == null) {
                super.translateToHand(arm, pose);
                twirl(arm,pose);
                return;
            }
            weaponJoint.translateAndRotate(pose);
            float[] grip = beast.grip(), rot = beast.gripRotation();
            pose.translate(grip[0] / 16, grip[1] / 16, grip[2] / 16);
            pose.mulPose(Axis.ZP.rotationDegrees(rot[2]));
            pose.mulPose(Axis.YP.rotationDegrees(rot[1]));
            pose.mulPose(Axis.XP.rotationDegrees(rot[0]));
            if(arm==HumanoidArm.RIGHT && flourish!=0)pose.mulPose(Axis.ZP.rotationDegrees(flourish));
            // ItemInHandLayer adds (-1, 10, -2) model units for the right wrist after this call.
            pose.translate((arm == HumanoidArm.RIGHT ? 1 : -1) / 16f, -10 / 16f, 2 / 16f);
        }

        private void twirl(HumanoidArm arm,PoseStack pose){
            if(arm!=HumanoidArm.RIGHT || flourish==0)return;
            pose.translate(-1/16f,10/16f,-2/16f);
            pose.mulPose(Axis.ZP.rotationDegrees(flourish));
            pose.translate(1/16f,-10/16f,2/16f);
        }

        @Override
        public void setupAnim(WeaponChampionEntity entity, float walk, float power, float age, float yaw, float pitch) {
            flourish=0;
            head.resetPose();
            body.resetPose();
            rightArm.resetPose();
            leftArm.resetPose();
            rightLeg.resetPose();
            leftLeg.resetPose();
            var warning = entity.warning();
            double now = entity.level().getGameTime() + age - entity.tickCount;
            float wind = warning == null ? 0 : (float) Math.sin(warning.progress(now) * Math.PI / 2);
            var impact = entity.impactCue();
            float recovery = impact == null ? 1 : (float) impact.progress(now);
            float hit = impact == null ? 0 : (float) Math.sin(recovery * Math.PI);
            float open = entity.weaponPose() == 3 ? 1 : 0;
            float breath = (float) Math.sin(age * .115f);
            float step = (float) Math.sin(walk * .67f) * Math.min(1, power);
            if (beast == null) {
                // impact() calls swing() on the damage tick. The human stroke below
                // already passes through contact at that time; suppress its second swing.
                float vanillaAttack = attackTime;
                attackTime = 0;
                super.setupAnim(entity, 0, 0, age, yaw, pitch);
                attackTime = vanillaAttack;
                guardedFootwork(entity, step, power);
                if(entity.getHealth()<=entity.getMaxHealth()*.5f) {
                    body.xRot+=.16f;
                    rightArm.xRot-=.37f;
                    leftArm.zRot-=.23f;
                    head.xRot-=.13f;
                }
                humanCombat(entity, warning, impact, now, open > 0, breath, step);
                showmanship(entity,warning,now);
                hat.copyFrom(head);
                return;
            } else {
                if (open == 0 && impact != null) {
                    // The server can start the next windup on the same tick as the previous impact.
                    float release = Math.min(1, recovery * 4);
                    wind = Math.max(wind, 1 - release * release * (3 - 2 * release));
                    hit = recovery < .25f ? release * release * (3 - 2 * release)
                        : (float) (.5 + .5 * Math.cos((recovery - .25) / .75 * Math.PI));
                }
                expression = wind > .28f || hit > .16f ? 1
                    : Math.floorMod(entity.tickCount + entity.getId() * 17, 83) < 3 ? 2 : 0;
                head.yRot += Math.toRadians(yaw);
                head.xRot += Math.toRadians(pitch);
                animalStance(breath, step, wind, hit, open);
                if (style == WeaponChampion.SPEAR_ELITE && entity.weaponPose() == 4) {
                    float flap = (float) Math.sin(age * .36);
                    rightArm.zRot = 1.05f + .43f * flap;
                    leftArm.zRot = -rightArm.zRot;
                    rightLeg.xRot -= .50f;
                    leftLeg.xRot += .32f;
                } else if (style == WeaponChampion.SPEAR_ELITE && open > 0) {
                    rightArm.zRot += .82f;
                    leftArm.zRot -= .45f;
                    head.xRot += .55f;
                    rightLeg.y += 1.2f;
                } else if (style == WeaponChampion.GREATSWORD_MASTER && entity.weaponPose() == 5) {
                    body.xRot += .35f;
                    head.xRot += .42f;
                    rightArm.xRot -= .42f;
                    rightLeg.xRot -= .30f;
                } else if (style == WeaponChampion.HAMMER_LEGEND && open > 0) {
                    head.xRot -= .35f;
                    rightArm.zRot += .65f;
                    leftArm.zRot -= .65f;
                }
            }
            if (entity.weaponPose() >= 6) {
                float turn = switch (entity.weaponPose()) {
                    case 6 -> -.52f;
                    case 7 -> .52f;
                    case 8 -> -.85f;
                    default -> .98f;
                };
                float twist = turn * (wind - hit);
                body.yRot += twist * .48f;
                if (beast != null && beast.form() == WeaponChampionOutfit.Form.BIRD) {
                    rightLeg.yRot += twist;
                    leftArm.zRot -= Math.abs(twist) * .44f;
                } else if (style.branch() == Branch.BOW) {
                    leftArm.yRot += .50f * wind;
                    rightArm.xRot -= .33f * wind;
                } else {
                    rightArm.yRot += twist;
                    leftArm.yRot += twist * .42f;
                    rightArm.zRot -= twist * .32f;
                }
            }
            if (entity.weaponPose() == 0 && wind == 0 && hit < .05f) {
                guardedFootwork(entity, step, power);
            }
            // Use the weapon's authored keyframes on compatible skeletons. Birds carry their weapon in a claw.
            if (open == 0 && (beast == null || beast.form() == WeaponChampionOutfit.Form.UPRIGHT)) {
                boolean releasing = impact != null && impact.animation() != null && recovery < .35f;
                var cue = releasing ? impact : warning;
                if (cue != null && cue.animation() != null) {
                    var clip = WarriorMartialClips.clip(cue.animation(), entity.getMainHandItem());
                    if (clip != null) {
                        float t = releasing ? .57f + recovery : .57f * (float) cue.progress(now);
                        WarriorPose.applyClip(this, clip, t, false, beast == null ? .95f : .60f);
                    }
                }
            }
            if (open == 0 && entity.weaponPose() != 4 && entity.weaponPose() != 5)
                weightShift(warning, impact, now);
            showmanship(entity,warning,now);
            for (var joint : joints) joint.pose(breath, step, wind, hit, open);
            hat.copyFrom(head);
        }

        private void showmanship(WeaponChampionEntity entity,WeaponChampionCue cue,double now){
            if(entity.weaponPose()==3)return;
            boolean bird=beast!=null && beast.form()==WeaponChampionOutfit.Form.BIRD;
            if(cue!=null){
                double t=cue.progress(now);
                flourish=com.tnc.tnc.warrior.ChampionTiming.flourish(style.branch(),cue.wavesLeft(),t);
                float arc=(float)Math.sin(Math.PI*Math.min(1,t/.72));
                float circle=(float)Math.sin(2*Math.PI*Math.min(1,t/.72));
                float side=(cue.wavesLeft()&1)==0?-1:1;
                body.yRot+=side*.34f*circle;
                head.yRot-=side*.18f*circle;
                if(bird){
                    rightLeg.xRot-=.47f*arc;
                    rightArm.zRot+=.54f*arc;
                    leftArm.zRot-=.54f*arc;
                }else{
                    boolean heavy=style.branch()==Branch.HAMMER || style.branch()==Branch.GREATSWORD;
                    rightArm.yRot+=side*.59f*circle;
                    rightArm.xRot-=(heavy?.85f:.36f)*arc;
                    leftArm.zRot-=.39f*arc;
                    rightLeg.xRot-=.29f*arc;
                    leftLeg.xRot+=.23f*arc;
                    body.xRot+=heavy?.22f*arc:-.12f*arc;
                }
                return;
            }
            double age=entity.tauntAge(now);
            float w=com.tnc.tnc.warrior.ChampionTiming.taunt(age);
            if(w<=0)return;
            float beat=(float)Math.sin((age-4)*Math.PI/4)*w;
            head.xRot-=.31f*w;
            head.zRot+=.15f*w;
            if(bird){
                rightArm.zRot+=w+.28f*beat;
                leftArm.zRot-=w+.28f*beat;
                head.xRot+=.31f*beat;
                rightLeg.xRot-=.4f*w;
            }else if(beast!=null && (beast.form()==WeaponChampionOutfit.Form.APE || beast.form()==WeaponChampionOutfit.Form.BEAR)){
                body.xRot-=.19f*w;
                leftArm.xRot-=1.02f*w+.45f*beat;
                leftArm.yRot+=.86f*w+.36f*beat;
                head.xRot-=.15f*beat;
            }else if(beast!=null && beast.form()==WeaponChampionOutfit.Form.MANTIS){
                leftArm.zRot-=.74f*w+.38f*beat;
                rightArm.zRot+=.74f*w-.38f*beat;
                head.yRot+=.35f*beat;
            }else{
                // Cock the head and beckon twice with the free arm.
                leftArm.xRot+=(-1.58f-leftArm.xRot)*w-.36f*beat;
                leftArm.yRot+=.42f*w;
                leftArm.zRot-=.28f*w;
                rightArm.zRot+=.44f*w;
                body.yRot-=.31f*w;
                flourish=com.tnc.tnc.warrior.ChampionTiming.flourish(style.branch(),1,(age-4)/20);
            }
        }

        private void guardedFootwork(WeaponChampionEntity entity, float step, float power) {
            float yaw = (float) Math.toRadians(entity.yBodyRot);
            double dx = entity.getX() - entity.xo;
            double dz = entity.getZ() - entity.zo;
            double advance = dz * Math.cos(yaw) - dx * Math.sin(yaw);
            float side = (float) Math.max(-1, Math.min(1, (dx * Math.cos(yaw) + dz * Math.sin(yaw)) * 6));
            float stride = advance < -.005 ? -step : step;
            boolean heavy = style.branch() == Branch.HAMMER || style.branch() == Branch.GREATSWORD;
            float load = Math.min(1, power) * (heavy ? .38f : .22f);
            if (beast != null && beast.form() == WeaponChampionOutfit.Form.BIRD) {
                // Keep the armed claw tucked; the free leg and wings carry the step.
                rightLeg.xRot = -.62f + stride * .10f;
                leftLeg.xRot = stride * .50f;
                leftLeg.y -= Math.max(0, stride) * .68f;
                rightArm.zRot += load + side * .12f;
                leftArm.zRot -= load - side * .12f;
                head.z -= Math.abs(step) * .29f;
                return;
            }
            float reach = heavy ? .24f : .39f;
            float flank = heavy ? .24f : .15f;
            rightLeg.xRot = -.20f + reach * stride;
            leftLeg.xRot = .14f - reach * stride;
            rightLeg.zRot = flank + side * step * .20f;
            leftLeg.zRot = -flank - side * step * .20f;
            rightLeg.y -= Math.max(0, stride) * .55f;
            leftLeg.y -= Math.max(0, -stride) * .55f;
            float settle = load * (1 - Math.abs(step));
            body.y += settle;
            head.y += settle;
            rightArm.y += settle;
            leftArm.y += settle;
            body.yRot += .17f + .10f * stride;
            body.zRot += side * .07f;
            if (beast == null) {
                boolean pole = style.branch() == Branch.SPEAR || style.branch() == Branch.HALBERD;
                rightArm.xRot = (heavy ? -1.30f : -.80f) + stride * .06f;
                rightArm.yRot = pole ? -.40f : .24f;
                leftArm.xRot = pole ? -1.10f : -.78f;
                leftArm.yRot = pole ? .45f : -.15f;
            } else {
                rightArm.xRot += step * (heavy ? .30f : .16f);
                leftArm.xRot -= step * (heavy ? .30f : .16f);
            }
        }

        // Add a planted step under the authored clips, blending overlapping combo cues.
        private void weightShift(WeaponChampionCue warning, WeaponChampionCue impact, double now) {
            if (warning == null && impact == null) return;
            float t = warning == null ? 0 : (float) warning.progress(now);
            float release = impact == null ? 1 : (float) impact.progress(now);
            float previous = (1 - ease(release)) * (1 - ease(t));
            float contact = previous + (1 - previous) * crossing(t);
            float load = (1 - previous) * ease(t / .55f) * (1 - crossing(t));
            float push = contact - .62f * load;
            if (beast != null) {
                switch (beast.form()) {
                    case BIRD -> {
                        leftLeg.xRot += .53f * push;
                        rightLeg.z -= 1.24f * contact;
                        rightArm.zRot += .42f * load - .25f * contact;
                        leftArm.zRot -= .42f * load - .25f * contact;
                        head.z -= .86f * push;
                        return;
                    }
                    case MANTIS -> {
                        rightArm.zRot += .36f * load;
                        leftArm.zRot -= .27f * contact;
                        head.zRot += .15f * push;
                    }
                    case APE, BEAR -> {
                        body.xRot += .11f * push;
                        leftArm.zRot -= .26f * load;
                    }
                    default -> {}
                }
            }
            float reach = switch (style.branch()) {
                case SPEAR -> 1.85f;
                case LONGSWORD -> 1.34f;
                case BOW -> .38f;
                default -> .91f;
            };
            float sink = switch (style.branch()) {
                case HAMMER, GREATSWORD -> 1.12f * contact + .35f * load;
                case BOW -> .42f * load;
                default -> .68f * load + .47f * contact;
            };
            if (style.branch() == Branch.SCYTHE || style.branch() == Branch.HALBERD) {
                body.yRot -= .22f * push;
                leftLeg.yRot -= .32f * push;
            }
            body.y += sink;
            head.y += sink;
            rightArm.y += sink;
            leftArm.y += sink;
            rightLeg.z -= reach * push;
            rightLeg.y -= .84f * load;
            rightLeg.xRot -= .15f * reach * contact;
            leftLeg.xRot += .13f * push;
            leftLeg.zRot -= .12f * contact;
        }

        private static float ease(float value) {
            float t = Math.min(1f, Math.max(0f, value));
            return t * t * (3f - 2f * t);
        }

        private void humanCombat(WeaponChampionEntity entity, WeaponChampionCue warning, WeaponChampionCue impact,
                                 double now, boolean open, float breath, float step) {
            float warningTime = warning == null ? 0f : (float) warning.progress(now);
            float recovery = impact == null ? 1f : (float) impact.progress(now);
            float outgoing = (1f - ease(recovery)) * (1f - ease(warningTime));
            float cross = crossing(warningTime);
            float load = ease(warningTime / .64f) * (1f - cross);
            for (var joint : joints)
                joint.pose(breath, step, open ? 0f : load * (1f-outgoing),
                        open ? 0f : outgoing + (1f-outgoing)*cross, open ? 1f : 0f);
            if (open) {
                body.xRot += .19f;
                head.xRot += .22f;
                rightArm.xRot += .39f;
                rightArm.zRot += .20f;
                leftArm.xRot -= .24f;
                leftArm.zRot -= .20f;
                rightLeg.xRot -= .12f;
            } else {
                if (outgoing > 0)
                    humanStroke(entity, impact, recovery, true, outgoing);
                if (warning != null)
                    humanStroke(entity, warning, (float) warning.progress(now), false, 1f - outgoing);
            }
            if (!open) weightShift(warning, impact, now);
            // Arms, head and coat are sibling parts in these outfits. Move their
            // sockets with the chest about the centre of the hips, leaving feet planted.
            chest.rotationZYX(body.zRot, body.yRot, body.xRot);
            for (int i = 0; i < 4; i++) {
                var part = humanParts[i];
                pivot.set(part.x, part.y - 12f, part.z).rotate(chest);
                part.setPos(pivot.x, 12f + pivot.y, pivot.z);
            }
            openings.computeIfAbsent(entity, ignored -> new OpeningBlend(humanParts.length)).apply(humanParts, now, open);
        }

        private static float crossing(float t) {
            float u = Math.min(1f, Math.max(0f, (t-.66f)/.34f));
            return u*u*(2f-u);
        }

        private void humanStroke(WeaponChampionEntity entity, WeaponChampionCue cue, float t,
                                 boolean releasing, float weight) {
            if (weight <= 0) return;
            float cross = releasing ? 1f : crossing(t);
            float load = releasing ? 0f : ease(t / .64f) * (1f - cross);
            float tail = Math.min(1f,t/.32f);
            float follow = releasing ? tail*(2f-tail) : 0f;
            float ready = releasing ? 1f : ease(t / .30f);
            float sign = cue.animation() == com.tnc.tnc.warrior.WarriorAnimation.SLASH_RIGHT ? -1f :
                    cue.animation() != null || (cue.wavesLeft() & 1) != 0 ? 1f : -1f;
            load *= weight;
            cross *= weight;
            follow *= weight;
            ready *= weight;
            var branch = style.branch();
            if (cue.strike() == WeaponChampion.Strike.SWORD_GUARD) {
                rightArm.xRot -= .40f * ready;
                rightArm.yRot -= .79f * ready;
                leftArm.xRot -= .25f * ready;
                body.yRot -= .21f * ready;
            } else if (branch == Branch.BOW) {
                // The champion carries the bow in its right hand. Keep the bow arm
                // raised through release while the drawing hand recoils beside its face.
                rightArm.xRot -= .69f * ready;
                leftArm.xRot -= .65f * ready - .16f * follow;
                rightArm.yRot -= .50f * ready;
                leftArm.yRot += .49f * ready + .37f * load - .38f * follow;
                leftArm.zRot -= .13f * follow;
                body.yRot -= .27f * ready;
            } else {
                boolean pole = branch == Branch.SPEAR;
                boolean high = branch == Branch.GREATSWORD || branch == Branch.HAMMER;
                boolean reach = branch == Branch.HALBERD || branch == Branch.SCYTHE;
                float shoulder = sign * ((pole ? .33f : .72f) * load - (pole ? .24f : .64f) * cross - .20f * follow);
                rightArm.xRot += (high ? -1.02f : pole ? .29f : -.52f) * load
                        - (pole ? .85f : high ? .17f : .49f) * cross + (high ? .55f : .17f) * follow;
                rightArm.yRot += shoulder;
                rightArm.zRot += sign * ((high ? -.34f : .17f) * load - .27f * cross);
                float support = pole || high || reach ? .80f : .27f;
                leftArm.xRot += support * ((high ? -.99f : -.30f) * load - (pole ? .56f : .28f) * cross + .15f * follow);
                leftArm.yRot += support * shoulder * .66f;
                body.yRot += shoulder * .38f;
                body.xRot += (high ? -.13f : -.05f) * load + .14f * cross;
                head.xRot -= .055f * load;
                rightLeg.xRot += .07f * load - .10f * cross;
                leftLeg.xRot -= .06f * load - .07f * cross;
            }
            // Combo cues carry the actual input/finisher animation. Keep footwork
            // advancing underneath it. Its contact phase maps to the server's hit tick.
            if (cue.animation() != null) {
                var clip = WarriorMartialClips.clip(cue.animation(), entity.getMainHandItem());
                if (clip != null) {
                    float contact = switch (cue.animation()) {
                        case SLASH_LEFT, SLASH_RIGHT -> .52f;
                        case SLASH_HORIZONTAL -> branch == Branch.GREATSWORD || branch == Branch.HAMMER ||
                                branch == Branch.SCYTHE ? .107f : 1f / 6f;
                        default -> .61f;
                    };
                    float phase = releasing ? contact + (1f - contact) * t : contact * t;
                    float rightStep = rightLeg.xRot, leftStep = leftLeg.xRot;
                    float look = head.yRot, gaze = head.xRot;
                    float mix = .72f * ready;
                    WarriorPose.applyClip(this, clip, phase, false, mix);
                    rightLeg.xRot += (rightStep - rightLeg.xRot) * .70f;
                    leftLeg.xRot += (leftStep - leftLeg.xRot) * .70f;
                    head.yRot += (look - head.yRot) * .75f;
                    head.xRot += (gaze - head.xRot) * .60f;
                }
            }
        }

        private static final class OpeningBlend {
            private final float[] last, from;
            private OpeningBlend(int count) {
                last = new float[count * 6];
                from = new float[last.length];
            }
            private double seen = Double.NEGATIVE_INFINITY, changed = Double.NEGATIVE_INFINITY;
            private boolean opened;

            // OPEN has no attack cue and may interrupt any frame. Ease from that
            // champion's last displayed pose, including an interrupted early warning.
            void apply(ModelPart[] parts, double now, boolean open) {
                if (open != opened) {
                    changed = now - seen <= 3 ? now : Double.NEGATIVE_INFINITY;
                    System.arraycopy(last, 0, from, 0, last.length);
                    opened = open;
                }
                float weight = ease((float) ((now - changed) / 4));
                for (int i = 0; i < parts.length; i++) {
                    ModelPart p = parts[i];
                    int k = i * 6;
                    if (weight < 1f) {
                        p.setPos(lerp(from[k], p.x, weight), lerp(from[k+1], p.y, weight), lerp(from[k+2], p.z, weight));
                        p.setRotation(angle(from[k+3], p.xRot, weight), angle(from[k+4], p.yRot, weight),
                                angle(from[k+5], p.zRot, weight));
                    }
                    last[k] = p.x; last[k+1] = p.y; last[k+2] = p.z;
                    last[k+3] = p.xRot; last[k+4] = p.yRot; last[k+5] = p.zRot;
                }
                seen = now;
            }

            private static float lerp(float a, float b, float w) { return a + (b - a) * w; }
            private static float angle(float a, float b, float w) {
                return a + (float) Math.atan2(Math.sin(b-a), Math.cos(b-a)) * w;
            }
        }

        private void animalStance(float breath, float step, float wind, float hit, float open) {
            rightLeg.xRot = .48f * step;
            leftLeg.xRot = -.48f * step;
            head.xRot += .025f * breath + .17f * open;
            switch (beast.form()) {
                case UPRIGHT -> {
                    body.yRot = .16f * wind - .20f * hit;
                    rightLeg.zRot = .12f;
                    leftLeg.zRot = -.12f;
                    rightArm.xRot = -.58f - step * .24f;
                    leftArm.xRot = -.74f + step * .24f;
                    rightArm.zRot = .16f;
                    leftArm.zRot = -.22f;
                    switch (style.branch()) {
                        case HAMMER -> {
                            rightArm.xRot += -1.62f * wind + .28f * hit;
                            leftArm.xRot -= .80f * wind;
                            head.y += .55f * wind;
                            if (style == WeaponChampion.HAMMER_LEGEND) head.z += wind * .88f;
                        }
                        case BOW -> {
                            rightArm.xRot -= .94f * wind + .72f * hit;
                            leftArm.xRot -= .84f * wind;
                            leftArm.yRot += .86f * wind - .36f * hit;
                        }
                        default -> {
                            boolean heavy = style.branch() == Branch.GREATSWORD;
                            rightArm.xRot -= (heavy ? 1.24f : .74f) * wind + .35f * hit;
                            rightArm.yRot += .62f * wind - .95f * hit;
                            leftArm.zRot -= (heavy ? .22f : .54f) * hit;
                        }
                    }
                }
                case APE, BEAR -> {
                    boolean bear = beast.form() == WeaponChampionOutfit.Form.BEAR;
                    body.yRot = wind * .21f - hit * .27f;
                    rightArm.xRot = -.40f * step - (bear ? .38f : .60f) - wind * (bear ? 1.96f : .62f) + hit * .33f;
                    leftArm.xRot = .40f * step - .35f - wind * .81f;
                    rightArm.zRot = .14f + wind * .20f;
                    leftArm.zRot = -.14f - wind * .16f;
                    if (!bear) rightArm.yRot += wind * .47f - hit * .69f;
                    head.y += wind * .55f;
                }
                case BIRD -> {
                    rightArm.zRot = .09f + wind * .37f + hit * .65f;
                    leftArm.zRot = -rightArm.zRot;
                    head.z -= wind * .57f + hit * .87f;
                    head.zRot += style == WeaponChampion.SCYTHE_ELITE ? breath * .14f : step * .06f;
                    // The weapon is carried by a claw. The other leg stays planted during the draw.
                    rightLeg.xRot -= .22f + wind * .94f + hit * .30f;
                    rightLeg.y -= wind * .75f;
                    if (style == WeaponChampion.SPEAR_ELITE) {
                        rightLeg.xRot -= .52f + hit * .38f;
                        rightLeg.yRot += wind * .26f - hit * .44f;
                        leftArm.zRot -= wind * .25f;
                    }
                }
                case MANTIS -> {
                    rightArm.xRot = -.68f - wind * .75f + hit * .85f;
                    leftArm.xRot = -.58f - wind * .68f + hit * .72f;
                    rightArm.zRot = .30f + wind * .63f - hit * .68f;
                    leftArm.zRot = -.30f - wind * .63f + hit * .68f;
                    body.xRot = .04f * breath + .10f * open;
                    head.z -= .56f * hit;
                }
            }
        }

    }
}
