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
import com.tnc.tnc.arcana.ArcanaRealms;
import net.minecraft.sounds.*;

final class StarEngine {
    static final long LIMIT=8_000_000_000L,COST=12_000_000L;
    static String count(long n){return String.format(Locale.ROOT,"%,d",n);}
    private static String check(ServerLevel l,RouteNodeEntity sun){
        var pos=sun.getBlockPos();var root=RealmRoots.find(l,pos.below(),RouteKind.WORLD_ROOT,sun.owner);
        if(root==null)return "太阳底座应在自己的世界根锚正上方";
        if(RealmRoots.find(l,pos.below(2),RouteKind.SINGULARITY,sun.owner)==null)return "主锚下方需要奇点魔力核心";
        if(!RealmRoots.ready(l,root,false))return "检查相邻枢纽、两座副锚和各12000 M储能";
        for(Direction d:Direction.Plane.HORIZONTAL){
            boolean eastWest=d.getAxis()==Direction.Axis.X;
            if(RealmRoots.find(l,pos.relative(d,4),eastWest?RouteKind.SOLAR:RouteKind.LUNAR,sun.owner)==null)
                return eastWest?"距底座正东、正西各四格放日冕聚焦巨镜":"距底座正南、正北各四格放月华潮汐水盘";
        }
        for(var at:BlockPos.betweenClosed(pos.offset(-2,1,-2),pos.offset(2,6,2)))
            if(!l.hasChunkAt(at)||!l.isEmptyBlock(at))return "太阳上方留出5×6×5净空";
        return "";
    }
    static boolean use(ServerPlayer p,RouteNodeEntity n,InteractionHand hand){
        var l=p.serverLevel();var h=p.getItemInHand(hand);var tag=n.getPersistentData();var b=n.getBlockPos();
        if(n.kind()==RouteKind.DEEP_BANK&&h.is(item("return_pinion"))&&l.dimension()==Level.OVERWORLD){
            if(!n.mayUseOwner(p.getUUID())){RealmRoots.say(p,"只能登记自己的深渊蓄魔阵");return true;}
            var t=h.getOrCreateTag();
            t.putUUID("CampOwner",p.getUUID());t.putLong("Camp",b.asLong());
            p.sendSystemMessage(Component.literal("远征营地已登记 · "+b.toShortString()+" · 四周留出安全落脚处，阵内预留4000 M"));
            return true;
        }
        if(n.kind()==RouteKind.DEEP_BANK){
            if(!h.is(item("fiend_core")))return false;
            if(!p.getOffhandItem().is(item("eclipse_lens"))||hand!=InteractionHand.MAIN_HAND||p.getInventory().countItem(item("star_marrow"))<2){
                RealmRoots.say(p,"主手魔物熔核，副手昼夜透镜，行囊备两枚星髓晶");return true;
            }
            if(!n.spend(24000)){RealmRoots.say(p,"凝根还需 "+count(24000-n.mana)+" M");return true;}
            if(!p.isCreative()){
                h.shrink(1);p.getOffhandItem().shrink(1);
                p.getInventory().clearOrCountMatchingItems(s->s.is(item("star_marrow")),2,p.inventoryMenu.getCraftSlots());
            }
            p.getInventory().placeItemBackInInventory(new ItemStack(item("world_root")));return true;
        }
        if(n.kind()!=RouteKind.ARTIFICIAL_SUN)return false;
        if(!ArcanaRealms.barren(l)){RealmRoots.say(p,"仅可在下界和末地点火");return true;}
        var data=RealmRoots.get(l);
        if(RealmRoots.awakened(l)){
            if(h.is(item("return_pinion"))&&RealmRoots.both(l)&&b.below().equals(data.testSite)){
                var t=h.getTag();
                if(t==null||!t.contains("Camp")||!t.hasUUID("CampOwner")||!t.getUUID("CampOwner").equals(p.getUUID())){
                    RealmRoots.say(p,"先持信标右击主世界自己的深渊蓄魔阵登记营地");return true;
                }
                if(p.isPassenger()||p.isVehicle()||p.isChangingDimension()||!p.isAlive()||p.isSpectator()
                    ||com.tnc.tnc.combat.DownedCombat.isDowned(p)||p.getPersistentData().getLong("RealmCombatUntil")>l.getGameTime()){
                    RealmRoots.say(p,"脱战十秒并离开坐骑后再折跃");return true;
                }
                var home=p.server.overworld();var target=BlockPos.of(t.getLong("Camp"));
                if(!home.getWorldBorder().isWithinBounds(target)||home.isOutsideBuildHeight(target)){RealmRoots.say(p,"营地越界");return true;}
                home.getChunk(target);
                var bank=RealmRoots.find(home,target,RouteKind.DEEP_BANK,p.getUUID());
                if(bank==null){RealmRoots.say(p,"远征营地已失效");return true;}
                BlockPos safe=null;
                for(Direction dir:Direction.Plane.HORIZONTAL){
                    var at=target.relative(dir);
                    if(!home.hasChunkAt(at)||!home.getWorldBorder().isWithinBounds(at)||!RouteAccess.allowed(home,at,p.getUUID())
                        ||!home.getBlockState(at.below()).isFaceSturdy(home,at.below(),Direction.UP)
                        ||!home.isEmptyBlock(at)||!home.isEmptyBlock(at.above())
                        ||home.getBlockState(at.below()).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                        ||!home.noCollision(p,p.getBoundingBox().move(at.getX()+.5-p.getX(),at.getY()-p.getY(),at.getZ()+.5-p.getZ())))continue;
                    safe=at;break;
                }
                if(safe==null){RealmRoots.say(p,"营地四周没有安全落点");return true;}
                if(!bank.spend(4000)){RealmRoots.say(p,"目的地蓄魔阵需备足4000 M");return true;}
                p.teleportTo(home,safe.getX()+.5,safe.getY(),safe.getZ()+.5,p.getYRot(),0);p.fallDistance=0;
                if(p.serverLevel()!=home){bank.receive(4000);return true;}
                RouteProgress.award(p,"realm/return_home");return true;
            }
            RealmRoots.say(p,"永久复魔 · 余量 "+count(data.sunCharge)+" M · 按奇点保留量回供");return true;
        }
        var why=check(l,n);
        if(!why.isEmpty()){RealmRoots.say(p,why);return true;}
        if(h.is(item("dawn_spark"))){
            if(!p.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND).isEmpty()){
                RealmRoots.say(p,"请空出另一只手再持火种点火");return true;
            }
            if(data.testing()){RealmRoots.say(p,"等待本界孤网试炼结束");return true;}
            if(!data.qualified||!b.below().equals(data.testSite)){RealmRoots.say(p,"请先让底下这座主锚通过180秒孤网试炼");return true;}
            if(data.sunCharge<COST){RealmRoots.say(p,"尚缺 "+count(COST-data.sunCharge)+" M");return true;}
            if(tag.getLong("ConfirmSun")<=l.getGameTime()||!p.getUUID().toString().equals(tag.getString("Pilot"))){
                tag.putString("Pilot",p.getUUID().toString());tag.putString("FirstHand",hand.name());
                tag.putLong("ConfirmSun",l.getGameTime()+160);
                p.sendSystemMessage(Component.literal("全界永久复魔 · 消耗一枚初曦火种与 "+count(COST)+" M。松开右键，换手拿火种，八秒内再按确认。"));return true;
            }
            if(hand.name().equals(tag.getString("FirstHand"))){RealmRoots.say(p,"按换手键将火种移到另一只手再确认");return true;}
            if(!data.light(b.below()))return true;
            if(!p.isCreative())h.shrink(1);
            data.announce(l);tag.putBoolean("Ignited",true);tag.remove("Gather");CrownTrial.sync(n);
            l.playSound(null,b,SoundEvents.BEACON_ACTIVATE,SoundSource.BLOCKS,2,.55f);
            l.sendParticles(ParticleTypes.FIREWORK,b.getX()+.5,b.getY()+3,b.getZ()+.5,160,.8,.8,.8,.3);
            return true;
        }
        if(p.isShiftKeyDown()&&h.isEmpty()){
            tag.putBoolean("Gather",!tag.getBoolean("Gather"));CrownTrial.sync(n);
        }
        p.sendSystemMessage(Component.literal("恒星储备 "+count(data.sunCharge)+" / "+count(LIMIT)+" M · 点火 "+count(COST)+" M · "+
            (tag.getBoolean("Gather")?"蓄能中":"已暂停")+" · 潜行空手切换，手持初曦火种点火"));
        return true;
    }
    static void tick(ServerLevel l,RouteNodeEntity n){
        if(!ArcanaRealms.barren(l))return;
        var d=RealmRoots.get(l);var tag=n.getPersistentData();var b=n.getBlockPos();
        boolean lit=RealmRoots.awakened(l);
        if(lit){
            n.status="恒星稳定 · 已停止抽取";
            if(tag.getBoolean("Ignited")&&b.below().equals(d.testSite)&&d.sunCharge>0){
                var core=RealmRoots.find(l,b.below(2),RouteKind.SINGULARITY,n.owner);
                if(core!=null&&core.mana<core.reserve){
                    int sent=Math.min(core.reserve-core.mana,(int)Math.min(8192,d.sunCharge));
                    int before=core.mana;
                    core.receive(sent);
                    d.sunCharge-=core.mana-before;
                    d.setDirty();
                }
            }
            return;
        }
        if(!tag.getBoolean("Gather")){n.status="潜行空手右击启动蓄能";return;}
        String why=check(l,n);
        if(!why.isEmpty()||RealmRoots.isolated(l,b)){n.status=why.isEmpty()?"试炼中暂停蓄能":why;return;}
        var src=RealmRoots.find(l,b.below(2),RouteKind.SINGULARITY,n.owner);
        if(src==null)return;
        int room=(int)Math.min((d.sunCharge<COST?COST:LIMIT)-d.sunCharge,8192);
        int paid=src.extract(Math.min(room,Math.max(0,src.mana-src.reserve)));
        if(paid>0){d.sunCharge+=paid;d.setDirty();}
        tag.putInt("SunLight",(int)Math.min(100,d.sunCharge*100/COST));
        n.status="日核 "+count(d.sunCharge)+" M · +"+paid+" M/s";
        if(d.sunCharge>=COST&&!tag.getBoolean("FirstLight")){
            tag.putBoolean("FirstLight",true);tag.remove("Gather");
            RouteProgress.awardOwner(l,n.owner,"realm/charged");
            l.playSound(null,b,SoundEvents.BEACON_POWER_SELECT,SoundSource.BLOCKS,1,1);
        }
        if(paid>0)CrownTrial.sync(n);
    }
}
