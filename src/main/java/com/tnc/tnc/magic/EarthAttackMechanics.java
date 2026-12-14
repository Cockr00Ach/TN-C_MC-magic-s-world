package com.tnc.tnc.magic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.damagesource.DamageSource;
import net.spell_engine.api.spell.SpellInfo;
import net.spell_power.api.*;
public final class EarthAttackMechanics {
    private EarthAttackMechanics(){}
    public static void cast(ServerPlayer player,SpellInfo info,WindEarthVisualRules.Spec spec) {
        int tier=spec.tier(),kind=spec.kind();
        if(!((kind==3&&tier>=2)||(kind==4&&tier>=2)||(kind==5&&tier==5)))return;
        var aimed=TNAimRay.aimedOrNearCrosshairEnemy(player,48,5);
        Vec3 target=aimed==null?player.pick(36,0,false).getLocation():aimed.position();
        Vec3 forward=new Vec3(player.getLookAngle().x,0,player.getLookAngle().z).normalize();
        if(forward.lengthSqr()<.001)forward=new Vec3(0,0,1);
        Vec3 side=new Vec3(-forward.z,0,forward.x);
        var power=SpellPower.getSpellPower(info.spell().school,player);
        DamageSource source=SpellDamageSource.create(info.spell().school,player);
        float damage=(float)(power.randomValue()*EarthActionRules.coefficient(kind,tier));
        if(kind==3&&(tier==2||tier==3)){
            Vec3 ground=groundBelow(player,target);
            int amount=tier==2?1:6;
            int wait=6+(int)Math.min(20,player.distanceToSqr(ground)>144?16:7);
            for(int i=0;i<amount;i++){
                double a=i*Math.PI*2/amount;
                Vec3 pt=i==0?ground:groundBelow(player,ground.add(Math.sin(a)*3,0,Math.cos(a)*3));
                spawn(player,1,"earth_spike_sharp",pt,pt.add(0,5,0),1.6F,5F,wait+2*i,100,damage,2.7,source);
            }
        }
        if(kind==3&&tier>=3) {
            for(int i=0;i<EarthActionRules.shots(tier);i++) {
                if(tier==5) {
                    // 土神的枪：随机一把石化武器先射出去，命中后由巨型土柱把目标顶上天。
                    Vec3 from=player.getEyePosition().add(player.getLookAngle().scale(1.2));
                    String weapon="earth_spike_sharp";
                    var bolt=spawn(player,0,weapon,from,target.add(0,.9,0),4.5F,12F,0,120,damage,3.0,source);
                    if(bolt!=null)bolt.setLaunch(true);
                }
                else {
                    Vec3 start=tier==4?player.position().add(0,3.5+(i/5)*1.8,0).add(side.scale((i%5-2)*1.8))
                            :player.getEyePosition().add(player.getLookAngle().scale(1.2));
                    spawn(player,tier==4?0:5,tier==4?"earth_spear_sharp":"earth_shell",start,target.add(0,.8,0),tier==4?1.4F:2F,tier==4?3F:2F,tier==4?20:i*6,100,damage,tier==4?2.5:3.5,source);
                }
            }
            if(tier==4) {
                Vec3 impact=groundBelow(player,target);
                spawn(player,7,"earth_spike_sharp",impact.add(0,-10,0),impact,6,18,42,100,damage,7,source);
            }
        } else if(kind==4&&tier>=2) {
            if(tier==5) {
                Vec3 ground=groundBelow(player,target);
                // A stationary warning followed by one descent, not a separate set of spike attacks.
                spawn(player,9,"earth_orb",ground.add(0,86,0),ground,36,36,38,200,damage,18,source);
            } else {
                
                int amount=tier==2?3:tier==3?6:16;
                for(int i=0;i<amount;i++){
                    double along=tier==4?(i+1)*1.55:2+i*1.7;
                    double offset=tier==4?FaultRules.offset(i+1)+(i%2==0?-2.75:2.75):tier==3?(i%2==0?.85:-.85):0;
                    Vec3 point=groundBelow(player,player.position().add(forward.scale(along)).add(side.scale(offset)));
                    float width=tier==2?1.55F:tier==3?2.8F:1.94F;
                    float height=tier==2?3+i*1.1F:tier==3?5+i*1.1F:1.7F+(i%4)*.85F;
                    spawn(player,1,"earth_spike_sharp",point,point.add(forward),width,height,tier==4?(int)(i*1.35):i*3,88,damage,tier==4?3.55:width+1,source);
                }
            }
        } else if(kind==5&&tier==5) {
            Vec3 centre=player.position();
            spawn(player,2,"earth_orb",centre.add(0,5,0),centre.add(0,36,0),32,32,0,195,(float)(power.randomValue()*2),spec.radius(),source);
        }
    }
    private static Vec3 groundBelow(ServerPlayer caster,Vec3 target) {
        Vec3 from=target.add(0,3,0),to=target.add(0,-18,0);
        var hit=caster.level().clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster));
        return hit.getType()==HitResult.Type.MISS?target:hit.getLocation();
    }
    private static EarthAttackEntity spawn(ServerPlayer caster,int mode,String model,Vec3 start,Vec3 end,float scale,float height,int wait,int ttl,float damage,double radius,DamageSource source) {
        var entity=WindEarthVisualMechanics.ATTACK.get().create(caster.serverLevel());if(entity==null)return null;
        entity.configure(caster,mode,model,start,end,scale,height,wait,ttl,damage,radius*com.tnc.tnc.arcana.ArcanaBeacon.scale(caster),source);entity.getPersistentData().putFloat("BeaconScale",com.tnc.tnc.arcana.ArcanaBeacon.scale(caster));caster.serverLevel().addFreshEntity(entity);
        if(mode==9)entity.damageCentre=end;
        return entity;
    }
}
