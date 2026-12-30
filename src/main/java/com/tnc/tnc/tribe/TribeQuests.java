package com.tnc.tnc.tribe;

import com.tnc.tnc.titles.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.tribe.Role.*;
import static com.tnc.tnc.tribe.Tribe.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class TribeQuests {
    enum Kind {FISH,PATROL}
    static final class Session {
        final Kind kind;
        final BlockPos home;
        final long start;
        int score,first,direction;
        boolean visited;
        int post(){return TribeRules.patrolPost(first,direction,score,SitePlan.POSTS.length);}
        Session(Kind kind,ServerPlayer p,BlockPos home) {
            this.kind=kind;this.home=home;start=p.level().getGameTime();
        }
    }
    private static final Map<ServerPlayer,Session> games=new WeakHashMap<>();
    static boolean busy(ServerPlayer p){return games.containsKey(p);}
    private static final int[][] LIGHTS={{0,2,2},{-7,1,-5},{-2,2,7}};
    private static BlockPos light(Session s){
        int[] v=LIGHTS[s.score];return s.home.offset(v[0],v[1],v[2]);
    }
    private static void hint(ServerPlayer p,String s){p.displayClientMessage(Component.literal("§e"+s),true);}
    private static void tell(ServerPlayer p,String s){p.sendSystemMessage(Component.literal("§b"+s));}
    private static boolean matches(Session s,Kind k,BlockPos pos){return s!=null&&s.kind==k&&s.home.equals(pos);}
    private static CompoundTag progress(ServerPlayer p,BlockPos home){
        var root=p.getPersistentData();
        if(!root.contains(Player.PERSISTED_NBT_TAG))root.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        var data=root.getCompound(Player.PERSISTED_NBT_TAG);
        String key="tnc.tribe."+p.level().dimension().location()+"."+home.asLong();
        if(!data.contains(key))data.put(key,new CompoundTag());
        return data.getCompound(key);
    }
    static boolean interact(ServerPlayer p,Resident n) {
        var l=p.serverLevel();BlockPos c=n.home();Session s=games.get(p);
        if(WindstepGames.active(p)){
            if(p.isShiftKeyDown()){WindstepGames.quit(p);tell(p,"已退出比赛，本局放弃。");}
            else hint(p,"比赛中，潜行右键居民可放弃。");
            return true;
        }
        if(n.role.tribe==HEARTWOOD&&ForestCare.blocked(p,c,n))return true;
        if(p.isShiftKeyDown()&&s!=null){games.remove(p);hint(p,"已结束当前挑战。");return true;}
        switch(n.role){
            case KHAN -> {
                if(!TribeGifts.claim(p,n))return false;
            }
            case OUTRIDER,QUIVER,MARSHAL -> {
                if(s!=null)n.say(p,"先结束手头的委托。");
                else WindstepGames.enter(p,n);
            }
            case BELL -> { l.playSound(null,n.blockPosition(),SoundEvents.BELL_BLOCK,SoundSource.NEUTRAL,1,1);return false; }
            case GUIDE,CONCH -> {
                n.say(p,"迎潮拱在 "+TribeWorld.xyz(c.offset(0,2,-12))+"，贝灯大厅在 "+TribeWorld.xyz(c.offset(0,2,8))+"。向西游可到育幼湾。");
                p.setAirSupply(p.getMaxAirSupply());
            }
            case CLAM -> {p.setAirSupply(p.getMaxAirSupply());l.sendParticles(ParticleTypes.BUBBLE,n.getX(),n.getY()+1,n.getZ(),15,.3,.3,.3,.05);return false;}
            case KEEPER -> n.say(p,"三尾星尾幼鱼喜欢在珊瑚台地和贝屋外游荡。\n每尾幼鱼要先经过它熟悉的贝灯或海螺，再送回这里。每次有 90 秒，别游得太快。");
            case FRY -> {
                if(s!=null){n.say(p,"请先完成手头的护送，或潜行右键放弃。");break;}
                if(n.slot()<0||n.slot()>=LIGHTS.length)return false;
                int bit=1<<n.slot();
                if((progress(p,c).getInt("rescued")&bit)!=0){n.say(p,"你已经护送过这尾幼鱼了。");break;}
                boolean busy=l.players().stream().anyMatch(other->other!=p&&matches(games.get(other),Kind.FISH,c)&&games.get(other).score==n.slot());
                if(busy){n.say(p,"这尾幼鱼正在跟随另一名旅人。");break;}
                Session next=new Session(Kind.FISH,p,c);next.score=n.slot();games.put(p,next);
                n.say(p,"请在 90 秒内带我游过 "+TribeWorld.xyz(light(next))+" 的蓝色气泡，再去育幼湾。和我保持七格以内。");
            }
            case RANGER -> {
                if(matches(s,Kind.PATROL,c)){n.say(p,"请按顺序触摸发光的界桩。");break;}
                if(s!=null){n.say(p,"请先结束手头的委托。");break;}
                Session patrol=new Session(Kind.PATROL,p,c);
                patrol.first=l.random.nextInt(SitePlan.POSTS.length);
                patrol.direction=l.random.nextBoolean()?1:-1;
                games.put(p,patrol);
                n.say(p,"这次从亮起绿光的界桩开始。60 秒内按顺序触摸四根，走错会退回一步。");
            }
            case STONE -> {
                if(!matches(s,Kind.PATROL,c))return false;
                if(s.post()!=n.slot()){s.score=Math.max(0,s.score-1);hint(p,"走错了，退回一步  "+s.score+" / 4  ·  寻找绿光");break;}
                if(++s.score==SitePlan.POSTS.length){games.remove(p);Titles.tribal(p,Title.WOOD,1);n.say(p,"巡界完成。带一桶水和三份骨粉去育苗圃，先给苗床浇水。");}
                else hint(p,"巡界 "+s.score+" / 4");
            }
            case NURSER -> n.say(p,"巡界完成后，用骨粉右键圃中三株不同的护林幼苗。每株是一份委托，补种赔偿单独计算。");
            case CUTTING -> {
                if(!Titles.earned(p,Title.WOOD)){n.say(p,"请先跟巡林者巡界。");break;}
                var data=progress(p,c);int bit=1<<n.slot(),old=data.getInt("tended");
                if(!data.getBoolean("watered")&&!TribeRules.complete(old)){
                    if(!p.getMainHandItem().is(Items.WATER_BUCKET)){n.say(p,"苗床还很干。先用一桶水浇灌，再给三株幼苗施骨粉。");break;}
                    if(!p.isCreative())p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));
                    data.putBoolean("watered",true);
                    l.sendParticles(ParticleTypes.SPLASH,n.getX(),n.getY()+.5,n.getZ(),24,.45,.15,.45,.03);
                    n.say(p,"土壤已经湿润。接着用骨粉照料剩下的幼苗吧。");break;
                }
                if(!p.getMainHandItem().is(Items.BONE_MEAL)){n.say(p,"用骨粉照料这株幼苗。");break;}
                if((old&bit)!=0){n.say(p,"这株已经照料过了。");break;}
                if(!p.isCreative())p.getMainHandItem().shrink(1);
                data.putInt("tended",old|bit);Titles.tribal(p,Title.GROVE,1);
                l.sendParticles(ParticleTypes.HAPPY_VILLAGER,n.getX(),n.getY()+1,n.getZ(),18,.4,.4,.4,0);
                if(TribeRules.complete(old|bit))TribeGifts.award(p,TribeRules.Gift.FOREST);
                n.say(p,"新芽舒展开了。已照料 "+Integer.bitCount(old|bit)+" / 3 株幼苗。");
            }
            default -> {return false;}
        }
        return true;
    }

    static Vec3 destination(Resident n,ServerLevel l){
        if(n.role!=FRY&&n.role!=RANGER)return null;
        for(ServerPlayer p:l.players()){
            Session s=games.get(p);
            if(s==null||!s.home.equals(n.home()))continue;
            if(n.role==FRY&&s.kind==Kind.FISH&&n.slot()==s.score&&p.distanceToSqr(n)<100){
                Vec3 dst=p.position().add(0,.45,0);
                return dst.distanceToSqr(n.position())>1.8?dst:n.position();
            }
            if(n.role==RANGER&&s.kind==Kind.PATROL&&s.score<SitePlan.POSTS.length){
                int[] at=SitePlan.POSTS[s.post()];
                return Vec3.atBottomCenterOf(s.home.offset(at[0],1,-9));
            }
        }
        return null;
    }
    private static void step(ServerPlayer p,ServerLevel l,Session s){
        long age=l.getGameTime()-s.start;
        if(age>=(s.kind==Kind.FISH?1800:1200)||!p.isAlive()||p.isSpectator()||!p.blockPosition().closerThan(s.home,56)){
            games.remove(p);hint(p,"本次挑战已结束，可重新接取。");return;
        }
        BlockPos c=s.home;
        switch(s.kind){
            case PATROL -> {
                if(age%10==0)hint(p,"巡界  "+s.score+" / 4  ·  追随绿光  ·  "+((1219-age)/20)+" 秒");
                int[] post=SitePlan.POSTS[s.post()];
                if(age%8==0)l.sendParticles(ParticleTypes.HAPPY_VILLAGER,c.getX()+post[0]+.5,c.getY()+2.65,c.getZ()+post[1]+.5,6,.25,.3,.25,0);
            }
            case FISH -> {
                if(age%10!=0)return;
                List<Resident> fish=l.getEntitiesOfClass(Resident.class,p.getBoundingBox().inflate(7),
                        n->n.role==FRY&&n.home().equals(c)&&n.slot()==s.score);
                if(fish.isEmpty()||p.distanceToSqr(fish.get(0))>49){games.remove(p);tell(p,"幼鱼没跟上，请重新寻找它。");return;}
                BlockPos stop=s.visited?c.offset(-15,2,-5):light(s);
                Vec3 bay=Vec3.atCenterOf(stop);
                hint(p,(s.visited?"育幼湾  ":"引路气泡  ")+TribeWorld.xyz(stop)+"  ·  "+((1819-age)/20)+" 秒");
                l.sendParticles(p,ParticleTypes.BUBBLE,true,bay.x,bay.y+.7,bay.z,12,.4,.3,.4,.03);
                if(p.distanceToSqr(bay)<12.25&&fish.get(0).distanceToSqr(bay)<16){
                    if(!s.visited){
                        s.visited=true;
                        p.setAirSupply(p.getMaxAirSupply());
                        tell(p,"幼鱼认出了灯光！现在送它去育幼湾。");return;
                    }
                    games.remove(p);var tag=progress(p,c);tag.putInt("rescued",tag.getInt("rescued")|(1<<s.score));
                    if(TribeRules.complete(tag.getInt("rescued")))TribeGifts.award(p,TribeRules.Gift.SEA);
                    Titles.tribal(p,Title.GUIDE,1);tell(p,"护送成功！已送回 "+Integer.bitCount(tag.getInt("rescued"))+" / 3 尾。");
                }
            }
        }
    }
    @SubscribeEvent public static void player(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        var l=p.serverLevel();var s=games.get(p);
        if(s!=null)step(p,l,s);
        if(p.tickCount%10!=0||p.isSpectator())return;
        var sites=Settlements.get(l);
        if(p.tickCount%60==0)sites.expandNear(l,p.blockPosition());
        BlockPos c=sites.nearest(p.blockPosition(),TIDEGLASS,24);
        if(c!=null&&Math.abs(c.getX()-p.getBlockX())<=5&&Math.abs(c.getZ()+9-p.getBlockZ())<=5
                &&p.getY()>=c.getY()+1&&p.getY()<c.getY()+8)Titles.tribal(p,Title.DIVER,1);
        ForestCare.tick(p,sites);
    }
    @SubscribeEvent public static void changed(PlayerEvent.PlayerChangedDimensionEvent e){games.remove(e.getEntity());}
    @SubscribeEvent public static void quit(PlayerEvent.PlayerLoggedOutEvent e){games.remove(e.getEntity());}
}
