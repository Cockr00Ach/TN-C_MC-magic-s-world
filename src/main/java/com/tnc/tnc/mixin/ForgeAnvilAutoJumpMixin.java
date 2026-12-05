package com.tnc.tnc.mixin;

import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Let the smith walk up to the face with auto-jump enabled. Manual jumps use normal collision. */
@Mixin(LocalPlayer.class)
public abstract class ForgeAnvilAutoJumpMixin {
    @Group(name = "anvilAutoJump", min = 2)
    @Redirect(method = "updateAutoJump", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/AABB;intersects(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Z"),
            require = 0, remap = false)
    private boolean tnc$checkAutoJumpObstacle(AABB box, Vec3 from, Vec3 to) {
        return tnc$isJumpObstacle(box, from, to);
    }

    @Group(name = "anvilAutoJump", min = 2)
    @Redirect(method = "m_108743_", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/AABB;m_82335_(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Z"),
            require = 0, remap = false)
    private boolean tnc$checkProductionAutoJumpObstacle(AABB box, Vec3 from, Vec3 to) {
        return tnc$isJumpObstacle(box, from, to);
    }

    private boolean tnc$isJumpObstacle(AABB box, Vec3 from, Vec3 to) {
        if (!box.intersects(from, to)) return false;
        var player = (LocalPlayer)(Object)this;
        return !player.level().getBlockState(BlockPos.containing(box.getCenter())).is(WarriorForgeContent.ANVIL);
    }
}
