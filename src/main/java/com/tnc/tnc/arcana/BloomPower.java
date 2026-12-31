package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.effect.*;
import net.minecraftforge.network.*;
import static com.tnc.tnc.arcana.BloomMap.*;
import static com.tnc.tnc.arcana.BloomBreed.*;
import static com.tnc.tnc.arcana.BloomTraits.*;
import static com.tnc.tnc.arcana.BloomTrial.*;
import static com.tnc.tnc.arcana.GardenCombat.*;
import static net.minecraft.world.entity.EquipmentSlot.*;

public final class BloomPower {
    public record Gauge(String label){}
    public record Cast(){}
    public record Wind(int player,int kind){}
    static void register(){
        NET.messageBuilder(Wind.class,6,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->{b.writeInt(m.player);b.writeByte(m.kind);})
            .decoder(b->new Wind(b.readInt(),b.readUnsignedByte()))
            .consumerMainThread((m,c)->{
                com.tnc.tnc.arcana.client.BloomView.raise(m.player,m.kind);
                c.get().setPacketHandled(true);
            }).add();
        NET.messageBuilder(Gauge.class,4,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->b.writeUtf(m.label)).decoder(b->new Gauge(b.readUtf(240)))
            .consumerMainThread((m,c)->{com.tnc.tnc.arcana.client.BloomView.gauge=m.label;c.get().setPacketHandled(true);}).add();
        NET.messageBuilder(Cast.class,5,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b)->{}).decoder(b->new Cast()).consumerMainThread((m,c)->{
                var p=c.get().getSender();if(p!=null&&!p.isUsingItem())cast(p,p.getOffhandItem());
                c.get().setPacketHandled(true);
            }).add();
    }
    public static void request(){NET.sendToServer(new Cast());}
    static class Cycle {
        int cooldown,returnAt,prime,guard,blocks,volley,volleyHits,cloud,off=-1,round,weapon=-1,wind,watch,life;
        int ring,tether,count,lastGain,buckler,bark,regen,renderUntil,hitCount,burst;
        final BloomLink.Window link=new BloomLink.Window();
        boolean frostHit;
        int surgeCrown;
        int linkKind,after,toxin,radius,healReady,frostReady,burstReady,shellReady;
        Vec3 center,pool;
        float shield;
        String school="",primed="",label="";
        Vec3 mist,point,ice,post,waveCenter;
        int wave,waveKind,reload,surge,mirror;boolean fork;
        UUID marked,anchored;
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
    }
    static final Map<ServerPlayer,Cycle> cycles=new WeakHashMap<>();
    static Cycle cycle(ServerPlayer p){
        var z=cycles.computeIfAbsent(p,x->new Cycle());
        if(z.dimension!=p.level().dimension()){z=new Cycle();z.dimension=p.level().dimension();cycles.put(p,z);}
        return z;
    }
    static int charge(ServerPlayer p){var b=book(p);return b.contains("Resonance")?b.getInt("Resonance"):100;}
    static int max(ServerPlayer p){return 100+(cycle(p).count==4?20:0)-(has(p,"静息")?10:0);}
    static void add(ServerPlayer p,int n){book(p).putInt("Resonance",Math.max(0,Math.min(max(p),charge(p)+n)));}
    static boolean valid(int k,EquipmentSlot slot){
        return k>=0&&foodSlot(k)==switch(slot){case MAINHAND->2;case OFFHAND->3;case HEAD->0;case CHEST->1;default->-1;};
    }
    static void refresh(ServerPlayer p,Cycle z){
        int count=0;String school="";
        var tally=new HashMap<String,Integer>();
        for(var s:slots){
            int k=at(p,s);String el;
            if(valid(k,s))el=schools[k];
            else if(s==CHEST&&p.getItemBySlot(s).is(ArcanaContent.item("thorn_tyrant_vine"))){
                var tag=p.getItemBySlot(s).getTag();
                if(tag==null||!tag.hasUUID("RootedOwner")||!p.getUUID().equals(tag.getUUID("RootedOwner")))continue;
                el="棘";
            }else continue;
            count++;if(tally.merge(el,1,Integer::sum)>=3)school=el;
        }
        z.count=count;z.school=count!=4?"":school.isEmpty()?"百花":school;
        if(!z.primed.equals(z.school)||count<4){z.prime=0;z.ring=0;z.primed="";}
    }
    static void flower(ServerPlayer p,Vec3 pos){
        var z=cycle(p);int t=p.tickCount;
        if(t<z.cooldown)return;
        refresh(p,z);if(z.school.isEmpty())return;
        z.cooldown=t+240;z.primed=z.school;z.prime=t+80;
        switch(z.school){
            case "霜"->{z.ring=60;z.ice=pos;}
            case "蜜"->{p.heal(2);var f=friend(p);if(f!=p)f.heal(2);}
        }
        BloomCrown.flower(p,z,pos);
        fx(p,pos,ParticleTypes.END_ROD,18,.7);
        message(p,"§6四件开花 · "+z.school);
    }
    static int extra(ServerPlayer p,Monster m){
        var z=cycle(p);refresh(p,z);
        int boost=z.watch>p.tickCount&&m.getUUID().equals(z.marked)?4:0;
        if(live(p,z)&&z.link.index/5==4){
            boolean back=z.mirror>p.tickCount||m.getLookAngle().dot(p.position().subtract(m.position()).normalize())<-.5;
            boost+=back?6:2;
        }
        if(BloomField.awake(p,HEAD,1)&&m.getHealth()>m.getMaxHealth()*.7f)boost+=3;
        z.frostHit=z.frostReady<=p.tickCount&&m.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)&&BloomField.talent(p,2);
        if(z.frostHit)boost+=4;
        if(z.burstReady<=p.tickCount&&charge(p)>=4&&BloomField.awake(p,MAINHAND,1))boost+=3;
        if(z.surge>p.tickCount&&launcher(at(p,MAINHAND)))boost+=2;
        if(at(p,HEAD)==62&&(stats(p).strikes+1)%4==0)boost+=5;
        if(z.prime>p.tickCount)boost+=switch(z.primed){
            case "棘","影"->4;
            case "雷"->around(p,m.position(),5).stream().noneMatch(x->x!=m)?3:0;
            default->0;
        };
        if(z.surgeCrown>p.tickCount&&z.school.equals("雷"))boost+=5;
        return boost;
    }
    static void onHit(ServerPlayer p,Monster m,float actual){
        var z=cycle(p);var v=stats(p);int t=p.tickCount,k=at(p,MAINHAND);
        if(z.burstReady<=t&&charge(p)>=4&&BloomField.awake(p,MAINHAND,1)){
            add(p,-4);z.burstReady=t+40;fx(p,m.getEyePosition(),ParticleTypes.CRIT,8,.26);
        }
        if(z.frostHit){
            z.frostReady=t+120;fx(p,m.getEyePosition(),ParticleTypes.SNOWFLAKE,10,.24);
        }
        if(z.healReady<=t&&p.getHealth()<p.getMaxHealth()*.5f&&BloomField.talent(p,1)){
            p.heal(3);z.healReady=t+240;fx(p,p.getEyePosition(),ParticleTypes.HEART,3,.35);
        }
        if(v.strikes%4==0){
            if(BloomField.awake(p,HEAD,2))friend(p).heal(2);
            if(BloomField.talent(p,4))for(var x:around(p,m.position(),5))if(x!=m){
                hurtMob(p,x,4);fx(p,x.getEyePosition(),ParticleTypes.ELECTRIC_SPARK,9,.32);break;
            }
        }
        if(v.strikes%3==0&&BloomField.awake(p,MAINHAND,2))add(p,4);
        z.surgeCrown=0;BloomCrown.hit(p,m);
        release(p,z,m,actual);
        z.mirror=0;
        if(launcher(k)){
            z.surge=0;
            if(z.fork){
                z.fork=false;
                for(var x:around(p,m.position(),5))if(x!=m){
                    for(int i=1;i<=8;i++)fx(p,m.getEyePosition().lerp(x.getEyePosition(),i/8.),ParticleTypes.END_ROD,1,.02);
                    hurtMob(p,x,4);break;
                }
            }
        }
        if(z.lastGain<=t){add(p,2);z.lastGain=t+20;}
        if(z.count>=2&&t>=z.returnAt){add(p,3);z.returnAt=t+160;}
        if(m.getUUID().equals(z.marked))z.watch=0;
        if(z.prime>t){
            z.prime=0;
            switch(z.primed){
                case "棘"->slow(m,20,6);
                case "百花"->{add(p,6);shield(p,3);}
                case "雷"->{for(var x:around(p,m.position(),5))if(x!=m){hurtMob(p,x,6);break;}}
            }
        }
        if(v.hat<=t)switch(at(p,HEAD)){
            case 60->{if(p.getHealth()<p.getMaxHealth()){p.heal(2);v.hat=t+320;}}
            case 61->{for(var x:around(p,m.position(),6))x.addEffect(new MobEffectInstance(MobEffects.GLOWING,60));v.hat=t+120;}
        }
        if(at(p,CHEST)==69&&v.strikes%3==0&&v.coat<=t){shield(p,2);var f=friend(p);if(f!=p)shield(f,2);v.coat=t+200;}
        if(k==70&&v.strikes%4==0){
            slow(m,30,6);for(var x:around(p,m.position(),4))if(x!=m){slow(x,30,6);break;}
        }
        if(k==80&&v.strikes%3==0){
            slow(m,40,1);
            if(!boss(m)){z.tether=40;z.post=m.position();z.anchored=m.getUUID();}
        }
        if(k==71&&v.strikes%3==0)p.heal(3);
        if(k==86&&v.strikes%3==0)p.heal(Math.min(1+sets(p.getMainHandItem()),actual*.2f));
    }
    static void shieldUp(ServerPlayer p,int amount){
        var z=cycle(p);
        if(has(p,"共生")&&p.tickCount>=z.bark){amount+=2;z.bark=p.tickCount+200;}
        if(has(p,"啜饮"))amount--;
        z.shield=Math.max(z.shield,Math.min(10,amount));z.buckler=p.tickCount+100;
    }
    static void fx(ServerPlayer p,Vec3 q,ParticleOptions type,int n,double r){
        p.serverLevel().sendParticles(type,q.x,q.y,q.z,n,r,r*.6,r,.025);
    }
    static void sound(ServerPlayer p,Vec3 q,SoundEvent s,float volume,float pitch){
        p.level().playSound(null,q.x,q.y,q.z,s,SoundSource.PLAYERS,volume,pitch);
    }
    public static boolean launcher(int k){return k==13||k==41||k==44||k==48||k==73||k==82;}
    public static boolean hammer(int k){return k==12||k==43||k==46||k==72||k==81;}
    public static int windup(int k){return k==72?20:k==43||k==81?16:12;}
    public static int period(int k){return k==43?48:40;}
    static void weapon(Cycle z,int k){
        if(z.weapon!=k){z.weapon=k;z.fork=false;z.reload=z.surge=z.round=z.wind=z.tether=z.hitCount=0;}
    }
    static boolean attack(ServerPlayer p,Combat a,int k){
        var z=cycle(p);weapon(z,k);
        if(!launcher(k)&&!hammer(k)&&k!=71&&k!=74&&k!=86)return false;
        var stack=p.getMainHandItem();int ticks=20;
        if(launcher(k)){
            int mag=k==48?5:k==73?3:4;
            int shot=++z.round%mag;
            ticks=(k==41||k==44?26:k==48?16:20)+(shot==0?(k==48||k==73?30:20):0);
            int range=k==73?20:k==82?10:k==41||k==44?13:16;
            int damage=switch(k){case 41,73->6;case 48->shot==0?9:4;case 82->7;default->5;};
            if(shot==0)z.reload=p.tickCount+interval(p,ticks);
            launch(p,k,damage,range,true);
            message(p,shot==0?"§6花荚装填中":"§a种弹 "+(mag-shot)+" / "+mag);
        }else if(hammer(k)){
            z.wind=windup(k);ticks=period(k);
            NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),new Wind(p.getId(),k));
            z.point=ground(p,k==81?8:3);
            sound(p,p.position(),SoundEvents.IRON_GOLEM_REPAIR,.52f,.65f);
        }else{
            ticks=k==71?40:k==74?20:30-2*meals(stack,3);
            var m=aim(p,(k==86?2+meals(stack,0)*.5:3)+(has(p,"长须")?1:0));
            if(m!=null){
                int d=k==71?12:k==74?(z.mirror>p.tickCount||m.getLookAngle().dot(p.position().subtract(m.position()).normalize())<-.5?10:5):2+2*meals(stack,2);
                a.counted=false;hit(p,a,m,d,false);fx(p,m.getEyePosition(),ParticleTypes.CRIT,12,.28);
                sound(p,m.position(),SoundEvents.FOX_BITE,.7f,.86f);
            }
        }
        p.getCooldowns().addCooldown(stack.getItem(),interval(p,ticks));
        if(!hammer(k))p.swing(InteractionHand.MAIN_HAND,true);
        return true;
    }
    static Vec3 ground(ServerPlayer p,int distance){
        var target=aim(p,distance);
        Vec3 q=target==null?end(p,distance):target.position().add(0,.3,0);
        var ground=p.level().clip(new net.minecraft.world.level.ClipContext(q,q.add(0,-4,0),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p));
        return ground.getType()==HitResult.Type.MISS?q:ground.getLocation().add(0,.07,0);
    }
    static void pulse(ServerPlayer p,Vec3 center,double radius,int n,ParticleOptions type){
        for(int i=0;i<n;i++){double a=i*Math.PI*2/n;fx(p,center.add(Math.cos(a)*radius,.07,Math.sin(a)*radius),type,1,.025);}
    }
    static void smash(ServerPlayer p,Cycle z,int k){
        if(z.wind==0)return;
        int left=--z.wind;
        if(left>4&&k!=81)z.point=ground(p,3);
        var q=z.point;
        if(left==4){p.swing(InteractionHand.MAIN_HAND,true);sound(p,p.position(),SoundEvents.PLAYER_ATTACK_SWEEP,.9f,.6f);}
        if(left>0){
            if(left%3==0)pulse(p,q,.48+left*.075,10,k==46?ParticleTypes.SNOWFLAKE:ParticleTypes.WAX_ON);
            return;
        }
        if(p.distanceToSqr(q)> (k==81?100:29))return;
        sound(p,q,SoundEvents.GENERIC_EXPLODE,.68f,.66f);
        sound(p,q,SoundEvents.IRON_GOLEM_ATTACK,.85f,.78f);
        pulse(p,q,.55,12,ParticleTypes.POOF);
        z.waveCenter=q;z.waveKind=k;z.wave=4;
        var ground=p.level().getBlockState(net.minecraft.core.BlockPos.containing(q.add(0,-.2,0)));
        if(!ground.isAir())fx(p,q,new BlockParticleOption(ParticleTypes.BLOCK,ground),32,.74);
        var a=state(p);a.counted=false;
        boolean gather=live(p,z)&&z.link.index%5==4;
        for(var m:around(p,q,(k==72||k==81?2:2.5)+(has(p,"散粉")?.5:0))){
            var dir=m.position().subtract(q);
            boolean direct=!a.counted;int dmg=k==43?17:k==46?13:k==72||k==81?10:direct?14:6;
            if(!hit(p,a,m,dmg,false))continue;
            if(k==43){p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20,1));break;}
            if(k==46)slow(m,40,1);
            else if(!gather&&!boss(m)){
                var v=dir.horizontalDistanceSqr()<.04?m.position().subtract(p.position()).normalize():dir.normalize();
                m.push(v.x*.74,k==81?.78:.36,v.z*.74);
            }
        }
    }
    static void launch(ServerPlayer p,int k,int damage,int range,boolean primary){
        var q=p.getEyePosition();var dir=p.getLookAngle();int sign=(p.getMainArm()==HumanoidArm.RIGHT)==primary?1:-1;
        var side=Vec3.directionFromRotation(0,p.getYRot()+90).scale(sign*.32);
        var start=q.add(side).add(0,-.12,0);
        var level=p.serverLevel();
        if(level.clip(new net.minecraft.world.level.ClipContext(q,start,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p)).getType()!=HitResult.Type.MISS)start=q;
        int reach=range+(has(p,"长须")?1:0);
        var m=aim(p,reach);var dest=m==null?end(p,reach):q.add(dir.scale(Math.max(.7,p.distanceTo(m))));
        var seed=new SeedBolt(p,k,damage,reach,primary);
        seed.setPos(start);seed.setDeltaMovement(dest.subtract(start).normalize().scale(1.12));seed.setNoGravity(true);
        level.addFreshEntity(seed);
        fx(p,start.add(dir.scale(.68)),ParticleTypes.HAPPY_VILLAGER,6,.1);
        sound(p,start,SoundEvents.BAMBOO_BREAK,.62f,1.65f);sound(p,start,SoundEvents.SNOWBALL_THROW,.74f,1.24f);
    }
    static class SeedBolt extends net.minecraft.world.entity.projectile.Snowball {
        final int kind,damage;final boolean primary;double remaining;
        SeedBolt(ServerPlayer p,int k,int dmg,int reach,boolean main){
            super(p.level(),p);kind=k;damage=dmg;remaining=reach;primary=main;
            setItem(new ItemStack(k==82?Items.MAGMA_CREAM:k==44?Items.SPIDER_EYE:main?Items.SLIME_BALL:Items.GLOW_BERRIES));
        }
        @Override public boolean shouldBeSaved(){return false;}
        @Override protected boolean canHitEntity(Entity x){return x instanceof Monster m&&getOwner() instanceof ServerPlayer p&&super.canHitEntity(x)&&enemy(p,m);}
        @Override public void tick(){
            if(!(getOwner() instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()||com.tnc.tnc.combat.DownedCombat.isDowned(p)||p.level()!=level()||remaining<=.001||tickCount>24){discard();return;}
            double step=Math.min(remaining,getDeltaMovement().length());remaining-=step;
            setDeltaMovement(getDeltaMovement().normalize().scale(step));
            var from=position();
            super.tick();
            if(!isRemoved()){
                var trail=kind==82?ParticleTypes.FLAME:primary?ParticleTypes.COMPOSTER:ParticleTypes.END_ROD;
                fx(p,from.lerp(position(),.45),trail,1,.015);
                fx(p,position(),trail,1,.02);
                if(remaining<=.001)discard();
            }
        }
        @Override protected void onHit(HitResult r){
            if(getOwner() instanceof ServerPlayer p){
                var q=r.getLocation();fx(p,q,kind==82?ParticleTypes.FLAME:ParticleTypes.HAPPY_VILLAGER,10,.18);
                sound(p,q,SoundEvents.SLIME_BLOCK_HIT,.68f,1.32f);
                if(r instanceof EntityHitResult ent&&ent.getEntity() instanceof Monster m&&enemy(p,m)&&at(p,primary?MAINHAND:OFFHAND)==kind){
                    var z=cycle(p);
                    if(primary){
                        var a=state(p);a.counted=false;
                        if(hit(p,a,m,kind==82&&m.fireImmune()?2:damage,false)){
                            if(kind==82&&!m.fireImmune())m.setSecondsOnFire(2);
                            if(++z.hitCount%3==0){
                                if(kind==41)pull(p,m);
                                if(kind==44)for(var x:around(p,q,2))if(x!=m)hurtMob(p,x,4);
                            }
                        }
                    }else if(offHit(p,m,damage))z.volleyHits++;
                }
            }
            discard();
        }
    }


    private static UUID plantID(ItemStack stack){
        var tag=stack.getTag();
        return tag!=null&&tag.hasUUID("PlantID")?tag.getUUID("PlantID"):null;
    }
    public static boolean paired(ItemStack a,ItemStack b){
        boolean left=a.hasTag()&&a.getTag().getBoolean("Side");
        boolean right=b.hasTag()&&b.getTag().getBoolean("Side");
        return BloomLink.matched(gene(a,left),gene(b,!right))||BloomLink.matched(gene(b,right),gene(a,!left));
    }
    private static boolean live(ServerPlayer p,Cycle z){
        return z.link.index>=0&&z.link.live(p.tickCount,BloomLink.index(at(p,MAINHAND),at(p,OFFHAND)),
            plantID(p.getMainHandItem()),plantID(p.getOffhandItem()));
    }
    private static void spend(ServerPlayer p,Cycle z,int k,int cost){
        z.off=k;add(p,-cost);stats(p).peace=0;
        int cd=BloomField.awake(p,OFFHAND,1)?120:BloomField.awake(p,OFFHAND,2)?200:160;
        for(int i=15;i<20;i++)p.getCooldowns().addCooldown(ArcanaContent.item(ids[i]),cd);
        gesture(p,k);
        p.swing(InteractionHand.OFF_HAND,true);
    }
    static void gesture(ServerPlayer p,int k){
        NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),new Wind(p.getId(),k));
    }
    static int surcharge(ServerPlayer p){
        return BloomField.awake(p,OFFHAND,1)?4:BloomField.awake(p,OFFHAND,2)?-5:0;
    }
    private static boolean prepare(ServerPlayer p,Cycle z,int k){
        int combo=BloomLink.index(at(p,MAINHAND),k);
        var a=p.getMainHandItem();var b=p.getOffhandItem();
        if(BloomMortar.deployed(p,a)){message(p,"先收回花炮");return false;}
        if(combo<0||!main(a)||BloomLink.ready(xp(a),xp(b))<5){
            message(p,"§e嫁接需要主副手各一株 5 级战植 · 松开潜行可直接施放");return false;
        }
        refresh(p,z);
        int cost=18+surcharge(p)+(has(p,"共生")?2:0);
        if(charge(p)<cost){message(p,"§e嫁接需要 "+cost+" 共鸣");return false;}
        stamp(p,a);stamp(p,b);
        UUID left=plantID(a),right=plantID(b);
        if(left.equals(right))return false;
        boolean linked=paired(a,b);
        spend(p,z,k,cost);
        z.link.arm(combo,p.tickCount,linked,left,right);
        fx(p,p.getEyePosition().add(p.getLookAngle()),ParticleTypes.WAX_ON,8,.2);
        sound(p,p.position(),SoundEvents.AMETHYST_BLOCK_CHIME,.8f,1.4f);
        message(p,"§a"+BloomLink.NAMES[combo]+(linked?" · 双芽呼应 6 秒":" · 4 秒内主手命中"));
        return true;
    }
    private static void release(ServerPlayer p,Cycle z,Monster m,float actual){
        if(!live(p,z))return;
        BloomCrown.link(p,z.link.index);
        int combo=z.link.take(),r=combo/5,c=combo%5;
        var b=book(p);int known=b.getInt("BloomLinks")&0x1ffffff;
        boolean fresh=(known&(1<<combo))==0;
        known|=1<<combo;
        if(fresh)b.putInt("BloomLinks",known);
        int refund=BloomLink.rebate(known,z.link.linked);
        if(refund>0)add(p,refund);
        if(BloomField.talent(p,5))shield(p,3);
        Vec3 q=m.position();
        z.center=q;z.linkKind=combo;z.after=12;
        z.radius=r==2?4:3;
        flower(p,q);
        switch(r){
            case 0->{
                slow(m,20,6);
                for(var x:around(p,q,4))if(x!=m){slow(x,20,6);break;}
            }
            case 1->p.heal(Math.min(3,actual*.35f));
            case 3->{
                for(var x:around(p,q,5))if(x!=m){
                    for(int i=1;i<9;i++)fx(p,m.getEyePosition().lerp(x.getEyePosition(),i/9.),ParticleTypes.END_ROD,1,.02);
                    hurtMob(p,x,4);break;
                }
            }
        }
        switch(c){
            case 0->{z.toxin=60;z.pool=q;}
            case 1->{shield(p,4);var f=friend(p);if(f!=p)shield(f,4);}
            case 3->{for(var x:around(p,q,z.radius))slow(x,30,6);}
            case 4->gather(p,q,z.radius);
        }
        if(c!=2&&c!=4&&r!=2)z.after=0;
        pulse(p,q,z.radius,16,switch(c){
            case 0->ParticleTypes.SPORE_BLOSSOM_AIR;
            case 1->ParticleTypes.WAX_ON;
            case 2->ParticleTypes.END_ROD;
            case 3->ParticleTypes.SNOWFLAKE;
            default->ParticleTypes.COMPOSTER;
        });
        sound(p,q,SoundEvents.AMETHYST_BLOCK_BREAK,.7f,.7f+.18f*c);
        message(p,(fresh?"§6新招式 ":"§a")+BloomLink.NAMES[combo]+" · "+Integer.bitCount(known)+"/25"+(refund>0?" · 返 "+refund:""));
    }
    private static void gather(ServerPlayer p,Vec3 q,double radius){
        for(var x:around(p,q,radius)){
            var v=q.subtract(x.position()).multiply(1,0,1);
            if(!boss(x)&&v.lengthSqr()>.16){
                v=v.scale(Math.min(.45,.95/v.length()));
                x.push(v.x,.12,v.z);
            }
        }
    }
    private static void follow(ServerPlayer p,Cycle z,int t){
        if(z.link.index>=0&&t>=z.link.end&&book(p).getInt("BloomLinks")==0x1ffffff
            &&z.link.left.equals(plantID(p.getMainHandItem()))&&z.link.right.equals(plantID(p.getOffhandItem()))){
            z.link.take();add(p,9);message(p,"§6百花归根 · 错过时机返还 9 共鸣");
        }
        if(z.link.index>=0&&!live(p,z))message(p,"§7嫁接已解除");
        if(z.after>0){
            int c=z.linkKind%5;
            if(--z.after==0){
                if(p.distanceToSqr(z.center)<=576){
                    if(c==4)gather(p,z.center,z.radius);
                    int dmg=(z.linkKind/5==2?2:0)+(c==2?6:c==4?3:0);
                    for(var x:around(p,z.center,z.radius))hurtMob(p,x,dmg);
                    pulse(p,z.center,z.radius,16,c==2?ParticleTypes.END_ROD:ParticleTypes.CRIT);
                    sound(p,z.center,SoundEvents.PLAYER_ATTACK_STRONG,.65f,.85f);
                }
            }else if(z.after%3==0){
                if(c==2)fx(p,z.center.add(0,z.after*.38,0),ParticleTypes.END_ROD,5,.14);
                else pulse(p,z.center,z.radius*z.after/12.,8,ParticleTypes.COMPOSTER);
            }
        }
        if(z.toxin>0){
            if(--z.toxin%5==0)fx(p,z.pool.add(0,.52,0),ParticleTypes.SPORE_BLOSSOM_AIR,15,1);
            if(z.toxin%20==0&&p.distanceToSqr(z.pool)<=576)
                for(var x:around(p,z.pool,z.radius))hurtMob(p,x,3);
        }
    }


    static boolean offHit(ServerPlayer p,Monster m,float dmg){
        if(!enemy(p,m))return false;
        boolean success=m.hurt(p.damageSources().indirectMagic(p,p),dmg*(1+.015f*(level(xp(p.getOffhandItem()))-1)));
        if(success)flower(p,m.position());return success;
    }
    static InteractionResultHolder<ItemStack> cast(Player user,ItemStack s){
        if(user.isSpectator()||!user.isAlive()||user.getCooldowns().isOnCooldown(s.getItem()))return InteractionResultHolder.fail(s);
        if(user instanceof ServerPlayer p){
            int k=at(p,OFFHAND);
            if(!valid(k,OFFHAND)||com.tnc.tnc.combat.DownedCombat.isDowned(p))return InteractionResultHolder.fail(s);
            var z=cycle(p);var v=stats(p);
            if(p.isShiftKeyDown()){
                return prepare(p,z,k)?InteractionResultHolder.consume(s):InteractionResultHolder.fail(s);
            }
            int cost=12+surcharge(p)+(has(p,"共生")?2:0)-(at(p,CHEST)==39&&v.run>=60&&z.regen<=p.tickCount?4:0);
            if(charge(p)<cost){message(p,"§e共鸣不足 · 需要 "+cost);return InteractionResultHolder.fail(s);}
            int plus=has(p,"长须")?1:0;
            int range=switch(k){case 19->8;case 53->4;case 54->9;case 15,50,75->7;default->10;};
            var m=aim(p,range+plus);
            if((k==19||k==53||k==54||k==57)&&m==null){message(p,"请瞄准敌人");return InteractionResultHolder.fail(s);}
            if(at(p,CHEST)==39&&v.run>=60&&z.regen<=p.tickCount)z.regen=p.tickCount+200;
            spend(p,z,k,cost);
            switch(k){
                case 15,50,75->{z.mist=m==null?end(p,range+plus):m.position();z.cloud=k==15?80:60;}
                case 16,51,56,76,85->{z.blocks=k==76?2:1;z.guard=switch(k){case 16->30;case 51->20;case 56->14;case 76->40;default->10;};message(p,"§b镜莲展开");}
                case 17,52,77->{z.volley=k==77?21:25;z.volleyHits=0;}
                case 53->{slow(m,20,6);if(offHit(p,m,6))p.heal(2);}
                case 19,54->{if(k==54||offHit(p,m,5)){pull(p,m);if(k==54){slow(m,20,6);flower(p,m.position());}}}
                case 57->{if(offHit(p,m,7))shield(p,4);}
                case 18,58,78->{
                    Vec3 point=k==58?end(p,6+plus):p.position();int extra=level(xp(s))/10*2;
                    pulse(p,point,3,28,ParticleTypes.SNOWFLAKE);
                    for(var x:around(p,point,(k==18?4:3)+(has(p,"散粉")?.5:0))){
                        slow(x,(k==18?60:k==58?30:20)+extra,k==18?2:6);flower(p,x.position());
                    }
                }
                case 55,59,79->{
                    int count=0;
                    for(var x:around(p,p.position(),(k==55?6:8)+plus+(has(p,"散粉")?1:0))){
                        var dir=x.position().subtract(p.position()).normalize();
                        if(p.getLookAngle().dot(dir)<.45)continue;
                        if(!offHit(p,x,(k==55?6:k==79?3:4)*(has(p,"散粉")?.9f:1)))continue;
                        if(k==55)glow(x);else if(k==79){pull(p,x);if(++count==2)break;}
                        else if(!boss(x))x.push(dir.x*.8,.16,dir.z*.8);
                    }
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(s,user.level().isClientSide);
    }
    static float defend(ServerPlayer p,Monster m,float d,boolean shot,boolean front){
        var z=cycle(p);var v=stats(p);int t=p.tickCount,h=at(p,HEAD),c=at(p,CHEST);
        if(d>=8&&z.shellReady<=t&&BloomField.awake(p,CHEST,1)){
            d-=4;z.shellReady=t+160;fx(p,p.position(),ParticleTypes.WAX_OFF,12,.5);
        }
        if(z.guard>0&&front&&z.off==at(p,OFFHAND)){
            if(BloomField.talent(p,3))add(p,5);
            if(--z.blocks<=0)z.guard=0;
            d-=switch(z.off){case 76->5+level(xp(p.getOffhandItem()))/10;case 85->12;case 56->10;default->8;};
            flower(p,m.position());fx(p,p.getEyePosition(),ParticleTypes.END_ROD,10,.38);
            if(z.off==51||z.off==16)hurtMob(p,m,z.off==51?7:4);
            if(z.off==56)z.mirror=t+60;
            if(z.off==85)for(var x:around(p,p.position(),6))if(p.getLookAngle().dot(x.position().subtract(p.position()).normalize())>.2)hurtMob(p,x,5);
            if(c==32&&t>=v.coat){shield(p,3);v.coat=t+140;}
        }
        if(v.hat<=t)switch(h){
            case 63->{for(var x:around(p,p.position(),3))slow(x,40,1);v.hat=t+240;}
            case 64->{if(v.peace>=400){p.heal(4);v.hat=t+400;}}
            case 83->{if(p.distanceToSqr(m)<=144){z.marked=m.getUUID();z.watch=t+120;m.addEffect(new MobEffectInstance(MobEffects.GLOWING,120));v.hat=t+240;}}
        }
        if(v.coat<=t)switch(c){
            case 65->{if(!shot&&p.distanceToSqr(m)<16){hurtMob(p,m,6);v.coat=t+100;}}
            case 66->{if(v.still>=60){d-=7;v.coat=t+200;}}
            case 67->{if(shot){d-=4;v.coat=t+140;}}
        }
        if(z.shield>0&&t<z.buckler&&d>0){float used=Math.min(d,z.shield);z.shield-=used;d-=used;}
        return d;
    }
    static void advance(ServerPlayer p,int h,int c,int k){
        var z=cycle(p);var v=stats(p);int t=p.tickCount;
        if(!p.isAlive()||p.isSpectator()||com.tnc.tnc.combat.DownedCombat.isDowned(p)){cycles.remove(p);return;}
        follow(p,z,t);
        if(z.weapon!=k){weapon(z,k);v.strikes=0;}
        if(z.off!=at(p,OFFHAND))z.guard=z.cloud=z.volley=z.mirror=0;
        if(c!=36)v.cloud=0;
        if(v.cloud>0){
            --v.cloud;
            if(v.cloud%5==0)fx(p,v.center.add(0,.45,0),ParticleTypes.SQUID_INK,10,.85);
            if(v.cloud%20==0&&p.distanceToSqr(v.center)<400)
                for(var x:around(p,v.center,3))hurtMob(p,x,2);
        }
        if(h!=22)z.fork=false;
        if(c!=37)z.surge=0;
        if(z.reload!=0&&t>=z.reload){
            z.reload=0;
            if(c==37)z.surge=t+40;
            if(h==22){
                z.fork=true;
                for(float pitch:new float[]{.8f,1f,1.2f})sound(p,p.position(),SoundEvents.NOTE_BLOCK_CHIME.value(),.3f,pitch);
            }
        }
        if(z.buckler<=t)z.shield=0;
        if(z.guard>0&&--z.guard==0&&z.off==85)p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20,1));
        if(z.volley>0&&--z.volley%(z.off==77?20:12)==0){
            int damage=z.off==77?5:z.off==17?3:z.volley==24?2:z.volley==12?3:z.volleyHits==2?6:2;
            launch(p,z.off,damage,z.off==52?14:12,false);
        }
        if(z.cloud>0){
            --z.cloud;
            if(z.cloud%5==0)fx(p,z.mist.add(0,.5,0),ParticleTypes.SPORE_BLOSSOM_AIR,20,1.35);
            if(z.cloud%20==0&&p.distanceToSqr(z.mist)<400){
                boolean wide=has(p,"散粉");
                for(var x:around(p,z.mist,(z.off==75?4:z.off==15?2.5:3)+(wide?.5:0))){
                    offHit(p,x,wide?1.8f:2);if(z.off==50)slow(x,25,1);
                }
            }
        }
        if(z.ring>0&&--z.ring%20==0){pulse(p,z.ice,3,18,ParticleTypes.SNOWFLAKE);for(var x:around(p,z.ice,3))slow(x,26,1);}
        if(z.tether>0){
            --z.tether;
            if(p.serverLevel().getEntity(z.anchored) instanceof Monster m&&enemy(p,m)&&m.position().distanceToSqr(z.post)>4){
                var force=z.post.subtract(m.position()).normalize();m.push(force.x,.21,force.z);z.tether=0;
            }
        }
        // The expanding wave is visual only. Damage is resolved once at impact.
        if(z.wave>0){
            int step=5-z.wave--;
            pulse(p,z.waveCenter,.55+.44*step,8+step*2,z.waveKind==46?ParticleTypes.SNOWFLAKE:
                  step%2==0?ParticleTypes.CRIT:ParticleTypes.POOF);
        }
        smash(p,z,k);
        if(c==84&&t>=v.coat&&p.level().isRainingAt(p.blockPosition())){shield(p,3);v.coat=t+160;}
        if(t%5==0){
            refresh(p,z);
            if(t%20==0&&z.count>0)add(p,v.peace>=200?has(p,"静息")?3:2:0);
            int armor=(valid(h,HEAD)?level(xp(p.getItemBySlot(HEAD)))/15:0)+(valid(c,CHEST)?level(xp(p.getItemBySlot(CHEST)))/10:0);
            attribute(p,Attributes.ARMOR,"growth",armor,false);
            attribute(p,Attributes.MOVEMENT_SPEED,"sails",c==68&&v.run>=80?.12:0,true);
            attribute(p,Attributes.KNOCKBACK_RESISTANCE,"heavy",c==35&&z.wind>0?.6:0,false);
            String label="";
            if(z.count>=2||valid(at(p,OFFHAND),OFFHAND)||k==41){
                StringBuilder genesOn=new StringBuilder();
                for(String g:genes)if(has(p,g))genesOn.append(" ").append(g);
                label="共鸣 "+charge(p)+"/"+max(p)+"  "+z.school+(z.count==4?(z.cooldown<=t?" ◆":" "+((z.cooldown-t+19)/20)+"s"):"")+genesOn+(z.shield>0?" 盾"+Math.ceil(z.shield):"");
            }
            if(!BloomMortar.deployed(p,p.getMainHandItem())&&z.link.index<0&&valid(k,MAINHAND)&&valid(at(p,OFFHAND),OFFHAND)
                &&p.isShiftKeyDown()&&!p.getCooldowns().isOnCooldown(p.getOffhandItem().getItem())){
                var a=p.getMainHandItem();var b=p.getOffhandItem();
                label+="\n"+(BloomLink.ready(xp(a),xp(b))>=5?"§b"+BloomLink.NAMES[BloomLink.index(k,at(p,OFFHAND))]
                    +(paired(a,b)?" · 双芽呼应":"")+" · 嫁接 "+(18+surcharge(p)+(has(p,"共生")?2:0))+" 共鸣":"§7双手各达 5 级可嫁接");
            }
            if(z.link.index>=0)label+="\n§e"+BloomLink.NAMES[z.link.index]+" · "+((z.link.end-t+19)/20)+" 秒内命中";
            if(z.count==4&&z.school.equals(BloomCrown.mark(p.getMainHandItem())))label+=" · 终花";
            if(k==41&&!BloomMortar.deployed(p,p.getMainHandItem())){
                int left=book(p).getInt("PodReady")-clock(p);
                label+=left>0?" · 扎根 "+((left+19)/20)+"s":" · 扎根 18";
            }
            label+=BloomMortar.status(p)+BloomCrown.hud(p);
            if(!label.equals(z.label)||!label.isEmpty()&&t%100==0){
                z.label=label;NET.send(PacketDistributor.PLAYER.with(()->p),new Gauge(label));
            }
        }
        int life=k==86?meals(p.getMainHandItem(),1):0;
        if(z.life!=life||t%20==0){
            z.life=life;
            attribute(p,Attributes.MAX_HEALTH,"maw",life,false);
            if(p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());
        }
    }
}

