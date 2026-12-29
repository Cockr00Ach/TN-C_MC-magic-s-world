package com.tnc.tnc.npc;

import com.mojang.logging.LogUtils;
import com.tnc.tnc.warrior.forge.IslandSmithy;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * "固定 NPC" 的登记表 —— 存在存档里的世界级数据（{@code SavedData}）。
 *
 * <h2>位置怎么存：锚点 + 偏移，而不是绝对坐标</h2>
 * 天空岛是**按存档生成的**，每个存档位置都不同。所以这里存的是
 * <b>「相对天空岛某个锚点的偏移」</b>（见 {@link SkyIslandAnchors}），
 * 放置时按该存档的真实坐标算出来 —— 这样换存档 NPC 会跟着岛走。
 *
 * <p>也支持绝对坐标锚点（{@link SkyIslandAnchors.Anchor} 之外用 {@code ABSOLUTE}），
 * 留给"不在岛上的 NPC"以及调试用。
 *
 * <p>数据文件：{@code <存档>/data/tnc_npc_placements.dat}。
 */
public class NpcPlacementSavedData extends net.minecraft.world.level.saveddata.SavedData {

    private static final Logger LOGGER = LogUtils.getLogger();
    public static final String DATA_NAME = "tnc_npc_placements";

    /** 绝对坐标锚点（不在天空岛上的 NPC / 调试）。 */
    public static final String ABSOLUTE = "ABSOLUTE";

    /**
     * 一条登记。
     *
     * @param npcId  实体 id（如 {@code self}，对应 {@code tnc:self}）
     * @param anchor 锚点名（{@link SkyIslandAnchors.Anchor} 的名字，或 {@code ABSOLUTE}）
     * @param dx/dy/dz 相对锚点的偏移；{@code ABSOLUTE} 时它们就是世界坐标
     */
    public record Placement(String npcId, String anchor, int dx, int dy, int dz) {
    }

    private final Map<String, Placement> placements = new HashMap<>();

    /**
     * 本存档已经采用过的 {@link NpcPlacementDefaults} 版本。
     * {@code 0} = 这个存档早在版本机制存在之前就存过盘（或还没播种过）。
     */
    private int defaultsVersion = 0;
    private Placement previousSelf;
    private static final Placement ORIGINAL_CAVA = new Placement("cava", "CENTER", 15, 0, -15);
    private static final Placement ORIGINAL_BROM = new Placement("dwarf_brom", "CENTER", 19, 0, -12);
    private static final TicketType<ChunkPos> SMITH_MOVE = TicketType.create(
            "tnc_smith_workshop_move", Comparator.comparingLong(ChunkPos::toLong), 40);
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> SELF_MOVE = net.minecraft.server.level.TicketType.create("tnc_self_tavern_move",java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong),40);

    public static NpcPlacementSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                NpcPlacementSavedData::load, NpcPlacementSavedData::new, DATA_NAME);
    }

    public static NpcPlacementSavedData load(CompoundTag tag) {
        NpcPlacementSavedData data = new NpcPlacementSavedData();
        data.defaultsVersion = tag.getInt("DefaultsVersion"); // 老存档没有这个键 → 0 → 下次启动刷新一次
        if(tag.contains("PreviousSelf",10)){var t=tag.getCompound("PreviousSelf");data.previousSelf=new Placement("self",t.getString("Anchor"),t.getInt("DX"),t.getInt("DY"),t.getInt("DZ"));}
        ListTag list = tag.getList("Npcs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            String id = e.getString("Id");
            if (id.isEmpty()) {
                continue;
            }
            data.placements.put(id, new Placement(id,
                    e.contains("Anchor") ? e.getString("Anchor") : ABSOLUTE,
                    e.getInt("DX"), e.getInt("DY"), e.getInt("DZ")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        placements.values().forEach(p -> {
            CompoundTag e = new CompoundTag();
            e.putString("Id", p.npcId());
            e.putString("Anchor", p.anchor());
            e.putInt("DX", p.dx());
            e.putInt("DY", p.dy());
            e.putInt("DZ", p.dz());
            list.add(e);
        });
        tag.put("Npcs", list);
        tag.putInt("DefaultsVersion", defaultsVersion);
        if(previousSelf!=null){var t=new CompoundTag();t.putString("Anchor",previousSelf.anchor());t.putInt("DX",previousSelf.dx());t.putInt("DY",previousSelf.dy());t.putInt("DZ",previousSelf.dz());tag.put("PreviousSelf",t);}else tag.remove("PreviousSelf");
        return tag;
    }

    // ------------------------------------------------------------------ API

    public void put(Placement placement) {
        placements.put(placement.npcId(), placement);
        this.setDirty();
    }

    public Placement get(String npcId) {
        return placements.get(npcId);
    }

    public Map<String, Placement> all() {
        return java.util.Collections.unmodifiableMap(placements);
    }

    public boolean remove(String npcId) {
        boolean removed = placements.remove(npcId) != null;
        if (removed) {
            this.setDirty();
        }
        return removed;
    }

    // ------------------------------------------------------------------ 坐标解析

    /**
     * 把登记换算成**这个世界里**的实际坐标。
     *
     * @return 坐标；天空岛锚点还没就绪时返回 {@code null}（调用方跳过这次补位）
     */
    public BlockPos resolve(ServerLevel level, Placement placement) {
        if (ABSOLUTE.equals(placement.anchor())) {
            return new BlockPos(placement.dx(), placement.dy(), placement.dz());
        }
        SkyIslandAnchors.Anchor anchor;
        try {
            anchor = SkyIslandAnchors.Anchor.valueOf(placement.anchor());
        } catch (IllegalArgumentException e) {
            LOGGER.error("TN-C npc: unknown anchor '{}' for {} —— 登记已失效，请重新 place",
                    placement.anchor(), placement.npcId());
            return null;
        }
        BlockPos base = SkyIslandAnchors.resolve(level, anchor);
        if (base == null) {
            return null;
        }
        return base.offset(placement.dx(), placement.dy(), placement.dz());
    }

    // ------------------------------------------------------------------ 补位

    /** 检查所有登记的 NPC：算得出坐标、但实体不在 → 补一个。返回本次补的数量。 */
    public int ensureAll(ServerLevel overworld) {
        int spawned = 0;
        for (Placement p : placements.values()) {
            if (ensureOne(overworld, p)) {
                spawned++;
            }
        }
        return spawned;
    }

    /**
     * ★ 一行式"NPC 到底在不在"自检（2026-09-22 加）。
     *
     * <p>为什么需要：实机验收的痛点是**没法立刻分辨**"NPC 真在 / 只是我没看见 /
     * 我离得太远它还没补上"。{@link #ensureOne} 的日志只说明"我尝试放了"（坑见交接文档 8.5），
     * 所以这里**回查一次事实**并汇总成一行，让作者一眼就能下结论。
     *
     * <p>每个 NPC 三种结论：
     * <ul>
     *   <li>{@code id=在} —— 实体确实在（立刻可见）；</li>
     *   <li>{@code id=待补(原因)} —— 还没补上，但原因是"锚点没就绪 / 区块不在实体刻范围"，
     *       走过去就会出来，<b>不是</b>故障；</li>
     *   <li>{@code id=缺失!(原因)} —— 该在、而且放得进去，偏偏不在 → <b>真有问题</b>，
     *       会在日志里以 WARN 打出来并附原因。</li>
     * </ul>
     *
     * @param notifyOnlyOnChange 只在结论翻转时打日志（避免每秒刷屏）
     */
    public String selfCheck(ServerLevel level, boolean notifyOnlyOnChange) {
        StringBuilder line = new StringBuilder();
        List<String> missing = new java.util.ArrayList<>();

        for (Placement p : placements.values()) {
            String id = p.npcId();
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(
                    ResourceLocation.fromNamespaceAndPath(com.tnc.tnc.TNMod.MODID, id));
            BlockPos want = resolve(level, p);
            if (type == null) {
                line.append('[').append(id).append("=缺失!(实体类型未注册)] ");
                missing.add(id);
                continue;
            }
            if (findNear(level, type, want == null ? BlockPos.ZERO : want, 24.0D) != null) {
                line.append('[').append(id).append("=在] ");
                continue;
            }
            String reason = want == null ? "锚点未就绪"
                    : !level.hasChunkAt(want) ? "区块未加载"
                    : !level.isPositionEntityTicking(want) ? "不在实体刻范围（没人靠近）"
                    : null;
            if (reason == null) {
                line.append('[').append(id).append("=缺失!] ");
                missing.add(id);
            } else {
                line.append('[').append(id).append("=待补(").append(reason).append(")] ");
            }
        }

        String text = line.toString().trim();
        boolean ok = missing.isEmpty();
        if (!notifyOnlyOnChange || ok != lastSelfCheckOk || (!ok && !warnedMissing)) {
            if (ok) {
                LOGGER.info("TN-C npc self-check: 登记的都到位 -> {}", text);
            } else {
                LOGGER.warn("TN-C npc self-check: 有缺失 {} -> {}", missing, text);
            }
        }
        lastSelfCheckOk = ok;
        warnedMissing = !ok;
        return text;
    }

    /** 上一次自检是否全在（只在结论翻转时打日志）。 */
    private boolean lastSelfCheckOk = true;
    private boolean warnedMissing = false;

    /**
     * 确保**默认登记**存在于本存档里，并在默认表版本升级时刷新它们。
     *
     * <p>规则（按顺序）：
     * <ol>
     *   <li>缺的补上；</li>
     *   <li>存档记的默认表版本 < {@link NpcPlacementDefaults#VERSION} 时，
     *       用新默认值覆盖**同名条目**（否则我改了默认值，已经玩过的存档不会跟着变，
     *       每次都要手敲命令 —— 用户明确要求"下一个新存档直接看到"）；</li>
     *   <li>刷新完把版本号写进存档，避免每次启动都覆盖。</li>
     * </ol>
     *
     * <p>想手动调位置：跑 {@code /tnc npc here <id>}，然后<b>把 {@code /tnc npc list}
     * 打出的那一行抄回 {@link NpcPlacementDefaults#DEFAULTS} 并给 VERSION +1</b> ——
     * 这样手动值会被固化成新默认，不会被下次刷新顶掉。
     *
     * @return 本次新增或刷新的条数
     */
    public int seedDefaults() {
        int changed = 0;
        boolean refresh = defaultsVersion < NpcPlacementDefaults.VERSION;

        for (Placement def : NpcPlacementDefaults.DEFAULTS) {
            Placement existing = placements.get(def.npcId());
            if (existing == null) {
                placements.put(def.npcId(), def);
                changed++;
            } else if (refresh && !existing.equals(def) && !def.npcId().equals("cava")
                    && (defaultsVersion<7||(defaultsVersion<9 && def.npcId().equals("self")))) {
                if(def.npcId().equals("self")&&def.anchor().equals("ORIGIN")&&previousSelf==null)previousSelf=existing;
                LOGGER.info("TN-C npc: refreshing default placement of {} -> {} (was {})",
                        def.npcId(), def, existing);
                placements.put(def.npcId(), def);
                changed++;
            }
        }

        if (defaultsVersion != NpcPlacementDefaults.VERSION) {
            defaultsVersion = NpcPlacementDefaults.VERSION;
            this.setDirty();
        }
        if (changed > 0) {
            this.setDirty();
            LOGGER.info("TN-C npc: seeded/refreshed {} default placement(s) (defaults v{})",
                    changed, NpcPlacementDefaults.VERSION);
        }
        return changed;
    }

    private static boolean tavernSelf(Placement p){var target=com.tnc.tnc.tavern.TavernUpgrade.SELF;return p.npcId().equals("self")&&p.anchor().equals("ORIGIN")&&p.dx()==target.getX()&&p.dy()==target.getY()&&p.dz()==target.getZ();}
    public boolean ensureOne(ServerLevel level, Placement placement) {
        // Island story actors join only after the terrain pass, in every new world.
        if(!ABSOLUTE.equals(placement.anchor())&&!com.tnc.tnc.world.SkyLandscapeUpgrade.complete(level.getServer()))return false;
        // ★ 岛屿没生成完就别放 —— 生成中途 CENTER 这类坐标已经有值了，但路面还没铺完，
        //   这时放上去 NPC 会掉进虚空（而且生成器随后还会改地形，等于白放）。
        //   跳过这次；每 5 秒一次的自检会在岛 COMPLETE 之后自动把它放出来。
        boolean islandAnchor = !ABSOLUTE.equals(placement.anchor());
        if (islandAnchor
                && level != SkyIslandWorlds.island(level.getServer())) {
            return false;
        }
        if (islandAnchor && !SkyIslandAnchors.isComplete(level)) {
            return false;
        }

        BlockPos pos = resolve(level, placement);
        if (pos == null) {
            return false; // 锚点还没就绪（天空岛没生成完）—— 安静跳过，下次再试
        }
        if (placement.equals(get(placement.npcId()))) {
            BlockPos post = storyPost(level, placement);
            if (post != null && !post.equals(pos)) return moveToStoryPost(level, placement, pos, post);
        }
        // ★★ 别在"没在实体刻"的区块里放（2026-09-22 修，日志实锤）★★
        // 背景：上一个存档的日志里 self 每 5 秒被"restored"一次、连着 18 次，而 `remove()` 的
        // 警告一次都没打 —— 说明**实体不是被移除的，是压根没进去**。原因就在这一层：
        // `onAddedToWorld()` 在 Forge 的事件链上**先于**"这个实体到底加没加进去"被调用，
        // 所以"added/restored"日志只证明我们**尝试**放了，不证明它在世界里。
        // 玩家后来传送到另一片天空岛（离这儿 750 格）时，这个区块不在实体刻范围内，
        // 实体就一次次被丢掉、又一次次被重新尝试 —— 白刷 18 遍。
        // 放不进去不要紧：登记还在，玩家一靠近就会补上（NpcPlacementEvents 每秒复查）。
        if (!canHoldEntity(level, pos)) {
            return false;
        }
        // ★ 修正（2026-09-22，用户实测反馈）：以前这里**无条件**用高度图贴地，
        //   结果把用户明确指定的 Y 覆盖掉了 —— 用户在 179 登记，NPC 被抬到 200（差 21 格），
        //   表现就是"命令回显对、但人看不见"。
        //   现在只做**最小必要修正**：目标格本来就站得住 → 原样用；
        //   只有被方块占住 / 脚下悬空 / 区块没加载时，才去就近找落点。
        boolean trainer = placement.npcId().equals("beastmaster");
        if (trainer && !level.areEntitiesLoaded(new ChunkPos(pos).toLong())) return false;
        BlockPos adjusted = adjustToStandable(level, pos);
        if (trainer && (adjusted == null || !isStandable(level, adjusted)
                || !level.getFluidState(adjusted).isEmpty()
                || !level.getBlockState(adjusted.above(2)).getCollisionShape(level, adjusted.above(2)).isEmpty())) return false;
        if (adjusted != null) {
            pos = adjusted;
        }

        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(com.tnc.tnc.TNMod.MODID, placement.npcId()));
        if (type == null) {
            LOGGER.error("TN-C npc: placement references unknown entity type tnc:{}", placement.npcId());
            return false;
        }
        if(placement.npcId().equals("self")&&previousSelf!=null){
            var oldPos=resolve(level,previousSelf);if(oldPos==null)return false;
            var chunks=new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();var center=new net.minecraft.world.level.ChunkPos(oldPos);
            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){var c=new net.minecraft.world.level.ChunkPos(center.x+dx,center.z+dz);chunks.add(c);level.getChunkSource().addRegionTicket(SELF_MOVE,c,2,c);}
            if(chunks.stream().anyMatch(c->!level.hasChunk(c.x,c.z)||!level.areEntitiesLoaded(c.toLong())))return false;
            var original=findNear(level,type,oldPos,24);if(original!=null){float yaw=tavernSelf(placement)?com.tnc.tnc.tavern.TavernUpgrade.SELF_YAW:180;original.moveTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,yaw,0);if(original instanceof net.minecraft.world.entity.LivingEntity living){living.setYHeadRot(yaw);living.setYBodyRot(yaw);}}
            previousSelf=null;setDirty();for(var c:chunks)level.getChunkSource().removeRegionTicket(SELF_MOVE,c,2,c);
            if(original!=null){LOGGER.info("TN-C relocated original Self to tavern, retaining UUID {}",original.getUUID());return true;}
        }
        if (findNear(level, type, pos, 24.0D) != null) {
            return false;
        }

        Entity entity = type.create(level);
        if (entity == null) {
            LOGGER.error("TN-C npc: failed to create tnc:{}", placement.npcId());
            return false;
        }
        float yaw=trainer ? -18F : tavernSelf(placement)?com.tnc.tnc.tavern.TavernUpgrade.SELF_YAW:level.random.nextFloat()*360.0F;
        entity.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,yaw,0.0F);
        if(entity instanceof net.minecraft.world.entity.LivingEntity living){living.setYHeadRot(yaw);living.setYBodyRot(yaw);}
        boolean added = level.addFreshEntity(entity);
        // 回查一遍 —— 这是唯一可信的成功判据（理由见上）。
        boolean there = findNear(level, type, pos, 4.0D) != null;
        if (there) {
            LOGGER.info("TN-C npc: restored tnc:{} at {} (anchor={} offset={}/{}/{})",
                    placement.npcId(), pos, placement.anchor(), placement.dx(), placement.dy(), placement.dz());
            return true;
        }
        LOGGER.warn("TN-C npc: FAILED to place tnc:{} at {} —— addFreshEntity={} 实体刻={} 区块已加载={} "
                        + "同类型已加载实体={} alive={} removed={} 维度={}",
                placement.npcId(), pos, added, level.isPositionEntityTicking(pos),
                level.hasChunkAt(pos), countLoaded(level, type),
                entity.isAlive(), entity.isRemoved(), level.dimension().location());
        return false;
    }

    /** Only the untouched island defaults follow the workshop when it is first built. */
    private static final Placement OLD_ZHOU = new Placement("zuowang", "CENTER", 127, 54, -90);
    private static final Placement OLD_HUAI = new Placement("huai", "CENTER", 12, 0, -13);

    // Keep the old defaults as migration markers until the original actor can be moved safely.
    // The same destination must guide distant visitors before the destination chunk ticks.
    BlockPos storyPost(ServerLevel level, Placement placement) {
        BlockPos fallback = resolve(level, placement);
        if (fallback == null) return null;
        if (OLD_ZHOU.equals(placement) && com.tnc.tnc.world.SkyIslandSavedData.get(level).rebuiltSkyhaven()) {
            BlockPos house = fallback.offset(16-127, -54, -10+90);
            return level.hasChunkAt(house) && !isStandable(level,house) ? fallback : house;
        }
        BlockPos offset = workshopOffset(placement);
        if (offset == null) return fallback;
        BlockPos floor = IslandSmithy.floorCenter(level);
        if (floor == null) return fallback;
        BlockPos post = floor.offset(offset);
        return level.hasChunkAt(post) && !isStandable(level,post) ? fallback : post;
    }

    static BlockPos workshopOffset(Placement placement) {
        if (OLD_HUAI.equals(placement)) return new BlockPos(2, 1, 3);
        if (ORIGINAL_CAVA.equals(placement)) return new BlockPos(-3, 1, 1);
        if (ORIGINAL_BROM.equals(placement)) return new BlockPos(-2, 1, 3);
        return null;
    }

    /**
     * Keep the legacy registration as the pending move until both entity stores are ready.
     * A player visiting the workshop first must not cause a replacement for a still-unloaded smith.
     */
    private boolean moveToStoryPost(ServerLevel level, Placement original, BlockPos oldPost, BlockPos post) {
        if (!canHoldEntity(level, post) || !level.areEntitiesLoaded(new ChunkPos(post).toLong())
                || !isStandable(level, post)) {
            return false;
        }
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(com.tnc.tnc.TNMod.MODID, original.npcId()));
        if (type == null) return false;
        // Cover the same 24-block search used for normal restoration, including boxes at chunk edges.
        List<ChunkPos> oldArea = ChunkPos.rangeClosed(new ChunkPos(oldPost.offset(-25, 0, -25)),
                new ChunkPos(oldPost.offset(25, 0, 25))).toList();
        for (ChunkPos chunk : oldArea) level.getChunkSource().addRegionTicket(SMITH_MOVE, chunk, 2, chunk);
        if (oldArea.stream().anyMatch(chunk -> !level.hasChunk(chunk.x, chunk.z)
                || !level.areEntitiesLoaded(chunk.toLong()))) return false;

        try {
            Entity smith = findNear(level, type, oldPost, 24);
            if (smith != null) {
                // Face the open southern entrance. Moving the entity keeps its UUID and dialogue state.
                smith.moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0, 0);
                if (smith instanceof TnDialogueNpc npc) {
                    npc.setYHeadRot(0);
                    npc.setYBodyRot(0);
                }
            }
            BlockPos offset = post.subtract(oldPost).offset(original.dx(), original.dy(), original.dz());
            Placement workshop = new Placement(original.npcId(), original.anchor(), offset.getX(), offset.getY(), offset.getZ());
            put(workshop);
            if (smith == null) return ensureOne(level, workshop);
            LOGGER.info("TN-C moved original {} {} to story post {}", original.npcId(), smith.getUUID(), post);
            return true;
        } finally {
            for (ChunkPos chunk : oldArea) level.getChunkSource().removeRegionTicket(SMITH_MOVE, chunk, 2, chunk);
        }
    }

    /** 找附近最近的正式剧情实体。预览工坊的向导不能占用正式卡瓦的登记。 */
    public static Entity findNear(ServerLevel level, EntityType<?> type, BlockPos pos, double radius) {
        java.util.List<Entity> hits = level.getEntitiesOfClass(Entity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(radius),
                entity -> entity.getType() == type && !entity.getTags().contains(CavaNpcEntity.PREVIEW_SMITH_TAG));
        return hits.stream().min(Comparator.comparingDouble(entity ->
                entity.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))).orElse(null);
    }

    /** 统计**已加载范围内**该类型的实体总数（诊断用：区分"没生成"与"生成了但在别处"）。 */
    public static int countLoaded(ServerLevel level, EntityType<?> type) {
        return level.getEntities(
                net.minecraft.world.level.entity.EntityTypeTest.forClass(Entity.class),
                new net.minecraft.world.phys.AABB(
                        -3.0E7D, level.getMinBuildHeight(), -3.0E7D,
                        3.0E7D, level.getMaxBuildHeight(), 3.0E7D),
                e -> e.getType() == type).size();
    }

    /**
     * 这个格子现在**放得进实体吗**。
     *
     * <p>{@link ServerLevel#isPositionEntityTicking} 是原版给的准确判据：区块已加载
     * <b>且</b>在某个玩家的实体刻范围（simulation distance）内。不在这个范围里，
     * 放进去的实体会被立刻丢掉（玩家也看不见它），所以那种"成功"是假的。
     */
    private static boolean canHoldEntity(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.isPositionEntityTicking(pos);
    }

    /**
     * 只做**最小必要**的落点修正 —— 尊重调用方给的 Y。
     *
     * <p>规则（按优先级）：
     * <ol>
     *   <li><b>目标格 + 上一格都能站</b>（脚下不是空气）→ 返回原坐标（<b>一字不改</b>）；</li>
     *   <li>脚下是空气 → 向下找最近的地面（最多 8 格）；</li>
     *   <li>目标格被方块占住 → 向上找最近的可站立格（最多 6 格）；</li>
     *   <li>都不行 → 返回 {@code null}，由调用方保留原坐标（宁可放得难看，也别乱挪）。</li>
     * </ol>
     *
     * <p>⚠️ 这里曾经写成"无条件用高度图取最高地面"，那会把用户明确指定的高度整个覆盖掉
     * （用户站 179 → NPC 跑到 200）。<b>修正地形只该在"站不住"时发生。</b>
     */
    private static BlockPos adjustToStandable(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return pos; // 区块没加载：原样返回，等下次再试（不要在这里做判断）
        }
        // ① 站得住
        if (isStandable(level, pos)) {
            return pos;
        }
        // ② 脚下悬空 → 向下找地面
        for (int dy = 1; dy <= 8; dy++) {
            BlockPos down = pos.below(dy);
            if (isStandable(level, down)) {
                return down;
            }
            if (!level.getBlockState(down).isAir()) {
                break; // 碰到实体方块就停：再往下就是钻进去了
            }
        }
        // ③ 被占住 → 向上找
        for (int dy = 1; dy <= 6; dy++) {
            BlockPos up = pos.above(dy);
            if (isStandable(level, up)) {
                return up;
            }
        }
        return null;
    }

    /** 该格能站人吗：本格与上一格可穿过，且本格下方是实体方块。 */
    private static boolean isStandable(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        var below = level.getBlockState(pos.below());
        var feet = level.getBlockState(pos);
        var head = level.getBlockState(pos.above());
        return !below.isAir() && below.isSolidRender(level, pos.below())
                && feet.getCollisionShape(level, pos).isEmpty()
                && head.getCollisionShape(level, pos.above()).isEmpty();
    }

    /** 强制重放：先清掉附近的同类，再按登记坐标放一个。返回放置数量。 */
    public int respawn(ServerLevel level, String npcId) {
        Placement placement = placements.get(npcId);
        if (placement == null) {
            return 0;
        }
        BlockPos pos = resolve(level, placement);
        if (pos == null) {
            return 0;
        }
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(com.tnc.tnc.TNMod.MODID, npcId));
        if (type == null) {
            return 0;
        }
        Entity old = findNear(level, type, pos, 24.0D);
        if (old != null) {
            old.discard();
        }
        return ensureOne(level, placement) ? 1 : 0;
    }

    /** 打印一遍登记表（诊断用）。 */
    public String describe() {
        if (placements.isEmpty()) {
            return "(none)";
        }
        StringBuilder sb = new StringBuilder();
        placements.values().forEach(p -> sb.append(p.npcId()).append('@').append(p.anchor())
                .append(p.dx() >= 0 ? "+" : "").append(p.dx()).append('/')
                .append(p.dy() >= 0 ? "+" : "").append(p.dy()).append('/')
                .append(p.dz() >= 0 ? "+" : "").append(p.dz()).append(' '));
        return sb.toString().trim();
    }

    /** 此存档的天空岛所在维度；旧存档可位于主世界。 */
    public static ServerLevel overworldOf(net.minecraft.server.MinecraftServer server) {
        return com.tnc.tnc.world.SkyIslandWorlds.island(server);
    }
}
