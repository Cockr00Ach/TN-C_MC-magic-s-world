package com.tnc.tnc.magic.domain;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** One transient anchor per cast. Observers receive the affected entity IDs, not particle packets. */
public final class DomainField extends Entity {
    public static final int ALLY = 1, ENEMY = 2, SHIELD = 4, CLEANSE = 8;
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(DomainField.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> PATH = SynchedEntityData.defineId(DomainField.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<CompoundTag> MARKS = SynchedEntityData.defineId(DomainField.class, EntityDataSerializers.COMPOUND_TAG);
    private static EntityType<DomainField> type;
    private int lastUpdate;
    private int[] marks = new int[0];

    @Mod.EventBusSubscriber(modid="tnc", bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent(priority=EventPriority.LOWEST)
        public static void register(RegisterEvent event) {
            event.register(Registries.ENTITY_TYPE, registry -> {
                type = EntityType.Builder.<DomainField>of(DomainField::new, MobCategory.MISC)
                        .sized(.1F,.1F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2)
                        .build("tnc:domain_field");
                registry.register(ResourceLocation.fromNamespaceAndPath("tnc", "domain_field"), type);
            });
            // Older team clients predate the passive. Never register a second mark on newer packs.
            event.register(Registries.MOB_EFFECT, registry -> {
                var id = ResourceLocation.fromNamespaceAndPath("tnc", "static_charge");
                if (!ForgeRegistries.MOB_EFFECTS.containsKey(id))
                    registry.register(id, new MobEffect(MobEffectCategory.HARMFUL, 0x8edcff) {});
            });
        }
    }

    public static EntityType<DomainField> type() { return type; }
    private DomainField(EntityType<DomainField> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static DomainField open(ServerPlayer owner, DomainSpells.Domain domain) {
        DomainField field = type.create(owner.serverLevel());
        if (field == null) return null;
        field.entityData.set(OWNER, owner.getId());
        field.entityData.set(PATH, domain.path());
        field.follow(owner);
        return owner.serverLevel().addFreshEntity(field) ? field : null;
    }

    void follow(ServerPlayer player) {
        setPos(player.position());
        lastUpdate = tickCount;
    }

    void update(int[] ids) {
        if (java.util.Arrays.equals(marks, ids)) return;
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("targets", ids);
        entityData.set(MARKS, tag);
    }

    public int[] targets() { return marks; }
    public int ownerId() { return entityData.get(OWNER); }
    public DomainSpells.Domain domain() { return DomainSpells.byPath(entityData.get(PATH)); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == MARKS) marks = entityData.get(MARKS).getIntArray("targets");
    }
    @Override protected void defineSynchedData() {
        entityData.define(OWNER, 0);
        entityData.define(PATH, "");
        entityData.define(MARKS, new CompoundTag());
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount - lastUpdate > 3) discard();
    }
    @Override public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(DomainSpells.RADIUS + 2, DomainSpells.HEIGHT + 3, DomainSpells.RADIUS + 2);
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 96 * 96; }
    @Override public boolean isAttackable() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
