package com.tnc.tnc.warrior.forge;

/** Tick-based authoritative workshop rules, independent of Minecraft/client frame rate. */
public final class ForgeSession {
    public static final int HEARTH_REST_HEAT = 280;
    public static final int FIRE_BREAKPOINT = 300;
    public static final int FIRE_SYNC_TICKS = 8;
    public static final float FIRE_TARGET = .78f;
    public static final float FIRE_PRECISE_HALF = .015f;
    public static final float FIRE_FINE_HALF = .05f;
    public static final int STANDARD_STRIKES = 8;
    public static final int FINE_STRIKES = 10;
    public static final int ASSEMBLY_MIN_TICKS = 10;
    public static final int ASSEMBLY_IDEAL_TICKS = 20;
    public static final int ASSEMBLY_MAX_TICKS = 100;
    public enum Stage { HEATING, SHAPING, QUENCHING, ASSEMBLY, READY }
    public ForgePattern pattern;
    public ForgeMaterial material = ForgeMaterial.BASE;
    public Stage stage = Stage.HEATING;
    public int heat = 80, strokes, corrections, overheatTicks, pumps, heatingTicks, goodHeatTicks;
    public int quenchTicks, pose, assemblyTicks, alignedTicks;
    public double heatScore, hammerScore, shapeScore, quenchScore, assemblyScore;
    public double strikeTotal;
    public final double[] deviation = new double[3];
    public boolean burned, cracked, quenched, slow;
    public boolean reheatingForQuench;
    public int lastStrike = -1000, activeTicks;

    public ForgeSession(ForgePattern pattern) { this.pattern = pattern; }
    public ForgeSession(ForgePattern pattern, ForgeMaterial material) { this.pattern = pattern; this.material = material == null ? ForgeMaterial.BASE : material; }

    // Old workpieces retain their original rules when loaded from a version-2 tag.
    public boolean handForged;
    public int budget = STANDARD_STRIKES, lastPump = -20, lastBonus = -1;
    public final int[] worked = new int[8];
    public float firePhase;
    public int enchantCount;
    public static final int FULL_RED = 860;
    public ForgeSpirit spirit;
    boolean sealed;

    public boolean canInfuse() {
        return stage == Stage.HEATING && !reheatingForQuench && !sealed && heat < FULL_RED && spirit == null;
    }

    public boolean infuse(ForgeSpirit pearl) {
        if (pearl == null || !canInfuse()) return false;
        spirit = pearl;
        return true;
    }

    public float fireCursor() { return 1 - Math.abs(firePhase - 1); }
    /** Predict the same next ticks as the hearth between its authoritative network samples. */
    public float fireCursor(float elapsedTicks) {
        float elapsed = Math.max(0, Math.min(FIRE_SYNC_TICKS, elapsedTicks));
        float phase = firePhase;
        int temp = heat;
        for (int i = 0; i < (int)elapsed; i++) {
            temp = nextFireHeat(temp);
            phase = (phase + fireSpeed(temp)) % 2;
        }
        phase = (phase + (elapsed - (int)elapsed) * fireSpeed(nextFireHeat(temp))) % 2;
        return 1 - Math.abs(phase - 1);
    }

    private static int nextFireHeat(int temp) {
        return temp < HEARTH_REST_HEAT ? Math.min(HEARTH_REST_HEAT,temp+14) : Math.max(HEARTH_REST_HEAT,temp-2);
    }

    static float fireSpeed(int temp) {
        if (temp <= FIRE_BREAKPOINT) return .00018f + .00006f * temp / FIRE_BREAKPOINT;
        return .021f + .042f * (temp - FIRE_BREAKPOINT) / (1000 - FIRE_BREAKPOINT);
    }
    public int bonusCap() {
        // The slower 9-damage guandao can carry a larger flat bonus than the fast jian.
        return (pattern == ForgePattern.GUANDAO || pattern == ForgePattern.MACE ? 3 : 2)
                + (material == ForgeMaterial.RADIANT ? 1 : 0);
    }

    // One in eight crowns a billet. The other rolls favour a useful middle result.
    public int bonusForRoll(int roll) {
        int cap = bonusCap();
        if (roll >= 56) return cap;
        if (roll < 8) return 0;
        return 1 + (roll - 8) * (cap - 1) / 48;
    }

    public double strikeAt(double u, int held) {
        if (stage != Stage.SHAPING || strokes >= budget || u < 0 || u > 1
                || !Double.isFinite(u) || held < 0 || activeTicks - lastStrike < 8) return -1;
        int force = Math.abs(held - heavyThresholdTicks()) <= 2 ? 100 : 45;
        for (int i = 0; i < worked.length; i++) {
            // Each section measures the steel at its centre. Glancing contact moves less metal.
            double distance = Math.abs(u*worked.length - (i+.5));
            int weight = (int)Math.round(force * Math.max(0, Math.min(1, (.74-distance)/.50)));
            worked[i] = Math.min(100, worked[i] + weight);
        }
        lastStrike = activeTicks;
        strokes++;
        strikeTotal += force;
        hammerScore = strikeTotal / strokes;
        shapeScore = java.util.Arrays.stream(worked).average().orElse(0);
        return force;
    }

    public int limit() { return handForged ? budget : 12; }
    /** The model and its collision profile have twelve forming steps for every hammer budget. */
    public int profileStep() {
        return Math.max(0,Math.min(12,Math.round(12f*strokes/limit())));
    }
    // A pattern describes the hot billet; the design ID identifies the finished item.
    private net.minecraft.resources.ResourceLocation design;

    public net.minecraft.resources.ResourceLocation weaponId() {
        return design != null ? design : WarriorForgeContent.id(pattern.item);
    }

    public void selectWeapon(net.minecraft.resources.ResourceLocation id) {
        design = id;
    }

    public String title() {
        if (design == null || design.equals(WarriorForgeContent.id(pattern.item))) return pattern.title;
        var entry = ForgeWeaponCatalog.find(design);
        return entry == null ? design.toString() : entry.title().getString();
    }

    public int heavyThresholdTicks() { return material.heavyTicks; }
    public int rhythmToleranceTicks() { return slow ? Math.max(7, material.rhythmTolerance) : material.rhythmTolerance; }
    public int quenchToleranceTicks() { return slow ? Math.max(12, material.quenchTolerance) : material.quenchTolerance; }
    /** One fixed-speed rail, centred at 28 ticks, repeats without penalising a player's pause. */
    public float rhythmCursor(float partial) {
        if (strokes == 0) return .5f;
        float elapsed = Math.max(0, activeTicks - lastStrike + Math.max(0, Math.min(1, partial)));
        return (elapsed % 56) / 56f;
    }
    public boolean rhythmReady(float partial) { return Math.abs(rhythmCursor(partial) * 56 - 28) <= rhythmToleranceTicks(); }
    public boolean quenchReady(int heldTicks) { return Math.abs(heldTicks - 80) <= quenchToleranceTicks(); }

    public void tick() {
        activeTicks++;
        if (stage == Stage.HEATING) {
            sealed |= heat >= FULL_RED;
            if (!reheatingForQuench) heatingTicks++;
            if (handForged) {
                heat = nextFireHeat(heat);
                firePhase = (firePhase + fireSpeed(heat)) % 2;
            } else heat = Math.min(1000, heat + (heatingTicks % 2 == 0 ? 3 : 2));
            sealed |= heat >= FULL_RED;
            if (!reheatingForQuench) {
                if (heat >= 700 && heat <= 800) goodHeatTicks++;
                if (heat > 850 && ++overheatTicks >= 100) burned = true;
            }
        } else if (stage == Stage.SHAPING && activeTicks % (slow ? 8 : 5) == 0) {
            heat = Math.max(0, heat - 1);
        }
    }

    public boolean pump() {
        if (stage != Stage.HEATING || (handForged ? activeTicks - lastPump < 9 : pumps >= 2)) return false;
        lastPump = activeTicks; heat = Math.min(1000, heat + (handForged ? 140 : 100));
        sealed |= heat >= FULL_RED;
        if (!reheatingForQuench) pumps++;
        return true;
    }

    public boolean takeFromFire() {
        if (stage != Stage.HEATING || !handForged && heat < 650) return false;
        sealed = true;
        if (reheatingForQuench) {
            stage = Stage.QUENCHING;
            return true;
        }
        heatScore = ForgeQuality.clamp(100 - Math.max(0, Math.abs(heat - 750) - 25) * .25 - (burned ? 40 : 0));
        if (handForged) {
            double offset = Math.abs(fireCursor() - FIRE_TARGET);
            heatScore = ForgeQuality.clamp(100 - Math.max(0, offset - FIRE_PRECISE_HALF) * 160);
        }
        stage = Stage.SHAPING; return true;
    }

    /** A missed beat costs only 15%; wrong region/force is visible and remains repairable. */
    public double strike(int zone, int heldTicks) {
        if (stage != Stage.SHAPING || strokes >= 12 || zone < 0 || zone > 2
                || heldTicks < 0 || heldTicks > 100 || activeTicks - lastStrike < 8 || heat < 650) return -1;
        boolean heavy = heldTicks >= heavyThresholdTicks();
        double position = zone == pattern.zone(strokes) ? 100 : 25;
        double force = heavy == pattern.heavy(strokes) ? 100 : 35;
        double rhythm = strokes == 0 ? 100 : ForgeQuality.clamp(100 - Math.max(0, Math.abs(rhythmCursor(0) * 56 - 28) - rhythmToleranceTicks()) * 3);
        double result = .50 * position + .35 * force + .15 * rhythm;
        if (position < 100 || force < 100) deviation[zone] = Math.min(100, deviation[zone] + (100 - result) * .65);
        else deviation[zone] = Math.max(0, deviation[zone] - 8);
        strikeTotal += result; strokes++; lastStrike = activeTicks;
        if (strokes == 12) finishShape();
        return result;
    }

    private void finishShape() {
        hammerScore = strikeTotal / 12;
        shapeScore = ForgeQuality.clamp(100 - (deviation[0] + deviation[1] + deviation[2]) / 3);
    }

    public boolean correct(int zone) {
        if (stage != Stage.SHAPING || strokes != 12 || corrections >= 2 || zone < 0 || zone > 2 || deviation[zone] <= 0) return false;
        deviation[zone] = Math.max(0, deviation[zone] - 45); corrections++; finishShape(); return true;
    }

    public boolean toQuench() {
        if (stage != Stage.SHAPING || strokes != limit()) return false;
        stage = Stage.QUENCHING; heat = Math.min(650, heat); return true;
    }

    public boolean reheat() {
        if (stage != Stage.SHAPING || heat >= 650) return false;
        heat = 750; return true;
    }

    public boolean beginQuenchReheat() {
        if (!handForged || stage != Stage.ASSEMBLY || !quenched) return false;
        reheatingForQuench = true;
        quenched = false;
        heat = 80;
        stage = Stage.HEATING;
        return true;
    }

    void keepPreviousQuench() {
        if (!reheatingForQuench) return;
        reheatingForQuench = false;
        quenched = true;
        stage = Stage.ASSEMBLY;
    }

    public boolean finishQuench(int heldTicks, int selectedPose) {
        if (stage != Stage.QUENCHING || heldTicks < 20 || heldTicks > 72000) return false;
        double timing = ForgeQuality.clamp(100 - Math.max(0, Math.abs(heldTicks - 80) - quenchToleranceTicks()) * 1.5);
        double angle = selectedPose == pattern.pose() ? 100 : 35;
        double temperature = ForgeQuality.clamp(100 - Math.max(0, Math.abs(heat - 625) - 25) * .3);
        double nextScore = .3 * temperature + .3 * angle + .4 * timing;
        if (handForged) {
            int error = Math.abs(heldTicks - 80);
            boolean aligned = selectedPose == pattern.pose();
            nextScore = aligned && error <= 2 ? 100 : Math.min(99, ForgeQuality.clamp(
                    95 - Math.max(0, error - 2) * 2 - (aligned ? 0 : 30)));
        }
        if (reheatingForQuench && nextScore < 40) return false;
        quenchScore = nextScore;
        reheatingForQuench = false;
        quenchTicks = heldTicks; pose = selectedPose; cracked = quenchScore < 40;
        quenched = true; stage = Stage.ASSEMBLY; return true;
    }

    public boolean requench() {
        if (stage != Stage.ASSEMBLY || !quenched) return false;
        // Costs another bath use at the station; never rerolls earlier scores.
        stage = Stage.QUENCHING; return true;
    }

    public boolean assemble(int heldTicks, boolean aligned) {
        if (stage != Stage.ASSEMBLY || heldTicks < ASSEMBLY_MIN_TICKS || heldTicks > ASSEMBLY_MAX_TICKS) return false;
        assemblyScore = (aligned ? 75 : 25) + .25 * ForgeQuality.clamp(100 - Math.abs(heldTicks - ASSEMBLY_IDEAL_TICKS) * 3);
        assemblyTicks = heldTicks; stage = Stage.READY; return true;
    }

    public ForgeQuality quality() {
        if (handForged) {
            if (heatScore == 100 && hammerScore == 100 && shapeScore == 100 && quenchScore == 100
                    && lastBonus == bonusCap()) return ForgeQuality.PRIMORDIAL;
            var tiers = ForgeQuality.values();
            double min = Math.min(Math.min(heatScore,hammerScore), Math.min(shapeScore, quenchScore));
            for (int i = ForgeQuality.MASTER.ordinal(); i >= 0; i--)
                if (score() >= tiers[i].threshold && min >= tiers[i].minimum) return tiers[i];
            return ForgeQuality.BOTCHED;
        }
        return ForgeQuality.grade(heatScore, hammerScore, shapeScore, quenchScore, assemblyScore, burned || cracked);
    }

    static double hammerPoints(double coverage, double force) {
        return coverage * .8 + force * .2;
    }

    public double earnedHammerPoints() {
        return hammerPoints(shapeScore, strikeTotal / limit());
    }

    public double score() { return handForged ? heatScore * .30 + hammerPoints(shapeScore, hammerScore) * .45 + quenchScore * .25 : ForgeQuality.score(heatScore, hammerScore, shapeScore, quenchScore, assemblyScore); }
}
