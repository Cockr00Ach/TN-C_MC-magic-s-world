package com.tnc.tnc.world.fire;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Stream;

/** 轻量固定竞技场：黑石日轮、十二座断裂炉塔、玻璃封住的熔脉。 */
public final class FlameTitanSanctumGenerator extends ChunkGenerator {
    public static final Codec<FlameTitanSanctumGenerator> CODEC = RecordCodecBuilder.create(i ->
            i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(FlameTitanSanctumGenerator::getBiomeSource))
                    .apply(i, FlameTitanSanctumGenerator::new));
    public FlameTitanSanctumGenerator(BiomeSource source) { super(source); }
    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public int getGenDepth() { return 256; }
    @Override public int getMinY() { return 0; }
    @Override public int getSeaLevel() { return 0; }
    @Override public int getSpawnHeight(LevelHeightAccessor level) { return FlameTitanSanctumLayout.FLOOR + 1; }
    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        return ChunkGeneratorStructureState.createForFlat(random, seed, getBiomeSource(), Stream.empty());
    }
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {}
    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}
    @Override public void spawnOriginalMobs(WorldGenRegion region) {}

    private static final int Y=FlameTitanSanctumLayout.FLOOR;
    // Encoded pillar height. Only the narrow outer belt needs polar coordinates.
    private static int top(int x,int z) {
        if(x==0 && z==FlameTitanSanctumLayout.ALTAR.getZ())return Y+1;
        double r=Math.hypot(x,z);
        if(r<50 || r>58)return Y;
        double a=Math.atan2(z,x)*6/Math.PI-.5;
        int tower=(int)Math.round(a);
        double lateral=(a-tower)*28;
        if(Math.abs(lateral)>3.5 || Math.abs(r-54)>3.5)return Y;
        int bevel=(int)(Math.abs(lateral)+Math.abs(r-54));
        return Y+12+Math.floorMod(7*tower,12)-bevel;
    }
    private static Block block(int x,int y,int z,int top) {
        if(y<0||y>top)return Blocks.AIR;
        if(y==0)return Blocks.BEDROCK;
        if(y<Y-3)return Blocks.DEEPSLATE;
        if(y<Y-1)return Blocks.BASALT;
        if(y>Y) {
            if(top==Y+1)return FlameTitanSanctum.ALTAR;
            if(y==top || y==Y+4)return Blocks.GILDED_BLACKSTONE;
            if(y==top-1 || y==Y+3)return Blocks.SHROOMLIGHT;
            return y%5==0?Blocks.CHISELED_POLISHED_BLACKSTONE:Blocks.POLISHED_BASALT;
        }
        double r=Math.hypot(x,z);
        if(r>62)return Blocks.BLACKSTONE;
        if(r>46 && r<50)return y==Y?Blocks.ORANGE_STAINED_GLASS:Blocks.SHROOMLIGHT;
        if(y==Y-1)return Blocks.POLISHED_BASALT;
        if(r>50)return Blocks.BASALT;
        if((r>9&&r<10)||(r>25&&r<26)||(r>44&&r<45))return Blocks.GILDED_BLACKSTONE;
        if(r<7)return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS;
        double ray=Math.abs(Math.sin(6*Math.atan2(z,x)));
        if(r>11 && r<44 && (ray*r<3.2 || Math.abs(r-36+4*ray)<.5))
            return Math.floorMod(x+z,4)==0?Blocks.SHROOMLIGHT:Blocks.RED_NETHER_BRICKS;
        if(r>45)return Blocks.CHISELED_POLISHED_BLACKSTONE;
        return Math.floorMod(x*31+z*17,13)==0?Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS:
                r<25?Blocks.POLISHED_BLACKSTONE:Blocks.POLISHED_BLACKSTONE_BRICKS;
    }

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random,
                                                                    StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            var floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
            var surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
            var pos = new BlockPos.MutableBlockPos();
            int sx = chunk.getPos().getMinBlockX(), sz = chunk.getPos().getMinBlockZ();
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int wx=sx+x,wz=sz+z,top=top(wx,wz);
                for(int y=0;y<=top;y++){
                    BlockState state=block(wx,y,wz,top).defaultBlockState();
                    chunk.setBlockState(pos.set(wx,y,wz),state,false);
                    if(y==top){
                        floor.update(x,y,z,state);
                        surface.update(x,y,z,state);
                    }
                }
            }
            return chunk;
        }, executor);
    }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return top(x,z)+1;
    }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] states = new BlockState[level.getHeight()];
        for (int i = 0; i < states.length; i++) states[i] = block(x,i+level.getMinBuildHeight(),z,top(x,z)).defaultBlockState();
        return new NoiseColumn(level.getMinBuildHeight(), states);
    }
    @Override public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) { lines.add("Flame titan sanctum"); }
}
