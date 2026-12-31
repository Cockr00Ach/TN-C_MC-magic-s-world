package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.tnc.tnc.arcana.BloomBreed.*;
import static com.tnc.tnc.arcana.BloomMap.*;
import static com.tnc.tnc.arcana.BloomTrial.*;
import static com.tnc.tnc.arcana.GardenCombat.*;
import static net.minecraft.world.entity.EquipmentSlot.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class BloomTraits {
    static final EquipmentSlot[] slots={MAINHAND,OFFHAND,HEAD,CHEST};
    static final Map<ServerPlayer,Stats> states5=new WeakHashMap<>();
    static class Stats {
        int strikes,last,thorns,dew,hat,coat,main,round,guard,cloud,shots,delay,variant,still,run,peace,bonus,lastKind=-1;
        int charge,charging,offKind;
        boolean dark;
        net.minecraft.world.phys.Vec3 center;
    }
    static Stats stats(ServerPlayer p){return states5.computeIfAbsent(p,x->new Stats());}
    static int at(ServerPlayer p,EquipmentSlot slot){var s=p.getItemBySlot(slot);return owned(p,s)?kind(s):-1;}
    static boolean has(ServerPlayer p,String key){
        int seen=0;
        for(var slot:slots){
            var s=p.getItemBySlot(slot);int k=at(p,slot);
            if(k==86||k<0||carrier[k]/5!=switch(slot){case MAINHAND->2;case OFFHAND->3;case HEAD->0;default->1;})continue;
            String g=gene(s,s.hasTag()&&s.getTag().getBoolean("Side"));
            if(g.equals("散粉")&&!BloomPower.hammer(k)&&!Set.of(15,18,42,44,50,55,58,59,75,78,79).contains(k))continue;
            if(g.equals(key))return true;
            seen|=1<<Arrays.asList(genes).indexOf(g);
            if(Integer.bitCount(seen)>=3)return false;
        }
        return false;
    }
    @SubscribeEvent public static void tip(ItemTooltipEvent event){
        var s=event.getItemStack();
        if(s.is(net.minecraft.world.item.Items.BOOK)||s.is(net.minecraft.world.item.Items.SHEARS)||s.is(ArcanaContent.item("vine_culture")))
            event.getToolTip().add(Component.literal("§a主手拿普通书，潜行对空右键打开寻植手册"));
        int k=kind(s);if(k<0)return;
        var lines=event.getToolTip();

        if(k>=20&&k!=40){
            if(lines.size()>1)lines.subList(1,lines.size()).clear();
            lines.add(Component.literal("§6"+names[k]+" · "+schools[k]+"系"));
            lines.add(Component.literal("§e"+skills[k-20]));
        }
        if(k<20||k==40)lines.add(Component.literal("§6"+schools[k]+"系"));
        if(BloomLink.row(k)>=0)lines.add(Component.literal("§b嫁接 · "+BloomLink.DELIVERY[BloomLink.row(k)]));
        if(BloomLink.column(k)>=0){
            lines.add(Component.literal("§b嫁接 · "+BloomLink.EFFECT[BloomLink.column(k)]));
            lines.add(Component.literal("§7双手各 5 级 · 潜行施放副手，再用主手命中"));
        }
        int r=BloomField.rare(s),a=BloomField.path(s);
        if(r>0)lines.add(Component.literal("§d"+BloomField.RARE[r-1]+" · "+BloomField.EFFECT[r-1]));
        if(a>0){
            int ix=foodSlot(k)*2+a-1;
            lines.add(Component.literal("§6觉醒 · "+BloomField.PATH[ix]+" · "+BloomField.BOON[ix]));
        }
        if(k==41)lines.add(Component.literal("§a绑定「扎根 / 终花」 · 对地部署 18 共鸣 · 再按收回"));
        if(BloomLink.row(k)>=0&&level(xp(s))>=30)lines.add(Component.literal("§6觉醒后凑齐四件，潜行按扎根键试炼"));
        var crown=BloomCrown.mark(s);
        if(!crown.isEmpty())lines.add(Component.literal("§6"+crown+"印 · "+BloomCrown.GIFTS[BloomCrown.TYPES.indexOf(crown)]));
        if(k==86)lines.add(Component.literal("§6"+growth(s)+" · 吸血上限 "+(1+sets(s))));
        lines.add(Component.literal("§aLv."+level(xp(s))+" · "+xp(s)+" 养分 · "+buds(s)));
        String g=gene(s,s.hasTag()&&s.getTag().getBoolean("Side"));
        int i=Arrays.asList(genes).indexOf(g);
        if(i>=0)lines.add(Component.literal("§7"+effects[i]));
        if(s.hasTag()&&s.getTag().contains("Lineage"))lines.add(Component.literal("§8亲本 "+s.getTag().getString("Lineage")));
        lines.add(Component.literal("§8双亲放背包 · 空手右键空闲培养罐"));
    }
    @SubscribeEvent public static void field(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem e){
        if(e.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND||!e.getItemStack().is(net.minecraft.world.item.Items.BOOK)
            ||!e.getEntity().isShiftKeyDown()||e.getEntity().isSpectator())return;
        if(e.getEntity() instanceof ServerPlayer p)BloomField.open(p);
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);e.setCanceled(true);
    }
    @SubscribeEvent public static void death(LivingDeathEvent e){
        if(BloomMortar.artillery)return;
        if(!(e.getEntity() instanceof Monster m)||!(e.getSource().getEntity() instanceof ServerPlayer p)||e.getSource().getDirectEntity()!=p
            ||m.getPersistentData().hasUUID("CageOwner")||m.isAlliedTo(p)||p.distanceToSqr(m)>576||!BloomPower.valid(at(p,MAINHAND),MAINHAND)||!main(p.getMainHandItem()))return;
        var log=book(p);int now=clock(p);
        int start=log.getInt("GardenHuntStart");
        if(!log.contains("GardenHuntStart")||now<start||now-start>=6000){
            log.putInt("GardenHuntStart",now);log.putInt("GardenHuntXP",0);
        }
        int used=log.getInt("GardenHuntXP");
        int reward=Math.min(240-used,boss(m)?60:m.getMaxHealth()>=60?18:6);
        if(reward<=0)return;
        var plants=new ArrayList<ItemStack>();
        for(var slot:slots){
            var item=p.getItemBySlot(slot);int k=at(p,slot);
            if(k>=0&&xp(item)<1160&&carrier[k]/5==switch(slot){case MAINHAND->2;case OFFHAND->3;case HEAD->0;default->1;})plants.add(item);
        }
        if(plants.isEmpty())return;
        int cursor=log.getInt("GardenHuntNext"),earned=0;
        while(earned<reward&&!plants.isEmpty()){
            cursor=Math.floorMod(cursor,plants.size());
            var s=plants.get(cursor);
            int next=xp(s)+1;
            stamp(p,s).getTag().putInt("Nourish",next);
            if(level(next)>level(next-1))message(p,"§a"+names[kind(s)]+" 升至 "+level(next)+" 级");
            if(next>=1160)plants.remove(cursor);else cursor++;
            earned++;
        }
        log.putInt("GardenHuntNext",cursor);log.putInt("GardenHuntXP",used+earned);
    }
    static float damage(ServerPlayer p,Monster m,int n,boolean first){
        var v=stats(p);float d=n*(1+.015f*(level(xp(p.getMainHandItem()))-1));
        if(has(p,"长须"))d*=.95f;

        boolean back=BloomPower.cycle(p).mirror>p.tickCount||m.getLookAngle().dot(p.position().subtract(m.position()).normalize())<-.5;
        if(has(p,"背光"))d*=back?1.12f:.95f;
        if(p.tickCount-v.last>120)v.strikes=0;
        if(first&&has(p,"连奏")&&v.strikes%4==3)d+=3;
        if(first&&at(p,HEAD)==21&&back&&v.hat<=p.tickCount){d+=4;glow(m);v.hat=p.tickCount+160;}
        if(first&&v.bonus>p.tickCount&&(at(p,HEAD)==29||at(p,HEAD)==26&&BloomPower.launcher(at(p,MAINHAND)))){d+=at(p,HEAD)==29?5:3;v.bonus=0;}
        return d;
    }
    static void glow(Monster m){m.addEffect(new MobEffectInstance(MobEffects.GLOWING,100));}
    static void shield(ServerPlayer p,int amount){BloomPower.shieldUp(p,amount);}
    static void landed(ServerPlayer p,Monster m,int dmg){
        var v=stats(p);int t=p.tickCount;
        if(t-v.last>120)v.strikes=0;
        v.last=t;v.strikes++;v.peace=0;
        if(has(p,"朝露")&&v.dew<=t&&p.getHealth()<p.getMaxHealth()){p.heal(1);v.dew=t+300;}
        if(has(p,"啜饮")&&v.strikes%5==0){
            if(at(p,HEAD)==28&&p.getHealth()+2>p.getMaxHealth()&&v.hat<=t){shield(p,4);v.hat=t+240;}
            p.heal(Math.min(2,dmg*.3f));
        }
        if(has(p,"迟霜")&&v.strikes%3==0)slow(m,40,1);
        if(at(p,HEAD)==26&&v.strikes%3==0){around(p,p.position(),7).forEach(BloomTraits::glow);v.bonus=t+100;}

        if(at(p,MAINHAND)==47&&v.strikes%3==0)friend(p).heal(2);
    }
    static ServerPlayer friend(ServerPlayer p){
        return p.serverLevel().players().stream().filter(x->x!=p&&p.isAlliedTo(x)&&x.isAlive()&&x.distanceToSqr(p)<64&&p.hasLineOfSight(x)&&x.getHealth()<x.getMaxHealth()).min(Comparator.comparingDouble(x->x.getHealth())).orElse(p);
    }
    static void hurtMob(ServerPlayer p,Monster m,float dmg){m.hurt(p.damageSources().indirectMagic(p,p),dmg);}
    static int interval(ServerPlayer p,int ticks){return has(p,"连奏")?(int)Math.ceil(ticks*1.05):ticks;}
    static boolean strike(ServerPlayer p,Combat a){
        int k=at(p,MAINHAND);
        if(BloomPower.attack(p,a,k))return true;
        if(k<41||k>=50||k==47)return false;
        var v=stats(p);if(v.charge>0)return true;
        if(v.lastKind!=k){v.round=0;v.lastKind=k;}
        int range=switch(k){case 41,44->13;case 48->16;default->3;};
        int ticks=switch(k){case 41,44->26;case 42->30;case 43->48;case 45->20;case 46->40;case 48->16;default->24;};
        if(k==48&&++v.round%5==0)ticks+=30;
        p.getCooldowns().addCooldown(p.getMainHandItem().getItem(),interval(p,ticks));
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
        if(k==43||k==46){v.charge=k==43?16:12;v.charging=k;return true;}
        var m=aim(p,range+(has(p,"长须")?1:0));if(m==null)return true;
        int d=switch(k){case 42->8;case 44->5;case 48->v.round%5==0?9:4;case 49->7;default->6;};
        if(k==45&&m.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)&&v.main<=p.tickCount){d+=5;v.main=p.tickCount+100;}
        a.counted=false;
        if(hit(p,a,m,d,false)){
            if(k==49&&v.dark&&p.level().canSeeSky(p.blockPosition())&&v.main<=p.tickCount){p.heal(3);v.dark=false;v.main=p.tickCount+160;}
            if(k!=48&&++v.round%3==0){
                if(k==41)pull(p,m);
                if(k==42||k==44)for(var x:around(p,m.position(),k==42?4:2))if(x!=m)hurtMob(p,x,k==42?5:4);
            }
        }
        return true;
    }
    static void pull(ServerPlayer p,Monster m){
        if(!boss(m)){var d=p.position().subtract(m.position()).normalize();m.push(d.x*.84,.19,d.z*.84);}
        if(at(p,HEAD)==29&&stats(p).hat<=p.tickCount){stats(p).bonus=p.tickCount+60;stats(p).hat=p.tickCount+160;}
    }
    static void attribute(ServerPlayer p,Attribute key,String id,double amount,boolean percent){
        var a=p.getAttribute(key);if(a==null)return;
        var uid=UUID.nameUUIDFromBytes(("tnc.bloom."+id).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var old=a.getModifier(uid);
        if(old!=null&&old.getAmount()==amount)return;
        if(old!=null)a.removeModifier(uid);
        if(amount!=0)a.addTransientModifier(new AttributeModifier(uid,id,amount,percent?AttributeModifier.Operation.MULTIPLY_TOTAL:AttributeModifier.Operation.ADDITION));
    }
    static void tick(ServerPlayer p){
        BloomField.scan(p);
        if(!states5.containsKey(p)&&kind(p.getMainHandItem())<0&&kind(p.getOffhandItem())<0&&kind(p.getItemBySlot(HEAD))<0&&kind(p.getItemBySlot(CHEST))<0)return;
        var v=stats(p);int h=at(p,HEAD),c=at(p,CHEST),k=at(p,MAINHAND);
        BloomPower.advance(p,h,c,k);
        if(p.tickCount%10==0){
            attribute(p,Attributes.MAX_HEALTH,"dew",has(p,"朝露")?-1:0,false);
            attribute(p,Attributes.ARMOR,"armor",(has(p,"厚萼")?1:0)-(has(p,"顺风")?1:0)+(h>=20?1:0)+(c>=30?1:0),false);
            attribute(p,Attributes.MOVEMENT_SPEED,"speed",(has(p,"顺风")?.05:0)-(has(p,"厚萼")?.03:0)-(has(p,"迟霜")&&p.isSprinting()?.04:0)+(BloomField.awake(p,CHEST,2)&&v.run>=40?.12:0)+(c==37&&BloomPower.cycle(p).reload>p.tickCount?.15:0),true);
        }
        if(!p.isAlive()||p.isSpectator()||com.tnc.tnc.combat.DownedCombat.isDowned(p)){states5.remove(p);return;}
        v.run=p.isSprinting()?v.run+1:0;v.peace++;
        v.still=p.getDeltaMovement().horizontalDistanceSqr()<.0004?v.still+1:0;
        if(k==49&&!p.level().canSeeSky(p.blockPosition()))v.dark=true;
        if(h==23&&v.hat<=p.tickCount&&p.tickCount%5==0)for(var m:around(p,p.position(),3))if(m.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)){slow(m,20,6);v.hat=p.tickCount+200;break;}
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!(e.getSource().getEntity() instanceof Monster m)||!enemy(p,m))return;
        var v=stats(p);int t=p.tickCount,h=at(p,HEAD),c=at(p,CHEST);
        boolean shot=e.getSource().is(DamageTypeTags.IS_PROJECTILE);
        boolean front=p.getLookAngle().dot(m.position().subtract(p.position()).normalize())>.25;
        float d=e.getAmount();
        if(has(p,"轻絮"))d*=shot?.88f:1.06f;
        if(has(p,"倒刺")){if(shot)d*=1.05f;else if(v.thorns<=t){hurtMob(p,m,2);v.thorns=t+100;}}
        d=BloomPower.defend(p,m,d,shot,front);
        if(v.hat<=t)switch(h){
            case 20->{if(shot&&p.level().canSeeSky(p.blockPosition())){d-=6;v.hat=t+240;}}
            case 24->{if(v.peace>=300){p.heal(2);var f=friend(p);if(f!=p)f.heal(2);v.hat=t+300;}}
            case 25->{if(!shot){hurtMob(p,m,6);v.hat=t+120;}}
            case 27->{if(shot){d-=3;for(var x:around(p,p.position(),3))slow(x,40,1);v.hat=t+160;}}
        }
        if(v.coat<=t)switch(c){
            case 30->{if(v.still>=40){d-=4;hurtMob(p,m,4);v.coat=t+160;}}
            case 31->{if(!shot){hurtMob(p,m,4);p.heal(1);v.coat=t+100;}}
            case 32->{if(front){d-=3;v.coat=t+140;}}
            case 33->{if(v.run>=40){p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,60));v.coat=t+200;}}
            case 35->{if(BloomPower.cycle(p).wind>0){d-=4;v.coat=t+120;}}
            case 36->{v.center=p.position();v.cloud=60;v.coat=t+240;}
            case 38->{if(v.peace>=240){p.heal(3);slow(m,40,1);v.coat=t+240;}}
        }
        v.peace=0;e.setAmount(Math.max(0,d));
    }
    @SubscribeEvent public static void heal(LivingHealEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&at(p,CHEST)==34&&p.getHealth()<p.getMaxHealth()&&p.level().canSeeSky(p.blockPosition())&&stats(p).coat<=p.tickCount){
            stats(p).coat=p.tickCount+200;shield(friend(p),3);
        }
    }
}

