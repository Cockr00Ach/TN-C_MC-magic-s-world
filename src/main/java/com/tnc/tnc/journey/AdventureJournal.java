package com.tnc.tnc.journey;

import com.tnc.tnc.adventure.AdventureService;
import com.tnc.tnc.adventure.TownServices;
import com.tnc.tnc.skyacademy.AcademyLessons;
import com.tnc.tnc.skyacademy.AcademyRules;
import com.tnc.tnc.skyacademy.SkyAcademyWorld;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;

public final class AdventureJournal {
    private static final List<String> SITES = List.of("stargaze", "wind", "farm", "workshop");
    private static final List<String> PLACES = List.of("观星山", "听风鞍部", "露汀牧圃", "南门灯渠");

    private AdventureJournal() {}

    public static CompoundTag snapshot(ServerPlayer player) {
        var result = new CompoundTag();
        var profile = AdventureService.profile(player);
        var completed = AcademyLessons.completed(player);
        result.putBoolean("Registered", profile.registered());
        result.putInt("Rank", profile.rank());
        var warrior=com.tnc.tnc.warrior.TemperingData.get(player.server);
        result.putBoolean("WarriorEnrolled",warrior.enrolled(player.getUUID()));
        result.putInt("Tempering",warrior.points(player.getUUID()));
        result.putInt("WarriorRank",warrior.ascension(player.getUUID()));
        result.putInt("Level", profile.level());
        result.putInt("Reputation", profile.reputation());
        var commissions = new ListTag();
        var ledger = CommissionService.ledger(player);
        ledger.getAllKeys().stream()
                .filter(id -> ledger.getCompound(id).getBoolean("Active") || ledger.getCompound(id).contains("PaidAt", 4))
                .sorted(Comparator.<String, Boolean>comparing(id -> !ledger.getCompound(id).getBoolean("Active"))
                        .thenComparing(Comparator.comparingLong((String id) -> ledger.getCompound(id).getLong("PaidAt")).reversed())
                        .thenComparing(Comparator.naturalOrder()))
                .limit(35).forEach(id -> {
                    var record = ledger.getCompound(id);
                    var offer = CommissionCatalog.find(id);
                    var card = CommissionService.card(player, id, offer!=null&&offer.available(player)?offer:null,
                            record, System.currentTimeMillis() / 1000);
                    card.putBoolean("Archived", !record.getBoolean("Active"));
                    commissions.add(card);
                });
        result.put("Commissions", commissions);

        var lessons = new ListTag();
        for (int i = 0; i < SITES.size(); i++) {
            String site = SITES.get(i);
            var lesson = new CompoundTag();
            lesson.putString("Id", site);
            lesson.putString("Title", AcademyLessons.title(site));
            lesson.putString("Teacher", AcademyLessons.NAMES.get(site));
            lesson.putString("Place", PLACES.get(i));
            lesson.putString("Story", AcademyLessons.lesson(site));
            lesson.putBoolean("Done", (completed & AcademyRules.flag(site)) != 0);
            lesson.putBoolean("Available", AcademyRules.unlocked(completed, site));
            lessons.add(lesson);
        }
        result.put("Lessons", lessons);

        var titles = new ListTag();
        if ((completed & AcademyRules.NIGHT) != 0)
            title(titles, "云上第一眼", "探索 · 观星山", "与瑟兰看过云溪的夜空，并亲眼见到第一缕魔力。", "tnc:star_dew_fruit");
        if ((completed & AcademyRules.WIND) != 0)
            title(titles, "听风人", "研习 · 听风鞍部", "读懂同一阵风的来路，依次唤醒三只听风铃。", "minecraft:bell");
        if ((completed & AcademyRules.FARM) != 0)
            title(titles, "露汀共生者", "研习 · 露汀牧圃", "让魔植和跃泉蹄兽的两条产能线路都真正运转。", "tnc:dew_collector");
        if ((completed & AcademyRules.WORKSHOP) != 0)
            title(titles, "灯渠守望者", "研习 · 南门灯渠", "沿断流找到缺口，让南门灯渠的灯重新亮起。", "tnc:mana_lantern");
        if (profile.commissions() >= 1 || profile.hasMilestone("first_contract"))
            title(titles, "初执委书", "见闻 · 酒馆", "回酒馆交付自己的第一份委托。", "tnc:adventure_handbook");
        if (profile.commissions() >= 25)
            title(titles, "远行有信", "见闻 · 魔法协会", "在协会留下二十五份已交付的委托。", "tnc:silver_coin");
        if (profile.hasMilestone("home_bought"))
            title(titles, "云溪有归", "生活 · 云溪界", "在云溪买下自己的第一间房屋。", "tnc:homeward_lamp");
        result.put("Titles", titles);
        return result;
    }

    private static void title(ListTag list, String name, String place, String story, String icon) {
        var title = new CompoundTag();
        title.putString("Title", name);
        title.putString("Place", place);
        title.putString("Story", story);
        title.putString("Icon", icon);
        list.add(title);
    }

    static void locate(ServerPlayer player, String id) {
        if (id.equals("clear")) {
            CommissionTrail.clear(player,"");
            CommissionTrail.feedback(player,"已清除冒险手册路标。");
            return;
        }
        var island = SkyIslandWorlds.island(player.server);
        BlockPos pos;
        String label;
        if (id.equals("guild") || id.equals("board")) {
            pos = id.equals("guild") ? TownServices.servicePosition(island, "guild") : TownServices.board(island);
            label = id.equals("guild") ? "协会接待员 · 艾琳" : "酒馆 · 冒险委托栏";
        } else if (SITES.contains(id)) {
            if (!AcademyRules.unlocked(AcademyLessons.completed(player), id)) {
                CommissionTrail.feedback(player,"先完成上一项现场研习。");
                return;
            }
            pos = SkyAcademyWorld.at(player.server, id);
            label = AcademyLessons.NAMES.get(id);
        } else {
            var record = CommissionService.ledger(player).getCompound(id);
            var offer = CommissionCatalog.find(id);
            if (record.getBoolean("Active") && offer != null && offer.available(player) && CommissionRoutes.canLocate(offer))
                CommissionRoutes.locate(player, offer);
            else CommissionTrail.feedback(player,"这项委托当前没有可标记的目的地。");
            return;
        }
        if (pos == null) {
            CommissionTrail.feedback(player, "路标尚未记录。请先抵达云溪界。");
            return;
        }
        CommissionTrail.remember(player,id,island.dimension().location(),label,pos);
        CommissionTrail.feedback(player, player.serverLevel()==island ? "已标记「"+label+"」。合上手册即可查看指引。"
                : "已保存「"+label+"」，回云溪界后会显示。");
    }
}
