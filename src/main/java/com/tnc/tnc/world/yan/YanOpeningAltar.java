package com.tnc.tnc.world.yan;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The storm basin used only in the playable prologue. */
final class YanOpeningAltar {
    static final int EDGE=79, PEAK=YanSanctuaryLayout.FLOOR+54, OLD_EDGE = 42;
    static final int WALK_LIMIT = 35;
    static final int FLOOR = YanSanctuaryLayout.FLOOR;
    static final int FEET = YanSanctuaryLayout.ALTAR_HEIGHT + 1;

    private YanOpeningAltar() {}

    static double gauge(double x, double z) {
        return Math.max(Math.max(Math.abs(x), Math.abs(z)), .75 * (Math.abs(x) + Math.abs(z)));
    }

    static Vec3 limit(Vec3 destination, BlockPos center) {
        double x = destination.x - (center.getX() + .5);
        double z = destination.z - (center.getZ() + .5);
        double radius = gauge(x, z);
        if (radius <= WALK_LIMIT) return destination;
        double scale = WALK_LIMIT / radius;
        return new Vec3(center.getX() + .5 + x * scale, destination.y, center.getZ() + .5 + z * scale);
    }

    static boolean floorPoint(Vec3 point, BlockPos center) {
        return gauge(point.x - center.getX() - .5, point.z - center.getZ() - .5) <= WALK_LIMIT + 1.e-6
                && Math.abs(point.y - FEET) < .1;
    }

    static BlockState legacy(int x, int y, int z) {
        BlockState old = YanSanctuaryLayout.platform(x, y, z);
        int height = y - FLOOR;
        int distance = (int)Math.ceil(gauge(x, z));
        if (height < 0 || height > 3 || distance > OLD_EDGE) return old;
        // Preserve the central altar, original inlays and raised braziers.
        if (distance <= 21 || !old.isAir() && height > 0) return old;
        int stepEdge = OLD_EDGE - height * 2;
        if (distance > stepEdge) return old;
        if (distance == stepEdge || height == 3 && (distance == 30 || distance == 33)) {
            return YanSanctuary.OBSIDIAN.defaultBlockState();
        }
        if (height == 0) return old;
        return height == 3 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    private static final int[][] TOP=new int[2*EDGE+1][2*EDGE+1];
    static {
        for(int x=-EDGE;x<=EDGE;x++) for(int z=-EDGE;z<=EDGE;z++){
            double r=Math.hypot(x,z),a=Math.atan2(x,-z);
            double slope=Math.max(0,Math.min(1,Math.min((r-44)/19,(80-r)/10)));
            double ridge=29+9*Math.cos(a*13)+6*Math.sin(23*a+1)+4*Math.cos(36*a)
                +3*Math.sin(x*.55+z*.24)+2*Math.cos(z*.91-x*.14)+2*Math.sin(x*3.1+z*1.9);
            double pass=Math.min(1,.09+Math.pow(Math.abs(a)*2.05,3));
            TOP[x+EDGE][z+EDGE]=FEET-1+(int)(slope*pass*Math.min(50,Math.max(2,ridge)));
        }
    }
    static int height(int x,int z){ return TOP[x+EDGE][z+EDGE]; }
    static BlockState block(int x,int y,int z){
        if(Math.abs(x)>EDGE||Math.abs(z)>EDGE||y<FLOOR)return YanSanctuaryLayout.platform(x,y,z);
        int top=height(x,z);
        if(y>top)return Blocks.AIR.defaultBlockState();
        int grain=(x*73856093^z*19349663^y*83492791)&31;
        if(y<FEET){
            double flow=Math.sin(x*.19+z*.09)+Math.cos(z*.34+.6*Math.sin(.29*x))+.012*grain;
            return (flow<-.95?Blocks.BLACKSTONE:flow>1.4?Blocks.DEEPSLATE:Blocks.POLISHED_BASALT).defaultBlockState();
        }
        int seam=(int)(y+x*.65+4*Math.sin(z*.3));
        return (seam%13==0&&grain<7?Blocks.CRYING_OBSIDIAN:seam%8<2?Blocks.BASALT:
            grain<6?Blocks.OBSIDIAN:Blocks.BLACKSTONE).defaultBlockState();
    }
    static void upgradeChunk(ServerLevel level,ChunkPos chunk,int laneX){
        var pos=new BlockPos.MutableBlockPos();
        for(int x=chunk.getMinBlockX()-laneX;x<=chunk.getMaxBlockX()-laneX;x++)
        for(int z=chunk.getMinBlockZ();z<=chunk.getMaxBlockZ();z++){
            if(Math.abs(x)>EDGE||Math.abs(z)>EDGE)continue;
            for(int y=FLOOR;y<=Math.max(height(x,z),YanSanctuaryLayout.STRUCTURE_TOP);y++){
                pos.set(x+laneX,y,z);
                var old=level.getBlockState(pos);
                var next=block(x,y,z);
                if(old!=next && (old==legacy(x,y,z)||old==YanSanctuaryLayout.platform(x,y,z)))level.setBlock(pos,next,18);
            }
        }
    }
}
