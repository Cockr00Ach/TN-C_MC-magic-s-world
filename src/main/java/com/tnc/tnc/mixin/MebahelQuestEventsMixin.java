package com.tnc.tnc.mixin;

import com.tnc.tnc.journey.MebahelVillagerScope;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.mebahelrpgrquest.quest.QuestEvents", remap = false)
public abstract class MebahelQuestEventsMixin {
    @Inject(method = "lambda$registerVillagerQuestRoll$2", at = @At("HEAD"), cancellable = true)
    private static void tnc$keepAuthoredVillager(Entity entity, ServerLevel level, CallbackInfo callback) {
        if (MebahelVillagerScope.isReserved(entity, level)) callback.cancel();
    }

    @Inject(method = "lambda$registerQuestInteraction$3", at = @At("HEAD"), cancellable = true)
    private static void tnc$passAuthoredInteraction(Player player, Level level, InteractionHand hand,
                                                     Entity entity, EntityHitResult hit,
                                                     CallbackInfoReturnable<InteractionResult> callback) {
        if (MebahelVillagerScope.isReserved(entity, level)) callback.setReturnValue(InteractionResult.PASS);
    }
}
