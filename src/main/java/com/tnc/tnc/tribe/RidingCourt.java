package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;

/** East of the five targets. The inner practice paddock also works on original save files. */
record RidingCourt(Vec3 center, int width) {
    private static final int OFFSET=41, EDGE=17;
    private static final DustParticleOptions RED=new DustParticleOptions(new Vector3f(1,.015f,.015f),1.65f);

    static RidingCourt at(ServerLevel level, BlockPos camp) {
        BlockPos mid=camp.east(OFFSET);
        if(level.hasChunkAt(mid)) {
            for(int y=0;y<=3;y++){
                BlockPos at=mid.above(y);
                if(level.getBlockState(at).is(Blocks.CHISELED_RED_SANDSTONE)
                        && level.getBlockState(at.west(15)).is(Blocks.RED_CONCRETE))
                    return new RidingCourt(Vec3.atBottomCenterOf(at.above()),15);
            }
        }
        return new RidingCourt(Vec3.atBottomCenterOf(camp.offset(8,1,0)),8);
    }

    // Only invoked at initial settlement placement. Never level an existing structure or force chunks.
    static void build(ServerLevel l,BlockPos camp,boolean demo) {
        BlockPos mid=camp.east(OFFSET);
        BlockPos min=mid.offset(-EDGE,0,-EDGE), max=mid.offset(EDGE,10,EDGE);
        if(!l.hasChunksAt(min,max)||!l.getWorldBorder().isWithinBounds(min)
                ||!l.getWorldBorder().isWithinBounds(max)||!l.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class,
                new AABB(min.below(4),max.offset(1,1,1))).isEmpty())return;
        int size=2*EDGE+1;
        int[] floors=new int[size*size];
        int top=0, low=0;
        for(int i=0;i<floors.length;i++){
            BlockPos at=min.offset(i%size,0,i/size);
            if(demo){
                for(int k=0;k<=7;k++)if(!l.isEmptyBlock(at.above(k)))return;
            } else {
                int y=l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,at.getX(),at.getZ())-1-at.getY();
                if(y>5||y< -4)return;
                while(y>=-4&&(l.getBlockState(at.above(y)).is(Blocks.GRASS)
                        ||l.getBlockState(at.above(y)).is(Blocks.TALL_GRASS)))y--;
                if(y< -4||y>3)return;
                var soil=l.getBlockState(at.above(y));
                if(!soil.is(Blocks.GRASS_BLOCK)&&!soil.is(Blocks.DIRT)&&!soil.is(Blocks.COARSE_DIRT)
                        &&!soil.is(Blocks.STONE)&&!soil.is(Blocks.SAND))return;
                floors[i]=y;
                low=Math.min(low,y);top=Math.max(top,y);
                if(top-low>5)return;
            }
        }
        for(int i=0;i<floors.length;i++) {
            int x=i%size-EDGE,z=i/size-EDGE;
            int rim=Math.max(Math.abs(x),Math.abs(z));
            BlockPos at=mid.offset(x,top,z);
            for(int k=floors[i]+1;k<top;k++)place(l,mid.offset(x,k,z),Blocks.DIRT);
            if(!demo)for(int k=1;k<=2;k++)if(!l.isEmptyBlock(at.above(k)))place(l,at.above(k),Blocks.AIR);
            Block b=rim==EDGE?Blocks.STRIPPED_SPRUCE_LOG:rim==15?Blocks.RED_CONCRETE:
                    rim==0?Blocks.CHISELED_RED_SANDSTONE:Math.abs(x*x+z*z-25)<5?Blocks.WHITE_TERRACOTTA:
                    (x*41+z*23)%7==0?Blocks.PACKED_MUD:Blocks.SMOOTH_SANDSTONE;
            place(l,at,b);
            if(rim==EDGE && (x!=-EDGE||Math.abs(z)>2)) {
                place(l,at.above(),Blocks.SPRUCE_FENCE);
                if((Math.abs(x)==EDGE && z%8==0)||(Math.abs(z)==EDGE && x%8==0)) {
                    for(int k=1;k<=3;k++)place(l,at.above(k),k==2?Blocks.RED_WOOL:Blocks.SPRUCE_LOG);
                    place(l,at.above(4),Blocks.SHROOMLIGHT);
                    place(l,at.above(5),Blocks.SPRUCE_SLAB);
                }
            }
        }
    }
    private static void place(ServerLevel l,BlockPos at,Block b) {
        l.setBlock(at,b.defaultBlockState(),Block.UPDATE_CLIENTS);
    }

    boolean contains(Vec3 v) {
        Vec3 d=v.subtract(center);
        return ArcheryRules.inField(d.x,d.z,width)&&d.y>=-1&&d.y<7;
    }
    void glow(ServerLevel l, int age) {
        // Interleave the perimeter. At most 32 particle packets per refresh, all local.
        if(age%2!=0)return;
        int offset=(age/2)%4;
        for(int side:new int[]{-1,1}){
            for(int z=-15+offset;z<15;z+=4)dust(l,side*width,z);
            for(int x=-width+offset;x<width;x+=4)dust(l,x,side*15);
        }
    }
    private void dust(ServerLevel l,int x,int z){
        l.sendParticles(RED,center.x+x,center.y+.23,center.z+z,3,.09,.17,.09,0);
    }
}
