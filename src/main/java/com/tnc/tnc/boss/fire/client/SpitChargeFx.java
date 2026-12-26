package com.tnc.tnc.boss.fire.client;

import com.tnc.tnc.boss.fire.VolcanicTortoiseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 喷吐蓄力的客户端表现（纯视觉，不参与任何判定）。
 *
 * <p>服务端只同步“开始时刻 + 总蓄力 tick”，客户端按自己的 tick 计数还原进度。
 * 球体本体由 {@link FireBlobFx} 的球面火团负责；这里只补少量向核心汇聚的火星，
 * 让蓄力有“吸气”感。发射瞬间由真正的投射物接管。
 */
@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class SpitChargeFx {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("TN-C/spit");

    /** bossId -> {serverStart, localTickAtStart} */
    private static final Map<Integer, long[]> SEEN = new ConcurrentHashMap<>();

    private SpitChargeFx() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SEEN.clear();
            return;
        }
        if (mc.isPaused()) return;
        long now = mc.level.getGameTime();
        java.util.Set<Integer> alive = new java.util.HashSet<>();

        if (mc.player == null) {
            return;
        }
        for (VolcanicTortoiseEntity boss : mc.level.getEntitiesOfClass(VolcanicTortoiseEntity.class,
                mc.player.getBoundingBox().inflate(64.0D))) {
            int start = boss.spitChargeStart();
            if (start < 0) {
                SEEN.remove(boss.getId());
                continue;
            }
            alive.add(boss.getId());
            long[] seen = SEEN.get(boss.getId());
            if (seen == null || seen[0] != start) {
                SEEN.put(boss.getId(), new long[]{start, now});
                if (Boolean.getBoolean("tnc.tortoise.spit.debug")) {
                    Vec3 c = chargeCenter(boss);
                    LOG.info("[TN-C SpitAlign] client charge center=({}, {}, {}) yaw={} phase={}",
                            c.x, c.y, c.z, boss.getYRot(), boss.isPhaseTwo());
                }
                continue;
            }
            int total = Math.max(1, boss.spitChargeTicks());
            long age = now - seen[1];
            if (age < 0 || age > total + 2) {
                continue;
            }
            float progress = Mth.clamp(age / (float) total, 0.0F, 1.0F);
            Vec3 center = chargeCenter(boss);
            // 少量火星向核心汇聚：越接近发射越密集。
            // Inhale along two opposing spirals normal to the mouth, contracting into the core.
            double yaw = Math.toRadians(boss.getYRot());
            double rightX = Math.cos(yaw), rightZ = Math.sin(yaw);
            int count = boss.isPhaseTwo() && progress > 0.55F ? 3 : 2;
            double radius = (boss.isPhaseTwo() ? 2.0D : 1.7D) - 0.55D * progress;
            for (int i = 0; i < count; i++) {
                double angle = (0.32D + 0.15D * progress) * age + i * (Math.PI * 2 / count);
                double side = Math.cos(angle) * radius;
                double up = Math.sin(angle) * Math.min(radius * 0.7D, boss.isPhaseTwo() ? 0.58D : 1.1D);
                double pull = 0.09D + progress * 0.08D;
                double drift = -side * pull - up * 0.075D;
                mc.level.addParticle(i == 0 && progress > 0.72F ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME,
                        center.x + side * rightX, center.y + up, center.z + side * rightZ,
                        drift * rightX, -up * pull + side * 0.04D, drift * rightZ);
            }
        }
        Iterator<Map.Entry<Integer, long[]>> it = SEEN.entrySet().iterator();
        while (it.hasNext()) {
            if (!alive.contains(it.next().getKey())) {
                it.remove();
            }
        }
    }

    /** 与服务端 mouthPoint 完全一致的嘴前位置，再向正前方推 1.4 格。 */
    static Vec3 chargeCenter(VolcanicTortoiseEntity boss) {
        boolean two = boss.isPhaseTwo();
        double fwd = two ? 6.6D : 5.3D;
        double up = two ? 0.70D : 1.35D;
        double rad = Math.toRadians(boss.getYRot());
        Vec3 forward = new Vec3(-Math.sin(rad), 0.0D, Math.cos(rad));
        return boss.position().add(forward.scale(fwd + 1.55D)).add(0.0D, up, 0.0D);
    }
}
