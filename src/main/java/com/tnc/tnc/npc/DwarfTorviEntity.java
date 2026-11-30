package com.tnc.tnc.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** 托尔维 —— 老矿工。煤黑上衣、灰白胡子，管材料从哪来、灵纹铁值不值得。 */
public final class DwarfTorviEntity extends DwarfNpcEntity {

    public static final String ID = "dwarf_torvi";

    public DwarfTorviEntity(EntityType<? extends DwarfTorviEntity> type, Level level) {
        super(type, level, ID);
    }
}