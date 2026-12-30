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
                add(BOWYER,-18,1,-4,-90);add(MARSHAL,-1,1,-8,0);add(FOAL,-10,1,0,180);
                add(QUIVER,-8,1,-15,180);add(BELL,-10,1,-15,180);
            }
            case TIDEGLASS -> {
                add(MATRIARCH,0,3,11,180);add(HARPOON,2,2,-8,180);
                add(GUIDE,1,2,-5,90);add(KEEPER,-15,2,-5,-90);
                add(CLAM,0,2,2,180);add(CLAM,-7,1,-5,-90);add(CONCH,-2,2,7,180);
                add(FRY,-12,6,3,-90,0);
                add(FRY,15,9,-11,90,1);
                add(FRY,10,6,14,0,2);
            }
            case HEARTWOOD -> {
                add(ELDER,0,13,13,180);add(RANGER,-4,1,-9,90);add(WARDEN,12,1,-9,90);
                add(NURSER,-15,1,-4,180);add(SPROUT,0,11,-3,180);
                for(int i=0;i<POSTS.length;i++)add(STONE,POSTS[i][0],1,POSTS[i][1],180,i);
                for(int i=0;i<SAPLINGS.length;i++)add(CUTTING,SAPLINGS[i][0],1,SAPLINGS[i][1],180,i);
            }
        }
    }
    // Extra residents only. Existing saves keep all player-built blocks, props and quest givers.
    void neighbors() {
        switch(tribe) {
            case WINDSTEP -> {
                neighbor(OUTRIDER,-16,1,-11); neighbor(OUTRIDER,-5,1,0);
                neighbor(OUTRIDER,-3,1,-12); neighbor(OUTRIDER,-19,1,6);
                neighbor(FOAL,-18,1,12); neighbor(FOAL,-6,1,-11); neighbor(FOAL,-12,1,2);
            }
            case TIDEGLASS -> {
                neighbor(HARPOON,-10,2,-10); neighbor(HARPOON,10,2,-9);
                neighbor(HARPOON,12,3,7); neighbor(GUIDE,-13,3,7);
                neighbor(GUIDE,6,3,-4); neighbor(GUIDE,-5,3,8);
            }
            case HEARTWOOD -> {
                neighbor(WARDEN,-10,1,-13); neighbor(WARDEN,7,1,-9);
                neighbor(WARDEN,10,1,6); neighbor(SPROUT,-12,1,5);
                neighbor(SPROUT,5,1,2); neighbor(SPROUT,13,1,-13); neighbor(SPROUT,-9,1,-8);
            }
        }
        Settlements.get(level).expanded(center);
    }
    private void neighbor(Role role,int x,int y,int z){
        BlockPos at=center.offset(x,y,z);
        if(tribe!=TIDEGLASS&&!level.getBlockState(at.below()).isFaceSturdy(level,at.below(),net.minecraft.core.Direction.UP))return;
        var box=role.type.getAABB(at.getX()+.5,at.getY(),at.getZ()+.5);
        if(!level.noCollision(box)||!level.getEntitiesOfClass(Resident.class,box.inflate(.1)).isEmpty())return;
        add(role,x,y,z,level.random.nextInt(360));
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
        if(!ready(demo)||tribe==TIDEGLASS&&(demo||floor==null))return false;
        int i=0;
        if(tribe!=TIDEGLASS){
            for(int z=tribe.z0;z<tribe.z0+tribe.depth;z++)for(int x=tribe.x0;x<tribe.x0+tribe.width;x++){
                int bottom=demo?0:floor[i++]-center.getY();
                if(!demo) {
                    int top=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,center.getX()+x,center.getZ()+z);
                    for(int y=top-1-center.getY();y>0;y--)set(x,y,z,Blocks.AIR);
                }
                for(int y=Math.min(0,bottom+1);y<=0;y++)
                    set(x,y,z,y==0?Blocks.GRASS_BLOCK:Blocks.DIRT);
            }
        }
        BlockPos at=center.offset(tribe.x0,0,tribe.z0);
        StructurePlaceSettings settings=new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true).setKeepLiquids(tribe==TIDEGLASS&&!demo);
        if(!template.placeInWorld(level,at,at,settings,level.getRandom(),FLAGS))return false;
        if(tribe==TIDEGLASS&&!demo) {
            // Support just the occupied columns down to the surveyed seafloor.
            // Sand between the reefs, open water and natural depressions are retained.
            int index=0;
            for(int z=tribe.z0;z<tribe.z0+tribe.depth;z++)for(int x=tribe.x0;x<tribe.x0+tribe.width;x++) {
                int below=center.getY()-floor[index++];
                if(below<2||!level.getBlockState(center.offset(x,0,z)).isSolid())continue;
                if(below>4 && (Math.floorMod(x,3)!=0||Math.floorMod(z,3)!=0)) {
                    set(x,-1,z,Blocks.DARK_PRISMARINE);
                } else {
                    for(int y=1;y<below;y++)
                        set(x,-y,z,y==below-1?Blocks.MOSSY_COBBLESTONE:Blocks.PRISMARINE);
                }
            }
            // Inverted glass diving bell, open below. Two layers of air, with an overhanging sealed roof.
            for(int x=-2;x<=2;x++)for(int z=-14;z<=-10;z++)for(int y=3;y<=5;y++)
                set(x,y,z,y==5||Math.abs(x)==2||z==-14||z==-10?Blocks.GLASS:Blocks.AIR);
            set(0,5,-12,Blocks.SEA_LANTERN);
        }
        Settlements.get(level).put(center,tribe);
        populate();
        neighbors();
        switch(tribe) {
            case HEARTWOOD -> {
                for(int side:new int[]{-1,1}){
                    add(WARDEN,side*12,13,6,90,side);
                    add(SPROUT,side*24,13,-3,0,side*2);
                }
            }
            case WINDSTEP -> {
                neighbor(FOAL,-29,1,-9);neighbor(OUTRIDER,4,1,26);neighbor(OUTRIDER,-14,1,-22);
            }
            case TIDEGLASS -> {
                neighbor(GUIDE,-22,6,12);neighbor(HARPOON,20,9,14);neighbor(GUIDE,12,5,-18);
            }
        }
        if(tribe==WINDSTEP) RidingCourt.prepare(level,center,demo);
        return true;
    }
}
