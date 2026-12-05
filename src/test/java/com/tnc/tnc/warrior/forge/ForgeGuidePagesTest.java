package com.tnc.tnc.warrior.forge;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ForgeGuidePagesTest {
    private static final Map<String, String> ITEMS = Map.of(
            "铁", "minecraft:iron_ingot", "棍", "minecraft:stick");

    @Test void pagesFitTheVanillaBookAndCoverTheWholeFirstSword() {
        var pages = ForgeGuidePages.pages();
        assertFalse(pages.isEmpty());
        for (String page : pages) {
            assertFalse(page.isBlank());
            assertTrue(page.length() <= 90, page.lines().findFirst().orElse("") + " exceeds a book page");
        }
        String complete = String.join("\n", pages);
        assertTrue(pages.get(0).contains("4块铁锭"));
        assertFalse(pages.get(0).contains("木棍"));
        assertFalse(pages.get(0).contains("柄"));
        for (String instruction : List.of("300度", "随时可取坯", "8锤", "10锤", "再淬", "空手右键水槽取坯", "坯身厚处",
                "金带松手", "装配座", "最高值")) {
            assertTrue(complete.contains(instruction), instruction);
        }
    }

    @Test void printedHammerGridMatchesItsRealRecipe() throws IOException {
        JsonObject recipe = recipe("warrior_forge_hammer");
        String page = ForgeGuidePages.pages().stream().filter(text -> text.startsWith("锻造锤\n"))
                .findFirst().orElseThrow();
        List<String> rows = page.lines().filter(line -> line.matches("[空铁棍] [空铁棍] [空铁棍]")).toList();
        assertEquals(3, rows.size());
        JsonObject key = recipe.getAsJsonObject("key");
        for (int y = 0; y < 3; y++) {
            String pattern = recipe.getAsJsonArray("pattern").get(y).getAsString();
            String[] printed = rows.get(y).split(" ");
            for (int x = 0; x < 3; x++) {
                String symbol = String.valueOf(pattern.charAt(x));
                if (symbol.equals(" ")) assertEquals("空", printed[x]);
                else assertEquals(key.getAsJsonObject(symbol).get("item").getAsString(), ITEMS.get(printed[x]));
            }
        }
        assertTrue(page.contains("得到锻造锤1把"));
    }

    @Test void handlesEachUseTwoUnorderedIngredientsAndYieldOne() throws IOException {
        for (ForgePattern pattern : ForgePattern.values()) {
            String id = switch (pattern) {
                case JIAN -> "warrior_sword_grip";
                case GUANDAO, SPEAR -> "warrior_long_grip";
                case MACE -> "warrior_mace_grip";
            };
            JsonObject recipe = recipe(id);
            assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
            var ingredients = recipe.getAsJsonArray("ingredients").asList().stream()
                    .map(ingredient -> ingredient.getAsJsonObject().get("item").getAsString())
                    .sorted().toList();
            var expected = switch (pattern) {
                case JIAN -> List.of("minecraft:leather", "minecraft:stick");
                case GUANDAO, SPEAR -> List.of("minecraft:stick", "minecraft:stick");
                case MACE -> List.of("minecraft:iron_nugget", "minecraft:stick");
            };
            assertEquals(expected, ingredients);
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            String description = switch (pattern) {
                case JIAN -> "剑柄：木棍＋皮革";
                case GUANDAO, SPEAR -> "长柄：两根木棍分放两格";
                case MACE -> "锤柄：木棍＋铁粒";
            };
            assertEquals(description, ForgeGuidePages.gripRecipe(pattern));
            assertTrue(ForgeGuidePages.pages().stream().anyMatch(page -> page.contains(description)));
        }
    }

    private static JsonObject recipe(String id) throws IOException {
        try (var input = ForgeGuidePagesTest.class.getResourceAsStream("/data/tnc/recipes/" + id + ".json")) {
            assertNotNull(input, id);
            return JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
