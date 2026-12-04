package com.tnc.tnc.warrior.forge;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ForgeRecipeDiscoveryTest {
    private static final String[] RECIPES = {
            "warrior_hearth", "warrior_anvil", "warrior_quench_bath", "warrior_forge_hammer",
            "warrior_sword_grip", "warrior_long_grip", "warrior_mace_grip"
    };

    @Test void eachWorkshopRecipeIsDiscoveredFromAnyOneOfItsMaterials() throws IOException {
        for (String id : RECIPES) {
            JsonObject recipe = read("recipes/" + id + ".json");
            JsonObject advancement = read("advancements/recipes/" + id + ".json");
            assertEquals("minecraft:recipes/root", advancement.get("parent").getAsString(), id);
            boolean grip = id.endsWith("_grip");
            assertEquals(grip ? "minecraft:crafting_shapeless" : "minecraft:crafting_shaped",
                    recipe.get("type").getAsString(), id);
            assertEquals("tnc:" + id, recipe.getAsJsonObject("result").get("item").getAsString(), id);
            var rewards = advancement.getAsJsonObject("rewards").getAsJsonArray("recipes");
            assertEquals(1, rewards.size(), id);
            assertEquals("tnc:" + id, rewards.get(0).getAsString(), id);

            Set<String> materials = new HashSet<>();
            if (grip) {
                recipe.getAsJsonArray("ingredients").forEach(ingredient ->
                        materials.add(ingredient.getAsJsonObject().get("item").getAsString()));
            } else {
                recipe.getAsJsonObject("key").entrySet().forEach(entry ->
                        materials.add(entry.getValue().getAsJsonObject().get("item").getAsString()));
            }

            JsonObject criteria = advancement.getAsJsonObject("criteria");
            Set<String> unlockedBy = new HashSet<>();
            for (var entry : criteria.entrySet()) {
                JsonObject criterion = entry.getValue().getAsJsonObject();
                assertEquals("minecraft:inventory_changed", criterion.get("trigger").getAsString(), id);
                var stacks = criterion.getAsJsonObject("conditions").getAsJsonArray("items");
                assertEquals(1, stacks.size(), id + " must need only one material stack");
                var items = stacks.get(0).getAsJsonObject().getAsJsonArray("items");
                assertEquals(1, items.size(), id);
                unlockedBy.add(items.get(0).getAsString());
            }
            assertEquals(materials, unlockedBy, id + " must be discoverable through every ingredient");

            var requirements = advancement.getAsJsonArray("requirements");
            assertEquals(1, requirements.size(), id + " must use one alternative group, not all materials");
            Set<String> alternatives = new HashSet<>();
            requirements.get(0).getAsJsonArray().forEach(name -> alternatives.add(name.getAsString()));
            assertEquals(criteria.keySet(), alternatives, id);
        }
    }

    private static JsonObject read(String path) throws IOException {
        try (var input = ForgeRecipeDiscoveryTest.class.getResourceAsStream("/data/tnc/" + path)) {
            assertNotNull(input, path);
            return JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
