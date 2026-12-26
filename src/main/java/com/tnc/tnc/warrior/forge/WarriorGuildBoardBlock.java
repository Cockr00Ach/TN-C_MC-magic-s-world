package com.tnc.tnc.warrior.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.server.level.ServerPlayer;

/** The dedicated board of the Stoneanvil Warrior Guild. */
public final class WarriorGuildBoardBlock extends HorizontalDirectionalBlock {
    public WarriorGuildBoardBlock() {
        super(Properties.copy(Blocks.DARK_OAK_PLANKS).strength(2.2F).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
        return switch (s.getValue(FACING)) {
            case SOUTH -> box(0,0,5,16,16,10);
            case NORTH -> box(0,0,6,16,16,11);
            case WEST -> box(5,0,0,10,16,16);
            case EAST -> box(6,0,0,11,16,16);
            default -> Shapes.block();
        };
    }
    @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) WarriorGuildService.openBoard(server, p);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
