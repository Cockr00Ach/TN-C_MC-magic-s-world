package com.tnc.tnc.equipment;

import com.tnc.tnc.TNMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import java.util.*;

@Mod.EventBusSubscriber(modid = TNMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ElementalAccessoryRegistration {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ITEM, helper -> {
            for (var def : ElementalAccessoryContent.ALL) {
                var item = new ElementalAccessoryItem(def);
                ITEMS.put(def.id(), item);
                helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID, def.id()), item);
            }
            for (var element : com.tnc.tnc.magic.Element.values()) for (boolean heart : new boolean[]{false,true}) {
                String id="relic_"+element.id()+(heart?"_heart":"_grain");
                Item item=new Material(element,heart);
                ITEMS.put(id,item);
                helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID,id),item);
            }
        });
    }

    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void creative(BuildCreativeModeTabContentsEvent event) {
        for(String key:ElementalAccessoryLegacy.OLD.keySet()){
            var old=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(key));
            if(old!=null&&old!=Items.AIR)event.getEntries().remove(new ItemStack(old));
        }
        if (!event.getTabKey().equals(TNMod.TNC_TAB.getKey())) return;
        for (var item : ITEMS.values()) event.accept(item);
    }

    private static final class Material extends Item {
        private final com.tnc.tnc.magic.Element element;
        private final boolean heart;
        Material(com.tnc.tnc.magic.Element element,boolean heart){
            super(new Properties().rarity(heart?Rarity.EPIC:Rarity.UNCOMMON));
            this.element=element;
            this.heart=heart;
        }
        @Override public net.minecraft.network.chat.Component getName(ItemStack stack){
            return net.minecraft.network.chat.Component.literal(ElementalAccessoryContent.epithet(element)+(heart?"心核":"晶砂"));
        }
        @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,
                List<net.minecraft.network.chat.Component> lines, TooltipFlag flag){
            lines.add(net.minecraft.network.chat.Component.literal(element.cn()+"系 · "+(heart?
                "用于 T4、T5 锻造｜高级首领掉落或用晶砂凝聚":"用于饰品制作｜首领掉落或基础材料研制")).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    public static Item item(String id) { return ITEMS.get(id); }
    private ElementalAccessoryRegistration() {}
}
