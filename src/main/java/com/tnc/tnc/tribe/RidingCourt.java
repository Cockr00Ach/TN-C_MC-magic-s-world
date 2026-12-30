package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;

/** Dedicated outlying riding grounds only. Never race in the camp or the archery lane. */
record RidingCourt(Vec3 center, int width) {
    static final int HALF=24, EDGE=HALF+2;
    private static final DustParticleOptions RED=new DustParticleOptions(new Vector3f(1,.015f,.015f),1.65f);
    private static final int[][] LOTS={{50,0},{0,57},{0,-57},{-62,0}};

    static RidingCourt at(ServerLevel l,BlockPos camp) {
        for(int[] offset:LOTS){
            BlockPos mid=camp.offset(offset[0],0,offset[1]);
            if(!l.hasChunksAt(mid.offset(-EDGE,0,-EDGE),mid.offset(EDGE,0,EDGE)))continue;
            for(int y=0;y<=6;y++){
                BlockPos at=mid.above(y);
                if(l.getBlockState(at).is(Blocks.CHISELED_RED_SANDSTONE)
                        && l.getBlockState(at.west(HALF)).is(Blocks.RED_CONCRETE))
                    return new RidingCourt(Vec3.atBottomCenterOf(at.above()),HALF);
            }
        }
        return null;
    }

    static RidingCourt prepare(ServerLevel l,BlockPos camp,boolean demo){
        RidingCourt found=at(l,camp);
        if(found!=null)return found;
        for(int[] offset:LOTS){
            BlockPos mid=camp.offset(offset[0],0,offset[1]);
            if(Settlements.get(l).nearest(mid,null,46)!=null)continue;
            if(build(l,mid,demo))return at(l,camp);
        }
        return null;
    }

    private static boolean build(ServerLevel l,BlockPos mid,boolean demo) {
        BlockPos min=mid.offset(-EDGE,0,-EDGE), max=mid.offset(EDGE,10,EDGE);
        if(!l.hasChunksAt(min,max)||!l.getWorldBorder().isWithinBounds(min)
                ||!l.getWorldBorder().isWithinBounds(max)||!l.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class,
                new AABB(min.below(4),max.offset(1,1,1))).isEmpty())return false;
        int size=2*EDGE+1;
        int[] floors=new int[size*size];
        int top=0, low=0;
        for(int i=0;i<floors.length;i++){
            BlockPos at=min.offset(i%size,0,i/size);
            if(demo){
                for(int k=0;k<=7;k++)if(!l.isEmptyBlock(at.above(k)))return false;
            } else {
                int y=l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,at.getX(),at.getZ())-1-at.getY();
                if(y>8||y< -5)return false;
                while(y>=-5&&(l.getBlockState(at.above(y)).is(Blocks.GRASS)
                        ||l.getBlockState(at.above(y)).is(Blocks.TALL_GRASS)))y--;
                if(y< -5||y>6)return false;
                var soil=l.getBlockState(at.above(y));
                if(!soil.is(Blocks.GRASS_BLOCK)&&!soil.is(Blocks.DIRT)&&!soil.is(Blocks.COARSE_DIRT)
                        &&!soil.is(Blocks.STONE)&&!soil.is(Blocks.SAND))return false;
                floors[i]=y;
                low=Math.min(low,y);top=Math.max(top,y);
                if(top-low>7)return false;
            }
        }
        for(int i=0;i<floors.length;i++) {
            int x=i%size-EDGE,z=i/size-EDGE;
            int rim=Math.max(Math.abs(x),Math.abs(z));
            BlockPos at=mid.offset(x,top,z);
            for(int k=floors[i]+1;k<top;k++)place(l,mid.offset(x,k,z),Blocks.DIRT);
            if(!demo)for(int k=1;k<=2;k++)if(!l.isEmptyBlock(at.above(k)))place(l,at.above(k),Blocks.AIR);
            Block b=rim==EDGE?Blocks.STRIPPED_SPRUCE_LOG:rim==HALF?Blocks.RED_CONCRETE:
                    rim==0?Blocks.CHISELED_RED_SANDSTONE:Math.abs(x*x+z*z-25)<5?Blocks.WHITE_TERRACOTTA:
                    (x*41+z*23)%7==0?Blocks.PACKED_MUD:Blocks.SMOOTH_SANDSTONE;
            place(l,at,b);
            if(rim==EDGE && Math.min(Math.abs(x),Math.abs(z))>2) {
                place(l,at.above(),Blocks.SPRUCE_FENCE);
                if((Math.abs(x)==EDGE && z%8==0)||(Math.abs(z)==EDGE && x%8==0)) {
                    for(int k=1;k<=3;k++)place(l,at.above(k),k==2?Blocks.RED_WOOL:Blocks.SPRUCE_LOG);
                    place(l,at.above(4),Blocks.SHROOMLIGHT);
                    place(l,at.above(5),Blocks.SPRUCE_SLAB);
                }
            }
        }
        return true;
    }
    private static void place(ServerLevel l,BlockPos at,Block b) {
        l.setBlock(at,b.defaultBlockState(),Block.UPDATE_CLIENTS);
    }

    boolean contains(Vec3 v) {
        Vec3 d=v.subtract(center);
        return ArcheryRules.inField(d.x,d.z,width)&&d.y>=-1&&d.y<7;
    }
    void glow(ServerLevel l, int age) {
        // Interleave the perimeter. At most 48 particle packets per refresh, all local.
        if(age%2!=0)return;
        int offset=(age/2)%4;
        for(int side:new int[]{-1,1}){
            for(int z=-width+offset;z<width;z+=4)dust(l,side*width,z);
            for(int x=-width+offset;x<width;x+=4)dust(l,x,side*width);
        }
    }
    private void dust(ServerLevel l,int x,int z){
        l.sendParticles(RED,center.x+x,center.y+.23,center.z+z,3,.09,.17,.09,0);
    }
}
