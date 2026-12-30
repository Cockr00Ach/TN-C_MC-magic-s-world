package com.tnc.tnc.mixin;

import com.tnc.tnc.titles.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class TitleAnvilMixin {
    @Inject(method={"createResult()V","m_6640_()V"},at=@At("RETURN"),remap=false,require=1)
    private void tncTitleRepair(CallbackInfo ci){
        var menu=(AnvilMenu)(Object)this;
        if(menu.slots.size()<4||!(menu.getSlot(3).container instanceof Inventory inv)
            ||!(inv.player instanceof ServerPlayer p)||!Titles.has(p,Title.REPAIR))return;
        var in=menu.getSlot(0).getItem();var out=menu.getSlot(2).getItem();
        if(!out.isEmpty()&&in.isDamageableItem()&&out.is(in.getItem())&&out.getDamageValue()<in.getDamageValue()
            &&out.getAllEnchantments().equals(in.getAllEnchantments())&&out.getHoverName().equals(in.getHoverName())&&menu.getCost()>1)
            menu.setMaximumCost(Math.max(1,menu.getCost()*7/10));
    }
}
