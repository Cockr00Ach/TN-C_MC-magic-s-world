package com.tnc.tnc.library;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Upgrade already-generated shelf bays as they load. All writes are compare-and-set against the released v1 plan. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class AstralHallRevision {
    private record Change(BlockPos pos, BlockState previous, BlockState next) {}
    private record Permit(ServerLevel level, Change change) {}

    private static final ThreadLocal<Permit> WRITING = new ThreadLocal<>();
    private static final Set<LevelChunk> CHECKED = Collections.newSetFromMap(new WeakHashMap<>());
    private AstralHallRevision() {}

    /** The general library terrain lock opens only for this exact palette change on this thread. */
    public static boolean permits(Level level, BlockPos pos, BlockState next) {
        Permit permit = WRITING.get();
        return permit != null && permit.level == level && permit.change.pos.equals(pos) && permit.change.next == next;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || !level.dimension().equals(AstralHall.KEY) || (level.getGameTime() & 7) != 0 || level.players().isEmpty()) return;
        for (var group : Revisions.BY_CHUNK.entrySet()) {
            ChunkPos pos = group.getKey();
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null || CHECKED.contains(chunk)) continue;
            apply(level, chunk, group.getValue());
            CHECKED.add(chunk);
        }
    }

    private static void apply(ServerLevel level, LevelChunk chunk, List<Change> changes) {
        for (Change change : changes) {
            if (chunk.getBlockState(change.pos) != change.previous) continue;
            WRITING.set(new Permit(level, change));
            try {
                level.setBlock(change.pos, change.next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } finally {
                WRITING.remove();
            }
        }
    }

    private static final class Revisions {
        static final Map<ChunkPos, List<Change>> BY_CHUNK = read();

        private static Map<ChunkPos, List<Change>> read() {
            String path = "/data/tnc/library/astral_hall_v2.tsv";
            var stream = AstralHallRevision.class.getResourceAsStream(path);
            if (stream == null) throw new IllegalStateException("Missing " + path);
            Map<ChunkPos, List<Change>> changes = new LinkedHashMap<>();
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] row = line.split("\t", -1);
                    if (row.length != 5) throw new IOException("Invalid change in " + path);
                    var p = new BlockPos(Integer.parseInt(row[0]), Integer.parseInt(row[1]), Integer.parseInt(row[2]));
                    var delta = new Change(p, AstralHallGenerator.readState(row[3]), AstralHallGenerator.readState(row[4]));
                    changes.computeIfAbsent(new ChunkPos(p), ignored -> new ArrayList<>()).add(delta);
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Reading " + path, e);
            }
            return changes;
        }
    }
}
