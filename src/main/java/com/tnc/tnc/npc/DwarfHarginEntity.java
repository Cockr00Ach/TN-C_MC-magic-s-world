package com.tnc.tnc.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** 哈金 —— 石砧氏族族长。兜帽、节杖、齐腰银须；矮人这一支的"话事人"。 */
public final class DwarfHarginEntity extends DwarfNpcEntity {

    public static final String ID = "dwarf_hargin";

    public DwarfHarginEntity(EntityType<? extends DwarfHarginEntity> type, Level level) {
        super(type, level, ID);
    }
}