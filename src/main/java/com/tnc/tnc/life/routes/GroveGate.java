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

final class GroveGate {
    record Offer(String name,String a,int amount,String b,int count,String output,int qty){}
    static final Offer[] DEALS={
        new Offer("林庭","ember_glaze",2,"mist_cloth",1,"moon_resin",2),
        new Offer("石砧","sealed_tile",4,"loom_filament",2,"spring_leaf",1),
        new Offer("潮庭","reflux_dew",1,"rune_vellum",2,"tide_bead",1)};
    private static int number(ServerPlayer p,String id,int remove){
        int num=0;
        for(var s:p.getInventory().items)if(s.is(item(id))&&!s.hasTag()){
            num+=s.getCount();
            int take=Math.min(remove,s.getCount());s.shrink(take);remove-=take;
        }
        return num;
    }
    static void use(ServerPlayer p,RouteNodeEntity n,InteractionHand hand){
        var t=n.getPersistentData();var data=SoulBloom.record(p);
        long now=p.server.overworld().getGameTime(),day=now/24000;
        boolean open=t.getLong("MarketEnd")>now;
        int i=Math.floorMod(t.getInt("Visitor"),3);
        var held=p.getItemInHand(hand);
        if(!open){
            if(p.isShiftKeyDown()&&data.getInt("Treaty")==7){
                i=(i+1)%3;t.putInt("Visitor",i);n.setChanged();
                tell(p,"下位访客 · "+DEALS[i].name);return;
            }
            if(!held.is(item("rune_vellum"))){tell(p,"手持铭纹纸回信 · "+DEALS[i].name+" · 开门200 M");return;}
            if(!n.spend(200)){tell(p,"开门需要200 M");return;}
            if(!p.isCreative())held.shrink(1);
            t.putLong("MarketEnd",now+1200);t.remove("Quote");n.setChanged();
        }else if(p.isShiftKeyDown()){
            t.putLong("MarketEnd",0);t.putInt("Visitor",(i+1)%3);t.remove("Quote");n.setChanged();
            tell(p,"已闭门 · 下位访客 "+DEALS[(i+1)%3].name);return;
        }
        var d=DEALS[i];String key="GroveDeals"+i;
        if(data.getLong("GroveDay")!=day){
            data.putLong("GroveDay",day);for(int j=0;j<3;j++)data.remove("GroveDeals"+j);
        }
        int used=data.getInt(key);
        String offer=d.name+" · "+label(d.a)+"×"+d.amount+" ＋ "+label(d.b)+"×"+d.count+" → "+label(d.output)+"×"+d.qty+" · 40 M · 余"+(3-used)+"笔";
        if(!open||!held.isEmpty()||t.getLong("Quote")<=now){
            t.putLong("Quote",now+160);n.setChanged();
            p.sendSystemMessage(Component.literal(offer+" · 八秒内空手右击成交，潜行右击闭门换客"));return;
        }
        t.remove("Quote");n.setChanged();
        if(used>=3){tell(p,"今日已满三笔");return;}
        if(number(p,d.a,0)<d.amount||number(p,d.b,0)<d.count){tell(p,"材料不足 · "+offer);return;}
        if(p.getInventory().getFreeSlot()<0){tell(p,"请先腾出一格行囊");return;}
        if(!n.spend(40)){tell(p,"每笔交易需要40 M");return;}
        number(p,d.a,d.amount);number(p,d.b,d.count);
        p.getInventory().placeItemBackInInventory(new ItemStack(item(d.output),d.qty));
        int old=data.getInt("Treaty"),mask=old|(1<<i);
        data.putInt("Treaty",mask);data.putInt(key,used+1);
        if(mask==7&&old!=7){
            RouteProgress.award(p,"workshop/treaty");var flag=new ItemStack(Items.GREEN_BANNER);flag.setHoverName(Component.literal("三城盟约"));
            p.getInventory().placeItemBackInInventory(flag);
            p.sendSystemMessage(Component.literal("三城盟约 · 闭门时潜行右击可自选访客"));
        }
        tell(p,"成交 · "+label(d.output)+"×"+d.qty+" · 商路 "+Integer.bitCount(mask)+"/3");
    }
    static String label(String key){return item(key).getDescription().getString();}
    static void tell(ServerPlayer p,String text){p.displayClientMessage(Component.literal(text),true);}
    static void tick(ServerLevel l,RouteNodeEntity n){
        var t=n.getPersistentData();long end=t.getLong("MarketEnd");
        if(end<=0)return;
        if(end<=l.getGameTime()){
            t.remove("MarketEnd");t.putInt("Visitor",(t.getInt("Visitor")+1)%3);n.setChanged();return;
        }
        var b=n.getBlockPos();
        l.sendParticles(ParticleTypes.PORTAL,b.getX()+.5,b.getY()+.75,b.getZ()+.5,16,.28,.35,.15,.2);
    }
}
