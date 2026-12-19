package com.tnc.tnc.mount.client;

import com.tnc.tnc.mount.VoyageMount;
import com.tnc.tnc.mount.LandMount;
import com.tnc.tnc.mount.VoyageInput;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class VoyageKeys {
    private static final KeyMapping DOWN=new KeyMapping("key.tnc.voyage_down",GLFW.GLFW_KEY_DOWN,"key.categories.tnc_voyage");
    private static final KeyMapping ABILITY=new KeyMapping("key.tnc.voyage_ability",GLFW.GLFW_KEY_UP,"key.categories.tnc_voyage");
    private static int id=-1,prior=-1;
    @Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){
            event.register(DOWN);event.register(ABILITY);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        var player=mc.player;
        if(player==null||!(player.getVehicle() instanceof LandMount m)||m.getControllingPassenger()!=player){
            prior=id=-1;
            return;
        }
        var o=mc.options;
        int mask=mc.screen!=null||!mc.isWindowActive()?0:(o.keyUp.isDown()?1:0)|(o.keyDown.isDown()?2:0)
            |(o.keyLeft.isDown()?4:0)|(o.keyRight.isDown()?8:0)|(o.keyJump.isDown()?16:0)
            |(DOWN.isDown()?32:0)|(ABILITY.isDown()?64:0);
        boolean voyage = m instanceof VoyageMount;
        if (!voyage) mask &= 32 | 64;
        if(id!=m.getId()||prior!=mask||((voyage||mask!=0)&&player.tickCount%3==0)){
            id=m.getId();prior=mask;VoyageInput.send(id,mask);
        }
    }
    private VoyageKeys(){}
}
