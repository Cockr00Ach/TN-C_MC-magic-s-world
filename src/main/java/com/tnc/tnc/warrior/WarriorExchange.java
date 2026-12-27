package com.tnc.tnc.warrior;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import com.tnc.tnc.warrior.WarriorWeaponRanks.Branch;

/** One exchange per combatant. Never retain a target entity across world changes. */
final class WarriorExchange {
    private int prey=-1, strikes;
    private long until, lastAir=Long.MIN_VALUE, lastFinish=Long.MIN_VALUE, lastClash=Long.MIN_VALUE;
    private ItemStack weapon;
    boolean perfect;
    private long leftAt=Long.MIN_VALUE;
    void left(LivingEntity t,long now){if(prey==t.getId())leftAt=now;}
    boolean tracking(LivingEntity t,long now){return prey==t.getId() && leftAt==now;}
    private ItemStack guard;

    static boolean precise(long age) { return age>=0 && age<=5; }
    static boolean vulnerable(float hp,float max) { return hp>0 && hp<=Math.min(14,max*.18f); }
    static WarriorAnimation finish(Branch b) {
        return switch(b) {
            case LONGSWORD -> WarriorAnimation.SWORD_COUNTER;
            case GREATSWORD -> WarriorAnimation.GS_RIFT;
            case HAMMER -> WarriorAnimation.HM_RUIN;
            case SCYTHE -> WarriorAnimation.SCYTHE_EXECUTE;
            case HALBERD -> WarriorAnimation.SPEAR_RETURN;
            case SPEAR -> WarriorAnimation.SPEAR_DRAGON;
            case BOW -> WarriorAnimation.BOW_PIERCE;
        };
    }
    void contact(ServerPlayer p,Mob mob,boolean precise) {
        perfect=precise;
        guard=p.getMainHandItem();
        if(!perfect)return;
        var at=p.getEyePosition().lerp(mob.getEyePosition(),.3);
        WarriorImpactPacket.focus(p,at,false);
        p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK,at.x,at.y,at.z,14,.19,.13,.19,.17);
        p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.ANVIL_LAND,SoundSource.PLAYERS,.36f,1.85f);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("§6✦ 完美振刀"),true);
    }
    boolean riposte(ServerPlayer p) {
        boolean ok=perfect && p.getMainHandItem()==guard;
        perfect=false;
        guard=null;
        var b=WarriorWeaponRanks.branch(p.getMainHandItem());
        if(ok && b!=null) WarriorAnimationPacket.broadcast(p,finish(b),14);
        return ok && b!=null;
    }
    boolean clash(ServerPlayer p,LivingEntity t,long now) {
        if(!(t instanceof WeaponChampionEntity boss) || WarriorComboService.elapsed(now,lastClash)<14
                || !boss.crossBlades(p))return false;
        lastClash=now;
        var at=p.getEyePosition().lerp(t.getEyePosition(),.45);
        p.serverLevel().sendParticles(ParticleTypes.CRIT,at.x,at.y,at.z,10,.2,.12,.2,.15);
        p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.ANVIL_PLACE,SoundSource.PLAYERS,.52f,1.62f);
        WarriorImpactPacket.send(p,at,1);
        WarriorActionCue.GUARD_LOWER.play(p,5);
        Vec3 recoil=p.position().subtract(t.position()).multiply(1,0,1).normalize().scale(.26);
        p.push(recoil.x,.08,recoil.z);
        p.hurtMarked=true;
        return true;
    }
    boolean execute(ServerPlayer p,LivingEntity t,long now) {
        return t instanceof Enemy && t instanceof Mob && !(t instanceof WeaponChampionEntity)
            && t.canChangeDimensions() && vulnerable(t.getHealth(),t.getMaxHealth())
            && WarriorComboService.elapsed(now,lastFinish)>=30
            && p.distanceToSqr(t)<=(WarriorWeaponRanks.branch(p.getMainHandItem())==Branch.BOW?900:25)
            && WarriorWeaponRanks.branch(p.getMainHandItem())!=null;
    }
    void kill(ServerPlayer p,LivingEntity t,long now) {
        lastFinish=now;
        var branch=WarriorWeaponRanks.branch(p.getMainHandItem());
        if(branch==null)return;
        WarriorAnimationPacket.broadcast(p,finish(branch),19);
        WarriorImpactPacket.focus(p,t.getBoundingBox().getCenter(),true);
        p.serverLevel().playSound(null,t.blockPosition(),SoundEvents.PLAYER_ATTACK_CRIT,SoundSource.PLAYERS,1.2f,.61f);
    }
    boolean air(ServerPlayer p,LivingEntity t,WarriorMove move,long now) {
        if(!(t instanceof Enemy) || !(t instanceof Mob) || !t.isAlive() || t instanceof WeaponChampionEntity
                || t.getBbHeight()>=4 || !t.canChangeDimensions() || p.isPassenger() || p.isFallFlying()
                || p.distanceToSqr(t)>25 || WarriorComboService.elapsed(now,lastAir)<3)return false;
        boolean start=move==WarriorMove.RIGHT && p.isShiftKeyDown() && p.onGround() && t.onGround();
        if(!start && (t.getId()!=prey || now>until || t.onGround() || weapon!=p.getMainHandItem()))return false;
        if(start){prey=t.getId();strikes=0;until=now+32;weapon=p.getMainHandItem();}
        lastAir=now;
        boolean slam=!start && (move==WarriorMove.HORIZONTAL || ++strikes>=3);
        Vec3 chase=t.position().subtract(p.position()).multiply(1,0,1);
        chase=chase.normalize().scale(Math.min(.48,Math.max(0,chase.length()-1.6)*.28));
        t.setDeltaMovement(0,start?.87:slam?-1.34:.32,0);
        t.hurtMarked=true;
        p.setDeltaMovement(chase.x,start?.72:slam?-.66:.26,chase.z);
        p.hurtMarked=true;
        if(slam){prey=-1;weapon=null;}
        WarriorAnimationPacket.broadcast(p,start?WarriorAnimation.SWORD_SWALLOW:
            slam?WarriorAnimation.OVERHEAD_SMASH:WarriorAnimation.THRUST_DASH,9);
        WarriorImpactPacket.hit(p,t,slam,p.getEyePosition());
        return true;
    }
    static void swing(ServerPlayer p,boolean finisher) {
        var b=WarriorWeaponRanks.branch(p.getMainHandItem());
        if(b==null || b==Branch.BOW)return;
        boolean heavy=b==Branch.HAMMER || b==Branch.GREATSWORD;
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(p.getMainHandItem().getItem());
        String name=id==null?"":id.getPath();
        boolean wood=name.contains("wood") || name.contains("staff");
        float speed=(float)Math.min(.3,p.getDeltaMovement().length()*.4);
        p.serverLevel().playSound(null,p.blockPosition(),wood?SoundEvents.BAMBOO_HIT:
            heavy?SoundEvents.PLAYER_ATTACK_STRONG:b==Branch.SPEAR||b==Branch.HALBERD?
            SoundEvents.TRIDENT_THROW:SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,
            finisher?.86f:.46f,(heavy?.63f:name.contains("rapier")?1.52f:1.05f)+speed);
        var dir=p.getLookAngle().multiply(1,0,1).normalize();
        var side=new Vec3(dir.z,0,-dir.x);
        var level=p.serverLevel();
        for(int i=-2;i<=2;i++) {
            Vec3 at=p.position().add(dir.scale(1.8-.16*i*i)).add(side.scale(.7*i));
            var pos=net.minecraft.core.BlockPos.containing(at);
            var block=level.getBlockState(pos);
            if(level.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(),at.add(0,.4,0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p))
                    .getType()!=net.minecraft.world.phys.HitResult.Type.MISS)continue;
            if(block.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                    || level.getFluidState(pos.below()).is(net.minecraft.tags.FluidTags.WATER))
                level.sendParticles(ParticleTypes.SPLASH,at.x,at.y+.12,at.z,4,.15,.08,.15,.08);
            else if(block.is(net.minecraft.world.level.block.Blocks.GRASS) || block.is(net.minecraft.world.level.block.Blocks.FERN)) {
                if(p.mayInteract(level,pos) && !p.blockActionRestricted(level,pos,p.gameMode.getGameModeForPlayer())
                        && net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(level,p.gameMode.getGameModeForPlayer(),p,pos)>=0)
                    level.destroyBlock(pos,false,p);
            } else if(heavy && finisher && level.getBlockState(pos.below()).isSolidRender(level,pos.below()))
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                    level.getBlockState(pos.below())),at.x,at.y+.08,at.z,4,.22,.12,.22,.16);
        }
    }
}
