package com.tnc.tnc.warrior;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.*;
import net.minecraft.sounds.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import com.tnc.tnc.warrior.WarriorDomainLink;

/** Finite server-owned cast; never modifies the persistent invulnerable player flag. */
@Mod.EventBusSubscriber(modid="tnc")
public final class WarriorUltimateService {
    private record Cast(WarriorUltimates.Art art,long start,ItemStack weapon,int slot,float yaw,boolean elementalVolley,
                        int ultimateSlot,net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {}
    private static final Map<UUID,Cast> ACTIVE=new HashMap<>();
    private static final Map<UUID,WarriorUltimateInput> INPUT=new HashMap<>();
    private static final Set<UUID> SYNC_PENDING=new HashSet<>();
    public static final int ENERGY_REQUIRED=7;
    static final String ENERGY="tncUltimateEnergy";
    private static final String LEGACY_READY="tncUltimateReady";

    public static int energy(ServerPlayer player) {
        return player==null?0:energy(player.getPersistentData());
    }

    static int energy(net.minecraft.nbt.CompoundTag data) {
        return net.minecraft.util.Mth.clamp(data.getInt(ENERGY),0,ENERGY_REQUIRED);
    }

    /** Called once after a combo has passed all server-side casting checks. */
    public static void onComboCast(ServerPlayer player,WarriorSkill skill) {
        if(player==null||!player.isAlive()||player.isSpectator()||active(player))return;
        addEnergy(player.getPersistentData(),skill);
    }

    static boolean addEnergy(net.minecraft.nbt.CompoundTag data,WarriorSkill skill) {
        if(skill==null||skill.role()==WarriorComboRole.STANCE||WarriorCombos.indexOf(skill)<0)return false;
        int before=energy(data);
        data.putInt(ENERGY,Math.min(ENERGY_REQUIRED,before+1));
        return before<ENERGY_REQUIRED;
    }

    static boolean spendEnergy(net.minecraft.nbt.CompoundTag data) {
        if(energy(data)<ENERGY_REQUIRED)return false;
        data.putInt(ENERGY,0);
        data.remove(LEGACY_READY);
        return true;
    }
    public static boolean active(ServerPlayer p){
        if(p==null)return false;var c=ACTIVE.get(p.getUUID());
        return c!=null && valid(p,c) && p.serverLevel().getGameTime()-c.start()<WarriorUltimates.DURATION;
    }
    private static boolean valid(ServerPlayer p,Cast c){return p.isAlive()&&!p.isSpectator()
            &&!com.tnc.tnc.combat.DownedCombat.isDowned(p)&&p.level().dimension().equals(c.dimension())
            &&p.getInventory().selected==c.slot()&&p.getMainHandItem()==c.weapon();}
    public static boolean input(ServerPlayer p,WarriorMove move,long now){
        if(p==null||move==null||!p.isAlive()||p.isSpectator()||active(p)
                ||com.tnc.tnc.combat.DownedCombat.isDowned(p))return false;
        ItemStack weapon=p.getMainHandItem();
        if(WarriorWeapons.family(weapon)==null
                ||!WarriorWeaponRanks.allowsUltimate(WarriorWeaponRanks.rank(weapon),TemperingData.get(p.server).points(p.getUUID()))) {
            INPUT.remove(p.getUUID());
            return false;
        }
        var id=ForgeRegistries.ITEMS.getKey(weapon.getItem());if(id==null)return false;
        String itemId=id.toString();
        var primary=WarriorUltimates.forId(itemId);
        var alternate=WarriorUltimates.secondary(weapon);
        int matched=INPUT.computeIfAbsent(p.getUUID(),x->new WarriorUltimateInput())
                .pushSlots(itemId,primary.keys(),alternate==null?null:alternate.art(primary).keys(),move.key(),now);
        if(matched<0)return false;
        int ultimateSlot=matched==1?WarriorUltimates.ULTIMATE_SLOT_B:WarriorUltimates.ULTIMATE_SLOT_A;
        var art=matched==1?alternate.art(primary):primary;
        if(!spendEnergy(p.getPersistentData())) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("§e奥义能量 "+energy(p)+"/"+ENERGY_REQUIRED+" · 每放出一次连招积攒一格"),true);
            return false;
        }
        WarriorBowCharge.cancel(p);
        WarriorComboService.cancelParry(p);
        var state=WarriorComboService.state(p.getUUID());state.heldSkill=null;state.stanceUntil=0;
        state.finisherUntil=now+WarriorUltimates.DURATION;
        WarriorSwordUltimate.clear(p);WarriorPolearmUltimates.clear(p);
        var cast=new Cast(art,now,weapon,p.getInventory().selected,p.getYRot(),
                matched==0 && WarriorWeapons.family(weapon)==WarriorWeaponFamily.BOW && WarriorSpecialUltimates.elemental(p),
                ultimateSlot,p.level().dimension());
        ACTIVE.put(p.getUUID(),cast);
        int visualSlot=cast.elementalVolley()?WarriorAnimationPacket.ELEMENTAL_VOLLEY:
                alternate==null?-1:cast.ultimateSlot();
        WarriorAnimationPacket.broadcast(p,WarriorAnimation.ULTIMATE,WarriorUltimates.DURATION,
                WarriorAnimationPacket.START,visualSlot);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("✦ "+art.name()+" · "+art.description()),true);
        return true;
    }
    public static void cancel(ServerPlayer p){if(p!=null){INPUT.remove(p.getUUID());WarriorSwordUltimate.clear(p);WarriorPolearmUltimates.clear(p);if(ACTIVE.remove(p.getUUID())!=null){WarriorComboService.state(p.getUUID()).finisherUntil=0;WarriorAnimationPacket.cancel(p);}}}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void immune(LivingAttackEvent e){if(e.getEntity() instanceof ServerPlayer p&&active(p))e.setCanceled(true);}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void attack(net.minecraftforge.event.entity.player.AttackEntityEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&active(p))e.setCanceled(true);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        if(SYNC_PENDING.remove(p.getUUID()))WarriorComboService.sync(p,WarriorComboService.state(p.getUUID()),-1);
        var c=ACTIVE.get(p.getUUID());if(c==null)return;
        long age=p.serverLevel().getGameTime()-c.start();
        if(!valid(p,c)){cancel(p);return;}
        if(age>=WarriorUltimates.DURATION){
            cancel(p);
            var state=WarriorComboService.state(p.getUUID());
            state.dodge.reward(WarriorComboService.gameTime(p));
            WarriorComboService.sync(p,state,-1);
            return;
        }
        if(age==6||age==14||age==22)WarriorUltimateSound.anticipate(p,(float)age/22);
        // Grounded choreography: no teleporting through boss walls, keep gravity intact.
        p.setDeltaMovement(0,p.getDeltaMovement().y,0);
        p.setYRot(c.yaw());p.yBodyRot=c.yaw();
        // Slot A keeps the established family-specific choreography. Slot B uses the
        // authored dual-art strokes below so every T4/T5 weapon has an independent finisher.
        if(c.ultimateSlot()==WarriorUltimates.ULTIMATE_SLOT_A){
            if(WarriorPolearmUltimates.tick(p,(int)age))return;
            if(WarriorWeapons.family(p.getMainHandItem())==WarriorWeaponFamily.LONGSWORD){WarriorSwordUltimate.tick(p,(int)age);return;}
            if(WarriorWeapons.family(p.getMainHandItem())==WarriorWeaponFamily.GREATSWORD){p.setDeltaMovement(0,0,0);p.fallDistance=0;WarriorSpecialUltimates.heavy(p,(int)age);return;}
            if(c.elementalVolley()){WarriorSpecialUltimates.bow(p,(int)age);return;}
        }
        for(int i=0;i<c.art().strokes().size();i++){
            var s=c.art().strokes().get(i);if(age==s.tick())strike(p,c,s,i==c.art().strokes().size()-1);
        }
    }
    private static void strike(ServerPlayer p,Cast c,WarriorUltimates.Stroke s,boolean finale){
        var direction=WarriorUltimates.direction(c.yaw(),s);
        String element=WarriorDomainLink.activeElementId(p);
        for(var target:WarriorComboService.targets(p,s.radius())){
            if(!WarriorUltimates.contains(s,target.position().subtract(p.position()),direction))continue;
            if(!target.hurt(p.damageSources().playerAttack(p),(float)p.getAttributeValue(Attributes.ATTACK_DAMAGE)*s.multiplier()))continue;
            if(finale){
                target.knockback(.7,direction.x*-1,direction.z*-1);
                if(element!=null)switch(element){
                    case "fire" -> target.setSecondsOnFire(5);
                    case "water" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,1));
                    case "earth" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,40,3));
                    case "dark" -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,80,0));
                    case "wind" -> target.knockback(1.5,-direction.x,-direction.z);
                    case "lightning" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,16,4));
                    default -> {}
                }
            }
        }
        if(finale&&"light".equals(element))p.heal(4);
        WarriorSwordFx.send(p,p.position(),p.position(),finale?2:3);
        if(finale)WarriorUltimateSound.impact(p,p.position());else WarriorUltimateSound.heavySwing(p);

    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)SYNC_PENDING.add(p.getUUID());}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p){cancel(p);SYNC_PENDING.remove(p.getUUID());}}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p){cancel(p);SYNC_PENDING.add(p.getUUID());}}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){if(e.getEntity() instanceof ServerPlayer p)SYNC_PENDING.add(p.getUUID());}
    @SubscribeEvent public static void clone(PlayerEvent.Clone e){
        e.getEntity().getPersistentData().putInt(ENERGY,energy(e.getOriginal().getPersistentData()));
        e.getEntity().getPersistentData().remove(LEGACY_READY);
        SYNC_PENDING.add(e.getEntity().getUUID());
    }
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){ACTIVE.clear();INPUT.clear();SYNC_PENDING.clear();}
}
