package com.tnc.tnc.library;

import com.tnc.tnc.adventure.ElementWands;
import com.tnc.tnc.combat.DownedCombat;
import com.tnc.tnc.journey.JourneyData;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.MagicStone;
import com.tnc.tnc.tavern.TavernOpening;
import com.tnc.tnc.world.SkyhavenArrival;
import com.tnc.tnc.world.skyhaven.SkyhavenContent;
import com.tnc.tnc.world.yan.YanPrologue;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static net.minecraft.commands.Commands.literal;

@Mod.EventBusSubscriber(modid = "tnc")
public final class LibraryAccess {
    private static final String INVITED = "AstralLibraryInvitationV2";
    private LibraryAccess() {}

    public static String recommend(ServerPlayer p) {
        var data = MagicStone.getOrNull(p);
        Element choice = p.getMainHandItem().getItem() instanceof ElementWands.Wand wand
                ? wand.design.element() : Element.WATER;
        if (data != null) for (Element element : Element.values()) {
            if (data.getAffinity(element) > data.getAffinity(choice)) choice = element;
        }
        return choice.id();
    }

    private static boolean holdingWand(Player player) {
        var item = player.getMainHandItem().getItem();
        return item instanceof ElementWands.Wand || item == net.minecraftforge.registries.ForgeRegistries.ITEMS
                .getValue(com.tnc.tnc.magic.compat.SpellEngineBridge.WAND);
    }

    static boolean publicWorld(Level level) {
        return level.dimension().equals(Level.OVERWORLD) || level.dimension().equals(SkyhavenContent.KEY);
    }

    static boolean canDepart(ServerPlayer p) {
        if (!publicWorld(p.level()) || DownedCombat.isDowned(p) || TavernOpening.active(p)
                || SkyhavenArrival.active(p) || YanPrologue.active(p) || p.isSleeping()) {
            return false;
        }
        return p.isAlive() && !recentFight(p.tickCount, p.getLastHurtByMob(), p.getLastHurtByMobTimestamp())
                && !recentFight(p.tickCount, p.getLastHurtMob(), p.getLastHurtMobTimestamp());
    }

    // HurtByTimestamp survives logout, but the entity tick clock and opponent reference do not.
    private static boolean recentFight(int now, net.minecraft.world.entity.LivingEntity opponent, int hit) {
        return opponent != null && now >= hit && now - hit <= 100;
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        var dispatcher = event.getDispatcher();
        dispatcher.register(literal("书库").executes(c -> directions(c.getSource().getPlayerOrException())));
        dispatcher.register(literal("tnc").then(literal("library")
                .executes(c -> directions(c.getSource().getPlayerOrException()))));
    }

    private static int directions(ServerPlayer player) {
        String text = player.level().dimension().equals(AstralHall.KEY)
                ? "前厅的星穹大法师可以送你回到来处。右键与他交谈。"
                : "前往" + ZhuangLibraryDoor.directions(SkyIslandWorlds.island(player.server)) + "，右键书架即可入馆。";
        player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GOLD));
        return 1;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void read(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var player = event.getEntity();
        boolean inside = level.dimension().equals(AstralHall.KEY);
        String shelf = inside ? AstralHall.shelfAt(event.getPos()) : null;
        boolean doorway = !inside && ZhuangLibraryDoor.matches(level, event.getPos());
        if (shelf == null && !doorway) return;
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return;
        if (doorway) {
            LibraryTravel.toggle(p);
        } else if (!published(shelf)) {
            p.displayClientMessage(Component.literal(shelfLabel(shelf) + " · 此馆尚未收录术卷"), true);
        } else {
            LibraryNetwork.open(p, shelf);
        }
    }

    private static boolean published(String key) {
        return !LibraryCatalog.entries(key).isEmpty();
    }

    private static String shelfLabel(String key) {
        String title = LibraryCatalog.title(key);
        if (!title.isEmpty()) return title;
        return switch (key) {
            case "ancient" -> "远古典藏";
            case "time" -> "时序典藏";
            default -> "待编书目";
        };
    }

    @SubscribeEvent
    public static void guide(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.level().dimension().equals(AstralHall.KEY)) {
            if (p.tickCount % 16 != 0) return;
            if (p.getY() < 51) {
                LibraryTravel.returnToEntrance(p);
                return;
            }
            var hit = p.pick(4.5, 1, false);
            if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult block) {
                String shelf = AstralHall.shelfAt(block.getBlockPos());
                if (shelf != null) {
                    String label = shelfLabel(shelf) + (!published(shelf) ? " · 待典藏" : " · 右键阅读");
                    p.displayClientMessage(Component.literal(label).withStyle(ChatFormatting.GOLD), true);
                }
            }
            return;
        }
        if (p.tickCount % 100 != 0 || p.getPersistentData().getBoolean(INVITED) || !publicWorld(p.level())) return;
        var journey = JourneyData.get(p.server);
        var record = journey.player(p.getUUID());
        if (record.getBoolean(INVITED)) {
            p.getPersistentData().putBoolean(INVITED, true);
            return;
        }
        if ((!record.getBoolean("Named") && !holdingWand(p))
                || !canDepart(p)) return;
        p.sendSystemMessage(Component.literal("星穹大书库来函　").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("为你荐读《" + LibraryCatalog.title(recommend(p)) + "》。")
                        .withStyle(ChatFormatting.WHITE))
                .append(Component.literal("〔查看入馆路线〕").withStyle(style -> style.withColor(ChatFormatting.AQUA)
                        .withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tnc library")))));
        p.sendSystemMessage(Component.literal("庄鹊让在天空岛图书馆等你。右键她身后的书架，就能抵达星穹大书库。").withStyle(ChatFormatting.GRAY));
        record.putBoolean(INVITED, true);
        journey.setDirty();
        p.getPersistentData().putBoolean(INVITED, true);
    }

    @SubscribeEvent
    public static void preserveShelf(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && level.dimension().equals(AstralHall.KEY)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void preserveHall(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && level.dimension().equals(AstralHall.KEY)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void guardBlast(ExplosionEvent.Detonate event) {
        if (event.getLevel().dimension().equals(AstralHall.KEY)) event.getAffectedBlocks().clear();
    }
}
