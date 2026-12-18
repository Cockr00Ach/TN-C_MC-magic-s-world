package com.tnc.tnc.journey;

import com.tnc.tnc.combat.DownedCombat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "tnc")
public final class MarshFlagWatch {
    private static final String OFFER = "tnc:marsh_flag_watch";
    private static final String ACTOR = "TncMarshFlagWatch";
    private static final ResourceLocation PROOF = ResourceLocation.fromNamespaceAndPath("tnc", "expedition/marsh_flag_watch");
    private static final Map<UUID, Watch> WATCHES = new HashMap<>();
    private static final int WAVES = 3;
    private static final int LIMIT = 28;

    private static final class Watch {
        final ServerLevel level;
        final BlockPos flag;
        final long deadline;
        final Set<UUID> raiders = new HashSet<>();
        int wave;
        long launch;

        Watch(ServerLevel level, BlockPos flag) {
            this.level = level;
            this.flag = flag.immutable();
            this.deadline = level.getGameTime() + 6400;
            this.launch = level.getGameTime() + 50;
        }
    }

    private MarshFlagWatch() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void signal(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND
                || !player.isShiftKeyDown() || player.isSpectator() || player.isCreative() || DownedCombat.isDowned(player)
                || !event.getItemStack().is(Items.GOAT_HORN)) return;
        var level = player.serverLevel();
        var flag = event.getPos();
        var order = CommissionService.ledger(player).getCompound(OFFER);
        if (!order.getBoolean("Active") || order.getInt("Progress") >= order.getInt("Goal")
                || !level.getBlockState(flag).is(Blocks.WHITE_BANNER)) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (!level.dimension().equals(Level.OVERWORLD)
                || !level.getBiome(flag).is(Biomes.SWAMP) && !level.getBiome(flag).is(Biomes.MANGROVE_SWAMP)) {
            player.sendSystemMessage(Component.literal("信号旗要立在主世界的沼泽或红树林。"));
            return;
        }
        if (WATCHES.containsKey(player.getUUID()) || WATCHES.values().stream()
                .anyMatch(w -> w.level == level && w.flag.distSqr(flag) < 80 * 80)) {
            player.sendSystemMessage(Component.literal("附近已有岗哨出战。请等这一轮结束，或换个更远的位置。"));
            return;
        }
        if (!level.hasChunkAt(flag.offset(-16, 0, -16)) || !level.hasChunkAt(flag.offset(16, 0, 16))) {
            player.sendSystemMessage(Component.literal("让周围的沼泽先加载好，再吹响号角。"));
            return;
        }
        WATCHES.put(player.getUUID(), new Watch(level, flag));
        level.playSound(null, flag, SoundEvents.RAID_HORN.get(), SoundSource.HOSTILE, 1, 0.78f);
        player.sendSystemMessage(Component.literal("守住白旗。第一批袭击者正在靠近。"));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || WATCHES.isEmpty() || event.getServer().getTickCount() % 10 != 0) return;
        var it = WATCHES.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            var watch = entry.getValue();
            var player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            long now = watch.level.getGameTime();
            if (player == null || player.serverLevel() != watch.level || !player.isAlive()
                    || player.isSpectator() || player.isCreative() || DownedCombat.isDowned(player) || now > watch.deadline
                    || watch.flag.distToCenterSqr(player.position()) > LIMIT * LIMIT
                    || !watch.level.hasChunkAt(watch.flag) || !watch.level.getBlockState(watch.flag).is(Blocks.WHITE_BANNER)
                    || !CommissionService.ledger(player).getCompound(OFFER).getBoolean("Active")) {
                if (player != null) player.sendSystemMessage(Component.literal("岗哨战斗中止，可重新立旗挑战。"));
                cleanup(watch);
                it.remove();
                continue;
            }
            if (!watch.raiders.isEmpty() || now < watch.launch) continue;
            if (watch.wave == WAVES) {
                var progress = event.getServer().getAdvancements().getAdvancement(PROOF);
                if (progress != null) player.getAdvancements().award(progress, "stood_watch");
                it.remove();
                continue;
            }
            if (!launch(watch, player)) {
                player.sendSystemMessage(Component.literal("周围没有可用的战斗地面。请把旗移到开阔岸边重试。"));
                cleanup(watch);
                it.remove();
            }
        }
    }

    private static boolean launch(Watch watch, ServerPlayer player) {
        int count = watch.wave + 2;
        for (int slot = 0; slot < count; slot++) {
            Mob mob = slot == count - 1 && watch.wave == WAVES - 1
                    ? EntityType.HUSK.create(watch.level) : EntityType.DROWNED.create(watch.level);
            if (mob == null || !place(watch, mob)) return false;
            mob.setCustomName(Component.literal(slot == count - 1 && watch.wave == WAVES - 1 ? "泥滩旗头" : "雾泽袭击者"));
            mob.getPersistentData().putBoolean(ACTOR, true);
            mob.setTarget(player);
            mob.setPersistenceRequired();
            if (mob.getType() == EntityType.DROWNED) {
                mob.setItemSlot(EquipmentSlot.HEAD, Items.LEATHER_HELMET.getDefaultInstance());
                mob.setDropChance(EquipmentSlot.HEAD, 0);
            }
            if (slot == count - 1 && watch.wave == WAVES - 1) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, Items.IRON_AXE.getDefaultInstance());
                mob.setDropChance(EquipmentSlot.MAINHAND, 0);
            }
            if (!watch.level.addFreshEntity(mob)) return false;
            watch.raiders.add(mob.getUUID());
        }
        watch.wave++;
        watch.level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, watch.flag.getX() + 0.5, watch.flag.getY() + 2,
                watch.flag.getZ() + 0.5, 8, 0.4, 0.25, 0.4, 0.04);
        player.sendSystemMessage(Component.literal("岗哨 · 第 " + watch.wave + " / " + WAVES + " 批"));
        return true;
    }

    private static boolean place(Watch watch, Mob mob) {
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = watch.level.random.nextDouble() * Math.PI * 2;
            int distance = 9 + watch.level.random.nextInt(7);
            BlockPos offset = watch.flag.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
            if (!watch.level.hasChunkAt(offset)) continue;
            BlockPos surface = watch.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, offset);
            if (Math.abs(surface.getY() - watch.flag.getY()) > 4
                    || !watch.level.getBlockState(surface.below()).isFaceSturdy(watch.level, surface.below(), net.minecraft.core.Direction.UP)) continue;
            mob.moveTo(surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5, 0, 0);
            if (watch.level.noCollision(mob) && !watch.level.containsAnyLiquid(mob.getBoundingBox())) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        var entity = event.getEntity();
        if (!entity.getPersistentData().getBoolean(ACTOR)) return;
        for (var watch : WATCHES.values()) {
            if (entity.level() == watch.level && watch.raiders.remove(entity.getUUID())) {
                if (watch.raiders.isEmpty()) watch.launch = watch.level.getGameTime() + 55;
                return;
            }
        }
    }

    @SubscribeEvent
    public static void restore(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getLevel() instanceof ServerLevel
                && event.getEntity().getPersistentData().getBoolean(ACTOR)
                && WATCHES.values().stream().noneMatch(w -> w.raiders.contains(event.getEntity().getUUID()))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        WATCHES.clear();
    }

    private static void cleanup(Watch watch) {
        for (UUID id : watch.raiders) {
            var entity = watch.level.getEntity(id);
            if (entity != null) entity.discard();
        }
    }
}

