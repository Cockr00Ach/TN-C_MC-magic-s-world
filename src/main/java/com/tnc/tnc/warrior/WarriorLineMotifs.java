package com.tnc.tnc.warrior;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Authored spatial contours shared by the combo renderer and offline geometry checks. */
public final class WarriorLineMotifs {
    public enum Motif { GUAN_YU, DRAGON, CRANE, TORTOISE, FALCON, MANTIS, TIGER, FOX, STAG, PHOENIX, LUNA }
    public record Stroke(int group, double width, int color, List<Vec3> points) {}
    public record Plate(int group, int color, float opacity, List<Vec3> points) {}
    public record Model(List<Stroke> strokes, List<Plate> plates) {}

    private WarriorLineMotifs() {}

    private static final class Models {
        static final Model TIGER = WarriorForestMotifs.build(Motif.TIGER);
        static final Model FOX = WarriorForestMotifs.build(Motif.FOX);
        static final Model STAG = WarriorForestMotifs.build(Motif.STAG);
        static final Model PHOENIX = WarriorForestMotifs.build(Motif.PHOENIX);
        static final Model LUNA = WarriorForestMotifs.build(Motif.LUNA);
        static final Model GUAN = WarriorGuanMotif.build();
        static final Model APPARITION = WarriorGuanMotif.apparition(GUAN);
        static final Model DRAGON = WarriorAnimalMotifs.dragon();
        static final Model CRANE = WarriorAnimalMotifs.crane();
        static final Model TORTOISE = WarriorForgeMotifs.tortoise();
        static final Model FALCON = WarriorForgeMotifs.falcon();
        static final Model MANTIS = WarriorForgeMotifs.mantis();
    }

    public static Model flightModel(Motif kind) {
        return kind==Motif.GUAN_YU ? Models.APPARITION : SpiritInk.of(kind);
    }

    public static float flightScale(int points) {
        return (float) WarriorReach.peak(points);
    }

    // Flight poses keep the centre of mass on the tracked entity. Only joints and
    // secondary motion move relative to it; the lunge already comes from the server.
    public static Vec3 flightPose(Motif kind, int group, Vec3 p, double age, boolean shot) {
        double run = smooth((age-9)/6);

        if (kind == Motif.DRAGON) {
            double length = Math.min(0,p.z);
            double bend = shot ? 0 : (1-smooth((age-8)/4)) * .66;
            double x = p.x, z = p.z;
            if (bend>.0001 && length<0) {
                double a=length*bend;
                x=p.x*Math.cos(a)+(1-Math.cos(a))/bend;
                z=(1/bend-p.x)*Math.sin(a);
            }
            return SpiritMotion.body(kind,new Vec3(x,p.y-1.23,z),age,shot);
        }
        double motion=SpiritMotion.beat(kind,age,shot);
        Vec3 v=pose(kind,group,p,motion);
        // Remove the old stationary animation's translation before orienting along the path.
        Vec3 pivot=new Vec3(0,switch (kind) {
            case TORTOISE -> .64;
            case STAG, MANTIS, PHOENIX, FALCON, CRANE, LUNA -> 1.33;
            default -> 1.0;
        },0);
        Vec3 local=SpiritMotion.body(kind,v.subtract(pose(kind,0,pivot,motion)),age,shot);
        if (kind==Motif.FOX && group>=6) {
            double w=smooth((-p.z-.76)/1.08);
            return local.add(.22*w*Math.sin(age*.47+group),.16*w*Math.cos(age*.47+group),-.44*w*run);
        }
        if ((kind==Motif.TIGER || kind==Motif.STAG) && group>=2 && group<=5) {
            double paw=smooth(1-p.y/1.3);
            double leap=shot?0:smooth((age-9)/4)*smooth((19-age)/5);
            double stride=Math.sin(age*.51+(group%2)*Math.PI)*paw*(1-leap);
            local=local.add(0,-.14*leap*paw,(p.z>0?.39:-.32)*leap*paw);
            return local.add(0,.16*Math.abs(stride),.25*stride);
        }
        // Give each apparition a readable animal silhouette while it is in flight.
        if (kind == Motif.CRANE && group >= 2 && group <= 7) {
            double wing = Math.sin(age * .34 + group * .55) * .22;
            return local.add(0, wing * (group < 5 ? 1 : -1), -.12 * run);
        }
        if (kind == Motif.PHOENIX && group >= 2 && group <= 8) {
            double dive=shot?0:smooth((age-10)/4)*smooth((20-age)/5);
            local=local.multiply(1.15-.48*dive,1,1).add(0,.18*(1-dive)*Math.abs(p.x),-.32*dive*Math.abs(p.x));
            double flare = .18 * Math.sin(age * .27 + group) * (1 - .45 * run);
            return local.add(flare * (group % 2 == 0 ? 1 : -1), .08 * flare, -.16 * run);
        }
        if (kind == Motif.TORTOISE && group >= 1 && group <= 4) {
            return local.add(0, -.08 * run, .12 * Math.sin(age * .22 + group));
        }
        return local;
    }

    public static Model model(Motif motif) {
        return switch (motif) {
            case TIGER -> Models.TIGER;
            case FOX -> Models.FOX;
            case STAG -> Models.STAG;
            case PHOENIX -> Models.PHOENIX;
            case LUNA -> Models.LUNA;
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
        switch (local) {
            case "ember_bow", "mythic_solar_bow" -> { return Motif.PHOENIX; }
            case "star_rapier", "willow_leaf_dao", "white_bone_scythe" -> { return Motif.LUNA; }
            case "crimson_warblade", "fangtian_ji", "black_iron_halberd" -> { return Motif.TIGER; }
            case "frost_katana", "cloudridge_jian" -> { return Motif.FOX; }
            case "moon_bow", "laminated_horn_bow", "silver_hook_spear" -> { return Motif.STAG; }
        }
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
            case PHOENIX, LUNA -> new Vec3(0, .28, 2.15);
            case TIGER, FOX, STAG -> new Vec3(0, .12, 1.65);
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
        // Both the ink paths and the filled facets use this deformation. Champion
        // warning and impact clocks meet at .58, so keep the strike continuous there.
        if (motif == Motif.GUAN_YU) {
            if(group==2 || group==3){
                double weight=group==3?smooth((3.16-point.y)/1.18):
                        Math.max(smooth((Math.abs(point.x)-.3)/2),smooth((1.74-point.y)/1.65));
                double wave=progress*7.4+point.y*2.6-point.x;
                return point.add(weight*(group==3?.095:.23)*Math.sin(wave),
                        .065*weight*Math.cos(wave),weight*.15*Math.sin(wave+.94));
            }
            return point;
        }
        double t = Math.max(0, Math.min(1, progress));
        double strike = smooth((t - .35) / .23) - smooth((t - .63) / .36);
        double gather = smooth(t / .34) * (1 - smooth((t - .34) / .20));
        if (motif == Motif.PHOENIX || motif == Motif.LUNA)
            return WarriorForestMotifs.flight(motif, group, point, t, gather, strike);
        if (motif == Motif.TIGER || motif == Motif.FOX || motif == Motif.STAG)
            return WarriorForestMotifs.pose(motif, group, point, t, gather, strike);
        if (motif == Motif.DRAGON) {
            // Fade the travelling wave into a rigid neck so the jaw and mane stay attached.
            double tail = group == 1 ? 0 : smooth((1.29 - point.z) / 2.7);
            double wave = 8.6 * t + 4.8 * tail;
            var v = group == 1 ? rotateX(point, new Vec3(.17, 1.23, 1.36),
                    .24 * gather - .31 * strike) : point;
            return v.add(.42 * tail * Math.sin(wave) - .18 * gather,
                    .24 * tail * Math.cos(wave) + .19 * gather - .12 * strike,
                    .73 * strike - .26 * gather);
        }
        if (motif == Motif.CRANE || motif == Motif.FALCON) {
            boolean crane = motif == Motif.CRANE;
            var v = point;
            if (group == 1 || group == 2) {
                double span = smooth(Math.abs(point.x) / 1.8);
                double beat = Math.sin((t - .10 * span) * Math.PI * (crane ? 3 : 4) - 1.2);
                double angle = crane ? .09 + .61 * beat : .30 + .35 * beat + .44 * strike;
                v = rotateZ(point, new Vec3(0, crane ? 1.25 : 1.44, 0), group == 1 ? angle : -angle);
                v = v.add(0, 0, -span * (crane ? .16 : .48) * strike);
            }
            if (crane) return v.add(0, .23 * gather - .13 * strike, .46 * strike);
            return rotateX(v, new Vec3(0, 1.4, 0), .37 * strike - .15 * gather)
                    .add(0, .29 * gather - .32 * strike, .84 * strike);
        }
        if (motif == Motif.TORTOISE) {
            var v = group == 1 ? rotateX(point, new Vec3(0, .62, 1), .34 * gather - .31 * strike)
                    .add(0, 0, .24 * strike - .13 * gather) : point;
            double foot = 1 - smooth(v.y / .48);
            double step = v.x * v.z > 0 ? gather : strike;
            return v.add(0, .18 * foot * step + (1 - foot) * (.12 * gather - .16 * strike),
                    .19 * foot * step + .24 * strike);
        }
        if (motif == Motif.MANTIS) {
            var v = point;
            if (group == 1 || group == 2) {
                double u = t - (group == 1 ? 0 : .13);
                double snap = smooth((u - .29) / .16) - smooth((u - .52) / .29);
                v = rotateX(point, new Vec3(group == 1 ? -.30 : .30, 1.65, .30),
                        -.54 * gather + .98 * snap);
            }
            double torso = smooth(point.y / 1.4);
            return v.add(0, torso * (.09 * gather - .19 * strike),
                    torso * (.39 * strike - .18 * gather));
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
