package com.tnc.tnc.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** 奥恩 —— 淬火匠。水汽青围裙，寡言，管淬锋槽和入水姿态。 */
public final class DwarfOrnEntity extends DwarfNpcEntity {

    public static final String ID = "dwarf_orn";

    public DwarfOrnEntity(EntityType<? extends DwarfOrnEntity> type, Level level) {
        super(type, level, ID);
    }
}