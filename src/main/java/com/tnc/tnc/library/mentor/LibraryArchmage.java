package com.tnc.tnc.library.mentor;

import com.tnc.tnc.library.AstralHall;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.UUID;

@Mod.EventBusSubscriber(modid="tnc")
public final class LibraryArchmage extends PathfinderMob implements GeoEntity {
    public static final BlockPos POST = AstralHall.ARCHMAGE;
    private static final UUID KEEPER = UUID.fromString("4679475e-ce25-4321-9ee4-5489d5e68f0a");
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("tnc","astral_archmage");
    public static EntityType<LibraryArchmage> TYPE;
    private static final String PREFIX = "animation.astral_archmage.";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(PREFIX + "idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Float> FACING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(LibraryArchmage.class,
                    net.minecraft.network.syncher.EntityDataSerializers.FLOAT);
    private float displayedYaw;
    private long gestureUntil;
    private long gestureStart;
    private String currentClip = "idle";

    public LibraryArchmage(EntityType<? extends LibraryArchmage> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCustomName(Component.literal("星穹大法师"));
        setCanPickUpLoot(false);
    }

    @Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void entity(RegisterEvent event) {
            event.register(Registries.ENTITY_TYPE, h -> {
                TYPE = EntityType.Builder.of(LibraryArchmage::new, MobCategory.MISC)
                        .sized(.7f, 2.12f).clientTrackingRange(10).fireImmune().build(ID.toString());
                h.register(ID, TYPE);
            });
        }
        @SubscribeEvent public static void attributes(EntityAttributeCreationEvent event) {
            event.put(TYPE, createMobAttributes().add(Attributes.MAX_HEALTH, 40)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0).build());
        }
    }

    @SubscribeEvent public static void attend(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel hall)
                || !hall.dimension().equals(AstralHall.KEY) || hall.players().isEmpty()
                || hall.getGameTime() % 10 != 0 || !hall.areEntitiesLoaded(new ChunkPos(POST).toLong())
                || hall.getEntity(KEEPER) != null) return;
        if (!hall.getBlockState(POST).getCollisionShape(hall, POST).isEmpty()) return;
        LibraryArchmage mage = TYPE.create(hall);
        if (mage == null) return;
        mage.setUUID(KEEPER);
        mage.moveTo(POST.getX() + .5, POST.getY(), POST.getZ() + .5, 0, 0);
        hall.addFreshEntity(mage);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FACING, 0f);
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount % 6 == 0 && level().getGameTime() >= gestureUntil) {
            var reader = level().getNearestPlayer(this, 9);
            if (reader != null) face(reader.position());
        }
        // Stationary mobs otherwise derive their client body heading from walk distance and the last head packet.
        float previous = displayedYaw;
        displayedYaw = net.minecraft.util.Mth.approachDegrees(previous, entityData.get(FACING), 22f);
        yBodyRotO = yHeadRotO = yRotO = previous;
        setYRot(displayedYaw);
        setYHeadRot(displayedYaw);
        setYBodyRot(displayedYaw);
    }

    public void face(Vec3 target) {
        Vec3 delta = target.subtract(position());
        if (delta.horizontalDistanceSqr() < .0001) return;
        float yaw = (float)Math.toDegrees(Math.atan2(-delta.x, delta.z));
        entityData.set(FACING, yaw);
    }

    public Vec3 staffTip() {
        return socketAt(currentClip, (int)(level().getGameTime() - gestureStart), "staff_tip");
    }

    /** Animated sockets in the exported Bedrock coordinates. Yaw zero faces world +Z. */
    public Vec3 socketAt(String clip, int tick, String socket) {
        var frames = Sockets.TRACKS.getAsJsonArray(clip);
        int frame = net.minecraft.util.Mth.clamp(tick, 0, frames.size() - 1);
        int column = switch (socket) { case "left_palm" -> 2; case "staff_heel" -> 1; default -> 0; };
        var point = frames.get(frame).getAsJsonArray().get(column).getAsJsonArray();
        var local = new Vec3(point.get(0).getAsDouble(), point.get(1).getAsDouble(), -point.get(2).getAsDouble());
        return position().add(local.yRot((float)Math.toRadians(-getYRot())));
    }

    private static final class Sockets {
        static final com.google.gson.JsonObject TRACKS = load();
        static com.google.gson.JsonObject load() {
            var file = LibraryArchmage.class.getResourceAsStream("/data/tnc/library/archmage_sockets.json");
            if (file == null) throw new IllegalStateException("Missing archmage socket tracks");
            try (var in = new java.io.InputStreamReader(file, java.nio.charset.StandardCharsets.UTF_8)) {
                return com.google.gson.JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("clips");
            } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        }
    }

    public void perform(String action) {
        currentClip = action.equals("demo") ? "basic_bolt" : action;
        int ticks = switch (currentClip) {
            case "greet", "basic_bolt" -> 40;
            case "modifier" -> 52;
            case "chant" -> 58;
            case "return" -> 96;
            default -> 0;
        };
        if (ticks == 0) return;
        gestureStart = level().getGameTime();
        gestureUntil = gestureStart + ticks;
        triggerAnim("gesture", currentClip);
    }

    // As for other settlement NPCs, let the ordinary interaction reach the dialogue even with a companion binder.
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void routeClick(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof LibraryArchmage) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server && hand == InteractionHand.MAIN_HAND)
            MentorLessons.interact(server, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 3, state -> state.setAndContinue(IDLE)));
        var gesture = new AnimationController<LibraryArchmage>(this, "gesture", 1, state -> PlayState.STOP);
        for (String name : new String[]{"greet","basic_bolt","modifier","chant","return"})
            gesture.triggerableAnim(name, RawAnimation.begin().thenPlay(PREFIX + name));
        controllers.add(gesture);
    }
}
