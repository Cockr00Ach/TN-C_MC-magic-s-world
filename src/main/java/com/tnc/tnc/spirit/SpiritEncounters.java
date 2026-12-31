package com.tnc.tnc.spirit;

import com.tnc.tnc.magic.Element;
import com.tnc.tnc.skyweather.SkyWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.EnumSet;

@Mod.EventBusSubscriber(modid="tnc")
public final class SpiritEncounters {
    private static final int[] HEIGHTS = {0,1,-1,2,-2,3,-3};
    static boolean active(ServerLevel level, Element element) {
        return switch (element) {
            case LIGHTNING -> {
                int weather = SkyWeather.titleWeather(level);
                yield weather == 0 ? level.isThundering() : weather >= 1 && weather <= 3;
            }
            case LIGHT, DARK -> level.dimensionType().hasSkyLight()
                    && (element == Element.LIGHT) == SpiritRules.daylight(level.getTimeOfDay(0));
            default -> true;
        };
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)
                || p.isSpectator() || !p.isAlive() || (p.tickCount + p.getId()) % 400 != 0) return;
        ServerLevel level = p.serverLevel();
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        var near = level.getEntitiesOfClass(NaturalSpirit.class,p.getBoundingBox().inflate(56));
        if (near.size() >= 3) return;
        var present = EnumSet.noneOf(Element.class);
        for (var spirit : near) present.add(spirit.element);
        var rng = level.random;
        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2;
            int distance = 10 + rng.nextInt(13);
            BlockPos center = p.blockPosition().offset((int)(distance * Math.cos(angle)),0,(int)(distance * Math.sin(angle)));
            if (!level.hasChunksAt(center.offset(-4,0,-4),center.offset(4,0,4))) continue;
            // Sample only loaded space on the player's floor, including caves and floating islands.
            for (int dy : HEIGHTS) {
                var pos = center.above(dy);
                if (pos.getY() <= level.getMinBuildHeight() || pos.getY()+5 >= level.getMaxBuildHeight()) continue;
                boolean wet = level.getFluidState(pos).is(FluidTags.WATER);
                if (!wet && !level.isEmptyBlock(pos)) continue;
                var box = new AABB(pos).inflate(1.15,0,1.15).expandTowards(0,3.9,0);
                if (!level.getWorldBorder().isWithinBounds(pos) || !level.noCollision(box)) continue;
                boolean ground = !level.isEmptyBlock(pos.below()) || !level.isEmptyBlock(pos.below(2));
                var options = new ArrayList<Element>();
                if (level.dimension() == Level.NETHER) {
                    if (ground) options.add(Element.FIRE);
                } else {
                    boolean open = level.canSeeSky(pos);
                    if (wet) {
                        var biome = level.getBiome(pos);
                        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)) options.add(Element.WATER);
                    }
                    if (open && !wet && pos.getY() >= 128) options.add(Element.WIND);
                    if (!open && ground && !wet && pos.getY() < level.getSeaLevel()-8) options.add(Element.EARTH);
                    if (open && !wet && active(level,Element.LIGHTNING)) options.add(Element.LIGHTNING);
                    if (ground && !wet) {
                        if (active(level,Element.LIGHT)) options.add(Element.LIGHT);
                        if (active(level,Element.DARK)) options.add(Element.DARK);
                    }
                }
                options.removeAll(present);
                if (options.isEmpty()) continue;
                Element element = options.get(rng.nextInt(options.size()));
                if (rng.nextInt(element == Element.LIGHTNING ? 2 : 4) != 0) return;
                var spirit = Spirits.ALL.get(element).type().get().create(level);
                if (spirit == null) return;
                spirit.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,rng.nextFloat()*360,0);
                spirit.wild();
                level.addFreshEntity(spirit);
                return;
            }
        }
    }
}
