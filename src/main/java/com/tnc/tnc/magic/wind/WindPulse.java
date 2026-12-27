package com.tnc.tnc.magic.wind;

import com.tnc.tnc.magic.*;
import com.tnc.tnc.magic.water.*;
import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.damagesource.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class WindPulse {
    private static final List<WindPulse> zones=new ArrayList<>();
    private final ServerLevel level;
    private final UUID owner;
    private final Vec3 at;
    private final long created;
    private long end;
    private boolean field;

    private WindPulse(ServerPlayer p,LivingEntity victim){
        level=p.serverLevel();owner=p.getUUID();
        at=victim.position().add(.75,0,0);
        created=level.getGameTime();end=created+WindPulseRules.ORB;
        StoneScene.show(level,"wind_seed",1,null,at,WindPulseRules.ORB);
    }
    private boolean contains(LivingEntity target){
        Vec3 delta=target.position().subtract(at);
        return WindPulseRules.inside(delta.horizontalDistanceSqr(),delta.y,field);
    }
    private ServerPlayer caster(){
        return level.getEntity(owner) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator()?p:null;
    }
    private static boolean enemy(ServerPlayer p,LivingEntity target){
        return p!=null && WaterSpellRules.enemy(p,target);
    }
    private void open(){
        field=true;
        end=level.getGameTime()+WindPulseRules.FIELD;
        StoneScene.show(level,"wind_bloom",1,null,at,WindPulseRules.FIELD);
        level.playSound(null,at.x,at.y,at.z,net.minecraft.sounds.SoundEvents.ELYTRA_FLYING,
            net.minecraft.sounds.SoundSource.PLAYERS,.8f,1.35f);
    }
    public static final class Hit extends DamageSource implements com.tnc.tnc.equipment.ElementalAccessoryRules.Source {
        @Override public Element school(){return element;}
        final boolean wind,enabled;
        public final Element element;
        public Hit(DamageSource src,boolean wind,boolean enabled){
            this(src,wind?Element.WIND:Element.EARTH,enabled);
        }
        public Hit(DamageSource src,Element element,boolean enabled){
            super(src.typeHolder(),src.getDirectEntity(),src.getEntity());
            this.element=element;this.wind=element==Element.WIND;this.enabled=enabled;
        }
    }
    private static boolean wind(DamageSource s){
        var d=s.getDirectEntity();
        return s instanceof Hit hit?hit.wind:d instanceof TNWindBladeEntity || d instanceof TNTornadoEntity
            || d instanceof WindBallEntity || d instanceof WindVolleyEntity || d instanceof WindWeaponEntity;
    }
    private static boolean other(DamageSource s){
        if(s instanceof Hit hit)return !hit.wind;
        var d=s.getDirectEntity();
        if(d instanceof com.tnc.tnc.magic.fire.TNSolarJudgmentField || d instanceof com.tnc.tnc.magic.fire.TNFlameDemonField
            || s instanceof Wetness.Hit || d instanceof TNWaterLanceEntity || d instanceof TNWaterBoltEntity || d instanceof TNWaterFieldEntity || d instanceof EarthAttackEntity
            || d instanceof TNNightGripEntity || d instanceof DarkFogCloudEntity || d instanceof TNThunderOrbEntity
            || d instanceof TNLightningStrikeEntity || d instanceof com.tnc.tnc.magic.thunderseal.ThunderSealEntity
            || d instanceof com.tnc.tnc.magic.fire.TNFireBoltEntity || d instanceof com.tnc.tnc.light.TNLightBeamEntity)return true;
        if(s.is(DamageTypes.ON_FIRE)||s.is(DamageTypes.LIGHTNING_BOLT))return true;
        var id=s.typeHolder().unwrapKey().orElse(null);
        if(id==null)return false;
        var key=id.location();
        if(key.getNamespace().equals("tnc"))return key.getPath().equals("static_echo");
        return key.getNamespace().equals("spell_power") && switch(key.getPath()){
            case "fire","lightning","soul","healing","light","dark","water","earth","frost","arcane"->true;
            default->false;
        };
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hit(LivingDamageEvent e){
        var target=e.getEntity();var src=e.getSource();
        if(e.getAmount()<=0 || !(src.getEntity() instanceof ServerPlayer p)
            || !(target.level() instanceof ServerLevel level) || p.level()!=level)return;
        long now=level.getGameTime();
        if(wind(src)){
            if(!enemy(p,target) || !(src instanceof Hit h?h.enabled:ElementPassives.allowed(p,src,Element.WIND)))return;
            int count=0;
            for(var z:zones)if(z.owner.equals(p.getUUID()) && z.level==level && z.end>now){
                if(now-z.created<WindPulseRules.COOLDOWN || ++count>=3 || (!z.field && z.contains(target)))return;
            }
            if(WindPulseRules.proc(p.getRandom().nextFloat()))zones.add(new WindPulse(p,target));
        }else if(!zones.isEmpty() && other(src)){
            boolean boosted=false;
            for(var z:zones){
                if(z.level!=level || z.end<=now || !z.contains(target) || !enemy(z.caster(),target))continue;
                if(!z.field)z.open();
                boosted=true;
            }
            if(boosted)e.setAmount(WindPulseRules.amplify(e.getAmount()));
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || zones.isEmpty())return;
        zones.removeIf(z->z.level.getGameTime()>=z.end || z.caster()==null || e.getServer().getLevel(z.level.dimension())!=z.level);
        if(zones.isEmpty())return;
        Set<LivingEntity> visited=null;
        for(var z:List.copyOf(zones)){
            long remaining=z.end-z.level.getGameTime();
            if(!z.field || remaining%4!=0)continue;
            if(visited==null)visited=new HashSet<>();
            var p=z.caster();
            for(var mob:z.level.getEntitiesOfClass(LivingEntity.class,new AABB(z.at,z.at).inflate(8,5,8),
                m->enemy(p,m)&&z.contains(m))){
                if(!visited.add(mob))continue;
                Vec3 delta=z.at.subtract(mob.position()).multiply(1,0,1);
                if(WindPulseRules.pull(delta.lengthSqr())){
                    var force=delta.normalize().scale(Math.min(.34,delta.length()*.15));
                    mob.push(force.x,0,force.z);
                }
                if(remaining%20==0){
                    int cooldown=mob.invulnerableTime;
                    try {mob.hurt(new com.tnc.tnc.equipment.ElementalAccessoryRules.Typed(z.level.damageSources().indirectMagic(p,p),Element.WIND),.25f);}
                    finally {mob.invulnerableTime=cooldown;}
                    StoneScene.follow(mob,"wind_exposed",1,22);
                }
            }
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){zones.clear();}
}
