package com.tnc.animalclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import java.util.Arrays;
import java.util.WeakHashMap;

/** Renderer state is client only. A short blend avoids jumps when locomotion or SHOW changes. */
final class AnimalModel extends EntityModel<Mob> {
    private static final class Motion {
        float last=-1, walk, action, elapsed;
        boolean active;
        void update(float ticks,boolean moving,boolean special) {
            float delta=last<0?20:Math.max(0,ticks-last);
            if (special && !active) elapsed=0;
            else elapsed+=delta/20;
            walk=Mth.approach(walk,moving?1:0,delta*.22f);
            action=Mth.approach(action,special?1:0,delta*.32f);
            last=ticks;
            active=special;
        }
    }
    private final WeakHashMap<Mob,Motion> motions=new WeakHashMap<>();
    private final Signals signals=new Signals();
    private final String id;
    final Rig rig;
    final boolean air,school;
    private final boolean wild,sea,sky,mount,pasture;
    private final Matrix4f transform=new Matrix4f();
    private final Matrix3f normal=new Matrix3f(),basis=new Matrix3f();
    private Motion motion;
    private boolean sheared;
    private int copies,seed;
    private float age,scale,pitch,spread,headTilt,lean,offset,vertical;

    AnimalModel(ResourceLocation key,Rig rig) {
        id=key.getPath();
        this.rig=rig;
        wild=key.getNamespace().equals("tncwonders");
        school=id.equals("reef_glass_school")||id.equals("silverwake_school");
        sea=school||id.equals("veilbell_jelly")||id.equals("lantern_nudibranch");
        sky=switch(id) {
            case "reedwake_swallow","leafscript_starling","sunwheel_eagle","gloamveil_bat","windchime_crane" -> true;
            default -> false;
        };
        mount=id.equals("snow_wolf")||id.equals("mountain_goat")||id.equals("rainbow_unicorn");
        pasture=!wild&&!sky&&!sea&&!mount&&!id.equals("bellwool_sheep");
        air=sky||switch(id) {
            case "post_heron","dewbound_whale","papersail_ray","mirrorwing_moth",
                 "chime_finch","stalactite_bat","storm_ray","cloud_serpent" -> true;
            default -> false;
        };
    }

    @Override public void prepareMobModel(Mob mob,float stride,float speed,float dt) {
        float ticks=mob.tickCount+dt;
        seed=mob.getId();
        age=(ticks+Math.floorMod(seed*29,101))/20;
        motion=motions.computeIfAbsent(mob,m->new Motion());
        boolean moving=speed>.02f || mob.getDeltaMovement().lengthSqr()>.0004;
        boolean special=false;
        copies=1;
        headTilt=lean=spread=offset=vertical=pitch=0;
        sheared=false;
        scale=rig.length*(mob.isBaby()?.55f:1);
        float cycle=(ticks+Math.floorMod(seed*71,223))%224;
        if (wild) {
            special=signals.showing(mob);
            switch(id) {
                case "stalactite_bat" -> {
                    boolean hanging=!special&&!moving;
                    moving=!hanging;
                    special=hanging;
                }
                case "chime_finch" -> moving=mob.getDeltaMovement().lengthSqr()>.0001;
                case "storm_ray","cloud_serpent","moon_fish" -> moving=true;
                case "island_whale" -> {moving=true;vertical=-.26f*scale;}
                case "mirage_fox" -> {
                    if(special&&!signals.flag(null,"enabled")) copies=4;
                }
                case "cloud_sheep" -> {
                    if(special) scale*=1.32f;
                }
            }
        } else if(school) {
            copies=signals.schoolSize(mob);
            spread=signals.amount(mob,"spread",dt);
            moving=true;
            special=spread>.25f;
        } else if (sea) {
            moving|=id.equals("veilbell_jelly");
            special=cycle<30;
        } else if(sky) {
            // Bat clip 2 is the roosting pose, never play it in flight.
            moving=true;
            special=!id.equals("gloamveil_bat") && cycle<14;
            pitch=-mob.getViewXRot(dt);
        } else if(mount) {
            special=!mob.onGround()&&!mob.isInWater()||id.equals("snow_wolf")&&mob.isSprinting();
            lean=signals.amount(mob,"visualRunLean",dt);
            // Shift the centre of the back towards the existing rider seat.
            offset=switch(id) {
                case "rainbow_unicorn" -> .294f;
                case "mountain_goat" -> .038f;
                default -> .51f;
            };
        } else if(pasture) {
            moving|=air;
            special=signals.flag(mob,"isWorking")||(!moving&&cycle<25);
            if(id.equals("springhoof_strider")) special=!mob.onGround()&&!mob.isInWater();
        } else {
            sheared=signals.flag(mob,"isSheared");
            headTilt=-signals.amount(mob,"grazingPitch",dt)-signals.amount(mob,"nuzzlePitch",dt);
            special=!moving && cycle<24;
        }
        motion.update(ticks,moving,special);
    }

    @Override public void setupAnim(Mob mob,float stride,float speed,float time,float yaw,float tilt) {
        // The rig is sampled in renderToBuffer so each fish has an individual phase.
    }

    @Override public void renderToBuffer(PoseStack stack,VertexConsumer out,int light,int overlay,
                                          float red,float green,float blue,float alpha) {
        if (motion==null) return;
        stack.pushPose();
        // Undo only LivingEntityRenderer's ModelPart conversion, keeping yaw, death and leash transforms.
        stack.translate(0,1.501,0);
        stack.scale(-1,-1,1);
        stack.translate(0,vertical,offset);
        if(pitch!=0 || lean!=0) stack.mulPose(Axis.XP.rotationDegrees(pitch-lean*6));
        for(int copy=0;copy<copies;copy++) {
            stack.pushPose();
            float shift=0;
            if(school) {
                float a=copy*2.399963f+seed*.125f;
                float radius=(1.65f+2.3f*spread)*Mth.sqrt((copy+.5f)/copies);
                shift=copy*.193f;
                float sway=Mth.sin(2*age+a);
                stack.translate(radius*Mth.cos(a)+.12f*sway,.41f*Mth.sin(a*3+age*.6f),radius*Mth.sin(a)*1.15f);
                stack.mulPose(Axis.YP.rotationDegrees(10*sway+spread*55*Mth.cos(a)));
            } else if(copy>0) {
                float a=copy*2.094395f;
                float radius=1.6f+1.2f*Mth.sin(age*1.6f);
                stack.translate(radius*Mth.cos(a),0,radius*Mth.sin(a));
                stack.mulPose(Axis.YP.rotationDegrees(copy*75));
            }
            stack.scale(scale/16,scale/16,scale/16);
            Arrays.fill(rig.pose,0);
            float base=1-motion.action;
            rig.clips[0].add(age+shift,base*(1-motion.walk),rig.pose);
            rig.clips[1].add(age+shift,base*motion.walk,rig.pose);
            rig.clips[2].add(motion.elapsed+shift,motion.action,rig.pose);
            if(headTilt!=0 && rig.neck>=0) rig.pose[3+6*rig.neck]+=headTilt;
            rig.solve();
            int last=-1;
            for(Rig.Cube cube:rig.cubes) {
                if(sheared && cube.wool()) continue;
                if(last!=cube.joint()) {
                    last=cube.joint();
                    transform.set(stack.last().pose()).mul(rig.joints[last]);
                    normal.set(stack.last().normal()).mul(basis.set(rig.joints[last]));
                }
                float[] v=cube.mesh();
                for(int f=0;f<v.length;f+=23) {
                    for(int j=f+3;j<f+23;j+=5) {
                        out.vertex(transform,v[j],v[j+1],v[j+2]).color(red,green,blue,alpha)
                            .uv(v[j+3],v[j+4]).overlayCoords(overlay).uv2(light)
                            .normal(normal,v[f],v[f+1],v[f+2]).endVertex();
                    }
                }
            }
            stack.popPose();
        }
        stack.popPose();
    }
}
