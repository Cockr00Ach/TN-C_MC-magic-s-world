package com.tnc.tnc.titles;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import java.util.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class TitleClient {
    private static final KeyMapping OPEN=new KeyMapping("key.tnc.titles",InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_SEMICOLON,"key.categories.misc");
    private record Plate(Component text,TitleStyle style){}
    private static final Map<UUID,Plate> NAMES=new HashMap<>();
    private static final ResourceLocation BRUSH=ResourceLocation.parse("tnc:chant_brush");

    static Component lettering(String label,TitleStyle style) {
        Style face=Style.EMPTY.withBold(style.has(TitleStyle.BOLD)).withItalic(style.has(TitleStyle.ITALIC));
        if(style.has(TitleStyle.BRUSH)) face=face.withFont(BRUSH);
        return Component.literal(style.left()).append(Component.literal(label).setStyle(face)).append(style.right());
    }

    static int backdrop(TitleStyle style) {
        if (!style.has(TitleStyle.PLATE)) return 0;
        int c=style.rgb();
        return ((c>>16)*3+((c>>8)&255)*6+(c&255))<1100 ? 0xcff6e4bf : 0x99111d27;
    }

    @Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(OPEN);}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        while(OPEN.consumeClick())if(mc.player!=null&&mc.screen==null)TitleNet.request("open","");
    }
    static void view(net.minecraft.nbt.CompoundTag n){
        var mc=Minecraft.getInstance();
        if(mc.player==null||n==null)return;
        if(mc.screen instanceof TitleScreen s)s.update(n);
        else if(mc.screen==null&&n.getBoolean("open"))mc.setScreen(new TitleScreen(n));
    }
    static void name(UUID player,String id,String passive,long bits){
        var self=Minecraft.getInstance().player;
        if(self!=null&&player.equals(self.getUUID()))self.getPersistentData().putString("tnc.clientPassive",passive);
        var t=Title.of(id);
        if(t==null) NAMES.remove(player);
        else {
            TitleStyle style=TitleStyle.resolve(t,bits);
            NAMES.put(player,new Plate(lettering(t.label,style),style));
        }
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){NAMES.clear();}

    @SubscribeEvent public static void render(RenderPlayerEvent.Post e){
        var p=e.getEntity();
        var title=NAMES.get(p.getUUID());
        var mc=Minecraft.getInstance();
        if(title==null||mc.player==null||!Minecraft.renderNames()||p.isInvisibleTo(mc.player)
            ||p.isDiscrete()||p.isSpectator()||p.distanceToSqr(mc.player)>48*48)return;
        if(p==mc.player && mc.options.getCameraType().isFirstPerson())return;
        var team=p.getTeam();
        if(team!=null){
            boolean same=team.isAlliedTo(mc.player.getTeam());
            switch(team.getNameTagVisibility()){
                case NEVER -> {return;}
                case HIDE_FOR_OTHER_TEAMS -> {if(!same)return;}
                case HIDE_FOR_OWN_TEAM -> {if(same)return;}
                default -> {}
            }
        }
        var stack=e.getPoseStack();
        stack.pushPose();
        var style=title.style();
        float scale=0.023f*style.percent()/100f;
        // Anchor the baseline so larger lettering grows away from the vanilla name tag.
        stack.translate(0,p.getBbHeight()+0.82+(scale-0.023f)*mc.font.lineHeight,0);
        stack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        stack.scale(-scale,-scale,scale);
        Component text=title.text();
        mc.font.drawInBatch(text,-mc.font.width(text)/2f,0,0xff000000|style.rgb(),style.has(TitleStyle.SHADOW),
            stack.last().pose(),e.getMultiBufferSource(),Font.DisplayMode.NORMAL,backdrop(style),LightTexture.FULL_BRIGHT);
        stack.popPose();
    }
}
