package com.tnc.tnc.library.mentor;

import com.tnc.tnc.library.LibraryCatalog;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;
import java.util.List;

/** A dialogue strip leaves the mage, his staff and the lesson space visible above the text. */
public final class MentorScreen extends Screen {
    private final MentorNetwork.Scene scene;
    private final boolean practice;
    private boolean writing;
    private int x, y, w, h;
    private List<FormattedCharSequence> lines;
    private EditBox ink;

    MentorScreen(MentorNetwork.Scene scene, boolean writing) {
        super(Component.literal("星穹大法师"));
        this.scene = scene;
        this.practice = scene.cue().equals("retryMenu") || scene.cue().equals("practice");
        this.writing = writing;
    }
    static String key() {
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings)
            if (k.getName().equals("key.tnc.free_magic_chant")) return k.isUnbound() ? "吟唱键（需绑定）" : k.getTranslatedKeyMessage().getString();
        return "吟唱键";
    }
    static String words(MentorNetwork.Scene s) {
        return LibraryCatalog.entries("tutorial", s.element()).get(Math.min(2, Math.max(0, s.stage()))).spell();
    }
    private String dialogue() {
        if (writing) return "将你想施放的咒语写在这里。合上咒札后，瞄准星盘，右键放出术式。";
        if (scene.stage() == 3) return "星盘记住了你的声音。去书架间走走吧，看准柜顶的元素徽记，右键那一排藏书就能读到新的术式。";
        if (practice) return "星盘等着你的术式。把准星稳在内圈，按住 " + key() + " 念咒，松开等它飞出。也可以在咒札上手写。";
        return switch(scene.stage()) {
            case 0 -> "来，看我杖尖。只要清晰地叫出术名，魔力就有了形状。我来掌灯，你来点亮那面星盘。练习用的魔力由我供给。";
            case 1 -> "这一回，让同一枚术式变大，再让它飞快一些。两个附加词放在术名之前，一口气念完。看它怎样从杖尖飞出去。";
            default -> "术名决定形状，咏唱为它蓄力。先呼唤，再祈愿，最后才念术名。听我怎样停顿，然后用你的话唤醒星盘。";
        };
    }
    @Override protected void init() {
        w = Math.min(410, width - 14);
        x = (width - w) / 2;
        lines = font.split(Component.literal(dialogue()), w - 32);
        h = 68 + font.lineHeight * lines.size() + (writing ? 24 : 0);
        y = Math.max(5, height - h - 13);
        int row = y + h - 26, left = x + 13, inner = w - 26;
        if (writing) {
            ink = new EditBox(font, left + 2, row - 24, inner - 4, 19, Component.literal("咒札"));
            ink.setMaxLength(128); ink.setHint(Component.literal("在这里写下咒语")); addRenderableWidget(ink);
            setInitialFocus(ink);
            button(left, row, (inner - 4) / 2, "合上咒札", this::arm);
            button(left + (inner + 4) / 2, row, (inner - 4) / 2, "返回交谈", () -> { writing = false; rebuildWidgets(); });
        } else {
            int count = practice ? 4 : 3;
            int step = (inner + 4) / count;
            int i = 0;
            button(left + step * i++, row, step - 4, practice ? "再演示一次" : scene.stage() == 3 ? "重温第一课" : "请您示范", () -> choose("demo"));
            if (practice) button(left + step * i++, row, step - 4, "提笔写咒", () -> { writing = true; rebuildWidgets(); });
            button(left + step * i++, row, step - 4, "送我回去", () -> choose("return"));
            button(left + step * i, row, inner - step * i, "先去看看", () -> choose("later"));
        }
    }
    private void button(int bx, int by, int width, String label, Runnable action) {
        addRenderableWidget(new Choice(bx, by, width, label, action));
    }
    private void arm() {
        if (ink == null || ink.getValue().isBlank()) return;
        MentorClient.arm(scene, ink.getValue().strip());
        onClose();
    }
    private void choose(String action) { onClose(); MentorNetwork.answer(scene, action, ""); }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (writing && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) { arm(); return true; }
        return super.keyPressed(key, scan, mods);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 3, 0xa8191514);
        g.fillGradient(x, y, x + w, y + h, 0xf12b3439, 0xf4151c26);
        g.hLine(x, x + w - 1, y, 0xffc9a76a);
        g.hLine(x + 3, x + w - 4, y + 3, 0xaa746449);
        g.hLine(x, x + w - 1, y + h - 1, 0xff8c7550);
        g.drawString(font, getTitle(), x + 14, y + 10, 0xffefd8a2, false);
        String part = switch(scene.stage()) { case 0 -> "唤形"; case 1 -> "叠词"; case 2 -> "咏唱"; default -> "结业"; };
        g.drawString(font, part, x + w - 14 - font.width(part), y + 10, 0xffadbdc5, false);
        g.hLine(x + 13, x + w - 14, y + 23, 0x806f766d);
        int ly = y + 29;
        for (var line : lines) { g.drawString(font, line, x + 15, ly, 0xffece8d8, false); ly += font.lineHeight; }
        if (scene.stage() < 3 && !writing) {
            g.drawString(font, "「" + words(scene) + "」", x + 14, ly + 3, 0xffbde6dc, false);
        }
        super.render(g, mx, my, pt);
    }
    @Override public boolean isPauseScreen() { return false; }

    private final class Choice extends AbstractButton {
        private final Runnable action;
        Choice(int x,int y,int w,String label,Runnable action) { super(x,y,w,18,Component.literal(label)); this.action=action; }
        @Override public void onPress() { action.run(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float pt) {
            boolean selected = isHoveredOrFocused();
            g.fill(getX(),getY(),getX()+getWidth(),getY()+height, selected ? 0xff625640 : 0xff354043);
            g.hLine(getX(),getX()+getWidth()-1,getY()+height-1, selected ? 0xffe7bc7b : 0xff877b60);
            g.drawCenteredString(font,getMessage(),getX()+getWidth()/2,getY()+5,selected ? 0xffffefc7 : 0xffddd8c7);
        }
    }
}
