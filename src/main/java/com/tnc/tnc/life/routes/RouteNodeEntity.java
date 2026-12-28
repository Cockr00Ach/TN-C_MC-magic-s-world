package com.tnc.tnc.life.routes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.tnc.tnc.life.pasture.*;

/** Single authoritative mana balance. No FE capability is exposed. */
public final class RouteNodeEntity extends BlockEntity implements MenuProvider {
    long trapLinkUntil=-1, lastTrapCheck=-1;
    GardenGuard.Flight flight;
    PodPayload payload=PodPayload.BASIC;
    net.minecraft.world.phys.Vec3 cloud;
    long cloudAt;
    public BlockPos mirrorTarget;public UUID owner,animal,manualPlayer;public long manualUntil;
    public int mana,inRate,outRate,priority,progress,targetColor,reserve;public boolean animalCharging;private double fractionalCost;private long manualLastTick=Long.MIN_VALUE;
    // Local observation only. Reloading grants a fresh cancellation window.
    final java.util.Map<Integer,RootWorks.Hold> holds=new java.util.HashMap<>();
    public String status="等待接入魔力",job="";public final SimpleContainer inventory=new SimpleContainer(kind()==RouteKind.DIGEST?10:9){@Override public void setChanged(){super.setChanged();RouteNodeEntity.this.setChanged();}};
    public RouteNodeEntity(BlockPos p,BlockState s){super(RouteContent.NODE_ENTITY.get(),p,s);}
    public RouteKind kind(){return ((RouteNodeBlock)getBlockState().getBlock()).kind;}
    public boolean mayUseOwner(UUID id){return owner!=null&&owner.equals(id)&&level instanceof ServerLevel l&&RouteAccess.allowed(l,worldPosition,owner);}
    public boolean mayUse(ServerPlayer player){return owner!=null&&owner.equals(player.getUUID())&&RouteAccess.allowed(player.serverLevel(),worldPosition,owner);}
    public int receive(int offered){if(kind()==RouteKind.NURTURE||kind()==RouteKind.PHASE_SHIFTER)return 0;return accept(offered);}
    public int receiveTyped(int offered,String type){if(kind()==RouteKind.NURTURE&&!com.tnc.tnc.arcana.ArcanaDevices.wandElement(this).equals(type)||kind()==RouteKind.PHASE_SHIFTER&&!type.equals("solar")&&!type.equals("lunar"))return 0;return accept(offered);}
    public int receiveLine(int offered,int beast){
        if(FlowFuse.open(this))return 0;
        if(kind()!=RouteKind.PULSE_PRESS)return receive(offered);
        int animal=Math.min(Math.max(0,beast),Math.min(offered,kind().capacity-mana));
        if(animal<=0)return receive(offered);
        mana+=animal;
        PulsePress.mark(this,animal);
        return animal+receive(offered-animal);
    }
    private int accept(int offered){if(kind()==RouteKind.PULSE_PRESS)offered=Math.min(offered,PulsePress.room(this));if(kind()==RouteKind.ABYSS_TOWER&&level instanceof ServerLevel s&&!com.tnc.tnc.arcana.ArcanaDevices.formed(s,worldPosition))return 0;int amount=Math.max(0,Math.min(offered,kind().capacity-mana));mana+=amount;if(amount>0)setChanged();return amount;}
    public int extract(int requested){int amount=Math.max(0,Math.min(requested,Math.max(0,mana-com.tnc.tnc.arcana.ArcanaBeacon.reserved(this))));mana-=amount;com.tnc.tnc.arcana.ArcanaEnergy.debit(this,amount);if(amount>0)setChanged();return amount;}
    public boolean spend(int cost){if(cost<0||mana-com.tnc.tnc.arcana.ArcanaBeacon.reserved(this)<cost)return false;mana-=cost;com.tnc.tnc.arcana.ArcanaEnergy.debit(this,cost);transferFx(cost);setChanged();return true;}
    private void transferFx(int amount){if(amount>0&&level instanceof ServerLevel server)com.tnc.tnc.mana.sight.ManaSightServer.record(server,net.minecraft.world.phys.Vec3.atCenterOf(worldPosition).add(0,-.25,0),net.minecraft.world.phys.Vec3.atCenterOf(worldPosition).add(0,.5,0),amount,0xA1F6E4,com.tnc.tnc.mana.sight.ManaFlow.FIBER);}
    public boolean upkeep(double perSecond){if(mana<=0)return false;fractionalCost+=perSecond;int due=(int)(fractionalCost+1e-9);if(mana-com.tnc.tnc.arcana.ArcanaBeacon.reserved(this)<due){fractionalCost-=perSecond;return false;}mana-=due;com.tnc.tnc.arcana.ArcanaEnergy.debit(this,due);fractionalCost=Math.max(0,fractionalCost-due);setChanged();return true;}
    private final Map<Direction,net.minecraftforge.common.util.LazyOptional<net.minecraftforge.items.IItemHandler>> itemPorts=new EnumMap<>(Direction.class);
    @Override public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(net.minecraftforge.common.capabilities.Capability<T> capability,Direction side){if(kind()!=RouteKind.ROCK_VINE&&kind()!=RouteKind.SOUL_LOTUS&&kind()!=RouteKind.GROVE_GATE&&!Hearth.standalone(kind())&&kind()!=RouteKind.TREE&&kind()!=RouteKind.DIGEST&&capability==net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER&&side!=null&&!isRemoved())return itemPorts.computeIfAbsent(side,d->net.minecraftforge.common.util.LazyOptional.of(()->new RouteItemPort(this,d))).cast();return super.getCapability(capability,side);}
    @Override public void invalidateCaps(){super.invalidateCaps();itemPorts.values().forEach(net.minecraftforge.common.util.LazyOptional::invalidate);itemPorts.clear();}
    public static void tick(ServerLevel l,BlockPos p,RouteNodeEntity be){if(be.kind()==RouteKind.SHELL_NUT){ShellNut.hold(l,be);return;}if(WorkshopPressure.passive(be.kind()))return;if(be.kind()==RouteKind.MORTAR){GardenGuard.advance(l,be);return;}if(be.kind()==RouteKind.MILL){Hearth.crank(l,be);return;}if(be.kind()==RouteKind.ROCK_VINE&&l.getGameTime()%10==0&&RouteAccess.allowed(l,p,be.owner))RockVine.tick(l,be);if(l.getGameTime()%20!=0)return;operate(l,be);}
    static void operate(ServerLevel l,RouteNodeEntity be){String previous=be.status;var p=be.getBlockPos();if(!RouteAccess.allowed(l,p,be.owner))return;
        if(RouteMirrorLinks.mirror(be))be.status=be.mirrorTarget==null?"未配对 · 检流尺潜行右键选择两端":RouteMirrorLinks.remote(l,be)==null?"连接受阻或目标未加载":"已连接 "+be.mirrorTarget.toShortString()+" · "+be.inRate+" / "+be.outRate+" M/s";
        if(be.kind()==RouteKind.COLLECTOR)be.collectPlants(l);
        if(be.kind()==RouteKind.ANIMAL_COLLECTOR||be.kind()==RouteKind.COLOR_TARGET)be.collectAnimal(l);
        if(com.tnc.tnc.arcana.ArcanaDevices.jammed(l,be.owner,p)){be.status="魔力淤积干扰 · 暂停";l.sendBlockUpdated(p,be.getBlockState(),be.getBlockState(),2);return;}com.tnc.tnc.arcana.ArcanaDevices.tick(l,be);be.manual(l);if(be.kind()==RouteKind.INFUSER)be.fillContainer(l);
        if(be.kind()==RouteKind.CHARGER)be.chargeAccessory(l);
        if(be.kind()==RouteKind.LAMP||be.kind()==RouteKind.BRIGHT_LAMP){boolean lit=be.upkeep(be.kind()==RouteKind.LAMP?.05:.1);if(lit&&l.dimension()==net.minecraft.world.level.Level.NETHER&&com.tnc.tnc.arcana.ArcanaRealms.prismPowered(l,p))RouteProgress.awardOwner(l,be.owner,"realm/first_lamp");be.status=lit?"灯火稳定":"待补魔力";if(l.getBlockState(p).getValue(RouteNodeBlock.LIT)!=lit)l.setBlock(p,l.getBlockState(p).setValue(RouteNodeBlock.LIT,lit),3);}
        if(be.kind()==RouteKind.GREENHOUSE){boolean enclosed=be.enclosed(l);boolean running=enclosed&&be.upkeep(.4);be.status=running?"护候中 · 9×9 农圃":"需要封闭温室及魔力";if(running)be.getPersistentData().putLong("ClimateUntil",l.getGameTime()+25);}
        if(com.tnc.tnc.arcana.ArcanaDevices.jammed(l,be.owner,p)){be.status="魔力淤积干扰 · 暂停";return;}RouteWork.tick(l,be);if(!previous.equals(be.status)||be.kind()==RouteKind.INFUSER||be.kind()==RouteKind.CHARGER)l.sendBlockUpdated(p,be.getBlockState(),be.getBlockState(),2);if(be.kind()==RouteKind.ALARM){boolean lit=be.getPersistentData().getLong("AlarmUntil")>l.getGameTime();if(l.getBlockState(p).getValue(RouteNodeBlock.LIT)!=lit){l.setBlock(p,l.getBlockState(p).setValue(RouteNodeBlock.LIT,lit),3);l.updateNeighborsAt(p,be.getBlockState().getBlock());}}be.setChanged();
    }
    private boolean enclosed(ServerLevel l){for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++){var q=worldPosition.offset(dx,0,dz);if(!l.hasChunkAt(q))return false;boolean roof=false;for(int y=2;y<=6;y++){var at=q.above(y);var s=l.getBlockState(at);if(!s.getCollisionShape(l,at).isEmpty()&&s.getFluidState().isEmpty()){roof=true;break;}}if(!roof)return false;}for(int i=-4;i<=4;i++)for(int y=1;y<=2;y++)for(var side:net.minecraft.core.Direction.Plane.HORIZONTAL){var q=worldPosition.offset(side.getStepX()*4,y,side.getStepZ()*4).offset(side.getStepX()==0?i:0,0,side.getStepZ()==0?i:0);if(!l.hasChunkAt(q)||l.getBlockState(q).getCollisionShape(l,q).isEmpty())return false;}return true;}
    public boolean requestManual(ServerPlayer p){if(!mayUse(p)||kind().capacity<=0||p.distanceToSqr(Vec3Position())>16)return false;manualPlayer=p.getUUID();manualUntil=p.level().getGameTime()+100;return true;}
    public int injectManual(ServerPlayer p){
        if(!requestAllowed(p)||manualLastTick!=Long.MIN_VALUE&&p.level().getGameTime()-manualLastTick<20)return 0;
        var stone=com.tnc.tnc.magic.MagicStone.getOrNull(p);int amount=stone==null?0:Math.min(5,Math.min(kind()==RouteKind.PULSE_PRESS?PulsePress.room(this):kind().capacity-mana,stone.getMana()));
        if(amount<=0||Hearth.standalone(kind())||kind()==RouteKind.IDOL||kind()==RouteKind.NURTURE||kind()==RouteKind.PHASE_SHIFTER){status="魔力不足、缓冲满或设备仅接受特定元素";return 0;}
        if(stone.spendMana(amount)){manualLastTick=p.level().getGameTime();receive(amount);RouteNetwork.trace(p.serverLevel(),p.blockPosition(),worldPosition,amount);com.tnc.tnc.network.MagicStoneNetwork.syncTo(p);status="正在注入自身魔力 · "+amount+"/秒";return amount;}return 0;
    }
    private boolean requestAllowed(ServerPlayer p){return p.getUUID().equals(manualPlayer)&&p.level().getGameTime()<=manualUntil&&p.serverLevel()==level&&p.distanceToSqr(Vec3Position())<=16&&mayUse(p)&&kind().capacity>0;}
    private void manual(ServerLevel l){if(manualPlayer==null||l.getGameTime()>manualUntil)return;var p=l.getServer().getPlayerList().getPlayer(manualPlayer);if(p==null||!requestAllowed(p)){manualPlayer=null;return;}injectManual(p);}
    private net.minecraft.world.phys.Vec3 Vec3Position(){return net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);}
    private void collectPlants(ServerLevel l){if(!com.tnc.tnc.arcana.ArcanaRealms.powered(l,worldPosition)){status="异界无魔荒漠 · 需要跨维绿洲";return;}int allowance=Math.min(kind().rate,kind().capacity-mana);for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){if(allowance<=0)return;BlockPos p=worldPosition.offset(dx,dy,dz);if(!RouteAccess.allowed(l,p,owner))continue;int amount=RouteSources.draw(l,p,owner,allowance);if(amount>0){receive(amount);RealmRoots.born(l,this,amount,false);com.tnc.tnc.arcana.ArcanaEnergy.credit(this,com.tnc.tnc.arcana.ArcanaEnergy.source(l.getBlockEntity(p)),amount);RouteProgress.awardOwner(l,owner,"network/collected");allowance-=amount;RouteNetwork.trace(l,p,worldPosition,amount);status="正在收集植物魔力";}}}
    private void collectAnimal(ServerLevel l){if(!com.tnc.tnc.arcana.ArcanaRealms.powered(l,worldPosition)){status="异界无魔荒漠 · 集息器需要绿洲";return;}if(animal==null){status="用牧务杖选兽后右键绑定";return;}var entity=l.getEntity(animal);if(!(entity instanceof PastureAnimal beast)||!owner.equals(beast.owner())||beast.distanceToSqr(Vec3Position())>144){status="绑定异兽不在12格内";return;}
        if(kind()==RouteKind.ANIMAL_COLLECTOR&&animalCharging){int accepted=beast.receiveNetworkMana(owner,Math.min(32,mana));extract(accepted);if(accepted>0)RouteNetwork.trace(l,worldPosition,beast.blockPosition(),accepted);status="正在向 "+beast.species().name()+" 充能 · "+accepted+"/秒";return;}
        if(kind()==RouteKind.COLOR_TARGET&&!beast.speciesId().equals("prismatic_antelope")){status="色靶只接收曳彩角羚";return;}
        if(kind()==RouteKind.COLOR_TARGET){int expected=Math.floorMod(beast.getUUID().hashCode(),16);if(targetColor!=expected){status="角羚喜欢 "+net.minecraft.world.item.DyeColor.byId(expected).getName()+" 色靶：拿染料右键改色";return;}var start=beast.getEyePosition();var sight=l.clip(new net.minecraft.world.level.ClipContext(start,Vec3Position(),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,beast));if(sight.getType()!=net.minecraft.world.phys.HitResult.Type.MISS&&!sight.getBlockPos().equals(worldPosition)){status="色靶射线被挡住";return;}if(l.getGameTime()%80!=0)return;}
        int got=beast.drawNetworkMana(owner,Math.min(kind().rate,kind().capacity-mana),kind()==RouteKind.COLOR_TARGET);receive(got);
        if(got>0&&!beast.speciesId().equals("dewbound_whale")&&!beast.speciesId().equals("wirecall_lizard"))PulsePress.mark(this,got);
        com.tnc.tnc.arcana.ArcanaEnergy.credit(this,com.tnc.tnc.arcana.ArcanaEnergy.animal(beast),got);if(got>0){RouteProgress.awardOwner(l,owner,"harvest/"+beast.speciesId());RouteProgress.awardOwner(l,owner,"network/collected");RouteNetwork.trace(l,beast.blockPosition(),worldPosition,got);}status="绑定："+beast.species().name();}
    private void fillContainer(ServerLevel l){ItemStack stack=inventory.getItem(0);if(stack.isEmpty())return;
        if(stack.is(Items.GLASS_BOTTLE)&&inventory.getItem(4).isEmpty()&&mana>=100){ItemStack bottle=new ItemStack(PastureRegistry.item("mana_bottle"));if(PastureBottleLedger.get(l).deposit(bottle,100,100)==100){spend(100);stack.shrink(1);inventory.setItem(4,bottle);status="魔力瓶已满 · 100";}}
        else if(stack.is(Items.BUCKET)&&inventory.getItem(4).isEmpty()&&spend(400)){stack.shrink(1);inventory.setItem(4,new ItemStack(RouteContent.MANA_BUCKET.get()));status="流动魔力桶已满 · 400";}
        else if(stack.getItem() instanceof ManaBottleItem){var ledger=PastureBottleLedger.get(l);int nominal=stack.is(PastureRegistry.item("refined_mana_bottle"))?400:100;int accepted=ledger.deposit(stack,nominal,Math.min(8,mana));extract(accepted);transferFx(accepted);status="容器注入 "+ledger.amount(stack)+"/"+nominal;if(ledger.amount(stack)>=nominal&&inventory.getItem(4).isEmpty()){inventory.setItem(4,stack.copyWithCount(1));stack.shrink(1);}}
    }
    private void chargeAccessory(ServerLevel l){var stack=inventory.getItem(0);if(!(stack.getItem() instanceof ManaCharged accessory)||accessory.manaCapacity()<=0){status="左一格放饰品/机铠；机炮无需充能";return;}var ledger=RouteChargeLedger.get(l);if(ledger.amount(stack)>=accessory.manaCapacity()){status="已充满 · "+accessory.manaCapacity()+"M";return;}if(stack.getItem() instanceof RouteMechItem){var tower=com.tnc.tnc.arcana.ArcanaRealms.tower(l,worldPosition,owner,3);if(tower!=null){int due=accessory.manaCapacity()-ledger.amount(stack);if(due>0&&tower.mana-com.tnc.tnc.arcana.ArcanaBeacon.reserved(tower)>=due){int added=ledger.deposit(stack,accessory.manaCapacity(),due);tower.extract(added);status="深渊闪充完成 · 实扣"+added+"M";return;}}}if(mana<=0){status="缺少魔力 · 接储池/晶纤，或用满瓶右键";return;}int received=ledger.deposit(stack,accessory.manaCapacity(),Math.min(stack.getItem() instanceof RouteMechItem?128:16,mana));extract(received);transferFx(received);if(received>0)RouteProgress.awardOwner(l,owner,"network/charged");status="充能中 · "+RouteChargeLedger.get(l).amount(stack)+"/"+accessory.manaCapacity();}
    public final ContainerData data=new ContainerData(){public int get(int index){return switch(index){case 0->mana;case 1->kind().capacity;case 2->inRate+getPersistentData().getInt("AmbientRate");case 3->outRate;case 4->progress;case 5->kind().ordinal();case 6->priority;default->0;};}public void set(int i,int v){}public int getCount(){return 7;}};
    @Override public Component getDisplayName(){return Component.literal(kind().name);}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player p){return new RouteMenu(id,inv,this);}
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(){return new net.minecraft.world.phys.AABB(worldPosition).inflate(kind()==RouteKind.ARTIFICIAL_SUN?7:kind()==RouteKind.ABYSS_TOWER?4:kind()==RouteKind.SOLAR||kind()==RouteKind.LUNAR?8:2);}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    @Override public void onLoad(){super.onLoad();if(level instanceof ServerLevel l){RouteNetwork.add(l,worldPosition);if(kind().wire())l.scheduleTick(worldPosition,getBlockState().getBlock(),1);}}
    @Override public void setRemoved(){if(level instanceof ServerLevel l)RouteNetwork.remove(l,worldPosition);super.setRemoved();}
    @Override protected void saveAdditional(CompoundTag t){super.saveAdditional(t);if(mirrorTarget!=null)t.putLong("MirrorTarget",mirrorTarget.asLong());if(owner!=null)t.putUUID("Owner",owner);if(animal!=null)t.putUUID("Animal",animal);t.putInt("Reserve",reserve);t.putString("Status",status);t.putInt("Mana",mana);t.putInt("TargetColor",targetColor);t.putBoolean("AnimalCharging",animalCharging);t.putDouble("Fraction",fractionalCost);t.putInt("Priority",priority);t.putInt("Progress",progress);t.putString("Job",job);var items=NonNullList.withSize(inventory.getContainerSize(),ItemStack.EMPTY);for(int i=0;i<items.size();i++)items.set(i,inventory.getItem(i));ContainerHelper.saveAllItems(t,items);}
    @Override public void load(CompoundTag t){super.load(t);holds.clear();mirrorTarget=t.contains("MirrorTarget")?BlockPos.of(t.getLong("MirrorTarget")):null;owner=t.hasUUID("Owner")?t.getUUID("Owner"):null;animal=t.hasUUID("Animal")?t.getUUID("Animal"):null;mana=Math.max(0,Math.min(kind().capacity,t.getInt("Mana")));reserve=Math.max(0,Math.min(kind().capacity,t.getInt("Reserve")));status=t.getString("Status");targetColor=Math.floorMod(t.getInt("TargetColor"),16);animalCharging=t.getBoolean("AnimalCharging");fractionalCost=Math.max(0,Math.min(.999,t.getDouble("Fraction")));priority=Math.floorMod(t.getInt("Priority"),3);progress=Math.max(0,t.getInt("Progress"));job=t.getString("Job");var items=NonNullList.withSize(inventory.getContainerSize(),ItemStack.EMPTY);ContainerHelper.loadAllItems(t,items);for(int i=0;i<items.size();i++)inventory.setItem(i,items.get(i));}
}
