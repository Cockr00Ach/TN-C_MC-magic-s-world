package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.warrior.forge.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class WarriorForgeClient {
    private static final int STEEL = 0xff92a4a0, INK = 0xff252c2b, TEXT = 0xfff1ebd8;
    private static final int BRASS = 0xffe4b462, AQUA = 0xff8bc8c3, WARNING = 0xffffac72;
    private static final WeakHashMap<WarriorForgeEntity, HammerStroke> STROKES = new WeakHashMap<>();

    private static net.minecraft.resources.ResourceLocation personalDesign = WarriorForgeContent.id("yue_bronze_jian");
    static ForgeMaterial personalMaterial = ForgeMaterial.SPIRIT;

    @SubscribeEvent
    public static void hideAnvilWireframe(net.minecraftforge.client.event.RenderHighlightEvent.Block event) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getBlockState(event.getTarget().getBlockPos()).is(WarriorForgeContent.ANVIL)) {
            event.setCanceled(true);
        }
    }

    public static void updatePreferences(net.minecraft.resources.ResourceLocation design, ForgeMaterial material) {
        personalDesign = design;
        personalMaterial = material;
    }

    private static WarriorForgeEntity focused(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.player.isSpectator()
                || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        return mc.level.getBlockEntity(hit.getBlockPos()) instanceof WarriorForgeEntity be ? be : null;
    }

    private static boolean otherMaker(WarriorForgeEntity be, Minecraft mc) {
        return be.owner != null && !be.owner.equals(mc.player.getUUID());
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        var be = focused(mc);
        if (be == null || be.session == null || otherMaker(be, mc)
                || !(mc.player.getMainHandItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem)) return;
        boolean bath = be.kind() == WarriorForgeBlock.Kind.BATH;
        boolean assembling = be.kind() == WarriorForgeBlock.Kind.ANVIL && be.session.stage == ForgeSession.Stage.ASSEMBLY;
        int gripSlot = assembling ? be.gripSlot(mc.player) : -1;
        if (assembling && gripSlot < 0) return;
        boolean hammering = be.session.stage == ForgeSession.Stage.SHAPING && be.session.strokes < be.session.limit();
        float partial = event.getPartialTick();
        double now = mc.level.getGameTime() + (double) partial;
        var stroke = STROKES.get(be);
        boolean finishing = be.session.stage == ForgeSession.Stage.SHAPING && be.lastImpact >= 0
                && (now - be.lastImpact < 10 || stroke != null && now - stroke.started < 8);
        if (!(bath || be.kind() == WarriorForgeBlock.Kind.ANVIL && (assembling || hammering || finishing))) return;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        var side = mc.player.getMainArm();
        var p = event.getPoseStack();
        var buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        int ticks = ForgeClientClock.held(be);
        float hold = mc.player.isUsingItem() && (mc.player.getUseItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem) ? ticks + partial : 0;
        if (bath) {
            float dip = ease(hold / 30);
            float liftAge = (mc.level.getGameTime() - be.lastLift) + partial;
            if (hold == 0 && be.lastLift >= 0 && liftAge >= 0 && liftAge < 18)
                dip = ForgeBathMotion.immersion(be.liftTicks) * (1 - ease(liftAge / 18));
            bathingHands(mc, p, buffers, light, side, dip);
            return;
        }

        float charge = 0, impact = 0, rebound = 0;
        if (!assembling) {
            if (stroke == null) {
                stroke = new HammerStroke();
                STROKES.put(be, stroke);
            }
            stroke.update(be, hold, now);
            charge = stroke.charge;
            impact = stroke.travel;
            rebound = stroke.rebound;
        }
        float sign = side == HumanoidArm.RIGHT ? 1 : -1;
        // Both the arm and tool start at the grip; neither can drift during the swing.
        // Keep the head in frame on the upswing. At full travel the centre of the
        // steel poll (tools/build_forge_hammers.py) lands on the aim ray.
        float wrX = Mth.lerp(impact, .34f + charge * .01f, .24736f);
        float wrY = Mth.lerp(impact, -.37f + charge * .20f, -.08103f) + rebound * .025f;
        float wrZ = Mth.lerp(impact, -.94f + charge * .05f, -1.02f);
        float seat = 0, press = 0;
        if (assembling) {
            float age = be.holding ? hold : 0;
            seat = ease(age / ForgeSession.ASSEMBLY_MIN_TICKS);
            press = ease((age - ForgeSession.ASSEMBLY_MIN_TICKS)
                    / (ForgeSession.ASSEMBLY_IDEAL_TICKS - ForgeSession.ASSEMBLY_MIN_TICKS));
            wrX = .34f - seat * .05f - press * .09f;
            wrY = -.24f + seat * .045f - press * .12f;
            wrZ = -.81f - seat * .09f - press * .09f;
        }
        p.pushPose();
        p.translate(sign * wrX, wrY, wrZ);
        armAtGrip(mc, p, buffers, light, side, assembling ? -64 - seat * 7 + press * 4 : -65 + charge * 15 - impact * 8);
        float yaw = 24 + 24 * (assembling ? seat : impact) - 13 * charge;
        p.mulPose(Axis.YP.rotationDegrees(-sign * yaw));
        p.mulPose(Axis.XP.rotationDegrees(assembling ? -22 + seat * 9 - press * 19 : -18 + charge * 21 - impact * 17 + rebound * 8));
        p.mulPose(Axis.ZP.rotationDegrees(sign * (assembling ? 24 : 21 + impact * 81 - charge * 4 - rebound * 5)));
        // Use the broad face, not the opposite cross-peen, for either main hand.
        if (side == HumanoidArm.LEFT) p.mulPose(Axis.YP.rotationDegrees(180));
        p.scale(.75f, .75f, .75f);
        // Both OBJ grips are at (12.5, 8.5, 16) in the model's 32-unit space.
        p.translate(.109375, .234375, 0);
        mc.getItemRenderer().renderStatic(mc.player.getMainHandItem(), ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, p, buffers, mc.level, mc.player.getId());
        p.popPose();

        p.pushPose();
        if (assembling) {
            // The free hand seats the real handle against the tang before the hammer presses it home.
            p.translate(-sign * (.27f - seat * .10f), -.34f + seat * .06f - press * .025f,
                    -.76f - seat * .12f - press * .07f);
            armAtGrip(mc, p, buffers, light, side.getOpposite(), -64 - seat * 8);
            p.mulPose(Axis.YP.rotationDegrees(-sign * 20));
            p.mulPose(Axis.ZP.rotationDegrees(-sign * (44 - seat * 8)));
            p.scale(.43f, .43f, .43f);
            p.translate(0, .19, 0);
            mc.getItemRenderer().renderStatic(mc.player.getInventory().getItem(gripSlot), ItemDisplayContext.NONE,
                    light, OverlayTexture.NO_OVERLAY, p, buffers, mc.level, mc.player.getId());
        } else {
            p.translate(-sign * .34, -.35 - impact * .025, -.86);
            armAtGrip(mc, p, buffers, light, side.getOpposite(), -69);
            p.mulPose(Axis.YP.rotationDegrees(-sign * 22));
            tongs(p, buffers, light, false);
        }
        p.popPose();
    }

    /** One motion per accepted strike. A release with no acknowledgement simply lowers the held hammer. */
    private static final class HammerStroke {
        private long lastImpact = -1000;
        private double started = Double.NEGATIVE_INFINITY;
        private double lastHeld = Double.NEGATIVE_INFINITY;
        private float lastCharge, releaseCharge, charge, travel, rebound;

        private void update(WarriorForgeEntity be, float held, double now) {
            int threshold = be.session.heavyThresholdTicks();
            if (be.lastImpact != lastImpact) {
                lastImpact = be.lastImpact;
                started = Double.NEGATIVE_INFINITY;
                if (lastImpact >= 0 && now - lastImpact < 10 && now - lastImpact > -2) {
                    // Timestamp the first displayed frame: network delay must not skip the downward arc.
                    started = now;
                    long duration = lastImpact - be.lastHoldStart;
                    float lightCharge = be.lastHoldStart >= 0 && duration >= 0
                            ? ease((float) Math.min(duration, threshold - 1) / threshold) : lastCharge;
                    releaseCharge = be.impactHeavy ? 1 : lightCharge;
                    lastHeld = Double.NEGATIVE_INFINITY;
                }
            }
            if (held > 0) {
                lastHeld = now;
                lastCharge = ease(held / threshold);
            }
            charge = lastCharge * (1 - ease((float) (now - lastHeld - 2) / 3));
            travel = 0;
            rebound = 0;
            float age = (float) (now - started);
            float fall = be.impactHeavy ? 1.45f : 1.15f;
            float dwell = be.impactHeavy ? .65f : .38f;
            float recovery = be.impactHeavy ? 5.3f : 3.6f;
            if (age >= 0 && age < fall) {
                float progress = age / fall;
                travel = progress * progress;
                charge = releaseCharge * (1 - travel);
            } else if (age >= fall && age < fall + dwell + recovery) {
                float back = ease((age - fall - dwell) / recovery);
                travel = 1 - back;
                charge *= back;
                rebound = 4 * back * (1 - back);
            }
        }
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** PlayerRenderer applies the vanilla shoulder pivot. Locate the far end of the original skin arm at the grip. */
    private static void armAtGrip(Minecraft mc, PoseStack p, MultiBufferSource buffers, int light, HumanoidArm side, float pitch) {
        if (mc.player.isInvisible()) return;
        float sign = side == HumanoidArm.RIGHT ? 1 : -1;
        p.pushPose();
        p.mulPose(Axis.YP.rotationDegrees(sign * 23));
        p.mulPose(Axis.XP.rotationDegrees(pitch));
        p.translate(sign * 6 / 16f, -10.5f / 16, 0);
        var renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(mc.player);
        if (side == HumanoidArm.RIGHT) renderer.renderRightHand(p, buffers, light, mc.player);
        else renderer.renderLeftHand(p, buffers, light, mc.player);
        p.popPose();
    }

    private static void bathingHands(Minecraft mc, PoseStack p, MultiBufferSource buffers, int light, HumanoidArm side, float dip) {
        float sign = side == HumanoidArm.RIGHT ? 1 : -1;
        p.pushPose();
        p.translate(sign * .09, -.25 - dip * .085, -.80 - dip * .12);
        p.mulPose(Axis.XP.rotationDegrees(-4 - dip * 15));
        for (var gripSide : HumanoidArm.values()) {
            float handSign = gripSide == HumanoidArm.RIGHT ? 1 : -1;
            p.pushPose();
            p.translate(handSign * .105, 0, gripSide == side ? .018 : .048);
            armAtGrip(mc, p, buffers, light, gripSide, -68);
            p.popPose();
        }
        tongs(p, buffers, light, true);
        p.popPose();
    }

    /** Two irons cross at a copper pin, with angled jaws beyond it and dark grips near the wrist. */
    private static void tongs(PoseStack p, MultiBufferSource b, int light, boolean wide) {
        p.pushPose();
        p.translate(0, 0, -.35);
        for (int side = -1; side <= 1; side += 2) {
            p.pushPose();
            p.mulPose(Axis.YP.rotationDegrees(side * (wide ? 17 : 8)));
            ForgeGeometry.box(p, b, light, -.014f, side * .010f, -.19f, .028f, .028f, .68f, 0xff596367);
            ForgeGeometry.box(p, b, light, -.019f, side * .010f - .004f, .26f, .038f, .038f, .20f, 0xff5e4436);
            p.translate(0, 0, -.19);
            p.mulPose(Axis.YP.rotationDegrees(-side * (wide ? 32 : 17)));
            ForgeGeometry.box(p, b, light, -.019f, side * .010f - .003f, -.11f, .038f, .034f, .12f, 0xffaab3af);
            p.popPose();
        }
        ForgeGeometry.box(p, b, light, -.021f, -.018f, -.023f, .042f, .064f, .046f, 0xffb68b55);
        p.popPose();
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null) return;
        var be = focused(mc);
        if (be == null) return;
        var s = be.session;
        boolean foreign = otherMaker(be, mc);
        int stored = be.storedWorkCount();
        boolean assembling = !foreign && s != null && be.kind() == WarriorForgeBlock.Kind.ANVIL
                && s.stage == ForgeSession.Stage.ASSEMBLY;
        int gripSlot = assembling ? be.gripSlot(mc.player) : -1;
        int sw = event.getWindow().getGuiScaledWidth(), sh = event.getWindow().getGuiScaledHeight();
        boolean live = !foreign && s != null && switch (be.kind()) {
            case BELLOWS, PRESS -> false;
            case HEARTH -> s.stage == ForgeSession.Stage.HEATING;
            case ANVIL -> assembling && gripSlot >= 0 && (mc.player.getMainHandItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem)
                    || s.stage == ForgeSession.Stage.SHAPING && (s.handForged || s.heat >= 650) && s.strokes < s.limit();
            case BATH -> be.water > 0 && (!s.quenched || ForgeClientClock.held(be) > 0);
        };
        boolean showPearl = live && be.kind() == WarriorForgeBlock.Kind.HEARTH;
        int height = showPearl ? 87 : live ? 63 : 44;
        int width = Math.min(sw - 12, live ? 238 : 218);
        if (width < 64) return;
        int x = (sw - width) / 2, y = sh - 80 - height;
        if (y < sh / 2 + 14) y = 9;
        int accent = be.kind() == WarriorForgeBlock.Kind.BATH ? AQUA : BRASS;
        var g = event.getGuiGraphics();
        frame(g, x, y, width, height, accent);
        int left = x + 9, right = x + width - 9, top = y + 5;
        int limit = s == null ? ForgeSession.STANDARD_STRIKES : s.handForged && s.strokes == 0 && mc.player.getMainHandItem().is(WarriorForgeContent.FINE_HAMMER) ? ForgeSession.FINE_STRIKES : s.limit();
        if (showPearl) {
            int slotY = y + 64;
            g.fill(left,slotY,left+19,slotY+19,s.canInfuse()?BRASS:STEEL);
            g.fill(left+1,slotY+1,left+18,slotY+18,0xff151924);
            if (s.spirit != null) g.renderItem(new net.minecraft.world.item.ItemStack(s.spirit.pearl),left+2,slotY+2);
            else if (s.canInfuse()) g.drawString(mc.font,"+",left+7,slotY+6,BRASS,false);
            String status = s.spirit != null ? "已融入 · "+s.spirit.title+"  1/1"
                    : s.canInfuse() ? "初火低于"+ForgeSession.FULL_RED+"°持珠右键" : "已封槽 · 不可补珠";
            text(g,"特殊材料  "+status,left+24,right,slotY+5,s.spirit!=null?AQUA:TEXT);
        }
        String station = switch (be.kind()) { case HEARTH -> "赤膛炉"; case ANVIL -> "百锻砧"; case BATH -> "淬锋槽"; case BELLOWS -> "鼓风箱"; case PRESS -> "最终装配座"; };
        String work = s == null ? station : s.title() + "  /  " + s.material.title;
        String phase = foreign ? "工位使用中" : s == null ? (stored > 0 ? "寄存 " + stored + " 件" : "待开工") : switch (be.kind()) {
            case BELLOWS, PRESS -> station;
            case HEARTH -> s.stage == ForgeSession.Stage.HEATING ? "烧坯" : "复热";
            case BATH -> "淬火  " + be.water + "/10";
            case ANVIL -> switch (s.stage) {
                case SHAPING -> s.strokes < s.limit() ? "第 " + (s.strokes + 1) + " / " + limit + " 锤" : "定形";
                case READY -> "成品";
                default -> "装柄";
            };
        };
        int statusX = right - mc.font.width(phase);
        text(g, work, left, statusX - 5, top, TEXT);
        text(g, phase, statusX, right, top, accent);
        g.fill(left, y + 16, right, y + 17, 0xff49504a);
        String use = mc.options.keyUse.getTranslatedKeyMessage().getString();
        String sneak = mc.options.keyShift.getTranslatedKeyMessage().getString();

        if (stored > 0 && (foreign || s == null)) {
            hints(g, left, right, y, "空手" + use + "取回自己的寄存件",
                    foreign ? "砧面有人作业 · 寄存 " + stored + " 件" : "持坯" + use + "放上砧面");
        } else if (foreign) {
            String next = be.kind() == WarriorForgeBlock.Kind.HEARTH ? sneak + " + 空手" + use + " 选自己的下一张图样"
                    : be.isPublicAnvil() ? "制作者离开约一分钟后，工件自动寄存" : "取走工件后，这里可以再次开工";
            hints(g, left, right, y, "工件由原制作者保管", next);
        } else if (s == null) {
            switch (be.kind()) {
                case HEARTH -> {
                    var design = ForgeWeaponCatalog.find(personalDesign);
                    if(design!=null && !ForgeDesignScreen.known(design)){
                        hints(g,left,right,y,"尚未研习 · ???",com.tnc.tnc.warrior.forge.ForgeBlueprints.hint(design.rank()));
                        break;
                    }
                    ForgePattern selected = design == null ? ForgePattern.JIAN : design.pattern();
                    String name = design == null ? selected.title : design.title().getString();
                    boolean spirit = mc.player.getMainHandItem().is(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id("spirit_iron")));
                    boolean gold = spirit && personalMaterial == ForgeMaterial.RADIANT;
                    String cost = (spirit ? "灵纹铁 " : "铁锭 ") + selected.iron + (gold ? " + 曜纹金 2" : "");
                    hints(g, left, right, y, name + "  /  持" + cost + (design == null ? "" : design.extraCost()) + "，" + use + "投炉",
                            spirit ? sneak + " + " + use + " 切换灵导 / 曜纹" : sneak + " + 空手" + use + " 打开武器名单");
                }
                case BELLOWS -> {
                    var furnace=be.adjacentHearth();
                    hints(g,left,right,y,use+"压风箱 · 超过300°游标立刻加速",
                            furnace==null || furnace.session==null ? "先在相邻炉口投料" : "炉温 "+furnace.session.heat+"° · 回炉口对亮芯夹坯");
                }
                case PRESS -> {
                    var held = mc.player.getMainHandItem();
                    var billet = held.is(WarriorForgeContent.BILLET) ? ForgeJobData.from(held) : null;
                    if (!be.work.isEmpty()) {
                        hints(g, left, right, y, "持淬好的坯子" + use + "插入", "已夹好" + be.work.getHoverName().getString());
                    } else if (billet != null && billet.stage == ForgeSession.Stage.ASSEMBLY) {
                        hints(g, left, right, y, "先做这把兵器的柄，持柄" + use + "放入", ForgeGuidePages.gripRecipe(billet.pattern));
                    } else {
                        hints(g, left, right, y, "持柄" + use + "夹好，再插入淬好的坯子", "带淬好的坯子来可查看所需的柄");
                    }
                }
                case ANVIL -> hints(g, left, right, y, "将热坯放上砧面", "持坯" + use + "放下，再换锻造锤");
                case BATH -> hints(g, left, right, y, be.water == 0 ? "用水桶添满淬液" : "持定形坯" + use + "放入",
                        "槽液  " + be.water + " / 10");
            }
        } else if (be.kind() == WarriorForgeBlock.Kind.HEARTH) {
            if (s.stage != ForgeSession.Stage.HEATING) {
                hints(g, left, right, y, "复热完成，空手" + use + "夹出", "送回百锻砧，接着第 " + Math.min(limit, s.strokes + 1) + " 锤");
            } else {
                if (s.handForged) {
                    String cue = s.reheatingForQuench ? "空手右键夹出 · 送回水槽重淬"
                            : s.heat <= ForgeSession.FIRE_BREAKPOINT ? "右键炉旁风箱 · 超过300°游标立刻加速" : "看右侧亮芯 · 游标重合时空手右键炉口";
                    text(g,cue,left,right,y+21,TEXT);
                    float cursor = s.fireCursor(ForgeClientClock.offset(be,event.getPartialTick()));
                    float target = ForgeSession.FIRE_TARGET;
                    precisionRail(g,left,right,y+36,cursor,target-ForgeSession.FIRE_FINE_HALF,target+ForgeSession.FIRE_FINE_HALF,
                            target-ForgeSession.FIRE_PRECISE_HALF,target+ForgeSession.FIRE_PRECISE_HALF);
                    String tip = s.reheatingForQuench ? "保留原火候分" : s.heat <= ForgeSession.FIRE_BREAKPOINT ? "低温游标近乎静止 · 随时可取坯" : "炉温越高越快 · 对得越准分越高";
                    text(g,"炉温 "+s.heat+"° · "+tip,left,right,y+50,STEEL);
                    return;
                }
                String cue = s.heat < 650 ? (s.pumps < 2 ? "空手" + use + "压风箱" : "风箱已压足，等待升温")
                        : s.heat < 700 ? "可夹出，等到金带火候更好" : s.heat > 800 ? "火候过旺，空手" + use + "夹出" : "火候正好，空手" + use + "夹出";
                text(g, cue, left, right, y + 21, s.heat > 850 ? WARNING : TEXT);
                rail(g, left, right, y + 36, s.heat / 1000f, .70f, .80f, BRASS);
                text(g, "火候  " + s.heat + " / 1000", left, right, y + 50, STEEL);
            }
        } else if (be.kind() == WarriorForgeBlock.Kind.BATH) {
            bathGuide(g, be, left, right, y, use, sneak);
        } else if (s.stage == ForgeSession.Stage.READY) {
            hints(g, left, right, y, s.quality().title + " · 装柄 " + Math.round(s.assemblyScore) + " 分", "空手" + use + "领取");
        } else if (s.stage == ForgeSession.Stage.ASSEMBLY) {
            assemblyGuide(g, mc, be, gripSlot, left, right, y, use);
        } else if (s.handForged && s.strokes == s.limit()) {
            hints(g,left,right,y,"覆盖 "+Math.round(s.shapeScore)+"% · 末锤 +"+s.lastBonus,"空手右键取下，移至淬锋槽");
        } else if (!s.handForged && s.strokes == 12) {
            int repair = -1;
            for (int i = 0; i < s.deviation.length; i++)
                if (s.deviation[i] > 0 && (repair < 0 || s.deviation[i] > s.deviation[repair])) repair = i;
            hints(g, left, right, y, "定形完成，空手" + use + "取去淬火",
                    repair < 0 || s.corrections >= 2 ? "下一工位 · 淬锋槽" : "可修「" + s.pattern.zoneName(repair) + "」 · " + sneak + " + 持锤" + use);
        } else if (!s.handForged && s.heat < 650) {
            hints(g, left, right, y, "坯温过低，空手" + use + "取回", "放入赤膛炉复热，再继续锻打");
        } else {
            strikeGuide(g, mc, be, left, right, y, event.getPartialTick(), use);
        }
    }

    private static void strikeGuide(GuiGraphics g, Minecraft mc, WarriorForgeEntity be, int left, int right,
                                    int y, float partial, String use) {
        ForgeSession s = be.session;
        if (s.handForged) {
            int held=ForgeClientClock.held(be), ideal=s.heavyThresholdTicks();
            text(g,s.strokes+1==s.limit()?"最后一锤 · 对准厚处，金带松手":"瞄准较厚的坯身 · 按住右键，金带松手",left,right,y+21,TEXT);
            rail(g,left,right,y+36,held/(ideal*2f),(ideal-2)/(ideal*2f),(ideal+2)/(ideal*2f),BRASS);
            text(g,"覆盖 "+Math.round(s.shapeScore)+"% · 剩余 "+((s.strokes==0 && mc.player.getMainHandItem().is(WarriorForgeContent.FINE_HAMMER)?ForgeSession.FINE_STRIKES:s.limit())-s.strokes)+" 锤",left,right,y+50,STEEL);
            return;
        }
        int target = s.pattern.zone(s.strokes), held = ForgeClientClock.held(be);
        var hit = (BlockHitResult) mc.hitResult;
        int aim = s.pattern.zoneAt(WarriorForgeBlock.localX(be.getBlockState(), be.getBlockPos(), hit.getLocation()), s.profileStep());
        boolean heavy = s.pattern.heavy(s.strokes), charged = held >= s.heavyThresholdTicks();
        boolean timedHeavy = heavy && s.strokes > 0;
        float cursor = ForgeClientClock.cursor(be, partial);
        float tolerance = s.rhythmToleranceTicks() / 56f;
        // Starting here puts a just-charged hammer in the centre of the scoring band.
        int liftTick = 28 - s.heavyThresholdTicks();
        float liftAt = liftTick / 56f;
        boolean liftNow = timedHeavy && held == 0 && Math.abs(cursor * 56 - liftTick) <= s.rhythmToleranceTicks();
        boolean hasHammer = (mc.player.getMainHandItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem);
        boolean beat = ForgeClientClock.ready(be, partial);
        boolean release = hasHammer && aim == target && charged == heavy && beat;
        String cue;
        if (!hasHammer) cue = "换锻造锤";
        else if (aim != target) cue = "瞄准 " + s.pattern.zoneName(target);
        else if (!heavy && charged) cue = "力度过重，下锤改为短按";
        else if (timedHeavy && held == 0) cue = liftNow ? "现在按住" + use : "青刻按住，金带松开";
        else if (heavy && !charged) cue = held == 0 ? "按住" + use + "抬锤" : "继续蓄力";
        else if (beat) cue = heavy || held > 0 ? "现在松开" : "现在轻敲";
        else cue = heavy ? "保持力度，等到金带" : "进入金带时短按" + use;
        String targetName = (heavy ? "重锤" : "轻敲") + " · " + s.pattern.zoneName(target);
        int valueX = right - mc.font.width(targetName);
        text(g, cue, left, valueX - 5, y + 21, release ? BRASS : hasHammer && aim == target && liftNow ? AQUA : TEXT);
        text(g, targetName, valueX, right, y + 21, STEEL);
        if (s.strokes == 0) {
            // The first stroke has no timing penalty. Show the actual force threshold instead of a stationary cursor.
            rail(g, left, right, y + 36, held / (s.heavyThresholdTicks() * 1.5f), 2f / 3, 1, BRASS);
        } else {
            rail(g, left, right, y + 36, cursor, .5f - tolerance, .5f + tolerance, BRASS);
            if (timedHeavy) {
                int span = right - left - 1;
                int start = left + Math.round(span * (liftAt - tolerance));
                int end = left + Math.round(span * (liftAt + tolerance));
                int notch = left + Math.round(span * liftAt);
                // A recessed underline and raised centre tooth distinguish the lift from the solid impact band.
                int edge = held > 0 ? STEEL : AQUA;
                g.fill(start, y + 44, end + 1, y + 46, edge);
                g.fill(notch - 2, y + 42, notch + 3, y + 44, edge);
                g.fill(notch, y + 40, notch + 1, y + 42, edge);
            }
        }
        int cellsX = left + Math.min(62, (right - left) / 3), span = right - cellsX;
        String readout = charged ? "重锤已足" : held > 0 || heavy ? "锤力" : "轻敲";
        text(g, readout, left, cellsX - 5, y + 49, charged ? (heavy ? BRASS : WARNING) : STEEL);
        int gaugeEnd = cellsX - 6;
        if (gaugeEnd > left) {
            g.fill(left, y + 58, gaugeEnd, y + 60, 0xff444c49);
            int fill = Math.round((gaugeEnd - left) * Mth.clamp((float) held / s.heavyThresholdTicks(), 0, 1));
            if (fill > 0) g.fill(left, y + 58, left + fill, y + 60, charged ? (heavy ? BRASS : WARNING) : AQUA);
        }
        // Project the anvil's local X axis onto camera-right so the chips agree with the actual blade.
        var direction = be.getBlockState().getValue(WarriorForgeBlock.FACING).getClockWise();
        double yaw = Math.toRadians(mc.gameRenderer.getMainCamera().getYRot());
        boolean reverse = direction.getStepX() * Math.cos(yaw) + direction.getStepZ() * Math.sin(yaw) > 0;
        for (int i = 0; i < 3; i++) {
            int zone = reverse ? 2 - i : i, x = cellsX + i * span / 3, end = cellsX + (i + 1) * span / 3 - 1;
            g.fill(x, y + 49, end, y + 60, zone == target ? 0xff50452d : 0xff303837);
            if (zone == aim) g.fill(x, y + 58, end, y + 60, AQUA);
            text(g, s.pattern.zoneName(zone), x + 3, end - 2, y + 50, zone == target ? BRASS : STEEL);
        }
    }

    private static void assemblyGuide(GuiGraphics g, Minecraft mc, WarriorForgeEntity be, int gripSlot,
                                      int left, int right, int y, String use) {
        String grip = be.grip().getDescription().getString();
        if (gripSlot < 0) {
            hints(g, left, right, y, "缺少" + grip + " ×1", "副手持柄，或将柄件放在背包中");
            return;
        }
        if (!(mc.player.getMainHandItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem)) {
            hints(g, left, right, y, "主手换锻造锤", grip + "已备好，瞄准工件中段");
            return;
        }
        int zone = -1;
        if (mc.player.pick(5, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(be.getBlockPos())) {
            double localX = WarriorForgeBlock.localX(be.getBlockState(), be.getBlockPos(), hit.getLocation());
            zone = be.session.pattern.zoneAt(localX, be.session.profileStep());
        }
        int held = be.holding ? ForgeClientClock.held(be) : 0;
        int min = ForgeSession.ASSEMBLY_MIN_TICKS, best = ForgeSession.ASSEMBLY_IDEAL_TICKS, max = ForgeSession.ASSEMBLY_MAX_TICKS;
        String cue;
        if (held > max) cue = "压合超时，松开重试";
        else if (zone < 0) cue = "瞄准砧上的工件";
        else if (held == 0) cue = mc.player.isShiftKeyDown() ? "松开潜行，再按住压柄" : "按住" + use + "压柄";
        else if (held < min) cue = "继续压，柄还没咬合";
        else if (held < best) cue = "柄已咬合，等金刻松开";
        else if (held == best) cue = "正中金刻，现在松开";
        else cue = "已过金刻，松开仍可装柄";
        text(g, cue, left, right, y + 21, held > max ? WARNING : held == best && zone == 1 ? BRASS : TEXT);
        float ideal = (float) best / max;
        rail(g, left, right, y + 36, (float) held / max, ideal, ideal, BRASS);
        int first = left + Math.round((right - left - 1) * ((float) min / max));
        int mark = left + Math.round((right - left - 1) * ideal);
        g.fill(first, y + 44, right, y + 46, 0xff667469);
        g.fill(mark - 2, y + 44, mark + 3, y + 46, BRASS);
        String time = held == 0 ? "最佳 " + best + " 刻" : held + " 刻";
        int timeX = right - mc.font.width(time);
        String alignment = zone < 0 ? "未对到工件" : zone == 1 ? "中段已对正" : "偏位 · 装柄分低";
        text(g, alignment, left, timeX - 4, y + 50, zone == 1 ? AQUA : WARNING);
        text(g, time, timeX, right, y + 50, STEEL);
    }

    private static void bathGuide(GuiGraphics g, WarriorForgeEntity be, int left, int right, int y, String use, String sneak) {
        var s = be.session;
        int held = ForgeClientClock.held(be);
        if (be.water == 0 && !s.quenched) {
            hints(g, left, right, y, "槽液已用尽，先空手取出工件", "用水桶添液，再放回工件");
        } else if (s.handForged && s.quenched) {
            hints(g,left,right,y,"淬成 "+s.enchantCount+" 项附魔 · 空手取坯","装柄收工，或回炉取坯再淬一次");
        } else if (s.quenched && held == 0) {
            hints(g, left, right, y, "出水完成，空手" + use + "取去装柄", "也可持锤按住重新淬火");
        } else {
            int low = 80 - s.quenchToleranceTicks(), high = 80 + s.quenchToleranceTicks();
            String cue;
            if (held == 0) cue = be.pose == s.pattern.pose() ? "持锤按住" + use + "入水" : "入水前，切换为「" + s.pattern.poseName() + "」";
            else if (held < low) cue = "保持入水，等待水纹收束";
            else if (held <= high) cue = "水纹收束，现在松开提起";
            else cue = "已过收束点，松开提起";
            text(g, cue, left, right, y + 21, s.quenchReady(held) ? AQUA : TEXT);
            precisionRail(g,left,right,y+36,held/120f,low/120f,high/120f,78/120f,82/120f);
            text(g, ForgePattern.values()[be.pose].poseName() + "  /  " + sneak + " + 持锤" + use + "切换", left, right, y + 50, STEEL);
        }
    }

    private static void precisionRail(GuiGraphics g,int left,int right,int y,float cursor,float lo,float hi,float innerLo,float innerHi) {
        rail(g,left,right,y,cursor,lo,hi,BRASS);
        g.fill(left,y+3,left+Math.round((right-left-1)*lo),y+5,0xffb6bab8);
        g.fill(left+Math.round((right-left-1)*hi)+1,y+3,right,y+5,0xffb6bab8);
        int span=right-left-1;
        g.fill(left+Math.round(span*innerLo),y+2,left+Math.round(span*innerHi)+1,y+6,0xffffefab);
        int pos=left+Math.round(span*Mth.clamp(cursor,0,1));
        g.fill(pos,y-2,pos+1,y+9,TEXT);
    }

    private static void hints(GuiGraphics g, int left, int right, int y, String cue, String detail) {
        text(g, cue, left, right, y + 20, TEXT);
        text(g, detail, left, right, y + 32, STEEL);
    }

    private static void text(GuiGraphics g, String message, int left, int right, int y, int color) {
        var font = Minecraft.getInstance().font;
        int width = right - left;
        if (width <= 0) return;
        if (font.width(message) > width) {
            if (width < font.width("…")) return;
            message = font.plainSubstrByWidth(message, width - font.width("…")) + "…";
        }
        g.drawString(font, message, left, y, color, false);
    }

    private static void frame(GuiGraphics g, int x, int y, int width, int height, int accent) {
        g.fill(x + 2, y, x + width - 2, y + height, 0xfa181e1f);
        g.fill(x, y + 2, x + width, y + height - 2, 0xf31c2223);
        g.fill(x + 2, y, x + width - 2, y + 1, 0xff7d8982);
        g.fill(x, y + 2, x + 2, y + height - 2, 0xff514e43);
        g.fill(x + 1, y + 5, x + 3, y + 14, accent);
        g.fill(x + width - 3, y + height - 12, x + width - 1, y + height - 4, 0xff655e4f);
    }

    private static void rail(GuiGraphics g, int left, int right, int y, float cursor, float low, float high, int accent) {
        int span = right - left - 1;
        int a = left + Math.round(span * low), b = left + Math.round(span * high);
        int pos = left + Math.round(span * Mth.clamp(cursor, 0, 1));
        g.fill(left - 1, y - 1, right + 1, y + 9, 0xff5d655e);
        g.fill(left, y, right, y + 8, INK);
        for (int i = 1; i < 16; i++) {
            int tick = left + span * i / 16;
            g.fill(tick, y + (i % 4 == 0 ? 3 : 6), tick + 1, y + 8, 0xff68716b);
        }
        g.fill(a, y + 1, b + 1, y + 7, accent);
        g.fill(a, y - 1, a + 1, y + 8, accent);
        g.fill(b, y - 1, b + 1, y + 8, accent);
        g.fill(pos - 1, y - 2, pos + 2, y + 10, 0xff191b18);
        g.fill(pos, y - 2, pos + 1, y + 9, TEXT);
        g.fill(pos - 2, y - 3, pos + 3, y - 1, TEXT);
    }

    @Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(WarriorForgeContent.ENTITY, WarriorForgeRenderer::new);
        }
    }
}
