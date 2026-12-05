package com.tnc.tnc.warrior.forge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** A single persisted assignment controls both the bench and the worker, across dimensions. */
public final class ForgeBenchBinding extends SavedData {
    private record Assignment(UUID owner, GlobalPos bench) {}
    private final Map<UUID,Assignment> workers = new HashMap<>();
    private final Map<GlobalPos,UUID> benches = new HashMap<>();

    private static ForgeBenchBinding get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                ForgeBenchBinding::load, ForgeBenchBinding::new, "tnc_dwarf_workbench_bindings");
    }

    private static ForgeBenchBinding load(CompoundTag data) {
        var store = new ForgeBenchBinding();
        for (var row : data.getList("Assignments",10)) {
            var e = (CompoundTag)row;
            var dimension = ResourceLocation.tryParse(e.getString("Dimension"));
            if (dimension == null || !e.hasUUID("Worker") || !e.hasUUID("Owner")) continue;
            var pos = GlobalPos.of(ResourceKey.create(Registries.DIMENSION,dimension),BlockPos.of(e.getLong("Pos")));
            UUID worker = e.getUUID("Worker");
            if (!store.benches.containsKey(pos) && !store.workers.containsKey(worker)) {
                store.benches.put(pos,worker);
                store.workers.put(worker,new Assignment(e.getUUID("Owner"),pos));
            }
        }
        return store;
    }

    @Override public CompoundTag save(CompoundTag data) {
        var entries = new ListTag();
        workers.forEach((worker,value) -> {
            var row = new CompoundTag();
            row.putUUID("Worker",worker);
            row.putUUID("Owner",value.owner);
            row.putString("Dimension",value.bench.dimension().location().toString());
            row.putLong("Pos",value.bench.pos().asLong());
            entries.add(row);
        });
        data.put("Assignments",entries);
        return data;
    }

    static Optional<GlobalPos> boundBench(LivingEntity worker) {
        if (!(worker.level() instanceof ServerLevel level)) return Optional.empty();
        var a = get(level).workers.get(worker.getUUID());
        var data = worker.getPersistentData();
        return a != null && data.hasUUID("TncForgeEmployer") && a.owner.equals(data.getUUID("TncForgeEmployer"))
                ? Optional.of(a.bench) : Optional.empty();
    }

    @Nullable public static UUID workerId(DwarfWorkbenchEntity bench) {
        if (!(bench.getLevel() instanceof ServerLevel level)) return null;
        return get(level).benches.get(GlobalPos.of(level.dimension(),bench.getBlockPos()));
    }

    private static boolean candidate(ServerPlayer owner,LivingEntity worker,ForgeBenchBinding store) {
        var data = worker.getPersistentData();
        return worker.isAlive() && ForgeCommission.smithyWorker(worker) && ForgeCommission.hired(worker)
                && owner.getUUID().equals(data.getUUID("TncForgeEmployer")) && !store.workers.containsKey(worker.getUUID());
    }

    public static List<LivingEntity> candidates(ServerPlayer owner,DwarfWorkbenchEntity bench) {
        if (!bench.stillValid(owner) || !owner.getUUID().equals(bench.ownerId())) return List.of();
        var choices = new ArrayList<LivingEntity>();
        var store = get(owner.serverLevel());
        for (var entity : owner.serverLevel().getAllEntities()) {
            if (entity instanceof LivingEntity living && candidate(owner,living,store)) choices.add(living);
        }
        choices.sort(Comparator.comparing((LivingEntity e) -> e.getDisplayName().getString()).thenComparing(LivingEntity::getUUID));
        return choices;
    }

    public static Component bind(ServerPlayer owner,DwarfWorkbenchEntity bench,UUID workerId) {
        if (!bench.stillValid(owner) || !owner.getUUID().equals(bench.ownerId()) || owner.isSpectator())
            return Component.literal("只能分派自己的工作台。");
        var level = owner.serverLevel();
        var store = get(level);
        var pos = GlobalPos.of(level.dimension(),bench.getBlockPos());
        if (store.benches.containsKey(pos)) return Component.literal("这张工作台已有人值守。");
        if (!(level.getEntity(workerId) instanceof LivingEntity worker) || !candidate(owner,worker,store))
            return Component.literal("工人已离开或已被分派。");
        if (ForgeCommission.hasOutstanding(owner,worker)) return Component.literal("先结清这位工人的公共铁匠铺订单。");
        store.benches.put(pos,workerId);
        store.workers.put(workerId,new Assignment(owner.getUUID(),pos));
        store.setDirty();
        return Component.literal("已分派 ").append(worker.getDisplayName());
    }

    public static Component unbind(ServerPlayer owner,DwarfWorkbenchEntity bench) {
        if (!bench.stillValid(owner) || !owner.getUUID().equals(bench.ownerId()) || owner.isSpectator())
            return Component.literal("只能管理自己的工作台。");
        ForgeBenchOrders.settleReceipts(owner,bench);
        if (!bench.isEmpty() || ForgeBenchOrders.hasOutstanding(bench))
            return Component.literal("请先结清订单、领取成品并取走余料。");
        removed(bench);
        return Component.literal("工位已腾空。");
    }

    static void removed(DwarfWorkbenchEntity bench) {
        if (!(bench.getLevel() instanceof ServerLevel level)) return;
        var store = get(level);
        UUID worker = store.benches.remove(GlobalPos.of(level.dimension(),bench.getBlockPos()));
        if (worker != null) {
            store.workers.remove(worker);
            store.setDirty();
        }
    }

    static void release(LivingEntity worker) {
        if (!(worker.level() instanceof ServerLevel level)) return;
        var store = get(level);
        var a = store.workers.remove(worker.getUUID());
        if (a != null) {
            store.benches.remove(a.bench);
            store.setDirty();
        }
    }

    static DwarfWorkbenchEntity loadedBench(LivingEntity worker) {
        if (!(worker.level() instanceof ServerLevel level)) return null;
        var pos = boundBench(worker).orElse(null);
        if (pos == null || !pos.dimension().equals(level.dimension()) || !level.hasChunkAt(pos.pos())) return null;
        return level.getBlockEntity(pos.pos()) instanceof DwarfWorkbenchEntity bench ? bench : null;
    }

    static boolean readyAtBench(LivingEntity worker, DwarfWorkbenchEntity bench) {
        if (!worker.isAlive() || worker.level() != bench.getLevel() || !worker.getUUID().equals(workerId(bench))) return false;
        var facing = bench.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        var front = bench.getBlockPos().relative(facing);
        if (!worker.blockPosition().equals(front) || worker.position().distanceToSqr(Vec3.atBottomCenterOf(front)) >= .16
                || !worker.level().noCollision(worker,worker.getBoundingBox())) return false;
        var center = Vec3.atCenterOf(bench.getBlockPos());
        float aim = (float)(Math.toDegrees(Math.atan2(center.z-worker.getZ(),center.x-worker.getX()))-90);
        return Math.abs(Mth.wrapDegrees(worker.getYRot()-aim)) <= 35;
    }
}
