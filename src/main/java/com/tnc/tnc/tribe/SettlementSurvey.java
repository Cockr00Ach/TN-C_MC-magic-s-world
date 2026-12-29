package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.*;

import static com.tnc.tnc.tribe.Tribe.*;

/** One incremental survey per overworld. Never request generation of a missing chunk. */
final class SettlementSurvey {
    final Tribe type;
    final BlockPos candidate;
    final long key;
    private final boolean[] woods,roots;
    private final int[] floor;
    private int cell,part;
    private int low=Integer.MAX_VALUE,high=Integer.MIN_VALUE;
    private final BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();

    SettlementSurvey(Tribe type,BlockPos loc,long key){
        this.type=type;candidate=loc;this.key=key;
        woods=type==HEARTWOOD?new boolean[ForestSurvey.SIZE]:null;
        roots=woods==null?null:new boolean[ForestSurvey.SIZE];
        floor=new int[type.width*type.depth];
    }
    static Tribe classify(ServerLevel l,BlockPos p){
        var biome=l.getBiome(p);
        if(biome.is(BiomeTags.IS_DEEP_OCEAN))return TIDEGLASS;
        if(biome.is(BiomeTags.IS_FOREST))return HEARTWOOD;
        return biome.is(Biomes.PLAINS)||biome.is(Biomes.SUNFLOWER_PLAINS)||biome.is(Biomes.SAVANNA)?WINDSTEP:null;
    }
    boolean available(ServerLevel l){
        int r=woods==null?36:64;
        return l.hasChunksAt(candidate.offset(-r,0,-r),candidate.offset(r,0,r));
    }
    private static boolean naturalLeaf(BlockState s){
        return s.getBlock() instanceof LeavesBlock&&!s.getValue(LeavesBlock.PERSISTENT);
    }
    private static boolean ground(BlockState s){
        return s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.DIRT)||s.is(Blocks.PODZOL)||s.is(Blocks.ROOTED_DIRT)
            ||s.is(Blocks.COARSE_DIRT)||s.is(Blocks.STONE)||s.is(Blocks.GRAVEL)||s.is(Blocks.SAND)||s.is(Blocks.CLAY);
    }
    private static boolean wild(BlockState s){
        return s.isAir()||naturalLeaf(s)||s.is(Blocks.GRASS)||s.is(Blocks.TALL_GRASS)||s.is(Blocks.FERN)
            ||s.is(Blocks.LARGE_FERN)||s.is(BlockTags.FLOWERS)||s.is(Blocks.VINE)||s.is(Blocks.SNOW)
            ||s.is(Blocks.RED_MUSHROOM)||s.is(Blocks.BROWN_MUSHROOM);
    }
    private void tree(ServerLevel l,int i) {
        int x=candidate.getX()+(i%128)-64,z=candidate.getZ()+(i/128)-64;
        int top=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z)-1;
        BlockState s=l.getBlockState(pos.set(x,top,z));
        if(!s.getFluidState().isEmpty()||!l.getBiome(pos).is(BiomeTags.IS_FOREST))return;
        woods[i]=true;
        if(!s.is(BlockTags.LOGS))return;
        int y=top;
        while(y>top-36&&l.getBlockState(pos.set(x,y,z)).is(BlockTags.LOGS))y--;
        if(top-y<3||!l.getBlockState(pos).is(BlockTags.DIRT))return;
        for(int k=1;k<=5;k++)if(naturalLeaf(l.getBlockState(pos.set(x,top+k,z)))){roots[i]=true;return;}
    }
    private boolean column(ServerLevel l,int i){
        int x=candidate.getX()+type.x0+i%type.width,z=candidate.getZ()+type.z0+i/type.width;
        int top=l.getHeight(Heightmap.Types.WORLD_SURFACE,x,z)-1;
        if(top<=l.getMinBuildHeight()+4||top+1>=l.getMaxBuildHeight())return false;
        int y=top;
        if(type==TIDEGLASS){
            y=l.getHeight(Heightmap.Types.OCEAN_FLOOR,x,z)-1;
            if(top-y<24||top-y>80||y<l.getMinBuildHeight()+3)return false;
            if(!l.getFluidState(pos.set(x,top,z)).is(FluidTags.WATER))return false;
            for(int j=y+1;j<=top;j++){
                BlockState b=l.getBlockState(pos.set(x,j,z));
                if(!b.is(Blocks.WATER)&&!b.is(Blocks.KELP)&&!b.is(Blocks.KELP_PLANT)
                        &&!b.is(Blocks.SEAGRASS)&&!b.is(Blocks.TALL_SEAGRASS))return false;
            }
        }else{
            while(y>top-32){
                BlockState b=l.getBlockState(pos.set(x,y,z));
                if(wild(b)){y--;continue;}
                if(type==HEARTWOOD&&b.is(BlockTags.LOGS)&&roots[(z-candidate.getZ()+64)*128+x-candidate.getX()+64]){y--;continue;}
                break;
            }
        }
        if(!ground(l.getBlockState(pos.set(x,y,z))))return false;
        if(type!=TIDEGLASS&&Math.abs(y-candidate.getY())>40)return false;
        if(type==TIDEGLASS){
            // The settlement centre must be deep ocean. The outer terraces may meet
            // another ocean biome, but no beach, inlet or thin water column.
            if(!l.getBiome(pos.set(x,top,z)).is(BiomeTags.IS_OCEAN))return false;
            if(x==candidate.getX()&&z==candidate.getZ()&&!l.getBiome(pos).is(BiomeTags.IS_DEEP_OCEAN))return false;
        }
        if(l.getChunkAt(pos).getInhabitedTime()>24000L)return false;
        floor[i]=y;low=Math.min(low,y);high=Math.max(high,y);
        return high-low<=(type==TIDEGLASS?16:7);
    }
    // Use ocean floor coordinates even when the caller is in a boat or flying.
    static BlockPos seaPreview(ServerLevel l,BlockPos origin){
        for(int[] d:new int[][]{{0,0},{32,0},{-32,0},{0,32},{0,-32},{48,48},{-48,48},{48,-48},{-48,-48}}){
            var scan=new SettlementSurvey(TIDEGLASS,origin.offset(d[0],0,d[1]),0);
            if(!scan.available(l)||Settlements.get(l).nearest(scan.candidate,null,125)!=null)continue;
            if(!scan.column(l,-TIDEGLASS.z0*TIDEGLASS.width-TIDEGLASS.x0))continue;
            int i=0;
            while(i<scan.floor.length&&scan.column(l,i))i++;
            if(i!=scan.floor.length)continue;
            BlockPos c=new BlockPos(scan.candidate.getX(),scan.high,scan.candidate.getZ());
            if(l.getHeight(Heightmap.Types.WORLD_SURFACE,c.getX(),c.getZ())-1-scan.high<24)continue;
            if(new SitePlan(l,c,TIDEGLASS).place(false,scan.floor))return c;
        }
        return null;
    }
    /** Return true when the candidate is settled, rejected, or left the ticking area. */
    boolean advance(ServerLevel l,Settlements data){
        if(!available(l))return true;
        if(woods!=null&&cell<woods.length){
            int end=Math.min(cell+512,woods.length);
            while(cell<end)tree(l,cell++);
            if(cell==woods.length&&!ForestSurvey.enough(woods,roots)){data.mark(key);return true;}
            return false;
        }
        int end=Math.min(part+96,floor.length);
        while(part<end)if(!column(l,part++)){data.mark(key);return true;}
        if(part<floor.length)return false;
        BlockPos c=new BlockPos(candidate.getX(),high,candidate.getZ());
        if(type==TIDEGLASS&&l.getHeight(Heightmap.Types.WORLD_SURFACE,c.getX(),c.getZ())-1-floor[-type.z0*type.width-type.x0]<30){data.mark(key);return true;}
        // Recheck the short construction window before touching any block.
        if(data.nearest(c,null,125)!=null)return true;
        for(int j=0;j<floor.length;j++) {
            int old=floor[j];if(!column(l,j)||floor[j]!=old)return true;
        }
        if(new SitePlan(l,c,type).place(false,floor))data.mark(key);
        return true;
    }
}
