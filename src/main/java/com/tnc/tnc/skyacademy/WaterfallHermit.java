package com.tnc.tnc.skyacademy;

import com.tnc.tnc.journey.JourneyData;
import com.tnc.tnc.world.skyhaven.SkyhavenContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.commands.Commands.literal;

@Mod.EventBusSubscriber(modid = "tnc")
public final class WaterfallHermit {
    public static final int OUTBOUND_BLACK = 36;
    public static final int RETURN_BLACK = 105;
    private static final String MASTER = "tnc_waterfall_hermit";
    private static final String RETURN = "QuartzSummitReturn";
    private static final BlockPos ARENA = new BlockPos(1248, 162, -290);
    private static final TicketType<UUID> TICKET = TicketType.create("tnc_quartz_passage", UUID::compareTo, 240);
    private static final String[] LINES = {
        "外面那道瀑布，我听了三十年。今天，才多听见一双脚步。过来坐。",
        "把眼睛闭上。左边那股水落在石头上，右边那股落在潭里。听出分别了么？",
        "下次从山顶看见这道白水，记得里面还有一盏灯。"
    };
    private record Invitation(UUID master, long token, long until) {}
    private record Passage(ServerLevel level, UUID master, long token, boolean returning, long started,
                           Vec3 stage, BlockPos destination, BlockPos masterHome, boolean dark) {
        Passage covered() { return new Passage(level, master, token, returning, started, stage, destination, masterHome, true); }
    }
    private static final Map<UUID, Invitation> INVITATIONS = new HashMap<>();
    private static final Map<UUID, Passage> ACTIVE = new HashMap<>();
    private WaterfallHermit() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void speak(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getTarget() instanceof Villager master) || !isMaster(player, master)) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || ACTIVE.containsKey(player.getUUID())) return;
        long token = player.getRandom().nextLong();
        INVITATIONS.put(player.getUUID(), new Invitation(master.getUUID(), token, player.level().getGameTime()+600));
        var packet = packet("hermit_menu", token);
        packet.putString("Name", master.getName().getString());
        AcademyNetwork.send(player, packet);
    }

    private static boolean isMaster(ServerPlayer player, Villager master) {
        return player.level().dimension().equals(SkyhavenContent.KEY) && master.isAlive()
                && master.getTags().contains(MASTER) && player.distanceToSqr(master) <= 36;
    }

    static boolean action(ServerPlayer player, long token, String action) {
        var id = player.getUUID();
        if (action.equals("hermit_dark") || action.equals("hermit_abort")) {
            var passage = ACTIVE.get(id);
            if (passage != null && passage.token == token) {
                if (action.equals("hermit_abort")) finish(player,passage,false);
                else ACTIVE.put(id, passage.covered());
            }
            return true;
        }
        if (!action.equals("hermit_enter") && !action.equals("hermit_talk")) return false;
        var invitation = INVITATIONS.get(id);
        if (invitation == null || invitation.token != token) return true;
        INVITATIONS.remove(id);
        if (player.level().getGameTime() > invitation.until
                || !(player.serverLevel().getEntity(invitation.master) instanceof Villager master) || !isMaster(player,master)) return true;
        if (action.equals("hermit_talk")) {
            var notes = JourneyData.get(player.server);
            var progress = notes.player(id);
            int i = Math.floorMod(progress.getInt("WaterfallConversation"), LINES.length);
            master.lookAt(player, 180F, 60F);
            player.sendSystemMessage(Component.empty().append(master.getName()).append("：").append(LINES[i]));
            progress.putInt("WaterfallConversation", (i+1)%LINES.length);
            notes.setDirty();
        } else {
            start(player, master.getUUID(), false, ARENA, master.blockPosition(), master.getId(), master.position());
        }
        return true;
    }

    private static boolean start(ServerPlayer p, UUID master, boolean returning, BlockPos destination, BlockPos masterHome,
                                 int masterEntity, Vec3 masterPosition) {
        var id=p.getUUID();
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || p.isSleeping() || ACTIVE.containsKey(id)) return false;
        var level=p.serverLevel();
        var entry=new Passage(level,master,p.getRandom().nextLong(),returning,level.getGameTime(),
                p.position(),destination,masterHome,false);
        level.getChunkSource().addRegionTicket(TICKET,new ChunkPos(destination),2,id);
        ACTIVE.put(id,entry);
        p.stopUsingItem();
        p.setDeltaMovement(Vec3.ZERO);
        var packet=packet("hermit_scene",entry.token);
        packet.putBoolean("Return",returning);
        packet.putInt("Master",masterEntity);
        position(packet,"Stage",entry.stage);
        position(packet,"Mentor",masterPosition);
        AcademyNetwork.send(p,packet);
        return true;
    }

    private static boolean inArena(ServerPlayer p) {
        return p.level().dimension().equals(SkyhavenContent.KEY)
                && p.getX()>=1152 && p.getX()<1405 && p.getZ()>=-416 && p.getZ()<-163
                && p.getY()>=144 && p.getY()<255;
    }

    private static void requestReturn(ServerPlayer p) {
        var itinerary=JourneyData.get(p.server).player(p.getUUID()).getCompound(RETURN);
        if (!inArena(p)) {
            p.displayClientMessage(Component.translatable("message.tnc.crane_whistle.arena"),true);
        } else if (itinerary.hasUUID("Master")) {
            var home=BlockPos.of(itinerary.getLong("Home"));
            var landing=BlockPos.of(itinerary.getLong("Landing"));
            if (start(p,itinerary.getUUID("Master"),true,landing,home,0,Vec3.ZERO)) {
                p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM,SoundSource.PLAYERS,1.0F,1.5F);
            }
        } else {
            p.displayClientMessage(Component.translatable("message.tnc.crane_whistle.route"),true);
        }
    }

    public static final class CraneWhistle extends Item {
        public CraneWhistle() { super(new Properties().stacksTo(1)); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack=player.getItemInHand(hand);
            if (player instanceof ServerPlayer p) requestReturn(p);
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    }

    @SubscribeEvent
    public static void recovery(RegisterCommandsEvent e) {
        e.getDispatcher().register(literal("summitwhistle").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();
            if (!inArena(p) || !JourneyData.get(p.server).player(p.getUUID()).contains(RETURN)) return 0;
            issueWhistle(p);
            return 1;
        }));
    }

    private static void issueWhistle(ServerPlayer p) {
        var item=com.tnc.tnc.TNMod.CRANE_WHISTLE.get();
        for (int i=0;i<p.getInventory().getContainerSize();i++) if (p.getInventory().getItem(i).is(item)) return;
        var whistle=new ItemStack(item);
        if (!p.getInventory().add(whistle)) {
            var dropped=p.drop(whistle,false);
            if (dropped!=null) dropped.setTarget(p.getUUID());
        }
        p.displayClientMessage(Component.translatable("message.tnc.crane_whistle.given"),true);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        var entry=ACTIVE.get(p.getUUID());
        if (entry==null) return;
        long age=entry.level.getGameTime()-entry.started;
        if (!p.isAlive() || p.serverLevel()!=entry.level || age>205) {
            finish(p,entry,false);
            return;
        }
        if (p.position().distanceToSqr(entry.stage)>.09) p.connection.teleport(entry.stage.x,entry.stage.y,entry.stage.z,p.getYRot(),p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        if (!entry.dark || age<(entry.returning?RETURN_BLACK:OUTBOUND_BLACK)
                || entry.level.getChunkSource().getChunkNow(entry.destination.getX()>>4,entry.destination.getZ()>>4)==null) return;
        var destination=entry.returning ? returnLanding(entry) : (safe(entry.level,entry.destination)?entry.destination:null);
        if (destination==null) {
            p.sendSystemMessage(Component.translatable("message.tnc.crane_whistle.unsafe"));
            finish(p,entry,false);
            return;
        }
        float yaw=-90;
        if (entry.returning) {
            var delta=Vec3.atBottomCenterOf(entry.masterHome).subtract(Vec3.atBottomCenterOf(destination));
            yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
        } else {
            var notes=JourneyData.get(p.server);
            var route=notes.player(p.getUUID()).getCompound(RETURN);
            route.putUUID("Master",entry.master);
            route.putLong("Home",entry.masterHome.asLong());
            route.putLong("Landing",BlockPos.containing(entry.stage).asLong());
            notes.player(p.getUUID()).put(RETURN,route);
            notes.setDirty();
        }
        p.teleportTo(entry.level,destination.getX()+.5,destination.getY(),destination.getZ()+.5,yaw,0);
        if (!entry.returning) issueWhistle(p);
        finish(p,entry,true);
    }

    private static BlockPos returnLanding(Passage entry) {
        if (safe(entry.level,entry.destination) && !entry.destination.equals(entry.masterHome)) return entry.destination;
        for (var at : BlockPos.withinManhattan(entry.masterHome,3,1,3))
            if (!at.equals(entry.masterHome) && safe(entry.level,at)) return at.immutable();
        return null;
    }

    static boolean safe(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var floor=pos.below();
        return level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level,pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level,pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty();
    }

    private static void finish(ServerPlayer p, Passage entry, boolean arrived) {
        release(p.getUUID(),entry);
        var packet=packet("hermit_finish",entry.token);
        packet.putBoolean("Arrived",arrived);
        AcademyNetwork.send(p,packet);
    }

    private static void release(UUID id, Passage entry) {
        ACTIVE.remove(id);
        entry.level.getChunkSource().removeRegionTicket(TICKET,new ChunkPos(entry.destination),2,id);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        var id=e.getEntity().getUUID();
        INVITATIONS.remove(id);
        var route=ACTIVE.get(id);
        if (route!=null) release(id,route);
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) { INVITATIONS.clear(); ACTIVE.clear(); }
    private static CompoundTag packet(String kind,long token) {
        var p=new CompoundTag();p.putString("Type",kind);p.putLong("Token",token);return p;
    }
    private static void position(CompoundTag p,String key,Vec3 at) {
        p.putDouble(key+"X",at.x);p.putDouble(key+"Y",at.y);p.putDouble(key+"Z",at.z);
    }
}
