package com.tnc.wonders;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static com.tnc.wonders.Wonders.Kind.*;

final class Encounter {
    static Vec3 c(BlockPos p){return Vec3.atCenterOf(p);}
    static void motes(ServerLevel l,ParticleOptions a,Vec3 v,int count,double spread){l.sendParticles(a,v.x,v.y,v.z,count,spread,spread*.6,spread,.012);}
    static void tone(ServerLevel l,BlockPos p,SoundEvent e,float pitch){l.playSound(null,p,e,SoundSource.BLOCKS,.65f,pitch);}
    static void line(ServerLevel l,Vec3 a,Vec3 b,ParticleOptions col,int n){for(int i=1;i<=n;i++)motes(l,col,a.lerp(b,i/(double)n),1,.035);}
    static boolean clear(ServerLevel l,Vec3 a,Vec3 b){return l.hasChunkAt(BlockPos.containing(b))&&l.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,null)).getType()==HitResult.Type.MISS;}
    static boolean safe(ServerLevel l,BlockPos p){return l.hasChunkAt(p)&&!com.tnc.tnc.home.TownProtection.hazard(l,p)&&com.tnc.tnc.home.HousingService.plotAt(l,p)==null;}
    static boolean temp(ServerLevel l,BlockPos p,Block b){return l.isInWorldBounds(p)&&safe(l,p)&&(l.getBlockState(p).is(Blocks.AIR)||l.getBlockState(p).is(Blocks.CAVE_AIR))&&l.setBlock(p,b.defaultBlockState(),3);}
    static void move(ServerPlayer a,Vec3 v){a.setDeltaMovement(v);a.hurtMarked=true;}
    static void free(ServerLevel l,BlockPos p,Player by){var s=WonderPlant.scenes(l).get(p);if(s==null||s.who==null)return;
        var victim=l.getPlayerByUUID(s.who);s.who=null;s.fired=true;if(victim!=null){if(victim instanceof ServerPlayer sp)move(sp,c(p).vectorTo(sp.position()).multiply(1,0,1).normalize().scale(.38).add(0,.18,0));}
        tone(l,p,SoundEvents.CAVE_VINES_PICK_BERRIES,.7f);}
    static void act(WonderPlant plant,ServerLevel l,BlockPos p,WonderPlant.Scene s,int t,int f){
        var k=plant.k;Vec3 v=c(p);var player=s.who==null?null:l.getPlayerByUUID(s.who);ServerPlayer a=player instanceof ServerPlayer sp&&sp.isAlive()?sp:null;
        if(f==1){if(t<=3){tone(l,p,k==MAW||k==SNOWBOW?SoundEvents.AZALEA_LEAVES_BREAK:SoundEvents.AMETHYST_BLOCK_CHIME,k==MOONLAMP?.65f:1.15f);}
            if(t%4<2)motes(l,ParticleTypes.FALLING_SPORE_BLOSSOM,v,2,.3);return;}
        boolean first=!s.fired;int u=t-plant.warmup();double theta=u*.075;
        switch(k){
        case ROCKLAMP,MOONLAMP -> {
            if(u%8<2)motes(l,ParticleTypes.GLOW,v.add(0,.35,0),2,.35);
            if(k==MOONLAMP&&u<60){int ring=u/2;double rad=3+ring;
                for(int i=0;i<3;i++){double ang=ring*2.39996+i*2.094;Vec3 target=v.add(Math.cos(ang)*rad,2+Math.sin(ang*3)*rad*.28,Math.sin(ang)*rad);
                    if(!l.hasChunkAt(BlockPos.containing(target)))continue;
                    var h=l.clip(new ClipContext(v.add(0,.35,0),target,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,null));
                    BlockPos q=h.getType()==HitResult.Type.MISS?BlockPos.containing(target):h.getBlockPos().relative(h.getDirection());
                    if((ring%3==0||ring==29||h.getType()!=HitResult.Type.MISS&&i==0)&&temp(l,q,Wonders.LIGHT.get())){l.scheduleTick(q,Wonders.LIGHT.get(),Math.max(64,146-ring*3));motes(l,ParticleTypes.END_ROD,c(q),2,.4);}
                }
            }}
        case SNARE,MAW -> {
            if(a==null||a.isCreative()||a.isSpectator()||s.fired||a.distanceToSqr(v)>12)return;
            if(k==MAW&&u%6==0){Direction face=l.getBlockState(p).getValue(WonderPlant.FACING);Vec3 heart=v.add(.16*face.getStepX(),1.24,.16*face.getStepZ());motes(l,ParticleTypes.WAX_ON,heart,3,.09);}
            if(!clear(l,v.add(0,.5,0),a.getEyePosition())){s.who=null;return;}
            if(k==MAW&&u==0){tone(l,p,SoundEvents.EVOKER_FANGS_ATTACK,.65f);a.hurt(l.damageSources().sweetBerryBush(),2);}
            if(k==MAW&&u>65||k==SNARE&&u>46){free(l,p,a);return;}
            if(u%6<2){a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,9,7,false,false));if(k==MAW)a.addEffect(new MobEffectInstance(MobEffects.DARKNESS,24,0,false,false));
                for(int j=0;j<4;j++)motes(l,k==MAW?ParticleTypes.CRIMSON_SPORE:ParticleTypes.HAPPY_VILLAGER,a.position().add(.39*Math.cos(theta+j*1.57),.2+j*.12,.39*Math.sin(theta+j*1.57)),1,.03);}
            move(a,k==MAW?v.subtract(a.position()).multiply(.13,0,.13):a.getDeltaMovement().multiply(.1,1,.1));}
        case OASIS -> {if(u<=62){int r=1+u/10;if(u%10<2){oasis(l,p,r);tone(l,p,SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,.8f+r*.05f);}s.fired=true;}}
        case LADDER -> {if(u%4<2&&u<42){BlockPos q=p.above(1+u/4);if(l.hasChunkAt(q)&&Arrays.stream(Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new)).anyMatch(d->l.getBlockState(q.relative(d)).isFaceSturdy(l,q.relative(d),d.getOpposite())))temp(l,q,Wonders.RUNG.get());}}
        case BRIDGE -> {if(s.end==null&&first){s.fired=true;for(Direction d:Direction.Plane.HORIZONTAL){for(int i=3;i<=12;i++){BlockPos q=p.relative(d,i);if(l.hasChunkAt(q)&&l.getBlockState(q).is(plant)){s.end=q;break;}}if(s.end!=null)break;}}
            if(s.end!=null){int len=p.distManhattan(s.end);while(s.placed<Math.min((len+1)/2,1+u/4)){int n=++s.placed;Direction d=Direction.getNearest(s.end.getX()-p.getX(),0,s.end.getZ()-p.getZ());temp(l,p.relative(d,n),Wonders.LEAF.get());temp(l,s.end.relative(d.getOpposite(),n),Wonders.LEAF.get());if(n==(len+1)/2)tone(l,p,SoundEvents.AMETHYST_BLOCK_HIT,1.7f);}}}
        case WISH,REED,ORBIT -> {if(u%4<2){double seed=(p.asLong()%71)*.1;for(int i=0;i<(k==ORBIT?9:4);i++){
            double h=theta*.35+i*2.399+seed, r=2.4+(i%3)*2.25;Vec3 q=k==ORBIT?v.add(Math.cos(h)*r,1.4+.4*Math.sin(2*h),Math.sin(h)*r):
                v.add((u%76)*.095,1+Math.sin(u*.05+i)*.6,i*.65+Math.sin(h));if(a!=null&&q.distanceToSqr(a.getEyePosition())<2)q=q.add(q.subtract(a.getEyePosition()).normalize());motes(l,k==REED?ParticleTypes.WHITE_ASH:ParticleTypes.END_ROD,q,1,.06);}}}
        case TIDE -> {if(first){s.fired=true;s.end=shoal(l,p);}if(s.end!=null&&u%5<2){double n=Math.min(1,u/55.);Vec3 q=v.lerp(c(s.end),n);motes(l,ParticleTypes.SPLASH,q,4,.25);if(u>=54&&u<57)tone(l,s.end,SoundEvents.GRASS_STEP,1.5f);}}
        case BELL,OREMOSS -> {if(first){s.fired=true;
            if(k==OREMOSS){for(var q:BlockPos.betweenClosed(p.offset(-4,-2,-4),p.offset(4,2,4))){if(!l.hasChunkAt(q))continue;var st=l.getBlockState(q);if(st.getBlock() instanceof com.tnc.tnc.life.UncommonMagicPlants.HushcapBlock)l.setBlock(q,st.setValue(com.tnc.tnc.life.UncommonMagicPlants.HushcapBlock.QUIET,0),2);}}tone(l,p,k==BELL?SoundEvents.AMETHYST_BLOCK_RESONATE:SoundEvents.ROOTED_DIRT_HIT,.85f);s.end=cavity(l,p);}
            if(s.end!=null&&u>=16&&u<18){tone(l,s.end,SoundEvents.AMETHYST_BLOCK_CHIME,.55f);motes(l,ParticleTypes.GLOW,c(s.end),8,.7);}if(k==OREMOSS&&u<35)line(l,v,v.add(Math.sin(theta)*2,.1,Math.cos(theta)*2),ParticleTypes.GLOW,4);}
        case UPDEW -> {if(u%4<2)for(int i=0;i<4;i++){Vec3 q=v.add(Math.cos(i*1.58+theta)*.55,((u+i*7)%38)*.14,Math.sin(i*1.58+theta)*.55);if(clear(l,v,q))motes(l,ParticleTypes.BUBBLE_POP,q,2,.04);}}
        case ECHO -> {if(first&&u>=22){s.fired=true;var sound=s.voice==null?null:net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getValue(new net.minecraft.resources.ResourceLocation(s.voice));BlockPos q=p.offset(2,0,-2);tone(l,q,sound==null?SoundEvents.WOOD_STEP:sound,.92f);
            for(var mob:l.getEntitiesOfClass(net.minecraft.world.entity.PathfinderMob.class,new AABB(q).inflate(9),m->m instanceof net.minecraft.world.entity.monster.Monster&&m.getTarget()==null))mob.getNavigation().moveTo(q.getX()+.5,q.getY(),q.getZ()+.5,1);}}
        case BOAT -> {if(a==null||a.isShiftKeyDown()||!first||a.isPassenger())return;s.fired=true;s.end=waterway(l,p,a.getLookAngle());
            if(s.end!=null&&a.distanceToSqr(v)<8){var ferry=Wonders.FERRY.get().create(l);if(ferry!=null){ferry.launch(v.add(0,-.43,0),c(s.end).add(0,-.43,0));if(l.addFreshEntity(ferry))a.startRiding(ferry,true);}}}
        case SHELTER,HEARTH -> {if(u%12<2){motes(l,k==HEARTH?ParticleTypes.SMALL_FLAME:ParticleTypes.GLOW,v.add(0,.35,0),4,.38);
            if(k==HEARTH&&u<25){BlockPos snow=p.offset((u/6)%3-1,0,(u/9)%3-1);if(safe(l,snow)&&l.getBlockState(snow).is(Blocks.SNOW))l.removeBlock(snow,false);}if(k==HEARTH)for(Player near:l.players())if(near.distanceToSqr(v)<18)near.setTicksFrozen(Math.max(0,near.getTicksFrozen()-35));
            if(k==SHELTER&&u<75){BlockPos q=p.offset((u/12)%3-1,1,(u/12)/3);temp(l,q,Wonders.LIGHT.get());}}}
        case DEWLOTUS -> {if(u%6<2)motes(l,ParticleTypes.DRIPPING_WATER,v.add(0,.12,0),2,.08);}
        case SANDROOT -> {if(a!=null&&u<56){var dir=a.position().subtract(s.origin).multiply(1,0,1).normalize();if(dir.lengthSqr()<.01)dir=a.getLookAngle().multiply(1,0,1).normalize();
            Vec3 q=v.add(dir.scale(Math.min(6,u*.11)));BlockPos top=l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,BlockPos.containing(q));if(Math.abs(top.getY()-p.getY())<4){motes(l,new BlockParticleOption(ParticleTypes.BLOCK,Blocks.SAND.defaultBlockState()),c(top).add(0,-.45,0),4,.18);if(u>=48&&!s.fired){s.fired=true;motes(l,ParticleTypes.CHERRY_LEAVES,c(top),5,.1);if(l.isEmptyBlock(top)&&safe(l,top)&&l.getBlockState(top.below()).is(BlockTags.SAND))temp(l,top,Wonders.TIP.get());}}}}
        case SHADE -> {if(u%16<2)motes(l,ParticleTypes.WHITE_ASH,v.add(0,.45,0),4,.55);}
        case MOONLOTUS -> {if(first){s.fired=true;s.end=nearest(l,p,plant,10);}if(u%3<2){for(int i=0;i<3;i++){double ang=theta+i*2.094;Vec3 center=a!=null&&a.distanceToSqr(v)<36?a.position():v;Vec3 q=center.add(1.3*Math.cos(ang),.16,1.3*Math.sin(ang));if(u>65)q=q.lerp(c(s.end==null?p:s.end),Math.min(1,(u-65)/40.));line(l,q,q.add(-.24*Math.sin(ang),.03,.24*Math.cos(ang)),ParticleTypes.GLOW,3);}}}
        case AIR -> {if(u%24<2){motes(l,ParticleTypes.BUBBLE,v.add(0,.6,0),16,.3);tone(l,p,SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,1);for(Player n:l.players())if(n.isInWater()&&n.distanceToSqr(v)<9)n.setAirSupply(Math.min(n.getMaxAirSupply(),n.getAirSupply()+65));}}
        case SNOWBOW -> {if(first){s.fired=true;var q=p.below();while(q.getY()>p.getY()-7&&l.isEmptyBlock(q))q=q.below();motes(l,ParticleTypes.SNOWFLAKE,c(q.above()),48,.9);tone(l,q,SoundEvents.POWDER_SNOW_FALL,.75f);for(var e:l.getEntitiesOfClass(LivingEntity.class,new AABB(q.above()).inflate(1.3)))e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,45,2));}}
        case GLIDER -> {if(a==null||a.isShiftKeyDown())return;if(first){s.fired=true;s.end=landing(l,p,Vec3.atLowerCornerOf(l.getBlockState(p).getValue(WonderPlant.FACING).getNormal()));}
            if(s.end!=null&&u<34&&a.distanceToSqr(v)<180){Vec3 dest=c(s.end).add(0,.6,0);Vec3 d=dest.subtract(a.position()).multiply(1,0,1);if(d.length()<.75)return;Vec3 speed=d.normalize().scale(Math.min(.39,d.length()*.16)).add(0,u<13?.25:Math.max(-.14,(dest.y-a.getY())*.1),0);if(clear(l,a.getEyePosition(),a.getEyePosition().add(speed.scale(2)))){move(a,speed);a.fallDistance=0;a.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,45,0,false,false));}}}
        case GRAIN,FOOTSTEP -> {if(u%4<2){if(k==GRAIN){Vec3 d=a==null?new Vec3(1,0,0):a.getLookAngle().multiply(1,0,1).normalize();double distance=a!=null&&(a.isPassenger()||a.isSprinting())?8:2.5;Vec3 q=v.add(d.scale(Math.min(1,u/32.)*distance));motes(l,ParticleTypes.WAX_ON,q,7,.7);}
             else if(u<62)motes(l,ParticleTypes.GLOW,v.add(0,.1,0),3,.22);}}
        }
    }
    static BlockPos nearest(ServerLevel l,BlockPos p,Block b,int r){for(BlockPos q:BlockPos.betweenClosed(p.offset(-r,-1,-r),p.offset(r,1,r)))if(!p.equals(q)&&l.hasChunkAt(q)&&l.getBlockState(q).is(b))return q.immutable();return null;}
    static BlockPos cavity(ServerLevel l,BlockPos p){for(int j=3;j<=12;j++)for(Direction d:List.of(Direction.DOWN,Direction.NORTH,Direction.WEST,Direction.SOUTH,Direction.EAST)){BlockPos q=p.relative(d,j);if(l.hasChunkAt(q)&&l.isEmptyBlock(q)&&l.isEmptyBlock(q.above())&&!l.canSeeSky(q)&&!l.isEmptyBlock(q.below())&&clear(l,c(p),c(q)))return q;}return null;}
    static BlockPos shoal(ServerLevel l,BlockPos p){for(Direction d:Direction.Plane.HORIZONTAL){boolean water=false;for(int i=1;i<=12;i++){var q=p.relative(d,i);if(!l.hasChunkAt(q))break;if(l.getFluidState(q.below()).is(FluidTags.WATER)&&!l.getFluidState(q.below(2)).is(FluidTags.WATER)){water=true;continue;}if(water&&l.getBlockState(q.below()).isFaceSturdy(l,q.below(),Direction.UP))return q;break;}}return null;}
    static BlockPos waterway(ServerLevel l,BlockPos p,Vec3 aim){Direction best=null;int n=4;for(Direction d:Direction.Plane.HORIZONTAL){int i=1;for(;i<=13;i++){var q=p.relative(d,i);if(!l.hasChunkAt(q)||!l.isEmptyBlock(q)||!l.isEmptyBlock(q.above())||!l.getFluidState(q.below()).is(FluidTags.WATER))break;}if(i>n&&l.hasChunkAt(p.relative(d,i))&&l.getBlockState(p.relative(d,i).below()).isFaceSturdy(l,p.relative(d,i).below(),Direction.UP)){n=i;best=d;}}return best==null?null:p.relative(best,n-1);}
    static BlockPos landing(ServerLevel l,BlockPos p,Vec3 aim){for(Direction d:Direction.Plane.HORIZONTAL){if(aim.x*d.getStepX()+aim.z*d.getStepZ()<-.25)continue;boolean gap=false;for(int i=1;i<=10;i++){var q=p.relative(d,i);if(!l.hasChunkAt(q)||!l.isEmptyBlock(q)||!l.isEmptyBlock(q.above()))break;if(!l.getBlockState(q.below()).isFaceSturdy(l,q.below(),Direction.UP)){gap=true;continue;}if(gap&&i>=4&&clear(l,c(p).add(0,1,0),c(q).add(0,1,0)))return q;}}return null;}
    static void oasis(ServerLevel l,BlockPos p,int r){for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){double d=Math.sqrt(x*x+z*z);if(d>r||d<=r-1||d>5.6+.75*Math.sin(x+z*.5))continue;
        BlockPos q=p.offset(x,0,z);if(!l.hasChunkAt(q)||!l.hasChunkAt(q.offset(1,0,1))||!l.hasChunkAt(q.offset(-1,0,-1)))continue;if(l.isEmptyBlock(q))q=q.below();if(l.isEmptyBlock(q))q=q.below();
        if(Math.abs(q.getY()-p.getY()+1)>1||!safe(l,q)||Habitat.Placed.get(l).sand.contains(q.asLong())||!l.getBlockState(q).is(BlockTags.SAND)||!l.isEmptyBlock(q.above()))continue;
        boolean basin=d<2.4&&l.getBlockState(q.below()).isFaceSturdy(l,q.below(),Direction.UP);for(Direction face:Direction.Plane.HORIZONTAL)if(!l.getBlockState(q.relative(face)).is(Blocks.WATER)&&!l.getBlockState(q.relative(face)).isFaceSturdy(l,q.relative(face),face.getOpposite()))basin=false;
        l.setBlock(q,basin?Blocks.WATER.defaultBlockState():Blocks.GRASS_BLOCK.defaultBlockState(),3);if(!basin&&(x*x+z*7)%3==0)l.setBlock(q.above(),((x+z)%4==0?Blocks.BLUE_ORCHID:Blocks.GRASS).defaultBlockState(),3);motes(l,ParticleTypes.HAPPY_VILLAGER,c(q.above()),2,.2);}}
}

