package com.tnc.tnc.npc.client;

import com.tnc.tnc.npc.DwarfContractNetwork;
import com.tnc.tnc.npc.DwarfResident;
import com.tnc.tnc.npc.DwarfTrade;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public final class DwarfContractScreen extends Screen {
    private static final int INK = 0xffeee4cf, MUTED = 0xffbeb4a5, COPPER = 0xffe4aa72;
    private static final int LINE = 0xff65534c, OBSERVATION_TICKS = 3 * 60 * 20;
    private static final NumberFormat COINS = NumberFormat.getIntegerInstance(Locale.SIMPLIFIED_CHINESE);
    private final UUID citizen;
    private CompoundTag view;
    private DwarfResident resident;
    private DwarfContractNetwork.Action confirming;
    private int left, top, panelWidth, portraitWidth;

    private DwarfContractScreen(CompoundTag view) {
        super(Component.literal("工坊雇佣契约"));
        this.view = view;
        this.citizen = view.getUUID("Citizen");
    }

    public static void show(CompoundTag view) {
        var game = Minecraft.getInstance();
        if (game.player == null || game.level == null) return;
        if (game.screen instanceof DwarfContractScreen current && current.citizen.equals(view.getUUID("Citizen"))) {
            current.view = view;
            if (current.confirming != current.availableAction()) current.confirming = null;
            current.rebuildWidgets();
        } else {
            game.setScreen(new DwarfContractScreen(view));
        }
    }

    @Override protected void init() {
        panelWidth = Math.min(388, width - 12);
        portraitWidth = Math.min(110, panelWidth / 3);
        left = (width - panelWidth) / 2;
        top = (height - 202) / 2;
        // Use the tracked entity itself, with the player's resource packs and the correct trade equipment.
        if (minecraft.level != null && minecraft.player != null) {
            resident = minecraft.level.getEntitiesOfClass(DwarfResident.class,
                    minecraft.player.getBoundingBox().inflate(8), e -> e.getUUID().equals(citizen))
                    .stream().findFirst().orElse(null);
        }
        var action = availableAction();
        if (action != null) {
            String label;
            if (action == DwarfContractNetwork.Action.HIRE) label = confirming == action ? "确认支付并签约" : "签订契约";
            else label = confirming == action ? "确认解雇" : "解除契约";
            var primary = Button.builder(Component.literal(label), b -> act(action))
                    .bounds(left + panelWidth - 191, top + 173, 106, 20).build();
            primary.active = permitted(action);
            addRenderableWidget(primary);
        }
        addRenderableWidget(Button.builder(Component.literal(confirming == null ? "离开" : "取消"), b -> {
            if (confirming == null) onClose();
            else {
                confirming = null;
                rebuildWidgets();
            }
        }).bounds(left + panelWidth - 80, top + 173, 69, 20).build());
    }

    private DwarfContractNetwork.Action availableAction() {
        if (!view.getBoolean("Hired")) return DwarfContractNetwork.Action.HIRE;
        return view.getBoolean("Owner") ? DwarfContractNetwork.Action.DISMISS : null;
    }

    private boolean permitted(DwarfContractNetwork.Action action) {
        if (action == DwarfContractNetwork.Action.HIRE) return view.getLong("Balance") >= view.getInt("Price");
        return !view.getBoolean("Outstanding");
    }

    private void act(DwarfContractNetwork.Action action) {
        if (availableAction() != action || !permitted(action)) return;
        if (confirming != action) {
            confirming = action;
            rebuildWidgets();
            return;
        }
        DwarfContractNetwork.request(citizen, action);
        onClose();
    }

    @Override public void tick() {
        if (minecraft.player == null || resident == null || !resident.isAlive()
                || minecraft.player.distanceToSqr(resident) > 36) onClose();
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int right = left + panelWidth;
        int cut = left + portraitWidth;
        g.fill(left, top, right, top + 202, 0xff29282a);
        g.fillGradient(left + 1, top + 1, right - 1, top + 29, 0xff57403a, 0xff392e30);
        g.renderOutline(left, top, panelWidth, 202, LINE);
        g.fill(left + 1, top + 28, right - 1, top + 29, LINE);
        g.drawString(font, title, left + 12, top + 10, INK, false);
        String status = !view.getBoolean("Hired") ? "可签约" : view.getBoolean("Owner") ? "我的雇员" : "已受雇";
        g.drawString(font, status, right - 12 - font.width(status), top + 10, COPPER, false);

        g.fillGradient(left + 1, top + 29, cut, top + 146, 0xff252528, 0xff373131);
        g.fill(cut, top + 29, cut + 1, top + 146, LINE);
        int middle = (left + cut) / 2;
        int feet = top + 122;
        g.fill(middle - 23, feet, middle + 24, feet + 2, 0xff716059);
        if (resident != null) {
            g.enableScissor(left + 2, top + 30, cut - 1, feet + 2);
            try {
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, middle, feet, Math.min(44, portraitWidth / 2 - 4),
                        Mth.clamp(middle - mouseX, -35, 35), Mth.clamp(feet - 46 - mouseY, -20, 20), resident);
            } finally {
                g.disableScissor();
            }
        }
        String role = view.getString("Trade");
        for (DwarfTrade trade : DwarfTrade.values()) if (trade.id.equals(role)) role = trade.title;
        g.drawCenteredString(font, font.plainSubstrByWidth(role, portraitWidth - 10), middle, top + 131, MUTED);

        int x = cut + 11;
        String name = view.getString("Name");
        String suffix = " · " + role;
        if (name.endsWith(suffix)) name = name.substring(0, name.length() - suffix.length());
        g.drawString(font, font.plainSubstrByWidth(name, right - 11 - x), x, top + 39, INK, false);
        row(g, x, 59, "锻造天赋", view.getString("Talent"), COPPER);
        row(g, x, 75, "史诗及以上", view.getInt("Premium") + "%", INK);
        g.fill(x, top + 91, right - 12, top + 92, LINE);
        if (view.getBoolean("Revealed")) {
            String temper = view.getString("Temper");
            row(g, x, 101, "性格", temper, COPPER);
            row(g, x, 117, "代工速度", String.format(Locale.ROOT, "%.2f×", view.getDouble("Speed")), INK);
            String effect = switch (temper) {
                case "懒惰" -> "久作渐慢，最低 0.60×";
                case "上进" -> "熟能生巧，最高 1.60×";
                case "踏实" -> "始终保持 1.00×";
                case "古怪" -> "每单随机，快慢不定";
                default -> "";
            };
            g.drawString(font, font.plainSubstrByWidth(effect, right - 12 - x), x, top + 133, MUTED, false);
        } else {
            long worked = Math.max(0L, Math.min(view.getLong("Worked"), OBSERVATION_TICKS));
            int seconds = (int) (worked / 20);
            row(g, x, 102, "性格观察", String.format(Locale.ROOT, "%d:%02d / 3:00", seconds / 60, seconds % 60), MUTED);
            int bar = right - 12 - x;
            g.fill(x, top + 116, x + bar, top + 119, 0xff484046);
            g.fill(x, top + 116, x + (int) (bar * worked / OBSERVATION_TICKS), top + 119, COPPER);
            g.drawString(font, "累计代工三分钟后揭晓", x, top + 128, MUTED, false);
        }
        g.fill(left + 1, top + 146, right - 1, top + 147, LINE);
        String footer;
        if (!view.getBoolean("Hired")) {
            footer = "签约 " + COINS.format(view.getInt("Price")) + " 铜　·　钱袋 " + COINS.format(view.getLong("Balance")) + " 铜";
        } else if (confirming == DwarfContractNetwork.Action.DISMISS) footer = "解雇后工匠离开工坊，签约金不退。";
        else if (!view.getBoolean("Owner")) footer = "该工匠已与其他雇主签约。";
        else footer = view.getBoolean("Outstanding") ? "请先完成订单并领取所有成品，再解除契约。" : "持铁料下单，空手潜行右键查看契约。";
        g.drawString(font, font.plainSubstrByWidth(footer, panelWidth - 22), left + 11, top + 157, INK, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void row(GuiGraphics g, int x, int y, String label, String value, int color) {
        int right = left + panelWidth - 12;
        value = font.plainSubstrByWidth(value, Math.max(0, right - x - font.width(label) - 5));
        g.drawString(font, label, x, top + y, MUTED, false);
        g.drawString(font, value, right - font.width(value), top + y, color, false);
    }

    @Override public boolean isPauseScreen() { return false; }
}
