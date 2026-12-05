package com.tnc.tnc.library;

import com.tnc.tnc.magic.free.ElementalIntent;
import com.tnc.tnc.magic.free.FreeMagicIntent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shelf volumes and their authored folios. New schools can publish volumes without belonging to an Element. */
public final class LibraryCatalog {
    public record Entry(String title, String spell, String use, String notes) {}

    private static final String DIRECTORY = "/data/tnc/library/";
    private record Volume(String title, String teaching) {}
    private static final Map<String, Volume> VOLUMES = readVolumes();
    private static final Map<String, List<Entry>> ENTRIES = readEntries();
    private record Lesson(String focus, String invocation) {}
    private static final Map<String, Lesson> LESSONS = Map.of(
        "water", new Lesson("水弹", "潮汐之主"), "fire", new Lesson("火球", "烈焰之主"),
        "wind", new Lesson("风球", "自由之风"), "earth", new Lesson("岩球", "大地之母"),
        "lightning", new Lesson("雷球", "雷霆之主"), "light", new Lesson("光球", "晨曦之主"),
        "dark", new Lesson("暗球", "黑暗之主")
    );

    public static List<String> volumes() {
        return List.copyOf(VOLUMES.keySet());
    }

    public static String title(String volume) {
        Volume book = VOLUMES.get(volume);
        return book == null ? "" : book.title();
    }

    public static boolean usesVoice(String volume) {
        Volume book = VOLUMES.get(volume);
        return book != null && ("voice".equals(book.teaching()) || "lesson".equals(book.teaching()));
    }

    public static List<Entry> entries(String volume) {
        return entries(volume, "water");
    }

    public static List<Entry> entries(String volume, String affinity) {
        if (!"tutorial".equals(volume)) return ENTRIES.getOrDefault(volume, List.of());
        Lesson lesson = LESSONS.getOrDefault(affinity == null ? "" : affinity, LESSONS.get("water"));
        String focus = lesson.focus();
        return List.of(
            new Entry("第一次施法", focus, "主手拿起元素法杖，合上书，朝开阔处举杖。按住{voice}说出上面的术名，说完松开。",
                "看清吟唱字幕，稳住准星等它凝聚。飞出的第一枚球，就是你刚说的术式。"),
            new Entry("叠加修饰词", "巨大急速" + focus, "先试“急速" + focus + "”，再加上“巨大”。前者改变飞行速度，后者让球体变大。",
                "本例需二阶亲和与法杖。每种词只算一次，叠词会增加耗魔；各招可用的词列在术页上。"),
            new Entry("把话说成咒", lesson.invocation() + "，回应我的祈愿，" + focus,
                "按住{voice}把整句话说完，让术名落在句尾。观察字幕里的吟唱加成，再与只喊术名的一发比较。",
                "神名、回应、祈愿可各计一组。同组近义词只计一次；每组使术式威力提高 8%，最多五组。"),
            new Entry("连发和齐发", "连续" + focus, "连续会分波出手，法力按波扣除。学会后，三阶可试“齐发" + focus + "”，同一波会排开多个法阵。",
                "基础球加“连续”需二阶，加“齐发”需三阶。让阵列前方留出空位，中途留意魔力。"),
            new Entry("读懂施法提示", focus, "准星型咒术需要合适目标。对敌咒瞄敌人，地面法阵瞄可见地板，先在空地练单发。",
                "施法失败先看提示，再查本系亲和、杖阶和魔力。凝聚中换杖会中断，引导术还会持续耗魔。"),
            new Entry("选一本书练习", focus, "右键元素书柜，左页选术，右页读口令和用法。找一条当前能施放的术式，合书后照读。",
                "用对应元素杖练习简称。已学且已装配的魔法石技能遇到同名口令时可能优先释放。")
        );
    }

    private static Map<String, Volume> readVolumes() {
        Map<String, Volume> names = new LinkedHashMap<>();
        for (String[] row : rows("volumes.tsv", 2, 3)) {
            String teaching = row.length == 2 || row[2].isBlank() ? "voice" : row[2];
            if (names.putIfAbsent(row[0], new Volume(row[1], teaching)) != null)
                throw new IllegalStateException("Duplicate library volume " + row[0]);
        }
        return Collections.unmodifiableMap(names);
    }

    private static Map<String, List<Entry>> readEntries() {
        Map<String, String> specifications = new LinkedHashMap<>();
        for (var shape : FreeMagicIntent.Shape.values()) {
            specifications.put("water/" + shape.label, specification(shape.tier, shape.mana, 127));
        }
        for (var ability : ElementalIntent.Ability.values()) {
            specifications.put(ability.element().id() + "/" + ability.label, specification(ability.tier, ability.mana, ability.supported));
        }
        Map<String, List<Entry>> books = new LinkedHashMap<>();
        for (String[] row : rows("folios.tsv", 5, 5)) {
            if (!VOLUMES.containsKey(row[0])) throw new IllegalStateException("Unregistered library volume " + row[0]);
            String metadata = specifications.getOrDefault(row[0] + "/" + row[1], "");
            var entry = new Entry(row[1], row[2], row[3], metadata + row[4]);
            books.computeIfAbsent(row[0], ignored -> new ArrayList<>()).add(entry);
        }
        books.replaceAll((volume, pages) -> List.copyOf(pages));
        return Map.copyOf(books);
    }

    private static String specification(int tier, int mana, int flags) {
        String[] words = {"巨大", "急速", "强化", "持久", "震荡", "连续", "齐发"};
        List<String> allowed = new ArrayList<>();
        for (int i = 0; i < words.length; i++) if ((flags & (1 << i)) != 0) allowed.add(words[i]);
        return "基础 " + tier + " 阶 · " + mana + " 魔力\n"
            + (allowed.isEmpty() ? "此术只读术名即可。" : "可叠：" + String.join("、", allowed)) + "\n";
    }

    private static List<String[]> rows(String file, int minWidth, int maxWidth) {
        var stream = LibraryCatalog.class.getResourceAsStream(DIRECTORY + file);
        if (stream == null) throw new IllegalStateException("Missing library resource " + file);
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            var result = new ArrayList<String[]>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = line.split("\\t", -1);
                if (fields.length < minWidth || fields.length > maxWidth)
                    throw new IllegalStateException("Invalid " + file + " row: " + line);
                result.add(fields);
            }
            return result;
        } catch (IOException ex) {
            throw new UncheckedIOException("Reading " + file, ex);
        }
    }

    private LibraryCatalog() {}
}
