package com.tnc.tnc.combat;

import com.tnc.tnc.magic.Element;
import com.tnc.tnc.network.CombatStatePacket;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import static com.tnc.tnc.combat.DeathQuip.*;
import static org.junit.jupiter.api.Assertions.*;

class DeathQuipTest {
    private static DeathQuip identify(String damage, String owner, String direct) {
        return DeathCause.choose("minecraft:" + damage, owner, direct, null, false, false, false);
    }

    @Test void all216LinesAreDistinctAndNameFirst() {
        assertEquals(72, values().length);
        var unique = new HashSet<String>();
        String longest = "abcdefghijklmnop";
        for (var cause : values()) for (int i = 0; i < 3; i++) {
            String line = cause.format(i, longest, "1234567890123456");
            assertTrue(unique.add(line), line);
            assertTrue(line.startsWith(longest) && line.length() <= 128, line);
            assertFalse(line.contains("{") || line.contains("某某") || line.contains("玩家"), line);
        }
        assertEquals("nachan在学习飞行", FALL.format(0, "nachan", ""));
        assertEquals("nachan·四分五裂", MOB.format(1, "nachan", ""));
        assertEquals("nachan外焦里嫩", LAVA.format(0, "nachan", ""));
    }

    @Test void threeDrawsPerCycleNoBoundaryRepeatEvenAcrossSaveCopies() {
        var random = new Random(2026);
        var history = new CompoundTag();
        for (var cause : values()) {
            int last = -1;
            for (int round = 0; round < 20; round++) {
                int bits = 0;
                for (int i = 0; i < 3; i++) {
                    int n = cause.drawIndex(history, random);
                    assertNotEquals(last, n);
                    last = n;
                    bits |= 1 << n;
                }
                assertEquals(7, bits);
                history = history.copy();
            }
        }
        assertEquals(72, history.size());
    }

    @Test void downedTeammatesKeepIndependentCausesAndRevivalClearsOnlyTheCause() {
        var a = new CompoundTag();
        var b = new CompoundTag();
        LAVA.draw(a, "one", "");
        new FatalHit(LAVA, "").remember(a);
        new FatalHit(PVP, "Archer").remember(b);
        assertEquals(LAVA, FatalHit.forWipe(a.copy()).cause());
        assertEquals(new FatalHit(PVP, "Archer"), FatalHit.forWipe(b.copy()));
        FatalHit.clear(a);
        assertEquals(WIPE, FatalHit.forWipe(a).cause());
        assertTrue(a.contains("quipHistory"));
        assertEquals(PVP, FatalHit.forWipe(b).cause());
        a.putBoolean("solo", true);
        new FatalHit(UNKNOWN, "").remember(a);
        assertEquals(RESCUE, FatalHit.forWipe(a).cause());
    }

    @Test void pushesAndPearlsOutrankOrdinaryFalls() {
        assertEquals(FALL, identify("fall", "", ""));
        assertEquals(CLIMB, DeathCause.choose("minecraft:fall","","",null,false,true,false));
        assertEquals(PUSH_FALL, DeathCause.choose("minecraft:fall","","",null,true,true,false));
        assertEquals(PEARL, DeathCause.choose("minecraft:fall","","minecraft:ender_pearl",null,true,false,false));
        assertEquals(PUSH_VOID, DeathCause.choose("minecraft:out_of_world","","",null,true,false,false));
        assertEquals(VOID, identify("out_of_world", "", ""));
    }

    @Test void attacksDistinguishMobProjectileAndSpecificKiller() {
        assertEquals(CREEPER, identify("player_explosion", "minecraft:creeper", "minecraft:creeper"));
        assertEquals(TNT, identify("player_explosion", "minecraft:player", "minecraft:tnt"));
        assertEquals(SKELETON, identify("arrow", "minecraft:skeleton", "minecraft:arrow"));
        assertEquals(ARROW, identify("arrow", "minecraft:player", "minecraft:arrow"));
        assertEquals(PVP, identify("player_attack", "minecraft:player", "minecraft:player"));
        assertEquals(MOB, identify("mob_attack", "tnc:unknown_mob", ""));
        assertEquals(UNKNOWN, identify("generic_kill", "", ""));
        assertEquals(GHAST, identify("explosion", "minecraft:ghast", "minecraft:fireball"));
        assertEquals(SONIC, identify("sonic_boom", "minecraft:warden", ""));
        assertEquals(THORNS, identify("thorns", "minecraft:guardian", ""));
    }

    @Test void onlyMarkedQuakeUsesFanLines() {
        assertEquals(TORTOISE, identify("mob_attack", "tnc:volcanic_tortoise", ""));
        assertEquals(QUAKE, DeathCause.choose("minecraft:mob_attack", "tnc:volcanic_tortoise", "", null, false, false, true));
        assertEquals(PUPPET, identify("mob_attack", "tnc:bronze_puppet", ""));
        assertEquals(TITAN, identify("fireball", "", "tnc:flame_titan_fireball"));
    }

    @Test void vanillaEnvironmentBeatsGenericElementInference() {
        assertEquals(DROWN, DeathCause.choose("minecraft:drown","","",Element.WATER,false,false,false));
        assertEquals(FREEZE, DeathCause.choose("minecraft:freeze","","",Element.WATER,false,false,false));
        assertEquals(LAVA, DeathCause.choose("minecraft:lava","","",Element.FIRE,false,false,false));
        assertEquals(LIGHTNING, DeathCause.choose("minecraft:lightning_bolt","","",Element.LIGHTNING,false,false,false));
        assertEquals(ECHO, DeathCause.choose("tnc:static_echo","","",Element.LIGHTNING,false,false,false));
        assertEquals(THUNDER, DeathCause.choose("spell_power:lightning","","",Element.LIGHTNING,false,false,false));
        assertEquals(WIND, DeathCause.choose("minecraft:indirect_magic","minecraft:player","",Element.WIND,false,false,false));
        assertEquals(MAGIC, identify("indirect_magic", "minecraft:player", ""));
    }

    @Test void privateCombatPacketRoundTripsUtf8() {
        var packet = new CombatStatePacket(CombatStatePacket.DEATH_QUIP, 0, PVP.format(2,"长名字","弓箭手"), 77);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.encode(buffer);
            assertEquals(packet, CombatStatePacket.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
