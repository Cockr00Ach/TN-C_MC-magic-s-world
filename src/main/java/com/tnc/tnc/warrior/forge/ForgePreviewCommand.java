package com.tnc.tnc.warrior.forge;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tnc.tnc.npc.CavaNpcEntity;
import com.tnc.tnc.npc.TNNpcs;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** A deliberately isolated, repeat-safe workshop for native first-person visual testing. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class ForgePreviewCommand {
    private static final String DATA_KEY = "tnc_forge_preview_workshop";
    private static final String FIXTURE_TAG = "tnc_forge_preview_fixture";
    private static final int[] SAMPLE_X = {-4, -1, 2, 5};

    private ForgePreviewCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tncforge")
                .then(Commands.literal("locate").executes(context -> IslandSmithy.locate(context.getSource())))
                .then(Commands.literal("visit").executes(context -> IslandSmithy.visit(context.getSource())))
                .then(Commands.literal("reclaim").executes(context -> IslandSmithy.reclaim(context.getSource())))
                .then(Commands.literal("preview").requires(source -> source.hasPermission(2))
                        .executes(ForgePreviewCommand::preview)));
    }

    private static int preview(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        String worldName = source.getServer().getWorldData().getLevelName();
        if (!allowedWorldName(worldName) || !source.getLevel().dimension().equals(Level.OVERWORLD)) {
            source.sendFailure(Component.literal(
                    "正式天空岛工坊请用 /tncforge locate，上岛后用 /tncforge visit。预览命令仅用于专用验收世界。"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        PreviewState state = level.getDataStorage().computeIfAbsent(
                PreviewState::load, PreviewState::new, DATA_KEY);
        boolean created = !state.built;
        if (created) {
            // The level name gate above is checked before any terrain, entity or inventory write.
            state.floorY = Math.max(level.getMinBuildHeight() + 2,
                    level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0) - 1);
            source.sendSuccess(() -> Component.literal(
                    "正在搭建专用预览工坊：只替换原点附近 x=-6..7、z=-6..11 的固定测试区。"), false);
            buildWorkshop(level, state.floorY);
            seedSampleStations(level, player, state.floorY);
            stockSupplies(level, state.floorY);
            state.built = true;
            state.setDirty();
        } else {
            upgradePreviewSmith(level, state.floorY);
        }
        for (var pos : java.util.List.of(new BlockPos(-1,state.floorY+1,-1),new BlockPos(2,state.floorY+1,1))) {
            if (level.isEmptyBlock(pos)) station(level,pos.getX(),pos.getY(),pos.getZ(),
                    pos.getX()<0 ? WarriorForgeContent.BELLOWS : WarriorForgeContent.PRESS);
        }
        if (state.supplied.add(player.getUUID())) {
            giveStarterKit(player);
            state.setDirty();
        }
        boolean hasHammer = equipExistingHammer(player);
        level.setDayTime(12000L);
        level.setWeatherParameters(60000, 0, false, false);
        player.teleportTo(level, .5, state.floorY + 1.0, 2.2, 180.0F, 17.0F);
        player.fallDistance = 0;
        player.inventoryMenu.broadcastChanges();
        source.sendSuccess(() -> Component.literal(created
                ? "预览工坊已就绪：左炉、中砧、右槽；身后展示廊有四种可直接试打的热坯。"
                : "已回到预览工坊；保留现有坯料、成品和箱中物资，没有重置或重复发放。"), false);
        player.sendSystemMessage(Component.literal(
                "先到左侧炉口，手持四块铁锭右键投入。放好后去炉旁压风箱。"));
        player.sendSystemMessage(Component.literal(hasHammer
                ? "主手已装备锻造锤。看坯身的厚处，按住，到金带松手。"
                : "未找到背包中的锻造锤；请从左侧物资箱取备用锤。"));
        return 1;
    }

    static boolean allowedWorldName(String worldName) {
        return worldName != null && (worldName.startsWith("TNC Forge Preview")
                || worldName.startsWith("铁匠工坊验收"));
    }

    private static void buildWorkshop(ServerLevel level, int y) {
        // A bounded initial build only. Repeating the command never clears a partly forged workpiece.
        for (int x = -6; x <= 7; x++) {
            for (int z = -6; z <= 11; z++) {
                for (int dy = 1; dy <= 8; dy++) put(level, x, y + dy, z, Blocks.AIR);
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean edge = Math.abs(x) == 5 || Math.abs(z) == 5;
                Block paving = edge ? Blocks.POLISHED_DEEPSLATE
                        : Math.floorMod(x * 11 + z * 7, 17) == 0 ? Blocks.CRACKED_STONE_BRICKS
                        : Math.floorMod(x * 13 + z * 3, 13) == 0 ? Blocks.ANDESITE : Blocks.STONE_BRICKS;
                put(level, x, y - 1, z, Blocks.COBBLESTONE);
                put(level, x, y, z, paving);
            }
        }
        // A shallow apron leaves the main U-shaped workspace free of the four sample benches.
        for (int x = -5; x <= 6; x++) for (int z = 6; z <= 10; z++) {
            put(level, x, y - 1, z, Blocks.COBBLESTONE);
            put(level, x, y, z, x == -5 || x == 6 || z == 10
                    ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS);
        }
        for (int x = -5; x <= 5; x++) for (int dy = 1; dy <= 3; dy++) {
            boolean window = x >= -1 && x <= 1 && dy >= 2;
            if (!window) put(level, x, y + dy, -5,
                    Math.floorMod(x + dy, 5) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
        }
        for (int z = -4; z <= 1; z++) for (int dy = 1; dy <= 3; dy++) {
            put(level, -5, y + dy, z, dy == 1 ? Blocks.COBBLED_DEEPSLATE : Blocks.STONE_BRICKS);
            put(level, 5, y + dy, z, dy == 1 ? Blocks.COBBLED_DEEPSLATE : Blocks.STONE_BRICKS);
        }
        BlockState logX = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        BlockState logZ = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        for (int x : new int[]{-5, 5}) for (int z : new int[]{-4, 3})
            for (int dy = 1; dy <= 4; dy++) put(level, x, y + dy, z, Blocks.STRIPPED_DARK_OAK_LOG);
        for (int x = -5; x <= 5; x++) {
            put(level, x, y + 4, -5, logX);
            put(level, x, y + 4, -1, logX);
        }
        for (int z = -4; z <= 3; z++) {
            put(level, -5, y + 4, z, logZ);
            put(level, 5, y + 4, z, logZ);
        }
        BlockState roof = Blocks.DARK_OAK_SLAB.defaultBlockState()
                .setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= -2; z++)
            put(level, x, y + 5, z, roof);
        for (int x : new int[]{-4, 4}) {
            put(level, x, y + 3, -1, Blocks.CHAIN);
            put(level, x, y + 2, -1, Blocks.LANTERN.defaultBlockState()
                    .setValue(BlockStateProperties.HANGING, true));
        }
        put(level, -4, y + 1, 4, Blocks.LANTERN);
        put(level, 4, y + 1, 4, Blocks.LANTERN);

        // Dark stone behind the actual hearth gives it a believable fire wall and smoke path.
        for (int dy = 1; dy <= 4; dy++) for (int x = -3; x <= -1; x++)
            put(level, x, y + dy, -4, Blocks.DEEPSLATE_BRICKS);
        for (int dy = 4; dy <= 7; dy++) {
            put(level, -2, y + dy, -4, Blocks.DEEPSLATE_TILES);
            put(level, -2, y + dy, -3, Blocks.DEEPSLATE_TILES);
        }
        put(level, -2, y + 1, -2, Blocks.CAMPFIRE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        station(level, -2, y + 1, -1, WarriorForgeContent.HEARTH);
        station(level, 0, y + 1, 0, WarriorForgeContent.ANVIL);
        station(level, 2, y + 1, -1, WarriorForgeContent.BATH);
        if (level.getBlockEntity(new BlockPos(2, y + 1, -1)) instanceof WarriorForgeEntity bath) {
            bath.water = 10;
            bath.changed();
        }

        // Practical storage: lid clearance is deliberately left above the real supply chest.
        put(level, -4, y + 1, 2, Blocks.CHEST.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        put(level, -4, y + 1, -2, Blocks.BARREL.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        put(level, -4, y + 2, -2, Blocks.BARREL.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        put(level, -4, y + 2, -1, Blocks.DARK_OAK_PLANKS);
        sign(level, -4, y + 2, 0, "锻造物资", "一份料，一把兵", "空手搬运工件", "持锤操作工位");

        // Fixed display fixtures are spawned once; repeating the command cannot mint weapons.
        for (int x = 2; x <= 4; x++) put(level, x, y + 2, -5, Blocks.DARK_OAK_PLANKS);
        fixture(level, new BlockPos(2, y + 2, -4), Direction.SOUTH, WarriorForgeContent.HAMMER);
        fixture(level, new BlockPos(3, y + 2, -4), Direction.SOUTH, Items.SHEARS);
        fixture(level, new BlockPos(4, y + 2, -4), Direction.SOUTH, Items.IRON_AXE);
        for (int z = 0; z <= 3; z++) {
            put(level, 5, y + 1, z, Blocks.DARK_OAK_PLANKS);
            put(level, 5, y + 2, z, Blocks.DARK_OAK_PLANKS);
        }
        fixture(level, new BlockPos(4, y + 2, 0), Direction.WEST, item("han_iron_jian"));
        fixture(level, new BlockPos(4, y + 2, 1), Direction.WEST, item("crescent_guandao"));
        fixture(level, new BlockPos(4, y + 2, 2), Direction.WEST, item("red_tassel_spear"));
        fixture(level, new BlockPos(4, y + 2, 3), Direction.WEST, item("iron_jian_mace"));

        for (int i = 0; i < SAMPLE_X.length; i++) {
            int x = SAMPLE_X[i];
            put(level, x, y + 1, 6, Blocks.DARK_OAK_PLANKS);
            put(level, x, y + 2, 6, Blocks.DARK_OAK_PLANKS);
            station(level, x, y + 1, 8, WarriorForgeContent.ANVIL);
            ForgePattern pattern = ForgePattern.values()[i];
            sign(level, x, y + 2, 7, pattern.title, "热坯已上砧", "持锤按引导试打", pattern.poseName());
            if (i == 0 || i == 3) put(level, x, y + 3, 6, Blocks.LANTERN);
        }
        spawnPreviewSmith(level, y);
    }

    private static boolean spawnPreviewSmith(ServerLevel level, int y) {
        CavaNpcEntity smith = TNNpcs.CAVA.get().create(level);
        if (smith == null) return false;
        smith.setNoAi(true);
        smith.setInvulnerable(true);
        smith.setPersistenceRequired();
        smith.setCustomName(Component.literal("铁匠 · 工位预览"));
        smith.setCustomNameVisible(true);
        smith.addTag(FIXTURE_TAG);
        smith.addTag(CavaNpcEntity.PREVIEW_SMITH_TAG);
        smith.moveTo(-3.5, y + 1.0, .75, -65.0F, 0.0F);
        smith.setYHeadRot(-65.0F);
        smith.setYBodyRot(-65.0F);
        return level.addFreshEntity(smith);
    }

    /** Upgrade only the old preview mannequin at its original post, on an explicit return visit. */
    private static void upgradePreviewSmith(ServerLevel level, int y) {
        var post = new AABB(-4.25, y + .5, 0, -2.75, y + 3.0, 1.5);
        var old = level.getEntitiesOfClass(Villager.class, post, npc ->
                npc.getType() == EntityType.VILLAGER && npc.getTags().contains(FIXTURE_TAG)
                && npc.getVillagerData().getProfession() == VillagerProfession.WEAPONSMITH
                && npc.hasCustomName() && "铁匠 · 工位预览".equals(npc.getCustomName().getString()));
        if (old.size() != 1) return;
        var replacement = level.getEntitiesOfClass(CavaNpcEntity.class, post,
                npc -> npc.getTags().contains(CavaNpcEntity.PREVIEW_SMITH_TAG));
        if (!replacement.isEmpty() || spawnPreviewSmith(level, y)) old.get(0).discard();
    }

    private static void seedSampleStations(ServerLevel level, ServerPlayer player, int y) {
        for (int i = 0; i < SAMPLE_X.length; i++) {
            BlockPos pos = new BlockPos(SAMPLE_X[i], y + 1, 8);
            if (!(level.getBlockEntity(pos) instanceof WarriorForgeEntity anvil)) continue;
            ItemStack billet = new ItemStack(WarriorForgeContent.BILLET);
            CompoundTag tag = billet.getOrCreateTag();
            tag.putUUID("Maker", player.getUUID());
            tag.putString("MakerName", player.getGameProfile().getName());
            tag.putUUID("WorkId", UUID.randomUUID());
            ForgeSession session = new ForgeSession(ForgePattern.values()[i]);
            session.handForged = true; session.firePhase = ForgeSession.FIRE_TARGET;
            session.heat = 750;
            session.takeFromFire();
            session.strokes = 0;
            anvil.owner = player.getUUID();
            anvil.work = billet;
            anvil.session = session;
            anvil.selected = i;
            anvil.changed(); // Persist the same session on the physical billet for safe pickup/save.
        }
    }

    private static void stockSupplies(ServerLevel level, int y) {
        if (!(level.getBlockEntity(new BlockPos(-4, y + 1, 2)) instanceof Container chest)) return;
        ItemStack[] contents = {
                new ItemStack(WarriorForgeContent.HAMMER), new ItemStack(Items.IRON_INGOT, 64),
                new ItemStack(Items.WATER_BUCKET),
                new ItemStack(WarriorForgeContent.SWORD_GRIP, 4),
                new ItemStack(WarriorForgeContent.LONG_GRIP, 4),
                new ItemStack(WarriorForgeContent.MACE_GRIP, 4),
                stack("spirit_iron", 8), stack("radiant_gold", 8)
        };
        for (int slot = 0; slot < contents.length; slot++) if (!contents[slot].isEmpty())
            chest.setItem(slot, contents[slot]);
        chest.setChanged();
    }

    private static void giveStarterKit(ServerPlayer player) {
        give(player, new ItemStack(WarriorForgeContent.HAMMER));
        give(player, new ItemStack(Items.IRON_INGOT, 32));
        give(player, new ItemStack(Items.WATER_BUCKET));
        give(player, new ItemStack(WarriorForgeContent.SWORD_GRIP, 2));
        give(player, new ItemStack(WarriorForgeContent.LONG_GRIP, 2));
        give(player, new ItemStack(WarriorForgeContent.MACE_GRIP, 2));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static boolean equipExistingHammer(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (!inventory.getItem(slot).is(WarriorForgeContent.HAMMER)) continue;
            if (slot < 9) inventory.selected = slot;
            else {
                ItemStack originalHand = inventory.getItem(inventory.selected);
                inventory.setItem(inventory.selected, inventory.getItem(slot));
                inventory.setItem(slot, originalHand);
            }
            return true;
        }
        return false;
    }

    private static Item item(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id(path));
        return item == null ? Items.AIR : item;
    }

    private static ItemStack stack(String path, int count) {
        Item item = item(path);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    private static void station(ServerLevel level, int x, int y, int z, Block block) {
        put(level, x, y, z, block.defaultBlockState().setValue(WarriorForgeBlock.FACING, Direction.SOUTH));
    }

    private static void fixture(ServerLevel level, BlockPos pos, Direction facing, Item item) {
        if (item == null || item == Items.AIR) return;
        ItemFrame frame = new ItemFrame(level, pos, facing);
        frame.setItem(new ItemStack(item), false);
        // 1.20.1 exposes Fixed through saved data rather than a public setter.
        CompoundTag data = frame.saveWithoutId(new CompoundTag());
        data.putBoolean("Fixed", true);
        frame.load(data);
        frame.addTag(FIXTURE_TAG);
        frame.setInvulnerable(true);
        level.addFreshEntity(frame);
    }

    private static void sign(ServerLevel level, int x, int y, int z, String first,
                             String second, String third, String fourth) {
        BlockPos pos = new BlockPos(x, y, z);
        put(level, x, y, z, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            sign.setText(sign.getFrontText().setMessage(0, Component.literal(first))
                    .setMessage(1, Component.literal(second))
                    .setMessage(2, Component.literal(third))
                    .setMessage(3, Component.literal(fourth)), true);
            sign.setWaxed(true);
            sign.setChanged();
            level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
        }
    }

    private static void put(ServerLevel level, int x, int y, int z, Block block) {
        put(level, x, y, z, block.defaultBlockState());
    }

    private static void put(ServerLevel level, int x, int y, int z, BlockState block) {
        level.setBlock(new BlockPos(x, y, z), block, Block.UPDATE_CLIENTS);
    }

    private static final class PreviewState extends SavedData {
        private boolean built;
        private int floorY;
        private final Set<UUID> supplied = new HashSet<>();

        private static PreviewState load(CompoundTag tag) {
            PreviewState state = new PreviewState();
            state.built = tag.getBoolean("Built");
            state.floorY = tag.getInt("FloorY");
            ListTag list = tag.getList("Supplied", 8);
            for (int i = 0; i < list.size(); i++) {
                try { state.supplied.add(UUID.fromString(list.getString(i))); }
                catch (IllegalArgumentException ignored) { /* A malformed marker cannot grant operator access. */ }
            }
            return state;
        }

        @Override public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("Built", built);
            tag.putInt("FloorY", floorY);
            ListTag suppliedPlayers = new ListTag();
            for (UUID uuid : supplied) suppliedPlayers.add(StringTag.valueOf(uuid.toString()));
            tag.put("Supplied", suppliedPlayers);
            return tag;
        }
    }
}
