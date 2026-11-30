package com.tnc.tnc.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** 布罗姆 —— 掌炉工。赤褐皮围裙，脸被炉火熏得发红，负责烧坯、鼓风和"火候"这一段的嘴碎。 */
public final class DwarfBromEntity extends DwarfNpcEntity {

    public static final String ID = "dwarf_brom";

    public DwarfBromEntity(EntityType<? extends DwarfBromEntity> type, Level level) {
        super(type, level, ID);
    }
}