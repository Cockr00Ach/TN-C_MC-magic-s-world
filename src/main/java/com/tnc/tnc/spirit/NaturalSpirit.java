package com.tnc.tnc.spirit;

import com.tnc.tnc.dialogue.DialogueNetwork;
import com.tnc.tnc.dialogue.DialogueScript;
import com.tnc.tnc.magic.Element;
import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class NaturalSpirit extends PathfinderMob implements GeoEntity {
    final Element element;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private long expires;
    NaturalSpirit(EntityType<? extends NaturalSpirit> type, Level level, Element element) {
        super(type, level);
        this.element = element;
        setNoAi(true);
        setNoGravity(true);
        setInvulnerable(true);
        setPersistenceRequired();
        setCustomNameVisible(true);
        setCustomName(Component.translatable(type.getDescriptionId()));
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean canBeLeashed(Player player) { return false; }

    void wild() { expires = level().getGameTime() + 6000; }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (expires != 0) tag.putLong("SpiritExpiry", expires);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        expires = tag.getLong("SpiritExpiry");
    }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) return;
        if (expires != 0 && (world.getGameTime() >= expires ||
                (tickCount % 40 == 0 && !SpiritEncounters.active(world, element)))) {
            discard();
            return;
        }
        if (tickCount % 4 != 0) return;
        Player p = world.getNearestPlayer(this, 14);
        if (p != null) {
            float target = (float)Math.toDegrees(Math.atan2(getZ()-p.getZ(), getX()-p.getX())) + 90f;
            float yaw = Mth.approachDegrees(getYRot(),target,15f);
            setYRot(yaw);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
        }
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && !p.isSpectator()) visit(p);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void visit(ServerPlayer p) {
        var info = Spirits.ALL.get(element);
        var state = Spirits.data(p);
        String request = "quest_" + element.id();
        var material = info.request().get();
        String need = "请手持" + info.amount() + "个" + material.getDescription().getString() + "，再来找我。";
        var held = p.getMainHandItem();
        if (state.getBoolean(element.id())) {
            say(p, "greet", "你身上有我熟悉的气息。", "晶石已与你共鸣，这份力量会一直陪着你。");
        } else if (!state.getBoolean(request)) {
            state.putBoolean(request, true);
            say(p, "greet", info.greeting(), need, "如果我已离开，找到下一位" + element.cn() + "之灵也能交付。");
        } else if (!held.is(material) || held.getCount() < info.amount() || held.hasCustomHoverName() || held.isEnchanted()) {
            say(p, "greet", need, "请带没有附魔或改名的普通材料。");
        } else {
            ItemStack prize = new ItemStack(info.crystal().get());
            boolean swap = !p.getAbilities().instabuild && held.getCount() == info.amount();
            if (!swap && p.getInventory().getFreeSlot() < 0) {
                say(p, "greet", "先在背包里腾出一格吧，晶石暂时由我保管。");
                return;
            }
            if (swap) p.setItemInHand(InteractionHand.MAIN_HAND, prize);
            else {
                if (!p.getAbilities().instabuild) held.shrink(info.amount());
                p.getInventory().add(prize);
            }
            state.remove(request);
            say(p, "offer", "谢谢你，旅人。收下我的晶石吧。", "手持晶石右键吸收，就能永久提升回魔和" + element.cn() + "系伤害。");
        }
    }

    private void say(ServerPlayer p, String gesture, String... lines) {
        if (p.isUnderWater()) p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,600,0,false,false,true));
        triggerAnim("spirit",gesture);
        String name = getName().getString();
        var script = new DialogueScript(ResourceLocation.parse("tnc:spirits/" + element.id()),null,
                element == Element.WATER ? "blue" : "gold",List.of(),null,List.of(),List.of(),
                Arrays.stream(lines).map(text -> new DialogueScript.Line(name,text)).toList());
        DialogueNetwork.openFor(p,script,getUUID());
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String key = "animation." + element.id() + "_spirit.";
        var idle = RawAnimation.begin().thenLoop(key+"idle");
        controllers.add(new AnimationController<NaturalSpirit>(this,"spirit",3,s -> s.setAndContinue(idle))
                .triggerableAnim("greet",RawAnimation.begin().thenPlay(key+"greet"))
                .triggerableAnim("offer",RawAnimation.begin().thenPlay(key+"offer")));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
