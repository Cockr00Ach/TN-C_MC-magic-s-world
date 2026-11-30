package com.tnc.tnc.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** 卡迪 —— 锻锤学徒。亚麻围裙、浅色皮革，话多手快，专门提醒玩家"轻锤还是重锤"。 */
public final class DwarfKadiEntity extends DwarfNpcEntity {

    public static final String ID = "dwarf_kadi";

    public DwarfKadiEntity(EntityType<? extends DwarfKadiEntity> type, Level level) {
        super(type, level, ID);
    }
}