package com.tnc.tnc.magic;

import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.phys.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.tnc.tnc.magic.water.*;
import static com.tnc.tnc.magic.StoneScene.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class StoneRites {
    @SubscribeEvent public static void dazed(LivingAttackEvent event){
        var e=event.getSource().getEntity();
        if(e instanceof net.minecraft.world.entity.monster.Monster && (nights.containsKey(e.level())||e.getPersistentData().getLong("tncStoneDaze")>e.level().getGameTime()))event.setCanceled(true);
    }
    private record Rite(ServerLevel world,UUID owner,String key,Vec3 at,int tier,long start,int length,UUID target,Map<UUID,Vec3> anchors,boolean passive){}
    private static final Map<ServerLevel,Long> nights=new HashMap<>();
    public static void eclipse(ServerLevel level){nights.put(level,level.getGameTime()+16);}
    private static final List<Rite> pending=new ArrayList<>();
    private record Borrow(long end,ServerLevel world){}
    private static final Map<UUID,Borrow> borrowed=new HashMap<>();
    private static final UUID SOUL=UUID.fromString("1a3cb28c-00cd-4036-8aac-94c51554830e");
    private static final List<Attribute> traits=List.of(Attributes.ATTACK_DAMAGE,Attributes.ARMOR,Attributes.MAX_HEALTH,
        Attributes.MOVEMENT_SPEED,Attributes.KNOCKBACK_RESISTANCE,Attributes.ATTACK_SPEED);
    private static void buff(LivingEntity e,MobEffect effect,int length,int amplifier){
        e.addEffect(new MobEffectInstance(effect,length,amplifier,false,false,true));
    }
    public static boolean boss(LivingEntity e){
        return e.getType().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("forge","bosses")))
            ||e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
            ||e instanceof net.minecraft.world.entity.boss.wither.WitherBoss||e.getMaxHealth()>=100||e.getClass().getName().contains(".boss.");
    }
    private static void reset(ServerPlayer p){
        for(var trait:traits){var stat=p.getAttribute(trait);if(stat!=null)stat.removeModifier(SOUL);}
        if(p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());
    }
    public static void start(ServerPlayer p,SpellCatalog.Entry spell){
        if(spell==null||p instanceof com.tnc.tnc.dungeon.mirror.MirrorSpellHand)return;
        var w=p.serverLevel();int t=spell.tier();String key=spell.id().getPath();
        switch(spell.chain()){
            case CORE -> {if(t==4)show(w,"cloud",t,p,p.position(),200);}
            case SPEED -> {if(t>=3)follow(p,t==5?"thunder":"mantle",t,t==3?300:240);}
            case LIGHT_GRACE -> {
                for(var mirror:w.getEntitiesOfClass(com.tnc.tnc.light.TNLightMirrorEntity.class,p.getBoundingBox().inflate(32),m->m.belongsTo(p))){
                    show(w,"grace",t,null,mirror.position(),46);
                    for(var ally:w.players())if((ally==p||p.isAlliedTo(ally))&&ally.distanceToSqr(mirror)<36)
                        buff(ally,MobEffects.REGENERATION,60+20*t,0);
                }
            }
            case FLIGHT -> {follow(p,"breeze",t,200);if(t==5)follow(p,"tempest",t,200);}
            case BURN -> {if(t==5)follow(p,"sun",t,200);}
            // Fire detonation owns its terrain seal, including casts outside StoneRites.
            case EARTH_SOUL -> {
                var soul=WindEarthVisualRules.find(key);
                buff(p,TNEffects.MOUNTAIN_SOUL.get(),soul.life(),t-1);
                p.getPersistentData().putBoolean("TncMountainPassive",ElementPassives.owns(p,Element.EARTH));
                RockMaul.pulse(p,p.position(),soul.radius());
                String resonance=ElementPassives.owns(p,Element.EARTH)?"  §e岩铠共鸣已就绪":"  §7学习土系 T3 并用土杖施放可共鸣";
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("§6山魂 · 护甲 +"+t+"  抗击退 +"+(12*t)+"%"+resonance),true);
            }
            case EARTH_RING -> {
                int duration=100+80*t;
                RockMaul.begin(p,t,duration);
                for(var ally:w.players()){
                    if(ally!=p&&(t<4||!p.isAlliedTo(ally)||p.distanceToSqr(ally)>32*32))continue;
                    buff(ally,MobEffects.ABSORPTION,duration,t==5?7:t-1);
                    com.tnc.tnc.titles.TitleCombat.shield(p,ally,t==5?7:t-1);
                    buff(ally,MobEffects.DAMAGE_RESISTANCE,duration,t==5?2:t>=3?1:0);
                    if(t==5)buff(ally,TNEffects.EARTH_AEGIS.get(),duration,0);
                    follow(ally,"shield",t,duration);
                }
                if(t==5)follow(p,"mountain",t,duration);
            }
            case DARK_SACRIFICE -> {
                if(t==5){follow(p,"phantom",5,300);return;}
                if(t<3)return;
                p.removeEffect(t==3?TNEffects.BLOOD_SACRIFICE.get():TNEffects.BLOOD_POSSESS.get());
                LivingEntity target=TNWaterFieldEntity.aimEnemy(p,24);
                if(t==4&&(target==null||boss(target)))return;
                Vec3 at=target==null?p.pick(15,1,false).getLocation():target.position();
                if(t==3)show(w,"sentence",3,null,at,106);else show(w,"mouth",target.getId(),p,at,84);
                schedule(p,key,at,t,t==3?90:58,target);
            }
            case GALE -> {
                if(t>2)return;
                var target=TNWaterFieldEntity.aimEnemy(p,28);
                Vec3 at=target==null?p.position().add(p.getLookAngle().multiply(1,0,1).scale(4)):target.position();
                show(w,"gale",t,null,at,24*t);schedule(p,key,at,t,24*t,null);
            }
            default -> {}
        }
    }
    private static void schedule(ServerPlayer p,String key,Vec3 at,int t,int length,LivingEntity target){
        pending.removeIf(r->p.getUUID().equals(r.owner)&&r.key.equals(key));
        pending.add(new Rite(p.serverLevel(),p.getUUID(),key,at,t,p.level().getGameTime(),length,target==null?null:target.getUUID(),new HashMap<>(),ElementPassives.owns(p,key.equals("gale")||key.equals("great_gale")?Element.WIND:Element.DARK)));
    }
    private static boolean advance(Rite r){
        ServerLevel w=r.world;ServerPlayer p=w.getServer().getPlayerList().getPlayer(r.owner);
        if(p==null||p.serverLevel()!=w||!p.isAlive())return true;
        int age=(int)(w.getGameTime()-r.start);
        if(age<0||age>r.length)return true;
        if(r.key.equals("possess")){
            if(age<r.length)return false;
            if(!(w.getEntity(r.target) instanceof LivingEntity v)||!WaterSpellRules.enemy(p,v)||boss(v)||p.distanceToSqr(v)>625||!p.hasLineOfSight(v))return true;
            double[] values=traits.stream().mapToDouble(a->v.getAttribute(a)==null?0:v.getAttributeValue(a)).toArray();
            v.hurt(new ElementPassives.CastDamage(com.tnc.tnc.dark.SoulPact.dark(p),r.passive),v.getMaxHealth()*4);
            if(v.isAlive())return true;
            reset(p);
            for(int i=0;i<traits.size();i++){
                var stat=p.getAttribute(traits.get(i));if(stat==null||values[i]<=0)continue;
                double cap=traits.get(i)==Attributes.MOVEMENT_SPEED?.12:traits.get(i)==Attributes.KNOCKBACK_RESISTANCE?.75:40;
                stat.addTransientModifier(new AttributeModifier(SOUL,"Borrowed soul",Math.min(cap,values[i]*.6),AttributeModifier.Operation.ADDITION));
            }
            borrowed.put(p.getUUID(),new Borrow(w.getGameTime()+400,w));return true;
        }
        if(r.key.equals("sacrifice")){
            if(age<=15 && age%3==0){
                for(var mob:w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new AABB(r.at,r.at).inflate(7,4,7),
                        v->WaterSpellRules.enemy(p,v)&&v.position().subtract(r.at).horizontalDistance()<=7))
                    r.anchors.putIfAbsent(mob.getUUID(),mob.position());
            }
            if(age==16||age==78||age==90)w.playSound(null,r.at.x,r.at.y,r.at.z,
                age==90?net.minecraft.sounds.SoundEvents.WARDEN_SONIC_BOOM:net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_CHARGE,
                net.minecraft.sounds.SoundSource.PLAYERS,1.17f,age==16?.58f:.87f);
            for(var pair:r.anchors.entrySet()){
                if(!(w.getEntity(pair.getKey()) instanceof net.minecraft.world.entity.Mob v)||!v.isAlive()||v.isAlliedTo(p)||p.isAlliedTo(v))continue;
                Vec3 pin=pair.getValue();
                if(v.distanceToSqr(pin)>16)continue;
                v.getNavigation().stop();v.setDeltaMovement(Vec3.ZERO);
                if(v.distanceToSqr(pin)>.0004)v.teleportTo(pin.x,pin.y,pin.z);
                if(age%5==0)buff(v,MobEffects.MOVEMENT_SLOWDOWN,8,9);
                if(age>0&&age%18==0&&boss(v))v.hurt(new ElementPassives.CastDamage(com.tnc.tnc.dark.SoulPact.dark(p),r.passive),8);
                if(age==90&&!boss(v)){
                    w.sendParticles(ParticleTypes.SQUID_INK,v.getX(),v.getY(.6),v.getZ(),34,.34,.62,.34,.04);
                    v.invulnerableTime=0;
                    v.hurt(new ElementPassives.CastDamage(com.tnc.tnc.dark.SoulPact.dark(p),r.passive),v.getMaxHealth()*8);
                    if(!v.isAlive())v.discard();
                }
            }
            return age>=r.length;
        }
        if(age%4!=0)return false;
        double radius=1.9*r.tier;
        for(var v:w.getEntitiesOfClass(LivingEntity.class,new AABB(r.at,r.at).inflate(radius,4,radius),e->WaterSpellRules.enemy(p,e))){
            var delta=v.position().subtract(r.at);if(delta.horizontalDistance()>radius)continue;
            Vec3 dir=delta.normalize();v.push(-dir.z*.32,.05,dir.x*.32);
            if(age%12==0)v.hurt(new com.tnc.tnc.magic.wind.WindPulse.Hit(w.damageSources().indirectMagic(p,p),true,r.passive),4+2*r.tier);
        }
        return age>=r.length;
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        pending.removeIf(StoneRites::advance);
        nights.entrySet().removeIf(entry->{
            var level=entry.getKey();long now=level.getGameTime();boolean end=now>=entry.getValue();
            if(end||now%10==0){
                var time=new net.minecraft.network.protocol.game.ClientboundSetTimePacket(now,end?level.getDayTime():18000,end&&level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT));
                for(var player:level.players())player.connection.send(time);
            }
            return end;
        });
        borrowed.entrySet().removeIf(entry->{
            var p=e.getServer().getPlayerList().getPlayer(entry.getKey());var value=entry.getValue();
            if(p==null)return true;
            if(p.serverLevel()==value.world&&value.world.getGameTime()<value.end&&p.isAlive())return false;
            reset(p);return true;
        });
    }
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){borrowed.clear();pending.clear();nights.clear();}
    @SubscribeEvent public static void player(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.tickCount%10!=0)return;
        int stacks=ManaShield.stacks(p);if(stacks>0)follow(p,"mana",stacks,22);
        if(p.hasEffect(TNEffects.CONCEALMENT.get()))p.displayClientMessage(net.minecraft.network.chat.Component.literal("§7◈ 隐匿中"),true);
        if(p.hasEffect(TNEffects.BLOOD_BURN.get()))follow(p,"bloodfire",2,16);
        if(p.hasEffect(TNEffects.BLOOD_GOD.get())){
            buff(p,MobEffects.DAMAGE_BOOST,14,5);buff(p,MobEffects.MOVEMENT_SPEED,14,2);buff(p,MobEffects.DIG_SPEED,14,3);
        }
    }
}
