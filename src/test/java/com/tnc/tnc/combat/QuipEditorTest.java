package com.tnc.tnc.combat;

import com.tnc.tnc.network.CombatStatePacket;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.tnc.tnc.combat.DeathQuip.*;
import static com.tnc.tnc.combat.QuipBook.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class QuipEditorTest {
    private final QuipBook book = new QuipBook();

    @Test void denyByDefaultAndNeverTrustNameOrOperator(@TempDir Path dir) throws IOException {
        UUID dev = UUID.randomUUID();
        Path file = dir.resolve("developers.txt");
        assertTrue(QuipEditor.readDevelopers(file).isEmpty());
        Files.writeString(file, "# local\n" + dev + "\n");
        Set<UUID> ids = QuipEditor.readDevelopers(file);
        assertFalse(QuipEditor.permitted(ids, UUID.randomUUID(), true, true, true));
        assertFalse(QuipEditor.permitted(ids, UUID.randomUUID(), false, true, true));
        assertFalse(QuipEditor.permitted(ids, dev, false, true, false));
        assertFalse(QuipEditor.permitted(ids, dev, true, false, true));
        assertTrue(QuipEditor.permitted(ids, dev, true, true, false));
        assertTrue(QuipEditor.permitted(ids, dev, false, false, true));
        Files.writeString(file, "nachan\n");
        assertThrows(IllegalArgumentException.class, () -> QuipEditor.readDevelopers(file));
    }

    @Test void everyDefaultCanBeRestoredAndLoaded() {
        for (DeathQuip cause : DeathQuip.values()) {
            assertFalse(cause.label.isBlank());
            assertEquals("", book.edit(cause, 0, RESET, -1, ""));
            for (String line : cause.defaults()) assertEquals("", QuipBook.validate(cause, line));
        }
        var copy = QuipBook.load(book.save(new CompoundTag()));
        for (DeathQuip cause : DeathQuip.values()) assertEquals(book.page(cause), copy.page(cause));
    }

    @Test void editingAppliesImmediatelyAndPersistsAcrossWorldSaves() {
        assertEquals("", book.edit(FALL, 0, ADD, -1, "  试飞失败  "));
        assertEquals("", book.edit(FALL, 1, REPLACE, 3, "成功着陆"));
        for (int i = 2; i < 5; i++) assertEquals("", book.edit(FALL, i, DELETE, 0, ""));
        var player = new CompoundTag();
        assertEquals("nachan成功着陆", book.draw(FALL, player, "nachan", ""));
        assertTrue(book.isDirty());
        var copy = QuipBook.load(book.save(new CompoundTag()));
        assertEquals(List.of("成功着陆"), copy.page(FALL).lines());
        assertEquals(LAVA.defaults(), copy.page(LAVA).lines());
        assertEquals(FALL.defaults(), new QuipBook().page(FALL).lines());
        assertEquals("", copy.edit(FALL, 5, DELETE, 0, ""));
        assertEquals("", QuipBook.load(copy.save(new CompoundTag())).draw(FALL, player, "nachan", ""));
        assertEquals("", copy.edit(FALL, 6, RESET, -1, ""));
        assertEquals(FALL.defaults(), copy.page(FALL).lines());
    }

    @Test void staleEditAndInvalidIndexCannotChangeAnotherEntry() {
        assertEquals("", book.edit(FALL, 0, DELETE, 0, ""));
        var after = book.page(FALL);
        assertFalse(book.edit(FALL, 0, REPLACE, 0, "覆盖").isEmpty());
        assertFalse(book.edit(FALL, 1, DELETE, -1, "").isEmpty());
        assertFalse(book.edit(FALL, 1, REPLACE, Integer.MAX_VALUE, "越界").isEmpty());
        assertFalse(book.edit(FALL, 1, ADD, -1, after.lines().get(0)).isEmpty());
        assertEquals(after, book.page(FALL));
        assertEquals("", book.edit(LAVA, 0, ADD, -1, "仍可修改其他分类"));
    }

    @Test void rejectUnsafeLinesAndBoundTheExpandedNotice() {
        for (String line : List.of(" ", "测\n试", "字§色", "{对手}", "a\u202eb", "字".repeat(89))) {
            assertFalse(book.edit(MOB, 0, ADD, -1, line).isEmpty(), line);
        }
        assertFalse(book.edit(PVP, 0, ADD, -1, "{对手}{对手}").isEmpty());
        String line = "字".repeat(84) + "{对手}";
        assertEquals("", book.edit(PVP, 0, REPLACE, 0, line));
        assertEquals("", book.edit(PVP, 1, DELETE, 1, ""));
        assertEquals("", book.edit(PVP, 2, DELETE, 1, ""));
        String text = book.draw(PVP, new CompoundTag(), "A".repeat(16), "B".repeat(16));
        assertTrue(text.endsWith("B".repeat(16)));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new CombatStatePacket(5, 0, text, 1).encode(buf);
            assertEquals(text, CombatStatePacket.decode(buf).text());
        } finally { buf.release(); }
    }

    @Test void fullPageRandomBagAndPacketRoundTrip() {
        for (int i = 0; i < 29; i++) assertEquals("", book.edit(MOB, i, ADD, -1, "新句" + i));
        assertFalse(book.edit(MOB, 29, ADD, -1, "太多").isEmpty());
        var player = new CompoundTag();
        String last = "";
        for (int round = 0; round < 5; round++) {
            var seen = new HashSet<String>();
            for (int i = 0; i < 32; i++) {
                String next = book.draw(MOB, player, "A", "");
                assertNotEquals(last, next);
                assertTrue(seen.add(next));
                last = next;
            }
        }
        var snapshot = new QuipEditor.Snapshot(MOB, 29, book.page(MOB).lines(), true, "");
        var request = new QuipEditor.Request(MOB, 29, REPLACE, 31, "新句");
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            snapshot.encode(buf);
            request.encode(buf);
            assertEquals(snapshot, QuipEditor.Snapshot.decode(buf));
            assertEquals(request, QuipEditor.Request.decode(buf));
            assertFalse(buf.isReadable());
        } finally { buf.release(); }
    }
}
