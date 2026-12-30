package com.tnc.tnc.mixin;

import com.tnc.tnc.world.yan.YanPrologue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Avoid querying procedural structure spawn lists while the only players are reading the opening. */
@Mixin(value = NaturalSpawner.class, remap = false)
abstract class PrologueSpawningMixin {
    @Inject(method = {"spawnForChunk", "m_47029_"}, at = @At("HEAD"), cancellable = true, require = 1)
    private static void tnc$opening(ServerLevel level, LevelChunk chunk, NaturalSpawner.SpawnState state,
                                    boolean friendly, boolean hostile, boolean periodic, CallbackInfo ci) {
        if (level != level.getServer().overworld() || !YanPrologue.hasScenes()) return;
        boolean waiting = false;
        for (var player : level.players()) {
            if (player.isSpectator()) continue;
            if (!YanPrologue.active(player)) return;
            waiting = true;
        }
        if (waiting) ci.cancel();
    }
}
