package com.tnc.tnc.warrior.forge;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.tnc.tnc.combat.DownedCombat;
import com.tnc.tnc.home.HousingService;
import com.tnc.tnc.home.PlotCatalog;
import com.tnc.tnc.npc.NpcPlacementSavedData;
import com.tnc.tnc.skyacademy.SkyAcademyWorld;
import com.tnc.tnc.tavern.TavernOpening;
import com.tnc.tnc.world.SkyIslandSavedData;
import com.tnc.tnc.world.SkyIslandWorlds;
import com.tnc.tnc.world.SkyLandscapeUpgrade;
import com.tnc.tnc.world.SkyhavenArrival;
import com.tnc.tnc.world.skyhaven.SkyhavenContent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Persists the public workshop in the actual island dimension, including legacy overworld islands. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class IslandSmithy {
    private static final int X = IslandSmithyBuilding.HALF_X + 1;
    private static final int Z = IslandSmithyBuilding.HALF_Z + 1;
    private static final int HEIGHT = IslandSmithyBuilding.HEIGHT;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("tnc_island_smithy",
            Comparator.comparingLong(ChunkPos::toLong), 60);
    private static final Map<MinecraftServer, Search> SEARCHES = new WeakHashMap<>();

    private static final class State extends SavedData {
        BlockPos floor;
        boolean built, fitted;
        int buildingVersion;
        BlockPos bellows, press, blankBench;
        final Map<UUID, ArrayDeque<ItemStack>> recovered = new HashMap<>();

        static State get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(tag -> {
                State state = new State();
                if (tag.contains("Floor", 4)) state.floor = BlockPos.of(tag.getLong("Floor"));
                state.blankBench = tag.contains("BlankBench",4) ? BlockPos.of(tag.getLong("BlankBench")) : null;
                state.press = tag.contains("Press",4) ? BlockPos.of(tag.getLong("Press")) : null;
                state.bellows = tag.contains("Bellows",4) ? BlockPos.of(tag.getLong("Bellows")) : null;
                state.fitted = tag.getBoolean("FittedForge");
                state.buildingVersion = tag.getInt("BuildingVersion");
                state.built = state.floor != null && tag.getBoolean("Built");
                ListTag queue = tag.getList("RecoveredWork", Tag.TAG_COMPOUND);
                for (int i = 0; i < queue.size(); i++) {
                    CompoundTag entry = queue.getCompound(i);
                    if (!entry.hasUUID("Owner")) continue;
                    ItemStack stack = ItemStack.of(entry.getCompound("Item"));
                    if (!stack.isEmpty()) state.recovered.computeIfAbsent(entry.getUUID("Owner"),
                            owner -> new ArrayDeque<>()).addLast(stack);
                }
                return state;
            }, State::new, "tnc_island_smithy");
        }

        @Override public CompoundTag save(CompoundTag tag) {
            if (floor != null) tag.putLong("Floor", floor.asLong());
            if (blankBench != null) tag.putLong("BlankBench",blankBench.asLong());
            if (press != null) tag.putLong("Press",press.asLong());
            if (bellows != null) tag.putLong("Bellows",bellows.asLong());
            tag.putBoolean("Built", built); tag.putBoolean("FittedForge", fitted);
            tag.putInt("BuildingVersion", buildingVersion);
            ListTag queue = new ListTag();
            recovered.forEach((owner,items) -> {
                for (ItemStack stack : items) {
                    CompoundTag entry = new CompoundTag();
                    entry.putUUID("Owner", owner);
                    entry.put("Item", stack.save(new CompoundTag()));
                    queue.add(entry);
                }
            });
            if (!queue.isEmpty()) tag.put("RecoveredWork", queue);
            return tag;
        }
    }

    private static final class Search {
        final List<BlockPos> candidates;
        final Set<ChunkPos> held = new HashSet<>();
        int index, waiting;
        long retryAt;

        Search(BlockPos arrival, BlockPos center) {
            // The most accessible meadow in the authored town is east of its south gate.
            Set<BlockPos> ordered = new LinkedHashSet<>();
            ordered.add(arrival.offset(23, 0, -4));
            ordered.add(arrival.offset(24, 0, -4));
            ordered.add(center.offset(104, 0, -83));
            for (BlockPos anchor : List.of(arrival, center)) {
                for (int radius = 16; radius <= 96; radius += 16) {
                    for (int n = -radius; n <= radius; n += 16) {
                        ordered.add(anchor.offset(n, 0, radius));
                        ordered.add(anchor.offset(n, 0, -radius));
                        ordered.add(anchor.offset(radius, 0, n));
                        ordered.add(anchor.offset(-radius, 0, n));
                    }
                }
            }
            candidates = new ArrayList<>(ordered);
        }

        boolean load(ServerLevel level, BlockPos center) {
            Set<ChunkPos> wanted = new HashSet<>();
            for (int x = (center.getX() - X) >> 4; x <= (center.getX() + X) >> 4; x++) {
                for (int z = (center.getZ() - Z) >> 4; z <= (center.getZ() + Z) >> 4; z++) {
                    wanted.add(new ChunkPos(x, z));
                }
            }
            for (ChunkPos c : held) {
                if (!wanted.contains(c)) level.getChunkSource().removeRegionTicket(TICKET, c, 2, c);
            }
            held.clear();
            held.addAll(wanted);
            for (ChunkPos c : held) level.getChunkSource().addRegionTicket(TICKET, c, 2, c);
            return held.stream().allMatch(c -> level.hasChunk(c.x, c.z) && level.areEntitiesLoaded(c.toLong()));
        }

        void release(ServerLevel level) {
            for (ChunkPos c : held) level.getChunkSource().removeRegionTicket(TICKET, c, 2, c);
            held.clear();
        }
    }

    static ServerLevel island(MinecraftServer server) {
        return SkyIslandWorlds.separate(server) ? server.getLevel(SkyhavenContent.KEY) : server.overworld();
    }

    public static BlockPos floorCenter(ServerLevel level) {
        if (level != island(level.getServer())) return null;
        State state = State.get(level);
        return state.built ? state.floor : null;
    }

    public static boolean isPublicStation(ServerLevel level, BlockPos pos) {
        BlockPos floor = floorCenter(level);
        return floor != null && ((pos.equals(State.get(level).bellows) && level.getBlockState(pos).is(WarriorForgeContent.BELLOWS))
                || (pos.equals(State.get(level).blankBench) && level.getBlockState(pos).is(WarriorForgeContent.BLANK_BENCH))
                || (pos.equals(State.get(level).press) && level.getBlockState(pos).is(WarriorForgeContent.PRESS))
                || (pos.equals(floor.offset(-3, 1, -1)) && level.getBlockState(pos).is(WarriorForgeContent.HEARTH))
                || (pos.equals(floor.above()) && level.getBlockState(pos).is(WarriorForgeContent.ANVIL))
                || (pos.equals(floor.offset(3, 1, -1)) && level.getBlockState(pos).is(WarriorForgeContent.BATH)));
    }

    /** onRemove runs after the replacement block state has been written. Check the registered address. */
    public static boolean isPublicAnvilPosition(ServerLevel level, BlockPos pos) {
        BlockPos floor = floorCenter(level);
        return floor != null && floor.above().equals(pos);
    }

    static BlockPos publicPress(ServerLevel level) {
        return floorCenter(level) == null ? null : State.get(level).press;
    }

    static BlockPos publicBellows(ServerLevel level) {
        return floorCenter(level) == null ? null : State.get(level).bellows;
    }

    static boolean isPublicPressPosition(ServerLevel level, BlockPos pos) {
        BlockPos floor = floorCenter(level);
        return floor != null && pos.equals(State.get(level).press);
    }

    static void recoverRemovedAnvil(ServerLevel level, WarriorForgeEntity anvil) {
        State state = State.get(level);
        anvil.onPublicAnvilRemoved((owner, item) -> {
            state.recovered.computeIfAbsent(owner, unused -> new ArrayDeque<>()).addLast(item);
            state.setDirty();
        });
    }

    static int reclaim(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = island(source.getServer());
        if (level == null || !atIsland(player, level, SkyIslandSavedData.get(level).anchorPos("CENTER"))) {
            source.sendFailure(Component.literal("请先登上天空岛，再领取工坊代收的物件。"));
            return 0;
        }
        if (!player.isAlive() || player.isSpectator() || DownedCombat.isDowned(player)
                || SkyhavenArrival.active(player) || TavernOpening.active(player) || !player.getMainHandItem().isEmpty()) {
            source.sendFailure(Component.literal("请在能自由行动时空出主手，再来领取。"));
            return 0;
        }
        State state = State.get(level);
        UUID owner = player.getUUID();
        ArrayDeque<ItemStack> items = state.recovered.get(owner);
        if (items == null || items.isEmpty()) {
            source.sendFailure(Component.literal("没有因拆砧而代收的工件。平时寄存的工件可在公共砧上空手右键领取。"));
            return 0;
        }
        ItemStack item = items.removeFirst();
        int remaining = items.size();
        if (remaining == 0) state.recovered.remove(owner);
        state.setDirty();
        WarriorForgeEntity.giveWork(player, item);
        source.sendSuccess(() -> Component.literal("已取回一件工件。" + (remaining > 0 ? "还有 " + remaining + " 件可领。" : "")), false);
        return 1;
    }

    private static boolean atIsland(ServerPlayer player, ServerLevel level, BlockPos center) {
        if (center == null || player.serverLevel() != level) return false;
        // Includes the town, but excludes the mainland beneath legacy islands and the remote waiting platform.
        return Math.abs(player.getX() - center.getX()) <= 264 && Math.abs(player.getZ() - center.getZ()) <= 264
                && player.getY() >= center.getY() - 30 && player.getY() <= center.getY() + 170;
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        if (event.phase != TickEvent.Phase.END || server.getTickCount() % 10 != 0) return;
        ServerLevel level = island(server);
        if (level == null) return;
        Search search = SEARCHES.get(server);
        SkyIslandSavedData data = SkyIslandSavedData.get(level);
        BlockPos center = data.anchorPos("CENTER");
        BlockPos arrival = data.anchorPos("ARRIVAL");
        BlockPos origin = data.anchorPos("ORIGIN");
        if (!data.isSkyIslandComplete() || center == null || arrival == null || origin == null
                || level.players().stream().noneMatch(p -> atIsland(p, level, center))) {
            if (search != null) search.release(level);
            return;
        }
        State state = State.get(level);
        if (state.built && state.blankBench == null && state.floor != null && server.getTickCount()%100 == 0) {
            state.blankBench = fit(level,WarriorForgeContent.BLANK_BENCH,state.floor,
                    new int[][]{{-3,1},{-2,1},{-4,1},{-4,0}});
            if (state.blankBench != null) state.setDirty();
        }
        if (state.built && !state.fitted && server.getTickCount()%40 == 0) {
            if (state.bellows == null) state.bellows = fit(level,WarriorForgeContent.BELLOWS,state.floor,
                    new int[][]{{-2,-1},{-3,0},{-4,-1},{-3,-2}});
            if (state.press == null) state.press = fit(level,WarriorForgeContent.PRESS,state.floor,
                    new int[][]{{3,1},{2,0},{2,1},{1,1}});
            state.fitted = state.bellows != null && state.press != null;
            state.setDirty();
        }
        if (state.built && state.floor != null && server.getTickCount()%100 == 0) {
            if (state.buildingVersion < IslandSmithyBuilding.VERSION && IslandSmithyBuilding.canExpand(level, state.floor)) {
                IslandSmithyBuilding.place(level, state.floor);
                state.buildingVersion = IslandSmithyBuilding.VERSION;
                state.setDirty();
                level.getChunkSource().save(true);
                level.players().forEach(player -> player.sendSystemMessage(Component.literal(
                        "铁匠铺已扩建为矮人总工坊，材料库与协会前厅已经开放。")));
            }
            WarriorGuildService.ensure(level, state.floor);
            com.tnc.tnc.warrior.PracticeArena.ensure(server);
        }
        if (state.built || !SkyLandscapeUpgrade.complete(server) || !SkyAcademyWorld.ready(server)) return;
        if (search == null) {
            search = new Search(arrival, center);
            SEARCHES.put(server, search);
        }
        if (level.getGameTime() < search.retryAt) return;
        if (search.index == search.candidates.size()) search.index = 0;
        BlockPos candidate = state.floor == null ? search.candidates.get(search.index) : state.floor;
        if (!search.load(level, candidate)) {
            if (++search.waiting < 24) return;
        } else {
            BlockPos floor = state.floor == null ? findSurface(level, candidate) : state.floor;
            if (floor != null && clear(level, floor, origin)) {
                // Reserve exactly one coordinate before writing any chunk. After an interrupted save an
                // occupied reservation is never moved or overwritten, even if a player has modified it.
                state.floor = floor;
                state.setDirty();
                level.getDataStorage().save();
                IslandSmithyBuilding.place(level, floor);
                state.buildingVersion = IslandSmithyBuilding.VERSION;
                level.getChunkSource().save(true);
                finish(level, state, search);
                return;
            }
            if (state.floor != null && installed(level, state.floor)) {
                finish(level, state, search);
                return;
            }
        }
        search.waiting = 0;
        search.release(level);
        if (state.floor != null || ++search.index == search.candidates.size()) {
            search.retryAt = level.getGameTime() + 6000;
        }
    }

    private static BlockPos fit(ServerLevel level, net.minecraft.world.level.block.Block block, BlockPos floor,int[][] offsets) {
        for (var offset : offsets) {
            BlockPos pos = floor.offset(offset[0],1,offset[1]);
            if (!level.hasChunkAt(pos)) continue;
            if (level.getBlockState(pos).is(block)) return pos;
            var placement = block.defaultBlockState();
            if (placement.hasProperty(WarriorForgeBlock.FACING))
                placement = placement.setValue(WarriorForgeBlock.FACING,net.minecraft.core.Direction.SOUTH);
            if (level.isEmptyBlock(pos) && level.setBlockAndUpdate(pos,placement)) return pos;
        }
        return null;
    }

    private static boolean installed(ServerLevel level, BlockPos floor) {
        // A chunk is saved as a unit. Each touched chunk contains at least one of these corners.
        for (int x : new int[]{-IslandSmithyBuilding.HALF_X, IslandSmithyBuilding.HALF_X}) {
            for (int z : new int[]{-IslandSmithyBuilding.HALF_Z, IslandSmithyBuilding.HALF_Z}) {
                if (!level.getBlockState(floor.offset(x, 0, z)).is(Blocks.POLISHED_DEEPSLATE)) return false;
            }
        }
        return level.getBlockState(floor.above()).is(WarriorForgeContent.ANVIL)
                && level.getBlockState(floor.offset(-3, 1, -1)).is(WarriorForgeContent.HEARTH)
                && level.getBlockState(floor.offset(3, 1, -1)).is(WarriorForgeContent.BATH);
    }

    private static void finish(ServerLevel level, State state, Search search) {
        state.built = true;
        state.setDirty();
        search.release(level);
        SEARCHES.remove(level.getServer());
        LogUtils.getLogger().info("Public island smithy at {} in {}", state.floor, level.dimension().location());
        level.players().forEach(player -> player.sendSystemMessage(Component.literal(
                "天空岛铁匠工坊已开门。门口 " + door(state.floor).toShortString()
                        + "，输入 /tncforge visit 可前往。门边的布罗姆师傅教锻造，右键可领取手记。")));
    }

    private static BlockPos findSurface(ServerLevel level, BlockPos candidate) {
        for (int dy = 20; dy >= -20; dy--) {
            BlockPos p = candidate.offset(0, dy, 0);
            BlockState block = level.getBlockState(p);
            if (!cover(block)) return ground(block) ? p : null;
        }
        return null;
    }

    private static boolean ground(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.PODZOL)
                || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.STONE) || s.is(Blocks.ANDESITE)
                || s.is(Blocks.DIORITE) || s.is(Blocks.GRANITE);
    }

    private static boolean cover(BlockState s) {
        if (s.hasBlockEntity() || !s.getFluidState().isEmpty()) return false;
        return s.isAir() || s.is(Blocks.GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
                || s.is(Blocks.LARGE_FERN) || s.is(BlockTags.SMALL_FLOWERS) || s.is(BlockTags.TALL_FLOWERS)
                || (s.is(Blocks.SNOW) && s.getValue(SnowLayerBlock.LAYERS) == 1);
    }

    private static boolean clear(ServerLevel level, BlockPos floor, BlockPos origin) {
        BlockPos min = floor.offset(-X, -2, -Z);
        BlockPos max = floor.offset(X, HEIGHT + 1, Z);
        if (!level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max)
                || level.isOutsideBuildHeight(min) || level.isOutsideBuildHeight(max)) return false;
        BlockPos localMin = min.subtract(origin);
        BlockPos localMax = max.subtract(origin);
        if (PlotCatalog.ALL.stream().anyMatch(p -> p.intersects(localMin, localMax))
                || HousingService.intersectsOwned(level, min, new Vec3i(X * 2 + 1, HEIGHT + 4, Z * 2 + 1))) return false;
        AABB bounds = new AABB(min, max.offset(1, 1, 1));
        if (!level.getEntities((Entity) null, bounds, entity -> !entity.isSpectator()).isEmpty()) return false;
        AABB setback = bounds.inflate(4);
        NpcPlacementSavedData registry = NpcPlacementSavedData.get(level);
        for (var placement : registry.all().values()) {
            BlockPos npc = registry.resolve(level, placement);
            if (npc != null && setback.contains(npc.getCenter())) return false;
        }
        AABB academySetback = bounds.inflate(12);
        for (BlockPos site : SkyAcademyWorld.SITES.values()) {
            if (academySetback.contains(origin.offset(site).getCenter())) return false;
        }
        for (int x = -X; x <= X; x++) {
            for (int z = -Z; z <= Z; z++) {
                BlockPos base = floor.offset(x, 0, z);
                if (!ground(level.getBlockState(base.below())) || !ground(level.getBlockState(base.below(2)))) return false;
                BlockState surface = level.getBlockState(base);
                if (!ground(surface) && !cover(surface)) return false;
                for (int y = 1; y <= HEIGHT + 1; y++) {
                    if (!cover(level.getBlockState(base.above(y)))) return false;
                }
            }
        }
        return true;
    }

    @SubscribeEvent public static void stopping(ServerStoppingEvent event) {
        Search search = SEARCHES.remove(event.getServer());
        ServerLevel level = island(event.getServer());
        if (search != null && level != null) search.release(level);
    }

    private static BlockPos door(BlockPos floor) {
        return floor.offset(0, 1, 3);
    }

    static int locate(CommandSourceStack source) {
        ServerLevel level = island(source.getServer());
        if (level == null || !SkyIslandSavedData.get(level).isSkyIslandComplete()) {
            source.sendFailure(Component.literal("天空岛尚未就绪。"));
            return 0;
        }
        State state = State.get(level);
        if (!state.built) {
            Search search = SEARCHES.get(source.getServer());
            if (search != null && search.retryAt > level.getGameTime()) {
                source.sendFailure(Component.literal(state.floor == null
                        ? "附近尚无合适的空地，工坊会在稍后重新选址。"
                        : "工坊保留地等待复核，请检查 " + state.floor.toShortString() + " 附近。"));
            } else {
                source.sendFailure(Component.literal("请先前往天空岛。岛上整修结束后，工坊会自动在空地落成。"));
            }
            return 0;
        }
        source.sendSuccess(() -> Component.literal("天空岛铁匠工坊门口 " + door(state.floor).toShortString()
                + "。在岛上输入 /tncforge visit 可到门口。"), false);
        return 1;
    }

    static int visit(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = island(source.getServer());
        if (level == null || !atIsland(player, level, SkyIslandSavedData.get(level).anchorPos("CENTER"))) {
            source.sendFailure(Component.literal("请先经正常入口登上天空岛，再使用 /tncforge visit。"));
            return 0;
        }
        if (!player.isAlive() || DownedCombat.isDowned(player) || SkyhavenArrival.active(player) || TavernOpening.active(player)) {
            source.sendFailure(Component.literal("请在抵达剧情结束、可以自由行动时前往工坊。"));
            return 0;
        }
        BlockPos floor = floorCenter(level);
        if (floor == null) return locate(source);
        BlockPos feet = door(floor);
        level.getChunkAt(feet);
        double x = feet.getX() + .5, y = feet.getY(), z = feet.getZ() + .5;
        AABB arrival = player.getBoundingBox().move(x - player.getX(), y - player.getY(), z - player.getZ());
        if (!level.getWorldBorder().isWithinBounds(feet) || !level.noCollision(player, arrival) || level.containsAnyLiquid(arrival)
                || !level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)) {
            source.sendFailure(Component.literal("工坊门口暂时无法落脚，请步行前往 " + feet.toShortString() + "。"));
            return 0;
        }
        player.stopRiding();
        player.teleportTo(level, x, y, z, 180.0F, 0.0F);
        player.fallDistance = 0;
        return 1;
    }

    private IslandSmithy() {}
}
