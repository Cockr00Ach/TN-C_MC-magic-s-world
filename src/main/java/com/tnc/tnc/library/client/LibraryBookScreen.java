package com.tnc.tnc.library.client;

import com.tnc.tnc.library.LibraryCatalog;
import com.tnc.tnc.library.LibraryRehearsal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** A shelf opens a reference book directly. Reading and rehearsal use no inventory slot. */
public final class LibraryBookScreen extends Screen {
    private static final ResourceLocation FOLIO = art("folio");
    private static final ResourceLocation ENGRAVINGS = art("engravings");
    private static final String LESSONS = "tutorial";
    private static final int INK = 0xff352a25, SEPIA = 0xff70513a, RULE = 0x807d5e40;
    private enum ButtonStyle { ENTRY, LINK, RIBBON }
    private record Line(FormattedCharSequence words, int color, int height, boolean heading) {}

    private final String affinity;
    private final Map<String,Integer> bookmarks = new HashMap<>();
    private String volume;
    private List<LibraryCatalog.Entry> entries = List.of();
    private List<List<Line>> leaves = List.of();
    private int index, section, leaf;
    private boolean practicing;
    private String draft = "", interpretation = "";
    private EditBox dictation;
    private int bookX, bookY, bookW, bookH, lx, leftEnd, rx, rightEnd, headY, ruleY;
    private int rowY, rowHeight, rows, footY, bodyY, lastTurn;

    private LibraryBookScreen(String volume, String affinity) {
        super(Component.literal("星穹大书库"));
        this.volume = volume;
        this.affinity = affinity == null ? "" : affinity;
    }

    public static void open(String volume, String affinity) {
        Minecraft.getInstance().setScreen(new LibraryBookScreen(volume, affinity));
    }

    private static ResourceLocation art(String name) {
        return new ResourceLocation("tnc", "textures/gui/library/" + name + ".png");
    }

    @Override
    protected void init() {
        bookW = Math.min(710, Math.min(width - 8, Math.round((height - 29) * 1.73f)));
        bookH = Math.round(bookW / 1.73f);
        bookX = (width - bookW) / 2;
        bookY = (height - bookH - 16) / 2;
        lx = bookX + Math.round(bookW * .087f);
        leftEnd = bookX + Math.round(bookW * .462f);
        rx = bookX + Math.round(bookW * .542f);
        rightEnd = bookX + Math.round(bookW * .913f);
        headY = bookY + Math.round(bookH * .11f);
        ruleY = headY + Mth.clamp(bookH / 5, 39, 61);
        rowY = ruleY + 5;
        rowHeight = Mth.clamp(bookH / 15, 13, 20);
        footY = bookY + Math.round(bookH * .85f);
        rows = Math.max(1, (footY - rowY - 5) / rowHeight);
        bodyY = ruleY + 6;

        entries = LibraryCatalog.entries(volume, affinity);
        index = Mth.clamp(index, 0, Math.max(0, entries.size() - 1));
        section = index / rows;
        if (practicing) {
            buildPractice();
        } else {
            buildIndex();
        }
        prepareLeaves();
        bookControls();
    }

    private int sections() {
        return Math.max(1, (entries.size() + rows - 1) / rows);
    }

    private LibraryCatalog.Entry entry() {
        return entries.isEmpty() ? null : entries.get(index);
    }

    private void buildIndex() {
        dictation = null;
        for (int r = 0; r < rows && section * rows + r < entries.size(); r++) {
            int at = section * rows + r;
            BookButton row = button(lx, rowY + r * rowHeight, leftEnd - lx, rowHeight,
                    entries.get(at).title(), ButtonStyle.ENTRY, () -> choose(at));
            row.selected = at == index;
            row.folio = Integer.toString(at + 1);
        }
        if (sections() > 1) {
            arrow(lx, footY - 6, false, "目录上一页", section > 0, () -> turnSection(-1));
            arrow(leftEnd - 20, footY - 6, true, "目录下一页", section < sections() - 1, () -> turnSection(1));
        }
    }

    private void buildPractice() {
        int y = rowY + 20;
        dictation = new EditBox(font, lx + 3, y, leftEnd - lx - 6, 14, Component.literal("试读咒词"));
        dictation.setBordered(false);
        dictation.setMaxLength(128);
        dictation.setTextColor(INK & 0xffffff);
        dictation.setValue(draft);
        dictation.setResponder(value -> draft = value);
        addRenderableWidget(dictation);
        setInitialFocus(dictation);
        button(lx, y + 17, Math.min(80, leftEnd - lx), 15, "释读咒词", ButtonStyle.LINK, this::interpret);

    }

    private void interpret() {
        String element = LESSONS.equals(volume) ? affinity : volume;
        interpretation = draft.isBlank() ? "先输入想练习的咒词。" : LibraryRehearsal.read(minecraft.player, element, draft.strip());
        leaf = 0;
        rebuildWidgets();
        pageSound();
    }

    private String chantKey() {
        for (KeyMapping key : minecraft.options.keyMappings) {
            if (key.getName().equals("key.tnc.free_magic_chant")) {
                return key.isUnbound() ? "吟唱键（请先绑定）" : key.getTranslatedKeyMessage().getString();
            }
        }
        return "吟唱键";
    }

    private String expand(String text) {
        return text.contains("{voice}") ? text.replace("{voice}", chantKey()) : text;
    }

    private void paragraph(List<Line> lines, String heading, String body, int color) {
        if (body == null || body.isBlank()) return;
        if (!heading.isEmpty()) {
            lines.add(new Line(Component.literal(heading).getVisualOrderText(), accent(), 13, true));
        }
        for (var line : font.split(Component.literal(expand(body)), Math.max(10, rightEnd - rx))) {
            lines.add(new Line(line, color, 12, false));
        }
        lines.add(new Line(FormattedCharSequence.EMPTY, INK, 4, false));
    }

    private void prepareLeaves() {
        List<Line> lines = new ArrayList<>();
        if (practicing) {
            paragraph(lines, "", interpretation.isEmpty() ? "写下咒词，按回车查看所指的招式与叠词。试读不消耗魔力。" : interpretation, INK);
        } else if (entry() != null) {
            LibraryCatalog.Entry e = entry();
            boolean voice = LibraryCatalog.usesVoice(volume);
            if (voice && !LESSONS.equals(volume)) {
                paragraph(lines, "", LibraryRehearsal.capacity(minecraft.player, volume, e.spell()), SEPIA);
            }
            String method = LESSONS.equals(volume) ? "试读例句" : voice ? "咏唱词" : "施术方式";
            paragraph(lines, method, e.spell(), accent());
            paragraph(lines, LESSONS.equals(volume) ? "练习" : "施法", e.use(), INK);
            paragraph(lines, "旁注", e.notes(), INK);
        }
        int available = Math.max(27, footY - bodyY - 11);
        List<List<Line>> result = new ArrayList<>();
        List<Line> part = new ArrayList<>();
        int used = 0;
        for (Line line : lines) {
            if (used + line.height() + (line.heading() ? 12 : 0) > available && !part.isEmpty()) {
                result.add(part);
                part = new ArrayList<>();
                used = 0;
            }
            if (line.height() == 4 && part.isEmpty()) continue;
            part.add(line);
            used += line.height();
        }
        if (!part.isEmpty() || result.isEmpty()) result.add(part);
        leaves = result;
        leaf = Mth.clamp(leaf, 0, leaves.size() - 1);
    }

    private void bookControls() {
        boolean hasPrevious = leaf > 0 || !practicing && index > 0;
        boolean hasNext = leaf < leaves.size() - 1 || !practicing && index < entries.size() - 1;
        arrow(rx, footY - 6, false, "上一页", hasPrevious, () -> turnLeaf(-1));
        arrow(rightEnd - 20, footY - 6, true, "下一页", hasNext, () -> turnLeaf(1));

        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if (!affinity.isBlank() && !affinity.equals(volume)) {
            labels.add("荐读卷");
            actions.add(() -> openVolume(affinity));
        }
        if (LibraryCatalog.usesVoice(volume)) {
            labels.add(practicing ? "返回书页" : "试读咒词");
            actions.add(this::togglePractice);
            if (practicing || entry() != null) {
                labels.add("记入笔记");
                actions.add(() -> {
                    String text = practicing ? draft : entry().spell();
                    if (!text.isBlank()) {
                        com.tnc.tnc.network.MagicStoneNetwork.CHANNEL.sendToServer(new com.tnc.tnc.network.MagicStoneActionPacket(
                            com.tnc.tnc.network.MagicStoneActionPacket.Action.COLLECT_VOICE_NOTE,text,0));
                        minecraft.setScreen(new com.tnc.tnc.client.VoiceNotesScreen(this, text));
                    }
                });
            }
        }
        labels.add("合卷");
        actions.add(this::onClose);
        int gap = 4;
        int available = rightEnd - lx;
        int tabW = Math.min(78, (available - gap * (labels.size() - 1)) / labels.size());
        int start = (width - (tabW + gap) * labels.size() + gap) / 2;
        for (int i = 0; i < labels.size(); i++) {
            button(start + i * (tabW + gap), bookY + bookH - 2, tabW, 17,
                    labels.get(i), ButtonStyle.RIBBON, actions.get(i));
        }
    }

    private void arrow(int x, int y, boolean forward, String name, boolean enabled, Runnable action) {
        BookButton button = button(x, y, 20, 15, name, ButtonStyle.LINK, action);
        button.arrow = forward ? 1 : -1;
        button.active = enabled;
    }

    private BookButton button(int x, int y, int w, int h, String label, ButtonStyle style, Runnable action) {
        return addRenderableWidget(new BookButton(x, y, w, h, Component.literal(label), style, action));
    }

    private void openVolume(String next) {
        bookmarks.put(volume, index);
        volume = next;
        index = bookmarks.getOrDefault(next, 0);
        section = index / rows;
        leaf = 0;
        practicing = false;
        rebuildWidgets();
        pageSound();
    }

    private void togglePractice() {
        practicing = !practicing;
        if (practicing) {
            draft = entry() == null ? "" : entry().spell();
            interpretation = "";
        }
        leaf = 0;
        rebuildWidgets();
        pageSound();
    }

    private void choose(int at) {
        index = Mth.clamp(at, 0, Math.max(0, entries.size() - 1));
        section = index / rows;
        leaf = 0;
        rebuildWidgets();
        pageSound();
    }

    private boolean turnSection(int dir) {
        int next = section + dir;
        if (practicing || next < 0 || next >= sections()) return false;
        choose(next * rows);
        return true;
    }

    private boolean turnLeaf(int dir) {
        int next = leaf + dir;
        if (next >= 0 && next < leaves.size()) {
            leaf = next;
            rebuildWidgets();
            pageSound();
            return true;
        }
        if (practicing || index + dir < 0 || index + dir >= entries.size()) return false;
        choose(index + dir);
        if (dir < 0 && leaves.size() > 1) {
            leaf = leaves.size() - 1;
            rebuildWidgets();
        }
        return true;
    }

    private void pageSound() {
        lastTurn = ticks;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.03f, .45f));
    }

    private int ticks;
    @Override public void tick() {
        ticks++;
        if (dictation != null) dictation.tick();
    }

    private int engraving() {
        return switch (volume) {
            case "water" -> 0; case "fire" -> 1; case "earth" -> 2; case "wind" -> 3;
            case "lightning" -> 4; case "light" -> 5; case "dark" -> 6; default -> 7;
        };
    }

    private int accent() {
        return switch (volume) {
            case "water" -> 0xff225762; case "fire" -> 0xff873820; case "earth" -> 0xff63442e;
            case "wind" -> 0xff386346; case "lightning" -> 0xff62426a; case "light" -> 0xff795420;
            case "dark" -> 0xff66364e; default -> 0xff395248;
        };
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private void center(GuiGraphics g, String s, int midpoint, int y, int color) {
        text(g, s, midpoint - font.width(s) / 2, y, color);
    }

    private void heading(GuiGraphics g, String s, int x, int y, int space) {
        float scale = Math.max(1f, Math.min(bookW < 390 ? 1.3f : 1.65f, (float)space / Math.max(1, font.width(s))));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        text(g, font.plainSubstrByWidth(s, (int)(space / scale)), 0, 0, INK);
        g.pose().popPose();
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.fillGradient(0, 0, width, height, 0x6636271e, 0xb8110c09);
        g.blit(FOLIO, bookX, bookY, bookW, bookH, 0f, 0f, 1024, 680, 1024, 680);
        int icon = engraving();
        int extent = ruleY - headY - 1;
        g.blit(ENGRAVINGS, leftEnd - extent, headY - 2, extent, extent,
                (icon % 4) * 256f, (icon / 4) * 256f, 256, 256, 1024, 512);
        text(g, "星穹大书库", lx, headY, SEPIA);
        int leftTitleW = leftEnd - lx - extent - 4;
        heading(g, practicing ? "试读咒词" : LibraryCatalog.title(volume), lx, headY + 15, leftTitleW);
        g.fill(lx, ruleY, leftEnd, ruleY + 1, RULE);
        g.fill(rx, ruleY, rightEnd, ruleY + 1, RULE);
        g.fill(lx, ruleY, lx + 13, ruleY + 1, accent());
        g.fill(rx, ruleY, rx + 13, ruleY + 1, accent());
        if (practicing) {
            text(g, "写下想吟唱的词句", lx, rowY + 1, SEPIA);
            g.fill(lx, rowY + 32, leftEnd, rowY + 33, RULE);
        } else {
            center(g, "目录  " + (section + 1) + " / " + sections(), (lx + leftEnd) / 2, footY - 2, SEPIA);
        }
        String rubric = practicing ? "咒词练习" : LESSONS.equals(volume) ? "入门讲习" : volume.equals(affinity) ? "元素荐读" : "元素藏卷";
        text(g, rubric, rx, headY, accent());
        String rightTitle = practicing ? "释读" : entry() == null ? "待收录" : entry().title();
        heading(g, rightTitle, rx, headY + 15, rightEnd - rx);
        int y = bodyY;
        for (Line line : leaves.get(leaf)) {
            g.drawString(font, line.words(), rx, y, line.color(), false);
            y += line.height();
        }
        String number = practicing ? "试读" : Integer.toString(index + 1);
        if (leaves.size() > 1) number += "  ·  " + (leaf + 1) + "/" + leaves.size();
        center(g, number, (rx + rightEnd) / 2, footY - 2, SEPIA);
        float fade = 1 - Mth.clamp((ticks + partial - lastTurn) / 4f, 0, 1);
        if (fade > 0) g.fillGradient(rx - 2, ruleY + 1, rightEnd + 1, footY - 7, (int)(fade * 64) << 24 | 0xf6e2b8, 0x00f6e2b8);
        super.render(g, mx, my, partial);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (practicing && key == GLFW.GLFW_KEY_ESCAPE) {
            togglePractice();
            return true;
        }
        if (dictation != null && dictation.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                interpret();
                return true;
            }
            return super.keyPressed(key, scan, modifiers);
        }
        if (key == GLFW.GLFW_KEY_PAGE_DOWN || key == GLFW.GLFW_KEY_RIGHT) return turnLeaf(1);
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_LEFT) return turnLeaf(-1);
        if (!practicing && (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP)) {
            int next = index + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1);
            if (next >= 0 && next < entries.size()) choose(next);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override public boolean mouseScrolled(double x, double y, double delta) {
        if (y < headY || y > footY + 8 || delta == 0) return super.mouseScrolled(x, y, delta);
        int dir = delta > 0 ? -1 : 1;
        if (x >= lx && x <= leftEnd) return turnSection(dir);
        if (x >= rx && x <= rightEnd) return turnLeaf(dir);
        return false;
    }

    @Override public boolean isPauseScreen() { return false; }

    private final class BookButton extends AbstractButton {
        private final ButtonStyle style;
        private final Runnable action;
        private boolean selected;
        private String folio;
        private int arrow;

        private BookButton(int x, int y, int w, int h, Component name, ButtonStyle style, Runnable action) {
            super(x, y, w, h, name);
            this.style = style;
            this.action = action;
        }

        @Override public void onPress() { action.run(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
        @Override public void playDownSound(net.minecraft.client.sounds.SoundManager sounds) {}

        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            int base = y + (h - 8) / 2;
            boolean hover = active && isHoveredOrFocused();
            if (style == ButtonStyle.RIBBON) {
                g.fill(x, y, x + w, y + h - 2, hover ? accent() : 0xff3f332b);
                g.fill(x + 2, y + 1, x + w - 2, y + 2, 0xffa58553);
                g.fill(x + 2, y + h - 4, x + w - 2, y + h - 3, 0xff8d744e);
                center(g, font.plainSubstrByWidth(getMessage().getString(), w - 6), x + w / 2, base, 0xfff7e7c6);
            } else if (style == ButtonStyle.ENTRY) {
                int inset = bookW < 400 ? 17 : 23;
                if (selected || hover) {
                    g.fill(x, y + 1, x + w, y + h - 1, selected ? (accent() & 0xffffff) | 0x26000000 : 0x1775522a);
                    g.fill(x, y + 2, x + 2, y + h - 2, accent());
                }
                text(g, folio, x + 4, base, SEPIA);
                text(g, font.plainSubstrByWidth(getMessage().getString(), w - inset - 2), x + inset, base, selected ? accent() : INK);
            } else if (arrow == 0) {
                String s = getMessage().getString();
                text(g, s, x + 2, base, accent());
                g.fill(x + 2, base + 10, x + Math.min(w - 1, font.width(s) + 2), base + 11, hover ? accent() : RULE);
            } else {
                int cx = x + w / 2, cy = y + h / 2;
                int c = !active ? 0x3871573f : hover ? accent() : SEPIA;
                g.fill(cx - 5, cy, cx + 6, cy + 1, c);
                for (int off = 0; off <= 3; off++) {
                    int px = cx + arrow * (5 - off);
                    g.fill(px, cy - off, px + 1, cy - off + 1, c);
                    g.fill(px, cy + off, px + 1, cy + off + 1, c);
                }
            }
        }
    }
}
