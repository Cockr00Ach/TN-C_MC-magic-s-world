package com.tnc.tnc.library;

import com.mojang.serialization.Codec;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** Each requested chunk only writes its own portion of the vaulted hall. No server-tick block placement. */
public final class AstralHallGenerator extends ChunkGenerator {
    public static final Codec<AstralHallGenerator> CODEC = BiomeSource.CODEC.fieldOf("biome_source")
            .xmap(AstralHallGenerator::new, AstralHallGenerator::getBiomeSource).codec();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public AstralHallGenerator(BiomeSource source) {
        super(source);
    }

    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public int getMinY() { return 0; }
    @Override public int getGenDepth() { return 160; }
    @Override public int getSeaLevel() { return 0; }
    @Override public int getSpawnHeight(LevelHeightAccessor level) { return AstralHall.ENTRY.getY(); }
    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures, RandomState state, long seed) {
        return ChunkGeneratorStructureState.createForFlat(state, seed, getBiomeSource(), Stream.empty());
    }
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState state, ChunkAccess chunk) {}
    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState state, BiomeManager biomes,
                                       StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}
    @Override public void spawnOriginalMobs(WorldGenRegion region) {}
    @Override public void addDebugScreenInfo(List<String> lines, RandomState state, BlockPos pos) {}

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState state,
                                                                  StructureManager structures, ChunkAccess chunk) {
        Blueprint plan = Cache.HALL;
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        if (!plan.intersects(x0, z0)) return CompletableFuture.completedFuture(chunk);
        return CompletableFuture.supplyAsync(() -> {
            var floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
            var surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = Math.max(plan.x, x0); x < Math.min(plan.x + plan.width, x0 + 16); x++) {
                for (int z = Math.max(plan.z, z0); z < Math.min(plan.z + plan.depth, z0 + 16); z++) {
                    int start = plan.start(x, z);
                    for (int dy = 0; dy < plan.height; dy++) {
                        int id = plan.blocks[start + dy];
                        if (id == 0) continue;
                        int y = plan.y + dy;
                        BlockState material = plan.palette[id];
                        chunk.setBlockState(pos.set(x, y, z), material, false);
                        if (material.is(AstralHall.CORE)) chunk.setBlockEntity(new AstralHall.Orrery(pos.immutable(), material));
                        floor.update(x & 15, y, z & 15, material);
                        surface.update(x & 15, y, z & 15, material);
                    }
                }
            }
            return chunk;
        }, executor);
    }

    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState state) {
        Blueprint plan = Cache.HALL;
        if (plan.hasColumn(x, z)) {
            int column = plan.start(x, z);
            for (int dy = plan.height - 1; dy >= 0; dy--) {
                int id = plan.blocks[column + dy];
                if (id != 0 && type.isOpaque().test(plan.palette[id])) return plan.y + dy + 1;
            }
        }
        return level.getMinBuildHeight();
    }

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState state) {
        BlockState[] result = new BlockState[level.getHeight()];
        Arrays.fill(result, AIR);
        Blueprint plan = Cache.HALL;
        if (plan.hasColumn(x, z)) {
            int column = plan.start(x, z);
            for (int dy = 0; dy < plan.height; dy++) {
                int at = plan.y + dy - level.getMinBuildHeight();
                if (at >= 0 && at < result.length) result[at] = plan.palette[plan.blocks[column + dy]];
            }
        }
        return new NoiseColumn(level.getMinBuildHeight(), result);
    }

    static BlockState readState(String text) throws IOException { return Blueprint.parse(text); }

    private static final class Cache {
        static final Blueprint HALL = Blueprint.read();
    }

    private record Blueprint(int x, int y, int z, int width, int height, int depth, BlockState[] palette, char[] blocks) {
        boolean hasColumn(int px, int pz) { return px >= x && px < x + width && pz >= z && pz < z + depth; }
        boolean intersects(int px, int pz) { return px + 15 >= x && px < x + width && pz + 15 >= z && pz < z + depth; }
        int start(int px, int pz) { return ((px - x) * depth + pz - z) * height; }

        static Blueprint read() {
            String path = "/data/tnc/library/astral_hall.bin.gz";
            try (InputStream file = AstralHallGenerator.class.getResourceAsStream(path)) {
                if (file == null) throw new IOException("Missing " + path);
                try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(file)))) {
                    if (in.readInt() != 0x414C4231) throw new IOException("Invalid astral library blueprint");
                    int x = in.readShort(), y = in.readShort(), z = in.readShort();
                    int w = in.readUnsignedShort(), h = in.readUnsignedShort(), d = in.readUnsignedShort();
                    if (w < 1 || d < 1 || h < 1 || w > 128 || d > 128 || h > 96) throw new IOException("Invalid blueprint bounds");
                    BlockState[] palette = new BlockState[in.readUnsignedShort()];
                    for (int i = 0; i < palette.length; i++) palette[i] = parse(in.readUTF());
                    if (palette.length == 0 || !palette[0].isAir()) throw new IOException("Palette has no air");
                    char[] blocks = new char[w * h * d];
                    for (int i = 0; i < blocks.length; i++) {
                        blocks[i] = in.readChar();
                        if (blocks[i] >= palette.length) throw new IOException("Invalid palette index");
                    }
                    if (in.read() != -1) throw new IOException("Trailing blueprint data");
                    return new Blueprint(x, y, z, w, h, d, palette, blocks);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not load the Astral Library", e);
            }
        }

        static BlockState parse(String text) throws IOException {
            String[] parts = text.split("\\[", 2);
            Block block = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(parts[0]))
                    .orElseThrow(() -> new IOException("Unknown library material " + text));
            BlockState state = block.defaultBlockState();
            if (parts.length == 2) {
                String properties = parts[1].substring(0, parts[1].length() - 1);
                for (String pair : properties.split(",")) {
                    String[] prop = pair.split("=", 2);
                    Property<?> property = block.getStateDefinition().getProperty(prop[0]);
                    if (property == null) throw new IOException("Unknown property in " + text);
                    state = with(state, property, prop[1]);
                }
            }
            return state;
        }

        private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) throws IOException {
            return state.setValue(property, property.getValue(value)
                    .orElseThrow(() -> new IOException("Unknown value " + value + " for " + property.getName())));
        }
    }
}