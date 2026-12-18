package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Vanilla arrow physics and combat, with a synchronized visual identity. */
public final class WarriorArrowEntity extends Arrow {
    private static final EntityDataAccessor<Integer> STYLE=SynchedEntityData.defineId(WarriorArrowEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SPIRIT_SIZE=SynchedEntityData.defineId(WarriorArrowEntity.class,EntityDataSerializers.FLOAT);
    public float spiritSize() { return entityData.get(SPIRIT_SIZE); }
    private static final EntityDataAccessor<Integer> SPIRIT=SynchedEntityData.defineId(WarriorArrowEntity.class,EntityDataSerializers.INT);
    private final java.util.Set<Integer> grazed=new java.util.HashSet<>();
    private WarriorSkill combo;

    void bindSpirit(WarriorLineMotifs.Motif kind, WarriorSkill skill) {
        if (kind==null) return;
        entityData.set(SPIRIT,kind.ordinal());
        if (getOwner() instanceof net.minecraft.server.level.ServerPlayer player)
            entityData.set(SPIRIT_SIZE,WarriorSpiritEntity.sizeFor(player));
        combo=skill;
        setBaseDamage(getBaseDamage()*1.30);
    }

    public WarriorLineMotifs.Motif spirit() {
        int index=entityData.get(SPIRIT);
        return index<0 || inGround || isRemoved() ? null : WarriorLineMotifs.Motif.values()[index];
    }

    @Override protected void onHitEntity(net.minecraft.world.phys.EntityHitResult hit) {
        if (combo!=null) grazed.add(hit.getEntity().getId());
        super.onHitEntity(hit);
    }

    @Override public void tick() {
        var start=position();
        super.tick();
        if (combo==null || !(getOwner() instanceof net.minecraft.server.level.ServerPlayer player)
                || !player.isAlive() || player.level()!=level() || player.isSpectator()) return;
        if (start.distanceToSqr(position())>.01 && start.distanceToSqr(position())<256)
            WarriorSpiritEntity.sweep(player,start,position(),(float)getBaseDamage()*.55f,grazed,combo,true,Motif.PHOENIX);
        if (inGround) combo=null;
    }

    public WarriorArrowEntity(EntityType<? extends Arrow> type,Level level){super(type,level);}
    public WarriorArrowEntity(Level level,LivingEntity owner,int style){
        this(WarriorEntities.ORNATE_ARROW.get(),level);setOwner(owner);setPos(owner.getX(),owner.getEyeY()-.1,owner.getZ());setStyle(style);
    }
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(STYLE,0);entityData.define(SPIRIT_SIZE,1.5f); entityData.define(SPIRIT,-1);}
    public int style(){return entityData.get(STYLE);}
    public void setStyle(int style){entityData.set(STYLE,Math.max(0,Math.min(2,style)));}
    public static int bowStyle(ItemStack bow){
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(bow.getItem());
        if (id == null) return 0;
        return switch (id.getPath()) {
            case "ember_bow", "mythic_solar_bow" -> 2;
            case "moon_bow" -> 1;
            default -> 0;
        };
    }
    public static WarriorArrowEntity create(Level level,LivingEntity owner,ItemStack ammo,ItemStack bow){
        int style=ammo.getItem() instanceof WarriorArrowItem item?item.style():bowStyle(bow);
        var arrow = new WarriorArrowEntity(level,owner,style);
        com.tnc.tnc.warrior.forge.ForgeRangedCraft.record(arrow, bow);
        return arrow;
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("TncArrowStyle",style());}
    @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);setStyle(tag.getInt("TncArrowStyle"));}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override protected ItemStack getPickupItem(){return new ItemStack(switch(style()){
        case 1->com.tnc.tnc.TNMod.MOON_ARROW.get();case 2->com.tnc.tnc.TNMod.EMBER_ARROW.get();default->com.tnc.tnc.TNMod.STORM_ARROW.get();});}
}
