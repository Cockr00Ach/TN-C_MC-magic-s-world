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
import static com.tnc.tnc.life.routes.RouteContent.item;
import net.minecraft.world.phys.Vec3;

final class CrownTrial {
    static boolean active(RouteNodeEntity n){return n.getPersistentData().contains("CrownEnd");}
    static void sync(RouteNodeEntity n){
        n.setChanged();n.getLevel().sendBlockUpdated(n.getBlockPos(),n.getBlockState(),n.getBlockState(),2);
    }
    static void clear(ServerLevel l,RouteNodeEntity n){
        var t=n.getPersistentData();t.remove("CrownEnd");t.remove("CrownHP");t.remove(PressureBriar.MASK);
        var p=l.getServer().getPlayerList().getPlayer(n.owner);
        if(p!=null&&SoulBloom.record(p).getLong("CrownLock")==t.getLong("CrownToken"))SoulBloom.record(p).remove("CrownLock");sync(n);
    }
    static boolean use(ServerPlayer p,RouteNodeEntity n,InteractionHand h,boolean south){
        if(n.kind()!=RouteKind.PULSE_PRESS)return false;
        var t=n.getPersistentData();var l=p.serverLevel();long now=l.getGameTime();var hand=p.getItemInHand(h);
        if(!active(n)){
            if(!hand.is(item("spore_film")))return false;
            if(t.getInt("WorkshopPressure")<100||PressureBriar.roots(n)!=0||l.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL){
                say(p,"清除荆棘后在满压下诱发 · 需要非和平难度");return true;
            }
            var data=SoulBloom.record(p);
            if(data.getLong("CrownLock")>p.server.overworld().getGameTime()){say(p,"已有孢冠试验在进行");return true;}
            if(!p.isShiftKeyDown()||t.getLong("AskCrown")<=now){
                t.putLong("AskCrown",now+120);say(p,"六秒内潜行再按确认 · 消耗孢膜，留在半径12格内，备好剪刀与剑");return true;
            }
            if(!p.isCreative())hand.shrink(1);
            data.putLong("CrownLock",p.server.overworld().getGameTime()+1800);
            t.putLong("CrownToken",data.getLong("CrownLock"));t.remove("AskCrown");t.putLong("CrownEnd",now+1800);t.putInt("CrownHP",96);
            t.putInt(PressureBriar.MASK,3);sync(n);say(p,"剪除锻压机南北两根，再持剑右击花心！");return true;
        }
        if(t.getLong("CrownEnd")<=now){clear(l,n);return true;}
        int roots=PressureBriar.roots(n);
        if(roots!=0){
            int bit=south?2:1;
            if(!hand.is(Items.SHEARS)||(roots&bit)==0){say(p,"请用剪刀对准"+((roots&1)!=0?"北":"南")+"侧根须");return true;}
            hand.hurtAndBreak(1,p,e->e.broadcastBreakEvent(h));t.putInt(PressureBriar.MASK,roots^bit);
            if(roots==bit)t.putLong("CrownOpen",now+140);
            sync(n);say(p,roots==bit?"花心绽开七秒 · 持剑右击锻压机":"另一侧仍在吸魔");return true;
        }
        if(!(hand.getItem() instanceof SwordItem)||t.getLong("CrownHit")>now||now>=t.getLong("CrownOpen"))return true;
        t.putLong("CrownHit",now+18);
        int hp=t.getInt("CrownHP")-Math.min(16,(int)p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)+3);
        hand.hurtAndBreak(1,p,e->e.broadcastBreakEvent(h));t.putInt("CrownHP",hp);
        if(hp<=0){
            clear(l,n);p.getInventory().placeItemBackInInventory(new ItemStack(item("crown_heart")));
            say(p,"孢冠已净化 · 心核可在守卫母巢中激活");return true;
        }
        n.setChanged();say(p,"孢冠母体 · "+hp+"/96");return true;
    }
    static void say(ServerPlayer p,String s){p.displayClientMessage(Component.literal(s),true);}
    static void tick(ServerLevel l,RouteNodeEntity n){
        var t=n.getPersistentData();long now=l.getGameTime();var b=n.getBlockPos();var p=l.getServer().getPlayerList().getPlayer(n.owner);
        if(p==null||!p.isAlive()||p.level()!=l||!b.closerToCenterThan(p.position(),12)||now>=t.getLong("CrownEnd")||l.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL){
            clear(l,n);return;
        }
        if(PressureBriar.roots(n)==0&&now>=t.getLong("CrownOpen")){t.putInt(PressureBriar.MASK,3);sync(n);}
        int roots=Integer.bitCount(PressureBriar.roots(n));if(roots>0)n.spend(Math.min(n.mana,roots*4));
        long remaining=t.getLong("CrownEnd")-now;
        if(remaining%80>=60){
            t.putLong("Strike",p.blockPosition().asLong());
            l.sendParticles(ParticleTypes.FLAME,p.getX(),p.getY()+.2,p.getZ(),30,.75,.05,.75,.01);
        }else if(remaining%80>=40&&t.contains("Strike")){
            var at=BlockPos.of(t.getLong("Strike"));t.remove("Strike");
            l.sendParticles(ParticleTypes.CRIT,at.getX()+.5,at.getY()+.5,at.getZ()+.5,40,.65,.4,.65,.1);
            if(at.closerToCenterThan(p.position(),1.8))p.hurt(l.damageSources().magic(),6);
        }
        n.status="孢冠母体 "+t.getInt("CrownHP")+"/96 · "+remaining/20+"秒";n.setChanged();
    }
}
