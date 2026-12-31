package com.tnc.fieldfix.mixin;

import com.tnc.tnc.warrior.WarriorActionCue;
import net.minecraft.server.level.ServerPlayer;
import net.saksolm.monsterexpansion.api.AnimationAPI;
import net.saksolm.monsterexpansion.network.RollPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets="com.tnc.tnc.warrior.WarriorComboService", remap=false)
abstract class StepAnimation {
    // Replace only the final presentation cue, after TN-C has accepted and applied
    // the dodge. Never send a roll request or change the player's roll capability.
    @Redirect(method="step",at=@At(value="INVOKE",target="Lcom/tnc/tnc/warrior/WarriorActionCue;play(Lnet/minecraft/server/level/ServerPlayer;I)V"))
    private static void fieldfix$step(WarriorActionCue cue, ServerPlayer player, int ticks) {
        AnimationAPI.transitionTo(player,RollPacket.ROLL_ANIM,27,false,player.getYRot(),2);
        // Use the original roll playback speed. TN-C owns the combat timers.
    }

    // Holding Ctrl continues the same dodge into a sprint. Avoid a second pose
    // over the roll. Bow stance and other uses of STEP_BURST remain unchanged.
    @Redirect(method="sprintAfterStep",at=@At(value="INVOKE",target="Lcom/tnc/tnc/warrior/WarriorActionCue;play(Lnet/minecraft/server/level/ServerPlayer;I)V"))
    private static void fieldfix$continued(WarriorActionCue cue, ServerPlayer player, int ticks) {}
}
