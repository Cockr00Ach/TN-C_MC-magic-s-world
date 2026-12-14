package com.tnc.wonders;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.*;
import net.minecraftforge.event.level.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import static com.tnc.wonders.Wonders.Kind.*;

@Mod.EventBusSubscriber(modid="tncwonders")
public final class Habitat {
    static final Map<ServerLevel,ArrayDeque<ChunkPos>> fresh=new WeakHashMap<>();
    static final class Placed extends SavedData{
        final Set<Long> sand=new HashSet<>();
        static Placed get(ServerLevel w){return w.getDataStorage().computeIfAbsent(n->{var d=new Placed();for(long a:n.getLongArray("sand"))d.sand.add(a);return d;},Placed::new,"tnc_wonders_placed_sand");}
        public CompoundTag save(CompoundTag n){n.putLongArray("sand",sand.stream().mapToLong(i->i).toArray());return n;}
    }
    @SubscribeEvent public static void placed(BlockEvent.EntityPlaceEvent e){if(e.getLevel() instanceof ServerLevel w&&e.getPlacedBlock().is(BlockTags.SAND)){var d=Placed.get(w);d.sand.add(e.getPos().asLong());d.setDirty();}}
    @SubscribeEvent public static void broken(BlockEvent.BreakEvent e){if(e.getLevel() instanceof ServerLevel w){if(e.getState().is(BlockTags.SAND)){var d=Placed.get(w);if(d.sand.remove(e.getPos().asLong()))d.setDirty();}signal(w,e.getPos(),e.getPlayer(),"minecraft:block.stone.break",true);}}
    @SubscribeEvent public static void arrow(net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Stop e){if(e.getEntity() instanceof ServerPlayer a&&e.getItem().getItem() instanceof net.minecraft.world.item.BowItem)signal(a.serverLevel(),a.blockPosition(),a,"minecraft:entity.arrow.shoot",false);}
    @SubscribeEvent public static void step(TickEvent.PlayerTickEvent e){if(e.phase==TickEvent.Phase.END&&e.player instanceof ServerPlayer a&&a.tickCount%16==0&&a.isSprinting())signal(a.serverLevel(),a.blockPosition(),a,"minecraft:block.grass.step",false);}
    static final Map<ServerLevel,Map<Long,Set<BlockPos>>> ears=new WeakHashMap<>();
    static void listen(ServerLevel w,BlockPos p,Wonders.Kind k,boolean add){
        if(k!=BELL&&k!=ECHO&&k!=OREMOSS)return;
        var by=ears.computeIfAbsent(w,unused->new HashMap<>());long key=new ChunkPos(p).toLong();
        if(add)by.computeIfAbsent(key,unused->new HashSet<>()).add(p.immutable());else{var set=by.get(key);if(set!=null){set.remove(p);if(set.isEmpty())by.remove(key);}}}
    static void signal(ServerLevel w,BlockPos p,Player a,String voice,boolean mine){
        if(a.isSpectator())return;var by=ears.get(w);if(by==null)return;
        for(int x=(p.getX()-7)>>4;x<=(p.getX()+7)>>4;x++)for(int z=(p.getZ()-7)>>4;z<=(p.getZ()+7)>>4;z++){
        var set=by.get(ChunkPos.asLong(x,z));if(set==null)continue;for(BlockPos q:set){if(!q.closerThan(p,7)||!w.hasChunkAt(q))continue;
            if(w.getBlockState(q).getBlock() instanceof WonderPlant plant&&(plant.k==ECHO||mine&&(plant.k==OREMOSS||plant.k==BELL)))plant.begin(w,q,a,voice);}}}
    @SubscribeEvent public static void load(ChunkEvent.Load e){if(e.isNewChunk()&&e.getLevel() instanceof ServerLevel w&&w.dimension()==Level.OVERWORLD)fresh.computeIfAbsent(w,k->new ArrayDeque<>()).add(e.getChunk().getPos());}
    @SubscribeEvent public static void unload(ChunkEvent.Unload e){if(e.getLevel() instanceof ServerLevel w){var by=ears.get(w);if(by!=null)by.remove(e.getChunk().getPos().toLong());var la=WonderPlant.latched.get(w);if(la!=null)la.keySet().removeIf(p->new ChunkPos(p).equals(e.getChunk().getPos()));var m=WonderPlant.scenes.get(w);if(m!=null)m.keySet().removeIf(p->new ChunkPos(p).equals(e.getChunk().getPos()));}}
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent e){if(e.phase==TickEvent.Phase.END&&e.level instanceof ServerLevel w){var q=fresh.get(w);if(q==null)return;for(int i=0;i<3&&!q.isEmpty();i++){var pos=q.removeFirst();var chunk=w.getChunkSource().getChunkNow(pos.x,pos.z);if(chunk!=null)populate(w,chunk);}}}
    static void populate(ServerLevel w,LevelChunk chunk){var cp=chunk.getPos();var r=RandomSource.create(w.getSeed()^cp.toLong()*0x9e3779b97f4a7c15L);
        if(r.nextInt(4)!=0||chunk.getInhabitedTime()>1200||!chunk.getBlockEntitiesPos().isEmpty()||chunk.getAllStarts().values().stream().anyMatch(s->s.isValid())||!chunk.getAllReferences().values().stream().allMatch(Set::isEmpty)
            ||!com.tnc.tnc.world.WildPlantIslandBounds.allows(w,cp)||com.tnc.tnc.world.stonecrest.WildPlantLandmarkMask.occupiesTerrain(w,cp))return;
        boolean cave=r.nextInt(3)==0;for(int trial=0;trial<5;trial++){
            int x=cp.getMinBlockX()+2+r.nextInt(12),z=cp.getMinBlockZ()+2+r.nextInt(12);
            var p=new BlockPos(x,chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x&15,z&15)+1,z);var bio=w.getBiome(p);Wonders.Kind k;
            if(cave){int ceiling=p.getY()-7;int start=r.nextInt(2)==0?ceiling:Math.min(ceiling,6+r.nextInt(32));BlockPos floor=null;
                for(int y=start;y>w.getMinBuildHeight()+3;y--){var q=new BlockPos(x,y,z);if(w.getBlockState(q.below()).is(BlockTags.BASE_STONE_OVERWORLD)&&w.isEmptyBlock(q)&&w.isEmptyBlock(q.above())&&!w.canSeeSky(q)){floor=q;break;}}if(floor==null)continue;p=floor;
                k=pick(r,ROCKLAMP,ROCKLAMP,ROCKLAMP,UPDEW,OREMOSS,BELL,BRIDGE);if(r.nextInt(24)==0&&largeCave(w,p))k=MOONLAMP;
            }else if(w.getFluidState(p.below()).is(FluidTags.WATER)){k=pick(r,BOAT,REED,MOONLOTUS,AIR,TIDE);
                if(k==AIR){while(p.getY()>w.getMinBuildHeight()+2&&w.getFluidState(p.below()).is(FluidTags.WATER))p=p.below();if(!w.getBlockState(p).is(Blocks.WATER)||!w.getFluidState(p.above()).is(FluidTags.WATER)||w.canSeeSky(p)&&p.getY()>=w.getSeaLevel()-2)continue;}}
            else if(bio.is(net.minecraft.world.level.biome.Biomes.DESERT)||bio.is(BiomeTags.IS_BADLANDS)){k=pick(r,DEWLOTUS,SANDROOT,SHADE,DEWLOTUS);if(r.nextInt(8)==0)k=OASIS;}
            else if(bio.value().coldEnoughToSnow(p)||bio.is(BiomeTags.IS_MOUNTAIN)){k=pick(r,HEARTH,SNOWBOW,GLIDER,LADDER);}
            else if(bio.is(BiomeTags.IS_FOREST)||bio.is(BiomeTags.IS_JUNGLE)||bio.is(BiomeTags.IS_TAIGA)){k=pick(r,SNARE,ECHO,WISH,FOOTSTEP,SHELTER);if(r.nextInt(12)==0)k=MAW;}
            else{k=r.nextInt(32)==0?ORBIT:pick(r,GRAIN,FOOTSTEP,WISH);}
            if(k!=AIR&&!w.isEmptyBlock(p)&&!w.getBlockState(p).is(Blocks.GRASS)&&!w.getBlockState(p).is(Blocks.SNOW))continue;
            if(!Encounter.safe(w,p))continue;Direction dir=Direction.NORTH;
            if(k==BELL||k==SNOWBOW){BlockPos cap=null;for(int j=1;j<=(k==BELL?15:7);j++){var q=p.above(j);if(!w.isEmptyBlock(q)){if(j>=3&&(w.getBlockState(q).is(BlockTags.LEAVES)||w.getBlockState(q).is(BlockTags.LOGS)||w.getBlockState(q).is(BlockTags.BASE_STONE_OVERWORLD)))cap=q.below();break;}}if(cap==null)continue;p=cap;}
            if(k==MAW&&(!w.isEmptyBlock(p.above())||!w.isEmptyBlock(p.above(2))))continue;
            if(k==BRIDGE||k==GLIDER){BlockPos dst=Encounter.landing(w,p,Vec3.ZERO);if(dst==null||!in(cp,dst)||!Encounter.safe(w,dst))continue;dir=Direction.getNearest(dst.getX()-x,0,dst.getZ()-z);if(k==BRIDGE)put(w,dst,k,dir.getOpposite());}
            if(k==LADDER){boolean wall=false;for(Direction d:Direction.Plane.HORIZONTAL)if(w.getBlockState(p.above(3).relative(d)).isFaceSturdy(w,p.above(3).relative(d),d.getOpposite()))wall=true;if(!wall)continue;}
            if(k==SHELTER){boolean wood=false;for(Direction d:Direction.Plane.HORIZONTAL)for(int j=1;j<=3;j++){var q=p.relative(d,j);if(in(cp,q)&&w.getBlockState(q).is(BlockTags.LOGS))wood=true;}if(!wood)continue;}
            if(k==TIDE){BlockPos shore=null;for(Direction side:Direction.Plane.HORIZONTAL){var rim=p.relative(side);if(in(cp,rim)&&w.isEmptyBlock(rim)&&w.getBlockState(rim.below()).isFaceSturdy(w,rim.below(),Direction.UP)&&Encounter.shoal(w,rim)!=null&&Encounter.safe(w,rim)){shore=rim;break;}}if(shore==null)continue;p=shore;}
            if(k==BOAT){var dst=Encounter.waterway(w,p,Vec3.ZERO);if(dst==null)continue;dir=Direction.getNearest(dst.getX()-x,0,dst.getZ()-z);}
            if(k==UPDEW&&!waterNear(w,p,cp))continue;
            if(!cave&&k!=AIR&&!w.getFluidState(p.below()).is(FluidTags.WATER)&&!(w.getBlockState(p.below()).is(BlockTags.DIRT)||w.getBlockState(p.below()).is(BlockTags.SAND)||w.getBlockState(p.below()).is(BlockTags.BASE_STONE_OVERWORLD)||w.getBlockState(p.below()).is(Blocks.SNOW_BLOCK)||k==TIDE||k==SNOWBOW))continue;
            if(k==SHELTER&&!hollow(w,p,cp))continue;
            
            put(w,p,k,dir);
            if(k==OREMOSS||k==ROCKLAMP&&r.nextInt(3)==0){var mushroom=com.tnc.tnc.life.UncommonMagicPlants.HUSHCAP;if(mushroom!=null)for(Direction d:Direction.Plane.HORIZONTAL){var q=p.relative(d,2);if(in(cp,q)&&w.isEmptyBlock(q)&&Encounter.safe(w,q)){var state=mushroom.defaultBlockState().setValue(com.tnc.tnc.life.UncommonMagicPlants.HushcapBlock.AGE,3).setValue(com.tnc.tnc.life.UncommonMagicPlants.HushcapBlock.QUIET,3);if(state.canSurvive(w,q)){w.setBlock(q,state,2);break;}}}}
            if(k==GRAIN||k==FOOTSTEP||k==WISH||k==REED||k==SHADE){for(int j=0;j<13;j++){var q=p.offset(r.nextInt(9)-4,0,r.nextInt(9)-4);if(!in(cp,q))continue;q=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);if(Math.abs(q.getY()-p.getY())<3&&w.isEmptyBlock(q)&&Encounter.safe(w,q)&&(w.getBlockState(q.below()).getBlock()==w.getBlockState(p.below()).getBlock()))put(w,q,k,dir);}}
            return;
        }}
    // Fallen log with two open ends, dry seating space and light under the roof.
    static boolean hollow(ServerLevel w,BlockPos p,ChunkPos cp){
        var shell=new ArrayList<BlockPos>();
        for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)for(int y=0;y<=3;y++){
            if(!(Math.abs(i)==2&&y<=2||y==3&&Math.abs(i)<=1))continue;var q=p.offset(i,y,j);
            if(!in(cp,q)||!Encounter.safe(w,q)||!(w.isEmptyBlock(q)||w.getBlockState(q).is(BlockTags.LEAVES)||w.getBlockState(q).is(Blocks.GRASS)))return false;shell.add(q);}
        for(int i=-1;i<=1;i++)for(int j=-2;j<=2;j++)for(int y=0;y<3;y++)if(!w.getBlockState(p.offset(i,y,j)).getCollisionShape(w,p.offset(i,y,j)).isEmpty())return false;
        for(var q:shell){var wood=Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z);w.setBlock(q,wood,2);}
        return true;
    }
    static boolean in(ChunkPos c,BlockPos p){return c.x==p.getX()>>4&&c.z==p.getZ()>>4;}
    static void put(ServerLevel w,BlockPos p,Wonders.Kind k,Direction d){var b=Wonders.PLANTS.get(k).get();w.setBlock(p,b.defaultBlockState().setValue(WonderPlant.FACING,d),2);}
    static boolean waterNear(ServerLevel w,BlockPos p,ChunkPos cp){for(BlockPos q:BlockPos.betweenClosed(p.offset(-3,-1,-3),p.offset(3,1,3)))if(in(cp,q)&&w.getFluidState(q).is(FluidTags.WATER))return true;return false;}
    static boolean largeCave(ServerLevel w,BlockPos p){int open=0;for(Direction d:Direction.Plane.HORIZONTAL)if(Encounter.clear(w,Encounter.c(p),Encounter.c(p.relative(d,14).above(3))))open++;return open>=2&&Encounter.clear(w,Encounter.c(p),Encounter.c(p.above(7)));}
    static Wonders.Kind pick(RandomSource r,Wonders.Kind... ks){return ks[r.nextInt(ks.length)];}
}
