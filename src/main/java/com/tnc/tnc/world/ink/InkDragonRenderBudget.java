package com.tnc.tnc.world.ink;

/** Bound CPU submission cost without changing the editable, full-detail dragon. */
public final class InkDragonRenderBudget {
    private InkDragonRenderBudget() {}

    public static int lod(String group, double headDistance, boolean phantom) {
        if (phantom) return headDistance < 160 ? 1 : 2;
        // Preserve the complete visible scales and filaments. Shadow detail is
        // selected separately, never by deleting details from the camera mesh.
        return headDistance < 192 ? 0 : headDistance < 320 ? 1 : 2;
    }
    /** Runtime-safe mesh: keep the authored silhouette, never submit the 140k-triangle edit mesh. */
    public static int compactLod(String group, double headDistance, boolean phantom) {
        return 2;
    }
    /** Shader packs get a shorter full-detail window while keeping the opaque silhouette. */
    public static int lod(String group, double headDistance, boolean phantom, boolean shaderPack) {
        if (!shaderPack) return lod(group,headDistance,phantom);
        if (phantom) return headDistance < 96 ? 1 : 2;
        return headDistance < 56 ? 0 : headDistance < 144 ? 1 : 2;
    }
    public static double filamentStep(double bodyDistance, boolean shaderPack) {
        if (!shaderPack) return bodyDistance > 200 ? 1.4 : .56;
        return bodyDistance > 144 ? 3.2 : bodyDistance > 64 ? 1.45 : 1.05;
    }
    public static int wakeLimit(boolean shaderPack) { return shaderPack ? 16 : 42; }
}
