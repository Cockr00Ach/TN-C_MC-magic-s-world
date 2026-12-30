package com.tnc.tnc.library;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="tnc")
public final class LibraryStudy {
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void read(ElementBookOpenedEvent event) {
        var p=event.player;
        if (!p.level().dimension().equals(AstralHall.KEY)) return;
        var a=p.server.getAdvancements().getAdvancement(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","ftb_origin/read_element"));
        if(a!=null)p.getAdvancements().award(a,"read");
    }
}
