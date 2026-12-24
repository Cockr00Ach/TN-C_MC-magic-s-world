package com.tnc.tnc.npc;

import net.minecraft.core.BlockPos;
import com.tnc.tnc.warrior.forge.ForgeCommission;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;

/** Each household owns its bed and an adjacent, walkable work position. */
public final class DwarfResident extends DwarfNpcEntity {
    private static final EntityDataAccessor<Boolean> WORKING = SynchedEntityData.defineId(DwarfResident.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> FORGE_STAGE = SynchedEntityData.defineId(DwarfResident.class, EntityDataSerializers.BYTE);
    private final DwarfTrade trade;
    private BlockPos bed, work;
    private BlockPos bedOffset, workOffset;
    private BlockPos lastWalkTarget;
    private static final String[] NAMES = {"蕾卡","格伦","伊妲","霍林","铎尔","柏莎","奥塔","希尔","瑟芙","勒因","塔莎","诺尔","布琳","涅瓦","柯林","苔薇"};

    public DwarfResident(EntityType<? extends DwarfResident> type, Level level, DwarfTrade trade) {
        super(type, level, trade.id);
        this.trade = trade;
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(WORKING, false);
        entityData.define(FORGE_STAGE, (byte)0);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 5) {
            @Override public boolean canUse() { return !working() && forgeStage()==0 && super.canUse(); }
            @Override public boolean canContinueToUse() { return !working() && forgeStage()==0 && super.canContinueToUse(); }
        });
    }

    public DwarfTrade trade() { return trade; }
    public boolean working() { return entityData.get(WORKING); }
    public byte forgeStage() { return entityData.get(FORGE_STAGE); }
    private boolean employed() { return getPersistentData().hasUUID(DwarfHiring.EMPLOYER); }

    @Override public boolean canChangeDimensions() { return !employed() && super.canChangeDimensions(); }
    @Override public boolean isPushable() { return !employed() && super.isPushable(); }
    @Override public boolean isPushedByFluid() { return !employed() && super.isPushedByFluid(); }

    @Override public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (employed() && level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            var store = com.tnc.tnc.adventure.AdventureSavedData.get(serverLevel.getServer());
            if (DwarfHiring.hasContract(store,this)) {
                String citizen = getPersistentData().getUUID("TncForgeCitizen").toString();
                store.dwarfContracts.getCompound(citizen).remove("WorkerPlaced");
                store.setDirty();
            }
        }
        super.die(source);
    }

    private void poseAtForge() {
        var data=getPersistentData();
        byte stage=!data.getBoolean("TncForgeBusy") ? 0 : switch (data.getString("TncForgeStage")) {
            case "heating" -> (byte)1;
            case "shaping" -> (byte)2;
            case "quenching" -> (byte)3;
            case "assembly" -> (byte)4;
            default -> (byte)0;
        };
        entityData.set(FORGE_STAGE,stage);
        var hammer=com.tnc.tnc.warrior.forge.WarriorForgeContent.HAMMER;
        if (stage==2 && getMainHandItem().isEmpty()) {
            setItemInHand(InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(hammer));
            setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND,0);
        } else if (stage!=2 && getMainHandItem().is(hammer)) {
            setItemInHand(InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && IslandMetalTrader.merchant(this) && IslandMetalTrader.expired(this)) discard();
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        boolean reconcile=(tickCount+getId())%40==0;
        if (reconcile && level() instanceof net.minecraft.server.level.ServerLevel level) {
            var contracts=com.tnc.tnc.adventure.AdventureSavedData.get(level.getServer());
            if (DwarfHiring.signed(contracts,getUUID()) || (employed() && !DwarfHiring.hasContract(contracts,this))) {
                if (isSleeping()) stopSleeping();
                discard();
                return;
            }
        }
        if (employed()) {
            walkToForge();
            poseAtForge();
            return;
        }
        if (bed == null && bedOffset != null) {
            bed = blockPosition().offset(bedOffset);
            work = blockPosition().offset(workOffset);
            bedOffset = workOffset = null;
        }
        if (!hasCustomName()) {
            int i = Math.floorMod(getUUID().hashCode(), NAMES.length);
            setCustomName(Component.literal(NAMES[i] + " · " + trade.title));
        }
        if (bed == null || (tickCount + getId()) % 40 != 0) return;
        long time = Math.floorMod(level().getDayTime(), 24000L);
        boolean night = time >= 12600 && time < 23200;
        if (isSleeping() && !night) stopSleeping();
        if (isSleeping()) return;
        boolean shift = time >= 900 && time < 11200;
        BlockPos destination = shift ? work : bed;
        if (!level().hasChunkAt(destination)) return;
        boolean close = destination.distToCenterSqr(position()) <= (shift ? 2.8 : 4.2);
        BlockPos bench = null;
        if (shift && close) {
            for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos candidate = work.relative(side);
                if (level().getBlockState(candidate).is(trade.station())) {
                    bench=candidate;
                    break;
                }
            }
        }
        entityData.set(WORKING, bench != null);
        if (!close) {
            getNavigation().moveTo(destination.getX() + .5, destination.getY(), destination.getZ() + .5, .85);
        } else if (bench != null) {
            getNavigation().stop();
            lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                    net.minecraft.world.phys.Vec3.atCenterOf(bench));
            setYBodyRot(getYRot());
        } else if (night && level().getBlockState(bed).getBlock() instanceof BedBlock
                && !level().getBlockState(bed).getValue(BedBlock.OCCUPIED)) {
            getNavigation().stop();
            startSleeping(bed);
        }
    }

    private void walkToForge() {
        var data = getPersistentData();
        if (!data.contains(DwarfHiring.POST, Tag.TAG_LONG)) return;
        BlockPos destination = BlockPos.of(data.getLong(DwarfHiring.POST));
        BlockPos bench = null;
        var binding = ForgeCommission.boundBench(this);
        if (binding.isPresent() && ForgeCommission.wantsWork(this)) {
            var bound = binding.get();
            if (!bound.dimension().equals(level().dimension()) || !level().hasChunkAt(bound.pos())) {
                getNavigation().stop();
                lastWalkTarget = null;
                return;
            }
            var state = level().getBlockState(bound.pos());
            if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return;
            bench = bound.pos();
            destination = bench.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }
        var feet = Vec3.atBottomCenterOf(destination);
        if (blockPosition().equals(destination) && position().distanceToSqr(feet) < .16) {
            getNavigation().stop();
            if (bench != null) {
                lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(bench));
                setYBodyRot(getYRot());
            }
        } else if (Math.abs(getY() - feet.y) < .1 && position().distanceToSqr(feet) <= 2.25
                && level().noCollision(this, getBoundingBox().expandTowards(feet.x-getX(), 0, feet.z-getZ()))) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(feet.x, feet.y, feet.z, .8);
        } else if (!destination.equals(lastWalkTarget) || (tickCount + getId()) % 15 == 0 && getNavigation().isDone()) {
            getNavigation().moveTo(feet.x, feet.y, feet.z, .85);
        }
        lastWalkTarget = destination;
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand!=InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
            DwarfHiring.talk(serverPlayer,this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (bed != null) {
            tag.putLong("ClanBed", bed.asLong());
            tag.putLong("ClanWork", work.asLong());
        } else if (bedOffset != null) {
            tag.putLong("BedOffset", bedOffset.asLong());
            tag.putLong("WorkOffset", workOffset.asLong());
        }
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ClanBed", Tag.TAG_LONG) && tag.contains("ClanWork", Tag.TAG_LONG)) {
            bed = BlockPos.of(tag.getLong("ClanBed"));
            work = BlockPos.of(tag.getLong("ClanWork"));
        } else if (tag.contains("BedOffset", Tag.TAG_LONG) && tag.contains("WorkOffset", Tag.TAG_LONG)) {
            bedOffset = BlockPos.of(tag.getLong("BedOffset"));
            workOffset = BlockPos.of(tag.getLong("WorkOffset"));
        }
    }
}
