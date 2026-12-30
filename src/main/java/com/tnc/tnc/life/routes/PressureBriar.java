package com.tnc.tnc.life.routes;

import java.util.List;
import net.minecraft.server.level.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;

/** Two independent roots on the press. Never replace blocks or change the recipe inventory. */
final class PressureBriar {
    static final String MASK="PressureRoots";
    static int roots(RouteNodeEntity n){return n.getPersistentData().getInt(MASK)&3;}
    private static void set(ServerLevel l,RouteNodeEntity n,int mask){
        n.getPersistentData().putInt(MASK,mask);
        n.setChanged();
        l.sendBlockUpdated(n.getBlockPos(),n.getBlockState(),n.getBlockState(),2);
    }
    static void surge(ServerLevel l,List<RouteNodeEntity> nodes){
        if(l.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL)return;
        RouteNodeEntity target=null;
        for(var n:nodes)if(n.kind()==RouteKind.PULSE_PRESS){
            if(CrownTrial.active(n)||roots(n)!=0||n.getPersistentData().getLong("ThornRest")>l.getGameTime())return;
            if(target==null||n.inRate>target.inRate)target=n;
        }
        if(target==null)return;
        target.getPersistentData().putLong("ThornStart",l.getGameTime());
        target.getPersistentData().putLong("ThornRest",l.getGameTime()+3600);
        set(l,target,3);
        l.playSound(null,target.getBlockPos(),SoundEvents.BONE_MEAL_USE,SoundSource.BLOCKS,.95f,.6f);
    }
    static boolean hinder(ServerLevel l,RouteNodeEntity n){
        if(roots(n)==0)return false;
        long age=l.getGameTime()-n.getPersistentData().getLong("ThornStart");
        if(age>=1200||age<0||l.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL){
            set(l,n,0);return false;
        }
        var p=n.getBlockPos();
        if(age<100)l.sendParticles(ParticleTypes.CRIT,p.getX()+.5,p.getY()+.55,p.getZ()+.5,6,.28,.18,.38,.01);
        if((age/20)%2==0){
            n.status="魔化荆棘 · 剪刀剪断须根";
            return true;
        }
        return false;
    }
    static boolean prune(ServerPlayer player,RouteNodeEntity n,InteractionHand hand,boolean south){
        if(n.kind()!=RouteKind.PULSE_PRESS||roots(n)==0)return false;
        var tool=player.getItemInHand(hand);
        boolean fire=tool.is(Items.FLINT_AND_STEEL);
        if(!fire&&!tool.is(Items.SHEARS))return false;
        int mask=roots(n);
        int bit=south?2:1;
        if((mask&bit)==0)bit=mask;
        int left=fire?0:mask&~bit;
        var l=player.serverLevel();
        long age=l.getGameTime()-n.getPersistentData().getLong("ThornStart");
        set(l,n,left);
        if(!player.isCreative())tool.hurtAndBreak(1,player,p->p.broadcastBreakEvent(hand));
        if(left==0&&!fire&&age>=0&&age<100){
            var loot=new ItemStack(RouteContent.item("mutant_thorn"));
            if(!player.getInventory().add(loot))player.drop(loot,false);
        }
        l.playSound(null,n.getBlockPos(),fire?SoundEvents.FIRE_EXTINGUISH:SoundEvents.SHEEP_SHEAR,SoundSource.BLOCKS,.8f,1.2f);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(left==0?"须根清除 · 恢复锻压":"另一侧还有一簇荆棘"),true);
        return true;
    }
}
