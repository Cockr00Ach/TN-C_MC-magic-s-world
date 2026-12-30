package com.tnc.tnc.mixin;

import com.tnc.tnc.titles.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Only modify the taming roll. Never change or save the horse's underlying temper. */
@Mixin(RunAroundLikeCrazyGoal.class)
public abstract class TitleHorseMixin {
    @Redirect(method="m_8037_()V",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/animal/horse/AbstractHorse;m_30624_()I"),remap=false,require=0)
    private int tncTitleTame(AbstractHorse horse){return tncTitleTemper(horse);}

    @Redirect(method="tick()V",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/animal/horse/AbstractHorse;getTemper()I"),remap=false,require=0)
    private int tncTitleTameDev(AbstractHorse horse){return tncTitleTemper(horse);}

    private static int tncTitleTemper(AbstractHorse horse){
        return horse.getTemper()+(horse.getFirstPassenger() instanceof ServerPlayer p
            &&Titles.has(p,Title.HORSE)?horse.getMaxTemper()/5:0);
    }
}
