package com.tnc.tnc.boss.fire;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid="tnc", bus=Mod.EventBusSubscriber.Bus.MOD)
public final class FlameTitanRegistration {
    public static EntityType<FlameTitanEntity> TYPE;
    public static EntityType<FlameTitanFireballEntity> BALL;

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, registry -> {
            TYPE = EntityType.Builder.<FlameTitanEntity>of(FlameTitanEntity::new, MobCategory.MONSTER)
                    .sized(14, 24).fireImmune().clientTrackingRange(12).updateInterval(2).build("tnc:flame_titan");
            BALL = EntityType.Builder.<FlameTitanFireballEntity>of(FlameTitanFireballEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.6F).fireImmune().noSave().clientTrackingRange(10).updateInterval(1)
                    .build("tnc:flame_titan_fireball");
            registry.register(ResourceLocation.fromNamespaceAndPath("tnc","flame_titan"), TYPE);
            registry.register(ResourceLocation.fromNamespaceAndPath("tnc","flame_titan_fireball"), BALL);
        });
    }

    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent event) {
        event.put(TYPE, FlameTitanEntity.createAttributes().build());
    }
}
