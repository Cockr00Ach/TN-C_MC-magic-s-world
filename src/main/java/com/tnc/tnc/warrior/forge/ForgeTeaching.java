package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.dialogue.DialogueNetwork;
import com.tnc.tnc.dialogue.DialogueScript;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The teacher reads real workpieces and shares the vanilla recipe book and written book. */
public final class ForgeTeaching {
    private static final int GUIDE_EDITION = 6;
    private static final String GUIDE_TAG = "TncForgeGuide";
    private static final ResourceLocation[] RECIPES = {
            WarriorForgeContent.id("warrior_hearth"), WarriorForgeContent.id("warrior_anvil"),
            WarriorForgeContent.id("warrior_quench_bath"), WarriorForgeContent.id("warrior_forge_hammer"),
            WarriorForgeContent.id("warrior_sword_grip"), WarriorForgeContent.id("warrior_long_grip"),
            WarriorForgeContent.id("warrior_mace_grip"), WarriorForgeContent.id("forge_bellows"),
            WarriorForgeContent.id("forge_assembly_stand"), WarriorForgeContent.id("fine_forge_hammer")
    };

    private ForgeTeaching() {}

    public static void unlockRecipes(ServerPlayer player) {
        player.awardRecipesByKey(RECIPES);
    }

    public static void teach(ServerPlayer player, UUID teacher) {
        for (int i=0;i<player.getInventory().getContainerSize();i++) {
            var book=player.getInventory().getItem(i);
            if (isGuide(book) && book.getOrCreateTag().getInt("ForgeEdition") < GUIDE_EDITION) writePages(book);
        }
        if (isGuide(player.getMainHandItem()) && !player.isShiftKeyDown()) {
            player.openItemGui(player.getMainHandItem(), InteractionHand.MAIN_HAND);
            return;
        }
        var lines = new ArrayList<String>();
        giveGuide(player);
        BlockPos floor = IslandSmithy.floorCenter(player.serverLevel());
        if (player.isShiftKeyDown()) {
            var work = currentWork(player, floor);
            if (work != null) {
                lines.add(work.title() + "用这个柄。工作台任意两格各放一份。");
                lines.add(ForgeGuidePages.gripRecipe(work.pattern));
            } else {
                lines.add("工作台任意两格各放一份，合成一个柄。");
                lines.add(String.join("；", ForgeGuidePages.gripRecipe(ForgePattern.JIAN),
                        ForgeGuidePages.gripRecipe(ForgePattern.SPEAR), ForgeGuidePages.gripRecipe(ForgePattern.MACE)));
            }
        } else if (floor != null && player.serverLevel().getBlockEntity(floor.above()) instanceof WarriorForgeEntity anvil
                && anvil.hasStoredWork(player.getUUID())) {
            lines.add("你的工件还挂在百锻砧边。主手留空，右键铁砧领回来；砧上有人作业也能取。");
            lines.add("拿着那件坯子再问我，我接着教你下一道。");
        } else {
            var work = currentWork(player, floor);
            if (work != null && work.stage == ForgeSession.Stage.SHAPING && work.strokes < work.limit()
                    && (work.handForged || work.heat >= 650) && !hasHammer(player)) {
                player.awardRecipesByKey(new ResourceLocation[]{WarriorForgeContent.id("warrior_forge_hammer")});
                lines.add("热坯放上中砧。去工作台配方书搜「锻造锤」：三块铁锭、两根木棍。拿着锤再回来。");
            } else {
                lines.addAll(lesson(work));
            }
        }
        var script = new DialogueScript(WarriorForgeContent.id("dwarf_brom"), null, null,
                List.of(), null, List.of(), List.of(),
                lines.stream().map(line -> new DialogueScript.Line("锻造师傅 · 布罗姆", line)).toList());
        DialogueNetwork.openFor(player, script, teacher);
    }

    private static boolean hasHammer(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof ForgeHammerItem) return true;
        }
        return false;
    }

    public static List<String> lesson(ForgeSession work) {
        if (work == null) {
            return List.of("先打一把汉式铁剑。拿4块铁锭右键左边的赤膛炉，放进去就开始烧。炉上若是别的兵器，先空手潜行右键空炉，搜「汉式铁剑」。");
        }
        if (work.handForged) return switch (work.stage) {
            case HEATING -> work.reheatingForQuench
                    ? List.of("这是回炉的淬火坯。空手夹出后直接送水槽。之前的锤纹和火候都保留。",
                            "想留原附魔，就把取出的坯带去装柄。")
                    : List.of("三百度以内游标几乎不动。先右键炉旁风箱，过三百度就会突然加速。随时能取坯，游标对准右侧亮芯时空手右键炉口，火候分最高。");
            case SHAPING -> List.of(work.strokes == work.limit() ? "看立起来的坯身和覆盖率。空手取坯，再持坯放入淬火槽。"
                    : "瞄准坯身较厚处，持锤按住右键，金带松手。还差"+(work.limit()-work.strokes)+"锤；去找下一处厚边。");
            case QUENCHING -> List.of("水槽缺水先添水。潜行持锤右键调到「"+work.pattern.poseName()+"」。站直按住入水，约四秒到亮芯松手，得两至三项附魔。兵器适用的先抽，余位由淬火附魔补齐。");
            case ASSEMBLY -> List.of(work.title() + "要做柄了。工作台随便两格：" + ForgeGuidePages.gripRecipe(work.pattern) + "。",
                    "空手从槽取坯。先持柄右键装配座，再把坯插上去。",
                    "想重抽淬火附魔，就先拿这坯回炉，空手取出再送槽。成功出水才会换上新附魔。");
            case READY -> List.of("空手取走成品，成品说明里有你的锻造记录。");
        };
        return switch (work.stage) {
            case HEATING -> List.of(
                    "这件" + work.title() + "还在烧坯。放进左炉后，空手右键鼓风，最多两次。",
                    "看炉上的火候，六百五十到八百五十之间空手右键夹出热坯；七百到八百最稳。",
                    "拿着热坯右键中间的百锻砧，再换锻造锤。");
            case SHAPING -> work.strokes >= 12 ? List.of(
                    "十二锤齐了。空手右键砧，取下定形坯，再拿着它右键右侧淬火槽。",
                    "槽里缺水就先用水桶右键添满。下水前拿锤潜行右键，姿态调到「" + work.pattern.poseName() + "」。")
                    : work.heat < 650 ? List.of(
                            "坯子凉了。空手从砧上取下，再持坯右键左炉回火。",
                            "夹出热坯放回砧上，已经打好的锤数会保留。")
                    : List.of(
                            "这件" + work.title() + "还差" + (12 - work.strokes) + "锤，对准亮起的那一段打。",
                            "轻锤在亮区短按右键；重锤从青色刻度按住，到金色窗口松开。等余音回弹再落下一锤。",
                            "打满十二锤后，空手从砧上取下，送到右侧淬火槽。");
            case QUENCHING -> List.of(
                    "现在淬火。先持坯右键右槽；槽空时用水桶添液。",
                    "拿锻造锤，潜行右键槽把姿态调到「" + work.pattern.poseName() + "」，然后站直。",
                    "按住右键让坯尖入水，水纹收紧到提坯窗口就松手。淬好后空手取出，再到最终装配座插柄。");
            case ASSEMBLY -> List.of("工作台任选两格：" + ForgeGuidePages.gripRecipe(work.pattern) + "。",
                    "先持柄右键最终装配座，再把淬好的坯插进去。");
            case READY -> List.of(
                    "这件" + work.title() + "已经做好。主手留空，右键百锻砧取走成品。",
                    "想再打一把就从左炉开新坯。三种柄件配方随时在手记里翻，也可以潜行右键问我。");
        };
    }

    private static ForgeSession currentWork(ServerPlayer player, BlockPos floor) {
        var held = ownedWork(player.getMainHandItem(), player.getUUID());
        if (held != null) return held;
        var jobs = new ArrayList<ForgeSession>();
        for (ItemStack item : player.getInventory().items) {
            var work = ownedWork(item, player.getUUID());
            if (work != null) jobs.add(work);
        }
        var offhand = ownedWork(player.getOffhandItem(), player.getUUID());
        if (offhand != null) jobs.add(offhand);
        if (floor != null) {
            for (BlockPos pos : List.of(floor.offset(-3, 1, -1), floor.above(), floor.offset(3, 1, -1))) {
                if (player.serverLevel().getBlockEntity(pos) instanceof WarriorForgeEntity station
                        && player.getUUID().equals(station.owner) && station.session != null) jobs.add(station.session);
            }
        }
        return jobs.stream().max(Comparator.comparing((ForgeSession job) -> job.stage).thenComparingInt(job -> job.strokes)).orElse(null);
    }

    private static ForgeSession ownedWork(ItemStack item, UUID maker) {
        return item.hasTag() && item.getTag().hasUUID("Maker") && item.getTag().getUUID("Maker").equals(maker)
                ? ForgeJobData.from(item) : null;
    }

    private static boolean isGuide(ItemStack item) {
        return item.is(Items.WRITTEN_BOOK) && item.hasTag() && item.getTag().getBoolean(GUIDE_TAG);
    }

    private static void giveGuide(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (isGuide(player.getInventory().getItem(slot))) return;
        }
        var book = new ItemStack(Items.WRITTEN_BOOK);
        var tag = book.getOrCreateTag();
        tag.putString("title", "布罗姆的锻造手记");
        tag.putString("author", "锻造师傅 · 布罗姆");
        tag.putBoolean(GUIDE_TAG, true);
        writePages(book);
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
            player.displayClientMessage(Component.literal("背包满了，锻造手记放在你脚边。"), true);
        }
    }

    private static void writePages(ItemStack book) {
        var tag=book.getOrCreateTag(); tag.putInt("ForgeEdition",GUIDE_EDITION);
        var pages = new ListTag();
        for (String text : ForgeGuidePages.pages()) {
            pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(text))));
        }
        tag.put("pages", pages);
    }
}
