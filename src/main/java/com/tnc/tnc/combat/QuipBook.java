package com.tnc.tnc.combat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** One editor library per save, shared by all dimensions. An explicit empty list mutes a cause. */
public final class QuipBook extends SavedData {
    public static final int MAX_LINES = 32, MAX_LENGTH = 88;
    public enum Action { VIEW, ADD, REPLACE, DELETE, RESET }
    public record Page(long revision, List<String> lines) {}
    private final EnumMap<DeathQuip, Page> pages = new EnumMap<>(DeathQuip.class);

    static QuipBook get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(QuipBook::load, QuipBook::new, "tnc_death_quips");
    }

    Page page(DeathQuip cause) {
        var p = pages.get(cause);
        return p == null ? new Page(0, cause.defaults()) : p;
    }

    public static String validate(DeathQuip cause, String line) {
        if (line.isBlank()) return "请填写亡语";
        if (line.length() > MAX_LENGTH) return "亡语过长";
        if (line.codePoints().anyMatch(c -> Character.isISOControl(c) || c == '§'
                || Character.getType(c) == Character.FORMAT || Character.getType(c) == Character.SURROGATE
                || c == 0x2028 || c == 0x2029)) return "请使用单行纯文本";
        String clean = cause == DeathQuip.PVP ? line.replaceFirst("\\{对手}", "") : line;
        if (clean.contains("{") || clean.contains("}")) return "仅玩家击杀可用一次 {对手}";
        return "";
    }

    String edit(DeathQuip cause, long expected, Action action, int index, String text) {
        if (action == Action.VIEW) return "";
        Page before = page(cause);
        if (expected != before.revision) return "其他人已修改，已刷新，请重新选择";
        var lines = new ArrayList<>(before.lines);
        if ((action == Action.DELETE || action == Action.REPLACE) && (index < 0 || index >= lines.size()))
            return "请选择有效条目";
        if (action == Action.ADD || action == Action.REPLACE) {
            text = text.strip();
            String error = validate(cause, text);
            if (!error.isEmpty()) return error;
            if (lines.contains(text)) return "该死因已有相同亡语";
        }
        switch (action) {
            case ADD -> {
                if (lines.size() >= MAX_LINES) return "该死因的条目已满";
                lines.add(text);
            }
            case REPLACE -> lines.set(index, text);
            case DELETE -> lines.remove(index);
            case RESET -> lines = new ArrayList<>(cause.defaults());
            default -> throw new IllegalArgumentException();
        }
        pages.put(cause, new Page(expected + 1, List.copyOf(lines)));
        setDirty();
        return "";
    }

    String draw(DeathQuip cause, CompoundTag combat, String name, String opponent) {
        Page p = pages.get(cause);
        if (p == null) return cause.draw(combat, name, opponent);
        if (p.lines.isEmpty()) return "";
        // A separate bag per player and cause. Discard old indices whenever the text changes.
        if (!combat.contains("editedQuips", Tag.TAG_COMPOUND)) combat.put("editedQuips", new CompoundTag());
        CompoundTag history = combat.getCompound("editedQuips");
        CompoundTag state = history.getCompound(cause.name());
        long all = (1L << p.lines.size()) - 1;
        long left = state.getLong("revision") == p.revision ? state.getLong("left") & all : 0;
        long options = left;
        if (left == 0) {
            left = all;
            options = all & ~state.getLong("last");
            if (options == 0) options = all;
        }
        int skip = ThreadLocalRandom.current().nextInt(Long.bitCount(options));
        while (skip-- > 0) options &= options - 1;
        long bit = Long.lowestOneBit(options);
        state.putLong("revision", p.revision);
        state.putLong("left", left ^ bit);
        state.putLong("last", bit);
        history.put(cause.name(), state);
        return name + p.lines.get(Long.numberOfTrailingZeros(bit)).replace("{对手}", opponent);
    }

    @Override public CompoundTag save(CompoundTag out) {
        pages.forEach((cause, page) -> {
            CompoundTag tag = new CompoundTag();
            tag.putLong("revision", page.revision);
            ListTag lines = new ListTag();
            page.lines.forEach(line -> lines.add(StringTag.valueOf(line)));
            tag.put("lines", lines);
            out.put(cause.name(), tag);
        });
        return out;
    }

    static QuipBook load(CompoundTag root) {
        var book = new QuipBook();
        for (var cause : DeathQuip.values()) {
            CompoundTag tag = root.getCompound(cause.name());
            if (!(tag.get("lines") instanceof ListTag list) || list.size() > MAX_LINES) continue;
            var lines = new ArrayList<String>();
            for (var entry : list) {
                String line = entry.getAsString();
                if (!(entry instanceof StringTag) || !validate(cause, line).isEmpty() || lines.contains(line)) break;
                lines.add(line);
            }
            if (list.size() == lines.size())
                book.pages.put(cause, new Page(tag.getLong("revision"), List.copyOf(lines)));
        }
        return book;
    }
}
