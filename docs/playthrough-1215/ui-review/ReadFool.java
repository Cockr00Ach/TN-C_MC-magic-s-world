import java.nio.file.*;
import java.util.*;

public class ReadFool {
    private static String clean(Object o) {
        return String.valueOf(o == null ? "" : o).replace('\t',' ').replace('\n',' ').replace('\r',' ');
    }
    private static String icon(Object o) {
        if (o instanceof Map<?,?> m) {
            if (m.get("tag") instanceof Map<?,?> t && t.get("Icon") != null) return clean(t.get("Icon"));
            return clean(m.get("id"));
        }
        return clean(o);
    }
    private static void row(Object... values) {
        System.out.println(String.join("\t", Arrays.stream(values).map(ReadFool::clean).toList()));
    }
    public static void main(String[] args) throws Exception {
        try (var files = Files.list(Path.of(args[0]))) {
            for (var f : files.filter(p -> p.toString().endsWith(".snbt")).sorted().toList()) {
                var c = (Map<?,?>)SnbtCheck.parse(Files.readString(f));
                var group = c.get("group");
                if (!List.of("10442B46DA3DFB22","0C1ABC31404E3324").contains(group)) continue;
                row("c", f.getFileName(), group, c.get("order_index"), c.get("title"), icon(c.get("icon")));
                if (c.get("quests") instanceof List<?> quests) for (var element : quests) {
                    var q = (Map<?,?>)element;
                    var a = new ArrayList<String>();
                    var it = new ArrayList<String>();
                    var loot = new ArrayList<String>();
                    if (q.get("tasks") instanceof List<?> tasks) for (var task : tasks) {
                        var t = (Map<?,?>)task;
                        a.add(clean(t.get("type")));
                        if("item".equals(t.get("type"))) it.add(icon(t.get("item")));
                    }
                    if (q.get("rewards") instanceof List<?> rewards) for (var reward : rewards) {
                        var r = (Map<?,?>)reward;
                        if ("item".equals(r.get("type"))) loot.add(icon(r.get("item"))+"/"+clean(r.get("count")));
                    }
                    row("q", q.get("id"), q.get("title"), icon(q.get("icon")), q.get("x"), q.get("y"),
                        q.get("size"), q.get("dependencies"), String.join(",",a), String.join(",",it),
                        String.join(",",loot), q.get("hide_dependency_lines"));
                }
            }
        }
    }
}
