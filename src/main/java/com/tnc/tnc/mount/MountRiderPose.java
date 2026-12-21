package com.tnc.tnc.mount;

/** Coordinates mirror the v29 rider_seat bone, with +Z pointing to the mount's rear. */
public record MountRiderPose(double seatY, double seatZ, float pitch, float spread,
                            float hipWidth, float legYaw, float hipTuck) {
    private static final double MODEL_UNIT = (0.65f * LandMounts.SIZE_MULTIPLIER) / 16.0;
    private static final double PLAYER_HIP_CORRECTION = 0.35;

    private static final MountRiderPose UNICORN = new MountRiderPose(34.6, 2.3, -29f, 46f, 3.54f, 13f, 3.5f);
    private static final MountRiderPose GOAT = new MountRiderPose(32.6, 1.8, -29f, 51f, 3.91f, 15f, 3.45f);
    private static final MountRiderPose WOLF = new MountRiderPose(31.9, 2.0, -29f, 46f, 3.82f, 15f, 3.65f);

    // Voyage geometry uses 16 units per block, independent of the land renderer scale.
    private static final MountRiderPose PTEROSAUR = new MountRiderPose(22 / .754, 2.43864 / .754, -19, 49, 4.14f, 12, 3.4f);
    private static final MountRiderPose DOLPHIN = new MountRiderPose(17.02 / .754, -3.30421 / .754, -19, 44, 3.6f, 11, 3.4f);
    private static final MountRiderPose GRIFFIN = new MountRiderPose(28.3 / .754, 2.15163 / .754, -23, 50, 4.1f, 13, 3.5f);
    private static final MountRiderPose HUMMINGBIRD = new MountRiderPose(17.75 / .754, 2.17171 / .754, -19, 40, 3.2f, 11, 3.25f);
    private static final MountRiderPose WHALE = new MountRiderPose(36.5 / .754, -5.97348 / .754, -16, 60, 4.5f, 14, 3.2f);
    private static final MountRiderPose CRAB = new MountRiderPose(19.4 / .754, 1.74 / .754, -18, 53, 4.22f, 12, 3.4f);

    public double rearOffset() {
        return seatZ * MODEL_UNIT;
    }

    public double ridingOffset() {
        return seatY * MODEL_UNIT - PLAYER_HIP_CORRECTION;
    }

    public static MountRiderPose forSpecies(String species) {
        return switch (species) {
            case "mountain_goat" -> GOAT;
            case "snow_wolf" -> WOLF;
            case "wind_pterosaur" -> PTEROSAUR;
            case "surf_dolphin" -> DOLPHIN;
            case "golden_griffin" -> GRIFFIN;
            case "jade_hummingbird" -> HUMMINGBIRD;
            case "tidesong_whale" -> WHALE;
            case "reef_crab" -> CRAB;
            default -> UNICORN;
        };
    }
}
