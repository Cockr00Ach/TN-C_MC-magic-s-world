package com.tnc.tnc.journey.client;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.simple.SimpleChannel;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Read the Whisper definitions already synchronized to this client. */
final class WhisperJournal {
    private static final String ROOT = "com.lirxowo.whisperingquests";
    private static final Api API = resolve();

    record Task(ResourceLocation id, String title, String story, String npc, String objective,
                ResourceLocation icon, boolean main, boolean active, boolean done, boolean tracking) {}
    private record Api(Method entries, Method active, Method completed, Method unlocked, Method tracked,
                       Method progress, Method id, Method title, Method description, Method shortDescription,
                       Method npc, Method icon, Method category, Method objectives, Method objectiveId,
                       Method objectiveText, Method amount, SimpleChannel channel, Constructor<?> trackPacket,
                       ResourceLocation clearId) {}

    private WhisperJournal() {}

    static List<Task> tasks() {
        if (API == null) return List.of();
        var tasks = new ArrayList<Task>();
        try {
            var tracking = API.tracked.invoke(null);
            for (Object definition : (Collection<?>) API.entries.invoke(null)) {
                var id = (ResourceLocation) API.id.invoke(definition);
                boolean active = (boolean) API.active.invoke(null, id);
                boolean done = (boolean) API.completed.invoke(null, id);
                boolean main = id.getNamespace().equals("tnc")
                        && ("main".equalsIgnoreCase(String.valueOf(API.category.invoke(definition)))
                                || id.getPath().startsWith("main/"));
                // Expose finished entries and currently available lead-ins; keep still-hidden story out of the book.
                if (!active && !done && (!main || !(boolean) API.unlocked.invoke(null,id))) continue;
                String brief = clean(API.shortDescription.invoke(definition));
                String story = clean(API.description.invoke(definition));
                tasks.add(new Task(id, clean(API.title.invoke(definition)), story.isBlank() ? brief : story,
                        clean(API.npc.invoke(definition)), currentObjective(definition, id, brief),
                        (ResourceLocation) API.icon.invoke(definition), main, active, done, id.equals(tracking)));
            }
        } catch (ReflectiveOperationException | RuntimeException issue) {
            return List.of();
        }
        // The old join trigger and the chapter trigger grant the same conversation.
        var oldOpening = tasks.stream().filter(task -> task.id.toString().equals("tnc:main/self_talk")).findFirst();
        var chapterOpening = tasks.stream().filter(task -> task.id.toString().equals("tnc:main/s1_self")).findFirst();
        if (oldOpening.isPresent() && chapterOpening.isPresent()) {
            var legacy = oldOpening.get();
            var current = chapterOpening.get();
            boolean keepLegacy = legacy.tracking || (legacy.active || legacy.done) && !current.active && !current.done;
            tasks.remove(keepLegacy ? current : legacy);
        }
        tasks.sort(Comparator.comparing((Task task) -> !task.tracking)
                .thenComparing(task -> !task.active).thenComparing(task -> task.done)
                .thenComparing(task -> task.id.toString()));
        return List.copyOf(tasks);
    }

    private static String currentObjective(Object definition, ResourceLocation quest, String fallback)
            throws ReflectiveOperationException {
        for (Object objective : (List<?>) API.objectives.invoke(definition)) {
            String id = String.valueOf(API.objectiveId.invoke(objective));
            int total = (int) API.amount.invoke(objective);
            int done = (int) API.progress.invoke(null,quest,id);
            if (done >= total) continue;
            String text = clean(API.objectiveText.invoke(objective));
            if (!text.isBlank()) return total > 1 ? text + "  " + done + "/" + total : text;
        }
        return fallback;
    }

    static boolean track(Task task) {
        if (API == null || !task.active || task.done) return false;
        try {
            API.channel.sendToServer(API.trackPacket.newInstance(task.tracking ? API.clearId : task.id));
            return true;
        } catch (ReflectiveOperationException | RuntimeException issue) {
            return false;
        }
    }

    private static String clean(Object value) {
        if (!(value instanceof String text)) return "";
        return ChatFormatting.stripFormatting(text).strip();
    }

    private static Api resolve() {
        try {
            var data = Class.forName(ROOT + ".client.ClientQuestData");
            var entry = Class.forName(data.getName() + "$Entry");
            var objective = Class.forName(data.getName() + "$ObjectiveEntry");
            var net = Class.forName(ROOT + ".network.QuestNetwork");
            var packet = Class.forName(ROOT + ".network.packet.c2s.SetTrackedQuestPacket");
            var mod = Class.forName(ROOT + ".Whisperingquests");
            return new Api(data.getMethod("allEntries"), data.getMethod("isActive", ResourceLocation.class),
                    data.getMethod("isCompleted", ResourceLocation.class),
                    data.getMethod("isUnlocked", ResourceLocation.class), data.getMethod("tracked"),
                    data.getMethod("progress", ResourceLocation.class, String.class), entry.getMethod("id"),
                    entry.getMethod("title"), entry.getMethod("description"), entry.getMethod("shortDescription"),
                    entry.getMethod("npcDisplayName"), entry.getMethod("icon"), entry.getMethod("category"),
                    entry.getMethod("objectives"), objective.getMethod("id"), objective.getMethod("text"),
                    objective.getMethod("amount"), (SimpleChannel) net.getField("CHANNEL").get(null),
                    packet.getConstructor(ResourceLocation.class), (ResourceLocation) mod.getField("EMPTY_ID").get(null));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException issue) {
            com.mojang.logging.LogUtils.getLogger().debug("Whisper journal bridge unavailable", issue);
            return null;
        }
    }
}
