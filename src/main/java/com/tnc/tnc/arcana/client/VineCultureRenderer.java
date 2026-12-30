package com.tnc.tnc.arcana.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.arcana.VineCulture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import java.util.*;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="tnc",value=net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class VineCultureRenderer {
    private static final Map<Player,VineCulture.Swing> active=new WeakHashMap<>();
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null){active.clear();return;}
        if(mc.isPaused())return;
        active.keySet().removeIf(p->p.level()!=mc.level||p.isRemoved()||!(p.getUseItem().getItem() instanceof VineCulture.Tendril));
        for(var p:mc.level.players()){
            if(!(p.getUseItem().getItem() instanceof VineCulture.Tendril))continue;
            active.computeIfAbsent(p,k->new VineCulture.Swing()).advance(p,Math.max(0,p.getTicksUsingItem()-1));
        }
    }
    private static final net.minecraft.client.renderer.RenderType STEM=net.minecraft.client.renderer.RenderType.entityCutoutNoCull(
        net.minecraft.resources.ResourceLocation.parse("minecraft:textures/block/white_concrete.png"));
    @SubscribeEvent public static void draw(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||(active.isEmpty()&&BloomView.swings().isEmpty()))return;
        var mc=Minecraft.getInstance();
        var buffers=mc.renderBuffers().bufferSource();
        var b=buffers.getBuffer(STEM);
        var m=e.getPoseStack().last().pose();
        var cam=e.getCamera();var eye=cam.getPosition();
        try{
            for(var group:List.of(active.entrySet(),BloomView.entries()))for(var entry:group){
                Player player=entry.getKey();
                com.tnc.tnc.arcana.VineLash s=entry.getValue();
                if(s.age==0||s.points[0]==null||!player.isAlive()||player.isInvisibleTo(mc.player))continue;
                int key=com.tnc.tnc.arcana.BloomBreed.kind(player.getMainHandItem());
                Vec3 grip=null,forward=null;
                if(player==mc.player&&mc.options.getCameraType().isFirstPerson()){
                    double side=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?-1:1;
                    if(player.isUsingItem()&&player.getUsedItemHand()==net.minecraft.world.InteractionHand.OFF_HAND)side=-side;
                    forward=new Vec3(cam.getLookVector());
                    grip=forward.scale(.67).add(new Vec3(cam.getLeftVector()).scale(side*.31))
                         .add(new Vec3(cam.getUpVector()).scale(-.196));
                }
                drawStem(b,m,s,eye,e.getPartialTick(),key==40,grip,forward);
                // Expose fast sub-tick motion without drawing an extra damaging cord.
                if(s.age>=4&&s.age<=12){
                    float now=e.getPartialTick();
                    for(int j=0;j<5;j++){
                        float before=Math.max(0,now-.115f);
                        Vec3 a=s.sample(s.points.length-1,now).subtract(eye),c=s.sample(s.points.length-1,before).subtract(eye);
                        var edge=c.subtract(a).cross(a).normalize().scale(.034-j*.005);
                        if(edge.lengthSqr()>1e-7)quad(b,m,a.add(edge),a.subtract(edge),c.subtract(edge),c.add(edge),s.red?0xff9552:0xc0ff85);
                        now=before;if(now<=0)break;
                    }
                }
            }
        }finally{buffers.endBatch(STEM);}
    }
    private static final int[] LEAF={0x174342,0x35966a,0x84ce71,0x488447,0x255344,0x142b32};
    private static final int[] BRIAR={0x462138,0x923349,0xe3764f,0xb44038,0x6e293e,0x341d31};
    private static final int[] FLARE={0x8e172e,0xf44022,0xffd078,0xff782d,0xb42a27,0x6a1734};
    // Transport the cross section along the centreline. Adjacent segments share the exact same ring.
    private static void drawStem(VertexConsumer b,Matrix4f m,com.tnc.tnc.arcana.VineLash lash,Vec3 eye,float u,boolean thorn,Vec3 grip,Vec3 forward){
        int n=lash.points.length; boolean rage=lash.red;
        var pts=new Vec3[n];int count=0;
        for(int i=0;i<n;i++){
            Vec3 v=lash.sample(i,u).subtract(eye);
            if(grip!=null&&i<10){
                // Keep the short rigid ferrule ahead of the near plane, then ease into the simulated centreline.
                double f=Math.max(0,(i-4)/6.);
                v=grip.add(forward.scale(.109*i)).lerp(v,f*f*(3-2*f));
            }
            if(count==0||pts[count-1].distanceToSqr(v)>.000025)pts[count++]=v;
        }
        if(count<2)return;
        int[] col=rage?FLARE:thorn?BRIAR:LEAF;
        var ring=new Vec3[6];var last=new Vec3[6];
        var normal=new Vec3(0,1,0);
        double growth=Math.min(1,pts[count-1].distanceTo(pts[0])*.42);
        for(int i=0;i<count;i++){
            var pos=pts[i];
            var axis=pts[Math.min(i+1,count-1)].subtract(pts[Math.max(i-1,0)]).normalize();
            if(axis.lengthSqr()<.1)axis=new Vec3(0,0,1);
            var binormal=axis.cross(normal);
            if(binormal.lengthSqr()<.0001)binormal=axis.cross(Math.abs(axis.x)<.8?new Vec3(1,0,0):new Vec3(0,0,1));
            binormal=binormal.normalize();normal=binormal.cross(axis).normalize();
            double rad=(.079-.039*i/(n-1))*(i%12==0?1.26:1)*(rage?1.22:1);
            if(i==count-2)rad=.083;if(i==count-1)rad=.016;
            for(int j=0;j<6;j++){
                double theta=j*Math.PI/3+i*.16;
                ring[j]=pos.add(normal.scale(Math.cos(theta)*rad)).add(binormal.scale(Math.sin(theta)*rad));
            }
            if(i>0){
                for(int j=0;j<6;j++){
                    int k=(j+1)%6;
                    int c=i>=count-2?0xffdf75:i%5==0&&j==2?0xffcd78:col[j];
                    quad(b,m,last[j],last[k],ring[k],ring[j],c);
                }
                if(i>=3&&i<count-1&&(i%9==0||i>=count-3)){
                    double turn=i*2.4;
                    var dir=normal.scale(Math.cos(turn)).add(binormal.scale(Math.sin(turn)));
                    var side=axis.cross(dir);
                    double len=growth*(i>=count-4?.25:.18);
                    var tip=pos.add(dir.scale(len)).add(axis.scale(thorn?-.12:.16));
                    var root=pos.subtract(axis.scale(.08));
                    var keel=root.lerp(tip,.48).add(dir.scale(.045));
                    var w=side.scale(len*(thorn?.21:.39));
                    var l=keel.add(w);var r=keel.subtract(w);
                    var mid=keel.add(axis.scale(.055));
                    quad(b,m,root,l,tip,mid,thorn?0xffc573:0x91cf66);
                    quad(b,m,root,mid,tip,r,thorn?0xcd673b:0x318261);
                    quad(b,m,root,r,tip,l,thorn?0x69263d:0x153e36);
                }
            }
            var tmp=last;last=ring;ring=tmp;
        }
    }
    private static void quad(VertexConsumer b,Matrix4f m,Vec3 p,Vec3 q,Vec3 r,Vec3 s,int color){
        vertex(b,m,p,color);vertex(b,m,q,color);vertex(b,m,r,color);vertex(b,m,s,color);
    }
    private static void vertex(VertexConsumer b,Matrix4f m,Vec3 p,int c){
        b.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(c>>16,(c>>8)&255,c&255,255).uv(.5f,.5f).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(15728880).normal(0,1,0).endVertex();
    }
}
