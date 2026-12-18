package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Stable save keys, independent of enum order and display names. */
public enum ForgeSpirit {
    DRAGON(Motif.DRAGON,"青龙"), CRANE(Motif.CRANE,"丹鹤"), TORTOISE(Motif.TORTOISE,"玄龟"),
    FALCON(Motif.FALCON,"猎隼"), MANTIS(Motif.MANTIS,"螳螂"), TIGER(Motif.TIGER,"白虎"),
    FOX(Motif.FOX,"九尾狐"), STAG(Motif.STAG,"灵鹿"), PHOENIX(Motif.PHOENIX,"朱雀"), LUNA(Motif.LUNA,"月蝶");

    public final Motif motif;
    public final String title;
    public final String id;
    public Item shard, pearl;

    ForgeSpirit(Motif motif, String title) {
        this.motif=motif;
        this.title=title;
        id=name().toLowerCase(Locale.ROOT);
    }

    public static ForgeSpirit read(CompoundTag tag) {
        String key=tag.getString("Spirit");
        for (var type:values()) if (type.id.equals(key)) return type;
        return null;
    }

    public static ForgeSpirit weapon(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(ForgeWeaponData.KEY,10)
                ? read(stack.getTag().getCompound(ForgeWeaponData.KEY)) : null;
    }

    public static ForgeSpirit pearl(ItemStack stack) {
        for (var type:values()) if (stack.is(type.pearl)) return type;
        return null;
    }
}
