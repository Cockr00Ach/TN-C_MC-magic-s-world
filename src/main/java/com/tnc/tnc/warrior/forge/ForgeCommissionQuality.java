package com.tnc.tnc.warrior.forge;

import net.minecraft.util.RandomSource;

/** Commissioned work selects its quality band once and earns it through the normal forge rules. */
public final class ForgeCommissionQuality {
    private static final int[] PREMIUM_PERCENT = {12, 22, 35, 50};

    private ForgeCommissionQuality() {}

    public static int premiumPercent(int talent) {
        return PREMIUM_PERCENT[Math.max(0,Math.min(talent,PREMIUM_PERCENT.length-1))];
    }

    static ForgeSession work(ForgePattern pattern, ForgeMaterial material, int talent, RandomSource random) {
        boolean premium = random.nextInt(100) < premiumPercent(talent);
        boolean perfect = premium && random.nextInt(20) == 0;
        var session = new ForgeSession(pattern,material);
        session.handForged = true;
        session.heat = 750;
        // Premium heat is at least 65.6 points. Ordinary heat is below the 60-point Epic minimum.
        float error = perfect ? 0 : premium ? .02f + .21f*random.nextFloat() : .28f + .20f*random.nextFloat();
        session.firePhase = ForgeSession.FIRE_TARGET - error;
        session.takeFromFire();

        for (int hit = 0; hit < session.budget; hit++) {
            session.activeTicks += 10;
            // Seat every section once with a full strike. Further strokes can vary naturally.
            boolean fullStrike = perfect || (premium && hit < session.worked.length);
            int target = fullStrike || random.nextInt(5) != 0 ? hit % session.worked.length : random.nextInt(session.worked.length);
            int hold = fullStrike || random.nextInt(5) != 0 ? session.heavyThresholdTicks() : 2;
            session.strikeAt((target+.5)/session.worked.length,hold);
        }
        session.lastBonus = session.bonusForRoll(random.nextInt(64));
        session.toQuench();
        session.finishQuench(perfect ? 80 : 65 + random.nextInt(31),pattern.pose());
        return session;
    }
}
