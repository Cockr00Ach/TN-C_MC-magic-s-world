package com.tnc.tnc.adventure;

import com.mojang.authlib.GameProfile;
import com.tnc.tnc.dialogue.DialoguePicker;
import com.tnc.tnc.boss.YanDarkBossEntity;
import com.tnc.tnc.boss.YanExecutionRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import com.tnc.tnc.dialogue.compat.WhisperingQuestBridge;
import com.tnc.tnc.world.yan.YanSanctuary;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.UUID;

@GameTestHolder("tncsecondcycle")
@PrefixGameTestTemplate(false)
public final class SecondCycleGameTests {
    public static ServerPlayer player(ServerLevel level) {
        var p = new ServerPlayer(level.getServer(),level,new GameProfile(UUID.randomUUID(),"S2Test")) {
            @Override public void tick() { super.tick(); }
        };
        var channel = new io.netty.channel.embedded.EmbeddedChannel();
        var connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override public io.netty.channel.Channel channel() { return channel; }
        };
        p.connection = new ServerGamePacketListenerImpl(p.server,connection,p) {
            @Override public void send(Packet<?> packet) {}
            @Override public void send(Packet<?> packet, PacketSendListener listener) {}
        };
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class,p,0,"f_8921_");
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(0.5,68,-5.5);
        return p;
    }

    private static ResourceLocation id(String quest) {
        return ResourceLocation.fromNamespaceAndPath("tnc","main/s2_"+quest);
    }

    private static void pulse(ServerPlayer p) {
        // Run the actual ServerPlayer lifecycle so KubeJS PlayerEvents.tick and
        // Forge listeners see the same event sequence as a connected player.
        p.tickCount += 19;
        p.tick();
        MinecraftForge.EVENT_BUS.post(new TickEvent.ServerTickEvent(
                TickEvent.Phase.END, () -> true, p.server));
        com.tnc.tnc.story.SecondCycleQuestRuntime.tick(p);
    }

    private static void talk(GameTestHelper h, ServerPlayer p, String npc, String step) {
        var script = DialoguePicker.pickFor(p,npc).orElseThrow();
        h.assertTrue(script.quests().contains(id(step)), "Expected "+step+" from "+npc+", got "+script.id());
        h.assertTrue(WhisperingQuestBridge.onDialogueFinished(p,id(step)), "Finish dialogue "+step);
        h.assertTrue(WhisperingQuestBridge.isQuestCompleted(p,id(step)), "Claim "+step);
    }

    private static void requireActive(GameTestHelper h, ServerPlayer p, String name) {
        h.assertTrue(WhisperingQuestBridge.isQuestActive(p,id(name)), "Not active: "+name);
    }

    private static void firstChapter(GameTestHelper h, ServerPlayer p) {
        h.assertFalse(WhisperingQuestBridge.isQuestActive(p,id("cup")),"Do not interrupt the prologue");
        com.tnc.tnc.journey.JourneyData.get(p.server).player(p.getUUID()).putBoolean("TavernOpeningDone",true);
        pulse(p);
        requireActive(h,p,"cup");
        h.assertFalse(WhisperingQuestBridge.isQuestActive(p,id("02")),"Even an early badge cannot skip the clues");
        talk(h,p,"self","cup");pulse(p);
        talk(h,p,"huai","clasp");pulse(p);
        talk(h,p,"zhuangquerang","index");
        requireActive(h,p,"permit");
        pulse(p);
    }

    @GameTest(template="empty", timeoutTicks=300)
    public static void promotionAndOpening(GameTestHelper h) {
        var p=player(h.getLevel());
        h.getLevel().addNewPlayer(p);
        h.assertTrue(WhisperingQuestBridge.available(),"WhisperingQuests must be loaded");
        var badge=ForgeRegistries.ITEMS.getValue(ResourceLocation.parse("kubejs:warrior_badge_legend"));
        h.assertTrue(badge!=null && !badge.getDefaultInstance().isEmpty(),"KubeJS must register the real badge");
        p.getPersistentData().putInt("TncS2Rank", 4);
        pulse(p);
        h.assertFalse(WhisperingQuestBridge.isQuestActive(p,id("02")),"No badge");
        p.getInventory().add(badge.getDefaultInstance());
        p.getInventory().add(ForgeRegistries.ITEMS.getValue(ResourceLocation.parse("kubejs:magic_association_certificate")).getDefaultInstance());
        // Neither a gifted badge nor a legacy inventory cache counts as promotion.
        h.runAfterDelay(25, () -> {
            try {
                firstChapter(h,p);
                requireActive(h,p,"permit");
                com.tnc.tnc.warrior.TemperingData.get(p.server).completeAscension(p.getUUID(),1);
                pulse(p);
                h.assertTrue(WhisperingQuestBridge.isQuestCompleted(p,id("gate_warrior")),"Warrior promotion");
                h.assertFalse(WhisperingQuestBridge.isQuestCompleted(p,id("gate_magic")),"Two credentials must not double claim");
                h.assertTrue(p.getInventory().contains(badge.getDefaultInstance()),"Badge is retained");
                h.assertFalse(WhisperingQuestBridge.isQuestActive(p,id("04")), "A high rank cannot skip the archive");
                talk(h,p,"self","02");
                h.assertTrue(h.getLevel().getServer().getLevel(YanSanctuary.KEY)!=null,"Sanctuary dimension");
                h.succeed();
            } finally {
                h.getLevel().removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);
            }
        });
    }

    @GameTest(template="empty",timeoutTicks=300)
    public static void magicRanksAndFullStory(GameTestHelper h) {
        var realm=h.getLevel().getServer().getLevel(YanSanctuary.KEY);
        var p=player(h.getLevel());
        h.getLevel().addNewPlayer(p);
        var profile=AdventureService.profile(p);
        profile.registered=true;
        profile.xp=AdventureRules.xpAtLevel(45);
        profile.reputation=1000;
        AdventureService.promote(p);
        h.runAfterDelay(25, () -> {
          try {
            firstChapter(h,p);
            h.assertTrue(WhisperingQuestBridge.isQuestCompleted(p,id("gate_magic")),"First magic promotion");
            talk(h,p,"self","02");
            talk(h,p,"zhuangquerang","03");
            pulse(p);
            requireActive(h,p,"rank_2");
            for (int i=0;i<2;i++) AdventureService.promote(p);
            pulse(p);
            talk(h,p,"huai","04");
            talk(h,p,"zuowang","05");
            requireActive(h,p,"rank_3");
            for (int i=0;i<2;i++) AdventureService.promote(p);
            pulse(p);
            requireActive(h,p,"06");
            p.getInventory().add(new ItemStack(Items.PAPER,2));
            pulse(p);
            requireActive(h,p,"06");
            p.getInventory().add(new ItemStack(Items.PAPER,1));
            pulse(p);
            h.assertTrue(p.getInventory().countItem(Items.PAPER)==3,"Notes must not consume paper");
            talk(h,p,"huai","07");
            requireActive(h,p,"rank_4");
            AdventureService.promote(p);
            pulse(p);
            requireActive(h,p,"08");
            h.assertTrue(DialoguePicker.pickFor(p,"self").orElseThrow().quests().contains(id("08")),"Departure dialogue");
            WhisperingQuestBridge.onDialogueFinished(p,id("08"));
            pulse(p);
            requireActive(h,p,"08");
            var stone=ForgeRegistries.ITEMS.getValue(ResourceLocation.parse("kubejs:yan_waystone"));
            p.getInventory().add(stone.getDefaultInstance());
            pulse(p);
            h.assertTrue(p.getInventory().countItem(stone)==1,"Keep the return stone");
            requireActive(h,p,"09");
            pulse(p);
            h.assertFalse(p.getPersistentData().hasUUID("TncS2Yan"),"Never summon in the overworld");
            p.setServerLevel(realm);
            p.setPos(4.5,65,54.5);
            for (var at : new int[][]{{4,54},{-6,39},{20,19},{0,-6},{0,-17}})
                realm.getChunk(at[0]>>4,at[1]>>4);
            realm.addNewPlayer(p);
            pulse(p);
            h.assertFalse(com.tnc.tnc.story.SecondCycleEncounter.atAltar(p),"First tower cannot unlock the altar");
            p.setPos(-6.5,65,39.5); pulse(p);
            p.setPos(20.5,65,19.5); pulse(p);
            p.setPos(.5,68,-5.5); pulse(p);
            var data=p.getPersistentData();
            h.assertTrue(data.getInt("TncS2Torches")==3,
                    "All three torches lit, actual="+data.getInt("TncS2Torches")+
                            " dim="+p.level().dimension().location()+" quest09="+
                            WhisperingQuestBridge.isQuestActive(p,id("09")));
            var yan=(YanDarkBossEntity)realm.getEntity(data.getUUID("TncS2Yan"));
            h.assertTrue(yan!=null && yan.isCompanion(),"Living Yan must be present before lightning");
            for (var other : realm.getEntitiesOfClass(YanDarkBossEntity.class,
                    yan.getBoundingBox().inflate(48), e -> e != yan && !com.tnc.tnc.story.SecondCycleEncounter.isStoryYan(e)))
                other.discard();
            talk(h,p,"self","09");
            pulse(p);
            h.assertTrue(yan.isCompanion(), "Summoning must have a visible wind-up");
            pulse(p);
            pulse(p);
            h.assertTrue(!yan.isCompanion() && yan.getPhase()==2 && yan.getTarget()==p,
                    "Same actor becomes complete Yan companion="+yan.isCompanion()+" phase="+yan.getPhase()+
                            " charge="+yan.getPersistentData().getInt("S2Charge")+
                            " active10="+WhisperingQuestBridge.isQuestActive(p,id("10"))+" same="+data.getUUID("TncS2Yan").equals(yan.getUUID())+" at="+p.position()+" alive="+p.isAlive());
            requireActive(h,p,"12");
            var first=realm.getEntity(data.getUUID("TncS2Huai"));
            var second=realm.getEntity(data.getUUID("TncS2Rang"));
            strike(h,p,yan,first,.75F);
            h.assertTrue(data.getBoolean("TncS2HuaiSacrifice") && second.isAlive(),"Huai must die first");
            pulse(p);
            requireActive(h,p,"13");
            strike(h,p,yan,second,.35F);
            h.assertTrue(data.getBoolean("TncS2LetSacrifice"),"Rang must die second");
            pulse(p);
            requireActive(h,p,"14");
            yan.invulnerableTime=0;
            yan.hurt(p.damageSources().playerAttack(p),100000);
            h.assertTrue(!yan.isAlive() && data.getBoolean("TncS2Victory"),"Owner defeats the complete form");
            pulse(p);
            h.assertTrue(WhisperingQuestBridge.isQuestCompleted(p,id("15")),"Victory at the altar");
            h.assertTrue(WhisperingQuestBridge.isQuestCompleted(p,id("14")),
                    "Victory quest must be completed before the final scene");
            h.assertTrue(p.getInventory().countItem(Items.IRON_NUGGET)==1 &&
                    p.getInventory().countItem(Items.PAPER)==4,"Both keepsakes awarded exactly once");
            requireActive(h,p,"16");
            h.assertTrue(p.serverLevel()==realm,"Meditation stays in the sanctuary");
            com.tnc.tnc.story.InkStoryChecks.window(h,p);
            h.succeed();
          } finally {
            if (!p.isRemoved()) {
                if (p.serverLevel()==realm) realm.removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);
                else h.getLevel().removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);
            }
          }
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void mixedPromotions(GameTestHelper h) {
        var p=player(h.getLevel());
        h.getLevel().addNewPlayer(p);
        h.runAfterDelay(25, () -> {
            try {
                firstChapter(h,p);
                requireActive(h,p,"permit");
                h.assertFalse(WhisperingQuestBridge.isQuestActive(p,id("02")),"No promotion yet");
                var guild=com.tnc.tnc.warrior.TemperingData.get(p.server);
                for (String item : new String[]{"warrior_badge_root","magic_association_royal",
                        "warrior_badge_battle","magic_association_certificate"}) {
                    switch(item) {
                        case "warrior_badge_root" -> guild.completeAscension(p.getUUID(),1);
                        case "magic_association_royal" -> AdventureService.profile(p).rank=3;
                        case "warrior_badge_battle" -> { guild.completeAscension(p.getUUID(),2); guild.completeAscension(p.getUUID(),3); }
                        default -> AdventureService.profile(p).rank=6;
                    }
                    pulse(p);
                    switch(item) {
                        case "warrior_badge_root" -> {
                            talk(h,p,"self","02");talk(h,p,"zhuangquerang","03");
                            pulse(p);requireActive(h,p,"rank_2");
                        }
                        case "magic_association_royal" -> {
                            talk(h,p,"huai","04");talk(h,p,"zuowang","05");
                            pulse(p);requireActive(h,p,"rank_3");
                        }
                        case "warrior_badge_battle" -> {
                            requireActive(h,p,"06");
                            p.getInventory().add(new ItemStack(Items.PAPER,3));
                            pulse(p);talk(h,p,"huai","07");
                            pulse(p);requireActive(h,p,"rank_4");
                        }
                        default -> requireActive(h,p,"08");
                    }
                }
                h.assertFalse(WhisperingQuestBridge.isQuestCompleted(p,id("gate_magic")),"No second gate");
                h.succeed();
            } finally { h.getLevel().removePlayerImmediately(p,Entity.RemovalReason.DISCARDED); }
        });
    }

    private static void strike(GameTestHelper h,ServerPlayer p,YanDarkBossEntity yan,Entity guard,float fraction) {
        float hp=p.getHealth();
        yan.invulnerableTime=0;
        yan.hurt(p.damageSources().playerAttack(p),100000);
        h.assertTrue(yan.isAlive() && Math.abs(yan.getHealth()/yan.getMaxHealth()-fraction)<.001,
                "Lethal hit must stop at "+fraction+", actual "+yan.getHealth());
        yan.aiStep();
        h.assertTrue(yan.execTick()==0,"Execution must open");
        for (int i=0;i<YanExecutionRules.AT_IMPACT;i++) {
            if (yan.execTick() >= 0) com.tnc.tnc.story.SecondCycleEncounter.intercept(yan,p,yan.execTick());
            yan.aiStep();
        }
        com.tnc.tnc.story.SecondCycleEncounter.intercept(yan,p,yan.execTick());
        var trackedGuard = p.serverLevel().getEntity(p.getPersistentData().getUUID(
                p.getPersistentData().getBoolean("TncS2HuaiSacrifice") ? "TncS2Rang" : "TncS2Huai"));
        if (trackedGuard != null) guard = trackedGuard;
        h.assertTrue(guard.isAlive() && guard.distanceTo(p)<1,
                "Guard must visibly move in front of player dist="+guard.distanceTo(p)+
                        " alive="+guard.isAlive()+" blocking="+guard.getPersistentData().getBoolean("S2Blocking")+
                        " exec="+yan.execTick());
        yan.aiStep();
        h.assertTrue(!guard.isAlive() && !guard.isRemoved() && p.getHealth()==hp,
                "Guard must die on impact while player survives alive="+guard.isAlive()+
                        " removed="+guard.isRemoved()+" health="+(guard instanceof net.minecraft.world.entity.LivingEntity living ? living.getHealth() : -1)+" player="+p.getHealth()+
                        " blocking="+guard.getPersistentData().getBoolean("S2Blocking"));
        for (int i=YanExecutionRules.AT_IMPACT+1;i<YanExecutionRules.END;i++) yan.aiStep();
        h.assertTrue(yan.execTick()==-1,"Camera must release after execution");
    }
}
