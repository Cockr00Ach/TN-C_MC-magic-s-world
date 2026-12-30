package com.tnc.tnc.mount;

import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class LandMounts {
    public static final float SIZE_MULTIPLIER = 1.16f;

    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"tnc");
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"tnc");
    public static final RegistryObject<EntityType<LandMount>> UNICORN=type("rainbow_unicorn",1.05f,1.7f);
    public static final RegistryObject<EntityType<LandMount>> GOAT=type("mountain_goat",1.0f,1.5f);
    public static final RegistryObject<EntityType<LandMount>> WOLF=type("snow_wolf",1.05f,1.45f);
    public static final RegistryObject<EntityType<LandMount>> PTEROSAUR=voyage("wind_pterosaur",1.78f,1.74f);
    public static final RegistryObject<EntityType<LandMount>> DOLPHIN=voyage("surf_dolphin",1.21f,1.08f);
    public static final RegistryObject<EntityType<LandMount>> GRIFFIN=voyage("golden_griffin",1.68f,1.94f);
    public static final RegistryObject<EntityType<LandMount>> HUMMINGBIRD=voyage("jade_hummingbird",0.96f,1.32f);
    public static final RegistryObject<EntityType<LandMount>> WHALE=voyage("tidesong_whale",3.2f,2.27f);
    public static final RegistryObject<EntityType<LandMount>> CRAB=voyage("reef_crab",2.28f,1.32f);
    private static RegistryObject<EntityType<LandMount>> voyage(String id,float width,float height){
        return TYPES.register(id,()->EntityType.Builder.<LandMount>of(VoyageMount::new,MobCategory.CREATURE)
                .sized(width,height).clientTrackingRange(12).updateInterval(1).build("tnc:"+id));
    }
    private static RegistryObject<EntityType<LandMount>> type(String id, float baseWidth, float baseHeight) {
        return TYPES.register(id, () -> EntityType.Builder.<LandMount>of(LandMount::new, MobCategory.CREATURE)
            .sized(baseWidth * SIZE_MULTIPLIER, baseHeight * SIZE_MULTIPLIER)
            .clientTrackingRange(10)
            .updateInterval(1)
            .build("tnc:" + id));
    }
    public static final RegistryObject<Item> UNICORN_EGG=ITEMS.register("rainbow_unicorn_spawn_egg",()->new net.minecraftforge.common.ForgeSpawnEggItem(UNICORN,0xf1ede4,0xb62fcc,new Item.Properties()));
    public static final RegistryObject<Item> GOAT_EGG=ITEMS.register("mountain_goat_spawn_egg",()->new net.minecraftforge.common.ForgeSpawnEggItem(GOAT,0xd7cbb0,0x665441,new Item.Properties()));
    public static final RegistryObject<Item> WOLF_EGG=ITEMS.register("snow_wolf_spawn_egg",()->new net.minecraftforge.common.ForgeSpawnEggItem(WOLF,0xb8c4cc,0x526f90,new Item.Properties()));
    public static final RegistryObject<Item> PTEROSAUR_EGG=ITEMS.register("wind_pterosaur_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(PTEROSAUR,0x354b62,0xe37539,new Item.Properties()));
    public static final RegistryObject<Item> DOLPHIN_EGG=ITEMS.register("surf_dolphin_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(DOLPHIN,0x347b9c,0xffcd66,new Item.Properties()));
    public static final RegistryObject<Item> GRIFFIN_EGG=ITEMS.register("golden_griffin_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(GRIFFIN,0xcf8236,0xfff2bd,new Item.Properties()));
    public static final RegistryObject<Item> HUMMINGBIRD_EGG=ITEMS.register("jade_hummingbird_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(HUMMINGBIRD,0x1db29b,0xe0395f,new Item.Properties()));
    public static final RegistryObject<Item> WHALE_EGG=ITEMS.register("tidesong_whale_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(WHALE,0x133c68,0x6adbe7,new Item.Properties()));
    public static final RegistryObject<Item> CRAB_EGG=ITEMS.register("reef_crab_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(CRAB,0xda5930,0x62d9bd,new Item.Properties()));
    public static void register(IEventBus bus){Beastmaster.register(bus);VoyageInput.register();TYPES.register(bus);ITEMS.register(bus);bus.addListener(LandMounts::attributes);}
    private static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e){for(var t:java.util.List.of(UNICORN,GOAT,WOLF,PTEROSAUR,DOLPHIN))e.put(t.get(),LandMount.attributes().build());
        e.put(GRIFFIN.get(),LandMount.attributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, VoyageKind.GRIFFIN.health).build());
        e.put(HUMMINGBIRD.get(),LandMount.attributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, VoyageKind.HUMMINGBIRD.health).build());
        e.put(WHALE.get(),LandMount.attributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, VoyageKind.WHALE.health).build());
        e.put(CRAB.get(),LandMount.attributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, VoyageKind.CRAB.health).build());
    }
    @SubscribeEvent public static void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey()==CreativeModeTabs.SPAWN_EGGS){e.accept(UNICORN_EGG.get());e.accept(GOAT_EGG.get());e.accept(WOLF_EGG.get());e.accept(PTEROSAUR_EGG.get());e.accept(DOLPHIN_EGG.get());
        e.accept(GRIFFIN_EGG.get());
        e.accept(HUMMINGBIRD_EGG.get());
        e.accept(WHALE_EGG.get());
        e.accept(CRAB_EGG.get());
    }}
    private LandMounts(){}
}
