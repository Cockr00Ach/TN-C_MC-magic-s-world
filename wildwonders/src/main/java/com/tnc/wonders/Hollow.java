package com.tnc.wonders;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.*;
import net.minecraft.network.chat.Component;
import static com.tnc.wonders.Encounter.*;

/** Only decorates a clear patch of forest floor when the owner actually reaches it. */
final class Hollow {
 static boolean open(ServerLevel w,BlockPos p){
    return safe(w,p)&&w.getBlockState(p.below()).is(BlockTags.DIRT)&&w.isEmptyBlock(p)&&w.isEmptyBlock(p.above())
        &&w.getBlockEntity(p)==null&&w.getEntitiesOfClass(Player.class,new AABB(p)).isEmpty();
 }
 static BlockPos pick(ServerLevel w,BlockPos origin){
    for(int r=9;r>=3;r--)for(Direction d:Direction.Plane.HORIZONTAL){
        var q=origin.relative(d,r);if(!w.hasChunkAt(q))continue;
        for(int y=-2;y<=2;y++){var p=q.above(y);if(open(w,p)&&open(w,p.relative(d.getOpposite())))return p;}
    }return null;
 }
 static boolean deposit(ServerLevel w,Wildling cat,BlockPos q){
    var data=cat.getPersistentData();
    if(data.getBoolean("Cache")||!open(w,q)||!cat.blockPosition().closerThan(q,2.6))return false;
    if(!w.setBlock(q,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.UP),3))return false;
    if(!(w.getBlockEntity(q) instanceof BarrelBlockEntity barrel))return false;
    data.putBoolean("Cache",true);
    barrel.setCustomName(Component.literal("拟宝狸的树根藏窝"));
    barrel.setItem(11,new ItemStack(Items.GOLD_NUGGET,1+w.random.nextInt(3)));
    barrel.setItem(15,new ItemStack(w.random.nextBoolean()?Items.AMETHYST_SHARD:Items.RABBIT_HIDE));
    barrel.setItem(22,new ItemStack(Items.SWEET_BERRIES,2));
    barrel.setChanged();
    Direction entry=Direction.getNearest(cat.getX()-q.getX()-.5,0,cat.getZ()-q.getZ()-.5);
    for(Direction d:Direction.Plane.HORIZONTAL)if(d!=entry){
        BlockPos shrub=q.relative(d);
        if(open(w,shrub)&&!cat.getBoundingBox().intersects(new AABB(shrub)))
          w.setBlock(shrub,(d==entry.getOpposite()?Blocks.FLOWERING_AZALEA:Blocks.FERN).defaultBlockState(),3);
    }
    tone(w,q,SoundEvents.BARREL_CLOSE,1.4f);motes(w,ParticleTypes.WAX_ON,c(q.above()),6,.2);return true;
 }
 static void visit(ServerLevel w,Wildling m,Player a){
    var data=m.getPersistentData();if(data.getBoolean("Cache"))return;
    if(!data.contains("Den")){
        var q=pick(w,m.blockPosition());if(q==null)return;
        data.putLong("Den",q.asLong());m.home=q;
    }
    var q=BlockPos.of(data.getLong("Den"));if(!w.hasChunkAt(q))return;
    if(a.distanceToSqr(m)<64)data.putBoolean("Startled",true);
    if(!data.getBoolean("Startled"))return;
    if(!open(w,q)){data.remove("Den");return;}
    if(m.distanceToSqr(c(q))<5){m.show(35);deposit(w,m,q);}
    else{m.go(q,1.28);if(m.tickCount%60==0)tone(w,m.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,1.6f);}
 }
}
