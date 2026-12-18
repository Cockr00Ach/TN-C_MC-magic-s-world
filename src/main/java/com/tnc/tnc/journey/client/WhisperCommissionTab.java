package com.tnc.tnc.journey.client;

import com.tnc.tnc.journey.JourneyNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class WhisperCommissionTab {
    private static Screen nativeRequest;

    private WhisperCommissionTab() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void opening(ScreenEvent.Opening event) {
        Screen screen = event.getNewScreen();
        if (screen == null || screen == nativeRequest
                || !screen.getClass().getName().equals("com.lirxowo.whisperingquests.client.gui.QuestScreen")) return;
        event.setNewScreen(new AdventureJournalScreen(event.getCurrentScreen(), screen));
    }

    static void openNative(Screen existing) {
        var minecraft = Minecraft.getInstance();
        try {
            nativeRequest = existing != null ? existing : (Screen) Class.forName(
                    "com.lirxowo.whisperingquests.client.gui.QuestScreen").getConstructor().newInstance();
            minecraft.setScreen(nativeRequest);
        } catch (ReflectiveOperationException | LinkageError issue) {
            com.mojang.logging.LogUtils.getLogger().debug("Could not open the Whisper task screen", issue);
        } finally {
            nativeRequest = null;
        }
    }

    /** Used by the guild counter and the book's commission section. */
    public static void open() {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) return;
        JourneyNetwork.send(0, "journal_board", "");
    }
}
