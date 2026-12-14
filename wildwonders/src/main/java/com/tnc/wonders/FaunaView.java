package com.tnc.wonders;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tncwonders",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public class FaunaView extends EntityRenderer<Wildling>{
 FaunaView(EntityRendererProvider.Context ctx){super(ctx);}
 static ResourceLocation key(Fauna k,int i){return ResourceLocation.fromNamespaceAndPath("tncwonders","block/fauna/"+k.id+"_"+i);}
 @SubscribeEvent public static void models(ModelEvent.RegisterAdditional e){for(var k:Fauna.values())for(int i=0;i<4;i++)e.register(key(k,i));}
 @SubscribeEvent public static void init(EntityRenderersEvent.RegisterRenderers e){e.registerEntityRenderer(ShellDeck.TYPE.get(),net.minecraft.client.renderer.entity.NoopRenderer::new);for(var k:Fauna.values())e.registerEntityRenderer(k.type.get(),FaunaView::new);}
 public ResourceLocation getTextureLocation(Wildling m){return TextureAtlas.LOCATION_BLOCKS;}
 public void render(Wildling m,float yaw,float dt,PoseStack pose,MultiBufferSource out,int light){
  var k=m.kind;boolean special=m.getEntityData().get(Wildling.SHOW)!=0;
  boolean moving=m.walkAnimation.speed(dt)>.02||m.getDeltaMovement().lengthSqr()>.001||k.swimming()||k.flying()&&k!=Fauna.STALACTITE_BAT;
  float t=m.tickCount+dt;int frame=k==Fauna.STALACTITE_BAT?(special?1+((int)t/4)%2:3):special?3:moving?1+((int)t/(k.giant()?14:5))%2:0;
  var mc=Minecraft.getInstance();var baked=mc.getModelManager().getModel(key(k,frame));
  boolean sight=com.tnc.tnc.mana.sight.client.ManaSightClient.enabled();
  int copies=k==Fauna.MIRAGE_FOX&&special&&!sight?4:1;
  for(int i=0;i<copies;i++){pose.pushPose();
   if(i>0){double a=i*2.094,r=1.6+1.2*Math.sin(t*.08);pose.translate(Math.cos(a)*r,0,Math.sin(a)*r);}
   pose.mulPose(Axis.YP.rotationDegrees(180-yaw+i*75));float scale=k.length;
   if(k==Fauna.CLOUD_SHEEP&&special)scale*=1.32f;
   if(k==Fauna.ISLAND_WHALE)pose.translate(0,-.26*scale,0);pose.scale(scale,scale,scale);pose.translate(-.5,moving&&k!=Fauna.OASIS_TURTLE?.012*Math.sin(t*.23):0,-.5);
   mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),out.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)),null,baked,1,1,1,light,OverlayTexture.NO_OVERLAY);
   pose.popPose();}
  super.render(m,yaw,dt,pose,out,light);
 }
}
