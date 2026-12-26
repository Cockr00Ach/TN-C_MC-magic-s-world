package com.tnc.tnc.warrior.forge;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.lang.reflect.Method;
import net.minecraft.server.players.PlayerList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="tnc")
public final class ForgeBenchOrders {
    public record View(Component product, double seconds, int waiting, int ready, String state, @Nullable UUID readyOrder, @Nullable UUID cancelOrder) {}
    // A claim changes the inventory and its receipt in one player save. Until that save succeeds the
    // complete, ready order stays in the workbench's chunk as the recoverable copy.
    private static final WeakHashMap<ServerPlayer,Set<String>> UNSAVED = new WeakHashMap<>();
    private ForgeBenchOrders() {}

    private static String receiptKey(DwarfWorkbenchEntity b) {
        return b.getLevel().dimension().location()+"@"+b.getBlockPos().asLong();
    }

    private static CompoundTag receipts(ServerPlayer p) {
        var data = p.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG,Tag.TAG_COMPOUND)) data.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        var kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains("TncBenchReceipts",Tag.TAG_COMPOUND)) kept.put("TncBenchReceipts",new CompoundTag());
        return kept.getCompound("TncBenchReceipts");
    }

    @SubscribeEvent
    public static void saved(PlayerEvent.SaveToFile event) {
        if (event.getEntity() instanceof ServerPlayer p) UNSAVED.remove(p);
    }

    private static void reconcile(ServerPlayer p, DwarfWorkbenchEntity b) {
        String key = receiptKey(b);
        if (UNSAVED.getOrDefault(p,Set.of()).contains(key)) return;
        long confirmed = receipts(p).getLong(key);
        if (confirmed > 0 && b.orders().removeIf(t -> ((CompoundTag)t).getLong("Sequence") <= confirmed)) b.setChanged();
    }

    private static final class PlayerCheckpoint {
        // Protected vanilla PlayerList.save(ServerPlayer); use Forge's mapping-aware lookup.
        static final Method SAVE = findSave();
        private static Method findSave() {
            try {
                return ObfuscationReflectionHelper.findMethod(PlayerList.class,"m_6765_",ServerPlayer.class);
            } catch (ObfuscationReflectionHelper.UnableToFindMethodException dev) {
                try {
                    Method save = PlayerList.class.getDeclaredMethod("save",ServerPlayer.class);
                    save.setAccessible(true);
                    return save;
                } catch (NoSuchMethodException ex) { throw new IllegalStateException(ex); }
            }
        }
    }

    public static void settleReceipts(ServerPlayer owner,DwarfWorkbenchEntity bench) {
        if (!owner.getUUID().equals(bench.ownerId())) return;
        // Save only the collecting player's inventory when they immediately dismantle a bench.
        // SaveToFile is fired by Forge after the successful player file replacement; on disk
        // errors it never fires, and the ready order stays in escrow rather than disappearing.
        if (UNSAVED.getOrDefault(owner,Set.of()).contains(receiptKey(bench))) {
            try {
                PlayerCheckpoint.SAVE.invoke(owner.server.getPlayerList(),owner);
            } catch (ReflectiveOperationException ex) {
                com.mojang.logging.LogUtils.getLogger().warn("Could not checkpoint smithy pickup for {}",owner.getUUID(),ex);
            }
        }
        reconcile(owner,bench);
    }

    public static boolean hasOutstanding(DwarfWorkbenchEntity bench) { return !bench.orders().isEmpty(); }

    private static boolean finished(CompoundTag o) { return ForgeCommissionClock.progress(o) >= ForgeCommission.DURATION; }

    @Nullable private static CompoundTag firstWork(DwarfWorkbenchEntity b) {
        for (var t : b.orders()) if (!finished((CompoundTag)t)) return (CompoundTag)t;
        return null;
    }

    public static boolean wantsWork(DwarfWorkbenchEntity b) {
        var o = firstWork(b);
        return o != null && (o.getBoolean("Paid") || authorized(b,o,null) && payment(b,requirements(o,b.countItem(WarriorForgeContent.CORES[1]))) != null);
    }

    // Pre-blueprint queues have no authorization stamp. Leave them intact until the owner learns the plan.
    private static boolean authorized(DwarfWorkbenchEntity b,CompoundTag o,@Nullable ServerPlayer viewer) {
        if (!o.hasUUID("Maker") || !o.getUUID("Maker").equals(b.ownerId())) return false;
        if (o.getBoolean("PlanChecked")) return true;
        var design=ForgeWeaponCatalog.find(ResourceLocation.tryParse(o.getString("Design")));
        if (design==null) return false;
        if (!ForgeBlueprints.basic(design)) {
            var owner=viewer!=null ? viewer : ((ServerLevel)b.getLevel()).getServer().getPlayerList().getPlayer(b.ownerId());
            if (owner==null || !owner.getUUID().equals(b.ownerId()) || !ForgeBlueprints.knows(owner,design)) return false;
        }
        o.putBoolean("PlanChecked",true);
        b.setChanged();
        return true;
    }

    private static boolean mayUse(ServerPlayer p,DwarfWorkbenchEntity b) {
        return p.isAlive() && !p.isSpectator() && b.stillValid(p) && !com.tnc.tnc.combat.DownedCombat.isDowned(p);
    }

    public static Component enqueue(ServerPlayer p,DwarfWorkbenchEntity b,ResourceLocation id,ForgeMaterial material) {
        return enqueue(p,b,id,material,1);
    }

    public static Component enqueue(ServerPlayer p,DwarfWorkbenchEntity b,ResourceLocation id,ForgeMaterial material,int quantity) {
        if (!mayUse(p,b) || quantity<1 || quantity>64) return Component.literal("无法提交这批订单。");
        var worker = b.workerId();
        if (worker == null) return Component.literal("请先分派一名工匠。");
        var design = ForgeWeaponCatalog.find(id);
        if (design == null || material == null) return Component.literal("图样或坯料不可用。");
        if (!ForgeBlueprints.knows(p,design)) return Component.literal("图纸未学 · "+ForgeBlueprints.hint(design.rank()));
        reconcile(p,b);
        long seq = receipts(p).getLong(receiptKey(b));
        if (!b.orders().isEmpty()) seq = Math.max(seq,b.orders().getCompound(b.orders().size()-1).getLong("Sequence"));
        for (int i=0;i<quantity;i++) {
            var o = new CompoundTag();
            o.putLong("Sequence",Math.addExact(seq,i+1));
            o.putUUID("OrderId",UUID.randomUUID());
            o.putUUID("Worker",worker);
            o.putUUID("Maker",p.getUUID());
            o.putString("MakerName",p.getGameProfile().getName());
            o.putString("Design",id.toString());
            o.putBoolean("PlanChecked",true);
            o.putString("Material",material.name());
            o.putLong("Seed",p.serverLevel().random.nextLong());
            b.orders().add(o);
        }
        b.setChanged();
        return Component.literal("已排入 "+quantity+" 件").append(design.title()).append("，开工时按件扣料。");
    }

    public static Component cancelWaiting(ServerPlayer p,DwarfWorkbenchEntity b,UUID expectedOrder) {
        if (!mayUse(p,b) || expectedOrder==null) return Component.literal("订单不可撤回。");
        for (int i=0;i<b.orders().size();i++) {
            var o=b.orders().getCompound(i);
            if (o.getBoolean("Paid") || finished(o)) continue;
            if (!o.getUUID("OrderId").equals(expectedOrder)) break;
            b.orders().remove(i);
            b.setChanged();
            return Component.literal("已撤回一件未开工的订单。");
        }
        return Component.literal("这件订单已开工或已撤回。");
    }

    private static Map<Item,Integer> requirements(CompoundTag order,int blanks) {
        return requirements(ResourceLocation.tryParse(order.getString("Design")),ForgeMaterial.load(order.getString("Material")),blanks>0);
    }

    public static Map<Item,Integer> requirements(ResourceLocation id, ForgeMaterial material) {
        return requirements(id,material,false);
    }

    static Map<Item,Integer> requirements(ResourceLocation id, ForgeMaterial material,boolean useBasicBlank) {
        var design = ForgeWeaponCatalog.find(id);
        if (design==null || material==null) return Map.of();
        var costs = new LinkedHashMap<Item,Integer>();
        Item metal = material == ForgeMaterial.BASE ? Items.IRON_INGOT : ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id("spirit_iron"));
        if (metal==null || metal==Items.AIR) return Map.of();
        if (useBasicBlank && design.rank()==1 && material==ForgeMaterial.BASE) costs.put(WarriorForgeContent.CORES[1],1);
        else costs.put(metal, design.pattern().iron);
        if (design.blank()!=null) costs.put(design.blank(),1);
        costs.put(ForgeCommission.grip(design.pattern()),1);
        if (material == ForgeMaterial.RADIANT) {
            var gold = ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id("radiant_gold"));
            if (gold==null || gold==Items.AIR) return Map.of();
            costs.put(gold,2);
        }
        return costs;
    }

    public static Map<Item,Integer> reserved(DwarfWorkbenchEntity b) {
        var pending = new LinkedHashMap<Item,Integer>();
        var basic=WarriorForgeContent.CORES[1];
        int blanks=b.countItem(basic);
        for (var t : b.orders()) {
            var o=(CompoundTag)t;
            if (!o.getBoolean("Paid") && !finished(o))
                requirements(o,blanks-pending.getOrDefault(basic,0)).forEach((item,n)->pending.merge(item,n,Integer::sum));
        }
        return pending;
    }

    public static Component missing(DwarfWorkbenchEntity b,ResourceLocation id,ForgeMaterial material,int quantity) {
        return missing(b,requirements(id,material),quantity);
    }

    private static Component missing(DwarfWorkbenchEntity b,Map<Item,Integer> required,int quantity) {
        if (required.isEmpty()) return Component.literal("图样材料不可用");
        var text = Component.empty();
        required.forEach((item,n)->{
            int missing = n*quantity-b.countItem(item);
            if (missing>0) {
                if (!text.getSiblings().isEmpty()) text.append("、");
                text.append(materialName(item)+" ×"+missing);
            }
        });
        return text;
    }

    private static String materialName(Item item) {
        for (int rank=1; rank<WarriorForgeContent.CORES.length; rank++)
            if (item==WarriorForgeContent.CORES[rank]) return rank+"级武器胚";
        if (item==Items.IRON_INGOT) return "铁锭";
        if (item==WarriorForgeContent.SWORD_GRIP) return "剑柄";
        if (item==WarriorForgeContent.LONG_GRIP) return "长柄";
        if (item==WarriorForgeContent.MACE_GRIP) return "锤柄";
        return WarriorForgeContent.id("spirit_iron").equals(ForgeRegistries.ITEMS.getKey(item)) ? "灵纹铁" : "曜纹金";
    }

    @Nullable private static int[] payment(DwarfWorkbenchEntity b,Map<Item,Integer> needs) {
        if (needs.isEmpty()) return null;
        int[] costs = new int[b.getContainerSize()];
        for (var need : needs.entrySet())
            if (!reserve(b,costs,need.getKey(),need.getValue())) return null;
        return costs;
    }

    private static boolean reserve(DwarfWorkbenchEntity b,int[] costs,Item item,int amount) {
        if (item==null || item==Items.AIR) return false;
        for (int i=0;i<costs.length && amount>0;i++) {
            var stack = b.getItem(i);
            if (stack.is(item)) {
                int take = Math.min(amount,stack.getCount()-costs[i]);
                amount -= take;
                costs[i] += take;
            }
        }
        return amount==0;
    }

    public static Component claim(ServerPlayer p,DwarfWorkbenchEntity b,@Nullable UUID expectedOrder) {
        if (!mayUse(p,b) || expectedOrder==null) return Component.literal("没有可领的成品。");
        reconcile(p,b);
        var tickets = receipts(p);
        String key = receiptKey(b);
        for (var t : b.orders()) {
            var o = (CompoundTag)t;
            if (o.getLong("Sequence") <= tickets.getLong(key)) continue;
            if (!finished(o) || !o.getUUID("OrderId").equals(expectedOrder)) break;
            var product = ItemStack.of(o.getCompound("Result"));
            if (product.isEmpty()) return Component.literal("成品数据无法读取，订单已保留。");
            // Forged items have a unique ID and never merge. An empty slot also makes this
            // transaction independent of ground drops and other players' pickup.
            int slot = p.getInventory().getFreeSlot();
            if (slot < 0) return Component.literal("请先腾出一格背包。");
            p.getInventory().setItem(slot,product);
            p.getInventory().setChanged();
            tickets.putLong(key,o.getLong("Sequence"));
            UNSAVED.computeIfAbsent(p,k->new HashSet<>()).add(key);
            return Component.literal("已领取 ").append(product.getHoverName());
        }
        return Component.literal("这件成品已领取或尚未完工。");
    }

    public static View view(DwarfWorkbenchEntity b) {
        var level = (ServerLevel)b.getLevel();
        var p = b.ownerId()==null ? null : level.getServer().getPlayerList().getPlayer(b.ownerId());
        return view(b,p);
    }

    public static View view(DwarfWorkbenchEntity b,@Nullable ServerPlayer owner) {
        long received = 0;
        if (owner!=null && owner.getUUID().equals(b.ownerId())) {
            reconcile(owner,b);
            received = receipts(owner).getLong(receiptKey(b));
        }
        int ready=0, waiting=0;
        UUID next=null, cancel=null;
        CompoundTag active=null;
        for (var t : b.orders()) {
            var o = (CompoundTag)t;
            if (o.getLong("Sequence")<=received) continue;
            if (cancel==null && !o.getBoolean("Paid") && !finished(o)) cancel=o.getUUID("OrderId");
            if (finished(o)) {
                if (next==null) next=o.getUUID("OrderId");
                ready++;
            } else if (active==null) active=o;
            else waiting++;
        }
        var design = active==null ? null : ForgeWeaponCatalog.find(ResourceLocation.tryParse(active.getString("Design")));
        String state;
        if (b.workerId()==null) state="未绑定";
        else if (active==null) state=ready>0 ? "成品待领" : "空闲";
        else if (!active.getBoolean("Paid") && !authorized(b,active,owner)) {
            return new View(Component.literal("???"),0,waiting,ready,"待研习图纸 · 可撤单",next,cancel);
        }
        else if (!active.getBoolean("Paid") && payment(b,requirements(active,b.countItem(WarriorForgeContent.CORES[1])))==null) {
            var deficit=missing(b,requirements(active,b.countItem(WarriorForgeContent.CORES[1])),1);
            state="待料 · 缺"+deficit.getString();
        }
        else {
            var level = (ServerLevel)b.getLevel();
            if (!(level.getEntity(b.workerId()) instanceof LivingEntity worker)) state="工人未到岗";
            else if (ForgeBenchBinding.readyAtBench(worker,b)) state="正在敲打";
            else if (!level.getBlockState(b.frontPos()).getCollisionShape(level,b.frontPos()).isEmpty()
                    || !level.getBlockState(b.frontPos().above()).getCollisionShape(level,b.frontPos().above()).isEmpty()) state="台前受阻";
            else if (!worker.blockPosition().equals(b.frontPos())) state="工人正在前往工位";
            else state="等待工人对准工位";
        }
        return new View(design==null ? Component.empty() : design.title(),active==null ? 0 : ForgeCommissionClock.progress(active),waiting,ready,state,next,cancel);
    }

    static void tick(LivingEntity worker) {
        var b = ForgeBenchBinding.loadedBench(worker);
        var o = b==null ? null : firstWork(b);
        if (o==null || !o.getUUID("Worker").equals(worker.getUUID()) || !ForgeBenchBinding.readyAtBench(worker,b)) {
            worker.getPersistentData().remove("TncForgeBusy");
            worker.getPersistentData().remove("TncForgeStage");
            return;
        }
        var level = (ServerLevel)worker.level();
        var data = worker.getPersistentData();
        if (!o.getBoolean("Paid")) {
            var slots = authorized(b,o,null) ? payment(b,requirements(o,b.countItem(WarriorForgeContent.CORES[1]))) : null;
            if (slots==null) {
                data.remove("TncForgeBusy");
                data.remove("TncForgeStage");
                return;
            }
            var design = ForgeWeaponCatalog.find(ResourceLocation.tryParse(o.getString("Design")));
            var forged = ForgeCommission.createProduct(design,ForgeMaterial.load(o.getString("Material")),o.getUUID("Maker"),
                    o.getString("MakerName"),worker,RandomSource.create(o.getLong("Seed")));
            if (forged.isEmpty()) return;
            for (int i=0;i<slots.length;i++) if (slots[i]>0) b.removeItem(i,slots[i]);
            o.put("Result",forged.save(new CompoundTag()));
            o.putBoolean("Paid",true);
        }
        ForgeCommissionClock.workTicks(data,o,1);
        boolean busy = !finished(o);
        data.putBoolean("TncForgeBusy",busy);
        if (busy) data.putString("TncForgeStage","shaping"); else data.remove("TncForgeStage");
        b.setChanged();
        if (Math.floorMod(level.getGameTime()+Math.floorMod(worker.getUUID().hashCode(),24),24)==14) {
            Direction facing=b.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            Direction right=facing.getCounterClockWise();
            BlockPos pos=b.getBlockPos();
            double x=pos.getX()+.5+facing.getStepX()*.2625+right.getStepX()*.453125;
            double z=pos.getZ()+.5+facing.getStepZ()*.2625+right.getStepZ()*.453125;
            level.playSound(null,x,pos.getY()+.875,z,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.32f,1.13f);
            level.sendParticles(ParticleTypes.CRIT,x,pos.getY()+.89,z,5,.055,.035,.055,.065);
        }
    }
}
