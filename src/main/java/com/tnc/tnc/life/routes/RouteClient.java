package com.tnc.tnc.life.routes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class RouteClient {
    @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){e.enqueueWork(()->{RouteContent.PLANTS.values().forEach(b->net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(b.get(),net.minecraft.client.renderer.RenderType.cutout()));net.minecraft.client.gui.screens.MenuScreens.register(RouteContent.MENU.get(),Screen::new);net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(RouteContent.MANA.get(),net.minecraft.client.renderer.RenderType.translucent());net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(RouteContent.MANA_FLOW.get(),net.minecraft.client.renderer.RenderType.translucent());});}
    @SubscribeEvent public static void models(net.minecraftforge.client.event.ModelEvent.RegisterAdditional e){
        for(String part:java.util.List.of("jaw_crusher_head","thermal_pitcher_lid","hand_mill_rotor","pulse_ram","gauge_needle","briar_north","briar_south","rock_vine_head","rock_vine_auger","sun_orb","sun_halo","realm_coupler","realm_top","relief_wheel","crown_flower","lure_pitcher_jaw","shell_nut_body","spore_thorax","spore_head","spore_left","spore_right","spore_belly","spore_cap","spore_tripod_a","spore_tripod_b"))
            e.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","block/"+part));
        for(String part:java.util.List.of("blade","stock"))e.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","block/mana_sawmill_"+part));
        for(String id:java.util.List.of("mana_mirror","star_mirror","dimensional_mana_prism"))for(String part:java.util.List.of("base","head"))e.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","block/"+id+"_"+part));}
    @SubscribeEvent public static void layers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions e){e.registerLayerDefinition(RouteMechModel.LAYER,RouteMechModel::layer);}
    @SubscribeEvent public static void renderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e){e.registerEntityRenderer(SporeCarrier.TYPE.get(),SporeRenderer::new);e.registerBlockEntityRenderer(RouteContent.VINE_CARGO.get(),VineRailRenderer::new);e.registerBlockEntityRenderer(RouteContent.NODE_ENTITY.get(),RouteNodeRenderer::new);e.registerBlockEntityRenderer(RouteContent.PLANT_ENTITY.get(),RoutePlantRenderer::new);}
    public static final class Screen extends com.tnc.tnc.client.ui.ArcaneContainerScreen<RouteMenu> {
        private int held=-1, frozen;
        private boolean overSeal(double x,double y){
            return menu.kind()==RouteKind.DIGEST&&x>=leftPos+16&&x<leftPos+180&&y>=topPos+102&&y<topPos+120;
        }
        private void cancel(){
            if(held>=0){held=-1;minecraft.gameMode.handleInventoryButtonClick(menu.containerId,4);}
        }
        @Override public boolean mouseClicked(double x,double y,int b){
            if(b==0&&overSeal(x,y)&&menu.offer()>=0&&menu.getCarried().isEmpty()){
                frozen=menu.offer();held=0;pulse();return true;
            }
            return super.mouseClicked(x,y,b);
        }
        @Override public boolean mouseReleased(double x,double y,int b){
            if(b==0&&held>=0){cancel();return true;}
            return super.mouseReleased(x,y,b);
        }
        private void pulse(){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,frozen==0?1:frozen==1200?2:3);}
        @Override protected void containerTick(){
            super.containerTick();
            if(held<0)return;
            if(menu.offer()!=frozen||org.lwjgl.glfw.GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(),0)!=1){cancel();return;}
            if(++held%4==0&&held<=60)pulse();
        }
        public Screen(RouteMenu menu,net.minecraft.world.entity.player.Inventory inv,net.minecraft.network.chat.Component title){super(menu,inv,title);imageWidth=196;imageHeight=223;inventoryLabelY=126;titleLabelX=12;}
        @Override protected void init(){super.init();if(menu.kind()!=RouteKind.DIGEST&&menu.kind().capacity>0&&menu.kind()!=RouteKind.PHASE_SHIFTER&&menu.kind()!=RouteKind.NURTURE)addRenderableWidget(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("注入5秒 · 5M/秒"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)).bounds(leftPos+18,topPos+102,160,16).build());}
        @Override protected void renderBg(net.minecraft.client.gui.GuiGraphics g,float pt,int mx,int my){com.tnc.tnc.client.ui.ArcaneGui.frame(g,leftPos-3,topPos-3,202,229);
            g.fill(leftPos+18,topPos+29,leftPos+178,topPos+34,0xff202a32);g.fill(leftPos+18,topPos+29,leftPos+18+(int)(160L*menu.value(0)/Math.max(1,menu.value(1))),topPos+34,0xff62cebb);
            for(var s:menu.slots){com.tnc.tnc.client.ui.ArcaneGui.slot(g,leftPos+s.x,topPos+s.y);if(menu.kind()==RouteKind.CHARGER&&s.index>=1&&s.index<=5)g.fill(leftPos+s.x,topPos+s.y,leftPos+s.x+16,topPos+s.y+16,0x99101821);}}
        @Override protected void renderLabels(net.minecraft.client.gui.GuiGraphics g,int mx,int my){g.drawString(font,title,12,8,0xfff0f4df,false);String amount=menu.value(0)+" / "+menu.value(1)+" 魔力";float fit=Math.min(1,160f/Math.max(1,font.width(amount)));g.pose().pushPose();g.pose().translate(18,37,0);g.pose().scale(fit,fit,1);g.drawString(font,amount,0,0,0xffa4ceca,false);g.pose().popPose();if(minecraft.level!=null&&minecraft.level.getBlockEntity(menu.pos) instanceof RouteNodeEntity be)g.drawString(font,font.plainSubstrByWidth(be.status,164),18,48,0xffa4ceca,false);if(menu.kind()==RouteKind.DIGEST){
                g.drawString(font,"反刍囊 · 取回即可撤销",17,87,0xffa4ceca,false);
                g.drawString(font,"陶釉",127,87,0xffffdb90,false);
                int quote=menu.offer();
                boolean hover=overSeal(mx,my);
                if(!hover&&held>=0)cancel();
                g.fill(16,102,180,120,hover?0xff395c51:0xff243d38);
                g.fill(16,118,16+Math.max(0,Math.min(held,40))*164/40,120,0xfff2ca77);
                String label=quote<0?"星核缓释 · 余 "+(-quote)+" 秒":quote==0?"长按改装 · 遗骸消化室":"长按献星 ×1 · "+quote+" M";
                g.drawCenteredString(font,label,98,107,0xffffdb90);
                if(hover&&quote>=0){
                    var lines=font.split(net.minecraft.network.chat.Component.literal(quote==0?
                        "消耗共鸣凝胶、雾布、折叶膜各一，曜纹金两锭。改装后可献祭多余的凋灵之星。":
                        "凋灵之星可制作信标。长按两秒消耗一颗，背包至少留一颗。每天首颗 1200 M，其后 300 M，缓释 150 秒。满池暂停，拆除损失余量。"),140);
                    g.renderTooltip(font,lines,mx-leftPos,my-topPos);
                }
                g.drawString(font,"背包",17,126,0xffa4ceca,false);
                return;
            }
            g.drawString(font,menu.kind()==RouteKind.CHARGER?"充能":"输入",20,79,0xffa4ceca,false);g.drawString(font,menu.kind()==RouteKind.CHARGER?"仅左一格":"成品",108,78,0xffa4ceca,false);g.drawString(font,menu.kind()==RouteKind.CHARGER?"":"辅助",150,78,0xffa4ceca,false);
            if(menu.kind()==RouteKind.PULSE_PRESS){
                int origin=Math.min(600,menu.offer());
                g.drawString(font,"兽息 "+origin+" / 600",18,94,0xfff3c777,false);
                g.fill(18,106,178,111,0xff172026);
                g.fill(18,106,18+160*origin/600,111,origin==600?0xff63e6cc:0xffde9144);
                g.drawString(font,"背包",17,126,0xffa4ceca,false);
                return;
            }
            g.drawString(font,"网络流入 "+menu.value(2)+" · 流出 "+menu.value(3)+" /秒",18,89,0xffa4ceca,false);g.drawString(font,"背包",17,126,0xffa4ceca,false);}

    }
}
