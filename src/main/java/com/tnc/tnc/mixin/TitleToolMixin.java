package com.tnc.tnc.mixin;

import com.tnc.tnc.titles.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class TitleToolMixin {
    @Inject(method={"hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z",
        "m_220157_(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z"},
        at=@At("HEAD"),remap=false,cancellable=true,require=1)
    private void tncTitleDurability(int amount,RandomSource random,ServerPlayer p,CallbackInfoReturnable<Boolean> ci){
        if(p==null||amount!=1||!Titles.has(p,Title.TOOLS))return;
        var stack=(ItemStack)(Object)this;Item i=stack.getItem();
        if((i instanceof DiggerItem||i instanceof ShearsItem||i instanceof FishingRodItem||i instanceof FlintAndSteelItem)
            &&random.nextInt(2+stack.getEnchantmentLevel(Enchantments.UNBREAKING))==0)ci.setReturnValue(false);
    }
}
