package com.tnc.tnc.warrior.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

public final class WarriorForgeBlock extends BaseEntityBlock {
    public enum Kind { HEARTH, ANVIL, BATH, BELLOWS, PRESS }
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public final Kind kind;
    public WarriorForgeBlock(Kind kind) {
        super(BlockBehaviour.Properties.of().strength(3, 6).sound(SoundType.METAL)
                .lightLevel(s -> kind == Kind.HEARTH ? 10 : 0).noOcclusion());
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite()); }
    @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING,r.rotate(s.getValue(FACING))); }
    @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        boolean cross=s.getValue(FACING).getAxis()==Direction.Axis.X;
        return switch(kind) {
            case BELLOWS -> Block.box(1,0,1,15,12,15);
            case PRESS -> Block.box(2,0,2,14,15,14);
            case ANVIL -> l.getBlockEntity(p) instanceof WarriorForgeEntity be ? be.anvilOutline()
                    : ForgeAnvilShape.base(s.getValue(FACING));
            case HEARTH -> cross ? Block.box(-3,0,-4,19,25,20) : Block.box(-4,0,-3,20,25,19);
            case BATH -> cross ? Block.box(1,0,-5,15,14.4,21) : Block.box(-5,0,1,21,14.4,15);
        };
    }
    @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return kind == Kind.ANVIL ? ForgeAnvilShape.COLLISION : super.getCollisionShape(s,l,p,c);
    }
    public static double localX(BlockState s, BlockPos p, Vec3 hit) {
        double x=hit.x-p.getX(),z=hit.z-p.getZ();
        return switch(s.getValue(FACING)) {case EAST->z;case SOUTH->1-x;case WEST->1-z;default->x;};
    }
    public static Vec3 worldPoint(BlockState s, BlockPos p, double x, double y, double z) {
        return switch(s.getValue(FACING)) {
            case EAST -> new Vec3(p.getX()+1-z,p.getY()+y,p.getZ()+x);
            case SOUTH -> new Vec3(p.getX()+1-x,p.getY()+y,p.getZ()+1-z);
            case WEST -> new Vec3(p.getX()+z,p.getY()+y,p.getZ()+1-x);
            default -> new Vec3(p.getX()+x,p.getY()+y,p.getZ()+z);
        };
    }
    public static float clockwiseAngle(BlockState s) { return switch(s.getValue(FACING)){case EAST->90;case SOUTH->180;case WEST->270;default->0;}; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new WarriorForgeEntity(p,s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
        return l.isClientSide?null:createTickerHelper(type,WarriorForgeContent.ENTITY,WarriorForgeEntity::tick);
    }
    @Override public InteractionResult use(BlockState s, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if((player.getMainHandItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem) && !player.isShiftKeyDown()
                && kind != Kind.BELLOWS && kind != Kind.PRESS)return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && l.getBlockEntity(pos) instanceof WarriorForgeEntity be) {
            var held=p.getMainHandItem();
            boolean choose = kind != Kind.BELLOWS && be.work.isEmpty() && !be.hasStoredWork(p.getUUID())
                    && (held.isEmpty() || (kind==Kind.HEARTH && !p.isShiftKeyDown()
                        && (held.is(net.minecraft.world.item.Items.IRON_INGOT) || BlankBenchBlock.isBlank(held)
                            || WarriorForgeEntity.isSpiritIron(held))));
            if (choose && be.mayUse(p)) ForgeDesignNetwork.open(p,be);
            else be.interact(p,hit);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState old,Level level,BlockPos pos,BlockState next,boolean moving) {
        if (old.getBlock() != next.getBlock() && level instanceof net.minecraft.server.level.ServerLevel server
                && level.getBlockEntity(pos) instanceof WarriorForgeEntity be) {
            var floor = IslandSmithy.floorCenter(server);
            if (floor != null && ((old.is(WarriorForgeContent.ANVIL) && pos.equals(floor.above()))
                    || (old.is(WarriorForgeContent.HEARTH) && pos.equals(floor.offset(-3,1,-1)))
                    || (old.is(WarriorForgeContent.BATH) && pos.equals(floor.offset(3,1,-1)))
                    || (old.is(WarriorForgeContent.PRESS) && IslandSmithy.isPublicPressPosition(server,pos)))) {
                IslandSmithy.recoverRemovedAnvil(server, be);
            } else {
                be.dropWork();
            }
        }
        super.onRemove(old,level,pos,next,moving);
    }
}
