package com.tnc.tnc.casino.machine;

import com.tnc.tnc.dialogue.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.*;

/** Casino staff and guests use real navigation, with dedicated staff trades. */
public final class CasinoGuestEntity extends Villager {
    private boolean reception;
    private boolean boss;
    private long tradingDay;
    private MerchantOffers counter = new MerchantOffers();

    @Override public MerchantOffers getOffers() { return counter; }
    @Override public boolean showProgressBar() { return false; }
    @Override public void notifyTrade(MerchantOffer offer) { offer.increaseUses(); }

    @Override public void tick() {
        super.tick();
        if (!reception || !(level() instanceof ServerLevel server)) return;
        Player customer = getTradingPlayer();
        if (customer != null && (distanceToSqr(customer) > 36 || (boss && tradingDay != CasinoShop.day(server)))) {
            customer.closeContainer();
        }
        if (!boss && tickCount % 100 == 1 && !isNoGravity()) ensureBoss(server);
    }

    // The existing receptionist also upgrades already populated saves when only the lobby is loaded.
    private void ensureBoss(ServerLevel server) {
        UUID id = UUID.nameUUIDFromBytes(("casino-boss:" + getUUID()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (server.getEntity(id) != null) return;
        for (int distance : new int[]{2, 1, 3}) {
            for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos pos = home.relative(direction, distance);
                if (!server.hasChunkAt(pos) || !server.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(pos).toLong())) continue;
                var box = new AABB(pos.getX()+.2, pos.getY(), pos.getZ()+.2, pos.getX()+.8, pos.getY()+1.95, pos.getZ()+.8);
                if (!server.noCollision(box) || server.getBlockState(pos.below()).getCollisionShape(server, pos.below()).isEmpty()) continue;
                var owner = CasinoResidents.TYPE.get().create(server);
                if (owner == null) return;
                owner.setUUID(id);
                owner.configure(true, 3, pos, List.of());
                owner.boss = true;
                owner.setCustomName(Component.literal("赌场老板 · 每日商店"));
                owner.setVillagerData(new VillagerData(VillagerType.TAIGA, VillagerProfession.CLERIC, 5));
                server.addFreshEntity(owner);
                return;
            }
        }
    }

    private void trade(ServerPlayer player) {
        if (isTrading()) {
            player.displayClientMessage(Component.literal("正在接待其他客人，请稍候。"), true);
            return;
        }
        tradingDay = CasinoShop.day(player.serverLevel());
        counter = boss ? CasinoShop.stock(player.serverLevel(), tradingDay) : CasinoShop.exchange(player);
        if (counter.isEmpty()) {
            player.displayClientMessage(Component.literal("把任何物品放进背包，每件可换 1 枚赌场币。潜行右键查看玩法。"), false);
            return;
        }
        setTradingPlayer(player);
        openTradingScreen(player, Component.literal(boss ? "赌场商店 · 每日清晨换货" : "小金 · 材料换赌场币 1:1"), 1);
    }
    private BlockPos home=BlockPos.ZERO;
    private List<BlockPos> route=List.of();
    private int layoutVersion;
    private long nextPathAttempt;
    private record Budget(long tick,int used) {}
    private record Obstacles(long tick,List<net.minecraft.world.phys.AABB> boxes) {}
    private static final Map<Level,Budget> BUDGET=new WeakHashMap<>();
    private static final Map<Level,Obstacles> OBSTACLES=new WeakHashMap<>();
    public int layoutVersion(){return layoutVersion;}
    static boolean reservePath(Level l) {
        var old=BUDGET.get(l);long tick=l.getGameTime();int used=old!=null&&old.tick()==tick?old.used():0;
        if(used>=2)return false;BUDGET.put(l,new Budget(tick,used+1));return true;
    }
    public CasinoGuestEntity(EntityType<? extends Villager> type,Level level) {
        super(type,level);setPersistenceRequired();setInvulnerable(true);setAge(0);
    }
    public void configure(boolean front,int persona,BlockPos pos,List<BlockPos> walk) {
        reception=front;home=pos;layoutVersion=3;setNoGravity(false);
        route=walk.stream().filter(p->!p.equals(home)&&p.getY()==home.getY()&&Math.abs(p.getX()-home.getX())<=2&&p.distSqr(home)<=625).toList();setNoAi(front);
        nextPathAttempt=level().getGameTime()+20+persona%40;
        setCustomName(Component.literal(front?"赌场前台 · 小金":"赌场客人 "+persona));setCustomNameVisible(front);
        VillagerType[] types={VillagerType.PLAINS,VillagerType.DESERT,VillagerType.TAIGA,VillagerType.SAVANNA,VillagerType.SWAMP};
        VillagerProfession[] jobs={VillagerProfession.CARTOGRAPHER,VillagerProfession.LIBRARIAN,VillagerProfession.MASON,VillagerProfession.LEATHERWORKER};
        setVillagerData(new VillagerData(types[persona%types.length],jobs[persona%jobs.length],1));
        moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(2,new Patrol());
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,4));goalSelector.addGoal(4,new RandomLookAroundGoal(this));
    }
    @Override protected void customServerAiStep() { /* Goal navigation replaces the vanilla work/home brain. */ }
    @Override public boolean canChangeDimensions(){return false;}
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return null;}
    private final class Patrol extends Goal {
        private net.minecraft.world.level.pathfinder.Path path;
        private int pause;
        Patrol(){setFlags(EnumSet.of(Flag.MOVE));}
        public boolean canUse() {
            if(reception||route.isEmpty()||pause-->0||level().getGameTime()<nextPathAttempt)return false;
            nextPathAttempt=level().getGameTime()+40+random.nextInt(80);
            for(int attempt=0;attempt<1;attempt++) {
                var p=route.get(random.nextInt(route.size()));
                if(p.getY()!=home.getY()||Math.abs(p.getX()-home.getX())>2||p.distSqr(home)>625||p.distSqr(blockPosition())<4)continue;
                if(!reservePath(level()))return false;
                path=getNavigation().createPath(p,0);
                if(path!=null&&path.canReach()&&clearOfMachines(path))return true;
            }
            pause=30;return false;
        }
        public void start(){getNavigation().moveTo(path,.48);}
        public boolean canContinueToUse(){return !reception&&!getNavigation().isDone();}
        public void stop(){getNavigation().stop();pause=40+random.nextInt(100);}
    }
    private boolean clearOfMachines(net.minecraft.world.level.pathfinder.Path path) {
        var cached=OBSTACLES.get(level());long tick=level().getGameTime();
        if(cached==null||tick-cached.tick()>=100) {
            var boxes=new ArrayList<net.minecraft.world.phys.AABB>();
            for(int cx=(home.getX()-64)>>4;cx<=(home.getX()+64)>>4;cx++)for(int cz=(home.getZ()-64)>>4;cz<=(home.getZ()+64)>>4;cz++) {
                if(!level().hasChunk(cx,cz))continue;
                for(var e:level().getChunk(cx,cz).getBlockEntities().values())if(e instanceof TNMachineEntity m)
                    boxes.add(m.getBlockState().getShape(level(),m.getBlockPos()).bounds().move(m.getBlockPos()));
            }
            cached=new Obstacles(tick,List.copyOf(boxes));OBSTACLES.put(level(),cached);
        }
        for(int i=0;i<path.getNodeCount();i++) {
            var p=path.getNode(i).asBlockPos();var body=new net.minecraft.world.phys.AABB(p.getX()+.2,p.getY(),p.getZ()+.2,p.getX()+.8,p.getY()+1.95,p.getZ()+.8);
            for(var box:cached.boxes())if(box.intersects(body))return false;
        }
        return true;
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(player instanceof ServerPlayer server&&distanceToSqr(player)<=36) {
            if (boss || (reception && !player.isShiftKeyDown())) {
                trade(server);
                return InteractionResult.CONSUME;
            }
            List<String> lines=reception?List.of(
                "右键我选择背包材料，每件换一枚赌场币。赌场币能下注，也能在旁边的老板处买东西，每天清晨换货。",
                "欢迎来到天空赌场！地下大厅有轮盘、庄家牌桌、摇骰桌、老虎机和幸运转轮。手持同一种材料反复右键加注，最多 64 件。",
                "继续右键可以追加，空手右键开始，空手潜行右键撤回。轮盘桌直接点击红、绿、黑按钮选颜色。",
                "中奖后靠近设备，奖品会逐个跳进你的背包。庄家牌桌 A 最小、K 最大，同点返本；净赢钱会放烟花。"):
                List.of("我来逛逛赌场，先看看别人玩。","设备旁边留着通道，走累了也可以上楼休息。");
            var id=ResourceLocation.fromNamespaceAndPath("tnc",reception?"casino/reception":"casino/guest");
            var casinoFirst=ResourceLocation.fromNamespaceAndPath("tnc","main/casino_first");
            var script=new DialogueScript(id,null,null,List.of(casinoFirst),casinoFirst,List.of(),List.of(),lines.stream().map(line->new DialogueScript.Line(getCustomName().getString(),line)).toList());
            DialogueNetwork.openFor(server,script,getUUID());
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.remove("Offers"); // Never persist a customer's inventory previews.
        t.putBoolean("CasinoBoss", boss);
        t.putInt("CasinoLayoutVersion",layoutVersion);t.putBoolean("CasinoReception",reception);t.putLong("CasinoHome",home.asLong());
        t.putLongArray("CasinoRoute",route.stream().mapToLong(BlockPos::asLong).toArray());
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        boss = t.getBoolean("CasinoBoss");
        layoutVersion=t.getInt("CasinoLayoutVersion");reception=t.getBoolean("CasinoReception");home=BlockPos.of(t.getLong("CasinoHome"));
        route=Arrays.stream(t.getLongArray("CasinoRoute")).mapToObj(BlockPos::of).toList();
        setNoAi(reception);setPersistenceRequired();setInvulnerable(true);setAge(0);
        nextPathAttempt=level().getGameTime()+20+getId()%80;
    }
}
