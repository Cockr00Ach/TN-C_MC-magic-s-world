package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.adventure.ContractCatalog;
import com.tnc.tnc.adventure.InventoryTransaction;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** A hired smith advances one paid job per working second at the intact public workshop. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class ForgeCommission {
    private static final Set<String> WORKERS = Set.of("ore_sorter","charcoal_burner","haft_carver",
            "leatherworker","porter","rivet_smith");
    private static final String EMPLOYER = "TncForgeEmployer";
    private static final WeakHashMap<LivingEntity, Long> lastOwnerClick = new WeakHashMap<>();
    static final int DURATION = 60;

    private ForgeCommission() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity worker)) return;
        var result = interact(player,worker,event.getHand());
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    public static InteractionResult interact(ServerPlayer player, LivingEntity worker, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !worker.isAlive() || worker.level() != player.level()
                || !smithyWorker(worker) || !hired(worker)) return InteractionResult.PASS;
        if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(worker) > 36
                || com.tnc.tnc.combat.DownedCombat.isDowned(player)) return InteractionResult.FAIL;
        var data = worker.getPersistentData();
        if (!player.getUUID().equals(data.getUUID(EMPLOYER))) {
            tell(player,"这位工匠已受雇，只接雇主的订单。");
            return InteractionResult.CONSUME;
        }
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        var bench = boundBench(worker);
        if (bench.isPresent()) {
            tell(player,"这位矮人在你的工坊工作，请到工作台 " + bench.get().pos().toShortString() + " 存料、下单或领货。");
            return InteractionResult.CONSUME;
        }
        // The resident and the Forge interaction event may both route the same click here.
        long tick = player.serverLevel().getGameTime();
        Long lastTick = lastOwnerClick.put(worker,tick);
        if (lastTick != null && lastTick == tick) return InteractionResult.CONSUME;
        var ledger = ForgeCommissionLedger.get(player.serverLevel());
        var orders = ledger.queue(worker.getUUID(),player);
        var held = player.getMainHandItem();
        if (held.isEmpty() && claim(player,worker,ledger,orders)) return InteractionResult.CONSUME;
        if (!atWorkshop(worker)) {
            tell(player,"请把工匠带到公共铁匠铺。炉、砧、槽和装配座齐全时开工，离站会暂停。");
            return InteractionResult.CONSUME;
        }
        return orderAtWorkshop(player,worker,ledger,orders);
    }

    static InteractionResult orderAtWorkshop(ServerPlayer player, LivingEntity worker, ForgeCommissionLedger ledger, ListTag orders) {
        var held = player.getMainHandItem();
        var design = ForgeWeaponCatalog.find(WarriorForgeEntity.getCommissionDesign(player));
        if (design == null) {
            tell(player,"先在空炉前潜行、空手右键，选择要代工的兵器。");
            return InteractionResult.CONSUME;
        }
        if (!ForgeBlueprints.require(player,design)) return InteractionResult.CONSUME;
        boolean blank=BlankBenchBlock.isBlank(held);
        if (blank && (design.rank()<1 || !held.is(WarriorForgeContent.CORES[design.rank()]))) {
            tell(player,"武器胚等级与所选图样不符，未扣料。");
            return InteractionResult.CONSUME;
        }
        var material = blank || held.is(Items.IRON_INGOT) ? ForgeMaterial.BASE : WarriorForgeEntity.getCommissionMaterial(player);
        var grip = grip(design.pattern());
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("你的委托图样 · ").append(design.title())
                    .append(" · " + design.pattern().iron + " 铁锭" + design.extraCost() + " + 1 ").append(grip.getDescription()).append("。持铁锭或同级胚下单，一级胚可替代基础铁锭。"));
            tell(player,"改用 " + design.pattern().iron + " 灵纹铁" + (material == ForgeMaterial.RADIANT ? " + 2 曜纹金" : "")
                    + " 可做" + material.title + "。柄件仍需一个。");
            tell(player,status(orders,worker.getPersistentData()));
            return InteractionResult.CONSUME;
        }
        if (!blank && !held.is(Items.IRON_INGOT) && !held.is(ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id("spirit_iron")))) {
            tell(player,!orders.isEmpty() && finished(orders.getCompound(0))
                    ? "成品已保管好，腾出主手再右键领取。"
                    : "空手看订单，持铁锭、同级武器胚或灵纹铁下单。");
            return InteractionResult.CONSUME;
        }
        var needs=ForgeBenchOrders.requirements(design.id(),material,blank);
        if (needs.isEmpty() || !placeOrder(player,worker,design,material,grip,ledger,orders,needs)) {
            var msg=Component.literal("未扣料 · ").append(design.title()).append(" 需要 ");
            needs.forEach((item,num)->msg.append(item.getDescription()).append(" ×"+num+" "));
            player.sendSystemMessage(msg);
            return InteractionResult.CONSUME;
        }
        player.sendSystemMessage(Component.literal("已收料 · ").append(design.title()).append(" · " + status(orders,worker.getPersistentData())));
        return InteractionResult.CONSUME;
    }

    /** The hiring service calls this after checking the contract and before removing the worker. */
    public static boolean hasOutstanding(ServerPlayer owner, LivingEntity worker) {
        var pos = boundBench(worker).orElse(null);
        if (pos != null) {
            // Dismissal is a one-off account check; an unloaded bench can still hold paid orders.
            var level = owner.serverLevel().getServer().getLevel(pos.dimension());
            if (level == null) return true;
            level.getChunkAt(pos.pos());
            if (level.getBlockEntity(pos.pos()) instanceof DwarfWorkbenchEntity bench) {
                ForgeBenchOrders.settleReceipts(owner,bench);
                if (ForgeBenchOrders.hasOutstanding(bench)) return true;
            }
        }
        return !ForgeCommissionLedger.get(owner.serverLevel()).queue(worker.getUUID(), owner).isEmpty();
    }

    static boolean smithyWorker(LivingEntity worker) {
        var id = ForgeRegistries.ENTITY_TYPES.getKey(worker.getType());
        return id != null && id.getNamespace().equals("tnc") && WORKERS.contains(id.getPath());
    }

    static boolean hired(LivingEntity worker) {
        var data = worker.getPersistentData();
        return data.hasUUID(EMPLOYER) && !data.getString("TncForgeTrade").isBlank();
    }

    public static java.util.Optional<net.minecraft.core.GlobalPos> boundBench(LivingEntity worker) {
        return ForgeBenchBinding.boundBench(worker);
    }

    public static boolean wantsWork(LivingEntity worker) {
        var bench = ForgeBenchBinding.loadedBench(worker);
        return bench != null && ForgeBenchOrders.wantsWork(bench);
    }

    public static void releaseBench(LivingEntity worker) {
        ForgeBenchBinding.release(worker);
    }

    /** Recruitment may be requested in a different dimension. Only load a previously built smithy. */
    public static boolean workshopReady(ServerLevel from) {
        var island = IslandSmithy.island(from.getServer());
        return island != null && stationsReady(island, IslandSmithy.floorCenter(island), true);
    }

    private static boolean atWorkshop(LivingEntity worker) {
        if (!(worker.level() instanceof ServerLevel level)) return false;
        var floor = IslandSmithy.floorCenter(level);
        return floor != null && worker.blockPosition().closerThan(floor, 12.5) && stationsReady(level, floor, false);
    }

    private static boolean stationsReady(ServerLevel level, BlockPos floor, boolean loadForRecruitment) {
        if (floor == null) return false;
        var press = IslandSmithy.publicPress(level);
        if (press == null) return false;
        var hearth = floor.offset(-3, 1, -1);
        var anvil = floor.above();
        var bath = floor.offset(3, 1, -1);
        for (var position : java.util.List.of(hearth, anvil, bath, press)) {
            if (!level.hasChunkAt(position)) {
                if (!loadForRecruitment) return false;
                level.getChunkAt(position);
            }
        }
        return level.getBlockState(hearth).is(WarriorForgeContent.HEARTH)
                && level.getBlockEntity(hearth) instanceof WarriorForgeEntity
                && level.getBlockState(anvil).is(WarriorForgeContent.ANVIL)
                && level.getBlockState(bath).is(WarriorForgeContent.BATH)
                && level.getBlockState(press).is(WarriorForgeContent.PRESS);
    }

    public static Item grip(ForgePattern pattern) {
        return switch (pattern) {
            case JIAN -> WarriorForgeContent.SWORD_GRIP;
            case MACE -> WarriorForgeContent.MACE_GRIP;
            default -> WarriorForgeContent.LONG_GRIP;
        };
    }

    static boolean claim(ServerPlayer player, LivingEntity worker, ForgeCommissionLedger ledger, ListTag orders) {
        if (!player.getMainHandItem().isEmpty()) return false;
        var account = ForgeCommissionLedger.account(player,worker.getUUID());
        ledger.reconcile(worker.getUUID(),player.getUUID(),orders,account);
        if (orders.isEmpty() || !finished(orders.getCompound(0))) return false;
        var product = ItemStack.of(orders.getCompound(0).getCompound("Result"));
        if (product.isEmpty()) {
            tell(player,"此单的成品尚无法读取，订单已保留。");
            return true;
        }
        ledger.recordDelivery(worker.getUUID(),player.getUUID(),orders,account);
        WarriorForgeEntity.giveWork(player,product);
        tell(player,"已领到成品 · 余单 " + orders.size());
        return true;
    }

    private static boolean placeOrder(ServerPlayer player, LivingEntity worker, ForgeWeaponCatalog.Entry design,
                                      ForgeMaterial material, Item grip, ForgeCommissionLedger ledger, ListTag orders,java.util.Map<Item,Integer> needs) {
        var account = ForgeCommissionLedger.account(player,worker.getUUID());
        ledger.reconcile(worker.getUUID(),player.getUUID(),orders,account);
        var payment = new InventoryTransaction(player.getInventory());
        var cost = new ArrayList<ContractCatalog.Material>();
        boolean offhandGrip = player.getOffhandItem().is(grip);
        needs.forEach((item,num)->{
            if (!offhandGrip || item!=grip)
                cost.add(new ContractCatalog.Material(ForgeRegistries.ITEMS.getKey(item).toString(),false,num));
        });
        if (!payment.take(cost,false)) return false;

        // Seal all chances and the native item's complete default data before consuming any input.
        var result = createProduct(design,material,player,worker,worker.getRandom());
        if (result.isEmpty()) return false;
        var order = new CompoundTag();
        order.put("Result",result.save(new CompoundTag()));
        order.putInt("Seconds",0);
        payment.commit();
        if (offhandGrip) {
            player.getOffhandItem().shrink(1);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        ForgeCommissionLedger.recordPayment(account,order);
        orders.add(order);
        ledger.update(worker.getUUID(),player.getUUID(),orders);
        return true;
    }

    static ItemStack createProduct(ForgeWeaponCatalog.Entry design, ForgeMaterial material, ServerPlayer player,
                                   LivingEntity worker, RandomSource random) {
        return createProduct(design,material,player.getUUID(),player.getGameProfile().getName(),worker,random);
    }

    static ItemStack createProduct(ForgeWeaponCatalog.Entry design, ForgeMaterial material, UUID maker, String makerName,
                                   LivingEntity worker, RandomSource random) {
        if (design == null || !design.equals(ForgeWeaponCatalog.find(design.id()))) return ItemStack.EMPTY;
        var s = ForgeCommissionQuality.work(design.pattern(),material,worker.getPersistentData().getInt("TncForgeTalent"),random);
        s.selectWeapon(design.id());
        var billet = new ItemStack(WarriorForgeContent.BILLET);
        var tag = billet.getOrCreateTag();
        tag.putUUID("Maker",maker);
        tag.putString("MakerName",makerName);
        tag.putUUID("WorkId",UUID.randomUUID());
        ForgeWeaponData.rollEnchantments(billet,s,random);
        s.assemble(ForgeSession.ASSEMBLY_IDEAL_TICKS,true);
        var result = design.item().getDefaultInstance().copyWithCount(1);
        ForgeWeaponData.finish(result,billet,s);
        if (ForgeWeaponData.quality(result) == ForgeQuality.PRIMORDIAL && random.nextInt(10) != 0) {
            // Rebuild from the original item so its name, combat modifiers and naming rights
            // all match the downgraded finish, without appending the same enchantments twice.
            s.lastBonus = s.bonusCap() - 1;
            result = design.newStack();
            ForgeWeaponData.finish(result,billet,s);
        }
        var record = result.getOrCreateTag().getCompound(ForgeWeaponData.KEY);
        record.putBoolean("Commissioned",true);
        record.putUUID("ForgeWorker",worker.getUUID());
        record.putString("ForgeWorkerName",worker.getDisplayName().getString());
        return result;
    }

    @SubscribeEvent
    public static void confirmSavedDeliveries(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ForgeCommissionLedger.get(player.serverLevel()).confirmLoadedPlayer(player.getUUID(),ForgeCommissionLedger.accounts(player));
        }
    }

    @SubscribeEvent
    public static void workingSecond(LivingEvent.LivingTickEvent event) {
        var worker = event.getEntity();
        if (!(worker.level() instanceof ServerLevel level) || !smithyWorker(worker)) return;
        if (boundBench(worker).isPresent()) {
            ForgeBenchOrders.tick(worker);
            return;
        }
        if (worker.tickCount % 20 != 0) return;
        var data = worker.getPersistentData();
        if (!worker.isAlive() || !hired(worker)) {
            data.remove("TncForgeBusy");
            data.remove("TncForgeStage");
            return;
        }
        var owner = data.getUUID(EMPLOYER);
        var ledger = ForgeCommissionLedger.get(level);
        var queue = ledger.queue(worker.getUUID(),owner);
        if (!queue.isEmpty() && atWorkshop(worker) && advance(queue,data)) {
            ledger.setDirty();
            return;
        }
        data.remove("TncForgeBusy");
        data.remove("TncForgeStage");
    }

    private static String stage(double seconds) {
        if (seconds < 15) return "heating";
        if (seconds < 40) return "shaping";
        if (seconds < 55) return "quenching";
        return "assembly";
    }

    static void advance(ListTag orders) {
        advance(orders,new CompoundTag());
    }

    static boolean advance(ListTag orders, CompoundTag worker) {
        for (var tag : orders) {
            var order = (CompoundTag)tag;
            if (finished(order)) continue;
            ForgeCommissionClock.workSecond(worker,order);
            if (finished(order)) {
                worker.remove("TncForgeBusy");
                worker.remove("TncForgeStage");
            } else {
                worker.putBoolean("TncForgeBusy",true);
                worker.putString("TncForgeStage",stage(ForgeCommissionClock.progress(order)));
            }
            return true;
        }
        return false;
    }

    private static boolean finished(CompoundTag order) {
        return ForgeCommissionClock.progress(order) >= DURATION;
    }

    static String status(ListTag orders) {
        return status(orders,new CompoundTag());
    }

    static String status(ListTag orders, CompoundTag worker) {
        int ready = 0;
        for (var tag : orders) {
            var order = (CompoundTag)tag;
            if (finished(order)) { ready++; continue; }
            double seconds = ForgeCommissionClock.progress(order);
            String stage = switch (stage(seconds)) {
                case "heating" -> "烧坯";
                case "shaping" -> "落锤";
                case "quenching" -> "淬火";
                default -> "装柄";
            };
            return stage + " · 本单" + ForgeCommissionClock.estimate(worker,order) + "，等候 " + (orders.size()-ready-1)
                    + " 单，待领 " + ready + " 件。";
        }
        return ready == 0 ? "当前空闲。空手可查进度、领成品。" : "已完成 " + ready + " 件，空手领取。";
    }

    private static void tell(ServerPlayer player, String message) { player.sendSystemMessage(Component.literal(message)); }
}
