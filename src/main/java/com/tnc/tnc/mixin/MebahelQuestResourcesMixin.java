package com.tnc.tnc.mixin;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.mebahelrpgrquest.quest.QuestManager", remap = false)
public abstract class MebahelQuestResourcesMixin {
    /** Both mods use a quests directory with different, independently loaded schemas. */
    @Inject(method = "lambda$reload$0", at = @At("HEAD"), cancellable = true)
    private static void tnc$leaveDwarfQuestsToTheirLoader(ResourceLocation resource,
                                                         CallbackInfoReturnable<Boolean> callback) {
        if ("dwarfs_tyranny".equals(resource.getNamespace())) callback.setReturnValue(false);
    }
}
