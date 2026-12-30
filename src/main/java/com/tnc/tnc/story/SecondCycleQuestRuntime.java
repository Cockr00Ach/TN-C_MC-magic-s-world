package com.tnc.tnc.story;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.Set;

/** One ordered, personal quest heartbeat. KubeJS only handles login and navigation. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class SecondCycleQuestRuntime {
    private static final String MANAGER = "com.lirxowo.whisperingquests.quest.QuestManager";
    private static final String[] BADGES = {"warrior_badge_root", "warrior_badge_forged", "warrior_badge_battle", "warrior_badge_legend"};
    private static final String[] CERTIFICATES = {"magic_association_elite", "magic_association_royal", "magic_association_divine", "magic_association_certificate"};
    private SecondCycleQuestRuntime() {}

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 0) return;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) tick(player);
    }

    private static final String[] OPENING = {"cup","clasp","index","permit"};
    private static final String[] STEPS = {"02","03","rank_2","04","05","rank_3","06","07",
            "rank_4","08","09","10","11","12","13","14","15"};
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static long nextWarning;

    public static void tick(ServerPlayer player) {
        if (player == null || player.isRemoved() || !player.isAlive() || !loaded()) return;
        try {
            Object state = state(player);
            if (state == null) return;
            Set<?> done = set(state, "completedQuests");
            if (done.contains(id("15"))) {
                if (done.contains(id("17"))) return;
                if (!done.contains(id("16"))) {
                    if (!active(state,id("16"))) start(player,id("16"));
                    if (!active(state,id("16"))) return;
                    InkFinale.prepare(player);
                    if (player.getPersistentData().contains("TncS2Window"))
                        finish(player,state,id("16"),"s2_meditate");
                    if (!done.contains(id("16"))) return;
                }
                if (!active(state,id("17"))) start(player,id("17"));
                if (!active(state,id("17"))) return;
                if (player.getPersistentData().getBoolean("TncS2InkVictory"))
                    finish(player,state,id("17"),"s2_ink_victory");
                else InkFinale.maintain(player);
                return;
            }
            var data = player.getPersistentData();
            int warrior = Math.max(tier(player, BADGES), warriorQuestRank(done));
            int magic = tier(player, CERTIFICATES);
            int rank = Math.max(Math.max(warrior, magic), data.getInt("TncS2Rank"));
            if (rank > data.getInt("TncS2Rank")) data.putInt("TncS2Rank", rank);
            if (!done.contains(id("gate_warrior")) && !done.contains(id("gate_magic"))) {
                var journal = com.tnc.tnc.journey.JourneyData.get(player.server).player(player.getUUID());
                if (!journal.getBoolean("TavernOpeningDone") &&
                        !com.tnc.tnc.dialogue.DialogueProgress.hasSeen(player,ResourceLocation.parse("tnc:self"))) return;
                for (String part : OPENING) {
                    var quest = id(part);
                    if (done.contains(quest)) continue;
                    if (!active(state,quest)) start(player,quest);
                    if (!part.equals("permit") || !active(state,quest) || (warrior==0 && magic==0)) return;
                    finish(player,state,quest,"s2_permit");
                    if (!done.contains(quest)) return;
                }
                if (warrior == 0 && magic == 0) return;
                var gate = id(warrior >= magic ? "gate_warrior" : "gate_magic");
                if (!active(state, gate)) start(player, gate);
                finish(player, state, gate, "s2_certificate");
                if (!done.contains(gate)) return;
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§6协会晋升已确认。§f回酒馆找 Self，衍在那里等你。"));
            }
            boolean advanced = false;
            for (String step : STEPS) {
                var quest = id(step);
                if (done.contains(quest)) continue;
                if (!active(state, quest)) start(player, quest);
                if (!active(state, quest)) return;
                if (step.startsWith("rank_")) {
                    if (rank >= Integer.parseInt(step.substring(5))) finish(player, state, quest, "s2_" + step);
                } else if (step.equals("06")) {
                    if (player.getInventory().countItem(net.minecraft.world.item.Items.PAPER) >= 3) {
                        invoke("submitItems", new Class[]{ServerPlayer.class, ResourceLocation.class}, player, quest);
                        claim(player, quest);
                    }
                } else {
                    int stage = Integer.parseInt(step);
                    if (stage == 15 && data.getBoolean("TncS2Victory")) {
                        finish(player, state, quest, "s2_victory");
                        if (!done.contains(quest)) return;
                        continue;
                    }
                    if (stage < 9 || stage > 14) return; // only the corresponding NPC can finish a dialogue
                    if (!advanced) {
                        SecondCycleEncounter.advance(player, stage);
                        advanced = true;
                    }
                    switch (stage) {
                        case 10 -> { if (data.getBoolean("TncS2YanCalled")) finish(player,state,quest,"s2_summon"); }
                        case 11 -> { if (data.getBoolean("TncS2YanCalled")) finish(player,state,quest,"s2_boss_phase"); }
                        case 12 -> { if (data.getBoolean("TncS2HuaiSacrifice")) finish(player,state,quest,"s2_huai_sacrifice"); }
                        case 13 -> { if (data.getBoolean("TncS2LetSacrifice")) finish(player,state,quest,"s2_zhuang_sacrifice"); }
                        case 14 -> { if (data.getBoolean("TncS2Victory")) finish(player,state,quest,"s2_victory"); }
                    }
                }
                if (!done.contains(quest)) return;
            }
        } catch (ReflectiveOperationException | RuntimeException failure) {
            long now = System.currentTimeMillis();
            if (now >= nextWarning) {
                nextWarning = now + 60000;
                LOG.warn("Second-cycle quest update failed for {}", player.getUUID(), failure);
            }
        }
    }

    private static boolean loaded() {
        return net.minecraftforge.fml.ModList.get().isLoaded("whisperingquests");
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("tnc", "main/s2_" + name);
    }

    private static Class<?> manager() throws ClassNotFoundException { return Class.forName(MANAGER); }

    private static Object invoke(String name, Class<?>[] types, Object... args) throws ReflectiveOperationException {
        Method method = manager().getMethod(name, types);
        return method.invoke(null, args);
    }

    private static Object state(ServerPlayer player) throws ReflectiveOperationException {
        Object optional = invoke("getPlayerState", new Class[]{net.minecraft.world.entity.player.Player.class}, player);
        if (!(optional instanceof Optional<?> present) || present.isEmpty()) return null;
        return present.get().getClass().getMethod("questState").invoke(present.get());
    }

    @SuppressWarnings("unchecked")
    private static Set<?> set(Object state, String method) throws ReflectiveOperationException {
        return (Set<?>) state.getClass().getMethod(method).invoke(state);
    }

    private static boolean active(Object state, ResourceLocation quest) throws ReflectiveOperationException {
        return state != null && set(state, "activeQuests").contains(quest);
    }

    private static int tier(ServerPlayer player, String[] names) {
        int best = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) continue;
            ResourceLocation key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key == null || !key.getNamespace().equals("kubejs")) continue;
            for (int i = 0; i < names.length; i++) if (names[i].equals(key.getPath())) best = Math.max(best, i + 1);
        }
        return best;
    }

    /** The promotion quest is the authority. Badges remain a migration fallback for old saves. */
    private static int warriorQuestRank(Set<?> completed) {
        String[] quests = {"root", "forged", "battle", "legend"};
        int best = 0;
        for (int i = 0; i < quests.length; i++) {
            if (completed.contains(ResourceLocation.fromNamespaceAndPath("ysjxmodel", "main/warrior_ascension_" + quests[i])))
                best = i + 1;
        }
        return best;
    }

    private static boolean start(ServerPlayer player, ResourceLocation quest) throws ReflectiveOperationException {
        Object result = invoke("startQuest", new Class[]{ServerPlayer.class, ResourceLocation.class}, player, quest);
        return result instanceof Boolean b && b;
    }

    private static void finish(ServerPlayer player, Object state, ResourceLocation quest, String objective) throws ReflectiveOperationException {
        if (state == null || !active(state, quest)) return;
        invoke("completeObjective", new Class[]{ServerPlayer.class, ResourceLocation.class, String.class}, player, quest, objective);
        claim(player, quest);
    }

    private static void claim(ServerPlayer player, ResourceLocation quest) throws ReflectiveOperationException {
        invoke("claimReward", new Class[]{ServerPlayer.class, ResourceLocation.class}, player, quest);
    }
}
