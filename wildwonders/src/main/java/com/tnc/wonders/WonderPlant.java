package com.tnc.wonders;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static com.tnc.wonders.Wonders.Kind.*;

public final class WonderPlant extends Block {
    static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING; static final IntegerProperty PHASE=IntegerProperty.create("phase",0,3);
    final Wonders.Kind k;
    static final Map<ServerLevel,Map<BlockPos,UUID>> latched=new WeakHashMap<>();
    static Map<BlockPos,UUID> latches(ServerLevel w){return latched.computeIfAbsent(w,l->new HashMap<>());}
    @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockState s){return k==AIR?net.minecraft.world.level.material.Fluids.WATER.getSource(false):super.getFluidState(s);}
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
    static class Scene {long start; UUID who; Vec3 origin; BlockPos end; String voice; boolean fired; int placed; Scene(long t, Player p){start=t;if(p!=null){who=p.getUUID();origin=p.position();}}}
    static final Map<ServerLevel,Map<BlockPos,Scene>> scenes=new WeakHashMap<>();
    static Map<BlockPos,Scene> scenes(ServerLevel w){return scenes.computeIfAbsent(w,v->new HashMap<>());}
    WonderPlant(Wonders.Kind kind){super(BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.FLOWERING_AZALEA).lightLevel(s->{
        int f=s.getValue(PHASE);if(f==0)return 0;return switch(kind){case ROCKLAMP,MOONLAMP,SHELTER,HEARTH -> f==2?14:6;case MOONLOTUS,ORBIT,FOOTSTEP -> f==2?7:2; default -> 0;};}));k=kind;registerDefaultState(stateDefinition.any().setValue(PHASE,0));}
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(PHASE,FACING);}
    public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return k==MAW?Block.box(-6,0,-6,22,43,22):Block.box(2,0,2,14,11,14);}
    @Override public void onPlace(BlockState s,Level w,BlockPos p,BlockState old,boolean moving){if(w instanceof ServerLevel l&&!s.is(old.getBlock())){Habitat.listen(l,p,k,true);w.scheduleTick(p,this,5+w.random.nextInt(14));}}
    @Override public void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving){if(!s.is(next.getBlock())&&w instanceof ServerLevel l){scenes(l).remove(p);latches(l).remove(p);Habitat.listen(l,p,k,false);}super.onRemove(s,w,p,next,moving);}
    boolean begin(ServerLevel w,BlockPos p,Player player,String sound){
        if(w.getBlockState(p).getBlock()!=this||w.getBlockState(p).getValue(PHASE)!=0)return false;
        var sc=new Scene(w.getGameTime(),player);sc.voice=sound; scenes(w).put(p.immutable(),sc);
        var next=w.getBlockState(p).setValue(PHASE,1);
        if(player!=null&&k==MAW)next=next.setValue(FACING,Direction.fromYRot(player.getYRot()).getOpposite());
        w.setBlock(p,next,2);w.scheduleTick(p,this,1);return true;
    }
    @Override public void tick(BlockState s,ServerLevel w,BlockPos p,RandomSource rng){
        int f=s.getValue(PHASE);if(f==0){
            var player=w.getNearestPlayer(p.getX()+.5,p.getY()+.5,p.getZ()+.5,range(),false);
            Habitat.listen(w,p,k,true);
            var latch=latches(w).get(p);
            var previous=latch==null?null:w.getPlayerByUUID(latch);
            if(previous==null||previous.distanceToSqr(Vec3.atCenterOf(p))>Math.pow(range()+1.25,2))latches(w).remove(p);
            if(player instanceof ServerPlayer sp&&!sp.isSpectator()&&!sp.getUUID().equals(latches(w).get(p))&&auto(w,p,sp)&&begin(w,p,sp,null))latches(w).put(p.immutable(),sp.getUUID());
            w.scheduleTick(p,this,player==null?8:3);return;
        }
        Scene sc=scenes(w).get(p);if(sc==null){if(k==OASIS&&f==3)return;w.setBlock(p,s.setValue(PHASE,0),2);w.scheduleTick(p,this,25);return;}
        int t=(int)(w.getGameTime()-sc.start),hold=hold();
        if(f==1&&t>=warmup()){sc.start=w.getGameTime()-warmup();t=warmup();w.setBlock(p,s.setValue(PHASE,2),2);f=2;}
        if(f!=3&&t>=hold){w.setBlock(p,s.setValue(PHASE,3),2);f=3;}
        if(t>=hold+cooldown()){scenes(w).remove(p);if(k==OASIS&&sc.fired)return;w.setBlock(p,s.setValue(PHASE,0),2);w.scheduleTick(p,this,15);return;}
        if(f!=3){Encounter.act(this,w,p,sc,t,f);
            if(t%16<2){var from=sc.origin!=null&&sc.origin.distanceToSqr(Vec3.atCenterOf(p))<144?sc.origin.add(0,.08,0):Vec3.atCenterOf(p).add(-.9,-.45,.7);
                var to=sc.end==null?Vec3.atCenterOf(p).add(0,.18,0):Vec3.atCenterOf(sc.end);
                com.tnc.tnc.mana.sight.ManaSightServer.record(w,from,to,2,k==MOONLAMP?0xbfa6ff:0x81d5ad,com.tnc.tnc.mana.sight.ManaFlow.PLANT);}}
        w.scheduleTick(p,this,f==3?20:2);
    }
    double range(){return switch(k){case ORBIT,SHADE,REED,SHELTER,WISH -> 13;case LADDER,SNOWBOW -> 6;case HEARTH,MOONLAMP -> 4;case SNARE,FOOTSTEP,GRAIN,GLIDER,SANDROOT -> 1.9;default -> 3.2;};}
    int hold(){return switch(k){case ORBIT,SHELTER,SHADE -> 420;case OASIS -> 100;case SNARE -> 67;case MAW -> 100;case ROCKLAMP,MOONLAMP,BRIDGE,LADDER -> 240;case BOAT -> 190;default -> 124;};}
    int warmup(){return switch(k){case MAW -> 20;case FOOTSTEP -> 34;case SNOWBOW -> 14;default -> 8;};}
    int cooldown(){return switch(k){case MAW,SNARE,GLIDER,SNOWBOW -> 240;case MOONLAMP,ORBIT -> 1200;default -> 90;};}
    boolean auto(ServerLevel w,BlockPos p,Player a){long sky=w.getDayTime()%24000;return switch(k){
        case OASIS,BRIDGE,MOONLOTUS,ECHO,OREMOSS,BELL -> false;
        case HEARTH -> true;
        case BOAT -> !a.isPassenger()&&!a.isShiftKeyDown()&&a.position().distanceToSqr(Vec3.atBottomCenterOf(p))<1.6;
        case SNARE,MAW -> !a.isCreative()&&Encounter.clear(w,Vec3.atCenterOf(p).add(0,.3,0),a.getEyePosition());
        case ROCKLAMP,MOONLAMP -> Encounter.clear(w,Vec3.atCenterOf(p),a.getEyePosition());case REED -> sky>=11500&&sky<14300;case ORBIT -> sky>13800&&sky<22100&&!w.isRaining();case SHELTER -> w.isThundering()&&w.isNight();
        case DEWLOTUS -> sky<1800||sky>22800||!w.canSeeSky(p.above());
        case SHADE -> sky>10200&&sky<13700;case SANDROOT -> a.isSprinting();
        case AIR -> a.isInWater();case GLIDER -> a.blockPosition().closerThan(p,1.8);default -> true;};}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player a,InteractionHand hand,BlockHitResult hit){
        if(l.isClientSide)return InteractionResult.SUCCESS;
        ServerLevel w=(ServerLevel)l;
        if(k==DEWLOTUS&&s.getValue(PHASE)==2&&a.getItemInHand(hand).is(Items.GLASS_BOTTLE)){
            var sc=scenes(w).get(p);if(sc!=null&&!sc.fired){sc.fired=true;a.setItemInHand(hand,ItemUtils.createFilledResult(a.getItemInHand(hand),a,net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION),net.minecraft.world.item.alchemy.Potions.WATER)));}return InteractionResult.CONSUME;}
        if((k==SNARE||k==MAW)&&s.getValue(PHASE)==2){Encounter.free(w,p,a);return InteractionResult.CONSUME;}
        if(k==MOONLOTUS&&!w.isNight())return InteractionResult.PASS;
        if(k==OASIS&&(!Encounter.safe(w,p)||!w.getBlockState(p.below()).is(net.minecraft.tags.BlockTags.SAND)))return InteractionResult.FAIL;
        if(k==OASIS||k==BRIDGE||k==MOONLOTUS||k==LADDER||k==BOAT)begin(w,p,a,null);
        return InteractionResult.CONSUME;
    }
    @Override public void attack(BlockState s,Level l,BlockPos p,Player a){if(l instanceof ServerLevel w&&(k==SNARE||k==MAW)&&s.getValue(PHASE)!=0)Encounter.free(w,p,a);}
    @Override public void onProjectileHit(Level l,BlockState s,BlockHitResult h,Projectile arrow){if(l instanceof ServerLevel w&&k==SNOWBOW)begin(w,h.getBlockPos(),arrow.getOwner() instanceof Player a?a:null,null);}
}

