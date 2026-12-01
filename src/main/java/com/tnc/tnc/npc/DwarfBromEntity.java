package com.tnc.tnc.npc;

import com.tnc.tnc.warrior.forge.ForgeTeaching;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 布罗姆负责工坊入门课，带玩家完成第一把兵器并讲解工具与柄件配方。 */
public final class DwarfBromEntity extends DwarfNpcEntity {

    public static final String ID = "dwarf_brom";

    public DwarfBromEntity(EntityType<? extends DwarfBromEntity> type, Level level) {
        super(type, level, ID);
        setCustomName(Component.translatable("entity.tnc.dwarf_brom"));
        setCustomNameVisible(true);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer visitor) {
            ForgeTeaching.teach(visitor, getUUID());
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
