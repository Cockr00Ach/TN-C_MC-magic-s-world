package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;
import static com.tnc.tnc.life.routes.RouteContent.item;

final class GardenRelic extends Item {
    private final String key;
    GardenRelic(String key){
        super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
        this.key=key;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player player,InteractionHand h){
        var stack=player.getItemInHand(h);
        if(player instanceof ServerPlayer p){
            if(key.equals("moon_sail")){
                if(p.onGround()||p.isInWater()||p.isPassenger()){CrownTrial.say(p,"起跳后展开滑帆");return InteractionResultHolder.fail(stack);}
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,100,0));
                var v=p.getLookAngle();p.push(v.x*.55,.08,v.z*.55);p.hurtMarked=true;p.fallDistance=0;
                p.getCooldowns().addCooldown(this,180);
            }else if(key.equals("tide_bead")){
                if(!p.isUnderWater()){CrownTrial.say(p,"右击曜纹储池充能 · 潜水时使用");return InteractionResultHolder.fail(stack);}
                if(!RouteChargeLedger.get(p.serverLevel()).spend(stack,40)){CrownTrial.say(p,"潮息珠不足40 M");return InteractionResultHolder.fail(stack);}
                p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,400,0));p.getCooldowns().addCooldown(this,400);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack,l.isClientSide);
    }
    static boolean interact(ServerPlayer p,RouteNodeEntity n,InteractionHand h){
        var held=p.getItemInHand(h);
        if(held.is(item("tide_bead"))&&n.kind()==RouteKind.RESERVOIR){
            var ledger=RouteChargeLedger.get(p.serverLevel());int draw=Math.min(n.mana,400-ledger.amount(held));
            if(draw>0&&n.spend(draw)){int used=ledger.deposit(held,400,draw);if(used<draw)n.receive(draw-used);}
            CrownTrial.say(p,"潮息珠 · "+ledger.amount(held)+"/400 M");return true;
        }
        if(n.kind()!=RouteKind.PULSE_PRESS||CrownTrial.active(n)||FlowFuse.open(n))return false;
        if(held.is(item("spring_leaf"))){
            if(!n.getPersistentData().getBoolean("SpringDie")){
                if(!p.isCreative())held.shrink(1);n.getPersistentData().putBoolean("SpringDie",true);n.setChanged();
            }
            CrownTrial.say(p,"回弹簧片已安装 · 主手受损工具，副手灵纹铁，潜行右击补缀");return true;
        }
        if(h==InteractionHand.MAIN_HAND&&p.isShiftKeyDown()&&held.isDamaged()&&p.getOffhandItem().is(item("spirit_iron"))){
            if(n.getPersistentData().getInt("WorkshopPressure")>=100||!n.spend(80)){CrownTrial.say(p,"检查压力与80 M储量");return true;}
            int amount=Math.max(1,held.getMaxDamage()/(n.getPersistentData().getBoolean("SpringDie")?3:6));
            held.setDamageValue(Math.max(0,held.getDamageValue()-amount));if(!p.isCreative())p.getOffhandItem().shrink(1);
            CrownTrial.say(p,"已补缀 · 剩余耐久 "+(held.getMaxDamage()-held.getDamageValue()));return true;
        }
        return false;
    }
}
