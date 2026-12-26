package com.tnc.tnc.npc;

import com.tnc.tnc.adventure.AdventureProfile;
import com.tnc.tnc.adventure.AdventureSavedData;
import com.tnc.tnc.adventure.AdventureService;
import com.tnc.tnc.warrior.forge.IslandSmithy;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Wallet and permanent employment are committed to the same world record. */
@Mod.EventBusSubscriber(modid="tnc")
public final class DwarfHiring {
    static final String EMPLOYER = "TncForgeEmployer";
    static final String TRADE = "TncForgeTrade";
    static final String POST = "TncForgePost";
    private static final String QUOTE = "TncDwarfHireQuote";
    private static final String UNTIL = "TncDwarfHireUntil";

    private DwarfHiring() {}

    /** Town residents route targeted clicks through their normal conversation, including on the client. */
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void routeResidentClick(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof DwarfResident) {
            event.setCancellationResult(net.minecraft.world.InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    static UUID forgeIdentity(UUID citizen) {
        return UUID.nameUUIDFromBytes(("tnc/stoneanvil/staff/"+citizen).getBytes(StandardCharsets.UTF_8));
    }

    static boolean signed(AdventureSavedData store,UUID citizen) {
        return store.dwarfContracts.contains(citizen.toString());
    }

    static boolean hasContract(AdventureSavedData store,DwarfResident worker) {
        var data=worker.getPersistentData();
        if (!data.hasUUID("TncForgeCitizen")) return false;
        var contract=store.dwarfContracts.getCompound(data.getUUID("TncForgeCitizen").toString());
        return contract.hasUUID("Worker") && contract.getUUID("Worker").equals(worker.getUUID())
                && contract.hasUUID("Owner") && contract.getUUID("Owner").equals(data.getUUID(EMPLOYER));
    }

    static boolean buy(AdventureSavedData store, AdventureProfile purse, UUID owner, UUID citizen,
                       DwarfTrade trade, String name, BlockPos offset, CompoundTag traits) {
        if (signed(store,citizen) || !purse.debit(DwarfTraits.price(DwarfTraits.tier(traits)),"矮人工坊 · 长期雇佣")) return false;
        var hire=new CompoundTag();
        DwarfTraits.copy(traits,hire);
        hire.putLong("ObservedFrom",traits.getLong(DwarfTraits.WORKED));
        hire.putUUID("Worker",forgeIdentity(citizen));
        hire.putUUID("Owner",owner);
        hire.putString("Trade",trade.id);
        hire.putString("Name",name);
        hire.putLong("PostOffset",offset.asLong());
        store.dwarfContracts.put(citizen.toString(),hire);
        store.setDirty();
        return true;
    }

    static void talk(ServerPlayer player,DwarfResident resident) {
        if (IslandMetalTrader.merchant(resident)) { IslandMetalTrader.open(player,resident); return; }
        if (com.tnc.tnc.warrior.forge.WarriorGuildService.isGuildDwarf(resident)) {
            com.tnc.tnc.warrior.forge.WarriorGuildService.talk(player,resident);
            return;
        }
        var store=AdventureSavedData.get(player.server);
        var data=resident.getPersistentData();
        DwarfTraits.discover(resident);
        boolean hired=data.hasUUID(EMPLOYER);
        boolean owner=hired && data.getUUID(EMPLOYER).equals(player.getUUID());
        int tier=DwarfTraits.tier(data);
        var view=new CompoundTag();
        view.putUUID("Citizen",resident.getUUID());
        view.putString("Name",resident.getName().getString());
        view.putString("Trade",resident.trade().title);
        view.putString("Talent",DwarfTraits.talent(tier));
        view.putInt("Price",DwarfTraits.price(tier));
        view.putInt("Premium",com.tnc.tnc.warrior.forge.ForgeCommissionQuality.premiumPercent(tier));
        view.putLong("Balance",AdventureService.profile(player).coins());
        view.putBoolean("Hired",hired); view.putBoolean("Owner",owner);
        if (owner && hasContract(store,resident)) {
            var contract=store.dwarfContracts.getCompound(data.getUUID("TncForgeCitizen").toString());
            long worked=Math.max(0,data.getLong(DwarfTraits.WORKED)-contract.getLong("ObservedFrom"));
            view.putLong("Worked",worked);
            view.putBoolean("Revealed",worked>=DwarfTraits.REVEAL_TICKS);
            if (view.getBoolean("Revealed")) {
                view.putString("Temper",DwarfTraits.temper(data));
                view.putDouble("Speed",data.contains("TncForgeWorkSpeed")?data.getDouble("TncForgeWorkSpeed"):1);
            }
            view.putBoolean("Outstanding",com.tnc.tnc.warrior.forge.ForgeCommission.hasOutstanding(player,resident));
        }
        var quote=player.getPersistentData();
        quote.putUUID(QUOTE,resident.getUUID());
        quote.putLong(UNTIL,player.server.overworld().getGameTime()+6000);
        DwarfContractNetwork.open(player,view);
    }

    static void action(ServerPlayer player,UUID target,String action) {
        var server=player.server;
        var quote=player.getPersistentData();
        if (!(player.serverLevel().getEntity(target) instanceof DwarfResident resident)
                || IslandMetalTrader.merchant(resident) || !resident.isAlive() || !player.isAlive() || player.isSpectator() || player.distanceToSqr(resident)>36
                || !quote.hasUUID(QUOTE) || !target.equals(quote.getUUID(QUOTE))
                || server.overworld().getGameTime()>quote.getLong(UNTIL)) return;
        quote.remove(QUOTE); quote.remove(UNTIL);
        var store=AdventureSavedData.get(server);
        if (action.equals("dismiss")) { dismiss(player,resident,store); return; }
        if (!action.equals("hire") || resident.getPersistentData().hasUUID(EMPLOYER) || signed(store,target)) return;
        var purse=AdventureService.profile(player);
        var traits=resident.getPersistentData();
        int price=DwarfTraits.price(DwarfTraits.tier(traits));
        if (purse.coins()<price) {
            player.displayClientMessage(Component.literal("钱袋还差 "+(price-purse.coins())+" 铜。"),false);
            return;
        }
        var island=SkyIslandWorlds.island(server);
        var floor=IslandSmithy.floorCenter(island);
        if (floor==null || !com.tnc.tnc.warrior.forge.ForgeCommission.workshopReady(island)) {
            player.displayClientMessage(Component.literal("工坊要备齐炉、砧、淬火槽和装配座才能接活。等工位齐了再来签约，钱留在你的钱袋里。"),false);
            return;
        }
        var post=findPost(island,floor,reserved(store,null));
        if (post==null) {
            player.displayClientMessage(Component.literal("铺内暂时没有能站稳的空位，这次保留你的钱。"),false);
            return;
        }
        if (!buy(store,purse,player.getUUID(),resident.getUUID(),resident.trade(),resident.getName().getString(),post.subtract(floor),traits)) return;
        if (resident.isSleeping()) resident.stopSleeping();
        var contract=store.dwarfContracts.getCompound(target.toString());
        contract.put("HomeResident",resident.saveWithoutId(new CompoundTag()));
        contract.putString("HomeDimension",player.serverLevel().dimension().location().toString());
        // A village chunk can unload as soon as the player leaves. Persist the buyout before retiring its resident.
        server.overworld().getDataStorage().save();
        player.displayClientMessage(Component.literal("§6契约已签。§r "+resident.getName().getString()+" 将在天空岛卡瓦的工坊 "+post.toShortString()+" 等你。右键工匠可安排代工。"),false);
        resident.discard();
        AdventureService.sync(player,false,"");
    }

    private static void dismiss(ServerPlayer player,DwarfResident worker,AdventureSavedData store) {
        var data=worker.getPersistentData();
        if (!data.hasUUID(EMPLOYER) || !data.getUUID(EMPLOYER).equals(player.getUUID()) || !hasContract(store,worker)) return;
        if (com.tnc.tnc.warrior.forge.ForgeCommission.hasOutstanding(player,worker)) {
            player.sendSystemMessage(Component.literal("等手里的委托做完，领齐成品，就可以解约了。")); return;
        }
        UUID citizen=data.getUUID("TncForgeCitizen");
        var contract=store.dwarfContracts.getCompound(citizen.toString());
        var home=player.serverLevel();
        var snapshot=contract.getCompound("HomeResident");
        if (!snapshot.isEmpty()) {
            var location=net.minecraft.resources.ResourceLocation.tryParse(contract.getString("HomeDimension"));
            if (location==null) return;
            home=player.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,location));
            if (home==null) return;
        }
        var returning=TNNpcs.CLAN_RESIDENTS.get(worker.trade()).get().create(home);
        if (returning==null) return;
        if (!snapshot.isEmpty()) returning.load(snapshot.copy());
        else { returning.setPos(worker.position()); returning.setCustomName(worker.getCustomName()); }
        returning.setUUID(citizen);
        DwarfTraits.copy(data,returning.getPersistentData());
        home.getChunkAt(returning.blockPosition());
        if (home.getEntity(citizen)==null && !home.addFreshEntity(returning)) return;
        com.tnc.tnc.warrior.forge.ForgeCommission.releaseBench(worker);
        store.dwarfContracts.remove(citizen.toString()); store.setDirty();
        player.server.overworld().getDataStorage().save();
        worker.discard();
        player.sendSystemMessage(Component.literal("已解约。"+returning.getName().getString()+" 恢复自由接工。"));
    }

    private static Set<BlockPos> reserved(AdventureSavedData store, String except) {
        Set<BlockPos> result=new HashSet<>();
        for (String id:store.dwarfContracts.getAllKeys()) if (!id.equals(except))
            result.add(BlockPos.of(store.dwarfContracts.getCompound(id).getLong("PostOffset")));
        return result;
    }

    private static boolean safe(ServerLevel level,BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level,pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level,pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty();
    }

    private static BlockPos findPost(ServerLevel level,BlockPos floor,Set<BlockPos> reserved) {
        // Side aisles first. Leave the front walk, the teacher and all hand-working faces clear.
        for (int z : new int[]{1,2,3,4,-2,-3,5,6}) {
            for (int x : new int[]{-4,4,-2,2,-3,3,-1,1}) {
                BlockPos p=floor.offset(x,1,z);
                if (reserved.contains(p.subtract(floor)) || !safe(level,p)) continue;
                var local=new AABB(p).inflate(.15,0,.15);
                if (level.getEntitiesOfClass(TnDialogueNpc.class,local).isEmpty()) return p;
            }
        }
        return null;
    }

    @SubscribeEvent public static void staffShop(TickEvent.ServerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || event.getServer().getTickCount()%40!=0) return;
        var server=event.getServer();
        var store=AdventureSavedData.get(server);
        if (store.dwarfContracts.isEmpty()) return;
        var level=SkyIslandWorlds.island(server);
        var floor=IslandSmithy.floorCenter(level);
        if (floor==null || level.players().stream().noneMatch(p->floor.distToCenterSqr(p.position())<64*64)) return;
        // Sorting keeps reassignment stable if a player remodels several work bays.
        for (String id:store.dwarfContracts.getAllKeys().stream().sorted(Comparator.naturalOrder()).toList()) {
            var hire=store.dwarfContracts.getCompound(id);
            BlockPos p=floor.offset(BlockPos.of(hire.getLong("PostOffset")));
            if (!level.areEntitiesLoaded(new ChunkPos(p).toLong())) continue;
            if (!safe(level,p)) {
                p=findPost(level,floor,reserved(store,id));
                if (p==null) continue;
                hire.putLong("PostOffset",p.subtract(floor).asLong());store.setDirty();
            }
            staffPost(level,UUID.fromString(id),hire,floor,p);
            if (level.getEntity(hire.getUUID("Worker")) instanceof DwarfResident worker
                    && worker.getPersistentData().getLong(DwarfTraits.WORKED)>hire.getLong(DwarfTraits.WORKED)) {
                DwarfTraits.copy(worker.getPersistentData(),hire); store.setDirty();
            }
        }
    }

    static void staffPost(ServerLevel level,UUID citizen,CompoundTag hire,BlockPos floor,BlockPos p) {
        var existing=level.getEntity(hire.getUUID("Worker"));
        if (existing instanceof DwarfResident worker) {
            if (!worker.isAlive()) return;
            worker.getPersistentData().putLong(POST,p.asLong());
            if (!hire.getBoolean("WorkerPlaced")) {
                hire.putBoolean("WorkerPlaced",true);
                AdventureSavedData.get(level.getServer()).setDirty();
            }
            return;
        }
        if (existing!=null || hire.getBoolean("WorkerPlaced")) return;
        var trade=DwarfTrade.valueOf(hire.getString("Trade").toUpperCase(Locale.ROOT));
        var worker=TNNpcs.CLAN_RESIDENTS.get(trade).get().create(level);
        if (worker==null) return;
        worker.setUUID(hire.getUUID("Worker"));
        DwarfTraits.copy(hire,worker.getPersistentData());
        worker.setCustomName(Component.literal(hire.getString("Name")));
        worker.getPersistentData().putUUID(EMPLOYER,hire.getUUID("Owner"));
        worker.getPersistentData().putUUID("TncForgeCitizen",citizen);
        worker.getPersistentData().putString(TRADE,trade.id);
        worker.getPersistentData().putLong(POST,p.asLong());
        worker.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,xFacing(floor,p),0);
        if (level.addFreshEntity(worker)) {
            hire.putBoolean("WorkerPlaced",true);
            AdventureSavedData.get(level.getServer()).setDirty();
        }
    }

    private static float xFacing(BlockPos floor,BlockPos post) {
        return (float)Math.toDegrees(Math.atan2(floor.getZ()-post.getZ(),floor.getX()-post.getX()))-90;
    }
}
