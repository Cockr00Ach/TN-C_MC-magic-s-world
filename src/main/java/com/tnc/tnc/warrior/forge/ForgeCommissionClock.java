package com.tnc.tnc.warrior.forge;

import java.util.SplittableRandom;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** An order needs sixty units of work. A staffed second always adds twenty ticks of experience. */
final class ForgeCommissionClock {
    private static final String RANDOM_RATE = "TemperRate";

    private ForgeCommissionClock() {}

    static double progress(CompoundTag order) {
        double work = order.getDouble("Seconds");
        return Double.isFinite(work) ? Math.max(0,Math.min(ForgeCommission.DURATION,work)) : 0;
    }

    static double speed(CompoundTag worker, CompoundTag order) {
        int temper = worker.contains("TncForgeTemper") ? worker.getInt("TncForgeTemper") : 2;
        long minutes = Math.max(0,worker.getLong("TncForgeWorkedTicks")) / 1200;
        return switch (temper) {
            case 0 -> Math.max(.60, 1 - minutes * .025);
            case 1 -> Math.min(1.60, 1 + minutes * .025);
            case 3 -> order.getDouble(RANDOM_RATE);
            default -> 1;
        };
    }

    static void workSecond(CompoundTag worker, CompoundTag order) {
        workTicks(worker,order,20);
    }

    static void workTicks(CompoundTag worker, CompoundTag order, int actualTicks) {
        double speed = speed(worker,order);
        if (!(speed > 0) || !Double.isFinite(speed)) {
            // A recovered copy of the payment receipt has the same order ID, so it gets the same draw.
            UUID id = order.hasUUID("OrderId") ? order.getUUID("OrderId") : UUID.randomUUID();
            var random = new SplittableRandom(id.getMostSignificantBits() ^ id.getLeastSignificantBits());
            speed = exponential(random) / exponential(random);
            order.putDouble(RANDOM_RATE,speed);
        }
        long ticks = Math.max(0,worker.getLong("TncForgeWorkedTicks"));
        worker.putLong("TncForgeWorkedTicks",ticks > Long.MAX_VALUE-actualTicks ? Long.MAX_VALUE : ticks+actualTicks);
        worker.putDouble("TncForgeWorkSpeed",speed);
        double next = progress(order) + speed * actualTicks / 20.0;
        order.putDouble("Seconds",next >= ForgeCommission.DURATION-1e-10 ? ForgeCommission.DURATION : next);
    }

    // nextDouble excludes one. Rejecting zero keeps both exponential draws strictly positive and finite.
    private static double exponential(SplittableRandom random) {
        double u;
        do { u = random.nextDouble(); } while (u == 0);
        return -Math.log(u);
    }

    static String estimate(CompoundTag worker, CompoundTag order) {
        double rate = speed(worker,order);
        if (!(rate > 0) || !Double.isFinite(rate)) return "开工后估时";
        double seconds = Math.ceil((ForgeCommission.DURATION-progress(order))/rate);
        if (seconds < 120) return "约 " + (long)seconds + " 秒";
        if (seconds < 7200) return "约 " + (long)Math.ceil(seconds/60) + " 分钟";
        if (seconds < 172800) return "约 " + (long)Math.ceil(seconds/3600) + " 小时";
        return "约 " + (long)Math.ceil(seconds/86400) + " 天";
    }
}
