package com.tnc.tnc.combat;

import com.tnc.tnc.boss.fire.VolcanicTortoiseEntity;
import com.tnc.tnc.equipment.ElementalAccessoryRules;
import com.tnc.tnc.network.CombatStatePacket;
import com.tnc.tnc.network.MagicStoneNetwork;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class DeathNotices {
    private DeathNotices() {}

    private record Pending(ServerPlayer player, LivingDeathEvent event, FatalHit hit) {}
    private static final Map<UUID, Pending> pending = new HashMap<>();
    private static final Map<UUID, Integer> knockback = new HashMap<>();

    static void pushed(ServerPlayer player) {
        knockback.put(player.getUUID(), player.tickCount);
    }

    static void checkLanding(ServerPlayer player) {
        Integer at = knockback.get(player.getUUID());
        if (at == null) return;
        int age = player.tickCount - at;
        if (age > 120 || age < 0 || (age > 2 && (player.onGround() || player.isInWater() || player.isFallFlying()))) {
            knockback.remove(player.getUUID());
        }
    }

    private static String entityId(Entity entity) {
        return entity == null ? "" : BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    static FatalHit capture(ServerPlayer player, DamageSource source) {
        String type = source.typeHolder().unwrapKey().map(key -> key.location().toString()).orElse("");
        String direct = entityId(source.getDirectEntity());
        String owner = entityId(source.getEntity());
        // Vanilla uses ordinary fall damage synchronously inside ThrownEnderpearl.onHit.
        if (type.equals("minecraft:fall") && StackWalker.getInstance().walk(frames ->
                frames.limit(64).anyMatch(frame -> frame.getClassName().equals(ThrownEnderpearl.class.getName())))) {
            direct = "minecraft:ender_pearl";
        }
        DeathQuip cause = DeathCause.choose(type, owner, direct, ElementalAccessoryRules.infer(source),
                knockback.containsKey(player.getUUID()), player.getLastClimbablePos().isPresent(),
                source instanceof VolcanicTortoiseEntity.QuakeHit);
        String opponent = "";
        if (cause == DeathQuip.PVP) {
            if (source.getEntity() instanceof ServerPlayer other && other != player) opponent = other.getGameProfile().getName();
            else cause = DeathQuip.UNKNOWN;
        }
        return new FatalHit(cause, opponent);
    }

    static void queue(ServerPlayer player, LivingDeathEvent event, FatalHit hit) {
        pending.put(player.getUUID(), new Pending(player, event, hit));
    }

    // Wait for the whole Forge event (including other LOWEST listeners) to finish.
    static void flush() {
        if (pending.isEmpty()) return;
        for (Pending item : pending.values()) {
            ServerPlayer player = item.player;
            if (item.event.isCanceled() || !player.isDeadOrDying()) continue;
            ServerPlayer recipient = player.server.getPlayerList().getPlayer(player.getUUID());
            if (recipient == null) continue;
            var combat = DownedCombat.data(recipient);
            String text = QuipBook.get(recipient.server).draw(item.hit.cause(), combat,
                    recipient.getGameProfile().getName(), item.hit.opponent());
            if (text.isEmpty()) continue;
            MagicStoneNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> recipient),
                    new CombatStatePacket(CombatStatePacket.DEATH_QUIP, 0, text, recipient.getId()));
        }
        pending.clear();
    }

    static void forget(UUID id) {
        knockback.remove(id);
        pending.remove(id);
    }

    static void stop() {
        knockback.clear();
        pending.clear();
    }
}
