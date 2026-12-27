package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.Element;
import com.tnc.tnc.world.yan.YanPrologue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static com.tnc.tnc.equipment.ElementalAccessoryContent.*;
import static com.tnc.tnc.magic.Element.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class ElementalAccessoryDrops {
    record Boss(Element element,int tier){}
    static Boss boss(String id){
        return switch(id){
            case "minecraft:blaze" -> new Boss(FIRE,1);
            case "minecraft:guardian" -> new Boss(WATER,1);
            case "minecraft:witch" -> new Boss(LIGHTNING,1);
            case "minecraft:evoker" -> new Boss(WIND,2);
            case "minecraft:ravager" -> new Boss(EARTH,2);
            case "minecraft:elder_guardian" -> new Boss(WATER,3);
            case "minecraft:wither" -> new Boss(DARK,3);
            case "minecraft:ender_dragon" -> new Boss(LIGHT,3);
            case "cataclysm:ignis","tnc:volcanic_tortoise" -> new Boss(FIRE,4);
            case "cataclysm:the_leviathan" -> new Boss(WATER,4);
            case "cataclysm:the_harbinger" -> new Boss(LIGHTNING,4);
            case "cataclysm:ancient_remnant" -> new Boss(EARTH,4);
            case "cataclysm:ender_guardian" -> new Boss(LIGHT,4);
            case "tnc:wind_general","tnc:wind_warden" -> new Boss(WIND,4);
            case "tnc:dark_mage" -> new Boss(DARK,4);
            case "tnc:flame_titan" -> new Boss(FIRE,5);
            case "tnc:water_leviathan" -> new Boss(WATER,5);
            case "tnc:yan_dark" -> new Boss(LIGHTNING,5);
            case "tnc:canglan_warlord" -> new Boss(WIND,5);
            case "tnc:stone_lancer" -> new Boss(EARTH,5);
            case "tnc:apollo" -> new Boss(LIGHT,5);
            case "tnc:dark_giant" -> new Boss(DARK,5);
            default -> null;
        };
    }
    static Definition fortune(Element element,RandomSource rng){
        int roll=rng.nextInt(100);
        return adventure(element,roll<20?Fate.BLESSING:roll<50?Fate.PACT:roll<80?Fate.GAMBIT:Fate.CURSE);
    }
    static Definition choose(Boss boss,RandomSource rng){
        var slots=Slot.values();
        return regular(boss.element,boss.tier,slots[rng.nextInt(slots.length)]);
    }
    private static void give(LivingDropsEvent e,String id,int count){
        var mob=e.getEntity();
        e.getDrops().add(new ItemEntity(mob.level(),mob.getX(),mob.getY(),mob.getZ(),
            new ItemStack(ElementalAccessoryRegistration.item(id),count)));
    }
    @SubscribeEvent
    public static void drop(LivingDropsEvent event){
        var mob=event.getEntity();
        if(mob.level().isClientSide||!event.isRecentlyHit()||mob instanceof YanPrologue.Actor
            ||!(mob.getKillCredit() instanceof ServerPlayer p)||p instanceof FakePlayer||YanPrologue.active(p))return;
        var b=boss(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType())));
        if(b==null)return;
        var rng=mob.getRandom();
        if(b.tier==1&&rng.nextInt(10)!=0)return;
        if(b.tier==2&&rng.nextInt(3)!=0)return;
        give(event,"relic_"+b.element.id()+(b.tier>=4?"_heart":"_grain"),b.tier>=4?b.tier-3:b.tier);
        if(b.tier>=3||rng.nextInt(3)==0)give(event,choose(b,rng).id(),1);
        if(b.tier>=3&&rng.nextInt(100)<(b.tier-2)*5)give(event,fortune(b.element,rng).id(),1);
    }
    private ElementalAccessoryDrops(){}
}
