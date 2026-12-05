package com.tnc.tnc.warrior;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Authored spatial contours shared by the combo renderer and offline geometry checks. */
public final class WarriorLineMotifs {
    public enum Motif { GUAN_YU, DRAGON, CRANE, TORTOISE, FALCON, MANTIS }
    public record Stroke(int group, double width, int color, List<Vec3> points) {}
    public record Plate(int group, int color, float opacity, List<Vec3> points) {}
    public record Model(List<Stroke> strokes, List<Plate> plates) {}

    private WarriorLineMotifs() {}

    private static final class Models {
        static final Model GUAN = WarriorGuanMotif.build();
        static final Model DRAGON = WarriorAnimalMotifs.dragon();
        static final Model CRANE = WarriorAnimalMotifs.crane();
        static final Model TORTOISE = WarriorForgeMotifs.tortoise();
        static final Model FALCON = WarriorForgeMotifs.falcon();
        static final Model MANTIS = WarriorForgeMotifs.mantis();
    }

    public static Model model(Motif motif) {
        return switch (motif) {
            case GUAN_YU -> Models.GUAN;
            case DRAGON -> Models.DRAGON;
            case CRANE -> Models.CRANE;
            case TORTOISE -> Models.TORTOISE;
            case FALCON -> Models.FALCON;
            case MANTIS -> Models.MANTIS;
        };
    }

    public static Motif select(String weapon, WarriorWeaponFamily family, WarriorAnimation animation, boolean hold) {
        if (weapon == null || family == null || animation == null || hold) return null;
        boolean finisher = animation == WarriorAnimation.SPIN_SLASH;
        // Read accepted weapon clips from the real catalogue, including breakers and per-item adaptations.
        for (var base : WarriorCombos.forFamily(family)) {
            var skill = WarriorPerformance.forId(base, weapon);
            if (skill.slot() != 1 && skill.animation() == animation) finisher = true;
        }
        if (!finisher) return null;
        var entry = weapon.startsWith("tnc:") ? WarriorWeaponRanks.entry(weapon.substring(4)) : null;
        var branch = entry == null ? WarriorWeaponRanks.Branch.valueOf(family.name()) : entry.branch();
        if ("tnc:bronze_halberd".equals(weapon)) branch = WarriorWeaponRanks.Branch.HALBERD;
        return appearance(branch, weapon);
    }

    /** Player and master use the same figure for the same authored weapon. */
    public static Motif appearance(WarriorWeaponRanks.Branch branch, String weapon) {
        if (branch == null || weapon == null) return null;
        String local = weapon.startsWith("tnc:") ? weapon.substring(4) : weapon.indexOf(':') < 0 ? weapon : "";
        if ("crescent_guandao".equals(local)) return Motif.GUAN_YU;
        if ("red_tassel_spear".equals(local)) return Motif.CRANE;
        if ("dragon_sword".equals(local)) return Motif.DRAGON;
        return switch (branch) {
            case LONGSWORD -> Motif.CRANE;
            case GREATSWORD, SPEAR, HALBERD -> Motif.DRAGON;
            case HAMMER -> Motif.TORTOISE;
            case SCYTHE -> Motif.MANTIS;
            case BOW -> Motif.FALCON;
        };
    }

    public static float opacity(double progress) {
        return (float) (smooth(progress / .12) * smooth((1 - progress) / .23));
    }

    public static double reveal(double progress) {
        return smooth(progress / .22);
    }

    public static Vec3 offset(Motif motif) {
        return switch (motif) {
            case GUAN_YU -> new Vec3(0, 0, -1.15);
            case DRAGON -> new Vec3(0, 0, 1.5);
            case CRANE -> new Vec3(.65, 0, 2.1);
            case TORTOISE -> new Vec3(0, 0, 1.8);
            case FALCON -> new Vec3(0, .35, 2.1);
            case MANTIS -> new Vec3(.65, 0, 2.1);
        };
    }

    public static double smooth(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    public static Vec3 pose(Motif motif, int group, Vec3 point, double progress) {
        if (motif == Motif.GUAN_YU && group == 1) {
            return rotateX(point, new Vec3(.65, 2.15, 0), -.22 + .91 * smooth((progress - .16) / .53));
        }
        if (motif == Motif.CRANE && (group == 1 || group == 2)) {
            double angle = (group == 1 ? 1 : -1) * (.22 + .36 * Math.sin(Math.PI * progress));
            var pivot = new Vec3(0, 1.2, 0);
            var d = point.subtract(pivot);
            return new Vec3(d.x * Math.cos(angle) - d.y * Math.sin(angle),
                    d.x * Math.sin(angle) + d.y * Math.cos(angle), d.z).add(pivot);
        }
        if (motif == Motif.DRAGON && group == 1) {
            return rotateX(point, new Vec3(.17, 1.23, 1.36), -.12 * Math.sin(Math.PI * progress));
        }
        if (motif == Motif.TORTOISE && group == 1) {
            return rotateX(point, new Vec3(0, .62, 1), -.20 + .38 * smooth((progress - .28) / .38));
        }
        if (motif == Motif.FALCON && (group == 1 || group == 2)) {
            return rotateZ(point, new Vec3(0, 1.4, 0), (group == 1 ? 1 : -1)
                    * (.12 + .55 * smooth((progress - .25) / .6)));
        }
        if (motif == Motif.MANTIS && (group == 1 || group == 2)) {
            return rotateX(point, new Vec3(group == 1 ? -.30 : .30, 1.65, .30),
                    -.28 + 1.15 * smooth((progress - .22) / .5));
        }
        return point;
    }

    private static Vec3 rotateZ(Vec3 point, Vec3 pivot, double angle) {
        var d = point.subtract(pivot);
        return new Vec3(d.x * Math.cos(angle) - d.y * Math.sin(angle),
                d.x * Math.sin(angle) + d.y * Math.cos(angle), d.z).add(pivot);
    }

    private static Vec3 rotateX(Vec3 point, Vec3 pivot, double angle) {
        var d = point.subtract(pivot);
        return new Vec3(d.x, d.y * Math.cos(angle) - d.z * Math.sin(angle),
                d.y * Math.sin(angle) + d.z * Math.cos(angle)).add(pivot);
    }

    public static final class Builder {
        private final List<Stroke> strokes = new ArrayList<>();
        private final List<Plate> plates = new ArrayList<>();

        /** One translucent pigment facet. Triangles and convex quads share the contour's joint. */
        public void plate(int group, int color, double opacity, double... coordinates) {
            if (!(opacity > 0 && opacity <= 1) || (coordinates.length != 9 && coordinates.length != 12)) {
                throw new IllegalArgumentException("A pigment facet needs three or four points and opacity in (0,1]");
            }
            plates.add(new Plate(group, color, (float) opacity, points(coordinates)));
        }

        public void path(int group, double width, int color, double... coordinates) {
            strokes.add(new Stroke(group, width, color, strokePoints(width, coordinates)));
        }

        public void curve(int group, double width, int color, double... coordinates) {
            var controls = strokePoints(width, coordinates);
            var samples = new ArrayList<Vec3>();
            for (int i = 0; i < controls.size() - 1; i++) {
                Vec3 a = controls.get(Math.max(0, i - 1)), b = controls.get(i);
                Vec3 c = controls.get(i + 1), d = controls.get(Math.min(controls.size() - 1, i + 2));
                for (int step = 0; step < 4; step++) {
                    double t = step / 4.0, t2 = t * t, t3 = t2 * t;
                    samples.add(a.scale(-t3 + 2 * t2 - t).add(b.scale(3 * t3 - 5 * t2 + 2))
                            .add(c.scale(-3 * t3 + 4 * t2 + t)).add(d.scale(t3 - t2)).scale(.5));
                }
            }
            samples.add(controls.get(controls.size() - 1));
            strokes.add(new Stroke(group, width, color, List.copyOf(samples)));
        }

        private static List<Vec3> strokePoints(double width, double[] coordinates) {
            if (width <= 0 || !Double.isFinite(width) || coordinates.length < 6 || coordinates.length % 3 != 0) {
                throw new IllegalArgumentException("A contour needs a positive radius and at least two XYZ points");
            }
            return points(coordinates);
        }

        private static List<Vec3> points(double[] coordinates) {
            var points = new ArrayList<Vec3>();
            for (int i = 0; i < coordinates.length; i += 3) {
                var point = new Vec3(coordinates[i], coordinates[i + 1], coordinates[i + 2]);
                if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) {
                    throw new IllegalArgumentException("Contour coordinates must be finite");
                }
                points.add(point);
            }
            return List.copyOf(points);
        }

        public Model build() {
            return new Model(List.copyOf(strokes), List.copyOf(plates));
        }
    }
}
