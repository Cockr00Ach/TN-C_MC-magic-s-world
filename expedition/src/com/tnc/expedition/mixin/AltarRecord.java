package com.tnc.expedition.mixin;
import com.Polarice3.Goety.common.crafting.RitualRecipe;
import com.tnc.expedition.FieldNotes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.Polarice3.Goety.common.blocks.entities.DarkAltarBlockEntity",remap=false)
abstract class AltarRecord {
    @Shadow public Player castingPlayer;
    @Shadow public RitualRecipe currentRitualRecipe;

    // Only the successful branch calls finish. Failure/cleanup must not count.
    @Inject(method="stopRitual(Z)V", at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target="Lcom/Polarice3/Goety/common/ritual/Ritual;finish(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/Polarice3/Goety/common/blocks/entities/DarkAltarBlockEntity;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"),remap=false,require=0)
    private void expedition$finish(boolean success,CallbackInfo ci){
        if(castingPlayer instanceof ServerPlayer p&&currentRitualRecipe!=null){
            Recipe<?> recipe=currentRitualRecipe;
            var key=recipe.getId();
            if(key.getNamespace().equals("netherstorm")&&key.getPath().startsWith("goety/"))
                FieldNotes.award(p,key.getPath().substring(key.getPath().lastIndexOf('/')+1));
        }
    }
}
