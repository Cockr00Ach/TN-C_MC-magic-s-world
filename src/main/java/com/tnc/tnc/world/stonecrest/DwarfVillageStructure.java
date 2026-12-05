package com.tnc.tnc.world.stonecrest;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import java.util.Optional;

/** The market sits under a surveyed roof, with the stair mouth at the actual surface. */
public final class DwarfVillageStructure extends Structure {
    public static final Codec<DwarfVillageStructure> CODEC = simpleCodec(DwarfVillageStructure::new);

    public DwarfVillageStructure(StructureSettings settings) { super(settings); }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMinBlockX(), z = ctx.chunkPos().getMinBlockZ();
        int surface = height(ctx, x + 26, z + 56);
        int base = surface - 23;
        if (base < ctx.heightAccessor().getMinBuildHeight() + 8) return Optional.empty();
        for (int dx : new int[]{5,26,47}) for (int dz : new int[]{6,24,41}) {
            int roof = height(ctx,x + dx,z + dz);
            if (roof < base + 13 || roof > surface + 36) return Optional.empty();
        }
        var mouth = new BlockPos(x + 26, surface, z + 56);
        if (!ctx.chunkGenerator().getBaseColumn(mouth.getX(),mouth.getZ(),ctx.heightAccessor(),ctx.randomState())
                .getBlock(surface - 1).getFluidState().isEmpty()) return Optional.empty();
        int layout = ctx.random().nextInt(3);
        var template = ResourceLocation.fromNamespaceAndPath("tnc", "clan/village_" + layout);
        return Optional.of(new GenerationStub(mouth, builder -> builder.addPiece(
                new StonecrestTemplatePiece(ctx.structureTemplateManager(), template, new BlockPos(x,base,z)))));
    }

    private static int height(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getFirstFreeHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,ctx.heightAccessor(),ctx.randomState());
    }

    @Override public StructureType<?> type() { return TNStructures.DWARF_VILLAGE.get(); }
}
