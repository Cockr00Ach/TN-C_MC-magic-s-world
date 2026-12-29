package com.tnc.tnc.mount;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class BadgeDrops {
    private static TagKey<EntityType<?>> tag(String name){
        return TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath("tnc","badges/"+name));
    }
    private static final TagKey<EntityType<?>> SKY=tag("sky"), OCEAN=tag("ocean"), EARTH=tag("earth"), EXCLUDED=tag("excluded");
    static StableKind.Habitat habitat(Mob mob){
        var type=mob.getType();
        if(type.is(OCEAN))return StableKind.Habitat.OCEAN;
        if(type.is(SKY))return StableKind.Habitat.SKY;
        if(type.is(EARTH))return StableKind.Habitat.EARTH;
        boolean water=switch(type.getCategory()){
            case WATER_CREATURE,WATER_AMBIENT,UNDERGROUND_WATER_CREATURE,AXOLOTLS -> true;
            default -> mob instanceof WaterAnimal || mob.getMobType()==MobType.WATER;
        };
        boolean sky=mob instanceof FlyingMob || mob instanceof FlyingAnimal
                || mob.getNavigation() instanceof FlyingPathNavigation || mob.getMoveControl() instanceof FlyingMoveControl;
        return StableKind.habitat(water,sky);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event){
        if(!(event.getSource().getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide
                || mob instanceof Npc || mob instanceof Beastmaster || mob instanceof LandMount
                || mob.getType().is(EXCLUDED) || mob instanceof OwnableEntity pet && pet.getOwnerUUID()!=null
                || mob instanceof AbstractHorse horse && horse.isTamed())return;
        var category=mob.getType().getCategory();
        if(category==MobCategory.MISC && !mob.getType().is(SKY) && !mob.getType().is(OCEAN) && !mob.getType().is(EARTH))return;
        if(!StableKind.drops(mob.getRandom().nextInt(100)))return;
        ItemStack token=new ItemStack(Beastmaster.currency(habitat(mob)));
        ItemEntity drop=new ItemEntity(mob.level(),mob.getX(),mob.getY()+.2,mob.getZ(),token);
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }
    private BadgeDrops(){}
}
