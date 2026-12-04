package com.tnc.tnc.skyacademy;

import com.tnc.tnc.life.botanical.BotanicalContent;
import com.tnc.tnc.life.botanical.BotanicalBlock;
import com.tnc.tnc.life.botanical.BotanicalPlantEntity;
import com.tnc.tnc.life.botanical.BotanicalSpecies;
import com.tnc.tnc.life.routes.RouteContent;
import com.tnc.tnc.life.routes.RouteKind;
import com.tnc.tnc.life.routes.RouteNodeEntity;
import com.tnc.tnc.life.routes.RouteSources;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The two prepared garden beds use the same plant production and collectors as ordinary farms. */
public final class FarmExhibits {
    private static final String DISPLAY = "AcademyGardenDisplay";
    public record Bed(BlockPos offset, BotanicalSpecies species) {}
    public static final List<Bed> BEDS=List.of(
            new Bed(new BlockPos(0,0,3),BotanicalSpecies.ECHO_BEAN),
            new Bed(new BlockPos(3,0,3),BotanicalSpecies.HONEY_CLUSTER));

    private FarmExhibits() {}

    static void tend(ServerPlayer player, BlockPos base) {
        tend(player,base,false);
    }

    static void tend(ServerPlayer player, BlockPos base, boolean rehearse) {
        var level=player.serverLevel();
        if (!(level.getBlockEntity(base) instanceof BotanicalPlantEntity wind)
                || !wind.getPersistentData().getBoolean("SkyAcademy") || !player.getUUID().equals(wind.owner)) return;
        for (var bed : BEDS) {
            var at=base.offset(bed.offset());
            if (!level.hasChunkAt(at) || !level.hasChunkAt(at.east())) continue;
            var cropAt=level.getBlockEntity(at);
            var collectorAt=level.getBlockEntity(at.east());
            if (!clearForDisplay(level.getBlockState(at),cropAt) || !clearForDisplay(level.getBlockState(at.east()),collectorAt)
                    || level.getBlockEntity(at.below())!=null && !level.getBlockState(at.below()).is(RouteContent.SOIL.get())) continue;
            if (!(cropAt instanceof BotanicalPlantEntity)) {
                var soil=level.getBlockState(at.below());
                if (!soil.is(net.minecraft.tags.BlockTags.DIRT) && !soil.is(Blocks.MOSS_BLOCK)
                        && !soil.is(Blocks.MOSSY_STONE_BRICKS) && !soil.is(RouteContent.SOIL.get())) continue;
                level.setBlock(at.below(),RouteContent.SOIL.get().defaultBlockState(),3);
                level.setBlock(at,BotanicalContent.BLOCKS.get(bed.species().id).defaultBlockState().setValue(BotanicalBlock.AGE,3),3);
            }
            if (!(level.getBlockEntity(at) instanceof BotanicalPlantEntity crop)) continue;
            if (!player.getUUID().equals(crop.owner) || !crop.getPersistentData().getBoolean(DISPLAY)) {
                crop.owner=player.getUUID();
                crop.wild=false;
                crop.growth=crop.species().firstTicks;
                crop.getPersistentData().putBoolean(DISPLAY,true);
                crop.getPersistentData().putBoolean("SkyAcademy",true);
                crop.changed();
            }
            RouteNodeEntity collector;
            if (collectorAt instanceof RouteNodeEntity existing) collector=existing;
            else collector=AcademyStations.node(player,at.east(),RouteKind.COLLECTOR);
            if (!player.getUUID().equals(collector.owner) || !collector.getPersistentData().getBoolean(DISPLAY)) {
                collector.owner=player.getUUID();
                collector.getPersistentData().putBoolean(DISPLAY,true);
                collector.setChanged();
            }
            if (rehearse) collector.extract(collector.mana);
            if (crop.species()==BotanicalSpecies.ECHO_BEAN && crop.getPersistentData().getInt("BeanSeconds")==0 && collector.mana<95) {
                crop.note(4);
                crop.note(11);
                crop.note(16);
                RouteSources.feedBotanical(crop,player,new ItemStack(BotanicalContent.PRODUCTS.get(crop.species().product)));
            } else if (crop.species()==BotanicalSpecies.HONEY_CLUSTER && crop.getPersistentData().getInt("HoneySeconds")==0 && collector.mana<95) {
                crop.pollinations=3; // The keeper has already pollinated this exhibit for the demonstration.
                RouteSources.feedBotanical(crop,player,new ItemStack(BotanicalContent.PRODUCTS.get(crop.species().product)));
                crop.changed();
            }
            decorate(player,at.west(),bed.species()==BotanicalSpecies.ECHO_BEAN
                    ? Blocks.NOTE_BLOCK.defaultBlockState() : Blocks.BEE_NEST.defaultBlockState());
        }
    }

    private static boolean clearForDisplay(BlockState state, net.minecraft.world.level.block.entity.BlockEntity entity) {
        return state.canBeReplaced() || entity!=null && entity.getPersistentData().getBoolean(DISPLAY);
    }

    private static void decorate(ServerPlayer player, BlockPos at, BlockState state) {
        var level=player.serverLevel();
        if (level.hasChunkAt(at) && level.getBlockState(at).isAir()
                && level.getBlockState(at.below()).isFaceSturdy(level,at.below(),net.minecraft.core.Direction.UP)) {
            level.setBlock(at,state,3);
        }
    }

    static boolean machine(ServerPlayer player, BlockPos base, BlockPos pos) {
        var entity=player.serverLevel().getBlockEntity(pos);
        if (entity==null || !entity.getPersistentData().getBoolean(DISPLAY)) return false;
        return BEDS.stream().anyMatch(bed -> {
            var at=base.offset(bed.offset());
            return pos.equals(at) || pos.equals(at.east());
        });
    }
}
