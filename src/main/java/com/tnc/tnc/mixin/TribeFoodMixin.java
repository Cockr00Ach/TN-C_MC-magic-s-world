package com.tnc.tnc.mixin;

import com.tnc.tnc.tribe.TribeGifts;
import com.tnc.tnc.tribe.TribeRules;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(FoodData.class)
public abstract class TribeFoodMixin {
    @Shadow(aliases={"f_38699_"},remap=false) private int tickTimer;
    @Unique private int tnc$healPhase;

    // Only the two natural-healing timers in FoodData. No change to starvation,
    // spell healing, potion effects, exhaustion per heal or the vanilla gamerule.
    @ModifyConstant(method={"tick(Lnet/minecraft/world/entity/player/Player;)V",
            "m_38710_(Lnet/minecraft/world/entity/player/Player;)V"},
            constant={@Constant(intValue=10),@Constant(intValue=80,ordinal=0)},remap=false,require=2)
    private int tnc$tribalHealing(int original,Player player){
        if(!TribeGifts.forest(player))return original;
        int limit=TribeRules.healInterval(original,tnc$healPhase);
        if(tickTimer>=limit)tnc$healPhase=(tnc$healPhase+1)%3;
        return limit;
    }
}
