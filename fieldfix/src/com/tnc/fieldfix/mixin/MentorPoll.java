package com.tnc.fieldfix.mixin;

import com.tnc.fieldfix.FieldFix;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets="com.tnc.tnc.warrior.WarriorTutorial",remap=false)
abstract class MentorPoll {
    @Redirect(method="ensureMentor",at=@At(value="INVOKE",target="Lcom/tnc/tnc/warrior/PracticeArena;ensure(Lnet/minecraft/server/MinecraftServer;)Z"))
    private static boolean fieldfix$background(MinecraftServer server) {
        return FieldFix.nearby(server);
    }
}
