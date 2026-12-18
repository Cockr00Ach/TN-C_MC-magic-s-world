package com.tnc.tnc.journey;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc")
public final class WindwardTravel {
    private static final String COMPASS = "TncWindwardCompass";
    private static final String RETURN = "TncWindwardReturn";
    private static final ResourceKey<Level> ISLES = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath("tnc", "windward_isles"));
    private static final BlockPos LANDING_COLUMN = new BlockPos(8, 0, 8);

    private static final class Landing extends SavedData {
        private BlockPos platform;

        private static Landing load(CompoundTag tag) {
            var data = new Landing();
            if (tag.contains("Platform")) data.platform = BlockPos.of(tag.getLong("Platform"));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (platform != null) tag.putLong("Platform", platform.asLong());
            return tag;
        }
    }

    private WindwardTravel() {}

    private static Landing landing(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Landing::load, Landing::new, "tnc_windward_landing");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void returnStone(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND
                || player.isPassenger() || player.isSpectator() || !player.level().dimension().equals(ISLES)) return;
        if (!isReturnStone(player.serverLevel(), event.getPos())) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        returnToOrigin(player);
    }

    @SubscribeEvent
    public static void protectReturn(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(ISLES)
                && isReturnStone(level, event.getPos())) event.setCanceled(true);
    }

    private static boolean isReturnStone(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.LODESTONE)) return false;
        var platform = landing(level).platform;
        return platform != null && pos.equals(platform.north().above());
    }

    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickItem event) {
        var stack = event.getItemStack();
        if (event.getHand() != InteractionHand.MAIN_HAND || !stack.is(Items.COMPASS)
                || stack.getTag() == null || !stack.getTag().getBoolean(COMPASS)) return;
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.isPassenger() || player.getCooldowns().isOnCooldown(Items.COMPASS)) return;
        var isles = player.server.getLevel(ISLES);
        if (isles == null) {
            player.sendSystemMessage(Component.literal("这枚罗盘还没有找到迎风群岛。"));
            return;
        }
        player.getCooldowns().addCooldown(Items.COMPASS, 60);
        if (player.serverLevel() == isles) returnToOrigin(player);
        else visit(player, isles);
    }

    private static void visit(ServerPlayer player, ServerLevel isles) {
        var landing = landing(isles);
        if (landing.platform == null) {
            isles.getChunkAt(LANDING_COLUMN);
            int surface = isles.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LANDING_COLUMN.getX(), LANDING_COLUMN.getZ());
            int safeHeight = Math.max(136, Math.min(surface + 6, isles.getMaxBuildHeight() - 8));
            landing.platform = LANDING_COLUMN.atY(safeHeight);
            landing.setDirty();
        }
        var platform = landing.platform;
        isles.getChunkAt(platform);
        for (BlockPos tile : BlockPos.betweenClosed(platform.offset(-2, 0, -2), platform.offset(2, 0, 2))) {
            if (isles.isEmptyBlock(tile)) isles.setBlockAndUpdate(tile, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        var marker = platform.north().above();
        if (isles.isEmptyBlock(marker)) isles.setBlockAndUpdate(marker, Blocks.LODESTONE.defaultBlockState());
        BlockPos feet = findArrival(player, isles, platform);
        if (feet == null) {
            player.sendSystemMessage(Component.literal("迎风群岛的落台目前被堵住了。"));
            return;
        }
        var remembered = new CompoundTag();
        remembered.putString("Dimension", player.level().dimension().location().toString());
        remembered.putLong("Pos", player.blockPosition().asLong());
        player.teleportTo(isles, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, 6);
        if (player.serverLevel() == isles) {
            player.getPersistentData().put(RETURN, remembered);
            player.sendSystemMessage(Component.literal("现在在迎风群岛。用罗盘或右键落台上的磁石都能返回。"));
        }
    }

    private static BlockPos findArrival(ServerPlayer player, ServerLevel level, BlockPos platform) {
        for (BlockPos pos : BlockPos.withinManhattan(platform.above(), 2, 0, 2)) {
            BlockPos support = pos.below();
            if (!level.getBlockState(support).isFaceSturdy(level, support, Direction.UP)) continue;
            var relative = player.getBoundingBox().move(-player.getX(), -player.getY(), -player.getZ());
            var arrival = relative.move(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (level.noCollision(arrival) && !level.containsAnyLiquid(arrival)) return pos.immutable();
        }
        return null;
    }

    private static void returnToOrigin(ServerPlayer player) {
        var mark = player.getPersistentData().getCompound(RETURN);
        var location = ResourceLocation.tryParse(mark.getString("Dimension"));
        ServerLevel home = location == null ? null
                : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, location));
        BlockPos feet = BlockPos.of(mark.getLong("Pos"));
        if (home == null || home.dimension().equals(ISLES) || !home.getWorldBorder().isWithinBounds(feet)) {
            home = player.server.overworld();
            feet = home.getSharedSpawnPos();
        }
        home.getChunkAt(feet);
        if (!home.isEmptyBlock(feet) || !home.isEmptyBlock(feet.above()) || home.isEmptyBlock(feet.below())) {
            feet = home.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet);
        }
        player.teleportTo(home, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYRot(), player.getXRot());
        if (player.serverLevel() == home) player.getPersistentData().remove(RETURN);
    }
}

