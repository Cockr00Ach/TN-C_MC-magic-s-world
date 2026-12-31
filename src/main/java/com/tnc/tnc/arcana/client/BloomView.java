package com.tnc.tnc.arcana.client;

import com.tnc.tnc.arcana.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class BloomView {
    private static final Map<Player,VineLash> active=new WeakHashMap<>();
    private record Raise(int start,int kind){}
    private static final Map<Player,Raise> lifts=new WeakHashMap<>(),casts=new WeakHashMap<>();
    static BloomMotion motion(Player p,int k,float partial){
        int off=BloomLink.column(k);
        Raise r=(off>=0?casts:lifts).get(p);
        if(r==null||r.kind!=k)return BloomMotion.at(-1,0);
        float t=p.tickCount-r.start+partial;
        if(off==2){
            if(k==77)t=t<20?t:t-20;
            if(t>=6&&(k==57||k==77))return BloomMotion.at(-1,0);
        }
        return BloomMotion.at(off>=0?off+5:BloomLink.row(k),t);
    }
    public static void raise(int id,int kind){
        var world=Minecraft.getInstance().level;
        if(world!=null&&world.getEntity(id) instanceof Player p)(BloomLink.column(kind)>=0?casts:lifts).put(p,new Raise(p.tickCount,kind));
    }
    static float progress(Player p,int k,float partial){
        Raise lift=lifts.get(p);
        if(lift==null||lift.kind!=k)return 2;
        return (p.tickCount-lift.start+partial)/BloomPower.windup(k);
    }
    private static void trail(Player p,Raise action,boolean off){
        var mc=Minecraft.getInstance();
        if(mc.player==null||p.isInvisibleTo(mc.player)||p.distanceToSqr(mc.player)>1024)return;
        int t=p.tickCount-action.start,k=action.kind;
        int family=off?5+BloomLink.column(k):BloomLink.row(k);
        if(t<0||t>12||family<=0||family==2||family==3||family==7)return;
        var dir=p.getLookAngle();
        double side=(p.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT)!=off?1:-1;
        var right=net.minecraft.world.phys.Vec3.directionFromRotation(0,p.getYRot()+90).scale(side);
        var up=right.cross(dir).scale(side);
        var eye=p.getEyePosition().add(up.scale(-.19));
        var random=p.level().getRandom();
        for(int i=0;i<5;i++){
            double u=t+i*.2,theta=(i+t*5)*Math.PI/8;
            net.minecraft.world.phys.Vec3 pos;
            net.minecraft.core.particles.SimpleParticleType kind;
            switch(family){
                case 1->{
                    if(t>4)return;
                    double a=(i-2)*.51;
                    double gap=.09+.46*Math.max(0,1-u/3);
                    var mid=eye.add(dir.scale(1.45+.52*Math.cos(a))).add(right.scale(.47*Math.sin(a)));
                    kind=net.minecraft.core.particles.ParticleTypes.CRIMSON_SPORE;
                    var lower=mid.subtract(up.scale(gap));
                    mc.level.addParticle(kind,lower.x,lower.y,lower.z,0,.025,0);
                    pos=mid.add(up.scale(gap));
                }
                case 4->{
                    if(t>=5)return;
                    double a=1.1-u*.45;
                    pos=eye.add(dir.scale(1.75*Math.cos(a))).add(right.scale(1.75*Math.sin(a))).add(up.scale(a*.48));
                    kind=net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT;
                }
                case 5->{
                    if(t>=6)return;
                    pos=eye.add(right.scale(.43+random.nextDouble()*.15)).add(dir.scale(.8+u*.21)).add(up.scale(.18*Math.sin(theta)));
                    kind=net.minecraft.core.particles.ParticleTypes.SPORE_BLOSSOM_AIR;
                }
                case 6->{
                    if(t>=7)return;
                    pos=eye.add(dir.scale(1.25)).add(right.scale(.45+.52*Math.cos(theta))).add(up.scale(.52*Math.sin(theta)));
                    kind=net.minecraft.core.particles.ParticleTypes.WAX_ON;
                }
                case 8->{
                    if(t>=9||i>1)return;
                    pos=eye.add(dir.scale(.95)).add(right.scale(.53+.34*Math.sin(u))).add(up.scale(.22*Math.cos(u)));
                    kind=net.minecraft.core.particles.ParticleTypes.SNOWFLAKE;
                }
                case 9->{
                    if(t>=8)return;
                    double reach=1+2.2*Math.sin(Math.PI*u/8);
                    pos=eye.add(dir.scale(reach)).add(right.scale(.34+.18*Math.sin(theta))).add(up.scale(.17*Math.cos(theta)));
                    kind=net.minecraft.core.particles.ParticleTypes.COMPOSTER;
                }
                default->{return;}
            }
            if(mc.level.clip(new net.minecraft.world.level.ClipContext(eye,pos,net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,p)).getType()==net.minecraft.world.phys.HitResult.Type.MISS)
                mc.level.addParticle(kind,pos.x,pos.y,pos.z,0,0,0);
        }
    }


    private static int delay;
    public static String gauge="";
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOW) public static void preview(net.minecraftforge.event.entity.player.ItemTooltipEvent e){
        var p=Minecraft.getInstance().player;
        if(p==null)return;
        var s=e.getItemStack();int k=BloomBreed.kind(s);
        if(k<0||BloomMap.foodSlot(k)<2)return;
        var a=BloomMap.foodSlot(k)==2?s:p.getMainHandItem();
        var b=BloomMap.foodSlot(k)==3?s:p.getOffhandItem();
        int id=BloomLink.index(BloomBreed.kind(a),BloomBreed.kind(b));
        if(id<0)return;
        boolean paired=BloomPower.paired(a,b);
        String text="§e"+BloomLink.NAMES[id]+(paired?" · 双芽呼应 6 秒 · 返 6":" · 4 秒");
        e.getToolTip().add(net.minecraft.network.chat.Component.literal(text));
    }
    @SubscribeEvent public static void hand(net.minecraftforge.client.event.RenderHandEvent e){
        var p=Minecraft.getInstance().player;
        if(p==null)return;
        var stack=e.getItemStack();int k=BloomBreed.kind(stack);
        boolean off=e.getHand()==net.minecraft.world.InteractionHand.OFF_HAND;
        if(k<0||(off?BloomLink.column(k)<0:BloomLink.row(k)<0))return;
        if(!BloomPower.hammer(k)){
            var m=motion(p,k,e.getPartialTick());
            float side=(p.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT)!=off?1:-1;
            var pose=e.getPoseStack();
            pose.translate(side*m.yaw()*.0025,m.lift()*.022,-m.forward()*.024);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-m.pitch()*.54f+m.jaw()*.28f));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(m.yaw()*side*.55f));
            return;
        }
        float cd=p.getCooldowns().getCooldownPercent(stack.getItem(),e.getPartialTick());
        if(cd<=0)return;
        var pose=e.getPoseStack();
        if(BloomPower.hammer(k)){
            float u=progress(p,k,e.getPartialTick());
            float lift=u<.7f?Math.min(1,u/.56f):u<1?1-1.55f*(u-.7f)/.3f:-.55f*Math.max(0,1-(u-1)*2.8f);
            pose.translate(0,lift*.17,lift*.13);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(32*lift));

        }
    }
    @SubscribeEvent public static void overlay(net.minecraftforge.client.event.RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        if(mc.player!=null&&!mc.options.hideGui&&mc.screen==null&&!gauge.isBlank()){
            var hud=e.getGuiGraphics();int cx=hud.guiWidth()/2;
            int y=hud.guiHeight()-66;
            for(String line:gauge.split("\n")){
                hud.drawCenteredString(mc.font,line,cx,y,0xffabffd3);
                y-=12;
            }
        }
        if(mc.level==null||mc.player==null||mc.options.hideGui||mc.screen!=null||
            !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)||hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK)return;
        var tank=BloomVat.locate(mc.level,hit.getBlockPos());
        if(tank==null)return;
        var g=e.getGuiGraphics();int x=g.guiWidth()/2,y=g.guiHeight()/2+14;
        String top="共生培养罐  ·  "+tank.liquid+" / 8000 mB";
        String next=tank.liquid<4000?"水桶 + 骨粉 + 海带  ·  需 4 桶起步":"空手杂交 · 手持诱引物萌发";
        if(tank.crop>=0){
            String name=ArcanaContent.item(GardenSeeds.ALL[tank.crop].id()).getDescription().getString();
            if(!tank.label.isEmpty())name=tank.label;int n=tank.seconds*90/tank.duration;
            top=name+"  ·  "+(n>=90?"成熟":n>=81?"催熟":n>=54?"显性":n>=23?"展叶":"生根")+"  "+tank.seconds+" / "+tank.duration;
            next=n>=90?"空手右键采收":tank.status+"  ·  "+tank.liquid+" mB";
        }
        int w=Math.max(mc.font.width(top),mc.font.width(next))/2+10;
        g.fill(x-w,y,x+w,y+33,0xd5142929);
        g.drawCenteredString(mc.font,top,x,y+4,0xfff7e5ad);
        g.drawCenteredString(mc.font,next,x,y+16,0xffb3f2db);
        g.fill(x-w+4,y+28,x+w-4,y+30,0xff376358);
        int n=tank.crop<0?tank.liquid*90/8000:Math.min(90,tank.seconds*90/Math.max(1,tank.duration));
        g.fill(x-w+4,y+28,x-w+4+(w*2-8)*n/90,y+30,0xffa1ed95);
    }
    public static void begin(int id,boolean red){
        var mc=Minecraft.getInstance();
        if(mc.level!=null&&mc.level.getEntity(id) instanceof Player p){
            active.computeIfAbsent(p,k->new VineLash()).start(red);
        }
    }
    static void attack(Minecraft mc){
        var p=mc.player;
        if(p==null||p.isSpectator()||!p.isAlive()||mc.screen!=null||!mc.isWindowActive()||p.isUsingItem()||delay>0)return;
        var stack=p.getMainHandItem();
        if(BloomTrial.main(stack)&&!p.getCooldowns().isOnCooldown(stack.getItem())){
            BloomTrial.request();
            delay=stack.is(ArcanaContent.item(BloomTrial.WHIP))||stack.is(ArcanaContent.item("binding_vine"))?VineLash.PERIOD:5;
        }
    }
    @SubscribeEvent public static void click(InputEvent.InteractionKeyMappingTriggered e){
        var mc=Minecraft.getInstance();
        if(e.isAttack()&&mc.player!=null&&BloomTrial.main(mc.player.getMainHandItem())){
            e.setCanceled(true);e.setSwingHand(false);attack(mc);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        BloomRootView.cleanup();
        if(mc.level==null){lifts.clear();casts.clear();active.clear();delay=0;gauge="";return;}
        if(mc.isPaused())return;
        casts.entrySet().removeIf(x->x.getKey().level()!=mc.level||x.getKey().tickCount-x.getValue().start>32
            ||BloomBreed.kind(x.getKey().getOffhandItem())!=x.getValue().kind);
        lifts.entrySet().removeIf(x->x.getKey().level()!=mc.level||x.getKey().tickCount-x.getValue().start>32
            ||BloomBreed.kind(x.getKey().getMainHandItem())!=x.getValue().kind);
        lifts.forEach((p,r)->trail(p,r,false));
        casts.forEach((p,r)->trail(p,r,true));
        if(delay>0)delay--;
        if(mc.screen==null&&mc.player!=null&&BloomTankView.root.consumeClick())BloomMortar.request(mc.player.isShiftKeyDown());
        if(mc.screen==null&&BloomTankView.cast.consumeClick())BloomPower.request();
        if(mc.options.keyAttack.isDown())attack(mc);
        active.entrySet().removeIf(entry->{
            var p=entry.getKey();var s=entry.getValue();
            if(p.level()!=mc.level||p.isRemoved()||s.age>=VineLash.REST||(!p.getMainHandItem().is(ArcanaContent.item(BloomTrial.WHIP))&&!p.getMainHandItem().is(ArcanaContent.item("binding_vine"))))return true;
            s.advance(p);
            return false;
        });
    }
    static boolean unfurled(net.minecraft.world.entity.LivingEntity holder,net.minecraft.world.item.ItemStack stack){
        if(!(holder instanceof Player player)||holder.getMainHandItem()!=stack)return false;
        var s=active.get(player);
        return s!=null&&s.age>0&&s.age<VineLash.REST-2;
    }
    static Set<Map.Entry<Player,VineLash>> entries(){return active.entrySet();}
    static Collection<VineLash> swings(){return active.values();}
}
