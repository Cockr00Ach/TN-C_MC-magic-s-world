package com.tnc.tnc.life.routes;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

final class ShellNut {
    static int hp(RouteNodeEntity n){
        var t=n.getPersistentData();
        return t.contains("ShellHP")?Math.max(0,Math.min(48,t.getInt("ShellHP"))):48;
    }
    static Direction front(RouteNodeEntity n){return Direction.from2DDataValue(n.getPersistentData().getInt("ShellFace"));}
    static void refresh(RouteNodeEntity n){
        n.setChanged();
        n.getLevel().sendBlockUpdated(n.getBlockPos(),n.getBlockState(),n.getBlockState(),2);
    }
    static void hold(ServerLevel l,RouteNodeEntity n){
        if(n.owner==null||hp(n)==0)return;
        var pos=n.getBlockPos();
        var dir=front(n);var center=Vec3.atCenterOf(pos);
        var normal=Vec3.atLowerCornerOf(dir.getNormal());
        var plane=center.add(normal.scale(.38));
        var box=new AABB(plane,plane).inflate(dir.getStepX()==0?.8:.09,.01,dir.getStepZ()==0?.8:.09).expandTowards(0,1.45,0).expandTowards(0,-.5,0);
        for(var shot:l.getEntitiesOfClass(Projectile.class,box.inflate(4),p->p.isAlive()&&!p.onGround()
                &&p.getOwner() instanceof Mob enemy&&enemy instanceof Enemy&&!(enemy instanceof OwnableEntity)
                &&!enemy.getPersistentData().hasUUID("CageOwner")&&p.getDeltaMovement().dot(normal)<-.02)){
            var start=shot.position();var end=start.add(shot.getDeltaMovement());
            var hit=box.clip(start,end);
            if(hit.isEmpty()&&!box.contains(start))continue;
            if(!RouteAccess.allowed(l,pos,n.owner))continue;
            var owner=l.getServer().getPlayerList().getPlayer(n.owner);
            if(owner!=null&&owner.isAlliedTo(shot.getOwner()))continue;
            if(l.clip(new ClipContext(start,hit.orElse(start),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,shot)).getType()!=HitResult.Type.MISS)continue;
            int damage=shot instanceof AbstractArrow arrow?(int)Math.ceil(arrow.getBaseDamage()*shot.getDeltaMovement().length()):8;
            strike(l,n,Math.max(1,Math.min(16,damage)));
            shot.discard();
            if(hp(n)==0)return;
        }
    }
    static boolean shield(ServerLevel l,SporeCarrier m,ServerPlayer p){
        Vec3 a=m.getEyePosition(),b=p.getEyePosition();
        var seen=new java.util.HashSet<BlockPos>();
        for(int i=0;i<=32;i++){
            var at=BlockPos.containing(a.lerp(b,i/32.0));
            for(int j=0;j<2;j++){
                var pos=at.below(j);
                if(GardenTactics.intercept(l,pos,p))return true;
                if(!seen.add(pos)||!l.hasChunkAt(pos)||!(l.getBlockEntity(pos) instanceof RouteNodeEntity n)
                        ||n.kind()!=RouteKind.SHELL_NUT||hp(n)==0||!p.getUUID().equals(n.owner)
                        ||!RouteAccess.allowed(l,pos,n.owner))continue;
                if(a.subtract(b).dot(Vec3.atLowerCornerOf(front(n).getNormal()))>0){
                    strike(l,n,8);return true;
                }
            }
        }
        return false;
    }
    private static void strike(ServerLevel l,RouteNodeEntity n,int damage){
        int left=Math.max(0,hp(n)-damage);
        n.getPersistentData().putInt("ShellHP",left);
        n.getPersistentData().putLong("ShellHit",l.getGameTime());
        refresh(n);
        var p=n.getBlockPos();
        l.playSound(null,p,left==0?SoundEvents.SHIELD_BREAK:SoundEvents.SHIELD_BLOCK,SoundSource.BLOCKS,.7f,.8f);
        l.sendParticles(ParticleTypes.CRIT,p.getX()+.5,p.getY()+1,p.getZ()+.5,9,.25,.3,.25,.06);
    }
    static void mend(ServerLevel l,RouteNodeEntity nest,RouteNodeEntity n){
        int health=hp(n);
        var mud=n.inventory.getItem(0);
        if(health<48&&mud.is(RouteContent.item("dream_humus"))&&l.getGameTime()-n.getPersistentData().getLong("ShellHit")>=200&&nest.spend(8)){
            mud.shrink(1);n.getPersistentData().putInt("ShellHP",Math.min(48,health+12));
            n.getPersistentData().putLong("ShellHit",l.getGameTime());refresh(n);
            l.playSound(null,n.getBlockPos(),SoundEvents.BONE_MEAL_USE,SoundSource.BLOCKS,.6f,1.2f);
        }
    }
    static void use(ServerPlayer p,RouteNodeEntity n,InteractionHand hand){
        var held=p.getItemInHand(hand);var mud=n.inventory.getItem(0);
        if(p.isShiftKeyDown()&&held.isEmpty()){
            n.getPersistentData().putInt("ShellFace",p.getDirection().get2DDataValue());refresh(n);
        }else if(held.is(RouteContent.item("dream_humus"))&&mud.getCount()<4){
            if(mud.isEmpty())n.inventory.setItem(0,held.copyWithCount(1));else mud.grow(1);
            if(!p.isCreative())held.shrink(1);
            refresh(n);
        }
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("壳甲 "+hp(n)+"/48 · 梦腐质 "+n.inventory.getItem(0).getCount()+"/4 · 潜行空手调整朝向"),true);
    }
}
