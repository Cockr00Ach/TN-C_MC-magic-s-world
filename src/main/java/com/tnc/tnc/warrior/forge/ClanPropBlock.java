package com.tnc.tnc.warrior.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 氏族道具的方块体：不是满方块，而是各自有形状（矿堆是小丘、酒桶是桶身）。
 *
 * <p>为什么单独一个类：`Block` 默认是 1×1×1 的满方块，玩家走进矿堆会"站在空气上"、
 * 桶身也会挡住头顶。这里给出真实碰撞/选取形状，并关掉遮挡（`noOcclusion`），
 * 否则贴着放的方块会在视觉上挖掉相邻面。
 */
public class ClanPropBlock extends Block {

    private final VoxelShape shape;
    private final String lore;

    public ClanPropBlock(Properties properties, VoxelShape shape) {
        this(properties, shape, null);
    }

    /**
     * @param lore 右键时的一句话（氏族的设定说明）；null 表示不说话。
     *             装饰方块最容易"只是个贴图"，给一句话它们就成了场景的一部分。
     */
    public ClanPropBlock(Properties properties, VoxelShape shape, String lore) {
        super(properties.noOcclusion());
        this.shape = shape;
        this.lore = lore;
    }

    @Override
    @SuppressWarnings("deprecation")
    public net.minecraft.world.InteractionResult use(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                                                     net.minecraft.world.entity.player.Player player,
                                                     net.minecraft.world.InteractionHand hand,
                                                     net.minecraft.world.phys.BlockHitResult hit) {
        if (lore != null && !level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer server) {
            server.displayClientMessage(net.minecraft.network.chat.Component.literal(lore), false);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.35f, 1.35f);
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** 无方块实体、无状态，形状就是常量。 */
    public VoxelShape shape() {
        return shape;
    }
}
