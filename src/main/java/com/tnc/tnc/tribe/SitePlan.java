package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.player.Player;

import static com.tnc.tnc.tribe.Role.*;
import static com.tnc.tnc.tribe.Tribe.*;

/** Layout offsets are local to the authored (0,0,0), not the NBT minimum corner. */
final class SitePlan {
    static final int[][] POSTS={{-5,-10},{-12,-10},{-12,-8},{-5,-8}};
    static final int[][] SAPLINGS={{-15,-7},{-14,-5},{-16,-5}};
    static final int FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE;
    private final ServerLevel level;
    private final BlockPos center;
    private final Tribe tribe;
    private final StructureTemplate template;

    SitePlan(ServerLevel l,BlockPos c,Tribe t){
        level=l;center=c;tribe=t;
        template=l.getStructureManager().get(new ResourceLocation("tnc","tribes/"+t.id+"_village")).orElse(null);
    }
    private void set(int x,int y,int z,Block block){
        level.setBlock(center.offset(x,y,z),block.defaultBlockState(),FLAGS);
    }
    private void add(Role role,int x,int y,int z,int angle){add(role,x,y,z,angle,0);}
    private void add(Role role,int x,int y,int z,int angle,int slot){
        Resident.spawn(level,role,center,x,y,z,angle,slot,0);
    }
    private void populate(){
        switch(tribe) {
            case WINDSTEP -> {
                add(KHAN,-9,2,14,180);add(OUTRIDER,-6,1,-6,-90);
                add(BOWYER,-18,1,-4,-90);add(MARSHAL,14,1,-7,90);add(FOAL,-10,1,0,180);
                add(QUIVER,-8,1,-15,180);add(BELL,-10,1,-15,180);
            }
            case TIDEGLASS -> {
                add(MATRIARCH,0,3,11,180);add(HARPOON,2,2,-8,180);
                add(GUIDE,1,2,-5,90);add(KEEPER,-15,2,-5,-90);
                add(CLAM,0,2,2,180);add(CLAM,-7,1,-5,-90);add(CONCH,-2,2,7,180);
                for(int i=0;i<3;i++)add(FRY,-1-i*2,3,-7,-90,i);
            }
            case HEARTWOOD -> {
                add(ELDER,0,5,13,180);add(RANGER,-4,1,-9,90);add(WARDEN,12,1,-9,90);
                add(NURSER,-15,1,-4,180);add(SPROUT,0,3,-3,180);
                for(int i=0;i<POSTS.length;i++)add(STONE,POSTS[i][0],1,POSTS[i][1],180,i);
                for(int i=0;i<SAPLINGS.length;i++)add(CUTTING,SAPLINGS[i][0],1,SAPLINGS[i][1],180,i);
            }
        }
    }
    boolean ready(boolean demo){
        if(template==null||template.getSize().getX()!=tribe.width||template.getSize().getZ()!=tribe.depth||
                template.getSize().getY()!=tribe.height||center.getY()+tribe.height>=level.getMaxBuildHeight()||
                center.getY()<level.getMinBuildHeight()+3)return false;
        BlockPos low=center.offset(tribe.x0,0,tribe.z0);
        BlockPos high=low.offset(tribe.width-1,tribe.height-1,tribe.depth-1);
        if(!level.getWorldBorder().isWithinBounds(low)||!level.getWorldBorder().isWithinBounds(high)
            ||!level.hasChunksAt(low,high))return false;
        if(!level.getEntitiesOfClass(Player.class,new AABB(low,high.offset(1,1,1))).isEmpty())return false;
        if(demo)for(BlockPos p:BlockPos.betweenClosed(low,high))if(!level.isEmptyBlock(p))return false;
        return true;
    }
    boolean place(boolean demo,int[] floor){
        if(!ready(demo))return false;
        int i=0;
        for(int z=tribe.z0;z<tribe.z0+tribe.depth;z++)for(int x=tribe.x0;x<tribe.x0+tribe.width;x++){
            int bottom=demo?0:floor[i++]-center.getY();
            if(!demo&&tribe!=TIDEGLASS) {
                int top=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,center.getX()+x,center.getZ()+z);
                for(int y=top-1-center.getY();y>0;y--)set(x,y,z,Blocks.AIR);
            }
            for(int y=Math.min(0,bottom+1);y<=0;y++)
                set(x,y,z,tribe==TIDEGLASS?Blocks.PRISMARINE:y==0?Blocks.GRASS_BLOCK:Blocks.DIRT);
        }
        BlockPos at=center.offset(tribe.x0,0,tribe.z0);
        StructurePlaceSettings settings=new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true).setKeepLiquids(false);
        if(!template.placeInWorld(level,at,at,settings,level.getRandom(),FLAGS))return false;
        if(tribe==TIDEGLASS&&!demo) {
            // Inverted glass diving bell, open below. Two layers of air, with an overhanging sealed roof.
            for(int x=-2;x<=2;x++)for(int z=-14;z<=-10;z++)for(int y=3;y<=5;y++)
                set(x,y,z,y==5||Math.abs(x)==2||z==-14||z==-10?Blocks.GLASS:Blocks.AIR);
            set(0,5,-12,Blocks.SEA_LANTERN);
        }
        Settlements.get(level).put(center,tribe);
        populate();
        return true;
    }
}
