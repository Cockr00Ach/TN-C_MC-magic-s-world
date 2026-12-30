package com.tnc.tnc.life.routes;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import static com.tnc.tnc.life.routes.RouteContent.item;

/** Animal origin is a subdivision of real mana, independent of its elemental affinity. */
public final class PulsePress {
    private static final String KEY="PastureCharge";
    public static int balance(RouteNodeEntity n){
        return Math.max(0,Math.min(n.mana,n.getPersistentData().getInt(KEY)));
    }
    public static void mark(RouteNodeEntity n,int count){
        if(count<=0)return;
        n.getPersistentData().putInt(KEY,Math.min(n.mana,balance(n)+count));
        n.setChanged();
    }
    public static void debit(RouteNodeEntity n,int count){
        var t=n.getPersistentData();
        if(count<=0||!t.contains(KEY))return;
        int rest=Math.min(n.mana,t.getInt(KEY)-count);
        if(rest>0)t.putInt(KEY,rest);else t.remove(KEY);
    }
    static int room(RouteNodeEntity n){
        if(FlowFuse.open(n))return 0;
        return Math.max(0,1800+Math.min(600,balance(n))-n.mana);
    }
    private static boolean ready(ServerLevel l,RouteNodeEntity n){
        for(var d:Direction.values()){
            var at=n.getBlockPos().relative(d);
            if(l.hasChunkAt(at)&&l.getBlockEntity(at) instanceof RouteNodeEntity p
                    &&p.kind()==RouteKind.RESONANCE&&n.owner!=null&&n.owner.equals(p.owner)
                    &&p.getPersistentData().getBoolean("PulseCalibrated"))return true;
        }
        return false;
    }
    static void tick(ServerLevel l,RouteNodeEntity n){
        if(CrownTrial.active(n)){CrownTrial.tick(l,n);return;}
        if(FlowFuse.open(n)){n.status="种荚断流 · 压力 "+n.getPersistentData().getInt("WorkshopPressure")+"% · ≤30%时潜行空手复位";return;}
        if(PressureBriar.hinder(l,n))return;
        if(n.getPersistentData().getInt("WorkshopPressure")>=100){
            n.status="工坊满压 · 请给储池泄压或灌溉稳压花坛";return;
        }
        if(RealmRoots.forge(l,n))return;
        var inv=n.inventory;
        var metal=inv.getItem(0);var film=inv.getItem(1);var silk=inv.getItem(2);
        var out=inv.getItem(4);
        if(film.is(item("pulse_core"))&&metal.is(item("radiant_gold"))&&metal.getCount()>=2&&silk.isEmpty()){
            n.progress=0;
            if(!out.isEmpty()){n.status="先取走出炉物";return;}
            if(!ready(l,n)||!n.spend(800)){n.status="远征蓄能匣 · 需共鸣台与800 M";return;}
            metal.shrink(2);film.shrink(1);inv.setItem(4,new ItemStack(item("trail_pack")));n.setChanged();
            n.status="远征蓄能匣 · 出炉";return;
        }
        if(!metal.is(item("radiant_gold"))||metal.getCount()<2||!film.is(item("foldleaf_film"))
                ||!silk.is(item("dewgrass_thread"))||silk.getCount()<2){
            if(n.progress!=0){n.progress=0;n.setChanged();}
            n.status="依次放曜纹金×2、折叶膜×1、露丝×2";return;
        }
        if(!out.isEmpty()&&(!out.is(item("pulse_core"))||out.hasTag()||out.getCount()+3>out.getMaxStackSize())){
            n.status="请为三枚脉核腾出空间";return;
        }
        if(!ready(l,n)){n.status="紧邻自己的共鸣台，先凝结一次异兽馈赠";return;}
        if(balance(n)<600||n.mana<2400){
            n.status="兽息 "+Math.min(600,balance(n))+"/600 · 蓄魔 "+n.mana+"/2400";return;
        }
        var pos=n.getBlockPos();
        if(n.progress<6){
            n.getPersistentData().putLong("LastStroke",l.getGameTime());
            n.status="锻压 "+(++n.progress)+" / 6";n.setChanged();
            l.playSound(null,pos,SoundEvents.PISTON_EXTEND,SoundSource.BLOCKS,.35f,.7f+n.progress*.08f);
            return;
        }
        if(!n.spend(2400)){n.status="等待预留魔力释放";return;}
        metal.shrink(2);film.shrink(1);silk.shrink(2);
        if(out.isEmpty())inv.setItem(4,new ItemStack(item("pulse_core"),3));else out.grow(3);
        n.progress=0;n.status="兽鸣脉核 ×3 · 出炉";n.setChanged();
        l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.9f,1.3f);
        l.sendParticles(ParticleTypes.WAX_OFF,pos.getX()+.5,pos.getY()+.4,pos.getZ()+.5,14,.23,.07,.23,.03);
    }
}
