package com.tnc.tnc.journey;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

final class CommissionRotation {
    private static final Set<String> STARTER_HUNTS = Set.of("tnc:creeper_watch", "tnc:road_watch");
    private static final int REGULAR_LIMIT = 14;
    static final int QUICK_ROTATION_SECONDS = 600;
    private static final int QUICK_PER_KIND = 4;

    private CommissionRotation() {}

    static Set<String> draw(List<CommissionCatalog.Offer> eligible, int rank, long day) {
        var selected = new HashSet<String>();
        var intro = new ArrayList<CommissionCatalog.Offer>();
        var ordinary = new ArrayList<CommissionCatalog.Offer>();
        var stretch = new ArrayList<CommissionCatalog.Offer>();
        for (var offer : eligible) {
            int grade = CommissionRanks.grade(offer.level());
            if (rank == 0 && STARTER_HUNTS.contains(offer.id())) selected.add(offer.id());
            else if (rank == 0 && grade == 0) intro.add(offer);
            else if (grade == rank + 3) stretch.add(offer);
            else if (grade >= rank + 1 && grade <= rank + 2) ordinary.add(offer);
        }

        long seed = day * 31 + rank * 1009L;
        var byDailyOrder = Comparator.<CommissionCatalog.Offer>comparingLong(offer ->
                        new Random(seed * 0x9e3779b97f4a7c15L ^ (long) offer.id().hashCode() << 16).nextLong())
                .thenComparing(CommissionCatalog.Offer::id);
        intro.sort(byDailyOrder);
        ordinary.sort(byDailyOrder);
        stretch.sort(byDailyOrder);
        intro.stream().limit(2).forEach(offer -> selected.add(offer.id()));

        // Give each available activity a slot before filling the remaining places.
        var categories = new HashSet<String>();
        for (var offer : ordinary) {
            if (categories.add(activity(offer.kind()))) selected.add(offer.id());
        }
        for (var offer : ordinary) {
            if (selected.size() >= REGULAR_LIMIT) break;
            selected.add(offer.id());
        }
        stretch.stream().limit(2).forEach(offer -> selected.add(offer.id()));
        return selected;
    }

    static Set<String> drawQuick(List<CommissionCatalog.Offer> eligible, long slot) {
        var selected = new HashSet<String>();
        for (String kind : List.of("kill", "delivery")) {
            var available = eligible.stream().filter(CommissionCatalog.Offer::quick)
                    .filter(offer -> offer.kind().equals(kind))
                    .sorted(Comparator.comparing(CommissionCatalog.Offer::id))
                    .toList();
            if (available.isEmpty()) continue;
            int start = Math.floorMod(slot * QUICK_PER_KIND, available.size());
            for (int i = 0; i < Math.min(QUICK_PER_KIND, available.size()); i++) {
                selected.add(available.get((start + i) % available.size()).id());
            }
        }
        return selected;
    }

    private static String activity(String kind) {
        return switch (kind) {
            case "kill", "boss" -> "hunt";
            case "biome", "structure", "stream", "floor" -> "travel";
            case "observe", "breed", "ride" -> "wildlife";
            default -> "provision";
        };
    }
}
