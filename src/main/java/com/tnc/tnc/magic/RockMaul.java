package com.tnc.tnc.magic;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="tnc")
public final class RockMaul {
    public static final UUID MARK=UUID.fromString("a1aba201-104b-44ac-bf05-ddc38da6f025");
    private static final String NEXT="TncMaulNext", HIT="TncMaulHit", SLOT="TncMaulSlot", PASSIVE="TncMaulPassive", IMPACTS="TncMaulImpacts";
    public static boolean wand(ItemStack s) {
        return !s.isEmpty() && (s.getItem() instanceof com.tnc.tnc.adventure.ElementWands.Wand
            || com.tnc.tnc.magic.compat.SpellEngineBridge.WAND.equals(ForgeRegistries.ITEMS.getKey(s.getItem())));
    }
    public static boolean locked(Player p) {
        return p.isAlive() && !p.isSpectator() && p.hasEffect(TNEffects.ROCK_MAUL.get());
    }
    public static boolean visible(LivingEntity e) {
        if(e instanceof Player p && locked(p))return true;
        var a=e.getAttribute(Attributes.ATTACK_SPEED);
        return a!=null && a.getModifier(MARK)!=null;
    }
    private static final String RENEWED="TncRockRenewed";
    private static int mountain(ServerPlayer p){
        return p.getPersistentData().getBoolean("TncMountainPassive")?tier(p,TNEffects.MOUNTAIN_SOUL.get()):0;
    }
    static void begin(ServerPlayer p,int t,int duration) {
        if (!wand(p.getMainHandItem()) && !wand(p.getOffhandItem())) {
            p.displayClientMessage(Component.literal("§6岩铠已生效 · 主手持杖施放可重击"),true);
            return;
        }
        p.addEffect(new MobEffectInstance(TNEffects.ROCK_MAUL.get(),duration,t-1,false,false,true));
        p.getPersistentData().putInt(SLOT,p.getInventory().selected);
        p.getPersistentData().putBoolean(PASSIVE,ElementPassives.owns(p,Element.EARTH));
        p.getPersistentData().remove(HIT);
        p.getPersistentData().putInt(IMPACTS,0);
        p.getPersistentData().remove(RENEWED);
        p.displayClientMessage(Component.literal("§6岩铠 · 装备锁定 "+duration/20+" 秒  §f左键连击 · 横扫 → 反扫 → 撼地"),true);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !locked(p)) return;
        var data=p.getPersistentData();
        if(data.contains(SLOT) && p.getInventory().selected!=data.getInt(SLOT)){
            p.getInventory().selected=data.getInt(SLOT);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));
        }
        if (!data.contains(SLOT) || (!wand(p.getMainHandItem()) && !wand(p.getOffhandItem()))) {
            p.removeEffect(TNEffects.ROCK_MAUL.get());
            return;
        }
        if(!data.getBoolean(PASSIVE))return;
        int soul=mountain(p);
        if(soul==0)return;
        var shield=p.getEffect(MobEffects.ABSORPTION);
        int armor=tier(p,TNEffects.ROCK_MAUL.get());
        int amp=armor==5?7:armor-1;
        if(shield==null || shield.getAmplifier()!=amp || shield.isInfiniteDuration())return;
        if(!data.getBoolean(RENEWED)) {
            // Only extend the absorption timer. Never reset the maul lock or replace a stronger shield.
            float before=p.getAbsorptionAmount();
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,shield.getDuration()+40*soul,
                amp,shield.isAmbient(),shield.isVisible(),shield.showIcon()));
            p.setAbsorptionAmount(before);
            data.putBoolean(RENEWED,true);
            p.displayClientMessage(Component.literal("§6山魂续盾 · 护盾延长 "+(2*soul)+" 秒"),true);
        }
        if(p.tickCount%40==0) {
            float before=p.getAbsorptionAmount();
            float after=MountainRules.renew(before,armor,soul);
            if(after>before) {
                p.setAbsorptionAmount(after);
                p.serverLevel().sendParticles(ParticleTypes.WAX_ON,p.getX(),p.getY()+.65,p.getZ(),5,.32,.4,.32,.03);
            }
        }
    }
    private static int tier(Player p,MobEffect effect) {
        var m=p.getEffect(effect);
        return m==null?0:Math.min(5,m.getAmplifier()+1);
    }
    @SubscribeEvent public static void armor(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem e) {
        if (locked(e.getEntity()) && e.getItemStack().getItem() instanceof net.minecraft.world.item.Equipable)
            e.setCanceled(true);
    }
    @SubscribeEvent public static void replace(net.minecraftforge.event.entity.player.AttackEntityEvent e){
        if(locked(e.getEntity()))e.setCanceled(true);
    }
    static void attack(ServerPlayer p){
        if(!locked(p)||p.isUsingItem()||p.containerMenu!=p.inventoryMenu
                ||com.tnc.tnc.combat.DownedCombat.isDowned(p)||com.tnc.tnc.dungeon.DungeonService.recovering(p)
                ||com.tnc.tnc.boss.fire.TortoiseStun.isStunned(p)||com.tnc.tnc.dungeon.mirror.MirrorSilence.active(p))return;
        var data=p.getPersistentData();
        long now=p.level().getGameTime();
        if(now<data.getLong(NEXT)||!data.contains(SLOT)||p.getInventory().selected!=data.getInt(SLOT))return;
        boolean main=wand(p.getMainHandItem());
        if(!main&&!wand(p.getOffhandItem()))return;
        int step=MaulRules.step(data.getInt(HIT),now-data.getLong(NEXT));
        data.putInt(HIT,step);
        data.putLong(NEXT,now+MaulRules.delay(step));
        int t=tier(p,TNEffects.ROCK_MAUL.get());
        boolean passive=data.getBoolean(PASSIVE);
        int s=passive?mountain(p):0;
        var w=p.serverLevel();
        var dir=p.getLookAngle();
        var eye=p.getEyePosition();
        double reach=step==3?4.8:4;
        var centre=p.position().add(dir.multiply(1,0,1).normalize().scale(2.1));
        p.swing(main?net.minecraft.world.InteractionHand.MAIN_HAND:net.minecraft.world.InteractionHand.OFF_HAND,true);
        MaulChannel.show(p,step);
        w.playSound(null,p.blockPosition(),step==3?net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE:net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP,
            net.minecraft.sounds.SoundSource.PLAYERS,.55f,step==3?.78f:step==1?.9f:1.15f);
        // A third swing can strike bare ground too. Emit once per swing, not per victim.
        if(t>=3&&step==3){
            var floor=w.clip(new net.minecraft.world.level.ClipContext(centre.add(0,1,0),centre.add(0,-4,0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p));
            if(floor.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK && floor.getDirection()==net.minecraft.core.Direction.UP
                    && w.clip(new net.minecraft.world.level.ClipContext(eye,floor.getLocation().add(0,.08,0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p)).getType()==net.minecraft.world.phys.HitResult.Type.MISS){
                StoneScene.show(w,"maul_ridge",t,null,floor.getLocation(),32);
                w.playSound(null,BlockPos.containing(centre),net.minecraft.sounds.SoundEvents.STONE_BREAK,net.minecraft.sounds.SoundSource.PLAYERS,1f,.52f);
            }
        }
        boolean recovered=false;
        for(var v:w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(reach),
                m->com.tnc.tnc.magic.water.WaterSpellRules.enemy(p,m)&&p.hasLineOfSight(m))){
            var box=v.getBoundingBox();
            if(box.distanceToSqr(eye)>reach*reach)continue;
            if(step==3?box.distanceToSqr(centre)>8.41:
                !box.contains(eye)&&!box.inflate(.25).clip(eye,eye.add(dir.scale(reach))).isPresent()
                &&box.getCenter().subtract(eye).normalize().dot(dir)<.36)continue;
            float amount=MaulRules.damage(t,step)+(passive?MountainRules.bonus(t,s,v.getMaxHealth(),StoneRites.boss(v)):0);
            if(!v.hurt(new com.tnc.tnc.magic.wind.WindPulse.Hit(p.damageSources().playerAttack(p),false,false),amount))continue;
            if(!recovered){
                recovered=true;
                data.putInt(IMPACTS,data.getInt(IMPACTS)+1);
                impact(p,v,t,s,step);
            }
            if(step==3)v.push(0,t>=3?.47:.23,0);
        }
    }
    private static void impact(ServerPlayer p,LivingEntity v,int t,int s,int step){
        StoneScene.show(p.serverLevel(),"maul_hit",t,null,
            v.position().add(0,Math.min(1.25,v.getBbHeight()*.52),0),7);
        if (p.hasEffect(MobEffects.ABSORPTION)) {
            float cap=4*(t==5?8:t);
            if (p.getAbsorptionAmount()<cap)
                p.setAbsorptionAmount(Math.min(cap,p.getAbsorptionAmount()+MountainRules.recovery(t,s)));
        }
        var w=p.serverLevel();
        w.playSound(null,v.blockPosition(),net.minecraft.sounds.SoundEvents.ANVIL_LAND,
            net.minecraft.sounds.SoundSource.PLAYERS,.32f,.7f+.06f*t);
        w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.GILDED_BLACKSTONE.defaultBlockState()),
            v.getX(),v.getY()+.45,v.getZ(),10,.35,.3,.35,.12);
        Vec3 origin=v.position().add(0,.45,0);
        var floor=w.clip(new net.minecraft.world.level.ClipContext(origin,origin.add(0,-5,0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,p));
        if(floor.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK){
            Vec3 ground=floor.getLocation();
            if(step!=3||t<3)StoneScene.show(w,step==3?"maul_ridge":step==2?"maul_reverse":"maul_spire",t,null,ground,step==3?24:17);
            w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.COBBLED_DEEPSLATE.defaultBlockState()),
                    ground.x,ground.y+.16,ground.z,step==3?24:10,.38,.14,.38,.13);
            w.playSound(null,BlockPos.containing(ground),net.minecraft.sounds.SoundEvents.STONE_BREAK,
                    net.minecraft.sounds.SoundSource.PLAYERS,step==3?.95f:.56f,step==3?.56f:.82f);
        }
        if(t>=4) {
            double sink=1.7+.45*t;
            w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.DEEPSLATE.defaultBlockState()),
                v.getX(),v.getY()+.08,v.getZ(),28,sink*.55,.12,sink*.55,.11);
            for(var target:w.getEntitiesOfClass(LivingEntity.class,v.getBoundingBox().inflate(sink),
                a->a.isAlive() && a!=p && (a==v || a instanceof Enemy) && !p.isAlliedTo(a)))
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,35+8*t,t>=5?2:1));
        }
        if (s==0) return;
        double radius=1.5+.55*s;
        pulse(p,v.position(),radius);
        for (var target:w.getEntitiesOfClass(LivingEntity.class,v.getBoundingBox().inflate(radius),
            a->a.isAlive() && (a==v || a instanceof Enemy) && !p.isAlliedTo(a)
                && a!=p && a.distanceToSqr(v)<=radius*radius && p.hasLineOfSight(a))) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20+6*s,s>=4?1:0));
        }
    }
    static void pulse(ServerPlayer p,Vec3 at,double radius) {
        for(int i=0;i<24;i++) {
            double angle=i*Math.PI/12;
            p.serverLevel().sendParticles(ParticleTypes.WAX_ON,at.x+radius*Math.cos(angle),at.y+.12,
                at.z+radius*Math.sin(angle),1,.04,.07,.04,.02);
        }
    }
}
