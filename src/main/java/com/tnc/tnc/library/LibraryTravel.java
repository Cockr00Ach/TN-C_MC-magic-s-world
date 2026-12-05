package com.tnc.tnc.library;

import com.tnc.tnc.journey.JourneyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "tnc")
public final class LibraryTravel {
    private static final String BOOKMARK = "AstralLibraryReturn";
    private static final Set<UUID> TRAVELLING = new HashSet<>();
    private LibraryTravel() {}

    public static int toggle(ServerPlayer p) {
        ServerLevel from = p.serverLevel();
        boolean leaving = from.dimension().equals(AstralHall.KEY);
        if (!leaving && !LibraryAccess.canDepart(p)) {
            p.sendSystemMessage(Component.literal("请在主世界或天空岛的安全处打开书库入口。"));
            return 0;
        }
        var saved = JourneyData.get(p.server).player(p.getUUID()).getCompound(BOOKMARK);
        if (!TRAVELLING.add(p.getUUID())) return 0;
        var stops = new ArrayDeque<Landing>();
        if (leaving) {
            var previous = ResourceLocation.tryParse(saved.getString("world"));
            ServerLevel old = previous == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, previous));
            if (old != null && old != from && saved.contains("x", 6)) {
                stops.add(new Landing(old, new Vec3(saved.getDouble("x"), saved.getDouble("y"), saved.getDouble("z")),
                        saved.getFloat("yaw"), saved.getFloat("pitch"), p.getAbilities().flying, false));
            }
            ServerLevel home = p.server.getLevel(p.getRespawnDimension());
            if (home != null && LibraryAccess.publicWorld(home) && p.getRespawnPosition() != null) {
                stops.add(new Landing(home, Vec3.atBottomCenterOf(p.getRespawnPosition()), p.getRespawnAngle(), 0, false, true));
            }
            var world = p.server.overworld();
            stops.add(new Landing(world, Vec3.atBottomCenterOf(world.getSharedSpawnPos()), world.getSharedSpawnAngle(), 0, false, true));
        } else {
            var library = p.server.getLevel(AstralHall.KEY);
            if (library != null) stops.add(new Landing(library, Vec3.atBottomCenterOf(AstralHall.ENTRY), 180, 0, false, false));
        }
        p.displayClientMessage(Component.literal(leaving ? "正在寻找来时的门扉…" : "星仪正在定位书库…"), true);
        findDoor(p, from, p.position(), stops);
        return 1;
    }

    private record Landing(ServerLevel level, Vec3 at, float yaw, float pitch, boolean flying, boolean fallback) {}

    private static void findDoor(ServerPlayer p, ServerLevel from, Vec3 origin, ArrayDeque<Landing> stops) {
        Landing next = stops.poll();
        if (next == null) {
            TRAVELLING.remove(p.getUUID());
            p.sendSystemMessage(Component.literal("门扉没有找到可用的安全落脚处，请稍后再试。"));
            return;
        }
        boolean leaving = from.dimension().equals(AstralHall.KEY);
        BlockPos block = BlockPos.containing(next.at);
        next.level.getChunkSource().getChunkFuture(block.getX() >> 4, block.getZ() >> 4, ChunkStatus.FULL, true)
                .whenCompleteAsync((chunk, error) -> {
                    if (p.hasDisconnected() || !p.isAlive() || p.level() != from) {
                        TRAVELLING.remove(p.getUUID());
                        return;
                    }
                    if (!leaving && (!LibraryAccess.canDepart(p) || p.position().distanceToSqr(origin) > 36)) {
                        TRAVELLING.remove(p.getUUID());
                        p.sendSystemMessage(Component.literal("你已离开门扉，可以在安全处重新入馆。"));
                        return;
                    }
                    Vec3 landing = error != null || chunk == null || chunk.left().isEmpty() ? null
                            : standingSpot(p, next.level, next.at, next.flying);
                    if (landing == null) {
                        findDoor(p, from, origin, stops);
                        return;
                    }
                    try {
                        var journey = JourneyData.get(p.server);
                        var reader = journey.player(p.getUUID());
                        CompoundTag tag = new CompoundTag();
                        if (!leaving) {
                            tag.putString("world", from.dimension().location().toString());
                            tag.putDouble("x", p.getX()); tag.putDouble("y", p.getY()); tag.putDouble("z", p.getZ());
                            tag.putFloat("yaw", p.getYRot()); tag.putFloat("pitch", p.getXRot());
                        }
                        p.stopRiding();
                        p.teleportTo(next.level, landing.x, landing.y, landing.z, next.yaw, next.pitch);
                        if (p.serverLevel() != next.level) {
                            p.sendSystemMessage(Component.literal("当前世界阻止了这次跨界通行，来时的门扉仍会为你保留。"));
                            return;
                        }
                        p.setDeltaMovement(Vec3.ZERO);
                        p.fallDistance = 0;
                        if (leaving) {
                            reader.remove(BOOKMARK);
                            journey.setDirty();
                            if (next.fallback) p.sendSystemMessage(Component.literal("原路已封，大法师把你送到了安全的重生点附近。"));
                        } else {
                            reader.put(BOOKMARK, tag);
                            journey.setDirty();
                            p.sendSystemMessage(Component.literal("星穹大书库　前方左手边的大法师正在等你。沿长廊寻找《"
                                    + LibraryCatalog.title(LibraryAccess.recommend(p)) + "》，右键整面书柜即可翻阅。"));
                        }
                    } finally {
                        TRAVELLING.remove(p.getUUID());
                    }
                }, p.server);
    }

    static void returnToEntrance(ServerPlayer p) {
        p.teleportTo(p.serverLevel(), AstralHall.ENTRY.getX() + .5, AstralHall.ENTRY.getY(),
                AstralHall.ENTRY.getZ() + .5, 180, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
    }

    private static Vec3 standingSpot(ServerPlayer p, ServerLevel to, Vec3 target, boolean flying) {
        if (clear(p, to, target, flying)) return target;
        BlockPos start = BlockPos.containing(target);
        for (BlockPos at : BlockPos.withinManhattan(start, 4, 4, 4)) {
            if (!to.hasChunkAt(at)) continue;
            Vec3 feet = Vec3.atBottomCenterOf(at);
            if (clear(p, to, feet, false)) return feet;
        }
        if (to.dimension().equals(AstralHall.KEY)) return null;
        var surface = to.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, start);
        Vec3 feet = Vec3.atBottomCenterOf(surface);
        return clear(p, to, feet, false) ? feet : null;
    }

    private static boolean clear(ServerPlayer p, ServerLevel to, Vec3 at, boolean flying) {
        var box = p.getBoundingBox().move(at.subtract(p.position()));
        if (box.minY < to.getMinBuildHeight() || box.maxY >= to.getMaxBuildHeight()
                || !to.getWorldBorder().isWithinBounds(box) || !to.noCollision(p, box) || to.containsAnyLiquid(box)) return false;
        BlockPos feet = BlockPos.containing(at);
        var base = to.getBlockState(BlockPos.containing(at.x, at.y - .01, at.z));
        if (base.is(Blocks.MAGMA_BLOCK) || base.is(Blocks.CACTUS) || base.is(Blocks.CAMPFIRE)
                || base.is(Blocks.SOUL_CAMPFIRE) || to.getBlockState(feet).is(net.minecraft.tags.BlockTags.FIRE)) return false;
        return flying || !to.noCollision(p, box.move(0, -.12, 0));
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) { TRAVELLING.clear(); }
}
