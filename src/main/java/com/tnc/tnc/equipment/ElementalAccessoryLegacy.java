package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.Element;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static com.tnc.tnc.equipment.ElementalAccessoryContent.*;

/** Keep the old registry intact so existing worlds can be upgraded without missing mappings. */
@Mod.EventBusSubscriber(modid="tnc")
public final class ElementalAccessoryLegacy {
    static final Map<String,Definition> OLD=Map.copyOf(legacy());
    private static Map<String,Definition> legacy(){
        var out=new HashMap<String,Definition>();
        Map.of("topaz",Element.DARK,"tanzanite",Element.WATER,"citrine",Element.LIGHT,
               "unique_fire",Element.FIRE,"unique_frost",Element.WATER,
               "unique_arcane",Element.DARK,"unique_healing",Element.LIGHT)
                .forEach((name,e)->map(out,"jewelry:",name,e));
        Map.of("earth",Element.EARTH,"sky",Element.WIND,"ocean",Element.WATER)
                .forEach((name,e)->{
                    map(out,"additional_rpg_jewelry:",name,e);
                    map(out,"additional_rpg_jewelry:","unique_"+name,e);
                });
        return out;
    }
    private static void map(Map<String,Definition> out,String namespace,String name,Element e){
        for(Slot slot:List.of(Slot.RING,Slot.NECKLACE)){
            String suffix=name+"_"+slot.key();
            boolean high=name.startsWith("unique_");
            out.put(namespace+suffix,regular(e,high?4:2,slot));
            if(!high)out.put(namespace+"netherite_"+suffix,regular(e,3,slot));
        }
    }
    static ItemStack convert(ItemStack old){
        if(old.isEmpty())return old;
        ResourceLocation key=ForgeRegistries.ITEMS.getKey(old.getItem());
        if(key==null||!(key.getNamespace().equals("jewelry")||key.getNamespace().equals("additional_rpg_jewelry")))return old;
        var def=OLD.get(key.toString());
        if(def==null)return old;
        var fresh=new ItemStack(ElementalAccessoryRegistration.item(def.id()),old.getCount());
        // Do not copy legacy AttributeModifiers. Old data is archived, never evaluated as stats.
        if(old.hasTag()){
            var tag=fresh.getOrCreateTag();
            tag.put("TncOriginalJewelry",old.getTag().copy());
            for(String field:List.of("display","Enchantments","RepairCost"))
                if(old.getTag().contains(field))tag.put(field,old.getTag().get(field).copy());
        }
        return fresh;
    }
    @SubscribeEvent public static void migrate(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p)
                ||(p.tickCount>1&&p.tickCount%40!=0))return;
        var inv=p.getInventory();
        for(int i=0;i<inv.getContainerSize();i++){
            var old=inv.getItem(i);var fresh=convert(old);
            if(fresh!=old){inv.setItem(i,fresh);inv.setChanged();}
        }
        ElementalAccessoryBridge.visit(p,(slot,c)->{
            for(int i=0;i<c.getContainerSize();i++){
                var old=c.getItem(i);var fresh=convert(old);
                if(fresh!=old){c.setItem(i,fresh);c.setChanged();}
            }
        });
    }
    private ElementalAccessoryLegacy(){}
}
