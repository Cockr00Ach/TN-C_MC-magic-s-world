package com.tnc.tnc.tribe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.tribe.TribeRules.*;
import static com.tnc.tnc.tribe.TribeRules.Gift.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class TribeGifts {
    private static final String KEY="tnc.tribal_blessings";
    private static final UUID SPEED=UUID.fromString("b2bd3cf2-39ee-4d86-9126-678bd39edfb0");
    private static final UUID HEALTH=UUID.fromString("eca95863-d1a5-43ca-9cd0-ccb20293321b");
    private static final Map<ServerPlayer,MobEffectInstance> vision=new WeakHashMap<>();

    private static CompoundTag saved(Player p){
        var n=p.getPersistentData();
        if(!n.contains(Player.PERSISTED_NBT_TAG))n.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return n.getCompound(Player.PERSISTED_NBT_TAG);
    }
    static int flags(ServerPlayer p){return saved(p).getInt(KEY);}
    public static boolean forest(Player p){return p instanceof ServerPlayer sp&&FOREST.earned(flags(sp));}
    static boolean hardWin(ServerPlayer p){
        int f=flags(p)|HARD_VICTORY;
        saved(p).putInt(KEY,f);
        return claimable(f);
    }
    static boolean claim(ServerPlayer p,Resident khan){
        int f=flags(p);
        if(RIDERS.earned(f)){
            khan.say(p,"逐风部落永远记得你。"+RIDERS.description);return true;
        }
        if(!claimable(f))return false;
        award(p,RIDERS);
        khan.say(p,"人马的崇敬。"+RIDERS.description);
        return true;
    }
    static void award(ServerPlayer p,Gift gift){
        int f=flags(p);
        if(gift.earned(f)||gift==RIDERS&&!claimable(f))return;
        saved(p).putInt(KEY,f|gift.bit);
        refresh(p);
        p.sendSystemMessage(Component.literal("§6永久增益 · "+gift.name+"\n§f"+gift.description+"\n§7/tnc_tribe rewards  查看三族奖励"));
        p.displayClientMessage(Component.literal("§6已获得永久增益 · "+gift.name),true);
        p.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,net.minecraft.sounds.SoundSource.PLAYERS,.8f,1.2f);
    }
    private static void apply(ServerPlayer p,Attribute attribute,UUID id){
        var a=p.getAttribute(attribute);
        if(a!=null&&a.getModifier(id)==null)
            a.addPermanentModifier(new AttributeModifier(id,"tnc.tribal_gift",.20,AttributeModifier.Operation.MULTIPLY_TOTAL));
    }
    private static void refresh(ServerPlayer p){
        int f=flags(p);
        if(FOREST.earned(f))apply(p,Attributes.MAX_HEALTH,HEALTH);
        if(RIDERS.earned(f))apply(p,Attributes.MOVEMENT_SPEED,SPEED);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        // Existing per-village completion records are authoritative. Old riding
        // titles have no difficulty information and do not imply a hard victory.
        var n=saved(p);
        for(String k:new ArrayList<>(n.getAllKeys())){
            if(!k.startsWith("tnc.tribe."))continue;
            var old=n.getCompound(k);
            if(complete(old.getInt("rescued")))award(p,SEA);
            if(complete(old.getInt("tended")))award(p,FOREST);
        }
        refresh(p);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(e.getEntity() instanceof ServerPlayer p)refresh(p);
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent e){
        var s=e.getSource();
        if(s.getEntity() instanceof ServerPlayer p&&p!=e.getEntity()&&RIDERS.earned(flags(p))
                &&(s.is(DamageTypeTags.IS_PROJECTILE)||s.getDirectEntity() instanceof Projectile))
            e.setAmount(e.getAmount()*1.10f);
    }
    private static void stopVision(ServerPlayer p){
        var own=vision.remove(p);
        if(own!=null&&p.getEffect(MobEffects.NIGHT_VISION)==own&&own.getDuration()<=260&&own.getAmplifier()==0
                &&!own.isVisible()&&!own.showIcon())p.removeEffect(MobEffects.NIGHT_VISION);
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)stopVision(p);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||!p.isAlive())return;
        int f=flags(p);
        if(f==0)return;
        if(p.tickCount%100==0)refresh(p);
        if(!SEA.earned(f))return;
        if(!p.isEyeInFluid(FluidTags.WATER)){stopVision(p);return;}
        p.setAirSupply(p.getMaxAirSupply());
        var nv=p.getEffect(MobEffects.NIGHT_VISION);
        if(nv!=null&&(nv!=vision.get(p)||nv.getDuration()>220))return;
        if(p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,260,0,false,false,false)))
            vision.put(p,p.getEffect(MobEffects.NIGHT_VISION));
    }
}
