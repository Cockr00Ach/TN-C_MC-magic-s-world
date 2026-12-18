package com.tnc.tnc.journey;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CommissionBoardBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty PANEL = IntegerProperty.create("panel", 0, 15);

    public CommissionBoardBlock() {
        super(Properties.copy(Blocks.DARK_OAK_PLANKS).strength(2).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(PANEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PANEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    private static VoxelShape alongFace(Direction facing, int minX, int minY, int minZ,
                                        int maxX, int maxY, int maxZ) {
        return switch (facing) {
            case SOUTH -> box(minX, minY, minZ, maxX, maxY, maxZ);
            case NORTH -> box(16-maxX, minY, 16-maxZ, 16-minX, maxY, 16-minZ);
            case WEST -> box(16-maxZ, minY, minX, 16-minZ, maxY, maxX);
            case EAST -> box(minZ, minY, 16-maxX, maxZ, maxY, 16-minX);
            default -> Shapes.empty();
        };
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        var facing = state.getValue(FACING);
        var panel = state.getValue(PANEL);
        if (panel == 0) return alongFace(facing, 0, 0, 5, 16, 16, 11);
        if (panel == 1) return alongFace(facing, 2, 0, 2, 12, 16, 14);
        if (panel == 5) return alongFace(facing, 4, 0, 2, 14, 16, 14);
        if (panel < 6) return Shapes.empty();
        int column = (panel-1)%5;
        return alongFace(facing, column==0 ? 1 : 0, panel<11 ? 1 : 0, 5,
                column==4 ? 15 : 16, panel<11 ? 16 : 15, 12);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) CommissionService.openAt(serverPlayer, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
