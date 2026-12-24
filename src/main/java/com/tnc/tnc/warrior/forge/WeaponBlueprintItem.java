package com.tnc.tnc.warrior.forge;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class WeaponBlueprintItem extends Item {
    public WeaponBlueprintItem(){super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));}
    private static ForgeWeaponCatalog.Entry resolve(ItemStack stack){
        return stack.hasTag()?ForgeWeaponCatalog.find(ResourceLocation.tryParse(stack.getTag().getString("Design"))):null;
    }
    @Override public Component getName(ItemStack stack){
        var e=resolve(stack);
        return e==null?super.getName(stack):Component.literal(e.rank()+"级兵器图纸 · ").append(e.title()).append("（右键研习）");
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(player instanceof ServerPlayer p){
            var e=resolve(stack);
            if(e==null || e.rank()<4 || p.isSpectator())return InteractionResultHolder.fail(stack);
            if(ForgeBlueprints.knows(p,e)){
                p.displayClientMessage(Component.literal("已经学过此图纸，已保留原件。"),true);
                return InteractionResultHolder.fail(stack);
            }
            ForgeBlueprints.learn(p,e);
            if(!p.isCreative())stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
