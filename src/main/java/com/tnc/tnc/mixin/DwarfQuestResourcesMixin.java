package com.tnc.tnc.mixin;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Pseudo
@Mixin(targets = "net.nyra.dwarfstyranny.quest.QuestManager$QuestReloadListener", remap = false)
public abstract class DwarfQuestResourcesMixin {
    private static final Set<String> MEBAHEL_QUEST_PACKS = Set.of(
            "mebahelrpgrquest", "mebahelcreaturesdraugr", "mebahelcreaturesdwarven");

    @Inject(method = "lambda$prepare$0", at = @At("HEAD"), cancellable = true)
    private static void tnc$leaveVillagerQuestsToMebahel(ResourceLocation resource,
                                                        CallbackInfoReturnable<Boolean> callback) {
        if (MEBAHEL_QUEST_PACKS.contains(resource.getNamespace())) callback.setReturnValue(false);
    }
}
