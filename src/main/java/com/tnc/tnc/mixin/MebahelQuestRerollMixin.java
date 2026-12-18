package com.tnc.tnc.mixin;

import com.tnc.tnc.journey.MebahelVillagerScope;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.mebahelrpgrquest.quest.VillagerQuestReroll", remap = false)
public abstract class MebahelQuestRerollMixin {
    @Inject(method = "hasSpecialRole", at = @At("HEAD"), cancellable = true)
    private static void tnc$keepAuthoredRole(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (MebahelVillagerScope.isReserved(entity, entity.level())) callback.setReturnValue(true);
    }
}
