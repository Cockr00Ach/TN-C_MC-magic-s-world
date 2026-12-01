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
    private static final String GUIDE_TAG = "TncForgeGuide";
    private static final ResourceLocation[] RECIPES = {
            WarriorForgeContent.id("warrior_hearth"), WarriorForgeContent.id("warrior_anvil"),
            WarriorForgeContent.id("warrior_quench_bath"), WarriorForgeContent.id("warrior_forge_hammer"),
            WarriorForgeContent.id("warrior_sword_grip"), WarriorForgeContent.id("warrior_long_grip"),
            WarriorForgeContent.id("warrior_mace_grip")
    };

    private ForgeTeaching() {}

    public static void unlockRecipes(ServerPlayer player) {
        player.awardRecipesByKey(RECIPES);
    }

    public static void teach(ServerPlayer player, UUID teacher) {
        unlockRecipes(player);
        if (isGuide(player.getMainHandItem()) && !player.isShiftKeyDown()) {
            player.openItemGui(player.getMainHandItem(), InteractionHand.MAIN_HAND);
            return;
        }
        var lines = new ArrayList<String>();
        if (giveGuide(player)) {
            lines.add("我是布罗姆，在这里带你打第一把兵器。锻造手记交给你，右键书就能看完整流程和配方摆法。");
            lines.add("工具、柄件和三个工位的配方都已解锁。平时右键我问下一步，潜行右键我问柄件配方。");
        }
        BlockPos floor = IslandSmithy.floorCenter(player.serverLevel());
        if (player.isShiftKeyDown()) {
            lines.add(ForgeGuidePages.gripRecipe(ForgePattern.JIAN));
            lines.add(ForgeGuidePages.gripRecipe(ForgePattern.SPEAR));
            lines.add(ForgeGuidePages.gripRecipe(ForgePattern.MACE));
            lines.add("汉式铁剑配剑柄，偃月刀和红缨枪配长柄，四棱铁锏配锤柄。拿齐柄件再回百锻砧。");
        } else if (floor != null && player.serverLevel().getBlockEntity(floor.above()) instanceof WarriorForgeEntity anvil
                && anvil.hasStoredWork(player.getUUID())) {
            lines.add("你的工件还挂在百锻砧边。主手留空，右键铁砧领回来；砧上有人作业也能取。");
            lines.add("拿着那件坯子再问我，我接着教你下一道。");
        } else {
            lines.addAll(lesson(currentWork(player, floor)));
        }
        var script = new DialogueScript(WarriorForgeContent.id("dwarf_brom"), null, null,
                List.of(), null, List.of(), List.of(),
                lines.stream().map(line -> new DialogueScript.Line("锻造师傅 · 布罗姆", line)).toList());
        DialogueNetwork.openFor(player, script, teacher);
    }

    public static List<String> lesson(ForgeSession work) {
        if (work == null) {
            return List.of(
                    "第一把先做汉式铁剑。从零备齐铁锭七块、煤一块、木棍三根、皮革两张。三铁两棍做锤，剩下四铁一煤做剑坯。",
                    "剑柄在工作台竖排放皮革、木棍、皮革，一次出两个，备一个就够。锻造锤的摆法也在手记里。",
                    "面向铺子，左炉、中砧、右槽。潜行空手右键左炉，选到汉式铁剑；拿四块铁锭右键投入，煤放背包。");
        }
        return switch (work.stage) {
            case HEATING -> List.of(
                    "这件" + work.pattern.title + "还在烧坯。放进左炉后，空手右键鼓风，最多两次。",
                    "看炉上的火候，六百五十到八百五十之间空手右键夹出热坯；七百到八百最稳。",
                    "拿着热坯右键中间的百锻砧，再换锻造锤。");
            case SHAPING -> work.strokes >= 12 ? List.of(
                    "十二锤齐了。空手右键砧，取下定形坯，再拿着它右键右侧淬火槽。",
                    "槽里缺水就先用水桶右键添满。下水前拿锤潜行右键，姿态调到「" + work.pattern.poseName() + "」。")
                    : work.heat < 650 ? List.of(
                            "坯子凉了。空手从砧上取下，再持坯右键左炉回火。",
                            "夹出热坯放回砧上，已经打好的锤数会保留。")
                    : List.of(
                            "这件" + work.pattern.title + "还差" + (12 - work.strokes) + "锤，对准亮起的那一段打。",
                            "轻锤在亮区短按右键；重锤从青色刻度按住，到金色窗口松开。等余音回弹再落下一锤。",
                            "打满十二锤后，空手从砧上取下，送到右侧淬火槽。");
            case QUENCHING -> List.of(
                    "现在淬火。先持坯右键右槽；槽空时用水桶添液。",
                    "拿锻造锤，潜行右键槽把姿态调到「" + work.pattern.poseName() + "」，然后站直。",
                    "按住右键让坯尖入水，水纹收紧到提坯窗口就松手。淬好后空手取出，再回百锻砧装柄。");
            case ASSEMBLY -> List.of(
                    "淬火完成了，下一步装柄。" + ForgeGuidePages.gripRecipe(work.pattern),
                    "空手从水槽取出坯子，持坯右键百锻砧。主手换锻造锤，柄件放副手或背包。",
                    "站直，对准坯身中段，按住右键约一秒，到金色刻度松开。最后空手右键砧，领走" + work.pattern.title + "。");
            case READY -> List.of(
                    "这件" + work.pattern.title + "已经做好。主手留空，右键百锻砧取走成品。",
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
        return jobs.stream().max(Comparator.comparingInt(work -> work.stage.ordinal() * 13 + work.strokes)).orElse(null);
    }

    private static ForgeSession ownedWork(ItemStack item, UUID maker) {
        return item.hasTag() && item.getTag().hasUUID("Maker") && item.getTag().getUUID("Maker").equals(maker)
                ? ForgeJobData.from(item) : null;
    }

    private static boolean isGuide(ItemStack item) {
        return item.is(Items.WRITTEN_BOOK) && item.hasTag() && item.getTag().getBoolean(GUIDE_TAG);
    }

    private static boolean giveGuide(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (isGuide(player.getInventory().getItem(slot))) return false;
        }
        var book = new ItemStack(Items.WRITTEN_BOOK);
        var tag = book.getOrCreateTag();
        tag.putString("title", "布罗姆的锻造手记");
        tag.putString("author", "锻造师傅 · 布罗姆");
        tag.putBoolean(GUIDE_TAG, true);
        var pages = new ListTag();
        for (String text : ForgeGuidePages.pages()) {
            pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(text))));
        }
        tag.put("pages", pages);
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
            player.displayClientMessage(Component.literal("背包满了，锻造手记放在你脚边。"), true);
        }
        return true;
    }
}
