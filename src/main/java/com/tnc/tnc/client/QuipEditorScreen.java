package com.tnc.tnc.client;

import com.tnc.tnc.combat.DeathQuip;
import com.tnc.tnc.combat.QuipBook;
import com.tnc.tnc.combat.QuipBook.Action;
import com.tnc.tnc.combat.QuipEditor;
import com.tnc.tnc.combat.QuipEditor.Snapshot;
import com.tnc.tnc.network.MagicStoneNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class QuipEditorScreen extends Screen {
    private static final int ROW = 16, GOLD = 0xffefc783, TEXT = 0xfff5ede0, MUTED = 0xffb8afaa;
    private Snapshot page;
    private List<DeathQuip> causes = List.of(DeathQuip.values());
    private int x, y, right, bottom, divider, listY, causeRows, lineRows;
    private int firstCause, firstLine, selected;
    private EditBox search, draft;
    private Button add, remove, reset, save, cancel, previous, next;
    private Action pending, confirm;
    private String feedback = "";
    private boolean error;

    private QuipEditorScreen(Snapshot page) {
        super(Component.literal("亡语编辑器"));
        this.page = page;
        selected = page.lines().isEmpty() ? -1 : 0;
    }

    public static void receive(Snapshot page) {
        var mc = Minecraft.getInstance();
        if (page.open()) mc.setScreen(new QuipEditorScreen(page));
        else if (mc.screen instanceof QuipEditorScreen screen) screen.accept(page);
    }

    private Button button(int left, int top, int w, String label, Runnable run) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> run.run())
                .bounds(left, top, w, 18).build());
    }

    @Override protected void init() {
        String query = search == null ? "" : search.getValue();
        String value = draft == null ? original() : draft.getValue();
        int w = Math.min(560, width - 8), h = Math.min(360, height - 8);
        x = (width - w) / 2;
        y = (height - h) / 2;
        right = x + w - 8;
        bottom = y + h - 6;
        divider = x + Mth.clamp(w / 3, 95, 144);
        listY = y + 48;
        causeRows = Math.max(1, (bottom - listY - 14) / ROW);
        lineRows = Math.max(1, (bottom - listY - 118) / ROW);
        int left = divider + 8, available = right - left;
        search = addRenderableWidget(new EditBox(font, x + 9, y + 26, divider - x - 18, 16,
                Component.literal("搜索死因")));
        search.setHint(Component.literal("搜索死因"));
        search.setValue(query);
        search.setResponder(s -> {
            String key = s.strip().toLowerCase(Locale.ROOT);
            causes = Arrays.stream(DeathQuip.values()).filter(c -> c.label.contains(key)
                    || c.name().toLowerCase(Locale.ROOT).contains(key)).toList();
            firstCause = 0;
        });
        draft = addRenderableWidget(new EditBox(font, left + 1, bottom - 94, available - 2, 17,
                Component.literal("亡语正文")));
        draft.setMaxLength(QuipBook.MAX_LENGTH);
        draft.setHint(Component.literal("输入亡语，自动在句首加角色名"));
        draft.setValue(value);
        draft.setResponder(s -> { confirm = null; feedback = ""; });
        button(right - 36, y + 3, 36, "关闭", this::onClose);
        previous = button(right - 40, y + 25, 19, "‹", () -> scrollLines(-lineRows));
        next = button(right - 19, y + 25, 19, "›", () -> scrollLines(lineRows));
        add = button(left, bottom - 116, 44, "新增", () -> {
            if (canLeave()) { select(-1); setFocused(draft); }
        });
        remove = button(left + 47, bottom - 116, 50, "删除", () -> confirm(Action.DELETE));
        reset = button(right - 76, bottom - 116, 76, "恢复本类默认", () -> confirm(Action.RESET));
        cancel = button(right - 113, bottom - 18, 46, "撤销", () -> discard());
        save = button(right - 64, bottom - 18, 64, "保存", this::save);
        firstCause = Mth.clamp(firstCause, 0, Math.max(0, causes.size() - causeRows));
        scrollLines(0);
        updateButtons();
    }

    private String original() { return selected < 0 ? "" : page.lines().get(selected); }
    private boolean dirty() { return !draft.getValue().equals(original()); }

    private void notice(String text, boolean warning) {
        feedback = text;
        error = warning;
    }

    private boolean canLeave() {
        if (pending != null) return false;
        if (!dirty()) return true;
        notice("请先保存或撤销修改", true);
        return false;
    }

    @Override public void onClose() {
        if (pending != null || canLeave()) super.onClose();
    }

    private void select(int index) {
        selected = index;
        draft.setValue(original());
        draft.moveCursorToStart();
        confirm = null;
        feedback = "";
        if (selected >= 0) {
            firstLine = Mth.clamp(firstLine, selected - lineRows + 1, selected);
            scrollLines(0);
        }
    }

    private void discard() {
        select(selected < 0 && !page.lines().isEmpty() ? 0 : selected);
    }

    private void confirm(Action action) {
        if (!canLeave()) return;
        if (confirm == action) send(page.cause(), action);
        else {
            confirm = action;
            notice(action == Action.RESET ? "再次点击将覆盖该类所有条目"
                    : page.lines().size() == 1 ? "再次点击删除，清空后该类将静默" : "再次点击确认删除", true);
        }
    }

    private void save() {
        if (pending != null || !dirty()) return;
        String text = draft.getValue().strip();
        String problem = QuipBook.validate(page.cause(), text);
        if (!problem.isEmpty()) notice(problem, true);
        else if (page.lines().contains(text)) notice("该死因已有相同亡语", true);
        else send(page.cause(), selected < 0 ? Action.ADD : Action.REPLACE);
    }

    private void send(DeathQuip cause, Action action) {
        if (pending != null) return;
        pending = action;
        confirm = null;
        notice("正在同步…", false);
        updateButtons();
        MagicStoneNetwork.CHANNEL.sendToServer(new QuipEditor.Request(cause, page.revision(), action,
                selected, action == Action.ADD || action == Action.REPLACE ? draft.getValue().strip() : ""));
    }

    private void accept(Snapshot response) {
        if (pending == null) return;
        Action action = pending;
        pending = null;
        page = response;
        int last = page.lines().size() - 1;
        if (action == Action.VIEW || action == Action.RESET) firstLine = 0;
        select(switch (action) {
            case VIEW, RESET -> Math.min(last, 0);
            case ADD -> last;
            default -> Math.min(last, selected);
        });
        if (!page.error().isEmpty()) notice(page.error(), true);
        else if (action != Action.VIEW) notice("已保存，下次死亡生效", false);
        updateButtons();
    }

    private void updateButtons() {
        boolean ready = pending == null;
        draft.setEditable(ready);
        add.active = ready && selected >= 0 && page.lines().size() < QuipBook.MAX_LINES;
        remove.active = ready && selected >= 0 && !dirty();
        reset.active = ready && !dirty();
        save.active = ready && dirty();
        cancel.active = ready && (dirty() || confirm != null || selected < 0 && !page.lines().isEmpty());
        previous.active = firstLine > 0;
        next.active = firstLine + lineRows < page.lines().size();
        save.setMessage(Component.literal(selected < 0 ? "保存新增" : "保存修改"));
        remove.setMessage(Component.literal(confirm == Action.DELETE ? "确认删除" : "删除"));
        reset.setMessage(Component.literal(confirm == Action.RESET ? "确认恢复" : "恢复本类默认"));
    }

    @Override public void tick() {
        search.tick();
        draft.tick();
        updateButtons();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE && pending == null && (dirty() || confirm != null)) {
            discard();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER && draft.isFocused()) {
            save();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void scrollLines(int n) {
        firstLine = Mth.clamp(firstLine + n, 0, Math.max(0, page.lines().size() - lineRows));
    }

    @Override public boolean mouseScrolled(double mx, double my, double amount) {
        int delta = amount > 0 ? -1 : 1;
        if (mx >= x && mx < divider) {
            firstCause = Mth.clamp(firstCause + delta * 3, 0, Math.max(0, causes.size() - causeRows));
            return true;
        }
        if (mx >= divider && mx < right) { scrollLines(delta); return true; }
        return super.mouseScrolled(mx, my, amount);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && my >= listY) {
            int row = (int)(my - listY) / ROW;
            if (mx > x && mx < divider && row < causeRows && firstCause + row < causes.size()) {
                if (canLeave()) send(causes.get(firstCause + row), Action.VIEW);
                return true;
            }
            if (mx > divider && mx < right && row < lineRows && firstLine + row < page.lines().size()) {
                if (canLeave()) select(firstLine + row);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private String fit(String s, int pixels) {
        return font.width(s) <= pixels ? s : font.plainSubstrByWidth(s, Math.max(0, pixels - font.width("…"))) + "…";
    }

    private void row(GuiGraphics g, int left, int end, int i, String text, boolean active, int mx, int my) {
        int top = listY + i * ROW;
        boolean hover = mx >= left && mx < end && my >= top && my < top + ROW;
        g.fill(left, top, end, top + ROW - 1, active ? 0xff673435 : hover ? 0xff41373a : 0xff252329);
        if (active) g.fill(left, top, left + 2, top + ROW - 1, 0xffff6654);
        g.drawString(font, fit(text, end - left - 9), left + 5, top + 3, active ? GOLD : TEXT, false);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        updateButtons();
        int left = divider + 8, avail = right - left;
        g.fill(x, y, right + 8, bottom + 6, 0xff19181f);
        g.fill(x, y, right + 8, y + 1, 0xffdfaa66);
        g.fill(x, y + 1, right + 8, y + 22, 0xff392328);
        g.fill(divider, y + 25, divider + 1, bottom, 0xff51444a);
        g.drawString(font, "亡语编辑器", x + 9, y + 7, GOLD, false);
        g.drawString(font, "开发者  /  当前存档", divider + 8, y + 7, MUTED, false);
        for (int i = 0; i < causeRows && firstCause + i < causes.size(); i++) {
            var cause = causes.get(firstCause + i);
            row(g, x + 6, divider - 5, i, cause.label, cause == page.cause(), mx, my);
        }
        String range = causes.isEmpty() ? "没有匹配的死因"
                : (firstCause + 1) + "–" + Math.min(firstCause + causeRows, causes.size()) + " / " + causes.size() + "  滚轮";
        g.drawString(font, range, x + 9, bottom - 10, MUTED, false);
        int size = page.lines().size();
        g.drawString(font, fit(page.cause().label + "  ·  " + size + " 条", avail - 42), left, y + 30, GOLD, false);
        for (int i = 0; i < lineRows && firstLine + i < size; i++) {
            int k = firstLine + i;
            row(g, left, right, i, (k + 1) + "   " + page.lines().get(k), k == selected, mx, my);
        }
        if (size == 0) g.drawString(font, "本类已静默，输入新句即可恢复", left, listY + 5, MUTED, false);
        String hint = page.cause() == DeathQuip.PVP ? "自动加角色名，可用 {对手}" : "自动添加角色名，仅填写后半句";
        g.drawString(font, fit(feedback.isEmpty() ? hint : feedback, avail), left, bottom - 72,
                feedback.isEmpty() ? MUTED : error ? 0xffff8870 : 0xff8adeae, false);
        g.fill(left, bottom - 59, right, bottom - 22, 0xff0d0c11);
        g.fill(left, bottom - 59, left + 2, bottom - 22, 0xffec4135);
        String name = minecraft.player == null ? "" : minecraft.player.getGameProfile().getName();
        String body = draft.getValue().strip();
        if (body.isEmpty()) g.drawString(font, "亡语预览", left + 6, bottom - 46, MUTED, false);
        else {
            String preview = name + body.replace("{对手}", "Alex");
            for (int i = 0; i < 3 && !preview.isEmpty(); i++) {
                String part = i == 2 ? fit(preview, avail - 12) : font.plainSubstrByWidth(preview, avail - 12);
                g.drawString(font, part, left + 6, bottom - 56 + i * 11, 0xffff3030, true);
                if (i < 2) preview = preview.substring(part.length());
            }
        }
        g.drawString(font, (selected < 0 ? "新增 " : "编辑 ") + draft.getValue().length() + "/" + QuipBook.MAX_LENGTH,
                left, bottom - 13, MUTED, false);
        super.render(g, mx, my, partial);
    }
}
