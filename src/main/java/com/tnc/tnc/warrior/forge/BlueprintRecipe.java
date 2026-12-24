package com.tnc.tnc.warrior.forge;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

// Keep the original ingredients and require the owner of this exact grid to know the plan.
public final class BlueprintRecipe extends ShapelessRecipe {
    public static final Serializer SERIALIZER=new Serializer(){
        @Override public ShapelessRecipe fromJson(ResourceLocation id,JsonObject json){
            return new BlueprintRecipe(super.fromJson(id,json));
        }
        @Override public ShapelessRecipe fromNetwork(ResourceLocation id,FriendlyByteBuf buf){
            return new BlueprintRecipe(super.fromNetwork(id,buf));
        }
    };
    private BlueprintRecipe(ShapelessRecipe recipe){
        super(recipe.getId(),recipe.getGroup(),recipe.category(),recipe.getResultItem(RegistryAccess.EMPTY),recipe.getIngredients());
    }
    @Override public RecipeSerializer<?> getSerializer(){return SERIALIZER;}
    @Override public boolean matches(CraftingContainer grid,Level level){
        if(!super.matches(grid,level))return false;
        if(level.isClientSide)return true;
        var design=ForgeWeaponCatalog.find(getId());
        for(var player:level.players()){
            if(!(player instanceof ServerPlayer p))continue;
            for(var slot:p.containerMenu.slots)
                if(slot.container==grid)return ForgeBlueprints.knows(p,design);
        }
        return false;
    }
}
