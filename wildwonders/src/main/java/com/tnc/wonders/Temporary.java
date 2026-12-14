package com.tnc.wonders;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;

final class Temporary extends Block{
    final int type;
    Temporary(int n){super(props(n));type=n;}
    static BlockBehaviour.Properties props(int n){var p=BlockBehaviour.Properties.of().noOcclusion().strength(.15f).noLootTable().sound(SoundType.AZALEA_LEAVES);return n==0?p.replaceable().noCollission().noLootTable().lightLevel(s->13):n>=2?p.noCollission():p;}
    @Override public RenderShape getRenderShape(BlockState s){return type==0?RenderShape.INVISIBLE:RenderShape.MODEL;}
    @Override public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return type==3?Block.box(5,0,5,11,5,11):type==0?Shapes.empty():type==1?Block.box(0,0,0,16,4,16):Block.box(5,0,5,11,16,11);}
    @Override public void onPlace(BlockState s,Level w,BlockPos p,BlockState old,boolean moving){if(!w.isClientSide)w.scheduleTick(p,this,type==0?150:300);}
    @Override public void tick(BlockState s,ServerLevel w,BlockPos p,RandomSource r){
        if((type==1||type==2)&&!w.getEntitiesOfClass(Player.class,new AABB(p).inflate(type==1?12:1,type==1?2:12,type==1?12:1),a->!a.isSpectator()&&w.getBlockState(a.blockPosition()).is(this)).isEmpty()){w.scheduleTick(p,this,50);return;}
        w.removeBlock(p,false);
    }
}
