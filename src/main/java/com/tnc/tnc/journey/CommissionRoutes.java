package com.tnc.tnc.journey;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;

final class CommissionRoutes {
    record Site(String dimension, String structure, boolean tag, String landmark) {}
    private static final String WORLD="minecraft:overworld", NETHER="minecraft:the_nether";
    private static final String TWILIGHT="twilightforest:twilight_forest", AETHER="aether:the_aether";
    private static final Map<String,Site> SITES=Map.ofEntries(
        site("overgrown_colossus",WORLD,"legendary_monsters:mossy_temple","覆苔神庙"),
        site("dune_sentinel",WORLD,"legendary_monsters:ruined_pyramid","残破金字塔"),
        site("frostbitten_golem",WORLD,"legendary_monsters:frostbitten_temple","霜冻神庙"),
        site("ancient_guardian",WORLD,"legendary_monsters:ancient_stronghold","荒古要塞"),
        site("cloud_golem",WORLD,"legendary_monsters:cloudy_temple","云端神庙"),
        site("warped_fungussus",NETHER,"legendary_monsters:warped_fungussus_nest","诡异菌巢"),
        site("lava_eater",NETHER,"legendary_monsters:lava_eater_spawn","噬焰蜥栖地"),
        site("skeletosaurus",NETHER,"legendary_monsters:skeletosaurus_nest","骸骨巨龙巢"),
        site("withered_abomination",NETHER,"legendary_monsters:soul_fortress_remains","灵魂要塞遗迹"),
        site("posessed_paladin",WORLD,"legendary_monsters:collapsed_kingdom","陷落王国"),
        site("endersent","minecraft:the_end","legendary_monsters:ancient_tower_remains","古塔残迹"),
        site("shulker_mimic","minecraft:the_end","legendary_monsters:shulker_tower","潜影塔"),
        site("the_obliterator","minecraft:the_end","legendary_monsters:space_station","空间站"),
        site("underworld_knight",NETHER,"block_factorys_bosses:underworld_arena","冥界竞技场"),
        site("draugr_boss",WORLD,"soulsweapons:champions_graves","英雄墓地"),
        site("accursed_lord_boss",NETHER,"soulsweapons:decaying_kingdom","腐朽王国"),
        site("chaos_spawner",WORLD,"dungeonnowloading:labyrinth","地下迷宫"),
        site("obtain_combustion_cell",WORLD,"dungeonnowloading:temple_of_duality","双生神殿"),
        site("obtain_catalyzed_redstone",WORLD,"dungeonnowloading:temple_of_duality","双生神殿"),
        site("big_witch","jerotesvillage:second_round_world","jerotesvillage:witch_residence","巫婆居所"),
        site("sediment_lord","jerotesvillage:second_round_world","jerotesvillage:sediment_catacombs","沉降墓穴"),
        site("gorgon",WORLD,"iceandfire:gorgon_temple","蛇发女妖神庙"),
        site("illusioner",WORLD,"minecraft:mansion","林地府邸"),
        site("celestial_jellyfish","minecraft:the_end","minecraft:end_highlands","末地高地（虫洞搜索区）"),
        site("azazel",WORLD,"netherman:maze","教团迷宫"), site("azazel_chariot",NETHER,"netherman:mansion_nether","下界教团宅邸"),
        site("yazz_twisted",WORLD,"tnc:sealed_echo_vault"), site("ender_warden_awakening",WORLD,"minecraft:ancient_city"),
        site("amethyst_crab",WORLD,"cataclysm:amethyst_nest"),
        site("clawdian",WORLD,"cataclysm:acropolis","暖海上空的大卫城"),
        site("ender_guardian","minecraft:the_end","cataclysm:ruined_citadel"),
        site("ignis",NETHER,"cataclysm:burning_arena"), site("leviathan",WORLD,"cataclysm:sunken_city"),
        site("maledictus",WORLD,"cataclysm:frosted_prison"), site("monstrosity",NETHER,"cataclysm:soul_black_smith"),
        site("remnant",WORLD,"cataclysm:cursed_pyramid"), site("scylla",WORLD,"cataclysm:acropolis","暖海上空的大卫城"),
        site("lich",TWILIGHT,"twilightforest:lich_tower"),site("hydra",TWILIGHT,"twilightforest:hydra_lair"),
        site("minoshroom",TWILIGHT,"twilightforest:labyrinth"),site("knight_phantom",TWILIGHT,"twilightforest:knight_stronghold"),
        site("ur_ghast",TWILIGHT,"twilightforest:dark_tower"),site("alpha_yeti",TWILIGHT,"twilightforest:yeti_cave"),
        site("snow_queen",TWILIGHT,"twilightforest:aurora_palace"),site("twilight_ruler",TWILIGHT,"twilightforest:final_castle"),
        site("hadean_enforcer",NETHER,"hadean_breathe:hadean_arena","幽焰竞技场"),
        site("hadean_arena_visit",NETHER,"hadean_breathe:hadean_arena","幽焰竞技场"),
        site("hadean_guardian",NETHER,"hadean_breathe:hadean_arena","幽焰竞技场"),
        site("ogre_king",WORLD,"kingsandmonsters:ogre_kings_fort","食人魔王堡"),
        site("ogre_audience",WORLD,"kingsandmonsters:ogre_kings_fort","食人魔王堡"),
        site("ogre_favor",WORLD,"kingsandmonsters:ogre_outpost_plains","平原食人魔哨站"),
        site("ogre_tribute",WORLD,"kingsandmonsters:ogre_outpost_plains","平原食人魔哨站"),
        site("bog_iron",WORLD,"kingsandmonsters:ogre_kings_quarry"),
        site("faith_recovery",WORLD,"netherman:maze"),
        site("dwarfs_tyranny_trade",WORLD,"dwarfs_tyranny:village","外地矮人盟镇"),
        site("dwarfs_tyranny_reputation",WORLD,"dwarfs_tyranny:village","外地矮人盟镇"),
        site("dwarfs_tyranny_kings_gem",WORLD,"dwarfs_tyranny:village","外地矮人盟镇"),
        site("cave_tablet_notes",WORLD,"alexscaves:underground_cabin"),
        site("cave_translate",WORLD,"alexscaves:underground_cabin"),
        site("slider",AETHER,"aether:bronze_dungeon"),
        site("sun_spirit",AETHER,"aether:gold_dungeon"),
        site("valkyrie_queen",AETHER,"aether:silver_dungeon"),
        site("brass_storm",AETHER,"deep_aether:brass_dungeon"),
        site("aerwhale_king",AETHER,"lost_aether_content:platinum_dungeon"),
        site("frostmaw",WORLD,"mowziesmobs:frostmaw_spawn"),site("umvuthi",WORLD,"mowziesmobs:umvuthana_grove"),
        site("stone_lancer",WORLD,"tnc:stonecrest_fortress"),
        site("goety_final_terminal","minecraft:the_end","goety:final_terminal"),
        site("archie_obsidian",NETHER,"ec_ad:obsidiceratops"),
        site("draugr_overlord",WORLD,"mebahelcreaturesdraugr:draugr_crypt","尸鬼墓穴"),
        site("frost_yeti",WORLD,"block_factorys_bosses:yeti_hideout","雪怪藏身处"),
        site("infernal_dragon",WORLD,"block_factorys_bosses:dragon_tower","炼狱飞龙塔"),
        site("kraken",WORLD,"block_factorys_bosses:kraken_ship","深海巨怪船"),
        site("sandworm",WORLD,"block_factorys_bosses:sandworm_nest","沙虫巢穴"),
        site("tunnel_gore",WORLD,"skarrier_mobs:tunnel_gore_lair_x","骸骨巢道"),
        site("eeeab_realmwarden",WORLD,"eeeabsmobs:coreforge_ruins","核心熔炉遗迹"),
        site("eeeab_corpse_warlock",NETHER,"eeeabsmobs:bloody_altar","血腥祭坛"),
        dungeon("desert_survey","desert","黄沙遗庭"),
        dungeon("crypt_survey","crypt","锁钟地牢"),
        dungeon("tide_survey","tide","沉潮回廊"),
        dungeon("astral_survey","astral","星眠幻庭"),
        dungeon("mirror_final","astral","星眠幻庭")
    );
    private static final Map<ServerPlayer,Long> NEXT_LOCATE=new WeakHashMap<>();

    private static Map.Entry<String,Site> site(String key,String dimension,String structure){
        return site(key,dimension,structure,"");
    }
    private static Map.Entry<String,Site> site(String key,String dimension,String structure,String landmark){
        return Map.entry(key,new Site(dimension,structure,false,landmark));
    }
    private static Map.Entry<String,Site> dungeon(String key,String theme,String landmark){
        return Map.entry(key,new Site(WORLD,"tnc:dungeon/"+theme,true,landmark));
    }
    private static Site siteFor(CommissionCatalog.Offer offer){
        if (offer.id().startsWith("tnc:")) {
            var known=SITES.get(offer.id().substring(4));
            if(known!=null)return known;
        }
        return offer.kind().equals("structure")||biomeRoute(offer) ? new Site(WORLD,offer.target(),false,"") : null;
    }
    static boolean canLocate(CommissionCatalog.Offer offer){return siteFor(offer)!=null;}
    static String destination(CommissionCatalog.Offer offer){
        var site=siteFor(offer);
        if(site==null)return "";
        String dimension=switch(site.dimension()){
            case WORLD -> "主世界";
            case NETHER -> "下界";
            case TWILIGHT -> "暮色森林";
            case AETHER -> "天境";
            case "minecraft:the_end" -> "末地";
            case "jerotesvillage:second_round_world" -> "二轮世界";
            default -> site.dimension();
        };
        return site.landmark().isBlank()?dimension:dimension+" · "+site.landmark();
    }
    private static boolean biomeRoute(CommissionCatalog.Offer offer){
        if(offer.id().equals("tnc:celestial_jellyfish"))return true;
        return (offer.kind().equals("biome")||offer.kind().equals("ride"))
                &&offer.target().startsWith("biomeswevegone:");
    }
    static void locate(ServerPlayer player, CommissionCatalog.Offer offer){
        Site site=siteFor(offer);
        if(site==null)return;
        var dimension=ResourceLocation.parse(site.dimension());
        ServerLevel level=player.server.getLevel(ResourceKey.create(Registries.DIMENSION,dimension));
        String label = site.landmark().isBlank()?offer.title():site.landmark();
        if(level==null){
            CommissionTrail.feedback(player,"当前世界尚未开放「"+destination(offer)+"」。");
            return;
        }
        if(player.serverLevel()!=level){
            CommissionTrail.remember(player,offer.id(),dimension,label,null);
            CommissionTrail.feedback(player,"已记下「"+destination(offer)+"」。抵达该维度后可用手册定位。");
            return;
        }
        long now=player.server.overworld().getGameTime();
        if(NEXT_LOCATE.getOrDefault(player,0L)>now){CommissionTrail.feedback(player,"正在冷却，稍等几秒再定位。");return;}
        NEXT_LOCATE.put(player,now+100);
        var id=ResourceLocation.parse(site.structure());
        if(biomeRoute(offer)){
            var biomeKey=ResourceKey.create(Registries.BIOME,id);
            var match=level.findClosestBiome3d(holder->holder.is(biomeKey),player.blockPosition(),1024,32,64);
            if(match==null){
                CommissionTrail.feedback(player,"附近尚未探到这片地貌。沿地势前行一段后再试。");
            }else{
                waypoint(player,offer,dimension,match.getFirst(),label+" · 地貌");
            }
            return;
        }
        var registry=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var tag=TagKey.create(Registries.STRUCTURE,id);
        BlockPos found=site.tag()?level.findNearestMapStructure(tag,player.blockPosition(),32,false):
                registry.getHolder(ResourceKey.create(Registries.STRUCTURE,id))
                    .map(holder->level.getChunkSource().getGenerator().findNearestMapStructure(
                            level,net.minecraft.core.HolderSet.direct(holder),player.blockPosition(),32,false))
                    .map(com.mojang.datafixers.util.Pair::getFirst).orElse(null);
        if(found==null){CommissionTrail.feedback(player,"附近暂未发现该入口。换一片区域搜寻，或按委托行程前往。");return;}
        waypoint(player,offer,dimension,found,label+" · 入口");
    }
    private static void waypoint(ServerPlayer player,CommissionCatalog.Offer offer,ResourceLocation dimension,BlockPos found,String label){
        CommissionTrail.remember(player,offer.id(),dimension,label,found);
        CommissionTrail.feedback(player,"已标记「"+label+"」 "+found.toShortString()+"，合上手册即可查看。");
    }
}
