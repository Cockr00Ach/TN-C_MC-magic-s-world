package com.tnc.tnc.skyacademy;

import com.tnc.tnc.life.routes.RouteContent;
import com.tnc.tnc.life.routes.RouteKind;
import com.tnc.tnc.life.routes.RouteNodeEntity;
import com.tnc.tnc.life.pasture.PastureAnimal;
import com.tnc.tnc.life.botanical.BotanicalPlantEntity;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.UUID;

/** Public utilities retain town protection except for the specific circuit leased to a learner. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class AcademyPracticeAccess {
    private AcademyPracticeAccess() {}

    public static boolean circuit(ServerPlayer player, BlockPos pos) {
        if (!AcademyLessons.leased(player,"workshop") || player.serverLevel()!=SkyIslandWorlds.island(player.server)) return false;
        BlockPos b=AcademyStations.base(player.server,"workshop");
        return b!=null && WorkshopCircuit.contains(b,pos);
    }

    public static boolean farmMachine(ServerPlayer player, BlockPos pos) {
        if (!AcademyLessons.leased(player,"farm") || player.serverLevel()!=SkyIslandWorlds.island(player.server)) return false;
        var base=AcademyStations.base(player.server,"farm");
        if (base==null || !player.serverLevel().hasChunkAt(pos)) return false;
        if (FarmExhibits.machine(player,base,pos)) return true;
        var entity=player.serverLevel().getBlockEntity(pos);
        if (pos.equals(base)) return entity instanceof BotanicalPlantEntity crop
                && crop.getPersistentData().getBoolean("SkyAcademy");
        if (pos.equals(base.east(4))) return entity instanceof RouteNodeEntity node && node.kind()==RouteKind.ANIMAL_COLLECTOR
                && player.getUUID().equals(node.owner) && node.getPersistentData().getBoolean("SkyAcademy");
        if (!AcademyStations.farmCollectorSlot(base,pos)) return false;
        if (entity instanceof RouteNodeEntity node && node.kind()==RouteKind.COLLECTOR && node.owner!=null) {
            return player.getUUID().equals(node.owner);
        }
        return expected(player,pos)!=null;
    }

    public static boolean farmAnimal(ServerLevel level, UUID owner, PastureAnimal animal) {
        if (!animal.getPersistentData().getBoolean("AcademyAnimal")) return false;
        var player=level.getServer().getPlayerList().getPlayer(owner);
        return player!=null && player.serverLevel()==level && farmAnimal(player,animal);
    }

    public static boolean farmAnimal(ServerPlayer player, PastureAnimal animal) {
        var level=player.serverLevel();
        if (animal.level()!=level || level!=SkyIslandWorlds.island(player.server)
                || !animal.getPersistentData().getBoolean("AcademyAnimal")
                || !AcademyLessons.leased(player,"farm")) return false;
        var base=AcademyStations.base(player.server,"farm");
        var pos=animal.blockPosition();
        return base!=null && base.east(4).distSqr(pos)<=12*12
                && com.tnc.tnc.home.HousingService.plotAt(level,pos)==null
                && !com.tnc.tnc.home.HousingService.isOwnedPosition(level,pos);
    }

    public static boolean farmBinding(ServerPlayer player, BlockPos collector, PastureAnimal animal) {
        var base=AcademyStations.base(player.server,"farm");
        return base!=null && base.east(4).equals(collector) && farmMachine(player,collector)
                && com.tnc.tnc.home.HousingService.plotAt(player.serverLevel(),collector)==null
                && !com.tnc.tnc.home.HousingService.isOwnedPosition(player.serverLevel(),collector)
                && farmAnimal(player,animal);
    }

    static Block expected(ServerPlayer player, BlockPos pos) {
        if ((!AcademyLessons.leased(player,"farm") && !AcademyLessons.leased(player,"workshop"))
                || player.serverLevel()!=SkyIslandWorlds.island(player.server)) return null;
        var lesson=AcademyLessons.data(player);
        if (!lesson.getBoolean("Practice")) return null;
        String site=lesson.getString("Active");
        boolean farm="farm".equals(site);
        if ((!farm && !"workshop".equals(site)) || !AcademyLessons.leased(player,site)) return null;
        var b=AcademyStations.base(player.server,site);
        if (b==null || !(farm ? AcademyStations.farmCollectorSlot(b,pos) : b.east(WorkshopCircuit.gap(player)).equals(pos))) return null;
        return RouteContent.NODES.get(farm ? RouteKind.COLLECTOR.id : RouteKind.WIRE.id).get();
    }

    public static boolean placement(ServerPlayer player, BlockPos pos, ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock()==expected(player,pos);
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) return;
        Block expected=expected(player,event.getPos());
        if (expected!=null && (!event.getPlacedBlock().is(expected)
                || AcademyLessons.data(player).getString("Active").equals("workshop")
                && !com.tnc.tnc.mana.sight.ManaSightServer.enabled(player))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void breakCollector(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()) return;
        if (expected(player,event.getPos())==RouteContent.NODES.get(RouteKind.COLLECTOR.id).get()
                && player.serverLevel().getBlockEntity(event.getPos()) instanceof RouteNodeEntity n
                && n.owner!=null && !player.getUUID().equals(n.owner)) event.setCanceled(true);
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void reserve(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isShiftKeyDown() || !event.getItemStack().isEmpty()
                || !circuit(player,event.getPos())) return;
        if (player.serverLevel().getBlockEntity(event.getPos()) instanceof RouteNodeEntity pool && pool.kind()==RouteKind.POOL) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || event.getUseItem()==Event.Result.DENY || !(event.getItemStack().getItem() instanceof BlockItem)) return;
        var stack=event.getItemStack();
        var ctx=new UseOnContext(player,event.getHand(),event.getHitVec());
        var pos=new BlockPlaceContext(ctx).getClickedPos();
        if (!placement(player,pos,stack) || player.getCooldowns().isOnCooldown(stack.getItem())
                || !player.serverLevel().mayInteract(player,pos) || !player.serverLevel().mayInteract(player,event.getPos())) return;
        if (AcademyLessons.data(player).getString("Active").equals("workshop")
                && !com.tnc.tnc.mana.sight.ManaSightServer.enabled(player)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("诺恩：打开魔力视野，先看清断口，再接上去。"),true);
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
            return;
        }
        // Clicking the neighbouring wire should insert the missing segment, not open a machine screen.
        event.setUseBlock(Event.Result.DENY);
        if (player.gameMode.getGameModeForPlayer()!=GameType.ADVENTURE) return;

        // Grant CanPlaceOn for this individual placement only. Forge still snapshots the
        // real block and invokes its placement events, including other mods' protection.
        var support=ForgeRegistries.BLOCKS.getKey(player.serverLevel().getBlockState(event.getPos()).getBlock());
        if (support==null) return;
        // A fresh stack also isolates the vanilla AdventureModeCheck cache. A previous
        // failed click may have cached false, and the original must not retain a true grant.
        ItemStack permitted=stack.copy();
        var list=new ListTag();
        list.add(StringTag.valueOf(support.toString()));
        permitted.getOrCreateTag().put("CanPlaceOn",list);
        player.setItemInHand(event.getHand(),permitted);
        try {
            var result=ForgeHooks.onPlaceItemIntoWorld(new UseOnContext(player,event.getHand(),event.getHitVec()));
            stack.setCount(permitted.getCount());
            event.setCanceled(true);
            event.setCancellationResult(result);
        } finally {
            player.setItemInHand(event.getHand(),stack);
        }
    }
}
