package com.tnc.tnc.equipment.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import org.joml.Vector3f;

/** Linear position, rotation and scale tracks exported with an authored staff mesh. */
final class StaffModelAnimation {
    record Clip(double length, Map<String, StaffModelAnimation> parts) {
        double seconds(double ticks) {
            return ticks / 20 % length;
        }
    }

    private record Track(float[] times, Vector3f[] values) {
        static Track read(JsonArray frames) {
            if (frames == null) return null;
            var times = new float[frames.size()];
            var values = new Vector3f[frames.size()];
            for (int i = 0; i < frames.size(); i++) {
                var frame = frames.get(i).getAsJsonArray();
                times[i] = frame.get(0).getAsFloat();
                values[i] = vector(frame, 1);
            }
            return new Track(times, values);
        }

        Vector3f sample(double time) {
            int lower = 0;
            int upper = times.length - 1;
            if (time <= times[lower]) return values[lower];
            if (time >= times[upper]) return values[upper];
            while (upper - lower > 1) {
                int middle = (lower + upper) >>> 1;
                if (times[middle] <= time) lower = middle;
                else upper = middle;
            }
            float fraction = (float)((time - times[lower]) / (times[upper] - times[lower]));
            return values[lower].lerp(values[upper], fraction, new Vector3f());
        }
    }

    private final Vector3f pivot;
    private final Track position;
    private final Track rotation;
    private final Track scale;

    private StaffModelAnimation(JsonObject part) {
        pivot = vector(part.getAsJsonArray("pivot"), 0).div(16);
        position = Track.read(part.getAsJsonArray("position"));
        rotation = Track.read(part.getAsJsonArray("rotation"));
        scale = Track.read(part.getAsJsonArray("scale"));
    }

    static Clip read(JsonObject animation) {
        if (animation == null) return null;
        var parts = new HashMap<String, StaffModelAnimation>();
        animation.getAsJsonObject("parts").entrySet().forEach(entry ->
            parts.put(entry.getKey(), new StaffModelAnimation(entry.getValue().getAsJsonObject())));
        return new Clip(animation.get("length").getAsDouble(), Map.copyOf(parts));
    }

    private static Vector3f vector(JsonArray array, int offset) {
        return new Vector3f(array.get(offset).getAsFloat(), array.get(offset + 1).getAsFloat(),
            array.get(offset + 2).getAsFloat());
    }

    void apply(PoseStack pose, double time) {
        if (position != null) {
            var offset = position.sample(time);
            pose.translate(offset.x / 16, offset.y / 16, offset.z / 16);
        }
        pose.translate(pivot.x, pivot.y, pivot.z);
        if (rotation != null) {
            var angles = rotation.sample(time);
            if (angles.z != 0) pose.mulPose(Axis.ZP.rotationDegrees(angles.z));
            if (angles.y != 0) pose.mulPose(Axis.YP.rotationDegrees(angles.y));
            if (angles.x != 0) pose.mulPose(Axis.XP.rotationDegrees(angles.x));
        }
        if (scale != null) {
            var size = scale.sample(time);
            pose.scale(Math.max(size.x, .001f), Math.max(size.y, .001f), Math.max(size.z, .001f));
        }
        pose.translate(-pivot.x, -pivot.y, -pivot.z);
    }
}
