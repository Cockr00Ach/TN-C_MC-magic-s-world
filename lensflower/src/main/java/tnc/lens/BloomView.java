package tnc.lens;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class BloomView {
    static ClientLevel world;
    static BlockPos flower;
    static TextureTarget frame;
    static long last;
    static final int W=256,H=144;
    static boolean drawing;
    @SubscribeEvent public static void switchFlower(Lens.Signal e){
        if(e.level!=Minecraft.getInstance().level)return;
        if(e.toggle&&e.pos.equals(flower)){clear();return;}
        flower=e.pos;world=(ClientLevel)e.level;last=0;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){clear();}
    static void clear(){
        world=null;flower=null;
        if(frame!=null){frame.destroyBuffers();frame=null;}
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(flower==null||drawing)return;
        if(mc.level!=world||mc.player==null||!world.hasChunkAt(flower)||!world.getBlockState(flower).is(Lens.FLOWER.get())
            ||mc.player.distanceToSqr(Vec3.atCenterOf(flower))>64*64){clear();return;}
        if(mc.options.hideGui||mc.screen!=null)return;
        var g=event.getGuiGraphics();g.flush();
        long now=System.nanoTime();
        if(frame==null||last==0||now-last>125_000_000L){
            drawing=true;
            try{capture(mc,event.getPartialTick());last=now;}
            catch(RuntimeException ex){com.mojang.logging.LogUtils.getLogger().error("Memory bloom capture paused",ex);clear();return;}
            finally{drawing=false;}
        }
        int x=8,y=8,w=Math.min(160,g.guiWidth()/3),h=w*9/16;
        g.fill(x-3,y-3,x+w+3,y+h+3,0xdd112722);
        g.fill(x-1,y-1,x+w+1,y+h+1,0xffc4ae68);g.flush();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0,frame.getColorTextureId());
        RenderSystem.setShaderColor(1,1,1,1);
        var buf=Tesselator.getInstance().getBuilder();var m=g.pose().last().pose();
        buf.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX);
        buf.vertex(m,x,y+h,0).uv(0,0).endVertex();buf.vertex(m,x+w,y+h,0).uv(1,0).endVertex();
        buf.vertex(m,x+w,y,0).uv(1,1).endVertex();buf.vertex(m,x,y,0).uv(0,1).endVertex();
        BufferUploader.drawWithShader(buf.end());
        g.fill(x+4,y+4,x+8,y+8,0xff84ffc6);
    }
    static final MultiBufferSource.BufferSource buffers=MultiBufferSource.immediate(new BufferBuilder(512*1024));
    static void capture(Minecraft mc,float partial){
        Direction dir=world.getBlockState(flower).getValue(Lens.Flower.FACE);
        Vec3 forward=Vec3.atLowerCornerOf(dir.getNormal());
        Vec3 eye=Vec3.atBottomCenterOf(flower).add(0,.78,0).add(forward.scale(.26));
        Vec3 sky=world.getSkyColor(eye,partial);
        var old=new Matrix4f(RenderSystem.getProjectionMatrix());
        var sort=RenderSystem.getVertexSorting();
        var mv=RenderSystem.getModelViewStack();mv.pushPose();
        try{
            if(frame==null)frame=new TextureTarget(W,H,true,Minecraft.ON_OSX);
            frame.setClearColor((float)sky.x,(float)sky.y,(float)sky.z,1);
            frame.clear(Minecraft.ON_OSX);frame.bindWrite(true);
            mv.setIdentity();RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(new Matrix4f().perspective((float)Math.toRadians(54),W/(float)H,.04f,32),VertexSorting.DISTANCE_TO_ORIGIN);
            RenderSystem.enableDepthTest();RenderSystem.depthMask(true);
            RenderSystem.setShaderColor(1,1,1,1);
            PoseStack pose=new PoseStack();
            pose.mulPose(Axis.YP.rotationDegrees(dir.toYRot()+180));
            var dispatcher=mc.getBlockRenderer();
            var right=dir.getClockWise();
            BlockPos.MutableBlockPos at=new BlockPos.MutableBlockPos();
            for(int z=0;z<=18;z++){
                int width=z+1,height=z/2+2;
                for(int u=-width;u<=width;u++)for(int v=-height;v<=height;v++){
                    at.set(flower.getX()+dir.getStepX()*z+right.getStepX()*u,flower.getY()+v,flower.getZ()+dir.getStepZ()*z+right.getStepZ()*u);
                    if(at.equals(flower)||!world.hasChunkAt(at))continue;
                    var state=world.getBlockState(at);
                    if(state.isAir())continue;
                    if(state.isSolidRender(world,at)&&z>0&&world.getBlockState(at.relative(dir.getOpposite())).isSolidRender(world,at.relative(dir.getOpposite()))
                        &&world.getBlockState(at.relative(v<0?Direction.UP:Direction.DOWN)).isSolidRender(world,at.relative(v<0?Direction.UP:Direction.DOWN))
                        &&world.getBlockState(at.relative(u<0?right:right.getOpposite())).isSolidRender(world,at.relative(u<0?right:right.getOpposite())))continue;
                    if(state.getBlock() instanceof LiquidBlock)state=state.is(Blocks.WATER)?Blocks.BLUE_STAINED_GLASS.defaultBlockState():Blocks.MAGMA_BLOCK.defaultBlockState();
                    if(state.getRenderShape()!=RenderShape.MODEL)continue;
                    pose.pushPose();pose.translate(at.getX()-eye.x,at.getY()-eye.y,at.getZ()-eye.z);
                    dispatcher.renderSingleBlock(state,pose,buffers,LevelRenderer.getLightColor(world,at),OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                }
            }
            buffers.endBatch();
            int remaining=32;
            var entities=mc.getEntityRenderDispatcher();
            for(Entity e:world.getEntities((Entity)null,new AABB(eye,eye.add(forward.scale(18))).inflate(18,11,18),x->x instanceof LivingEntity&&!x.isSpectator()&&!x.isInvisibleTo(mc.player))){
                Vec3 d=e.getPosition(partial).subtract(eye);double z=forward.dot(d);
                if(z<=0||z>18||Math.abs(d.x*right.getStepX()+d.z*right.getStepZ())>z+1||Math.abs(d.y)>z*.55+3)continue;
                if(world.clip(new net.minecraft.world.level.ClipContext(eye,e.getEyePosition(),net.minecraft.world.level.ClipContext.Block.VISUAL,net.minecraft.world.level.ClipContext.Fluid.NONE,e)).getType()!=HitResult.Type.MISS)continue;
                entities.render(e,d.x,d.y,d.z,Mth.rotLerp(partial,e.yRotO,e.getYRot()),partial,pose,buffers,entities.getPackedLightCoords(e,partial));
                if(--remaining==0)break;
            }
            buffers.endBatch();
        }finally{
            mv.popPose();RenderSystem.applyModelViewMatrix();RenderSystem.setProjectionMatrix(old,sort);
            mc.getMainRenderTarget().bindWrite(true);RenderSystem.setShaderColor(1,1,1,1);
            RenderSystem.disableDepthTest();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        }
    }
}
