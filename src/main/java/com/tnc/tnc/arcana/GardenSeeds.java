package com.tnc.tnc.arcana;
import net.minecraft.world.item.*;
public final class GardenSeeds {
    public record Seed(String id,String product,int count,Item extra,int quantity,String block,String food,String detail){}
    public static final Seed[] ALL={
        new Seed("sun_cap","tnc:dawn_honey",1,Items.AIR,0,"dawn_disk","晨蜜","花盘向光。露天下首次命中回 2 血，冷却 12 秒"),
        new Seed("lamp_cap","tnc:farlight_fruit",1,Items.AIR,0,"wish_puff","远照果","蒲绒追光。命中使目标亮边 5 秒，冷却 6 秒"),
        new Seed("echo_cap","tnc:echo_bean_pod",1,Items.AIR,0,"echo_bean","回声豆","三荚依次鸣响。6 秒内第 3 次主手命中追加 3 伤后清零"),
        new Seed("frost_cap","tnc:frost_dew",1,Items.AIR,0,"frost_chime","霜露","霜珠沿帽沿垂落。被近击时令来源缓速 25% 持续 2 秒，冷却 8 秒"),
        new Seed("sprite_cap","tnc:star_rest_dew",1,Items.AIR,0,"star_rest","星憩露","三只花灵绕帽。每脱战 10 秒蓄一灵，最多 3，受伤后消耗一灵回 1 血，间隔 3 秒"),
        new Seed("thorn_coat","minecraft:sweet_berries",4,Items.AIR,0,"ladder_vine","甜浆果×4","肩藤卷成刺笼。受近击反 4 伤，冷却 3 秒。独立幼株，无母株功能"),
        new Seed("fern_coat","tnc:stone_pattern_leaf",1,Items.AIR,0,"stone_fern","岩纹叶","岩纹鳞叶扣合。站定 2 秒后下一次受击减 4，冷却 8 秒"),
        new Seed("mist_coat","tnc:mist_cotton_fiber",1,Items.AIR,0,"mist_cotton","雾棉","晨雾绒团遇雨蓬开。受箭伤减 3，淋雨时减 5，冷却 5 秒"),
        new Seed("sail_cloak","tnc:sail_fiber",1,Items.AIR,0,"wind_sail","帆纤维","折帆向后张开。连续疾跑 2 秒后移速加 8%，停跑清空"),
        new Seed("honey_coat","tnc:honey_powder",1,Items.AIR,0,"honey_cluster","蜜粉","蜂房绕腰。8 秒内主手命中 3 次，给自己 3 盾 5 秒，冷却 10 秒"),
        new Seed("binding_vine","tnc:vine_sinew",1,Items.AIR,0,"ladder_vine","藤筋","节梯藤梢。6 伤 / 1.2 秒 / 6 格，第 3 击缠 1 秒"),
        new Seed("jaw_flower","tnc:hearth_pepper_fruit",1,Items.ROTTEN_FLESH,2,"hearth_pepper","暖椒＋腐肉×2","椒瓣裂成红颚。9 伤 / 1.5 秒 / 3 格，第 3 口吸 2 血"),
        new Seed("gourd_maul","tnc:night_gourd",1,Items.PUMPKIN,1,"night_gourd_crop","夜窗瓠＋南瓜","葫身垂作重锤。14 伤 / 2 秒 / 3 格，蓄力 0.6 秒，击退 2 格"),
        new Seed("pod_shooter","tnc:rainproof_pod",1,Items.ARROW,4,"flight_pod","防雨荚壳＋箭×4","荚翼开合。5 伤 / 1 秒 / 16 格，发射种弹，每 4 发额外装填 1 秒"),
        new Seed("shade_blade","tnc:shadow_silk",1,Items.AIR,0,"shadow_cut","影绢","影纹沿刃绽开。6 伤 / 1 秒 / 3 格，从背后加 2 伤"),
        new Seed("gas_bloom","tnc:salt_ink",1,Items.SPIDER_EYE,1,"salt_ink","盐墨＋蜘蛛眼","黑囊吐雾。投至 7 格，半径 2.5，持续 4 秒，每秒 2 伤"),
        new Seed("mirror_lily","tnc:mirror_dew",1,Items.AIR,0,"mirror_lotus","镜露","莲瓣托起水镜。正面 1.5 秒抵一次直击至多 8，成功后还击 4"),
        new Seed("dew_crossbow","tnc:star_dew_fruit",1,Items.AIR,0,"star_dew","星露果","星果作弹。12 格射 3 枚各 3 伤，间隔 0.6 秒"),
        new Seed("sleep_bell","tnc:sleep_leaf",1,Items.AIR,0,"sleep_clock","静叶","合叶响铃。半径 4 格缓速 40% 持续 3 秒"),
        new Seed("dance_hook","tnc:dance_petal",1,Items.AIR,0,"dance_bell","舞瓣","舞瓣缠腕。牵近一敌 3 格并造成 5 伤，射程 8 格")
    };
}
