package com.tnc.tnc.warrior.client;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.ComboTracker;
import com.tnc.tnc.warrior.WarriorDodge;
import com.tnc.tnc.warrior.WarriorChain;
import com.tnc.tnc.warrior.WarriorCombos;
import com.tnc.tnc.warrior.WarriorSkill;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 武器技能槽 HUD。
 *
 * <p><b>位置照抄法术热键栏</b>：SpellEngine 的热键栏是 9 格 × 20×22，锚点
 * {@code BOTTOM + (-200, -11)}（见整合包 {@code config/spell_engine/hud_config.json}）。
 * 我们画在同一处、同样的格宽，所以拿武器时技能栏正好顶替法杖热键栏的位置 ——
 * 玩家的肌肉记忆不用换。拿法杖时这里不画（手上不是武器），两套栏不会同时出现。
 *
 * <p>槽位含义：0 = 原本"右键"那一格，1..8 = 数字键 2..9。连招是自动衔接的，
 * 所以格子只负责**展示**（顺序、冷却、是否解锁、属于哪条链），不需要玩家按键释放。
 */
@Mod.EventBusSubscriber(modid = TNMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WarriorComboHud {

    private static final int SLOT_W = 20;
    private static final int SLOT_H = 22;
    private static final int SLOTS = WarriorSkill.SLOTS_PER_PAGE;
    /** SpellEngine 热键栏的锚点偏移（BOTTOM：屏幕宽/2 + dx，屏幕高 + dy）。 */
    private static final int SPELL_BAR_DX = -200;
    private static final float HUD_Z = 75.0F;

    private static final int COLOR_BG = 0xFF18120C;
    private static final int COLOR_BORDER_DIM = 0x668A6A42;
    /** 三条链的强调色：突击=冷蓝、攻击=赤红、防御=青绿。 */
    private static final int COLOR_ASSAULT = 0xFF6FA8D8;
    private static final int COLOR_ATTACK = 0xFFD86F5A;
    private static final int COLOR_DEFENSE = 0xFF6FD8B0;
    private static final int COLOR_TEXT = 0xFFF2DFC4;
    private static final int COLOR_DIM = 0xFF8B8378;
    private static final int COLOR_MET = 0xFF9FE0B8;
    private static final int COLOR_NEXT = 0xFFFFD479;
    private static final int COLOR_FLASH = 0xFFFFE9A8;

    private WarriorComboHud() {
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || !TemperingClient.enrolled()) {
            return;
        }
        // 和"拿法杖才能施法"同一条：手上不是武器就不显示技能栏
        var family = WarriorComboClient.heldFamily();
        if (family == null) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int centerX = width / 2 + SPELL_BAR_DX;
        int rowWidth = SLOT_W * SLOTS;
        int x0 = centerX - rowWidth / 2;
        int y = height - SLOT_H;

        List<WarriorSkill> page = WarriorCombos.page(family, 0);
        int rank = WarriorComboClient.heldRank();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, HUD_Z);
        for (int i = 0; i < SLOTS; i++) {
            drawSlot(graphics, minecraft, page.get(i), i, x0 + i * SLOT_W, y, rank);
        }
        drawUltimateEnergy(graphics,minecraft,x0,y-38,rowWidth,rank);
        drawHint(graphics, minecraft, centerX, y - 50);
        drawDodge(graphics,minecraft,x0,y-69,rowWidth);
        graphics.pose().popPose();
    }

    private static void drawDodge(GuiGraphics g,Minecraft mc,int x,int y,int w){
        int free=WarriorComboClient.freeDodge(), cd=WarriorComboClient.dodgeCooldown();
        float ratio=free>0?free/(float)WarriorDodge.FREE:1f-cd/(float)WarriorDodge.COOLDOWN;
        int color=free>0?0xFFFFD16B:cd>0?0xFF88B2C2:0xFF83EDDF;
        String key=WarriorComboKeys.STEP.getTranslatedKeyMessage().getString();
        String status=free>0?"无限闪避":cd>0?"闪避冷却":"闪避就绪";
        int remaining=Math.max(free,cd);
        drawFitted(g,mc,key+" · "+status+(remaining>0?String.format(java.util.Locale.ROOT," %.1fs",Math.ceil(remaining/2.0)/10):""),x,y,w,color);
        g.fill(x,y+10,x+w,y+16,COLOR_BG);
        g.fill(x+1,y+11,x+1+Math.round((w-2)*ratio),y+15,color);
    }

    private static void drawUltimateEnergy(GuiGraphics graphics,Minecraft minecraft,int x,int y,int width,int rank) {
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(minecraft.player.getMainHandItem().getItem());
        if(id==null)return;
        var art=com.tnc.tnc.warrior.WarriorUltimates.forId(id.toString());
        int energy=WarriorComboClient.ultimateEnergy();
        boolean unlocked=com.tnc.tnc.warrior.WarriorWeaponRanks.allowsUltimate(rank,TemperingClient.points());
        int textColor=unlocked?COLOR_TEXT:COLOR_DIM;
        drawFitted(graphics,minecraft,art.name()+" · "+energy+"/7",x,y,width,textColor);
        drawFitted(graphics,minecraft,"奥义 "+WarriorComboClient.inputLabel(art.keys()),x,y+11,width,textColor);
        int gap=2;
        int cellWidth=(width-6*gap)/7;
        for(int i=0;i<7;i++) {
            int left=x+i*(cellWidth+gap);
            int top=y+23;
            boolean filled=i<energy;
            graphics.fill(left,top,left+cellWidth,top+8,COLOR_BG);
            int border=filled?(unlocked?COLOR_NEXT:0xFF8A7857):COLOR_BORDER_DIM;
            graphics.fill(left,top,left+cellWidth,top+1,border);
            graphics.fill(left,top+7,left+cellWidth,top+8,border);
            graphics.fill(left,top,left+1,top+8,border);
            graphics.fill(left+cellWidth-1,top,left+cellWidth,top+8,border);
            if(filled) {
                graphics.fill(left+2,top+2,left+cellWidth-2,top+6,unlocked?0xFFB9914F:0xFF6D6048);
                graphics.fill(left+2,top+2,left+cellWidth-2,top+3,unlocked?COLOR_FLASH:0xFF9D8B6A);
            }
        }
    }

    private static void drawFitted(GuiGraphics graphics,Minecraft minecraft,String text,int x,int y,int width,int color) {
        float scale=Math.min(1f,(float)width/Math.max(1,minecraft.font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x,y,0);
        graphics.pose().scale(scale,scale,1);
        graphics.drawString(minecraft.font,text,0,0,color,false);
        graphics.pose().popPose();
    }

    private static void drawSlot(GuiGraphics graphics, Minecraft minecraft, WarriorSkill skill, int slot, int x, int y, int rank) {
        skill=WarriorComboClient.heldVariant(skill);
        boolean unlocked = WarriorCombos.unlocked(skill, TemperingClient.progress(), rank);
        // 整格不透明：法术栏在"副手带使用动作"时仍可能露一格在正中，这里要盖住它
        graphics.fill(x, y, x + SLOT_W, y + SLOT_H, COLOR_BG);
        outline(graphics, x, y, unlocked && skill != null ? chainColor(skill.chain()) : COLOR_BORDER_DIM);
        if (skill == null) {
            return;
        }
        String role=com.tnc.tnc.warrior.WarriorUnifiedSlots.purpose(slot);
        graphics.pose().pushPose();
        graphics.pose().translate(x+SLOT_W/2f,y+2,0);
        float roleScale=Math.min(.5f,(SLOT_W-2f)/Math.max(1,minecraft.font.width(role)));
        graphics.pose().scale(roleScale,roleScale,1);
        graphics.drawString(minecraft.font,role,-minecraft.font.width(role)/2,0,unlocked?COLOR_TEXT:COLOR_DIM,false);
        graphics.pose().popPose();
        if (unlocked && WarriorComboClient.flashing(skill)) {
            graphics.fill(x + 1, y + 1, x + SLOT_W - 2, y + SLOT_H - 2, 0x55FFE9A8);
            outline(graphics, x, y, COLOR_FLASH);
        }
        int cooldown = unlocked ? WarriorComboClient.cooldown(skill) : 0;
        // 冷却时格子下半截被黑色遮罩盖住，序号与秒数不能叠在同一行
        if (cooldown <= 0) {
            String sequence = skill.slot()==1?"右键":skill.compactLabel();
            int color = unlocked ? COLOR_TEXT : COLOR_DIM;
            graphics.pose().pushPose();
            graphics.pose().translate(x + SLOT_W / 2.0F, y + 10.0F, 0.0F);
            graphics.pose().scale(.5F, .5F, 1.0F);
            graphics.drawString(minecraft.font, sequence, -minecraft.font.width(sequence) / 2, 0, color, false);
            graphics.pose().popPose();
        }

        if (!unlocked) {
            String text = WarriorCombos.requiredRank(skill) + "级";
            graphics.pose().pushPose();
            graphics.pose().translate(x + SLOT_W / 2.0F, y + 16.0F, 0.0F);
            graphics.pose().scale(.5F, .5F, 1.0F);
            graphics.drawString(minecraft.font, text, -minecraft.font.width(text) / 2, 0, COLOR_DIM, false);
            graphics.pose().popPose();
            return;
        }

        if (cooldown > 0) {
            int filled = (int) Math.ceil((SLOT_H - 9) * (double) Math.min(cooldown, skill.cooldownTicks())
                    / skill.cooldownTicks());
            graphics.fill(x + 1, y + SLOT_H - 1 - filled, x + SLOT_W - 2, y + SLOT_H - 1, 0xAA000000);
            String seconds = String.format(java.util.Locale.ROOT, "%.0f", cooldown / 20.0);
            graphics.pose().pushPose();
            graphics.pose().translate(x + SLOT_W / 2.0F, y + 10.0F, 0.0F);
            graphics.pose().scale(.5F, .5F, 1.0F);
            graphics.drawString(minecraft.font, seconds, -minecraft.font.width(seconds) / 2, 0, COLOR_TEXT, true);
            graphics.pose().popPose();
        }
    }

    /** 连招进度：正在接哪招、按对了哪几下、下一步按什么。 */
    private static void drawHint(GuiGraphics graphics, Minecraft minecraft, int centerX, int y) {
        ComboTracker.Progress progress = WarriorComboClient.progress();
        if (progress == null) {
            int rank = WarriorComboClient.heldRank();
            String hint = net.minecraft.network.chat.Component.translatable("tooltip.tnc.weapon.rank",rank).getString()
                    + " · " + net.minecraft.network.chat.Component.translatable("tooltip.tnc.weapon.combo_count",
                    com.tnc.tnc.warrior.WarriorWeaponRanks.comboCount(rank)).getString();
            graphics.drawString(minecraft.font, hint, centerX - minecraft.font.width(hint) / 2, y, COLOR_DIM, true);
            return;
        }
        String name = com.tnc.tnc.warrior.WarriorUnifiedSlots.purpose(progress.skill().slot()) + " · " + progress.skill().name();
        int length = progress.skill().length();
        int seqWidth = 0;
        for (int i = 0; i < length; i++) {
            seqWidth += minecraft.font.width(progress.skill().sequence().get(i).label()) + 2;
        }
        int total = minecraft.font.width(name) + 10 + seqWidth;
        int tx = centerX - total / 2;
        graphics.drawString(minecraft.font, name, tx, y, COLOR_TEXT, true);
        int sx = tx + minecraft.font.width(name) + 10;
        for (int i = 0; i < length; i++) {
            String letter = progress.skill().sequence().get(i).label()
                    + (progress.skill().holdAt(i) ? "+" : "");
            int color = i < progress.matchedCount() ? COLOR_MET
                    : i == progress.matchedCount() ? COLOR_NEXT : COLOR_DIM;
            graphics.drawString(minecraft.font, letter, sx, y, color, true);
            sx += minecraft.font.width(letter) + 2;
        }
        if (progress.nextHold() || progress.waitingForHold()) {
            String hold = "按住";
            graphics.drawString(minecraft.font, hold, sx + 2, y, COLOR_NEXT, true);
        }
    }

    /** 三条链的边框色：一眼能看出这格是突击/攻击/防御。 */
    private static int chainColor(WarriorChain chain) {
        return switch (chain) {
            case ASSAULT -> COLOR_ASSAULT;
            case ATTACK -> COLOR_ATTACK;
            case DEFENSE -> COLOR_DEFENSE;
            case EVADE -> COLOR_ASSAULT;
        };
    }

    private static void outline(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x, y, x + SLOT_W - 1, y + 1, color);
        graphics.fill(x, y + SLOT_H - 2, x + SLOT_W - 1, y + SLOT_H - 1, color);
        graphics.fill(x, y, x + 1, y + SLOT_H - 1, color);
        graphics.fill(x + SLOT_W - 2, y, x + SLOT_W - 1, y + SLOT_H - 1, color);
    }
}
