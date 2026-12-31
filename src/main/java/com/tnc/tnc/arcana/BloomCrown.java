package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import static com.tnc.tnc.arcana.BloomBreed.*;
import static com.tnc.tnc.arcana.BloomPower.*;
import static com.tnc.tnc.arcana.BloomMap.*;
import static com.tnc.tnc.arcana.GardenCombat.*;

/** The challenge uses real combat events. One crown per plant, six permanent journal seals. */
public final class BloomCrown {
    private BloomCrown(){}
    public static final List<String> TYPES=List.of("棘","霜","雷","蜜","影","百花");
    public static final String[] GIFTS={"缠住附近三敌 1 秒","霜环持续时间加 3 秒","向旁敌引雷，孤敌则强化下一击","给自己和受伤队友各 4 盾","隐身与加速 3 秒","返 10 共鸣并回 2 血"};
    static final Map<ServerPlayer,Run> runs=new WeakHashMap<>();
    static final class Run {
        UUID plant;String school;
        int end,hits,links,blossoms,missing;
        final Set<UUID> foes=new HashSet<>();
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        void hit(UUID id){if(foes.size()<3)foes.add(id);hits++;}
        boolean done(){return hits>=8&&foes.size()>=3&&Integer.bitCount(links)>=2&&blossoms>=2;}
        String progress(int t){
            return "终花 · "+Math.max(0,(end-t+19)/20)+"s  击 "+Math.min(8,hits)+"/8  敌 "+foes.size()+"/3  招 "+Integer.bitCount(links)+"/2  花 "+blossoms+"/2";
        }
    }
    public static String mark(ItemStack s){
        String k=s.hasTag()?s.getTag().getString("BloomCrown"):"";
        return TYPES.contains(k)?k:"";
    }
    static void begin(ServerPlayer p){
        var run=runs.get(p);
        if(run!=null){message(p,run.progress(p.tickCount));return;}
        var a=p.getMainHandItem();var z=cycle(p);refresh(p,z);
        if(!BloomTrial.main(a)||!owned(p,a)||level(xp(a))<30||BloomField.path(a)==0||z.count!=4||BloomMortar.deployed(p,a)){
            message(p,"§e终花需要已觉醒的 30 级主手和四件共鸣，先收炮");return;
        }
        if(!mark(a).isEmpty()&&!mark(a).equals(z.school)){
            var book=book(p);
            if(!z.school.equals(book.getString("CrownReplace"))||clock(p)>=book.getInt("CrownConfirm")
                ||!stamp(p,a).getTag().getUUID("PlantID").toString().equals(book.getString("CrownID"))){
                book.putString("CrownReplace",z.school);
                book.putString("CrownID",stamp(p,a).getTag().getUUID("PlantID").toString());
                book.putInt("CrownConfirm",clock(p)+80);
                message(p,"完成会替换 "+mark(a)+" 印 · 4 秒内再按确认");return;
            }
            book.remove("CrownConfirm");book.remove("CrownID");book.remove("CrownReplace"); 
        }
        Run r=new Run();r.plant=stamp(p,a).getTag().getUUID("PlantID");
        r.end=p.tickCount+1800;r.dimension=p.level().dimension();r.school=z.school;
        runs.put(p,r);
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal("§6终花 · "+r.school+"系 90 秒内主手命中 8 次、至少 3 个敌人、2 种嫁接、2 次开花。可换副手，保留主株和四件。完成时该系替换原印。"));
    }
    static Run active(ServerPlayer p){
        Run r=runs.get(p);if(r==null)return null;
        var s=p.getMainHandItem();
        if(!BloomMortar.able(p)||p.level().dimension()!=r.dimension||p.tickCount>=r.end||!owned(p,s)
            ||!s.hasTag()||!s.getTag().hasUUID("PlantID")||!r.plant.equals(s.getTag().getUUID("PlantID"))
            ||BloomMortar.deployed(p,s)||level(xp(s))<30||BloomField.path(s)==0)return null;
        refresh(p,cycle(p));return cycle(p).count==4?r:null;
    }
    static void tick(ServerPlayer p){
        if(!runs.containsKey(p))return;
        var r=active(p);
        if(r==null){
            Run old=runs.get(p);
            var held=p.getMainHandItem();
            if(BloomMortar.able(p)&&p.tickCount<old.end&&p.level().dimension()==old.dimension&&owned(p,held)
                &&held.hasTag()&&held.getTag().hasUUID("PlantID")&&old.plant.equals(held.getTag().getUUID("PlantID"))
                &&!BloomMortar.deployed(p,held)&&++old.missing<=80){
                if(old.missing==1)message(p,"切换副手 · 4 秒内补齐四件，期间暂停计分");
                return;
            }
            runs.remove(p);message(p,"§7终花试炼结束 · 检查四件、主株及限时");return;}
        r.missing=0;
        if(!r.done())return;
        var z=cycle(p);
        if(!r.school.equals(z.school)){if(p.tickCount%20==0)message(p,"换回 "+r.school+" 系四件完成试炼");return;}
        runs.remove(p);
        p.getMainHandItem().getOrCreateTag().putString("BloomCrown",r.school);
        var log=book(p);int mask=log.getInt("CrownBook")|1<<TYPES.indexOf(r.school);
        log.putInt("CrownBook",mask);
        p.getInventory().setChanged();
        fx(p,p.getEyePosition(),ParticleTypes.END_ROD,32,.8);
        sound(p,p.position(),SoundEvents.PLAYER_LEVELUP,.75f,1.18f);
        message(p,"§6终花 · "+r.school+"印  "+Integer.bitCount(mask)+"/6");
    }
    static void hit(ServerPlayer p,Monster m){
        var r=active(p);if(r!=null)r.hit(m.getUUID());
    }
    static void link(ServerPlayer p,int index){
        var r=active(p);if(r!=null)r.links|=1<<index;
    }
    static void flower(ServerPlayer p,Cycle z,net.minecraft.world.phys.Vec3 q){
        var r=active(p);if(r!=null)r.blossoms++;
        String type=mark(p.getMainHandItem());
        if(type.isEmpty()||!type.equals(z.school)||level(xp(p.getMainHandItem()))<30||BloomField.path(p.getMainHandItem())==0)return;
        if((book(p).getInt("CrownBook")&63)==63)add(p,4);
        switch(type){
            case "棘"->{for(var x:around(p,q,4))slow(x,20,6);}
            case "霜"->z.ring+=60;
            case "雷"->{var list=around(p,q,5);if(list.size()>=2)BloomTraits.hurtMob(p,list.get(1),5);else z.surgeCrown=p.tickCount+80;}
            case "蜜"->{BloomTraits.shield(p,4);var f=BloomTraits.friend(p);if(f!=p)BloomTraits.shield(f,4);}
            case "影"->{
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY,60));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED,60,1));
            }
            case "百花"->{add(p,10);p.heal(2);}
        }
        for(int i=0;i<24;i++){
            double a=i*Math.PI/12,radius=1.15+.42*Math.cos(6*a);
            fx(p,p.position().add(Math.cos(a)*radius,.5+.35*Math.sin(6*a),Math.sin(a)*radius),
                switch(type){case "棘"->ParticleTypes.COMPOSTER;case "霜"->ParticleTypes.SNOWFLAKE;
                    case "影"->ParticleTypes.PORTAL;case "蜜"->ParticleTypes.WAX_ON;
                    case "雷"->ParticleTypes.ELECTRIC_SPARK;default->ParticleTypes.END_ROD;},1,.03);
        }
    }
    static String hud(ServerPlayer p){
        var r=runs.get(p);
        return r==null?"":"\n§6"+r.progress(p.tickCount);
    }
}
