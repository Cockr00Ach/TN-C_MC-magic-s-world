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
            "铁", "minecraft:iron_ingot", "棍", "minecraft:stick", "皮", "minecraft:leather");

    @Test void pagesFitTheVanillaBookAndCoverTheWholeFirstSword() {
        var pages = ForgeGuidePages.pages();
        assertFalse(pages.isEmpty());
        for (String page : pages) {
            assertFalse(page.isBlank());
            assertTrue(page.length() <= 90, page.lines().findFirst().orElse("") + " exceeds a book page");
        }
        String complete = String.join("\n", pages);
        for (String instruction : List.of("铁锭4、煤1", "铁锭7、煤1、木棍3、皮革2", "650～850",
                "12锤", "空手右键水槽取坯", "坯身中段", "约1秒", "金线松手", "右键百锻砧领取")) {
            assertTrue(complete.contains(instruction), instruction);
        }
    }

    @Test void everyPrintedCraftingGridMatchesItsRealRecipe() throws IOException {
        for (String id : List.of("warrior_forge_hammer", "warrior_sword_grip",
                "warrior_long_grip", "warrior_mace_grip")) {
            JsonObject recipe = recipe(id);
            String title = switch (id) {
                case "warrior_forge_hammer" -> "锻造锤";
                case "warrior_sword_grip" -> "剑柄";
                case "warrior_long_grip" -> "长柄";
                default -> "锤柄";
            };
            String page = ForgeGuidePages.pages().stream().filter(text -> text.startsWith(title + "\n"))
                    .findFirst().orElseThrow();
            List<String> rows = page.lines().filter(line -> line.matches("[空铁棍皮] [空铁棍皮] [空铁棍皮]")).toList();
            assertEquals(3, rows.size(), title);
            JsonObject key = recipe.getAsJsonObject("key");
            for (int y = 0; y < 3; y++) {
                String pattern = recipe.getAsJsonArray("pattern").get(y).getAsString();
                String[] printed = rows.get(y).split(" ");
                for (int x = 0; x < 3; x++) {
                    String symbol = String.valueOf(pattern.charAt(x));
                    if (symbol.equals(" ")) assertEquals("空", printed[x], title);
                    else assertEquals(key.getAsJsonObject(symbol).get("item").getAsString(),
                            ITEMS.get(printed[x]), title + " grid position " + x + "," + y);
                }
            }
            int count = recipe.getAsJsonObject("result").get("count").getAsInt();
            assertTrue(page.contains("得到" + title + count), title + " output quantity");
        }
    }

    @Test void liveGripHintsMatchTheCraftingGridAndWeapon() throws IOException {
        for (ForgePattern pattern : ForgePattern.values()) {
            String id = pattern == ForgePattern.JIAN ? "warrior_sword_grip"
                    : pattern == ForgePattern.MACE ? "warrior_mace_grip" : "warrior_long_grip";
            JsonObject recipe = recipe(id);
            StringBuilder column = new StringBuilder();
            Map<String, String> names = Map.of(
                    "minecraft:leather", "皮革", "minecraft:stick", "木棍", "minecraft:iron_ingot", "铁锭");
            for (var row : recipe.getAsJsonArray("pattern")) {
                String symbol = row.getAsString().trim();
                if (!column.isEmpty()) column.append("/");
                column.append(names.get(recipe.getAsJsonObject("key").getAsJsonObject(symbol).get("item").getAsString()));
            }
            assertTrue(ForgeGuidePages.gripRecipe(pattern).contains(column.toString()), pattern.name());
            assertTrue(ForgeGuidePages.gripRecipe(pattern).endsWith(" → 2个"), pattern.name());
        }
        assertTrue(ForgeGuidePages.pages().stream().anyMatch(page -> page.startsWith("长柄\n")
                && page.contains("偃月刀和红缨枪")));
        assertTrue(ForgeGuidePages.pages().stream().anyMatch(page -> page.startsWith("锤柄\n")
                && page.contains("四棱铁锏")));
    }

    private static JsonObject recipe(String id) throws IOException {
        try (var input = ForgeGuidePagesTest.class.getResourceAsStream("/data/tnc/recipes/" + id + ".json")) {
            assertNotNull(input, id);
            return JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
