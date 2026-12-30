package com.tnc.tnc.story;

import com.tnc.tnc.boss.YanDarkBossEntity;
import com.tnc.tnc.boss.YanExecutionRules;
import com.tnc.tnc.dialogue.DialogueLoader;
import com.tnc.tnc.dialogue.DialogueNetwork;
import com.tnc.tnc.npc.TNNpcs;
import com.tnc.tnc.npc.TnDialogueNpc;
import com.tnc.tnc.npc.compat.NpcAnimationTrigger;
import com.tnc.tnc.world.yan.YanSanctuary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One personal, recoverable encounter in the existing sanctuary. KubeJS owns quest hand-offs. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class SecondCycleEncounter {
    private static final String OWNER = "TncS2Owner", YAN = "TncS2Yan", HUAI = "TncS2Huai", RANG = "TncS2Rang";
    private static final String FIRST = "TncS2HuaiSacrifice", SECOND = "TncS2LetSacrifice", WON = "TncS2Victory";
    private static final BlockPos ALTAR = new BlockPos(0,68,-9);
    private static final BlockPos[] TORCHES = {
            new BlockPos(8,65,54), new BlockPos(-10,65,39), new BlockPos(24,65,19)};
    private SecondCycleEncounter() {}

    private static CompoundTag data(ServerPlayer p) { return p.getPersistentData(); }
    public static boolean isStoryYan(YanDarkBossEntity yan) { return yan.getPersistentData().hasUUID(OWNER); }
    private static boolean owns(ServerPlayer p, Entity actor) {
        var tag = actor.getPersistentData();
        return tag.hasUUID(OWNER) && p.getUUID().equals(tag.getUUID(OWNER));
    }

    private static <T extends Mob> T actor(ServerPlayer p, String key, EntityType<T> type,
                                           Vec3 at, boolean spawn) {
        var level = p.serverLevel();
        if (data(p).hasUUID(key)) {
            var existing = level.getEntity(data(p).getUUID(key));
            if (existing != null && existing.getType() == type && existing.isAlive() && owns(p,existing))
                return type.tryCast(existing);
            // A dimension handoff can briefly rebuild the entity lookup table
            // while the actor is still present in the loaded chunk. Recover by
            // owner and role before creating a duplicate boss.
            var nearby = level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(at, at).inflate(64),
                    e -> e.getType() == type && owns(p,e) && key.equals(e.getPersistentData().getString("TncS2Role")) && e.isAlive());
            if (!nearby.isEmpty()) {
                var recovered = type.tryCast(nearby.get(0));
                if (recovered == null) return null;
                data(p).putUUID(key,recovered.getUUID());
                return recovered;
            }
        }
        if (!spawn) return null;
        T mob = type.create(level);
        if (mob == null) return null;
        mob.setPersistenceRequired();
        mob.getPersistentData().putUUID(OWNER,p.getUUID());
        mob.getPersistentData().putString("TncS2Role",key);
        mob.moveTo(at.x,at.y,at.z,0,0);
        if (mob instanceof YanDarkBossEntity yan) yan.setStoryForm(true,false);
        if (!level.addFreshEntity(mob)) return null;
        data(p).putUUID(key,mob.getUUID());
        return mob;
    }

    private static void title(ServerPlayer p, String text, String sub) {
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(text)));
    }

    // Called once per second only while a corresponding personal quest is active.
    public static void advance(ServerPlayer p, int step) {
        if (!YanSanctuary.KEY.equals(p.level().dimension()) || p.isSpectator() || !p.isAlive()
                || step < 9 || step > 14 || data(p).getBoolean(WON)) return;
        var level = p.serverLevel();
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            p.displayClientMessage(Component.literal("请调至简单或更高难度，再进行晦雷界终战。"),true);
            return;
        }
        if (p.distanceToSqr(Vec3.atCenterOf(ALTAR)) > 96*96) return;
        if (step >= 13) data(p).putBoolean(FIRST,true);
        if (step >= 14) data(p).putBoolean(SECOND,true);
        var yan = actor(p,YAN,TNNpcs.YAN_DARK.get(),p.position().add(0,0,-2),true);
        if (yan == null) return;
        if (!data(p).getBoolean(FIRST) && guard(p,true,true)==null) return;
        if (!data(p).getBoolean(SECOND) && guard(p,false,true)==null) return;
        if (step == 9) {
            int count = data(p).getInt("TncS2Torches");
            if (count < TORCHES.length) {
                var next = TORCHES[count];
                level.sendParticles(ParticleTypes.END_ROD,next.getX()+.5, next.getY()+5,next.getZ()+.5,24,.3,1,.3,.05);
                if (next.closerToCenterThan(p.position(),6)) {
                    data(p).putInt("TncS2Torches",++count);
                    level.playSound(null,next,SoundEvents.BEACON_ACTIVATE,SoundSource.BLOCKS,1,1);
                    p.sendSystemMessage(Component.literal("§b稳定塔 "+count+" / 3 §f· 衍把下一道雷纹描在地图上。"));
                } else p.displayClientMessage(Component.literal("前往第 "+(count+1)+" 座稳定塔  X "+next.getX()+"  Z "+next.getZ()),true);
            }
            if (count == 3) p.displayClientMessage(Component.literal("到核心祭坛右键调查  X 0  Y 68  Z -9"),true);
            return;
        }
        if (!yan.isCompanion()) {
            data(p).putBoolean("TncS2YanCalled",true);
            return;
        }
        if (data(p).getBoolean("TncS2YanCalled")) {
            completeSummon(p,yan,level);
            return;
        }
        // Once the charge has started, the same actor owns the cinematic. Do
        // not let unrelated sanctuary boss checks or chunk tracking delay the
        // lightning transition on the next story heartbeat.
        int charge=yan.getPersistentData().getInt("S2Charge");
        if (charge >= 2) {
            yan.teleportTo(.5,68,-16.5);
            completeSummon(p,yan,level);
            return;
        }
        if (charge==1) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,yan.getX(),yan.getY()+1,yan.getZ(),56,.8,1.6,.8,.18);
            yan.getPersistentData().putInt("S2Charge",2);
            return;
        }
        if (!ALTAR.closerToCenterThan(p.position(),16)) {
            p.displayClientMessage(Component.literal("回到核心祭坛继续战斗  X 0  Y 68  Z -9"),true);
            return;
        }
        if (level.getEntitiesOfClass(YanDarkBossEntity.class,yan.getBoundingBox().inflate(48),
                other -> other!=yan && other.isAlive() && !other.isCompanion() && !isStoryYan(other)).size()>0) {
            p.displayClientMessage(Component.literal("祭坛已有战斗，待雷云散去后再试。"),true);
            return;
        }
        if (charge==0) {
            title(p,"§5雷声中的名字","衍：它在借我的声音下令……快打断它！");
            yan.triggerAnim("action","summoned");
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,yan.getX(),70,yan.getZ(),48,.8,1.6,.8,.18);
        yan.getPersistentData().putInt("S2Charge",charge+1);
    }

    private static void completeSummon(ServerPlayer p, YanDarkBossEntity yan, ServerLevel level) {
        var bolt=EntityType.LIGHTNING_BOLT.create(level);
        if (bolt!=null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(yan.position());
            level.addFreshEntity(bolt);
        }
        yan.setStoryForm(false,true);
        yan.setTarget(p);
        title(p,"§5完全体黑暗公孙衍","打断雷界的召唤，把衍带回来");
        data(p).putBoolean("TncS2YanCalled",true);
    }

    public static void waypoints(ServerPlayer player, CompoundTag points) {
        if (!YanSanctuary.KEY.equals(player.level().dimension())) return;
        int n = Math.max(0,Math.min(3,data(player).getInt("TncS2Torches")));
        points.putLong("tower"+(n+1), (n<3?TORCHES[n]:ALTAR).asLong());
    }

    public static boolean atAltar(ServerPlayer p) {
        return YanSanctuary.KEY.equals(p.level().dimension()) && data(p).getInt("TncS2Torches")==3
                && ALTAR.closerToCenterThan(p.position(),10);
    }

    @SubscribeEvent
    public static void altar(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !ALTAR.equals(event.getPos())
                || !YanSanctuary.KEY.equals(p.level().dimension())) return;
        var yan=actor(p,YAN,TNNpcs.YAN_DARK.get(),Vec3.ZERO,false);
        if (yan==null) return;
        event.setCanceled(true); // The normal repeatable challenge must not spawn another Yan.
        if (event.getHand()!=InteractionHand.MAIN_HAND || !yan.isCompanion() || !atAltar(p)) return;
        DialogueLoader.get(p.server.getResourceManager(),ResourceLocation.parse("tnc:self_19"))
                .filter(s -> s.gatesAllow(p)).ifPresent(s -> DialogueNetwork.openFor(p,s,yan.getUUID()));
    }

    private static TnDialogueNpc guard(ServerPlayer p, boolean first, boolean spawn) {
        return first ? actor(p,HUAI,TNNpcs.HUAI.get(),p.position().add(-2,0,1),spawn)
                     : actor(p,RANG,TNNpcs.ZHUANGQUERANG.get(),p.position().add(2,0,1),spawn);
    }

    @SubscribeEvent
    public static void follow(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
                || !(mob instanceof TnDialogueNpc || mob instanceof YanDarkBossEntity)
                || mob.tickCount%5!=0 || !mob.isAlive()) return;
        var tag=mob.getPersistentData();
        if (!tag.hasUUID(OWNER)) return;
        String role=tag.getString("TncS2Role");
        if (!(level.getEntity(tag.getUUID(OWNER)) instanceof ServerPlayer p)
                || !data(p).hasUUID(role) || !data(p).getUUID(role).equals(mob.getUUID())
                || data(p).getBoolean(WON)) {
            mob.discard();
            return;
        }
        if (mob instanceof YanDarkBossEntity yan && (!yan.isCompanion() || tag.contains("S2Charge"))) return;
        if (tag.getBoolean("S2Blocking")) return;
        if (mob.distanceToSqr(p)>25) {
            Vec3 at=p.position().add(role.equals(HUAI)?-2:role.equals(RANG)?2:0,0,role.equals(YAN)?-2:1);
            if (mob.distanceToSqr(p)>144 || role.equals(YAN)) mob.teleportTo(at.x,at.y,at.z);
            else mob.getNavigation().moveTo(at.x,at.y,at.z,1.3);
        }
    }

    public static boolean updateTarget(YanDarkBossEntity yan) {
        if (!(yan.level() instanceof ServerLevel l) ||
                !(l.getEntity(yan.getPersistentData().getUUID(OWNER)) instanceof ServerPlayer p)
                || !p.isAlive() || p.isSpectator()) {
            yan.setTarget(null);
            return false;
        }
        if (yan.getTarget()!=p) yan.setTarget(p);
        return true;
    }

    private static float threshold(ServerPlayer p) {
        return !data(p).getBoolean(FIRST) ? .75F : !data(p).getBoolean(SECOND) ? .35F : 0;
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void cap(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof YanDarkBossEntity yan) || !isStoryYan(yan)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || !owns(p,yan)) {
            event.setCanceled(true);
            return;
        }
        float floor=threshold(p)*yan.getMaxHealth();
        if (floor>0) event.setAmount(Math.min(event.getAmount(),Math.max(0,yan.getHealth()-floor)));
    }

    public static boolean readyToStrike(YanDarkBossEntity yan, ServerPlayer p) {
        return owns(p,yan) && threshold(p)>0 && yan.getHealth()<=yan.getMaxHealth()*threshold(p)+.01F;
    }

    public static void intercept(YanDarkBossEntity yan, ServerPlayer p, int tick) {
        int left=YanExecutionRules.AT_IMPACT-tick;
        if (left<0 || left>16 || !owns(p,yan)) return;
        boolean first=!data(p).getBoolean(FIRST);
        var guard=guard(p,first,true);
        if (guard==null) return;
        Vec3 front=yan.position().subtract(p.position()).multiply(1,0,1).normalize();
        Vec3 side=new Vec3(-front.z,0,front.x).scale(first?-1:1);
        if (left<=16 && !guard.getPersistentData().getBoolean("S2Blocking")) {
            guard.getNavigation().stop();
            guard.getPersistentData().putBoolean("S2Blocking",true);
            if (first) {
                guard.setItemInHand(InteractionHand.OFF_HAND,Items.SHIELD.getDefaultInstance());
                guard.startUsingItem(InteractionHand.OFF_HAND);
            } else NpcAnimationTrigger.trigger(p,guard,"intercept");
        }
        double t=left/16.0;
        Vec3 at=p.position().add(front.scale(.65-t)).add(side.scale(3.5*t*t)).add(0,.45*Math.sin(Math.PI*t),0);
        guard.moveTo(at.x,at.y,at.z,(float)Math.toDegrees(Math.atan2(-front.x,front.z)),0);
        guard.setYBodyRot(guard.getYRot());
        guard.setYHeadRot(guard.getYRot());
        p.serverLevel().sendParticles(ParticleTypes.END_ROD,at.x,at.y+1,at.z,3,.16,.2,.16,.03);
    }

    /** Redirect the execution itself. No ordinary lightning hit can consume a sacrifice. */
    public static boolean redirect(YanDarkBossEntity yan, ServerPlayer p, DamageSource strike) {
        if (!isStoryYan(yan) || !owns(p,yan)) return false;
        boolean first=!data(p).getBoolean(FIRST);
        var guard=guard(p,first,false);
        if (guard==null || !guard.getPersistentData().getBoolean("S2Blocking")) return true;
        guard.stopUsingItem();
        guard.setHealth(0);
        guard.die(strike);
        if (guard.deathTime>0 || guard.isDeadOrDying()) {
            data(p).putBoolean(first?FIRST:SECOND,true);
            title(p,first?"§6槐":"§b庄鹊让",first?"盾还在我手上。你往前走。":"我把雷纹翻过来了……现在，叫他的名字。");
            p.serverLevel().playSound(null,guard.blockPosition(),first?SoundEvents.SHIELD_BREAK:SoundEvents.GLASS_BREAK,
                    SoundSource.PLAYERS,1,.7F);
            p.serverLevel().sendParticles(first?ParticleTypes.CRIT:ParticleTypes.ENCHANT,guard.getX(),guard.getY()+1,
                    guard.getZ(),54,.55,.7,.55,.16);
        }
        return true;
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void won(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof YanDarkBossEntity yan) || !isStoryYan(yan)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || !owns(p,yan) || threshold(p)>0) {
            event.setCanceled(true);
            yan.setHealth(Math.max(1,yan.getMaxHealth()*.01F));
            return;
        }
        if (data(p).getBoolean(WON)) return;
        data(p).putBoolean(WON,true);
        title(p,"§f雷声停了","衍：我听见了。这一次，是你在叫我。");
        var level=p.serverLevel();
        level.sendParticles(ParticleTypes.END_ROD,yan.getX(),yan.getY()+1,yan.getZ(),100,.8,1,.8,.1);
        level.playSound(null,yan.blockPosition(),SoundEvents.BEACON_DEACTIVATE,SoundSource.PLAYERS,1,.65F);
        for (var item : new net.minecraft.world.item.ItemStack[]{Items.IRON_NUGGET.getDefaultInstance(),Items.PAPER.getDefaultInstance()}) {
            item.setHoverName(Component.literal(item.is(Items.PAPER)?"让的封印笔记":"槐的盾片"));
            net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p,item);
        }
        p.sendSystemMessage(Component.literal("§b衍§f：原来魔法石把上一次毁灭前的世界刻了下来。每次有人靠近真相，雷界就借我之手让一切重来。"));
        p.sendSystemMessage(Component.literal("§7衍已倒下。留在晦雷界祭坛，等待魔法石的回声。需要离开时右键晦雷界传送石。"));
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var old=event.getOriginal().getPersistentData();
        for (String key:old.getAllKeys()) if (key.startsWith("TncS2") || key.equals("TncCertificateIssued"))
            event.getEntity().getPersistentData().put(key,old.get(key).copy());
    }
}
