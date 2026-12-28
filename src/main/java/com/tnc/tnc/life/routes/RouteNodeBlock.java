package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public class RouteNodeBlock extends Block implements EntityBlock {
    public final RouteKind kind;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT=net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
    public RouteNodeBlock(RouteKind kind){super(BlockBehaviour.Properties.copy(Blocks.COPPER_BLOCK).strength(2).noOcclusion().lightLevel(s->s.getValue(LIT)?kind==RouteKind.LAMP?11:kind==RouteKind.BRIGHT_LAMP||kind==RouteKind.NIGHTLIGHT?15:0:0));this.kind=kind;registerDefaultState(stateDefinition.any().setValue(LIT,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(LIT);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new RouteNodeEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return !l.isClientSide&&t==RouteContent.NODE_ENTITY.get()?(world,p,state,be)->RouteNodeEntity.tick((net.minecraft.server.level.ServerLevel)world,p,(RouteNodeEntity)be):null;}
    @Override public boolean isSignalSource(BlockState s){return kind==RouteKind.ALARM;}
    @Override public int getSignal(BlockState s,BlockGetter l,BlockPos p,Direction d){return kind==RouteKind.ALARM&&s.getValue(LIT)?15:0;}
    @Override public void stepOn(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.Entity entity){
        super.stepOn(level,pos,state,entity);
        if(kind!=RouteKind.TRAP||!(level instanceof net.minecraft.server.level.ServerLevel server)
                ||!(entity instanceof net.minecraft.world.entity.Mob mob)||!PitcherTrap.safe(mob)
                ||!(level.getBlockEntity(pos) instanceof RouteNodeEntity pod)
                ||pod.trapLinkUntil<=level.getGameTime()||pod.lastTrapCheck==level.getGameTime())return;
        var base=BlockPos.of(pod.getPersistentData().getLong("GuardBase"));
        if(level.hasChunkAt(base)&&level.getBlockEntity(base) instanceof RouteNodeEntity nest
                &&nest.kind()==RouteKind.NEST&&nest.owner!=null&&nest.owner.equals(pod.owner)
                &&base.distSqr(pos)<=144&&GardenGuard.domain(server,base,pos,nest.owner)){
            pod.lastTrapCheck=level.getGameTime();
            PitcherTrap.run(server,nest,pod);
        }
    }
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return kind==RouteKind.TRAP?Block.box(0,0,0,16,2,16):kind==RouteKind.MEAL_PLATE?Block.box(1,0,1,15,2,15):kind.wire()?Block.box(5,0,5,11,4,11):Block.box(1,0,1,15,12,15);}
    @Override public VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return kind==RouteKind.SHELL_NUT?Block.box(1,0,1,15,2,15):kind==RouteKind.SKY_LAUNCHER||kind==RouteKind.SKY_RELAY?Shapes.empty():getShape(s,l,p,c);}
    @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity actor,ItemStack item){if(actor!=null&&l.getBlockEntity(p) instanceof RouteNodeEntity be){be.owner=actor.getUUID();if(kind==RouteKind.SHELL_NUT)be.getPersistentData().putInt("ShellFace",actor.getDirection().get2DDataValue());if(actor instanceof net.minecraft.server.level.ServerPlayer player)com.tnc.tnc.arcana.ArcanaCages.placed(player,be,item);be.setChanged();if(!l.isClientSide&&kind==RouteKind.COLLECTOR)l.sendBlockUpdated(p,s,s,2);if(this instanceof RouteWireBlock wire)wire.refresh(l,p);for(var d:Direction.values()){var q=p.relative(d);if(l.getBlockState(q).getBlock() instanceof RouteWireBlock wire)wire.refresh(l,q);}}}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){if(player.getItemInHand(hand).is(com.tnc.tnc.arcana.ArcanaContent.item("symbiosis_marker"))||player.getItemInHand(hand).getItem() instanceof com.tnc.tnc.life.pasture.ManaBottleItem||player.getItemInHand(hand).getItem() instanceof CreativeManaPrismItem||player.getItemInHand(hand).getItem() instanceof com.tnc.tnc.life.pasture.PastureStaffItem)return InteractionResult.PASS;if(l.isClientSide)return InteractionResult.SUCCESS;if(!(player instanceof net.minecraft.server.level.ServerPlayer sp)||!(l.getBlockEntity(p) instanceof RouteNodeEntity be)||(kind==RouteKind.TREE?!TreeLedger.allowed(sp,be.owner):!be.mayUse(sp)))return InteractionResult.FAIL;
        if(player.getItemInHand(hand).getItem() instanceof RouteMeterItem)return InteractionResult.PASS;
        if(kind==RouteKind.JAW&&player.getItemInHand(hand).getItem() instanceof JawWinch){
            JawWinch.adjust(sp,be);return InteractionResult.CONSUME;
        }
        if(kind==RouteKind.WORLD_ROOT){RealmRoots.start(sp,be);return InteractionResult.CONSUME;}
        if(kind==RouteKind.ARTIFICIAL_SUN&&hand==InteractionHand.MAIN_HAND&&sp.getMainHandItem().isEmpty()
                &&sp.getOffhandItem().is(RouteContent.item("dawn_spark"))){
            StarEngine.use(sp,be,InteractionHand.OFF_HAND);
            return InteractionResult.CONSUME;
        }
        if(StarEngine.use(sp,be,hand))return InteractionResult.CONSUME;
        if(kind==RouteKind.ROCK_VINE){RockVine.use(sp,be,hand);return InteractionResult.CONSUME;}
        if(kind==RouteKind.GROVE_GATE){GroveGate.use(sp,be,hand);return InteractionResult.CONSUME;}
        if(kind==RouteKind.SOUL_LOTUS){SoulBloom.use(sp,be);return InteractionResult.CONSUME;}
        if(CrownTrial.use(sp,be,hand,hit.getLocation().z>p.getZ()+.5))return InteractionResult.CONSUME;
        if(FlowFuse.interact(sp,be,hand))return InteractionResult.CONSUME;
        if(GardenRelic.interact(sp,be,hand))return InteractionResult.CONSUME;
        if(RockVine.battery(sp,be,hand))return InteractionResult.CONSUME;
        if(GardenTactics.use(sp,be,hand))return InteractionResult.CONSUME;
        if(kind==RouteKind.TRAP){PitcherTrap.open(sp,be);return InteractionResult.CONSUME;}
        if(kind==RouteKind.MORTAR&&PodPayload.load(sp,be,hand))return InteractionResult.CONSUME;
        if(kind==RouteKind.SHELL_NUT){ShellNut.use(sp,be,hand);return InteractionResult.CONSUME;}
        if(PressureBriar.prune(sp,be,hand,hit.getLocation().z>p.getZ()+.5))return InteractionResult.CONSUME;
        if(WorkshopPressure.inspect(sp,be))return InteractionResult.CONSUME;
        if(Hearth.use(sp,be,hand))return InteractionResult.CONSUME;
        if(kind==RouteKind.TREE){TreeLedger.use(sp,be,hand,hit.getDirection());return InteractionResult.CONSUME;}
        if(com.tnc.tnc.arcana.ArcanaDevices.interact(sp,be,hand,hit))return InteractionResult.CONSUME;
        if(kind==RouteKind.COLOR_TARGET&&player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.DyeItem dye){be.targetColor=dye.getDyeColor().getId();be.setChanged();player.displayClientMessage(net.minecraft.network.chat.Component.literal("色靶已调为 "+dye.getDyeColor().getName()+"；染料不消耗"),true);return InteractionResult.CONSUME;}
        if(player.getItemInHand(hand).getItem() instanceof RouteMeterItem)return InteractionResult.PASS;
        if(RouteMirrorLinks.mirror(be)&&player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()){RouteMirrorLinks.unlink(sp.serverLevel(),be);player.displayClientMessage(net.minecraft.network.chat.Component.literal("折光镜配对已解除"),true);return InteractionResult.CONSUME;}
        if(kind==RouteKind.ANIMAL_COLLECTOR&&player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()){be.animalCharging=!be.animalCharging;be.setChanged();player.displayClientMessage(net.minecraft.network.chat.Component.literal(be.animalCharging?"集息器：向绑定异兽充能":"集息器：从绑定异兽取魔"),true);return InteractionResult.CONSUME;}
        if(kind==RouteKind.INFUSER&&player.getItemInHand(hand).isEmpty()&&!player.isShiftKeyDown()){be.manualPlayer=player.getUUID();be.manualUntil=l.getGameTime()+10;player.displayClientMessage(net.minecraft.network.chat.Component.literal("保持空手右键注能，每秒5点；松开停止。潜行右键打开容器面板。"),true);return InteractionResult.CONSUME;}
        if(kind.storage()&&player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()){be.reserve=be.reserve==0?kind.capacity/4:be.reserve==kind.capacity/4?kind.capacity/2:0;be.setChanged();player.displayClientMessage(net.minecraft.network.chat.Component.literal("储池保留 "+be.reserve+" 魔力；空手潜行右键切换0/25%/50%"),true);return InteractionResult.CONSUME;}if(kind==RouteKind.VALVE&&player.isShiftKeyDown()){be.priority=(be.priority+1)%3;be.setChanged();player.displayClientMessage(net.minecraft.network.chat.Component.literal("分流优先："+new String[]{"照明 → 机器 → 储池","机器 → 照明 → 储池","轮流供给"}[be.priority]),true);return InteractionResult.CONSUME;}
        if(hasPanel(kind))net.minecraftforge.network.NetworkHooks.openScreen(sp,be,b->{b.writeBlockPos(p);b.writeVarInt(kind.ordinal());});else player.displayClientMessage(net.minecraft.network.chat.Component.literal(kind.name+" · "+be.mana+" M · "+be.status),true);return InteractionResult.CONSUME;
    }
    public static boolean hasPanel(RouteKind kind){return switch(kind){case PULSE_PRESS,JAW,PITCHER,BLEND,STILL,DIGEST,INFUSER,PAPER_PRESS,FEED_PLATE,SAWMILL,LOOM,DRYER,INCUBATOR,HARVESTER,SEED_SORTER,CART_TRACK,CHARGER->true;default->false;};}
    @Override public void onRemove(BlockState old,Level l,BlockPos p,BlockState next,boolean moving){if(old.getBlock()!=next.getBlock()&&l.getBlockEntity(p) instanceof RouteNodeEntity be){if(kind==RouteKind.ABYSS_TOWER&&!l.isClientSide)com.tnc.tnc.arcana.ArcanaTowerBrick.shell(l,p,false);if(l instanceof net.minecraft.server.level.ServerLevel sl&&RouteMirrorLinks.mirror(be))RouteMirrorLinks.unlink(sl,be);if(kind==RouteKind.TREE)RootPort.detach(be);
        if(l instanceof net.minecraft.server.level.ServerLevel srv){
            if(kind==RouteKind.PULSE_PRESS&&CrownTrial.active(be))CrownTrial.clear(srv,be);
            if(kind==RouteKind.NEST&&be.getPersistentData().getBoolean("Heart"))Block.popResource(l,p,new ItemStack(RouteContent.item("crown_heart")));
            if(kind==RouteKind.PULSE_PRESS&&be.getPersistentData().getBoolean("SpringDie"))Block.popResource(l,p,new ItemStack(RouteContent.item("spring_leaf")));
        }if(l instanceof net.minecraft.server.level.ServerLevel server)FlowFuse.release(server,be);net.minecraft.world.Containers.dropContents(l,p,be.inventory);}super.onRemove(old,l,p,next,moving);}
}
