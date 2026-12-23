package com.tnc.tnc.casino.machine;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraftforge.registries.ForgeRegistries;

final class CasinoShop {
    static long day(ServerLevel level) {
        return Math.floorDiv(level.getServer().overworld().getDayTime(), 24000L);
    }

    static MerchantOffers exchange(Player player) {
        var offers = new MerchantOffers();
        for (ItemStack stack : player.getInventory().items) {
            if (!TNMachineEntity.canWager(stack) || stack.is(CasinoResidents.coin())) continue;
            if (offers.stream().anyMatch(o -> ItemStack.isSameItemSameTags(o.getBaseCostA(), stack))) continue;
            offers.add(new Exchange(stack));
        }
        return offers;
    }

    // Vanilla trades accept partial NBT matches. A plain material must never consume a tagged variant.
    private static final class Exchange extends MerchantOffer {
        Exchange(ItemStack stack) {
            super(stack.copyWithCount(1), new ItemStack(CasinoResidents.coin()), Integer.MAX_VALUE, 0, 0);
        }
        @Override public boolean satisfiedBy(ItemStack first, ItemStack second) {
            return ItemStack.isSameItemSameTags(first, getBaseCostA()) && super.satisfiedBy(first, second);
        }
    }

    static <T> List<T> draw(Collection<T> pool, long seed, long day) {
        var items = new ArrayList<>(pool);
        Collections.shuffle(items, new Random(seed ^ (day * 0x9E3779B97F4A7C15L)));
        return items.subList(0, Math.min(12, items.size()));
    }

    static MerchantOffers stock(ServerLevel level, long day) {
        var pool = ForgeRegistries.ITEMS.getKeys().stream().sorted()
                .map(ForgeRegistries.ITEMS::getValue)
                .filter(i -> i != null && i != Items.AIR && i.isEnabled(level.enabledFeatures())).toList();
        var offers = new MerchantOffers();
        for (Item item : draw(pool, level.getSeed(), day)) {
            var product = item.getDefaultInstance().copy();
            if (product.isEmpty()) product = new ItemStack(item);
            product.setCount(1);
            int price = switch (product.getRarity()) {
                case COMMON -> 8;
                case UNCOMMON -> 16;
                case RARE -> 32;
                default -> 64;
            };
            offers.add(new MerchantOffer(new ItemStack(CasinoResidents.coin(), price), product, Integer.MAX_VALUE, 0, 0));
        }
        return offers;
    }
}
