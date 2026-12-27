package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorWeaponRanks;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

/** Tick once per visible player, never once per armor layer or render pass. */
final class WarriorHandling {
    private static final WeakHashMap<Player,WarriorHandling> STATES=new WeakHashMap<>();
    private final Item item;
    private final HandlingStyle style;
    private final boolean staff;
    private int dance=StaffFlower.LONG;
    private StaffFlower lastFlower=StaffFlower.REST, flower=lastFlower;
    private int age,quiet,recovery=100,landing=100,variant;
    private boolean grounded,busy,running;
    private float run,brake;
    private HandlingStyle.Frame previous=HandlingStyle.Frame.REST,current=previous;
    private float lastSpin,spin;

    private WarriorHandling(Player player,HandlingStyle style) {
        item=player.getMainHandItem().getItem();
        this.style=style;
        staff=style==HandlingStyle.STAFF && "qimei_staff".equals(ForgeRegistries.ITEMS.getKey(item).getPath());
        grounded=player.onGround();
    }

    static void tick() {
        var mc=Minecraft.getInstance();
        if(mc.level==null){STATES.clear();return;}
        if(mc.isPaused())return;
        for(var p:mc.level.players()){
            var stack=p.getMainHandItem();
            var s=STATES.get(p);
            if(s==null || s.item!=stack.getItem()){
                if(s!=null)STATES.remove(p);
                if(stack.isEmpty())continue;
                var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
                if(id==null || !"tnc".equals(id.getNamespace()))continue;
                var branch=WarriorWeaponRanks.branch(stack);
                if(branch==null)continue;
                s=new WarriorHandling(p,HandlingStyle.select(id.getPath(),branch));
                STATES.put(p,s);
            }
            s.advance(p);
        }
    }

    private int inspection;
    static void inspect(Player player) {
        var state=STATES.get(player);
        if(state!=null && !state.busy && state.inspection==0)state.inspection=46;
    }

    private void advance(Player p) {
        previous=current;
        lastSpin=spin;
        float speed=Math.min(1,p.walkAnimation.speed(1));
        boolean sprint=p.isSprinting() && speed>.12f;
        brake=running && !sprint?run:brake*.64f;
        running=sprint;
        run+=((sprint?1:0)-run)*.34f;
        landing=!grounded && p.onGround()?0:Math.min(100,landing+1);
        grounded=p.onGround();
        boolean attack=WarriorAnimationClient.active(p.getId())!=null || p.swinging
                || p.isUsingItem() && style==HandlingStyle.BOW;
        boolean blocked=attack || p.isUsingItem() || p.isSwimming() || p.isPassenger()
                || p.isFallFlying() || p.isVisuallyCrawling() || p.isSleeping() || p.hurtTime>0;
        if(busy && !blocked){recovery=0;variant++;}
        else recovery=Math.min(100,recovery+1);
        busy=attack;
        if(blocked){
            inspection=0;
            age=100;quiet=0;recovery=100;
            current=previous=HandlingStyle.Frame.REST;
            lastSpin=spin=0;
            dance=StaffFlower.LONG;
            flower=lastFlower=StaffFlower.REST;
            return;
        }
        boolean resting=grounded && speed<.05f && !p.isCrouching() && recovery>24;
        quiet=resting?(quiet+1)%260:0;
        float idle=quiet-85;

        if(!resting)idle=0;
        if(inspection>0){
            idle=46-inspection--;
            quiet=0;
            if(staff && idle==0)dance=0;
        }
        float stride=(float)Math.sin(p.walkAnimation.position(1)*.6662f)*speed;
        float breath=(float)Math.sin(p.tickCount*.082f);
        current=style.sample(age,staff?0:idle,staff?100:recovery,landing,run,brake,stride,breath);
        if(inspection==0 && !resting && recovery>24 && age>20)current=previous.blend(current,.4f);
        if(age==0)previous=current;
        age=Math.min(100,age+1);
        if(staff){
            lastFlower=flower;
            if(quiet==85){dance=0;variant++;}
            else dance=Math.min(StaffFlower.LONG,dance+1);
            flower=dance<StaffFlower.LONG?StaffFlower.sample(dance,true,variant)
                    :StaffFlower.sample(recovery,false,variant);
            spin=flower.spin();
            if(flower==StaffFlower.REST)lastSpin=0;
        }else spin=style.spin(recovery,variant);
        if(recovery==0)lastSpin=0;
    }

    static WarriorHandling get(Player p){
        var s=STATES.get(p);
        return s!=null && s.item==p.getMainHandItem().getItem() && !p.isUsingItem()
                && !p.swinging && WarriorAnimationClient.active(p.getId())==null?s:null;
    }

    StaffFlower flower(float partial){return lastFlower.blend(flower,partial);}

    HandlingStyle.Frame frame(float partial){
        var f=previous.blend(current,partial);
        var a=flower(partial);
        if(a==StaffFlower.REST)return f;
        return new HandlingStyle.Frame(f.pitch()+a.bank()*.34f,f.yaw()+a.bank(),
                f.roll()*(1-.55f*a.release()),f.lift()+a.rise(),f.reach()+a.push(),f.inward()+a.cross(),
                f.brace()+a.release()*.38f);
    }
    float release(float partial){
        if(staff)return flower(partial).release();
        if(style.spin(9,0)==0)return 0;
        float t=recovery-1+partial;
        float x=Math.max(0,Math.min(1,Math.min(t/3,(style.ticks+8+(style==HandlingStyle.LANCE || style==HandlingStyle.HOOK
                || (variant&2)!=0 && (style==HandlingStyle.JIAN || style==HandlingStyle.SABRE) ? 10 : 0)-t)/3)));
        return x*x*(3-2*x);
    }

    float spin(float partial){return lastSpin+(spin-lastSpin)*partial;}
}
