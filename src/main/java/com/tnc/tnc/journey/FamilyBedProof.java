package com.tnc.tnc.journey;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc")
public final class FamilyBedProof {
    private static final ResourceLocation PROOF = ResourceLocation.fromNamespaceAndPath("tnc", "expedition/share_bed");

    private FamilyBedProof() {}

    @SubscribeEvent
    public static void sample(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || !player.isSleeping() || player.isCreative() || player.tickCount % 10 != 0
                || !ModList.get().isLoaded("roomfortwo") || !ModList.get().isLoaded("mca")) return;
        var proof = player.server.getAdvancements().getAdvancement(PROOF);
        if (proof == null || player.getAdvancements().getOrStartProgress(proof).isDone()) return;
        var spouse = FamilyLife.spouse(player);
        if (spouse == null || !spouse.isSleeping() || !FamilyLife.home(player, spouse)) return;
        var level = player.serverLevel();
        BlockPos playerBed = player.getSleepingPos().map(pos -> bedHead(level, pos)).orElse(null);
        if (playerBed != null && spouse.getSleepingPos().map(pos -> bedHead(level, pos)).filter(playerBed::equals).isPresent()) {
            player.getAdvancements().award(proof, "shared");
        }
    }

    static BlockPos bedHead(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) return null;
        return state.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(state.getValue(BedBlock.FACING));
    }
}

