package com.tnc.tnc.npc;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** The temperament is private server data. An observation belongs to the current contract. */
final class DwarfTraits {
    static final String TALENT="TncForgeTalent", TEMPER="TncForgeTemper", WORKED="TncForgeWorkedTicks";
    static final int REVEAL_TICKS=3600;
    private static final String[] TALENTS={"炉星","赤焰","青焰","炉心"};
    private static final String[] TEMPERAMENTS={"懒惰","上进","踏实","古怪"};
    private static final int[] PRICES={900,1800,3600,7200};

    static void discover(DwarfResident resident) {
        CompoundTag data=resident.getPersistentData();
        if (!data.contains(TALENT,Tag.TAG_INT)) {
            int roll=resident.getRandom().nextInt(100);
            data.putInt(TALENT,roll<50?0:roll<80?1:roll<96?2:3);
        }
        if (!data.contains(TEMPER,Tag.TAG_INT)) data.putInt(TEMPER,resident.getRandom().nextInt(4));
    }

    static int tier(CompoundTag data) { return Math.max(0,Math.min(3,data.getInt(TALENT))); }
    static int price(int tier) { return PRICES[tier]; }
    static String talent(int tier) { return TALENTS[tier]; }
    static String temper(CompoundTag data) { return TEMPERAMENTS[Math.max(0,Math.min(3,data.getInt(TEMPER)))]; }
    static void copy(CompoundTag from,CompoundTag to) {
        for (String key:new String[]{TALENT,TEMPER,WORKED,"TncForgeWorkSpeed"})
            if (from.contains(key)) to.put(key,from.get(key).copy());
    }
    private DwarfTraits() {}
}
