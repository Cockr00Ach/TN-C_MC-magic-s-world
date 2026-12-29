package com.tnc.tnc.mount;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.List;

public final class Beastmaster extends PathfinderMob implements GeoEntity {
    static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"tnc");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"tnc");
    static final RegistryObject<EntityType<Beastmaster>> NPC=ENTITIES.register("beastmaster",()->
        EntityType.Builder.of(Beastmaster::new,MobCategory.MISC).sized(.66f,2f)
            .clientTrackingRange(10).build("tnc:beastmaster"));
    static final RegistryObject<Item> BAG=ITEMS.register("mount_bag",Bag::new);
    private static final RegistryObject<Item> EARTH=badge(StableKind.Habitat.EARTH);
    private static final RegistryObject<Item> SKY=badge(StableKind.Habitat.SKY);
    private static final RegistryObject<Item> OCEAN=badge(StableKind.Habitat.OCEAN);
    static RegistryObject<Item> badge(StableKind.Habitat h){
        return ITEMS.register(h.item,()->new Item(new Item.Properties()));
    }
    static Item currency(StableKind.Habitat h){
        return switch(h){case EARTH -> EARTH.get();case SKY -> SKY.get();case OCEAN -> OCEAN.get();};
    }
    static void register(IEventBus bus){
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(Beastmaster::attributes);
        StableNetwork.register();
    }
    private static void attributes(EntityAttributeCreationEvent e){
        e.put(NPC.get(),Mob.createMobAttributes().build());
    }
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private Beastmaster(EntityType<? extends Beastmaster> type,Level level){
        super(type,level);
        setPersistenceRequired();
        setNoAi(true);
        setInvulnerable(true);
        setCustomName(Component.translatable("entity.tnc.beastmaster"));
        setCustomNameVisible(true);
    }
    @Override public boolean isPushable(){return false;}
    @Override public boolean canChangeDimensions(){return false;}
    @Override public boolean canBeLeashed(Player player){return false;}
    private int listener = -1;
    private int faceTicks;
    private float restingYaw;
    @Override public void tick(){
        super.tick();
        if(level().isClientSide || listener < 0)return;
        float target = restingYaw;
        if(faceTicks > 0 && level().getEntity(listener) instanceof Player player
                && player.isAlive() && distanceToSqr(player) <= 36){
            faceTicks--;
            target = (float)Math.toDegrees(Math.atan2(getZ()-player.getZ(), getX()-player.getX())) + 90f;
        } else faceTicks = 0;
        float yaw = net.minecraft.util.Mth.approachDegrees(getYRot(),target,12f);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        if(faceTicks==0 && Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw-restingYaw))<.1f)listener=-1;
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(hand==InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && !p.isSpectator()){
            if(listener<0)restingYaw=getYRot();
            listener=p.getId();
            faceTicks=600;
            StableService.meet(p,this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    private static final RawAnimation IDLE=RawAnimation.begin().thenLoop("animation.beastmaster.idle");
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        var controller=new AnimationController<Beastmaster>(this,"idle",2,state->state.setAndContinue(IDLE));
        for(String gesture : new String[]{"welcome","offer","point","nod"})
            controller.triggerableAnim(gesture,RawAnimation.begin().thenPlay("animation.beastmaster."+gesture));
        controllers.add(controller);
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}

    private static final class Bag extends Item {
        Bag(){super(new Item.Properties().stacksTo(1).fireResistant());}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer p && !p.isSpectator())StableService.openBag(p);
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
        }
        @Override public void appendHoverText(ItemStack item,Level level,List<Component> lines,TooltipFlag flags){
            lines.add(Component.literal("右键管理个人坐骑，选择出行伙伴。").withStyle(net.minecraft.ChatFormatting.AQUA));
            lines.add(Component.literal("手持此袋右击自己的坐骑可将它收回。").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
