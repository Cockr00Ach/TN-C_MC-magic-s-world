package com.tnc.tnc.journey;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = "tnc")
public final class SealedEchoVault {
    private static final ResourceLocation VAULT = ResourceLocation.fromNamespaceAndPath("tnc", "sealed_echo_vault");
    private static final ResourceLocation WARDEN = ResourceLocation.fromNamespaceAndPath("ydtwo", "twisted_warden");

    private SealedEchoVault() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void awaken(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !player.isShiftKeyDown()
                || event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().is(Items.ECHO_SHARD)) return;
        var level = player.serverLevel();
        var pos = event.getPos();
        if (!level.getBlockState(pos).is(Blocks.REINFORCED_DEEPSLATE)) return;
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(VAULT);
        if (structure == null || !level.structureManager().getStructureAt(pos, structure).isValid()) return;
        var type = ForgeRegistries.ENTITY_TYPES.getValue(WARDEN);
        if (type == null) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (!level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(46),
                mob -> mob.isAlive() && mob.getType().equals(type)).isEmpty()) {
            player.sendSystemMessage(Component.literal("密窟中已有一只扭曲监守者。"));
            return;
        }
        if (!(type.create(level) instanceof Mob boss)) return;
        BlockPos feet = null;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-5, -2, -5), pos.offset(5, 3, 5))) {
            if (p.distToCenterSqr(player.position()) < 9 || !level.hasChunkAt(p)
                    || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) continue;
            boss.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            if (level.noCollision(boss) && !level.containsAnyLiquid(boss.getBoundingBox())) {
                feet = p.immutable();
                break;
            }
        }
        if (feet == null || !level.addFreshEntity(boss)) {
            player.sendSystemMessage(Component.literal("这一侧的石室被堵住了。清出召唤位置后再试。"));
            return;
        }
        if (!player.isCreative()) event.getItemStack().shrink(1);
        boss.setTarget(player);
        level.playSound(null, feet, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 1, 0.75f);
    }
}
