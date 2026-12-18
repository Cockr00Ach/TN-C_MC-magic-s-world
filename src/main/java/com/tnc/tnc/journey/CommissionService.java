package com.tnc.tnc.journey;
import com.tnc.tnc.adventure.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
public final class CommissionService {
    private record Board(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,net.minecraft.core.BlockPos pos,long until){}
    private static final int QUICK_ACTIVE_LIMIT = 2;
    private static final int REGULAR_ACTIVE_LIMIT = 3;
    private static final java.util.Map<java.util.UUID,Board> BOARDS=new java.util.HashMap<>();
    public static boolean openAt(ServerPlayer p,net.minecraft.core.BlockPos pos){if(!p.isAlive()||p.isSpectator()||com.tnc.tnc.combat.DownedCombat.isDowned(p)||!p.serverLevel().hasChunkAt(pos)||pos.distToCenterSqr(p.position())>64||!validBoard(p,pos))return false;BOARDS.put(p.getUUID(),new Board(p.serverLevel().dimension(),pos.immutable(),p.server.overworld().getGameTime()+2400));open(p);return true;}
    public static boolean atBoard(ServerPlayer p){var b=BOARDS.get(p.getUUID());if(b!=null&&b.until>=p.server.overworld().getGameTime()&&p.serverLevel().dimension()==b.dimension&&p.serverLevel().hasChunkAt(b.pos)&&b.pos.distToCenterSqr(p.position())<=64&&validBoard(p,b.pos)&&p.isAlive()&&!p.isSpectator()&&!com.tnc.tnc.combat.DownedCombat.isDowned(p))return true;return false;}
    private static boolean canClaimAtBoard(ServerPlayer player) {
        if (atBoard(player)) return true;
        var town = com.tnc.tnc.world.SkyIslandWorlds.island(player.server);
        if (player.serverLevel()!=town || !TownServices.atBoard(player)) return false;
        var board=TownServices.board(town);
        return board!=null&&board.distToCenterSqr(player.position())<=64&&validBoard(player,board);
    }
    private static boolean validBoard(ServerPlayer p,net.minecraft.core.BlockPos pos){return p.serverLevel().getBlockState(pos).is(com.tnc.tnc.alchemy.AlchemyContent.BOARD)||TownServices.isTownBoard(p.serverLevel(),pos);}
    public static CompoundTag ledger(ServerPlayer p){var t=JourneyData.get(p.server).player(p.getUUID());if(!t.contains("Commissions",10))t.put("Commissions",new CompoundTag());return t.getCompound("Commissions");}
    public static void open(ServerPlayer p){AdventureService.milestone(p,"visited_board");JourneyNetwork.open(p,"board",snapshot(p));}
    private static java.util.Set<String> availableOffers(ServerPlayer p, CompoundTag ledger, long now) {
        int rank=AdventureService.profile(p).rank();
        long day=p.server.overworld().getGameTime()/24000;
        var eligible=CommissionCatalog.all().stream().filter(offer->offer.available(p)).filter(offer->{
            var record=ledger.getCompound(offer.id());
            return !record.getBoolean("Active")&&!settled(offer,record)&&waitSeconds(offer,record,now)==0;
        }).sorted(java.util.Comparator.comparing(CommissionCatalog.Offer::id)).toList();
        var selected = CommissionRotation.draw(eligible.stream().filter(offer -> !offer.quick()).toList(),rank,day);
        selected.addAll(CommissionRotation.drawQuick(eligible,now / CommissionRotation.QUICK_ROTATION_SECONDS));
        return selected;
    }

    private static long waitSeconds(CommissionCatalog.Offer offer, CompoundTag record, long now) {
        return record.contains("PaidAt",99)?Math.max(0,record.getLong("PaidAt")+offer.cooldown()-now):0;
    }

    static long activeCount(CompoundTag ledger, boolean quick) {
        return ledger.getAllKeys().stream().map(ledger::getCompound)
                .filter(record -> record.getBoolean("Active") && record.getBoolean("Quick")==quick)
                .count();
    }

    static ContractCatalog.Material deliveryMaterial(CompoundTag record) {
        return new ContractCatalog.Material(record.getString("Target"),false,record.getInt("Goal"));
    }

    static int progressFor(ServerPlayer player, CompoundTag record) {
        if (record.getBoolean("Active")&&record.getString("Kind").equals("delivery")) {
            var material=deliveryMaterial(record);
            return Math.min(material.count(),InventoryTransaction.count(player.getInventory(),material));
        }
        return record.getInt("Progress");
    }

    public static CompoundTag snapshot(ServerPlayer p){var result=new CompoundTag();var cards=new ListTag();var ledger=ledger(p);long now=System.currentTimeMillis()/1000;
        var pool=availableOffers(p,ledger,now);
        var offers = CommissionCatalog.all().stream().filter(o -> o.available(p))
                .filter(o -> pool.contains(o.id()) || ledger.getCompound(o.id()).getBoolean("Active"))
                .sorted(java.util.Comparator.<CommissionCatalog.Offer>comparingInt(o -> ledger.getCompound(o.id()).getBoolean("Active") ? 0 :
                        settled(o, ledger.getCompound(o.id())) ? 2 : 1).thenComparingInt(CommissionCatalog.Offer::level)
                        .thenComparing(CommissionCatalog.Offer::id)).toList();
        for (var offer : offers) cards.add(card(p, offer.id(), offer, ledger.getCompound(offer.id()), now));
        for (String id : ledger.getAllKeys()) {
            var record = ledger.getCompound(id);
            if (!record.getBoolean("Active") || offers.stream().anyMatch(offer -> offer.id().equals(id))) continue;
            cards.add(card(p, id, null, record, now));
        }
        result.put("Cards",cards);
        result.putInt("QuickActive",(int)activeCount(ledger,true));
        result.putInt("RegularActive",(int)activeCount(ledger,false));
        result.putInt("QuickLimit",QUICK_ACTIVE_LIMIT);
        result.putInt("RegularLimit",REGULAR_ACTIVE_LIMIT);
        result.putInt("QuickRefreshIn",CommissionRotation.QUICK_ROTATION_SECONDS
                -Math.floorMod(now,CommissionRotation.QUICK_ROTATION_SECONDS));
        result.putBoolean("AtBoard",canClaimAtBoard(p));
        result.putString("RankTitle",CommissionRanks.title(AdventureService.profile(p).rank()));
        result.putInt("PlayerLevel",AdventureService.profile(p).level());
        result.putBoolean("Registered",AdventureService.profile(p).registered());
        result.putLong("Coins",AdventureService.profile(p).coins());
        return result;
    }

    static CompoundTag card(ServerPlayer player, String id, CommissionCatalog.Offer offer, CompoundTag record, long now) {
        var card = new CompoundTag();
        card.putString("Id", id);
        card.putBoolean("Active", record.getBoolean("Active"));
        card.putBoolean("Quick",record.getBoolean("Active") ? record.getBoolean("Quick") : offer != null && offer.quick());
        card.putInt("Progress", progressFor(player,record));
        if (offer == null) {
            card.putString("Title", record.getString("Title").isBlank() ? id : record.getString("Title"));
            card.putString("Story", "这份委托已从酒馆撤下。");
            card.putString("Kind", record.getString("Kind"));
            card.putInt("Count", record.getInt("Goal"));
            card.putBoolean("Unavailable", true);
            return card;
        }
        card.putString("Title", offer.title());
        card.putString("Story", offer.story());
        card.putString("Kind", record.getBoolean("Active") ? record.getString("Kind") : offer.kind());
        card.putString("Target", record.getBoolean("Active") ? record.getString("Target") : offer.target());
        card.putString("Goal", offer.goal());
        card.putBoolean("Route", CommissionRoutes.canLocate(offer));
        card.putString("Region", CommissionRoutes.destination(offer));
        card.putBoolean("Settled", settled(offer, record));
        card.putInt("Count", record.getBoolean("Active") ? record.getInt("Goal") : offer.count());
        card.putInt("Level", offer.level());
        card.putInt("Coins", offer.coins());
        card.putInt("XP", offer.xp());
        card.putLong("Wait", waitSeconds(offer,record,now));
        return card;
    }

    public static void act(ServerPlayer p,String action,String id){
        if((action.equals("claim")||action.equals("archive"))&&!canClaimAtBoard(p)){message(p,"请回天空岛酒馆的冒险委托栏交付。");return;}
        if(action.equals("archive")){BossCommissions.visitBoard(p);com.tnc.tnc.dungeon.DungeonTavern.visit(p);return;}
        if(action.equals("abandon")){if(!ledger(p).contains(id,10)||!ledger(p).getCompound(id).getBoolean("Active"))return;var r=ledger(p).getCompound(id);r.putBoolean("Active",false);r.putInt("Progress",0);ledger(p).put(id,r);JourneyData.get(p.server).setDirty();CommissionTrail.clear(p,id);JourneyNetwork.updateBoard(p);return;}
        var o=CommissionCatalog.find(id);if(o==null||!o.available(p))return;var profile=AdventureService.profile(p);if(!profile.registered()){message(p,"先与艾琳办理冒险者登记。");return;}var ledger=ledger(p);var record=ledger.getCompound(id);long now=System.currentTimeMillis()/1000;
        if(action.equals("route")){CommissionRoutes.locate(p,o);return;}
        if(action.equals("accept")){
            if(record.getBoolean("Active")){message(p,"这份委托已在手册中。");return;}
            int limit = o.quick() ? QUICK_ACTIVE_LIMIT : REGULAR_ACTIVE_LIMIT;
            if(activeCount(ledger,o.quick())>=limit){
                message(p,o.quick() ? "短委托已接满两份，先交付或放弃一份。" : "普通委托已接满三份，先交付或放弃一份。");
                return;
            }
            if(settled(o,record)||waitSeconds(o,record,now)>0||!availableOffers(p,ledger,now).contains(o.id())){
                message(p,"这份委托不在当前可接名单。委托栏会自动更新。");return;
            }
            record.putBoolean("Quick",o.quick());record.putBoolean("Active",true);record.putString("Title",o.title());record.putInt("Progress",0);record.putInt("Goal",o.count());record.putString("Kind",o.kind());record.putString("Target",o.target());ledger.put(id,record);AdventureService.milestone(p,"accepted");FamilyLife.notice(p,"depart");message(p,"已接取「"+o.title()+"」；进度自动记录，无需委托纸。");
        }else if(action.equals("claim")){
            if(settled(o,record)||!record.getBoolean("Active"))return;
            if(progressFor(p,record)<record.getInt("Goal")){
                message(p,record.getString("Kind").equals("delivery")?"材料不足。请核对主背包中的交付数量。":"目标尚未达成。");
                JourneyNetwork.updateBoard(p);
                return;
            }
            if(profile.coins()>AdventureRules.MAX_COINS-o.coins()){message(p,"钱袋已满，请先存入银行。");return;}
            if(record.getString("Kind").equals("delivery")){
                var inventory=new InventoryTransaction(p.getInventory());
                if(!inventory.take(java.util.List.of(deliveryMaterial(record)),false))return;
                inventory.commit();
            }
            record.putInt("Progress",record.getInt("Goal"));
            record.putBoolean("Active",false);record.putLong("PaidAt",now);ledger.put(id,record);profile.credit(o.coins(),"酒馆委托 · "+o.title());profile.addXp(o.xp());profile.recordCommission(record.getBoolean("Quick") ? 1 : 5);AdventureSavedData.get(p.server).setDirty();AdventureService.refreshGrowth(p);AdventureService.milestone(p,"first_contract");for(int n:new int[]{1,5,10,25,50,100})if(profile.commissions()>=n)AdventureService.milestone(p,"bounties_"+n);FamilyLife.notice(p,"success");CommissionTrail.clear(p,id);message(p,"委托完成：+"+o.coins()+"铜、+"+o.xp()+"经验。");
        }else return;
        JourneyData.get(p.server).setDirty();JourneyNetwork.updateBoard(p);
    }
    private static boolean settled(CommissionCatalog.Offer offer, CompoundTag record) {
        return offer.firstClear() && record.contains("PaidAt", 99);
    }

    public static void progress(ServerPlayer player, String kind, String target) {
        var ledger = ledger(player);
        for (String id : ledger.getAllKeys()) {
            var record = ledger.getCompound(id);
            if (record.getString("Kind").equals(kind)
                    && (record.getString("Target").equals(target) || record.getString("Target").equals("*"))) {
                update(player, record, record.getInt("Progress") + 1);
            }
        }
    }

    static void update(ServerPlayer player, CompoundTag record, int value) {
        int previous = record.getInt("Progress");
        int goal = record.getInt("Goal");
        int next = Math.min(goal, value);
        if (!record.getBoolean("Active") || next <= previous) return;
        record.putInt("Progress", next);
        JourneyData.get(player.server).setDirty();
        if (next == goal) {
            message(player, "「" + record.getString("Title") + "」已达成，回酒馆冒险委托栏领取报酬。");
        }else if(record.getString("Kind").equals("kill")||record.getString("Kind").equals("breed")){
            player.displayClientMessage(Component.literal("「"+record.getString("Title")+"」 "+next+"/"+goal),true);
        }
    }

    public static void message(ServerPlayer p,String text){
        p.sendSystemMessage(Component.literal(text));
        JourneyNetwork.reportBoard(p,text);
    }
}
