package com.tnc.tnc.library;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/** Spatial contract shared by the library's block-built reading bays and its visitor interactions. */
@Mod.EventBusSubscriber(modid = "tnc", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AstralHall {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("tnc", "astral_library");
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, ID);
    public static final BlockPos ENTRY = new BlockPos(0, 65, 35);
    public static final BlockPos ARCHMAGE = new BlockPos(-5, 65, 29);
    private static final List<String> WEST = List.of("water", "wind", "light");
    private static final List<String> EAST = List.of("fire", "earth", "lightning");
    private static final List<String> LABELS = List.of("water", "fire", "wind", "earth", "light",
            "lightning", "dark", "tutorial", "exit", "ancient", "time");
    static Block CORE;
    public static net.minecraft.world.level.block.entity.BlockEntityType<Orrery> ORRERY;
    private AstralHall() {}

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.CHUNK_GENERATOR, lookup -> lookup.register(ID, AstralHallGenerator.CODEC));
        event.register(Registries.BLOCK, lookup -> {
            CORE = new CoreBlock();
            lookup.register(id("core"), CORE);
            for (String decoration : List.of("folios", "folios_open", "reading_lamp")) {
                BlockBehaviour.Properties props = BlockBehaviour.Properties.copy(Blocks.DARK_OAK_PLANKS).noOcclusion().noCollission();
                if (decoration.equals("reading_lamp")) props.lightLevel(state -> 14);
                lookup.register(id(decoration), new Block(props));
            }
            for (int tile = 0; tile < 9; tile++) {
                lookup.register(id("rose_" + tile), new Block(BlockBehaviour.Properties.copy(Blocks.GLASS).noOcclusion().noCollission()));
            }
            for (String name : LABELS) {
                var props = BlockBehaviour.Properties.copy(Blocks.DARK_OAK_WOOD).lightLevel(state -> 6);
                boolean crest = WEST.contains(name) || EAST.contains(name) || name.equals("dark");
                lookup.register(id("plate_" + name), crest ? new Block(props.noOcclusion().noCollission()) : new Block(props));
            }
            for (int variant = 0; variant < 6; variant++) {
                lookup.register(id("books_" + variant), new Block(BlockBehaviour.Properties.copy(Blocks.BOOKSHELF)));
            }
        });
    }

    private static final class CoreBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
        CoreBlock() { super(BlockBehaviour.Properties.copy(Blocks.SHROOMLIGHT).noOcclusion().lightLevel(state -> 15)); }
        @Override public Orrery newBlockEntity(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            return new Orrery(pos, state);
        }
    }

    public static final class Orrery extends net.minecraft.world.level.block.entity.BlockEntity {
        public Orrery(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) { super(ORRERY, pos, state); }
        @Override public net.minecraft.world.phys.AABB getRenderBoundingBox() {
            return new net.minecraft.world.phys.AABB(worldPosition).inflate(9);
        }
    }

    @SubscribeEvent
    public static void registerCore(RegisterEvent event) {
        event.register(Registries.BLOCK_ENTITY_TYPE, lookup -> {
            ORRERY = net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(Orrery::new, CORE).build(null);
            lookup.register(id("core"), ORRERY);
        });
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("tnc", "astral_" + name);
    }

    /** Returns a catalogue key on the full bookcase, including its carved frame, or null in circulation space. */
    public static String shelfAt(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (y < 65 || y > 84 || y == 76) return null;
        if (Math.abs(x) >= 27 && Math.abs(x) <= 28 && Math.abs(z + 32) <= 4 && y < 82)
            return x < 0 ? "ancient" : "time";
        if (Math.abs(x) <= 7 && z >= -37 && z <= -35 && y <= 73) return "dark";
        int distance = Math.abs(x);
        if (distance < 24 || distance > 29) return null;
        for (int bay = 0; bay < 3; bay++) {
            int offset = Math.abs(z - (17 - 17 * bay));
            boolean lamp = distance == 24 && offset == 4 && (y == 70 || y == 82);
            if (offset <= 6 && (distance >= 25 || lamp)) return (x < 0 ? WEST : EAST).get(bay);
        }
        return null;
    }
}