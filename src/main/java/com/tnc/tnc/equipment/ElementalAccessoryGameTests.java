package com.tnc.tnc.equipment;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncfirerefine")
@PrefixGameTestTemplate(false)
public final class ElementalAccessoryGameTests {
    @GameTest(template="building_test_empty",batch="elemental_accessories")
    public static void allSlotsAndRecipes(GameTestHelper h){
        var level=h.getLevel();
        var recipes=level.getRecipeManager();
        var menu=new AbstractContainerMenu(null,0){
            @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
            @Override public boolean stillValid(Player p){return true;}
        };
        for(var d:ElementalAccessoryContent.ALL){
            var item=ElementalAccessoryRegistration.item(d.id());
            var stack=new ItemStack(item);
            h.assertTrue(!stack.isEmpty()&&stack.is(TagKey.create(Registries.ITEM,ResourceLocation.parse("accessories:"+d.slot().container()))),"slot "+d.id());
            var craft=recipes.byKey(ResourceLocation.parse("tnc:"+d.id()));
            if(d.adventure()){h.assertTrue(craft.isEmpty(),"crafted adventure "+d.id());continue;}
            var recipe=(ShapedRecipe)craft.orElseThrow();
            var grid=new TransientCraftingContainer(menu,3,3);
            for(int i=0;i<recipe.getIngredients().size();i++){
                var ingredient=recipe.getIngredients().get(i);
                if(!ingredient.isEmpty())grid.setItem(i/recipe.getWidth()*3+i%recipe.getWidth(),ingredient.getItems()[0].copy());
            }
            var result=recipes.getRecipeFor(RecipeType.CRAFTING,grid,level).orElseThrow().assemble(grid,level.registryAccess());
            h.assertTrue(result.is(item)&&result.getCount()==1,"ambiguous recipe "+d.id());
        }
        h.succeed();
    }
}
