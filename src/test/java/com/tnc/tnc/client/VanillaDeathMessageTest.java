package com.tnc.tnc.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VanillaDeathMessageTest {
    private static final UUID LOCAL = UUID.fromString("83a43c13-5ea7-48b4-9d32-962ae91082ed");
    private static final Component NAME = Component.literal("nachan");

    private static boolean hidden(Component line) {
        return DeathQuipHud.isOwnDeath(line, LOCAL, "nachan");
    }

    @Test void hidesBothVanillaFallKeysAndOtherLocalDeaths() {
        assertTrue(hidden(Component.translatable("death.fell.accident.generic", NAME)));
        assertTrue(hidden(Component.translatable("death.attack.fall", NAME)));
        assertTrue(hidden(Component.translatable("death.attack.lava", NAME)));
        assertTrue(hidden(Component.translatable("death.attack.player.item", NAME, "archer", "bow")));
        assertTrue(hidden(Component.translatable("death.fell.assist", "nachan", "archer")));
    }

    @Test void usesProfileNameWhenTeamsDecorateTheDisplayName() {
        var decorated = Component.literal("[blue] nachan").withStyle(s -> s.withInsertion("nachan"));
        assertTrue(hidden(Component.translatable("death.attack.mob", decorated, "Zombie")));
    }

    @Test void entityIdentityWinsOverNamesInBothDirections() {
        // Only the ID is read. Avoid starting a full game registry to resolve an entity type.
        var local = new HoverEvent.EntityTooltipInfo(null, LOCAL, NAME);
        var other = new HoverEvent.EntityTooltipInfo(null, new UUID(0, 1), NAME);
        var renamed = Component.literal("alias").withStyle(s ->
                s.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_ENTITY, local)));
        var impostor = Component.literal("nachan").withStyle(s ->
                s.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_ENTITY, other)));
        assertTrue(hidden(Component.translatable("death.attack.generic", renamed)));
        assertFalse(hidden(Component.translatable("death.attack.generic", impostor)));
    }

    @Test void leavesOtherVictimsAloneEvenWhenIAmTheKiller() {
        assertFalse(hidden(Component.translatable("death.attack.player", Component.literal("Alex"), NAME)));
        assertFalse(hidden(Component.translatable("death.fell.assist", "nachan2", NAME)));
        assertFalse(hidden(Component.translatable("death.attack.generic")));
    }

    @Test void noTextMatchingOrBlanketChatSuppression() {
        assertFalse(hidden(Component.literal("nachan从高处摔了下来")));
        assertFalse(hidden(Component.literal("nachan在学习飞行")));
        assertFalse(hidden(Component.translatable("commands.teleport.success.location.single", NAME, 1, 2, 3)));
        assertFalse(hidden(Component.translatable("chat.type.text", NAME, "death.attack.fall")));
        assertFalse(hidden(Component.translatable("deathScreen.title", NAME)));
    }
}
