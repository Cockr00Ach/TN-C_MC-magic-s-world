package com.tnc.tnc.journey;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = "tnc")
public final class ExpeditionObjectives {
    private ExpeditionObjectives() {}

    @SubscribeEvent
    public static void sample(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0 || !isAdventuring(player)) return;
        var ledger = CommissionService.ledger(player);
        for (String id : ledger.getAllKeys()) {
            var record = ledger.getCompound(id);
            if (!record.getBoolean("Active")) continue;
            String kind = record.getString("Kind");
            if (kind.equals("delivery")) {
                int before = record.getInt("Progress");
                int current = CommissionService.progressFor(player, record);
                if (current < before) {
                    record.putInt("Progress", current);
                    JourneyData.get(player.server).setDirty();
                } else CommissionService.update(player, record, current);
                continue;
            }
            if (record.getInt("Progress") >= record.getInt("Goal")) continue;
            var target = ResourceLocation.tryParse(record.getString("Target"));
            if (target == null) continue;
            if (kind.equals("item")) {
                var item = ForgeRegistries.ITEMS.containsKey(target) ? ForgeRegistries.ITEMS.getValue(target) : null;
                if (item != null) CommissionService.update(player, record, inventoryCount(player, item));
            } else if (matches(player, kind, target)) {
                CommissionService.update(player, record, 1);
            }
        }
    }

    static boolean matches(ServerPlayer player, String kind, ResourceLocation target) {
        var level = player.serverLevel();
        var pos = player.blockPosition();
        return switch (kind) {
            case "biome", "ride" -> (!kind.equals("ride") || player.getVehicle() instanceof AbstractHorse)
                    && level.getBiome(pos).unwrapKey().filter(key -> target.equals(key.location())).isPresent();
            case "structure" -> {
                var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(target);
                yield structure != null && level.hasChunkAt(pos)
                        && level.structureManager().getStructureAt(pos, structure).isValid();
            }
            case "observe" -> observe(player, target);
            case "advancement" -> {
                var advancement = player.server.getAdvancements().getAdvancement(target);
                yield advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
            }
            case "stream" -> {
                var fluid = level.getFluidState(pos);
                var key = ForgeRegistries.FLUIDS.getKey(fluid.getType());
                yield target.equals(key) || (key != null && key.getNamespace().equals(target.getNamespace())
                        && key.getPath().equals("flowing_" + target.getPath()));
            }
            default -> false;
        };
    }

    private static boolean observe(ServerPlayer player, ResourceLocation target) {
        if (!ForgeRegistries.ENTITY_TYPES.containsKey(target)) return false;
        var type = ForgeRegistries.ENTITY_TYPES.getValue(target);
        var eye = player.getEyePosition();
        var look = player.getLookAngle();
        return !player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12),
                animal -> animal.isAlive() && animal.getType() == type && animal.distanceToSqr(player) <= 144
                        && animal.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) >= 0.84
                        && player.hasLineOfSight(animal)).isEmpty();
    }

    private static int inventoryCount(ServerPlayer player, Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(stack -> stack.getCount()).sum();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void breed(BabyEntitySpawnEvent event) {
        if (!(event.getCausedByPlayer() instanceof ServerPlayer player) || !isAdventuring(player)
                || event.getChild() == null) return;
        var key = ForgeRegistries.ENTITY_TYPES.getKey(event.getChild().getType());
        if (key != null) CommissionService.progress(player, "breed", key.toString());
    }

    private static boolean isAdventuring(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator()
                && !com.tnc.tnc.combat.DownedCombat.isDowned(player);
    }
}
