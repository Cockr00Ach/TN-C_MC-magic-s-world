package com.tnc.tnc.mixin;

import com.tnc.tnc.warrior.client.WarriorUltimateCamera;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Some input mods call game mode directly, bypassing the Forge key event. */
@Mixin(MultiPlayerGameMode.class)
public abstract class WarriorAttackTargetMixin {
    @Inject(method="attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
            at=@At("HEAD"), cancellable=true)
    private void tnc$checkTarget(Player player, Entity target, CallbackInfo ci) {
        if (WarriorUltimateCamera.invalidAttack(player, target)) ci.cancel();
    }
}
