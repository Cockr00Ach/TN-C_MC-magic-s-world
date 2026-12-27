package com.tnc.tnc.equipment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tnc.tnc.magic.Element;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class ElementalAccessoryLoot extends LootModifier {
    public static final Codec<ElementalAccessoryLoot> CODEC=RecordCodecBuilder.create(i->codecStart(i).apply(i,ElementalAccessoryLoot::new));
    public ElementalAccessoryLoot(LootItemCondition[] conditions){super(conditions);}
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                ResourceLocation.parse("tnc:elemental_accessories"),()->CODEC);
    }
    @Override public Codec<ElementalAccessoryLoot> codec(){return CODEC;}
    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot,LootContext ctx){
        for(int i=0;i<loot.size();i++){
            var stack=loot.get(i);
            var replacement=ElementalAccessoryLegacy.convert(stack);
            if(replacement!=stack)loot.set(i,replacement);
        }
        var table=ctx.getQueriedLootTableId();
        if(table==null||!table.getNamespace().equals("minecraft"))return loot;
        int chance=switch(table.getPath()){
            case "chests/ancient_city","chests/end_city_treasure","chests/bastion_treasure","chests/woodland_mansion" -> 12;
            case "chests/abandoned_mineshaft","chests/simple_dungeon","chests/buried_treasure","chests/desert_pyramid",
                 "chests/jungle_temple","chests/stronghold_library","chests/nether_bridge" -> 5;
            default -> 0;
        };
        if(chance==0)return loot;
        var rng=ctx.getRandom();
        var elements=Element.values();
        Element element=elements[rng.nextInt(elements.length)];
        int roll=rng.nextInt(100);
        if(roll<chance)loot.add(new ItemStack(ElementalAccessoryRegistration.item(ElementalAccessoryDrops.fortune(element,rng).id())));
        else if(roll<chance+15)loot.add(new ItemStack(ElementalAccessoryRegistration.item("relic_"+element.id()+"_grain"),1+rng.nextInt(3)));
        return loot;
    }
}
