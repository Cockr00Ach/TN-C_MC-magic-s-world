package com.tnc.tnc.mount;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.UUID;

@Mod.EventBusSubscriber(modid="tnc")
public final class StableService {
    private static final String OWNER="TncStableKeeper";
    private static StableData stable(ServerPlayer p){return StableData.get(p.server,p.getUUID());}
    private static boolean holdingBag(Player p){return p.isHolding(Beastmaster.BAG.get());}
    private static void hint(Player p,String text){p.displayClientMessage(Component.literal(text),true);}
    private static int count(ServerPlayer p,Item item){
        int total=0;
        for(ItemStack stack:p.getInventory().items)if(stack.is(item))total+=stack.getCount();
        if(p.getOffhandItem().is(item))total+=p.getOffhandItem().getCount();
        return total;
    }
    private static void spend(ServerPlayer p,Item item,int price){
        for(ItemStack stack:p.getInventory().items){
            if(!stack.is(item))continue;
            int take=Math.min(price,stack.getCount());
            stack.shrink(take);
            price-=take;
            if(price==0)break;
        }
        if(price>0)p.getOffhandItem().shrink(price);
        p.getInventory().setChanged();
        p.inventoryMenu.broadcastChanges();
    }
    static void meet(ServerPlayer p,Beastmaster npc){
        StableData data=stable(p);
        boolean first=data.herd.greet();
        String note="";
        if(first){
            data.setDirty();
            if(count(p,Beastmaster.BAG.get())==0){
                ItemStack bag=new ItemStack(Beastmaster.BAG.get());
                if(!p.addItem(bag)){
                    var dropped=p.drop(bag,false);
                    if(dropped!=null){dropped.setTarget(p.getUUID());dropped.setNoPickUpDelay();}
                    note="背包已满，坐骑袋放在你的脚边。";
                }
            }
        }
        view(p,npc.getId(),first,note,true);
    }
    static void openBag(ServerPlayer p){view(p,-1,false,"",true);}
    private static void view(ServerPlayer p,int npc,boolean intro,String note,boolean open){
        var data=stable(p);
        var t=new CompoundTag();
        t.putInt("npc",npc);
        t.putBoolean("open",open);
        t.putBoolean("intro",intro);
        t.putBoolean("bag",count(p,Beastmaster.BAG.get())>0);
        t.putBoolean("outside",data.active()!=null);
        t.putString("note",note);
        if(data.herd.selected!=null)t.putString("selected",data.herd.selected.id);
        for(var kind:data.herd.owned)t.putBoolean(kind.id,true);
        for(var h:StableKind.Habitat.values())t.putInt(h.item,count(p,Beastmaster.currency(h)));
        StableNetwork.show(p,t);
    }

    static void request(ServerPlayer p,int id,String op,String species){
        if(!p.isAlive()||p.isSpectator())return;
        boolean trade=id>=0;
        if(trade){
            if(!(p.level().getEntity(id) instanceof Beastmaster npc)||!npc.isAlive()
                    ||p.distanceToSqr(npc)>36||!p.hasLineOfSight(npc)||!stable(p).herd.greeted)return;
        }else if(id!=-1||!holdingBag(p))return;
        var data=stable(p);
        var k=StableKind.byId(species);
        String note;
        if(trade && op.equals("replace")){
            if(count(p,Beastmaster.BAG.get())!=0)note="坐骑袋就在你的背包中。";
            else if(p.getInventory().getFreeSlot()<0)note="请先腾出一个背包空位。";
            else note=p.addItem(new ItemStack(Beastmaster.BAG.get()))?"已补领坐骑袋。":"背包已满。";
        }else if(trade && op.equals("buy") && k!=null){
            var item=Beastmaster.currency(k.habitat);
            if(data.herd.owned.contains(k))note="这位伙伴已经在你的坐骑袋里了。";
            else if(!data.herd.canBuy(k,count(p,item)))note=k.habitat.label+"徽章不足。";
            else{
                spend(p,item,k.price);
                data.herd.owned.add(k);
                if(data.herd.selected==null)data.herd.selected=k;
                data.setDirty();
                note="兑换成功，已放入个人坐骑袋。";
            }
        }else if(!trade && op.equals("recall")){
            note=recall(p,data);
        }else if(!trade && k!=null && data.herd.owned.contains(k) && (op.equals("select")||op.equals("call"))){
            if(p.isPassenger())note="请先下坐骑。";
            else if(op.equals("call")){
                note=summon(p,data,k);
                if(note.isEmpty()){StableNetwork.close(p);return;}
            }else{
                note=recall(p,data);
                if(data.active()==null){
                    data.herd.select(k);
                    data.setDirty();
                    note="已设为当前坐骑。";
                }
            }
        }else return;
        view(p,id,false,note,false);
    }

    private static LandMount loaded(ServerPlayer p,UUID active){
        if(active!=null)for(ServerLevel l:p.server.getAllLevels())
            if(l.getEntity(active) instanceof LandMount mount && managedBy(mount,p.getUUID()))return mount;
        return null;
    }
    private static String recall(ServerPlayer p,StableData data){
        if(data.active()==null)return "目前没有在外的坐骑。";
        LandMount mount=loaded(p,data.active());
        if(mount!=null){
            if(mount.isVehicle()||mount.isPassenger())return "请先下坐骑，解除乘骑状态。";
            if(mount.isLeashed())return "请先解开拴绳。";
            data.store(mount,data.herd.selected);
        }
        // Invalidate the old UUID even when its chunk is unloaded.
        data.active(null);
        if(mount!=null)mount.discard();
        return "坐骑已回到袋中。";
    }

    private static String summon(ServerPlayer p,StableData data,StableKind k){
        ServerLevel level=p.serverLevel();
        var type=ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("tnc",k.id));
        if(type==null || !(type.create(level) instanceof LandMount mount))return "无法找到这只坐骑。";
        BlockPos spot=findSpot(p,mount,k);
        if(spot==null)return k.needsWater()?"请靠近开阔的深水，再朝水面召唤。":"前方空间不足，请面向一片平地。";
        if(data.active()!=null){
            String message=recall(p,data);
            if(data.active()!=null)return message;
        }
        mount.moveTo(spot.getX()+.5,spot.getY(),spot.getZ()+.5,p.getYRot(),0);
        mount.setYHeadRot(p.getYRot());
        mount.setYBodyRot(p.getYRot());
        mount.randomizeAttributes(level.getRandom());
        mount.setHealth(mount.getMaxHealth());
        data.restore(mount,k);
        mount.setOwnerUUID(p.getUUID());
        mount.setTamed(true);
        mount.getPersistentData().putUUID(OWNER,p.getUUID());
        var last=data.herd.selected;
        data.herd.select(k);
        data.active(mount.getUUID());
        if(!level.addFreshEntity(mount)){
            data.herd.selected=last;
            data.active(null);
            return "这里无法召唤，坐骑已留在袋中。";
        }
        hint(p,"已召出"+mount.getDisplayName().getString()+"，空手右击骑乘。");
        return "";
    }

    private static BlockPos findSpot(ServerPlayer p,LandMount mount,StableKind k){
        var level=p.serverLevel();
        var forward=p.getDirection();
        BlockPos.MutableBlockPos temp=new BlockPos.MutableBlockPos();
        for(int dist=3;dist<=6;dist++)for(int side:new int[]{0,1,-1,2,-2}){
            var base=p.blockPosition().relative(forward,dist).relative(forward.getClockWise(),side);
            for(int dy:new int[]{0,1,-1,-2,2,-3}){
                var pos=base.offset(0,dy,0);
                if(!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos))continue;
                boolean water=mount instanceof VoyageMount v && v.water(pos);
                if(water){
                    if(k.habitat!=StableKind.Habitat.OCEAN)continue;
                }else if(k.needsWater()||!level.getFluidState(pos).isEmpty()
                        ||!level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP))continue;
                var box=mount.getDimensions(Pose.STANDING).makeBoundingBox(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
                if(box.maxY+1.5>=level.getMaxBuildHeight()||!level.getWorldBorder().isWithinBounds(box))continue;
                var room=box.expandTowards(0,1.45,0);
                if(!level.hasChunksAt(BlockPos.containing(room.minX,room.minY,room.minZ),
                        BlockPos.containing(room.maxX,room.maxY,room.maxZ)))continue;
                if(!level.noCollision(mount,room)||!level.getEntities(mount,room,e->e instanceof LivingEntity).isEmpty())continue;
                if(water && k.needsWater()){
                    var v=(VoyageMount)mount;
                    boolean deep=true;
                    for(int x=(int)Math.floor(box.minX);x<=Math.floor(box.maxX);x++)
                        for(int z=(int)Math.floor(box.minZ);z<=Math.floor(box.maxZ);z++){
                            temp.set(x,pos.getY(),z);
                            if(!v.water(temp)||!v.water(temp.below()))deep=false;
                        }
                    if(!deep)continue;
                }
                return pos;
            }
        }
        return null;
    }

    private static boolean managedBy(LandMount mount,UUID player){
        var t=mount.getPersistentData();
        return t.hasUUID(OWNER)&&t.getUUID(OWNER).equals(player);
    }
    static boolean interact(LandMount mount,Player player,InteractionHand hand){
        boolean bag=player.getItemInHand(hand).is(Beastmaster.BAG.get());
        if(player.level().isClientSide)return bag;
        if(!(player instanceof ServerPlayer p)||p.isSpectator())return true;
        boolean managed=mount.getPersistentData().hasUUID(OWNER);
        if(managed&&!managedBy(mount,p.getUUID())){
            hint(p,"这只坐骑已有主人。");return true;
        }
        if(!bag)return false;
        if(!mount.isTamed() || !p.getUUID().equals(mount.getOwnerUUID()) || mount.isBaby()){
            hint(p,"只能收回自己已驯服的成年坐骑。");return true;
        }
        StableData data=stable(p);
        StableKind k=StableKind.byId(mount.species());
        if(managed){
            if(mount.getUUID().equals(data.active()))hint(p,recall(p,data));
        }else if(k==null||data.herd.owned.contains(k))hint(p,"袋中已有同种坐骑，未收走眼前的伙伴。");
        else if(mount.isVehicle()||mount.isPassenger()||mount.isLeashed())hint(p,"请先下坐骑并解开拴绳。");
        else{
            data.store(mount,k);
            if(data.herd.selected==null)data.herd.selected=k;
            mount.discard();
            hint(p,"伙伴已收入坐骑袋。");
        }
        return true;
    }

    @SubscribeEvent public static void mount(EntityMountEvent event){
        if(event.isMounting() && event.getEntityBeingMounted() instanceof LandMount m
                && !m.level().isClientSide && m.getPersistentData().hasUUID(OWNER)
                && !managedBy(m,event.getEntityMounting().getUUID()))event.setCanceled(true);
    }
    @SubscribeEvent public static void arriving(EntityJoinLevelEvent e){
        if(e.getLevel() instanceof ServerLevel level && e.getEntity() instanceof LandMount mount
                && mount.getPersistentData().hasUUID(OWNER)){
            var data=StableData.get(level.getServer(),mount.getPersistentData().getUUID(OWNER));
            if(!mount.getUUID().equals(data.active()))e.setCanceled(true);
        }
    }
    @SubscribeEvent public static void leaving(EntityLeaveLevelEvent e){
        if(e.getLevel() instanceof ServerLevel level && e.getEntity() instanceof LandMount mount
                && mount.getPersistentData().hasUUID(OWNER)){
            var data=StableData.get(level.getServer(),mount.getPersistentData().getUUID(OWNER));
            if(!mount.getUUID().equals(data.active()))return;
            data.store(mount,data.herd.selected);
            if(mount.getHealth()<=0)data.active(null);
        }
    }
    private StableService(){}
}
