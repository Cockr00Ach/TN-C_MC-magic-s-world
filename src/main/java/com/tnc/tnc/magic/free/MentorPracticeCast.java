package com.tnc.tnc.magic.free;

import com.mojang.authlib.GameProfile;
import com.tnc.tnc.magic.Element;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.FakePlayer;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** The instructor supplies a single bounded training cast. Parsing and projectiles are the regular game's. */
public record MentorPracticeCast(FreeMagicIntent.Intent water, ElementalIntent.Intent other) {
    public static MentorPracticeCast read(String element, String words, String focus) {
        if ("water".equals(element)) {
            var intent = FreeMagicIntent.parse(words).orElse(null);
            if (intent != null && (intent.mode() == FreeMagicIntent.Mode.SINGLE || intent.mode() == FreeMagicIntent.Mode.VOLLEY) && focus.equals(intent.shape().label))
                return new MentorPracticeCast(intent, null);
        } else {
            var intent = ElementalIntent.parse(words, Element.byId(element)).orElse(null);
            if (intent != null && focus.equals(intent.ability().label) && intent.ability().element().id().equals(element)
                    && intent.ignored() == 0) return new MentorPracticeCast(null, intent);
        }
        return null;
    }

    public int flags() { return water != null ? water.modifiers() : other.flags(); }
    public int power() { return water != null ? water.chantPower() : other.chantPower(); }
    public int chargeTime() { return water != null ? water.chargeTicks() : other.charge(); }
    public boolean volley(){return water!=null ? water.mode()==FreeMagicIntent.Mode.VOLLEY : (flags()&ElementalIntent.VOLLEY)!=0;}
    public int rays(){return volley()?3:1;}
    public boolean matches(int lesson) {
        return switch (lesson) {
            case 0 -> !volley() && flags() == 0 && power() == 0;
            case 1 -> volley() && (flags() & ~ElementalIntent.VOLLEY)==0 && power()==0;
            case 2 -> !volley() && flags()==FreeMagicIntent.GIANT && power()==0;
            case 3 -> !volley() && flags() == 0 && power() >= 2;
            default -> false;
        };
    }

    public static boolean canCast(ServerPlayer player) { return FreeMagicServer.canAct(player); }

    /** A per-projectile identity keeps splash and status effects contained even after the lesson is cancelled. */
    private static final class TrainingCaster extends FakePlayer {
        private static final GameProfile PROFILE = new GameProfile(UUID.nameUUIDFromBytes(
                "tnc:library_training_star".getBytes(java.nio.charset.StandardCharsets.UTF_8)), "[AstralTutor]");
        final ServerPlayer pupil;
        final LivingEntity star;
        TrainingCaster(ServerPlayer pupil, LivingEntity star) {
            super(pupil.serverLevel(), PROFILE);
            this.pupil = pupil; this.star = star;
            setPose(pupil.getPose());
            moveTo(pupil.getX(), pupil.getY(), pupil.getZ(), pupil.getYRot(), pupil.getXRot());
        }
        @Override public boolean hasDisconnected() {
            return pupil != null && (pupil.hasDisconnected() || !pupil.isAlive() || pupil.level() != level()
                    || star.isRemoved());
        }
    }
    public static boolean permits(ServerPlayer caster, LivingEntity target) {
        return !(caster instanceof TrainingCaster lesson) || lesson.star == target && !target.isRemoved();
    }
    public static boolean credited(ServerPlayer caster, UUID pupil, LivingEntity target) {
        return caster instanceof TrainingCaster lesson && lesson.star == target && lesson.pupil.getUUID().equals(pupil);
    }

    public void release(ServerPlayer pupil, LivingEntity target) {
        var owner = new TrainingCaster(pupil, target);
        Vec3 origin = owner.getEyePosition().add(owner.getLookAngle().scale(.9));
        if (water != null) {
            var right=WaterCastGeometry.right(owner.getLookAngle());
            for(int i=0;i<rays();i++) WaterAttackEngine.launchFrom(owner,water,
                    origin.add(right.scale((i-rays()/2)*1.1)));
        } else {
            long id = ElementalRuntime.nextId();
            var points=new java.util.ArrayList<ElementalRuntime.Placement>();
            var right=WaterCastGeometry.right(owner.getLookAngle());
            for(int i=0;i<rays();i++)points.add(new ElementalRuntime.Placement(
                    origin.add(right.scale((i-rays()/2)*1.1)),null,ElementalRuntime.nextId()));
            var charge=new ElementalRuntime.Charge(owner,id,other,points);
            for(int i=0;i<rays();i++){
                if(other.ability().element()==Element.FIRE)FireMagicEngine.launch(charge,i);
                else ElementalEffects.launch(charge,i);
            }
        }
    }
}
