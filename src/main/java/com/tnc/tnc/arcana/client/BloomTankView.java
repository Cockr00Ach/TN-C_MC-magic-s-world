package com.tnc.tnc.arcana.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.arcana.*;
import com.tnc.tnc.life.botanical.client.BotanicalPlantRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class BloomTankView implements BlockEntityRenderer<BloomVat.Tank> {
    @SubscribeEvent public static void setup(EntityRenderersEvent.RegisterRenderers e){
        e.registerBlockEntityRenderer(BloomVat.type,c->new BloomTankView());
    }
    static final net.minecraft.client.KeyMapping root=new net.minecraft.client.KeyMapping("魔植 · 扎根 / 终花",org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN,"Origin Miracle");
    static final net.minecraft.client.KeyMapping cast=new net.minecraft.client.KeyMapping("魔植 · 副手开花",org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN,"Origin Miracle");
    @SubscribeEvent public static void keys(net.minecraftforge.client.event.RegisterKeyMappingsEvent e){e.register(cast);e.register(root);}
    @SubscribeEvent public static void whips(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){
        e.enqueueWork(()->{
            for(var plant:GardenSeeds.ALL)
                net.minecraft.client.renderer.item.ItemProperties.register(ArcanaContent.item(plant.id()),ResourceLocation.parse("tnc:strain"),
                    (s,w,p,n)->Math.max(0,BloomBreed.kind(s))/100f);
            for(String id:new String[]{"binding_vine",BloomTrial.WHIP})
                net.minecraft.client.renderer.item.ItemProperties.register(ArcanaContent.item(id),ResourceLocation.parse("tnc:unfurled"),
                    (stack,world,holder,seed)->BloomView.unfurled(holder,stack)?1f:0f);
        });
    }
    @Override public int getViewDistance(){return 48;}
    @Override public void render(BloomVat.Tank t,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(t.getLevel()==null)return;
        var mc=Minecraft.getInstance();
        if(t.liquid>0){
            pose.pushPose();
            pose.translate(-.677,1.015,-.677);
            pose.scale(2.354f,2.94f*Math.min(1,t.liquid/3000f),2.354f);
            mc.getBlockRenderer().renderSingleBlock(Blocks.CYAN_STAINED_GLASS.defaultBlockState(),pose,buffers,15728880,overlay);
            pose.popPose();
        }
        if(t.crop<0)return;
        double time=t.getLevel().getGameTime()+partial;
        if(mc.player!=null&&mc.player.distanceToSqr(t.getBlockPos().getCenter())<256&&!mc.isPaused()&&t.getLevel().getGameTime()%6==0&&t.lastBubble!=t.getLevel().getGameTime()){
            t.lastBubble=t.getLevel().getGameTime();
            var center=t.getBlockPos().getCenter();
            t.getLevel().addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,center.x+.84*Math.cos(time*.67),center.y+.65,center.z+.84*Math.sin(time*.67),0,.035,0);
        }
        // Display a deterministic mature specimen without exposing the server's escrow NBT.
        if(t.seconds*10>=t.duration*9&&!t.label.equals("刺激分芽")){
            int k=t.label.startsWith("吞")?86:java.util.Arrays.asList(BloomMap.names).indexOf(t.label);
            if(k<0)k=t.crop;
            var specimen=new net.minecraft.world.item.ItemStack(ArcanaContent.item(k==40?"frenzy_vine":BloomMap.ids[BloomMap.carrier[k]]));
            if(k>=20&&k!=40)specimen.getOrCreateTag().putInt("Hybrid",k);
            pose.pushPose();
            pose.translate(.5,2.55+.06*Math.sin(time*.08),.5);
            pose.mulPose(Axis.YP.rotationDegrees((float)(time%360)));
            pose.scale(1.2f,1.2f,1.2f);
            mc.getItemRenderer().renderStatic(specimen,net.minecraft.world.item.ItemDisplayContext.FIXED,15728880,overlay,pose,buffers,t.getLevel(),0);
            pose.popPose();
            return;
        }
        var block=ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse("tnc:"+GardenSeeds.ALL[t.crop].block()));
        if(block==null)return;
        var state=block.defaultBlockState();
        int progress=t.seconds*90/t.duration;int stage=progress<23?0:progress<54?1:progress<81?2:3;
        for(var key:state.getProperties())if(key instanceof IntegerProperty age&&key.getName().equals("age"))
            state=state.setValue(age,(age.getPossibleValues().size()-1)*stage/3);
        float scale=1.02f+.008f*progress;
        pose.pushPose();pose.translate(.5,1.03,.5);
        pose.mulPose(Axis.YP.rotationDegrees(15+(float)Math.sin((t.getLevel().getGameTime()+partial)*.035)*6));
        pose.scale(scale,scale,scale);pose.translate(-.5,0,-.5);
        BotanicalPlantRenderer.drawPlant(state,pose,buffers,15728880);
        pose.popPose();
    }
}