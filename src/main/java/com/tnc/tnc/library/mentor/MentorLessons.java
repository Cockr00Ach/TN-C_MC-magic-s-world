package com.tnc.tnc.library.mentor;

import com.tnc.tnc.journey.JourneyData;
import com.tnc.tnc.library.*;
import com.tnc.tnc.magic.free.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid = "tnc")
public final class MentorLessons {
    public static final Vec3 STAR = new Vec3(.5, 66.7, 22.5);
    public static final String COMPLETED = "AstralMentorLessons";
    private static final String GREETED = "AstralMentorGreeted";
    private static final String TARGET = "AstralMentorTrainingTarget";
    private static final int[] RELEASE = {24, 32, 32, 38};
    private static final int[] LENGTH = {40, 52, 52, 58};
    private static final String[] MOTION = {"demo", "modifier", "modifier", "chant"};
    private static final Map<UUID, Lesson> STUDENTS = new HashMap<>();
    // An actor's recovery survives a pupil departing at the transfer frame.
    private static final Map<UUID, Long> BUSY = new HashMap<>();
    private static long sequence;
    private enum Phase { MENU, DEMO, PRACTICE, CHARGE, FLIGHT, RETURN }

    private static final class Lesson {
        final LibraryArchmage mage;
        final String element;
        final long token = ++sequence;
        int stage;
        Phase phase = Phase.MENU;
        long began, voiceId, voiceTime, acceptedAt;
        MentorPracticeCast cast;
        Cow target;
        Vec3 returnOrigin;
        float initialHealth;
        boolean listening;
        long greetingUntil;
        MentorNetwork.Action queued;
        Lesson(ServerPlayer p, LibraryArchmage mage) {
            this.mage = mage;
            this.element = LibraryAccess.recommend(p);
            this.stage = Math.min(4, Math.max(0, JourneyData.get(p.server).player(p.getUUID()).getInt(COMPLETED)));
        }
        void change(Phase next, long time) { phase = next; began = time; listening = false; }
        void discardTarget() {
            if (target != null) target.discard();
            target = null;
            cast = null;
        }
        void cue(ServerPlayer p, String cue, Vec3 position) {
            MentorNetwork.send(p, new MentorNetwork.Scene(cue, mage.getId(), token, element, stage,
                    p.serverLevel().getGameTime(), position));
        }
        void menu(ServerPlayer p) { cue(p, phase == Phase.PRACTICE ? "retryMenu" : "menu", STAR); }
        boolean inReach(ServerPlayer p, double range) {
            return p.isAlive() && !p.isSpectator() && mage.isAlive() && p.level() == mage.level()
                    && p.level().dimension().equals(AstralHall.KEY) && p.distanceToSqr(mage) <= range * range;
        }
    }

    private static long time(ServerPlayer p) { return p.serverLevel().getGameTime(); }
    private static String spell(Lesson s, int stage) {
        return prompt(s.element,stage);
    }
    static String prompt(String element,int stage){
        var pages=LibraryCatalog.entries("tutorial",element);
        String name="water".equals(element)?"水球":pages.get(0).spell();
        return switch(stage){
            case 1 -> "齐发的"+name;
            case 2 -> "巨大的"+name;
            case 3 -> pages.get(2).spell();
            default -> name;
        };
    }
    private static void tell(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }
    private static void wrong(ServerPlayer p, String text) {
        tell(p, text);
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, .45f, .58f);
    }
    private static boolean takeTurn(Lesson s, long now, int duration) {
        if (BUSY.getOrDefault(s.mage.getUUID(), Long.MIN_VALUE) > now) return false;
        BUSY.put(s.mage.getUUID(), now + duration);
        return true;
    }
    private static void markGreeted(ServerPlayer p) {
        var data = JourneyData.get(p.server);
        data.player(p.getUUID()).putBoolean(GREETED, true);
        data.setDirty();
    }

    /** Native right click on the mage. Students can always ask to leave between demonstrations. */
    public static void interact(ServerPlayer p, LibraryArchmage mage) {
        if (!p.level().dimension().equals(AstralHall.KEY) || !p.isAlive() || p.isSpectator()
                || p.level() != mage.level() || p.distanceToSqr(mage) > 64) return;
        var s = STUDENTS.computeIfAbsent(p.getUUID(), k -> new Lesson(p, mage));
        if (s.mage != mage) { clear(p); interact(p, mage); return; }
        markGreeted(p);
        if (s.phase == Phase.DEMO || s.phase == Phase.RETURN) {
            tell(p, s.phase == Phase.DEMO ? "看他的杖尖，随后轮到你。" : "归途法阵正在闭合。走出法阵可取消。");
            return;
        }
        if (s.phase == Phase.CHARGE || s.phase == Phase.FLIGHT) return;
        s.menu(p);
    }

    public static void act(ServerPlayer p, MentorNetwork.Action a) {
        var s = STUDENTS.get(p.getUUID());
        if (s == null || !s.inReach(p, 16) || s.token != a.token() || s.mage.getId() != a.actor()) return;
        if ("write".equals(a.choice())) {
            if (s.phase == Phase.PRACTICE) submit(p, s, a.words());
            return;
        }
        if (s.phase != Phase.MENU && s.phase != Phase.PRACTICE) return;
        if ("later".equals(a.choice())) { clear(p); return; }
        if (!s.inReach(p, 8)) { wrong(p, "走近大法师再和他说话。"); return; }
        long now = time(p);
        if (now < s.greetingUntil && ("demo".equals(a.choice()) || "return".equals(a.choice()))) {
            s.queued = a; return;
        }
        if ("return".equals(a.choice())) {
            if (!takeTurn(s, now, 96)) { busy(p, s); return; }
            s.discardTarget();
            s.change(Phase.RETURN, now);
            s.returnOrigin = p.position();
            s.mage.face(p.position()); s.mage.perform("return");
            s.cue(p, "return", p.position());
            tell(p, "站在归途法阵内，等杖跟落地。");
        } else if ("demo".equals(a.choice())) {
            int stage = s.stage == 4 ? 0 : s.stage;
            if (!takeTurn(s, now, LENGTH[stage])) { busy(p, s); return; }
            s.stage = stage;
            s.change(Phase.DEMO, now);
            s.mage.face(STAR); s.mage.perform(MOTION[stage]);
            s.cue(p, "demo", STAR);
            p.sendSystemMessage(Component.literal("星穹大法师　「" + spell(s, stage) + "。」"));
        }
    }
    private static void busy(ServerPlayer p, Lesson s) {
        wrong(p, "大法师正在收势，片刻后可以再请他施法。");
        s.menu(p);
    }

    public static boolean voice(ServerPlayer p, FreeMagicNetwork.Input input) {
        var s = STUDENTS.get(p.getUUID());
        if (s == null || !s.inReach(p, 16)) return false;
        if (s.phase != Phase.PRACTICE) return s.phase != Phase.MENU || s.queued != null;
        long now = time(p);
        if (input.action() == FreeMagicNetwork.BEGIN) {
            s.voiceId = input.session(); s.voiceTime = now; s.listening = true;
        } else if (s.listening && input.session() == s.voiceId) {
            if (input.action() == FreeMagicNetwork.FINAL) {
                s.listening = false;
                if (now - s.voiceTime <= 600) submit(p, s, input.text());
            } else if (input.action() == FreeMagicNetwork.CANCEL || input.action() == FreeMagicNetwork.STOP) {
                s.listening = false;
            }
        }
        return true;
    }

    private static boolean aimed(ServerPlayer p) {
        var eye = p.getEyePosition();
        var ray = STAR.subtract(eye);
        double along = ray.dot(p.getLookAngle());
        if (along < 2 || along > 23 || eye.add(p.getLookAngle().scale(along)).distanceToSqr(STAR) > .85 * .85) return false;
        return p.level().clip(new ClipContext(eye, STAR, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                .getType() == HitResult.Type.MISS;
    }
    private static void submit(ServerPlayer p, Lesson s, String words) {
        if (s.acceptedAt > 0 && time(p) - s.acceptedAt < 4) return;
        s.acceptedAt = time(p);
        var cast = MentorPracticeCast.read(s.element, words, LibraryCatalog.entries("tutorial",s.element).get(0).spell());
        if (cast == null || !cast.matches(s.stage)) {
            String note = switch(s.stage) {
                case 0 -> "先只读术名：「" + spell(s, 0) + "」。";
                case 1,2 -> "这次只加一个词，试试「"+spell(s,s.stage)+"」。";
                default -> "先呼名，再用另一组词作祈愿或回应。把术名留在最后。";
            };
            wrong(p, note); return;
        }
        if (!MentorPracticeCast.canCast(p)) { wrong(p, "先恢复施法状态，再来点亮星盘。"); return; }
        if (!aimed(p)) { wrong(p, "退开两步，把准星放在悬空星盘的正中央。"); return; }
        s.cast = cast;
        s.change(Phase.CHARGE, time(p));
        s.cue(p, "charge", STAR);
    }
    private static boolean release(ServerPlayer p, Lesson s) {
        if (!aimed(p) || !MentorPracticeCast.canCast(p)) { retry(p, s, "准星偏开了。等术式飞出再移开视线。"); return false; }
        if (STUDENTS.values().stream().anyMatch(other -> other != s && other.target != null)) {
            retry(p, s, "星盘正在接另一道术式。等它重新发亮即可再试。"); return false;
        }
        var target = EntityType.COW.create(p.serverLevel());
        if (target == null) { retry(p, s, "星盘未能聚形，请再试一次。"); return false; }
        target.setNoAi(true); target.setNoGravity(true); target.setInvisible(true); target.setSilent(true);
        target.setCustomName(Component.literal("共鸣星盘"));
        target.getPersistentData().putUUID(TARGET, p.getUUID());
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(256);
        target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        target.setHealth(target.getMaxHealth());
        target.moveTo(STAR.x, STAR.y - target.getBbHeight() / 2, STAR.z, 0, 0);
        if (!p.serverLevel().addFreshEntity(target)) { retry(p, s, "星盘未能聚形，请再试一次。"); return false; }
        s.target = target; s.initialHealth = target.getHealth();
        s.change(Phase.FLIGHT, time(p));
        s.cast.release(p, target);
        return true;
    }

    // Only the casting pupil's elemental hit can change this particular target's health.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protectTarget(LivingAttackEvent event) {
        var e = event.getEntity();
        if (!e.getPersistentData().hasUUID(TARGET)) return;
        var owner = e.getPersistentData().getUUID(TARGET);
        var s = STUDENTS.get(owner);
        var damage = event.getSource();
        if (!(damage.getEntity() instanceof ServerPlayer caster) || !MentorPracticeCast.credited(caster, owner, e)
                || s == null || s.phase != Phase.FLIGHT || s.target != e
                || !(damage.is(DamageTypes.INDIRECT_MAGIC) || damage.is(DamageTypes.ON_FIRE))) event.setCanceled(true);
    }
    @SubscribeEvent public static void interruptedWorld(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getPersistentData().hasUUID(TARGET)) event.setCanceled(true);
    }

    private static void retry(ServerPlayer p, Lesson s, String reason) {
        s.discardTarget(); s.change(Phase.PRACTICE, time(p));
        s.cue(p, "practice", STAR); wrong(p, reason);
    }
    private static void pass(ServerPlayer p, Lesson s) {
        s.cue(p, "hit", STAR);
        s.discardTarget();
        s.stage++;
        var data = JourneyData.get(p.server);
        var page = data.player(p.getUUID());
        page.putInt(COMPLETED, Math.max(page.getInt(COMPLETED), s.stage)); data.setDirty();
        s.change(Phase.MENU, time(p));
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .4f, 1.38f);
        s.menu(p);
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)
                || !p.level().dimension().equals(AstralHall.KEY)) return;
        var s = STUDENTS.get(p.getUUID());
        if (s == null) {
            if (p.tickCount % 10 != 0 || !p.isAlive() || p.isSpectator()) return;
            var data = JourneyData.get(p.server).player(p.getUUID());
            if (data.getBoolean(GREETED) || data.getInt(COMPLETED) > 0) return;
            var mages = p.level().getEntitiesOfClass(LibraryArchmage.class, p.getBoundingBox().inflate(7),
                    mage -> p.distanceToSqr(mage) <= 49 && mage.hasLineOfSight(p));
            if (mages.isEmpty()) return;
            s = new Lesson(p, mages.get(0));
            if (!takeTurn(s, time(p), 40)) return;
            markGreeted(p); STUDENTS.put(p.getUUID(), s);
            s.greetingUntil = time(p) + 40;
            s.mage.face(p.position()); s.mage.perform("greet");
            s.cue(p, "welcome", STAR);
            return;
        }
        if (!s.inReach(p, 16) || p.isSleeping()) { clear(p); return; }
        if (s.queued != null && time(p) >= s.greetingUntil) {
            var next = s.queued; s.queued = null; act(p, next);
        }
        long age = time(p) - s.began;
        switch(s.phase) {
            case DEMO -> {
                if (age == RELEASE[s.stage]) s.cue(p, "shoot", s.mage.staffTip());
                if (age >= LENGTH[s.stage]) {
                    s.change(Phase.PRACTICE, time(p)); s.cue(p, "practice", STAR);
                    tell(p, "轮到你了。瞄准星盘，吟唱「" + spell(s, s.stage) + "」。");
                }
            }
            case CHARGE -> { if (age >= s.cast.chargeTime()) release(p, s); }
            case FLIGHT -> {
                if (s.target != null && s.target.getHealth() < s.initialHealth) pass(p, s);
                else if (age >= 55 || s.target == null || !s.target.isAlive()) retry(p, s, "术式擦过星盘。对准内圈再试。");
            }
            case RETURN -> {
                if (!s.inReach(p, 8) || p.position().distanceToSqr(s.returnOrigin) > 6.25) {
                    clear(p); tell(p, "你走出了归途法阵。与大法师交谈可以再开一次。");
                } else if (age >= 80) {
                    clear(p); LibraryTravel.toggle(p);
                }
            }
            default -> { }
        }
    }
    private static void clear(ServerPlayer p) {
        var s = STUDENTS.remove(p.getUUID());
        if (s != null) { s.discardTarget(); if (!p.hasDisconnected()) s.cue(p, "clear", STAR); }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) clear(p);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) clear(p);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e) {
        STUDENTS.values().forEach(Lesson::discardTarget); STUDENTS.clear(); BUSY.clear();
    }
    private MentorLessons() {}
}
