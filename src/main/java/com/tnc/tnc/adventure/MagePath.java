package com.tnc.tnc.adventure;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="tnc")
public final class MagePath {
    private static final String[][] WINS = {
        {}, {}, {},
        {"ferrous_wroughtnaut","frostmaw","naga"},
        {"lich","amethyst_crab"},
        {"netherite_monstrosity","kraken"},
        {"ignis","frost_nova","void_devourer"},
        {"flame_titan","water_leviathan","dark_mage","apollo","yan_dark","stone_lancer","canglan_warlord","celestial_jellyfish"}
    };
    private static net.minecraft.advancements.Advancement entry(ServerPlayer p,String key) {
        return p.server.getAdvancements().getAdvancement(new ResourceLocation("tnc","mage_path/"+key));
    }
    private static boolean earned(ServerPlayer p,String key) {
        var a=entry(p,key);
        return a!=null && p.getAdvancements().getOrStartProgress(a).isDone();
    }
    static String missing(ServerPlayer p,int stage) {
        for(int i=3;i<=stage;i++){
            for(String id:WINS[i]) if(!earned(p,id)) return "尚缺"+new String[]{"","","","勇者","王级","圣级","神级","传奇"}[i]+"战绩，请核对任务书中未点亮的首领。";
            if(i<stage && (i==3 || i==5) && !earned(p,"study_"+i))return "先手持"+(i==3?"勇者":"圣级")+"魔力水晶，对空潜行右击完成研习。";
        }
        return "";
    }
    @SubscribeEvent
    public static void study(PlayerInteractEvent.RightClickItem event){
        if(!(event.getEntity() instanceof ServerPlayer p) || !p.isShiftKeyDown() || p.isSpectator())return;
        var key=ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if(key==null)return;
        int stage=switch(key.toString()){case "tnc:mana_crystal_3"->3;case "tnc:mana_crystal_5"->5;default->0;};
        if(stage==0)return;
        String message=missing(p,stage);
        if(AdventureService.profile(p).rank()<stage-1)message="先向艾琳申请对应职称。";
        if(message.isEmpty()){
            var a=entry(p,"study_"+stage);
            if(a==null)message="研习记录未加载，已保留水晶。";
            else if(p.getAdvancements().award(a,"done")){
                if(!p.isCreative())event.getItemStack().shrink(1);
                message="研习完成。请到书库按亲和力选修术式。";
            }else message="已完成此次研习，水晶已保留。";
        }
        p.displayClientMessage(Component.literal(message),false);
    }
}
