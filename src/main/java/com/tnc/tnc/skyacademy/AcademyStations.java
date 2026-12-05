package com.tnc.tnc.skyacademy;

import com.tnc.tnc.life.routes.*;
import com.tnc.tnc.life.botanical.*;
import com.tnc.tnc.life.pasture.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Real registered machines run their ordinary production/transfer logic in these lessons. */
@Mod.EventBusSubscriber(modid="tnc")
public final class AcademyStations {
    public static BlockPos base(MinecraftServer server,String site){var p=SkyAcademyWorld.at(server,site);return p==null?null:p.offset(site.equals("farm")?-3:-5,0,site.equals("farm")?-10:-4);}
    static boolean farmCollectorSlot(BlockPos flower, BlockPos pos) {
        return pos.getY() == flower.getY() && !pos.equals(flower)
                && Math.abs(pos.getX() - flower.getX()) <= 1 && Math.abs(pos.getZ() - flower.getZ()) <= 1;
    }

    private static boolean demoCollector(RouteNodeEntity n) {
        return n.getPersistentData().getBoolean("SkyAcademy") && !n.getPersistentData().hasUUID("AcademyPlacedBy");
    }
    static RouteNodeEntity node(ServerPlayer p,BlockPos pos,RouteKind kind){
        p.serverLevel().setBlock(pos,RouteContent.NODES.get(kind.id).get().defaultBlockState(),3);
        var n=(RouteNodeEntity)p.serverLevel().getBlockEntity(pos);n.owner=p.getUUID();n.getPersistentData().putBoolean("SkyAcademy",true);n.setChanged();return n;
    }
    private static void kit(ServerPlayer p,String key,String... ids){
        var data=AcademyLessons.data(p);if(data.getBoolean(key))return;
        // A single starter kit, never replenished by replaying cinematics.
        for(String id:ids){var stack=new ItemStack(RouteContent.item(id));if(!p.getInventory().add(stack))p.drop(stack,false);}
        data.putBoolean(key,true);AcademyLessons.dirty(p);
    }
    public static boolean owned(ServerPlayer p,String site){
        var b=base(p.server,site);
        if (b==null) return false;
        return site.equals("workshop") ? WorkshopCircuit.built(p,b)
                : p.serverLevel().getBlockEntity(b.east(4)) instanceof RouteNodeEntity n && p.getUUID().equals(n.owner);
    }

    static boolean farmPracticeReady(ServerPlayer p) {
        var b = base(p.server,"farm");
        return b != null && p.serverLevel().getBlockEntity(b.east(4)) instanceof RouteNodeEntity n
                && n.kind() == RouteKind.ANIMAL_COLLECTOR && p.getUUID().equals(n.owner)
                && n.getPersistentData().contains("AcademyDemo")
                && !n.getPersistentData().getBoolean("AcademyDemo");
    }
    private static void clearPracticeSlot(ServerPlayer p,BlockPos pos){
        var l=p.serverLevel();
        if(l.getBlockEntity(pos) instanceof RouteNodeEntity old){
            // Return an actual placed practice item to its owner before a demonstration
            // replaces it. Demo-only pieces never become repeatable free starter kits.
            var tag=old.getPersistentData();
            if(tag.hasUUID("AcademyPlacedBy")){
                var who=tag.getUUID("AcademyPlacedBy");
                var refunds=new java.util.ArrayList<ItemStack>();refunds.add(new ItemStack(l.getBlockState(pos).getBlock().asItem()));
                for(int i=0;i<old.inventory.getContainerSize();i++)if(!old.inventory.getItem(i).isEmpty())refunds.add(old.inventory.removeItemNoUpdate(i));
                for(var refund:refunds){var player=p.server.getPlayerList().getPlayer(who);
                    if(player!=null){if(!player.getInventory().add(refund))player.drop(refund,false);}
                    else {var root=com.tnc.tnc.journey.JourneyData.get(p.server).player(who);var items=root.getList("AcademyRefunds",10);items.add(refund.save(new net.minecraft.nbt.CompoundTag()));root.put("AcademyRefunds",items);com.tnc.tnc.journey.JourneyData.get(p.server).setDirty();}
                }
            }
        }
        l.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
    }
    @SubscribeEvent public static void login(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;var root=com.tnc.tnc.journey.JourneyData.get(p.server).player(p.getUUID());
        for(var value:root.getList("AcademyRefunds",10)){var item=ItemStack.of((net.minecraft.nbt.CompoundTag)value);if(!p.getInventory().add(item))p.drop(item,false);}
        root.remove("AcademyRefunds");com.tnc.tnc.journey.JourneyData.get(p.server).setDirty();
    }
    public static void setup(ServerPlayer p,String site,boolean demo){
        var l=p.serverLevel();var b=base(p.server,site);if(b==null||!l.hasChunkAt(b)||!AcademyLessons.leased(p,site))return;
        recoverOldPracticePiece(p, site);
        for(int x=-1;x<=8;x++)for(int z=-1;z<=3;z++){var q=b.offset(x,-1,z);if(l.getBlockState(q).isAir())l.setBlock(q,Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),3);}
        if(site.equals("farm")){
            l.setBlock(b.below(),RouteContent.SOIL.get().defaultBlockState(),3);
            l.setBlock(b.offset(0,-1,1),RouteContent.MANA_LIQUID.get().defaultBlockState(),3);
            // Stone lip contains the actual flowing fluid; no particle-only substitute.
            for(var q:java.util.List.of(b.offset(-1,-1,1),b.offset(1,-1,1),b.offset(0,-1,2),b.offset(0,-2,1)))l.setBlock(q,Blocks.STONE_BRICKS.defaultBlockState(),3);
            l.setBlock(b,BotanicalContent.BLOCKS.get("wind_sail").defaultBlockState().setValue(BotanicalBlock.AGE,3),3);
            var plant=(BotanicalPlantEntity)l.getBlockEntity(b);plant.owner=p.getUUID();plant.wild=false;plant.growth=plant.species().firstTicks;
            plant.getPersistentData().putBoolean("SkyAcademy", true);
            plant.setChanged();
            for (var pos : BlockPos.betweenClosed(b.offset(-1,0,-1),b.offset(1,0,1))) {
                if (!farmCollectorSlot(b,pos) || !l.hasChunkAt(pos)) continue;
                if (l.getBlockEntity(pos) instanceof RouteNodeEntity n && n.kind()==RouteKind.COLLECTOR) {
                    var tag=n.getPersistentData();
                    if (tag.hasUUID("AcademyPlacedBy") && !p.getUUID().equals(tag.getUUID("AcademyPlacedBy"))) {
                        clearPracticeSlot(p,pos);
                    }
                }
            }
            var demoSlot = b.east();
            if (l.getBlockEntity(demoSlot) instanceof RouteNodeEntity n && demoCollector(n)) {
                clearPracticeSlot(p, demoSlot);
            }
            if (demo && l.getBlockState(demoSlot).canBeReplaced()) node(p, demoSlot, RouteKind.COLLECTOR);
            prepareFarmAnimal(p,b,demo);
            FarmExhibits.tend(p,b,demo);
            if(!demo)kit(p,"FarmKit","dew_collector","pasture_staff");
        }else if(site.equals("workshop")){
            var gap=b.east(WorkshopCircuit.gap(p));
            for (var cell : WorkshopCircuit.cells()) {
                var at=b.offset(cell.offset());
                if (l.getBlockEntity(at) instanceof RouteNodeEntity n && n.getPersistentData().hasUUID("AcademyPlacedBy")) {
                    clearPracticeSlot(p,at);
                }
                if (!demo && at.equals(gap)) {
                    l.removeBlock(at,false);
                    continue;
                }
                var machine=node(p,at,cell.kind());
                machine.mana=cell.kind()==RouteKind.POOL ? 140 : 0;
                machine.inRate=machine.outRate=0;
                machine.reserve=0;
                if (cell.kind()==RouteKind.POOL) machine.getPersistentData().putBoolean(WorkshopCircuit.BUILT,true);
                machine.setChanged();
            }
            for (var cell : WorkshopCircuit.cells()) {
                var at=b.offset(cell.offset());
                if (l.getBlockState(at).getBlock() instanceof RouteWireBlock wire) wire.refresh(l,at);
            }
            var progress=AcademyLessons.data(p);
            progress.putBoolean("WirePlaced",false);
            progress.putInt("WorkshopLamps",0);
            progress.remove("WorkshopIgnited");
            progress.remove("WorkshopReceived");
            if (!demo) {
                if (!progress.getBoolean("WireKit")) kit(p,"WireKit","mana_thread");
                if (!progress.getBoolean("LampRowKit")) {
                    if (p.getInventory().countItem(RouteContent.item("mana_thread"))==0) {
                        kit(p,"LampRowKit","mana_thread");
                    } else progress.putBoolean("LampRowKit",true);
                }
                p.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_BREAK,net.minecraft.sounds.SoundSource.BLOCKS,.8f,.74f);
            }
        }
    }

    private static void prepareFarmAnimal(ServerPlayer player, BlockPos base, boolean demo) {
        var level=player.serverLevel();
        var at=base.east(4);
        if (demo && AcademyLessons.data(player).getBoolean("FieldworkReplay")
                && level.getBlockEntity(at) instanceof RouteNodeEntity previous && player.getUUID().equals(previous.owner)
                && previous.animal!=null && level.getEntity(previous.animal) instanceof PastureAnimal beast && beast.isAlive()) return;

        PastureAnimal animal=null;
        var pen=new AABB(base.offset(4,-1,-2),base.offset(13,4,9));
        for (var candidate:level.getEntitiesOfClass(PastureAnimal.class,pen,
                beast -> beast.isAlive() && beast.getPersistentData().getBoolean("AcademyAnimal"))) {
            if (animal==null && (candidate.owner()==null || player.getUUID().equals(candidate.owner()))) animal=candidate;
            else candidate.discard();
        }
        if (animal==null) {
            animal=PastureRegistry.TYPES.get("springhoof_strider").create(level);
            if (animal!=null) {
                animal.setPos(base.getX()+6.5,base.getY(),base.getZ()+1.5);
                animal.setPersistenceRequired();
                animal.setInvulnerable(true);
                animal.getPersistentData().putBoolean("AcademyAnimal",true);
                if (!level.addFreshEntity(animal)) animal=null;
            }
        }
        var collector=node(player,at,RouteKind.ANIMAL_COLLECTOR);
        collector.mana=0;
        collector.animal=null;
        collector.animalCharging=false;
        collector.getPersistentData().putBoolean("AcademyDemo",demo);
        if (animal!=null) {
            if (demo && animal.bindManaWork(player,at)) collector.animal=animal.getUUID();
            animal.getNavigation().moveTo(base.getX()+7.5,base.getY(),base.getZ()+.5,.65);
        }
        collector.setChanged();
    }
    /** Move an enrolled player's own practice piece out of the retired station. */
    private static void recoverOldPracticePiece(ServerPlayer p, String site) {
        boolean farm = site.equals("farm");
        var progress = AcademyLessons.data(p);
        String checked = farm ? "FarmPlotMoved" : "WorkshopBenchMoved";
        if (progress.getBoolean(checked)) return;
        // A player who never placed a piece has nothing to fetch from an old chunk.
        if (progress.getBoolean(farm ? "PlantPlaced" : "WirePlaced")) {
            var origin = SkyAcademyWorld.origin(p.server);
            var oldSlot = origin.offset(farm ? new BlockPos(91, 92, 310) : new BlockPos(417, 93, 365));
            if (oldSlot.equals(base(p.server, site).east(farm ? 1 : 2))) return;
            if (p.serverLevel().getBlockEntity(oldSlot) instanceof RouteNodeEntity node
                    && node.kind() == (farm ? RouteKind.COLLECTOR : RouteKind.WIRE)
                    && node.getPersistentData().hasUUID("AcademyPlacedBy")
                    && p.getUUID().equals(node.getPersistentData().getUUID("AcademyPlacedBy"))) {
                clearPracticeSlot(p, oldSlot);
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("导师把你留在旧练习台的物件送还给了你。"), true);
            }
        }
        progress.putBoolean(checked, true);
        AcademyLessons.dirty(p);
    }
    public static boolean complete(ServerPlayer p,String site){
        var b=base(p.server,site);var l=p.serverLevel();if(b==null||!l.hasChunkAt(b))return false;
        var t=AcademyLessons.data(p);
        if(site.equals("farm")){
            for(var animal:l.getEntitiesOfClass(PastureAnimal.class,new AABB(b).inflate(12),a->a.getPersistentData().getBoolean("AcademyAnimal"))){
                if(animal.getNavigation().isDone()){boolean left=(l.getGameTime()/100)%2==0;animal.getNavigation().moveTo(b.getX()+(left?5.5:7.5),b.getY(),b.getZ()+1.5,.65);}
            }
            return observeFarm(p);
        }
        if (!t.getBoolean("WirePlaced")) return false;
        if (!WorkshopCircuit.repaired(p,b)) {
            t.putBoolean("WirePlaced",false);
            t.putInt("WorkshopLamps",0);
            t.remove("WorkshopReceived");
            AcademyLessons.dirty(p);
            return false;
        }
        boolean connected=WorkshopCircuit.connected(p,b);
        int previousReceived=t.getInt("WorkshopReceived");
        int received=connected ? previousReceived|WorkshopCircuit.receivingMask(p,b) : 0;
        if (received!=previousReceived) {
            t.putInt("WorkshopReceived",received);
            AcademyLessons.dirty(p);
        }
        int litMask=WorkshopCircuit.litMask(p,b)&received;
        int ignited=t.getInt("WorkshopIgnited");
        int newlyLit=litMask & ~ignited;
        int lit=Integer.bitCount(litMask);
        if (newlyLit!=0) {
            t.putInt("WorkshopIgnited",ignited|newlyLit);
            var feedback=new net.minecraft.nbt.CompoundTag();
            feedback.putString("Type","workshop_ignition");
            feedback.putInt("Mask",newlyLit);
            AcademyNetwork.send(p,feedback);
            AcademyLessons.dirty(p);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,net.minecraft.sounds.SoundSource.BLOCKS,.8f,.78f+.17f*lit);
        }
        if (lit!=t.getInt("WorkshopLamps")) {
            t.putInt("WorkshopLamps",lit);
            AcademyLessons.dirty(p);
        }
        return lit==3 && connected;
    }

    /** Validate the player's two setups from the world, even if the previous session lost its placement flag. */
    static boolean observeFarm(ServerPlayer player) {
        var progress = AcademyLessons.data(player);
        var level = player.serverLevel();
        var flower = base(player.server, "farm");
        if (flower == null || !level.hasChunkAt(flower)) return false;
        var owner = player.getUUID();
        boolean plant = progress.getBoolean("PlantLearned");
        boolean animal = progress.getBoolean("AnimalLearned");
        if (!plant && level.getBlockEntity(flower) instanceof BotanicalPlantEntity crop
                && crop.getPersistentData().getBoolean("SkyAcademy")) {
            for (var pos : BlockPos.betweenClosed(flower.offset(-1, 0, -1), flower.offset(1, 0, 1))) {
                if (!farmCollectorSlot(flower, pos) || !level.hasChunkAt(pos)) continue;
                if (level.getBlockEntity(pos) instanceof RouteNodeEntity n && n.kind() == RouteKind.COLLECTOR
                        && owner.equals(n.owner) && !demoCollector(n)) {
                    plant = true;
                    break;
                }
            }
        }
        var target = flower.east(4);
        if (!animal && level.hasChunkAt(target) && level.getBlockEntity(target) instanceof RouteNodeEntity n
                && n.kind() == RouteKind.ANIMAL_COLLECTOR && owner.equals(n.owner) && n.animal != null
                && !n.getPersistentData().getBoolean("AcademyDemo")
                && level.getEntity(n.animal) instanceof PastureAnimal beast && owner.equals(beast.owner())
                && beast.getPersistentData().getBoolean("AcademyAnimal")) {
            animal = true;
        }
        if (plant != progress.getBoolean("PlantLearned") || animal != progress.getBoolean("AnimalLearned")) {
            progress.putBoolean("PlantLearned", plant);
            progress.putBoolean("AnimalLearned", animal);
            AcademyLessons.dirty(player);
        }
        return plant && animal;
    }

    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void placed(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent e){
        if (!(e.getEntity() instanceof ServerPlayer p) || !SkyAcademyWorld.available(p.server)) return;
        var expected = AcademyPracticeAccess.expected(p,e.getPos());
        if (expected == null || !e.getPlacedBlock().is(expected)) return;
        if (p.serverLevel().getBlockEntity(e.getPos()) instanceof RouteNodeEntity n) {
            n.getPersistentData().putUUID("AcademyPlacedBy", p.getUUID());
            n.setChanged();
        }
        if (AcademyLessons.data(p).getString("Active").equals("workshop")) {
            AcademyLessons.data(p).putBoolean("WirePlaced",true);
            AcademyLessons.dirty(p);
        }
    }
}
