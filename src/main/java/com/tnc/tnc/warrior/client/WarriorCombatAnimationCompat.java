package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.Item;

/** Give an authored sword action its own camera, palm and animated player root. */
final class WarriorCombatAnimationCompat {
    private WarriorCombatAnimationCompat() {}

    static void register() {
        PlayerAnimationAccess.REGISTER_ANIMATION_EVENT.register((player,stack)->{
            var state=new SwordPose(player);
            // Better Combat 1.9 places its four pose layers at 1..4 and its attack at 2000.
            stack.addAnimLayer(0,new Layer(state,true));
            stack.addAnimLayer(2001,new Layer(state,false));
        });
        com.mojang.logging.LogUtils.getLogger().info("TN-C: registered authored sword poses with playerAnimator and Better Combat");
    }

    private static final class SwordPose {
        final AbstractClientPlayer player;
        WarriorAnimationClient.Active active;
        Item item;
        boolean ownsPose;
        String part;
        TransformType type;
        Vec3f initial;
        WarriorHandoff.Track influence=new WarriorHandoff.Track(1);
        final float[] mask=new float[1];
        SwordPose(AbstractClientPlayer player) { this.player=player; }
        boolean playing() {
            var next=WarriorAnimationClient.active(player.getId());
            var held=player.getMainHandItem();
            if (next!=active || held.getItem()!=item) {
                if (held.getItem()!=item) influence=new WarriorHandoff.Track(1);
                active=next;
                item=held.getItem();
                var family=WarriorWeapons.family(held);
                var clip=next!=null && family!=null?WarriorMartialClips.clip(next,held):null;
                ownsPose=clip!=null && (clip.moves("viewStrength") ||
                        (family==WarriorWeaponFamily.LONGSWORD || family==WarriorWeaponFamily.GREATSWORD)
                                && clip.moves("bladeAim") && clip.moves("viewAngles"));
            }
            return ownsPose;
        }
        float weight(float partial) {
            mask[0]=active.weight(partial);
            influence.sample(active,WarriorAnimationClient.clock()+partial,mask,1,360);
            return mask[0];
        }
    }

    private record Layer(SwordPose pose,boolean capture) implements IAnimation {
        public boolean isActive() { return pose.playing(); }
        public void setupAnim(float partial) {}
        public FirstPersonMode getFirstPersonMode(float partial) {
            return capture?FirstPersonMode.NONE:FirstPersonMode.DISABLED;
        }
        public Vec3f get3DTransform(String part,TransformType type,float partial,Vec3f current) {
            // The stack passes each transform through its layers synchronously.
            // Keep the actual vanilla inputs, including crouch pivots and look pitch.
            if (capture) {
                pose.part=part;
                pose.type=type;
                pose.initial=current;
                return current;
            }
            var initial=pose.initial;
            float w=pose.weight(partial);
            if (initial==current || initial==null || pose.type!=type || !part.equals(pose.part)) return current;
            if (w>=1) return initial;
            if (w<=0) return current;
            return current.add(initial.subtract(current).scale(w));
        }
    }
}
