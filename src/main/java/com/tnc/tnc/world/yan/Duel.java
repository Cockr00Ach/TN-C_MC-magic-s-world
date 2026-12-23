package com.tnc.tnc.world.yan;
import com.tnc.tnc.world.yan.YanPrologue.Scene;
import com.tnc.tnc.magic.StoneScene;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

final class Duel {

    int skip,stage,clock,next,pending;
    int steps;
    boolean elements(){return stage==0;}
    private void speak(Scene s,int line){
        StoneScene.show(s.arena,"duel_word",line,s.boss,s.boss.position(),83);
    }
    private void sound(Scene s,SoundEvent event,float pitch){
        s.arena.playSound(null,s.player.blockPosition(),event,SoundSource.HOSTILE,1,pitch);
    }
    void begin(Scene s){
        stage=-1;
        StoneScene.show(s.arena,"duel_intro",0,s.player,s.boss.position(),DuelRules.INTRO);
        StoneScene.show(s.arena,"duel_word",0,s.boss,s.boss.position(),DuelRules.INTRO/2);

    }
    boolean aimed(Scene s){
        return s.boss.position().add(0,1.35,0).subtract(s.player.getEyePosition()).normalize()
            .dot(s.player.getLookAngle())>.72;
    }
    private final float[] damageBudget=new float[5];

    void recordSpell(int spell){
        damageBudget[spell]=DuelRules.DAMAGE_PER_CAST;
    }

    boolean damage(Scene scene,int spell,float amount){
        if(!elements())return false;
        float damage=DuelRules.allowedDamage(amount,damageBudget[spell]);
        if(damage<=0)return false;
        damageBudget[spell]-=damage;
        scene.boss.setHealth(Math.max(DuelRules.FUSION_HP,scene.boss.getHealth()-damage));
        return true;
    }
    private Vec3 ground;
    private boolean gravityDisabled;
    void land(Scene s){
        if(ground==null)return;
        var p=s.player;
        p.setNoGravity(gravityDisabled);
        if(p.level()==s.arena){
            p.teleportTo(ground.x,ground.y,ground.z);
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance=0;
        }
        s.executionPosition=ground;
        ground=null;
    }
    private void merge(Scene s){
        ground=s.player.position();
        gravityDisabled=s.player.isNoGravity();
        s.executionPosition=ground.add(0,DuelRules.HEIGHT,0);
        s.player.setNoGravity(true);
        s.player.setDeltaMovement(Vec3.ZERO);
        s.player.teleportTo(ground.x,s.executionPosition.y,ground.z);
        stage=1;clock=0;speak(s,1);
        s.player.stopUsingItem();
        StoneScene.show(s.arena,"duel_merge",1,s.player,new Vec3(s.boss.getX(),ground.y,s.boss.getZ()),DuelRules.MERGE_DONE);
        sound(s,SoundEvents.BEACON_ACTIVATE,.65f);
    }
    void hint(Scene s,String msg){s.player.displayClientMessage(Component.literal(msg),true);}
    void beam(Scene s){
        if(stage<2||stage>5||s.age<next||pending>0)return;
        if(!aimed(s)){hint(s,"瞄准衍，长按右键释放");return;}
        next=s.age+65;
        pending=DuelRules.FIRE;
        sound(s,SoundEvents.BEACON_AMBIENT,.66f);
        StoneScene.show(s.arena,"duel_ray",DuelRules.RAYS[stage-2],s.player,s.boss.position(),DuelRules.FIRE+DuelRules.TRAIL);
    }
    void tick(Scene s){
        var p=s.player;var boss=s.boss;
        if(elements()&&boss.getHealth()<=DuelRules.FUSION_HP){
            merge(s);return;
        }
        clock++;
        if(clock==57 && stage>=1 && stage<=5 && stage!=2)
            StoneScene.show(s.arena,"duel_word",stage==1?8:stage+6,p,boss.position(),74);
        if(s.age%100==1)StoneScene.show(s.arena,"duel_sky",0,null,Vec3.atBottomCenterOf(s.entry),100);
        if(stage==-1){
            if(clock==DuelRules.INTRO/2)StoneScene.show(s.arena,"duel_word",12,p,boss.position(),DuelRules.INTRO/2);
            if(clock<DuelRules.INTRO)return;
            stage=0;clock=0;
            hint(s,"对决开始 · 瞄准衍，释放元素魔法");
        }
        if(stage==0){
            if(s.age==169)speak(s,13);
            if(s.age==242)StoneScene.show(s.arena,"duel_word",14,p,boss.position(),82);
            if(s.age==395)speak(s,15);
        }
        if(stage==1){
            if(clock>DuelRules.DROP&&clock<DuelRules.LAND){
                s.executionPosition=ground.add(0,DuelRules.elevation(clock),0);
                p.teleportTo(ground.x,s.executionPosition.y,ground.z);
            }
            for(int i=0;i<5;i++){
                if(clock==DuelRules.summonTick(i))sound(s,SoundEvents.AMETHYST_BLOCK_CHIME,.73f+i*.125f);
            }
            if(clock==DuelRules.MERGE_HIT){
                sound(s,SoundEvents.BEACON_POWER_SELECT,.65f);

            }
            if(clock==DuelRules.DROP)sound(s,SoundEvents.PLAYER_ATTACK_SWEEP,.55f);
            if(clock==DuelRules.LAND){
                land(s);
                sound(s,SoundEvents.GENERIC_EXPLODE,.68f);
                sound(s,SoundEvents.STONE_BREAK,.57f);
            }
            if(clock==DuelRules.MERGE_DONE){
                stage=2;clock=0;s.executionPosition=null;
                p.getInventory().setItem(0,YanPrologueSpells.fusedWand());
                p.getInventory().selected=0;
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
                p.inventoryMenu.broadcastChanges();

            }
            return;
        }
        if(stage==6){
            if(clock==DuelRules.RELEASE)sound(s,SoundEvents.BEACON_DEACTIVATE,.6f);
            if(clock==1){
                p.stopUsingItem();
                boss.triggerAnim("action","playmagic_2");
                StoneScene.show(s.arena,"duel_end",0,p,boss.position(),DuelRules.DEFEAT+7);
                sound(s,SoundEvents.BEACON_POWER_SELECT,.5f);
            }
            if(clock==65)speak(s,6);
            if(clock==129){speak(s,7);sound(s,SoundEvents.LIGHTNING_BOLT_THUNDER,.58f);}
            if(clock==DuelRules.BREAK){

                p.inventoryMenu.broadcastChanges();
                sound(s,SoundEvents.GLASS_BREAK,.55f);
            }
            if(clock==DuelRules.SHATTER){
                YanPrologue.breakOath(p);
                sound(s,SoundEvents.AMETHYST_BLOCK_BREAK,.72f);
            }
            if(clock==DuelRules.SHATTER+13)sound(s,SoundEvents.GENERIC_EXPLODE,.62f);
            if(clock==DuelRules.VANISH)sound(s,SoundEvents.LIGHTNING_BOLT_THUNDER,.78f);
            if(clock>=DuelRules.DEFEAT)YanPrologue.defeat(s);
            return;
        }
        if(pending>0){
            if(--pending==DuelRules.FIRE-DuelRules.CHANT)
                sound(s,SoundEvents.AMETHYST_BLOCK_CHIME,.62f);
            if(pending==0){
                sound(s,SoundEvents.WARDEN_SONIC_BOOM,.82f);
                // Two aimed volleys per threshold. A volley cannot skip the next conversation.
                int floor=DuelRules.floor(stage);
                boss.setHealth(DuelRules.impact(stage,boss.getHealth()));
                if(boss.getHealth()<=floor){
                    speak(s,stage);stage++;clock=0;next=s.age+73;
                    if(stage==6){clock=-28;s.executionPosition=p.position();hint(s,"雷脉封锁 · 无法施法");}
                }
            }
            return;
        }
        int beat=steps++%172;
        if(beat==14){
            boss.triggerAnim("action","playmagic_1");
            StoneScene.show(s.arena,"duel_charge",stage,p,boss.position(),20);
        }
        if(beat==34){
            StoneScene.show(s.arena,"duel_strike",stage,p,boss.position(),22);
            p.hurt(s.arena.damageSources().indirectMagic(boss,boss),8);
            sound(s,SoundEvents.LIGHTNING_BOLT_IMPACT,.85f);
        }
        Vec3 radial=boss.position().subtract(p.position()).multiply(1,0,1);
        double r=radial.length();
        Vec3 n=r<.01?new Vec3(0,0,-1):radial.scale(1/r);
        double pace=DuelRules.pace(beat);
        Vec3 tangent=new Vec3(-n.z,0,n.x);
        Vec3 dest=boss.position().add(tangent.scale(pace)).add(n.scale(max(-.044,min(.044,(12-r)*.014))));
        Vec3 middle=Vec3.atBottomCenterOf(s.entry.offset(0,0,-11));
        Vec3 d=dest.subtract(middle).multiply(1,0,1);
        dest=middle.add(d.length()>32?d.normalize().scale(32):d);
        boss.setDeltaMovement(Vec3.ZERO);boss.setPos(dest.x,dest.y,dest.z);
        float yaw=(float)toDegrees(atan2(n.x,-n.z));
        boss.setYRot(yaw);boss.setYHeadRot(yaw);boss.yBodyRot=yaw;
    }
}
