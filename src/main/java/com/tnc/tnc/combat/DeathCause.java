package com.tnc.tnc.combat;

import com.tnc.tnc.magic.Element;
import static com.tnc.tnc.combat.DeathQuip.*;

/** Only use evidence from the fatal hit. For example, a nearby creeper is not proof of a creeper kill. */
final class DeathCause {
    private DeathCause() {}

    static DeathQuip choose(String damage, String killer, String direct, Element school,
                            boolean pushed, boolean climbing, boolean quake) {
        if (quake) return QUAKE;
        if (damage.equals("minecraft:fall")) {
            if (direct.equals("minecraft:ender_pearl")) return PEARL;
            return pushed ? PUSH_FALL : climbing ? CLIMB : FALL;
        }
        if (damage.equals("minecraft:out_of_world")) return pushed ? PUSH_VOID : VOID;
        if (damage.equals("tnc:static_echo")) return ECHO;

        DeathQuip boss = switch (killer) {
            case "tnc:volcanic_tortoise" -> TORTOISE;
            case "tnc:flame_titan", "tnc:flame_titan_fireball" -> TITAN;
            case "tnc:wind_general" -> WIND_GENERAL;
            case "tnc:stone_lancer" -> LANCER;
            case "tnc:ink_celestial_dragon" -> INK_DRAGON;
            case "tnc:bronze_puppet" -> PUPPET;
            default -> null;
        };
        if (boss != null) return boss;

        DeathQuip projectile = switch (direct) {
            case "minecraft:tnt", "minecraft:tnt_minecart" -> TNT;
            case "minecraft:firework_rocket" -> FIREWORKS;
            case "minecraft:trident" -> TRIDENT;
            case "minecraft:wither_skull" -> WITHER_SKULL;
            case "minecraft:evoker_fangs" -> FANGS;
            case "minecraft:potion" -> POTION;
            case "tnc:flame_titan_fireball" -> TITAN;
            default -> null;
        };
        if (projectile != null) return projectile;
        if (killer.equals("minecraft:ender_dragon") && direct.equals("minecraft:area_effect_cloud")) return BREATH;
        if (killer.equals("minecraft:ghast") && direct.equals("minecraft:fireball")) return GHAST;
        if (killer.equals("minecraft:guardian") || killer.equals("minecraft:elder_guardian")) {
            if (damage.equals("minecraft:indirect_magic") || damage.equals("minecraft:magic")) return GUARDIAN;
        }
        return switch (damage) {
            case "minecraft:fly_into_wall" -> WALL;
            case "minecraft:in_wall" -> SUFFOCATE;
            case "minecraft:falling_anvil" -> ANVIL;
            case "minecraft:falling_block" -> FALLING_BLOCK;
            case "minecraft:falling_stalactite" -> STALACTITE;
            case "minecraft:stalagmite" -> STALAGMITE;
            case "minecraft:lava" -> LAVA;
            case "minecraft:in_fire" -> FIRE;
            case "minecraft:on_fire" -> BURN;
            case "minecraft:hot_floor" -> HOT_FLOOR;
            case "minecraft:drown" -> DROWN;
            case "minecraft:lightning_bolt" -> LIGHTNING;
            case "minecraft:freeze" -> FREEZE;
            case "minecraft:starve" -> STARVE;
            case "minecraft:cactus" -> CACTUS;
            case "minecraft:sweet_berry_bush" -> BERRIES;
            case "minecraft:fireworks" -> FIREWORKS;
            case "minecraft:thorns" -> THORNS;
            case "minecraft:cramming" -> CRAMMING;
            case "minecraft:outside_border" -> BORDER;
            case "minecraft:bad_respawn_point" -> BED;
            case "minecraft:explosion", "minecraft:player_explosion" ->
                killer.equals("minecraft:creeper") ? CREEPER : EXPLOSION;
            case "minecraft:sonic_boom" -> SONIC;
            case "minecraft:dragon_breath" -> BREATH;
            case "minecraft:wither_skull" -> WITHER_SKULL;
            case "minecraft:wither" -> WITHER;
            case "minecraft:trident" -> TRIDENT;
            case "minecraft:arrow" -> switch (killer) {
                case "minecraft:skeleton", "minecraft:stray" -> SKELETON;
                default -> ARROW;
            };
            default -> combat(damage, killer, school);
        };
    }

    private static DeathQuip combat(String damage, String killer, Element school) {
        if (killer.equals("minecraft:blaze")) return BLAZE;
        if (school != null) return switch (school) {
            case WATER -> WATER;
            case FIRE -> SCORCH;
            case LIGHTNING -> THUNDER;
            case WIND -> WIND;
            case DARK -> DARK;
            default -> MAGIC;
        };
        return switch (damage) {
            case "minecraft:mob_attack", "minecraft:mob_attack_no_aggro", "minecraft:sting" -> switch (killer) {
                case "minecraft:zombie", "minecraft:zombie_villager", "minecraft:husk", "minecraft:drowned" -> ZOMBIE;
                case "minecraft:spider", "minecraft:cave_spider" -> SPIDER;
                case "minecraft:enderman" -> ENDERMAN;
                case "minecraft:slime" -> SLIME;
                case "minecraft:iron_golem" -> GOLEM;
                case "minecraft:piglin_brute" -> BRUTE;
                case "minecraft:warden" -> WARDEN;
                case "minecraft:ender_dragon" -> DRAGON;
                case "minecraft:bee" -> BEE;
                case "minecraft:pufferfish" -> PUFFER;
                default -> MOB;
            };
            case "minecraft:player_attack" -> killer.equals("minecraft:player") ? PVP : UNKNOWN;
            case "minecraft:magic", "minecraft:indirect_magic" -> MAGIC;
            case "minecraft:fireball", "minecraft:unattributed_fireball", "minecraft:thrown", "minecraft:mob_projectile" -> PROJECTILE;
            default -> UNKNOWN;
        };
    }
}
