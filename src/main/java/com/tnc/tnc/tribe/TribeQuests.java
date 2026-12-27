package com.tnc.tnc.tribe;

import com.tnc.tnc.titles.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.tribe.Role.*;
import static com.tnc.tnc.tribe.Tribe.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class TribeQuests {
    enum Kind {DUEL,RACE,FISH,PATROL}
    static final class Session {
        final Kind kind;
        final BlockPos home;
        final long start;
        final UUID mount;
        int score,enemy;
        Vec3 aim;
        Session(Kind kind,ServerPlayer p,BlockPos home) {
            this.kind=kind;this.home=home;start=p.level().getGameTime();
            mount=p.getVehicle()==null?null:p.getVehicle().getUUID();
        }
    }
    private static final Map<ServerPlayer,Session> games=new WeakHashMap<>();
    private static final String SHOT="tnc.tribeBow";
    private static void hint(ServerPlayer p,String s){p.displayClientMessage(Component.literal("§e"+s),true);}
    private static void tell(ServerPlayer p,String s){p.sendSystemMessage(Component.literal("§b"+s));}
    private static boolean matches(Session s,Kind k,BlockPos pos){return s!=null&&s.kind==k&&s.home.equals(pos);}
    private static boolean mounted(ServerPlayer p,Session s){return p.getVehicle()!=null&&p.getVehicle().getUUID().equals(s.mount);}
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
        if(n.role.tribe==HEARTWOOD&&ForestCare.blocked(p,c,n))return true;
        if(p.isShiftKeyDown()&&s!=null){games.remove(p);hint(p,"已结束当前挑战。");return true;}
        switch(n.role){
            case OUTRIDER,QUIVER -> {
                if(!(p.getMainHandItem().getItem() instanceof BowItem)){
                    n.say(p,"请把弓拿在主手，备好箭，再右键应约。");break;
                }
                if(matches(s,Kind.DUEL,c)){n.say(p,"弓约进行中，你 "+s.score+" 箭，我 "+s.enemy+" 箭。");break;}
                games.put(p,new Session(Kind.DUEL,p,c));
                n.say(p,"白羽弓约开始！用弓射中巡哨三次。脚下出现火星就侧移，回箭只记分，不扣血。");
            }
            case MARSHAL -> {
                if(!Titles.earned(p,Title.FEATHER)){n.say(p,"先赢下白羽巡哨的弓约。");break;}
                if(!(p.getVehicle() instanceof net.minecraft.world.entity.LivingEntity)){n.say(p,"骑上自己的坐骑再来。比赛中途下马需要重赛。");break;}
                games.put(p,new Session(Kind.RACE,p,c));
                n.say(p,"沿东侧靶道骑行，按亮点从北向南连中五靶。中途下马或脱靶需重来。");
            }
            case BELL -> { l.playSound(null,n.blockPosition(),SoundEvents.BELL_BLOCK,SoundSource.NEUTRAL,1,1);return false; }
            case GUIDE,CONCH -> {
                n.say(p,"迎潮拱在 "+TribeWorld.xyz(c.offset(0,2,-12))+"，贝灯大厅在 "+TribeWorld.xyz(c.offset(0,2,8))+"。向西游可到育幼湾。");
                p.setAirSupply(p.getMaxAirSupply());
            }
            case CLAM -> {p.setAirSupply(p.getMaxAirSupply());l.sendParticles(ParticleTypes.BUBBLE,n.getX(),n.getY()+1,n.getZ(),15,.3,.3,.3,.05);return false;}
            case KEEPER -> n.say(p,"迎潮拱附近有三尾星尾幼鱼，右键带上一尾，慢慢领回这里。离得太远它会游回去。");
            case FRY -> {
                int bit=1<<n.slot();
                if((progress(p,c).getInt("rescued")&bit)!=0){n.say(p,"你已经护送过这尾幼鱼了。");break;}
                boolean busy=l.players().stream().anyMatch(other->other!=p&&matches(games.get(other),Kind.FISH,c)&&games.get(other).score==n.slot());
                if(busy){n.say(p,"这尾幼鱼正在跟随另一名旅人。");break;}
                Session next=new Session(Kind.FISH,p,c);next.score=n.slot();games.put(p,next);
                n.say(p,"幼鱼正在跟随你。请带它去育幼师身边 "+TribeWorld.xyz(c.offset(-15,2,-5))+"。");
            }
            case RANGER -> {
                if(matches(s,Kind.PATROL,c)){n.say(p,"请按顺序触摸发光的界桩。");break;}
                games.put(p,new Session(Kind.PATROL,p,c));
                n.say(p,"跟着我依次右键四根叶脉界桩，走完这一圈。");
            }
            case STONE -> {
                if(!matches(s,Kind.PATROL,c))return false;
                if(s.score!=n.slot()){n.say(p,"下一根是第 "+(s.score+1)+" 桩，找绿色光点。");break;}
                if(++s.score==SitePlan.POSTS.length){games.remove(p);Titles.tribal(p,Title.WOOD,1);n.say(p,"巡界完成。现在可以到育苗圃帮忙了。");}
                else hint(p,"巡界 "+s.score+" / 4");
            }
            case NURSER -> n.say(p,"巡界完成后，用骨粉右键圃中三株不同的护林幼苗。每株是一份委托，补种赔偿单独计算。");
            case CUTTING -> {
                if(!Titles.earned(p,Title.WOOD)){n.say(p,"请先跟巡林者巡界。");break;}
                if(!p.getMainHandItem().is(Items.BONE_MEAL)){n.say(p,"用骨粉照料这株幼苗。");break;}
                var data=progress(p,c);int bit=1<<n.slot(),old=data.getInt("tended");
                if((old&bit)!=0){n.say(p,"这株已经照料过了。");break;}
                if(!p.isCreative())p.getMainHandItem().shrink(1);
                data.putInt("tended",old|bit);Titles.tribal(p,Title.GROVE,1);
                l.sendParticles(ParticleTypes.HAPPY_VILLAGER,n.getX(),n.getY()+1,n.getZ(),18,.4,.4,.4,0);
                n.say(p,"新芽舒展开了，育苗委托完成。");
            }
            default -> {return false;}
        }
        return true;
    }

    static Vec3 destination(Resident n,ServerLevel l){
        if(n.role!=FRY&&n.role!=RANGER&&n.role!=OUTRIDER)return null;
        for(ServerPlayer p:l.players()){
            Session s=games.get(p);
            if(s==null||!s.home.equals(n.home()))continue;
            if(n.role==FRY&&s.kind==Kind.FISH&&n.slot()==s.score&&p.distanceToSqr(n)<100){
                Vec3 dst=p.position().add(0,.45,0);
                return dst.distanceToSqr(n.position())>1.8?dst:n.position();
            }
            if(n.role==RANGER&&s.kind==Kind.PATROL&&s.score<SitePlan.POSTS.length){
                int[] at=SitePlan.POSTS[s.score];
                return Vec3.atBottomCenterOf(s.home.offset(at[0],1,-9));
            }
            if(n.role==OUTRIDER&&s.kind==Kind.DUEL){
                double x=2.5+7*Math.sin((l.getGameTime()-s.start)*.033);
                return Vec3.atBottomCenterOf(s.home.offset(0,1,-4)).add(x,0,0);
            }
        }
        return null;
    }
    @SubscribeEvent public static void arrow(EntityJoinLevelEvent e){
        if(e.getLevel().isClientSide||!(e.getEntity() instanceof AbstractArrow a)||!(a.getOwner() instanceof ServerPlayer p))return;
        var s=games.get(p);
        if(s!=null&&(s.kind==Kind.DUEL||s.kind==Kind.RACE)&&p.getMainHandItem().getItem() instanceof BowItem&&!a.shotFromCrossbow()&&a.getType()!=net.minecraft.world.entity.EntityType.TRIDENT)
            a.getPersistentData().putLong(SHOT,s.start);
    }
    @SubscribeEvent public static void impact(ProjectileImpactEvent event){
        if(!(event.getProjectile() instanceof AbstractArrow a)||!(a.getOwner() instanceof ServerPlayer p)||!a.getPersistentData().contains(SHOT))return;
        var s=games.get(p);
        if(s==null||a.getPersistentData().getLong(SHOT)!=s.start||!s.home.closerThan(p.blockPosition(),44))return;
        a.getPersistentData().remove(SHOT);
        HitResult hit=event.getRayTraceResult();
        if(s.kind==Kind.DUEL&&hit instanceof EntityHitResult eh&&eh.getEntity() instanceof Resident n&&n.role==OUTRIDER&&n.home().equals(s.home)){
            event.setCanceled(true);a.discard();
            hint(p,"白羽弓约  "+(++s.score)+" : "+s.enemy);
            if(s.score>=3){games.remove(p);Titles.tribal(p,Title.FEATHER,1);n.say(p,"弓约胜出！现在可以去找裁判了。");}
        }else if(s.kind==Kind.RACE&&hit instanceof BlockHitResult bh){
            BlockPos b=bh.getBlockPos();int dy=b.getY()-s.home.getY(),z=b.getZ()-s.home.getZ();
            if(!mounted(p,s)||b.getX()!=s.home.getX()+20||dy<2||dy>6||Math.abs(z-(-12+6*s.score))>2){
                s.score=0;hint(p,"脱靶，回到第一靶。");return;
            }
            event.setCanceled(true);a.discard();
            hint(p,"骑射连中 "+(++s.score)+" / 5");
            if(s.score==5){games.remove(p);Titles.tribal(p,Title.RIDER,5);tell(p,"五靶全中，骑射赛完成！");}
        }
    }
    private static void step(ServerPlayer p,ServerLevel l,Session s){
        long age=l.getGameTime()-s.start;
        if(age>2400||!p.isAlive()||p.isSpectator()||!p.blockPosition().closerThan(s.home,44)||s.kind==Kind.RACE&&!mounted(p,s)){
            games.remove(p);hint(p,"本次挑战已结束，可重新接取。");return;
        }
        BlockPos c=s.home;
        switch(s.kind){
            case DUEL -> {
                if(age%68==48){s.aim=p.position();hint(p,"巡哨瞄准了你，侧移！");}
                if(s.aim!=null){
                    l.sendParticles(ParticleTypes.FLAME,s.aim.x,s.aim.y+.14,s.aim.z,5,.28,0,.28,.01);
                    if(age%68==0){
                        l.playSound(null,p.blockPosition(),SoundEvents.ARROW_SHOOT,SoundSource.NEUTRAL,.7f,1);
                        if(s.aim.distanceToSqr(p.position())<2.25)++s.enemy;
                        hint(p,"白羽弓约  "+s.score+" : "+s.enemy);s.aim=null;
                        if(s.enemy>=3){games.remove(p);tell(p,"巡哨先中三箭。右键可以再战。");}
                    }
                }
            }
            case RACE -> {
                if(age%6==0)l.sendParticles(ParticleTypes.END_ROD,c.getX()+19.85,c.getY()+4.5,c.getZ()-11.5+s.score*6,3,.05,.23,.23,0);
            }
            case PATROL -> {
                int[] post=SitePlan.POSTS[s.score];
                if(age%8==0)l.sendParticles(ParticleTypes.HAPPY_VILLAGER,c.getX()+post[0]+.5,c.getY()+2.65,c.getZ()+post[1]+.5,6,.25,.3,.25,0);
            }
            case FISH -> {
                if(age%10!=0)return;
                List<Resident> fish=l.getEntitiesOfClass(Resident.class,p.getBoundingBox().inflate(9),
                        n->n.role==FRY&&n.home().equals(c)&&n.slot()==s.score);
                if(fish.isEmpty()){games.remove(p);tell(p,"幼鱼没跟上，已返回迎潮拱。");return;}
                Vec3 bay=Vec3.atCenterOf(c.offset(-15,2,-5));
                if(p.distanceToSqr(bay)<16&&fish.get(0).distanceToSqr(bay)<16){
                    games.remove(p);var tag=progress(p,c);tag.putInt("rescued",tag.getInt("rescued")|(1<<s.score));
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
        BlockPos c=sites.nearest(p.blockPosition(),TIDEGLASS,24);
        if(c!=null&&Math.abs(c.getX()-p.getBlockX())<=5&&Math.abs(c.getZ()+9-p.getBlockZ())<=5
                &&p.getY()>=c.getY()+1&&p.getY()<c.getY()+8)Titles.tribal(p,Title.DIVER,1);
        ForestCare.tick(p,sites);
    }
    @SubscribeEvent public static void changed(PlayerEvent.PlayerChangedDimensionEvent e){games.remove(e.getEntity());}
    @SubscribeEvent public static void quit(PlayerEvent.PlayerLoggedOutEvent e){games.remove(e.getEntity());}
}
