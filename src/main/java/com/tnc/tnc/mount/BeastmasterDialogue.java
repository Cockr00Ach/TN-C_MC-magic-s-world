package com.tnc.tnc.mount;

import com.tnc.tnc.dialogue.DialogueScript;
import com.tnc.tnc.dialogue.client.DialogueScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Uses the story dialogue box and reveal clock, but stable visits are not quest sessions. */
final class BeastmasterDialogue extends DialogueScreen {
    private static final ResourceLocation PORTRAIT = ResourceLocation.parse("tnc:textures/gui/beastmaster.png");
    private static final String[] OPTIONS = {"看看坐骑", "再听介绍", "先告辞"};
    private static final int STEP = 65;
    private final CompoundTag state;
    private final List<Beat> beats;
    private int age, lineAge, choice;

    record Beat(String text, String gesture) {}

    private static List<Beat> script(CompoundTag state, boolean replay) {
        var lines = new ArrayList<Beat>();
        if (state.getBoolean("intro") && !replay) {
            lines.add(new Beat("嘘，慢点儿……看，那只雪狼在闻你的手。", "welcome"));
            lines.add(new Beat("它很少这么亲人。往后，就让它陪你跑遍天空岛吧！", "nod"));
            lines.add(new Beat("这只坐骑袋也送给你。雪狼已经在里面等着了。", "offer"));
            if (!state.getString("note").isBlank()) lines.add(new Beat(state.getString("note"), "offer"));
        } else if (replay) {
            lines.add(new Beat("还记得初次见面时的雪狼吗？来，我再教你一遍。", "nod"));
        } else {
            lines.add(new Beat(state.getBoolean("bag") ? "回来啦！这趟旅程，想带哪位伙伴同行？"
                    : "坐骑袋找不到了？别担心，伙伴都在。去兑换栏补领一个吧。", "welcome"));
            return lines;
        }
        lines.add(new Beat("右键打开袋子，选好伙伴，点「召出」。", "offer"));
        lines.add(new Beat("空手右击它就能骑上去。想换伙伴，先下来再打开袋子。", "nod"));
        lines.add(new Beat("击败陆地、天空或海洋的生物，都有机会捡到对应的徽章。", "point"));
        lines.add(new Beat("攒够徽章就来找我。要先看看其他伙伴吗？", "nod"));
        return lines;
    }

    BeastmasterDialogue(CompoundTag state, boolean replay) {
        this(state, script(state, replay));
    }

    private BeastmasterDialogue(CompoundTag state, List<Beat> beats) {
        super(new DialogueScript(ResourceLocation.parse("tnc:beastmaster_visit"), null, "gold",
                List.of(), null, List.of(), List.of(),
                beats.stream().map(b -> new DialogueScript.Line("驭兽师", b.text())).toList()));
        this.state = state;
        this.beats = beats;
    }

    @Override protected boolean showContinueHint() { return !atLastPrompt(); }
    @Override protected int textInset() { return 66; }

    @Override protected void lineStarted(int index) {
        lineAge = 0;
        if (minecraft.level != null && minecraft.level.getEntity(state.getInt("npc")) instanceof Beastmaster npc) {
            // Keep each viewer's gestures in sync with their own reading pace.
            npc.getAnimatableInstanceCache().getManagerForId(npc.getId())
                    .tryTriggerAnimation("idle", beats.get(index).gesture());
        }
    }

    @Override public void tick() {
        super.tick();
        age++;
        lineAge++;
        if (minecraft.level == null || minecraft.player == null
                || !(minecraft.level.getEntity(state.getInt("npc")) instanceof Beastmaster npc)
                || !npc.isAlive() || minecraft.player.distanceToSqr(npc) > 36) onClose();
    }

    private int optionsLeft() { return (width - STEP * OPTIONS.length) / 2 + 31; }
    private int optionsTop() { return panelTop() + 60; }
    private int hovered(double mx, double my) {
        double dx = mx - optionsLeft();
        if (my < optionsTop() || my >= optionsTop() + 17 || dx < 0 || dx >= STEP * OPTIONS.length
                || dx % STEP >= STEP - 4) return -1;
        return (int)(dx / STEP);
    }
    private void choose(int index) {
        if (index == 0) minecraft.setScreen(new StableScreen(state));
        else if (index == 1) minecraft.setScreen(new BeastmasterDialogue(state, true));
        else onClose();
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (!atLastPrompt()) return super.mouseClicked(x, y, button);
        int i = hovered(x, y);
        if (button == 0 && i >= 0) choose(i);
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        if (!atLastPrompt()) return super.keyPressed(key, scan, mods);
        switch (key) {
            case GLFW.GLFW_KEY_LEFT -> choice = Math.floorMod(choice - 1, OPTIONS.length);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_TAB -> choice = (choice + 1) % OPTIONS.length;
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> choose(choice);
        }
        return true;
    }
    @Override public void onClose() { minecraft.setScreen(null); }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        float intro = Math.min(1, (age + partial) / 7f);
        float lift = (1-intro)*(1-intro);
        g.pose().pushPose();
        g.pose().translate(0, 16*lift, 0);
        super.render(g, mx, my, partial);
        int left = panelLeft()+7, top = panelTop()+7;
        float beat = Math.min(1, (lineAge + partial)/8f);
        int bounce = Math.round(2 * (float)Math.sin(Math.PI*beat));
        g.pose().pushPose();
        g.pose().translate(-14*lift, -bounce, 0);
        g.fill(left, top, left+62, top+70, 0xffd8a657);
        g.fill(left+1, top+1, left+61, top+69, 0xff16353a);
        g.blit(PORTRAIT, left+2, top+2, 58, 66, 0, 0, 142, 160, 142, 160);
        g.pose().popPose();
        if (atLastPrompt()) {
            int hover = hovered(mx,my);
            for (int i=0;i<OPTIONS.length;i++) {
                int x = optionsLeft()+i*STEP, y = optionsTop();
                boolean selected = (hover < 0 ? choice : hover) == i;
                g.fill(x, y, x+STEP-4, y+17, selected ? 0xffd8a657 : 0xff78603f);
                g.fill(x+1, y+1, x+STEP-5, y+16, selected ? 0xff644421 : 0xff241f1c);
                g.drawCenteredString(font, OPTIONS[i], x+(STEP-4)/2, y+4, selected ? 0xffffe4ae : 0xfff0dbbc);
            }
        }
        g.pose().popPose();
    }
}
