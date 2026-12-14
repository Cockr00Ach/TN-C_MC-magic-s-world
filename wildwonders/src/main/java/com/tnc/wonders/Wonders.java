package com.tnc.wonders;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import net.minecraft.world.level.block.SoundType;

@Mod("tncwonders")
public final class Wonders {
    public enum Kind {
        ROCKLAMP("照岩花"),MOONLAMP("月髓照岩花"),SNARE("绊影藤"),MAW("噬冠花"),OASIS("涌泉花"),LADDER("野生梯脊藤"),WISH("野生灯愿蒲"),TIDE("听潮苇丛"),OREMOSS("共鸣矿眠苔"),BELL("叩钟兰"),UPDEW("倒雨苔"),BRIDGE("渡隙蕨"),ECHO("借声荚"),BOAT("眠舟叶"),SHELTER("守灯木"),DEWLOTUS("埋潮莲"),SANDROOT("响砂根"),SHADE("逐荫棘"),MOONLOTUS("抱月莲"),AIR("潮肺囊"),REED("候渡芦"),HEARTH("覆雪炉蕊"),SNOWBOW("负雪弓枝"),GLIDER("乘风翼荚"),GRAIN("惊群穗"),FOOTSTEP("回步花"),ORBIT("行星蒲");
        public final String name,id;
        Kind(String n){name=n;id="wild_"+name().toLowerCase(Locale.ROOT);}
    }
    static final DeferredRegister<Block> B=DeferredRegister.create(ForgeRegistries.BLOCKS,"tnc");
    static final DeferredRegister<Item> I=DeferredRegister.create(ForgeRegistries.ITEMS,"tnc");
    static final EnumMap<Kind,RegistryObject<WonderPlant>> PLANTS=new EnumMap<>(Kind.class);
    static final RegistryObject<Temporary> LIGHT=B.register("wonder_light",()->new Temporary(0));
    static final RegistryObject<Temporary> LEAF=B.register("wonder_leaf",()->new Temporary(1));
    static final RegistryObject<Temporary> RUNG=B.register("wonder_rung",()->new Temporary(2));
    static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> E=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"tncwonders");
    static final RegistryObject<net.minecraft.world.entity.EntityType<LeafFerry>> FERRY=E.register("leaf_ferry",()->net.minecraft.world.entity.EntityType.Builder.<LeafFerry>of(LeafFerry::new,net.minecraft.world.entity.MobCategory.MISC).sized(1.15f,.2f).clientTrackingRange(8).updateInterval(1).noSave().build("tncwonders:leaf_ferry"));
    static final RegistryObject<Temporary> TIP=B.register("wonder_sandbud",()->new Temporary(3));
    static void creative(net.minecraftforge.event.BuildCreativeModeTabContentsEvent event){
        if(event.getTabKey()==CreativeModeTabs.NATURAL_BLOCKS)for(var plant:PLANTS.values())event.accept(plant.get().asItem());
    }
    public Wonders(){
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        for(Kind k:Kind.values()){var b=B.register(k.id,()->new WonderPlant(k));PLANTS.put(k,b);I.register(k.id,()->new BlockItem(b.get(),new Item.Properties()));}
        OtterRaft.EFFECTS.register(bus);ShellDeck.register();Fauna.register();bus.addListener(Fauna::attributes);B.register(bus);I.register(bus);E.register(bus);
        bus.addListener(Wonders::creative);
    }
}


