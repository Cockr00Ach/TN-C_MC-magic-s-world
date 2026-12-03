package com.tnc.tnc.warrior;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorForgeMotifsTest {
    @Test void newContoursFitTheCloseRangeSpatialRenderBudget() {
        for (var entry : models().entrySet()) {
            var model = entry.getValue();
            assertTrue(model.strokes().size() >= 25 && model.strokes().size() <= 65, entry.getKey());
            int segments = 0;
            double minX = Double.POSITIVE_INFINITY, minY = minX, minZ = minX;
            double maxX = Double.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;
            for (var stroke : model.strokes()) {
                assertTrue(stroke.width() >= .012 && stroke.width() <= .030, entry.getKey());
                segments += stroke.points().size() - 1;
                for (int i = 0; i < stroke.points().size(); i++) {
                    var point = stroke.points().get(i);
                    assertTrue(Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z));
                    if (i > 0) assertTrue(point.distanceToSqr(stroke.points().get(i - 1)) > 1e-10,
                            entry.getKey() + " has a zero-length tube segment");
                    minX = Math.min(minX, point.x); maxX = Math.max(maxX, point.x);
                    minY = Math.min(minY, point.y); maxY = Math.max(maxY, point.y);
                    minZ = Math.min(minZ, point.z); maxZ = Math.max(maxZ, point.z);
                }
            }
            assertTrue(segments >= 150 && segments <= 600, entry.getKey() + " segments " + segments);
            assertTrue(minY >= .05 && minY <= .1, entry.getKey() + " feet height " + minY);
            assertTrue(maxY < 2.8 && maxY - minY > 1.2, entry.getKey());
            assertTrue(maxX - minX < 4 && maxZ - minZ < 4, entry.getKey());
            assertTrue(maxZ - minZ > .8, entry.getKey() + " must have actual spatial depth");
        }
    }

    @Test void movingAppendagesHaveSeparateGroupsFromTheBody() {
        assertEquals(Set.of(0, 1), groups(WarriorForgeMotifs.tortoise()));
        assertEquals(Set.of(0, 1, 2), groups(WarriorForgeMotifs.falcon()));
        assertEquals(Set.of(0, 1, 2), groups(WarriorForgeMotifs.mantis()));
    }

    @Test void exportAuthoredModelsForOfflineVisualReview() throws Exception {
        var output = Path.of("build/reports/warrior-forge-motifs.json");
        Files.createDirectories(output.getParent());
        Files.writeString(output, new Gson().toJson(models()));
    }

    private static Set<Integer> groups(WarriorLineMotifs.Model model) {
        return model.strokes().stream().map(WarriorLineMotifs.Stroke::group).collect(Collectors.toSet());
    }

    private static LinkedHashMap<String, WarriorLineMotifs.Model> models() {
        var models = new LinkedHashMap<String, WarriorLineMotifs.Model>();
        models.put("TORTOISE", WarriorForgeMotifs.tortoise());
        models.put("FALCON", WarriorForgeMotifs.falcon());
        models.put("MANTIS", WarriorForgeMotifs.mantis());
        return models;
    }
}
