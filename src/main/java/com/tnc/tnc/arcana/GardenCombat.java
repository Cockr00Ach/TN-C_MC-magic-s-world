package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.tnc.tnc.arcana.BloomTrial.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class GardenCombat {
    public static class Garment extends ArmorItem {
        final int index;
        Garment(int i){
            super(i<5?ArmorMaterials.IRON:ArmorMaterials.DIAMOND,i<5?Type.HELMET:Type.CHESTPLATE,new Properties());
            index=i;
        }
        @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer){
            consumer.accept(new com.tnc.tnc.arcana.client.GardenWardrobe());
        }
        @Override public String getArmorTexture(ItemStack s,Entity entity,EquipmentSlot slot,String type){
            int kind=BloomBreed.kind(s);if(kind>=20)return "tnc:textures/item/asc_"+kind+".png";
            return "tnc:textures/item/"+net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this).getPath()+".png";
        }
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag f){
            lines.add(Component.literal("§a"+GardenSeeds.ALL[index].detail()));
        }
    }
    static class Weapon extends Item {
        final int index;
        Weapon(int i){super(new Properties().stacksTo(1));index=i;}
        @Override public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState s,Level l,net.minecraft.core.BlockPos b,Player p){return index>=15;}
        @Override public boolean onLeftClickEntity(ItemStack s,Player p,Entity e){return index<15;}
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag f){
            lines.add(Component.literal(index<15?"§a主手左键":"§b副手右键 · 8 秒冷却"));
            lines.add(Component.literal(GardenSeeds.ALL[index].detail()));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
            var s=p.getItemInHand(hand);
            if(index<15||hand!=InteractionHand.OFF_HAND)return InteractionResultHolder.pass(s);
            return BloomPower.cast(p,s);
        }
    }
    static void message(Player p,String s){p.displayClientMessage(Component.literal(s),true);}
    static int slot(Player p,EquipmentSlot slot){
        var item=p.getItemBySlot(slot);if(BloomBreed.kind(item)>=20&&slot!=EquipmentSlot.MAINHAND)return -1;var i=item.getItem();
        if(i instanceof Garment g)return g.index;
        if(i instanceof Weapon w)return w.index;
        return -1;
    }
    static boolean boss(Monster m){return m instanceof net.minecraft.world.entity.boss.wither.WitherBoss||m.getMaxHealth()>=150;}
    static void slow(Monster m,int duration,int strength){
        boolean b=boss(m);
        m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,b?20:duration,b?0:strength));
    }
    static Vec3 end(ServerPlayer p,double range){
        var v=p.getEyePosition();
        return p.level().clip(new ClipContext(v,v.add(p.getLookAngle().scale(range)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation();
    }
    static Monster aim(ServerPlayer p,double range){
        var v=p.getEyePosition();var to=end(p,range);
        Monster best=null;double dist=v.distanceToSqr(to);
        for(var m:p.level().getEntitiesOfClass(Monster.class,new AABB(v,to).inflate(.35),m->enemy(p,m))){
            var box=m.getBoundingBox().inflate(.18);
            var at=box.contains(v)?v:box.clip(v,to).orElse(null);
            if(at!=null&&v.distanceToSqr(at)<dist){dist=v.distanceToSqr(at);best=m;}
        }
        return best;
    }
    static List<Monster> around(ServerPlayer p,Vec3 v,double r){
        return p.level().getEntitiesOfClass(Monster.class,new AABB(v,v).inflate(r),m->m.distanceToSqr(v)<=r*r&&enemy(p,m))
            .stream().sorted(Comparator.comparingDouble(m->m.distanceToSqr(v))).limit(3).toList();
    }
    static void strike(ServerPlayer p,Combat a,int i){
        p.getCooldowns().addCooldown(p.getMainHandItem().getItem(),BloomTraits.interval(p,i==11?30:i==12?40:20));
        p.swing(InteractionHand.MAIN_HAND,true);
        
        var m=aim(p,BloomTraits.has(p,"长须")?4:3);if(m==null)return;
        a.counted=false;
        boolean back=BloomPower.cycle(p).mirror>p.tickCount||m.getLookAngle().dot(p.position().subtract(m.position()).normalize())<-.5;
        if(hit(p,a,m,i==11?9:back?8:6,false)){
            if(i==11&&++a.bites==3){p.heal(2);a.bites=0;}
            p.serverLevel().sendParticles(i==11?ParticleTypes.CRIMSON_SPORE:ParticleTypes.CRIT,m.getX(),m.getY()+1,m.getZ(),12,.2,.3,.2,.06);
        }
    }
    static void landed(ServerPlayer p,Combat a,Monster m){
        if(p.tickCount>a.sequenceEnd){a.bind=0;a.bites=0;a.honey=0;}
        a.sequenceEnd=p.tickCount+120;a.rest=p.tickCount;a.peace=0;
        if(BloomBreed.kind(p.getMainHandItem())==10&&++a.bind==3){
            slow(m,20,6);a.bind=0;message(p,"§a缚足 · 1 秒");
        }
        int h=slot(p,EquipmentSlot.HEAD);
        if(h==1&&p.tickCount>=a.hatReady){
            m.addEffect(new MobEffectInstance(MobEffects.GLOWING,100));a.hatReady=p.tickCount+120;
        }
        if(h==0&&p.tickCount>=a.hatReady&&p.level().isDay()&&p.level().canSeeSky(p.blockPosition().above())){
            p.heal(2);a.hatReady=p.tickCount+240;
        }
        if(slot(p,EquipmentSlot.CHEST)==9&&++a.honey>=3&&p.tickCount>=a.bodyReady){
            a.honey=0;a.bodyReady=p.tickCount+200;
            if(a.shield<=0){a.shield=100;a.barrier=3;message(p,"§e蜜簇 · 3 点护盾");}
        }
    }
    static void update(ServerPlayer p,Combat a){
        int hand=slot(p,EquipmentSlot.MAINHAND);
        if(hand!=10)a.bind=0;
        if(hand!=11)a.bites=0;
        if(hand!=12)a.charge=0;
        if(slot(p,EquipmentSlot.OFFHAND)!=16)a.guard=0;
        if(a.guard>0)a.guard--;
        if(slot(p,EquipmentSlot.CHEST)!=9){a.honey=0;a.shield=0;}else if(a.shield>0)a.shield--;
        a.still=slot(p,EquipmentSlot.CHEST)==6&&p.onGround()&&p.getDeltaMovement().horizontalDistanceSqr()<.0004?Math.min(40,a.still+1):0;
        if(slot(p,EquipmentSlot.HEAD)==4){
            if(p.tickCount>a.rest&&++a.peace>=200){a.peace=0;a.spirits=Math.min(3,a.spirits+1);}
        }else{a.spirits=0;a.peace=0;}
    }
    @SubscribeEvent public static void damaged(LivingHurtEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!(e.getSource().getEntity() instanceof Monster m)||!enemy(p,m))return;
        var a=state(p);a.peace=0;a.rest=p.tickCount;
        boolean shot=e.getSource().is(DamageTypeTags.IS_PROJECTILE);
        if(a.guard>0&&slot(p,EquipmentSlot.OFFHAND)==16&&p.getLookAngle().dot(m.position().subtract(p.position()).normalize())>.25){
            a.guard=0;e.setAmount(Math.max(0,e.getAmount()-8));m.hurt(p.damageSources().playerAttack(p),4);message(p,"§b水镜反击");
        }
        if(p.tickCount>=a.hatReady){
            int head=slot(p,EquipmentSlot.HEAD);
            if(head==3&&!shot&&p.distanceTo(m)<=4){slow(m,40,1);a.hatReady=p.tickCount+160;}
            if(head==4&&a.spirits>0){a.spirits--;p.heal(1);a.hatReady=p.tickCount+60;}
        }
        if(a.shield>0&&a.barrier>0&&slot(p,EquipmentSlot.CHEST)==9){
            float used=Math.min(a.barrier,e.getAmount());a.barrier-=used;e.setAmount(e.getAmount()-used);
        }
        if(p.tickCount<a.bodyReady)return;
        switch(slot(p,EquipmentSlot.CHEST)){
            case 5 -> {if(!shot&&p.distanceTo(m)<=4){m.hurt(p.damageSources().playerAttack(p),4);a.bodyReady=p.tickCount+60;}}
            case 6 -> {if(a.still>=40){e.setAmount(Math.max(0,e.getAmount()-4));a.bodyReady=p.tickCount+160;}}
            case 7 -> {if(shot){e.setAmount(Math.max(0,e.getAmount()-(p.isInWaterOrRain()?5:3)));a.bodyReady=p.tickCount+100;}}
        }
    }
}