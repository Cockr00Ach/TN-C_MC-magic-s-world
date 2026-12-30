package com.tnc.tnc.equipment;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.equipment.WarriorRaiment.*;
import com.tnc.tnc.warrior.WarriorWaveStyle;
import com.tnc.tnc.warrior.WarriorWeaponRanks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Modifies the original hit only. Never creates another hit, arrow, wound or energy award. */
@Mod.EventBusSubscriber(modid=TNMod.MODID)
public final class WarriorRaimentCombat {
    private static final String DRAW="TncRaimentDraw", READY="TncTideReady";
    private static WarriorWaveStyle style(ItemStack weapon) {
        var branch=WarriorWeaponRanks.branch(weapon);
        if (branch==null) return null;
        var id=ForgeRegistries.ITEMS.getKey(weapon.getItem());
        return WarriorWaveStyle.select(id==null?"":id.getPath(),branch.name()).style();
    }
    @SubscribeEvent public static void guide(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
        var player=event.getEntity();
        if (player==null) return;
        var item=event.getItemStack();
        if (item.getItem() instanceof Boots) return;
        if (item.getItem() instanceof Coat || item.getItem() instanceof Hat) {
            var pattern=item.getItem() instanceof Coat coat ? coat.pattern : ((Hat)item.getItem()).pattern;
            var element=pattern.school().element;
            if (element!=null) {
                String slot=item.getItem() instanceof Coat?"衣甲":"战帽";
                event.getToolTip().add(Component.literal("锻造台 · 魔·棱晶 + 任意普通 T5 "+slot+" + "+element.cn()+"元素心核").withStyle(ChatFormatting.DARK_AQUA));
            } else if (pattern.school().dropTier()==0) {
                String dye=switch(pattern.school()) {
                    case JADE -> "黄绿"; case EMBER -> "红"; case GOOSE -> "黄"; case TIDE -> "青"; case IRONHEART -> "灰"; case RANGER -> "橙"; case DUELIST -> "紫"; default -> "白";
                };
                String tip=switch(pattern.tier()) {
                    case 1 -> "锻造台 · "+dye+"色染料 + 皮革、锁链、金或铁制同部位护甲 + 皮革";
                    case 2 -> "锻造台 · 精英锋钉 + 同系前阶装备 + 铁锭";
                    case 3 -> "锻造台 · 精英锋钉 + 同系前阶装备 + 精英专材";
                    case 4 -> "锻造台 · 史诗魂钢 + 同系前阶装备 + 史诗专材";
                    default -> "锻造台 · 霸主王髓 + 同系前阶装备 + 霸主专材";
                };
                event.getToolTip().add(Component.literal(tip).withStyle(ChatFormatting.DARK_AQUA));
            }
            return;
        }
        var worn=player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(worn.getItem() instanceof Coat coat)) return;
        var companion=WarriorRaiment.wornHat(player.getItemBySlot(EquipmentSlot.HEAD));
        int tier=WarriorRaiment.paired(coat.pattern,companion);
        if (tier==0) return;
        var school=coat.pattern.school();
        if (school.accepts(style(item))) event.getToolTip().add(Component.literal(
                "衣甲联动 · "+school.art+" T"+tier+" · "+school.link(tier)).withStyle(ChatFormatting.GREEN));
    }
    private static boolean merging(ItemStack a,ItemStack b) {
        return a.getItem() instanceof Coat && b.getItem() instanceof Coat
                && (WarriorRaiment.fitted(a)!=null || WarriorRaiment.fitted(b)!=null);
    }
    @SubscribeEvent public static void anvil(net.minecraftforge.event.AnvilUpdateEvent e) {
        if (merging(e.getLeft(),e.getRight())) e.setCanceled(true);
    }
    @SubscribeEvent public static void grindstone(net.minecraftforge.event.GrindstoneEvent.OnPlaceItem e) {
        if (merging(e.getTopItem(),e.getBottomItem())) e.setCanceled(true);
    }
    private static final java.util.UUID SET_ID=java.util.UUID.fromString("a7c1679e-8b02-46da-a335-b0be47763ec1");
    @SubscribeEvent public static void changed(net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent event) {
        if(event.getEntity() instanceof ServerPlayer player && (event.getSlot()==EquipmentSlot.HEAD || event.getSlot()==EquipmentSlot.CHEST))
            refreshSet(player);
    }
    // Two-piece passives depend on both slots, even when the player carries no weapon.
    static void refreshSet(ServerPlayer player) {
        for (var attr : new Attribute[]{Attributes.ATTACK_SPEED,Attributes.ARMOR,Attributes.MOVEMENT_SPEED,
                Attributes.MAX_HEALTH,Attributes.ATTACK_DAMAGE}) {
            var instance=player.getAttribute(attr);
            if(instance!=null) instance.removeModifier(SET_ID);
        }
        if(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Coat coat) {
            int tier=WarriorRaiment.paired(coat.pattern,WarriorRaiment.wornHat(player.getItemBySlot(EquipmentSlot.HEAD)));
            if(tier>0) switch(coat.pattern.school()) {
                case JADE,ECLIPSE -> setBonus(player,Attributes.ATTACK_SPEED,(1+tier)*.01,true);
                case EMBER,FORGE -> setBonus(player,Attributes.ARMOR,1+tier/3,false);
                case GOOSE,ABYSS -> setBonus(player,Attributes.MOVEMENT_SPEED,(1+tier)*.01,true);
                case TIDE,FROST -> setBonus(player,Attributes.MAX_HEALTH,1+tier,false);
                case SUN -> setBonus(player,Attributes.ATTACK_DAMAGE,(1+tier)*.01,true);
            }
        }
        if(player.getHealth()>player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }
    private static void setBonus(ServerPlayer p, Attribute attr,double amount,boolean scale) {
        var attribute=p.getAttribute(attr);
        if(attribute!=null) attribute.addTransientModifier(new AttributeModifier(SET_ID,"Warrior two-piece set",amount,
                scale?AttributeModifier.Operation.MULTIPLY_BASE:AttributeModifier.Operation.ADDITION));
    }
    static Pattern linked(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return null;
        var stack=player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof Coat coat)) return null;
        var companion=WarriorRaiment.wornHat(player.getItemBySlot(EquipmentSlot.HEAD));
        int tier=WarriorRaiment.paired(coat.pattern,companion);
        if (tier==0) return null;
        if (!coat.pattern.school().accepts(style(player.getMainHandItem()))) return null;
        return tier==companion.tier()?companion:coat.pattern;
    }

    @SubscribeEvent public static void draw(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()
                || !(event.getEntity() instanceof AbstractArrow arrow)
                || !(arrow.getOwner() instanceof ServerPlayer player)) return;
        var link=linked(player);
        if (link!=null && WarriorWeaponRanks.branch(player.getMainHandItem())==WarriorWeaponRanks.Branch.BOW)
            arrow.getPersistentData().putString(DRAW,link.id(false));
    }
    private static Pattern attack(ServerPlayer p,DamageSource source) {
        if (source.getDirectEntity()==p && source.is(DamageTypes.PLAYER_ATTACK)) return linked(p);
        if (source.getDirectEntity() instanceof AbstractArrow arrow && source.is(DamageTypes.ARROW)) {
            var link=linked(p);
            if (link!=null && link.id(false).equals(arrow.getPersistentData().getString(DRAW))
                    && WarriorWeaponRanks.branch(p.getMainHandItem())==WarriorWeaponRanks.Branch.BOW) return link;
        }
        return null;
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        var target=event.getEntity();
        var source=event.getSource();
        if (target.level().isClientSide || event.getAmount()<=0 || target==source.getEntity()
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (target instanceof ServerPlayer defender && source.getEntity() instanceof LivingEntity
                && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            var guard=linked(defender);
            if (guard!=null && guard.school()==School.EMBER)
                event.setAmount(event.getAmount()*(1-guard.school().power(guard.tier())*.01f));
        }
        if (!(source.getEntity() instanceof ServerPlayer p)) return;
        var link=attack(p,source);
        if (link==null) return;
        if (link.school().element!=null) {
            // Keep one actual hurt call, including one armor/absorption pass, energy award and wound.
            // An already typed spell must not turn into a second weapon enchantment.
            if (ElementalAccessoryRules.infer(source)!=null || p.isAlliedTo(target)) return;
            var element=link.school().element;
            float factor=ElementalAccessoryEvents.factor(source,target,element);
            float extra=event.getAmount()*(link.school().power(link.tier())*.01f)*factor;
            event.setAmount(event.getAmount()+extra);
            return;
        }
        boolean proc=switch(link.school()) {
            case JADE -> p.isSprinting() || !p.onGround() && !p.isPassenger() && !p.isInWater();
            case GOOSE,RANGER -> target.getHealth()>target.getMaxHealth()*.7f;
            case ABYSS -> p.distanceToSqr(target)>=36;
            case FORGE -> p.distanceToSqr(target)<=9;
            case ECLIPSE -> p.getHealth()<p.getMaxHealth()*.5f;
            case SUN -> target.getHealth()<target.getMaxHealth()*.4f;
            case IRONHEART -> p.distanceToSqr(target)<=16;
            case DUELIST -> p.isSprinting() || !p.onGround() && !p.isPassenger() && !p.isInWater();
            default -> false;
        };
        if (proc) event.setAmount(event.getAmount()*(1+link.school().power(link.tier())*.01f));
    }
    private static void flash(ServerPlayer player,LivingEntity victim,Element element) {
        net.minecraft.core.particles.ParticleOptions spark=switch(element) {
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SPLASH;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case WIND -> ParticleTypes.CLOUD;
            case EARTH -> new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                    net.minecraft.world.level.block.Blocks.TUFF.defaultBlockState());
            case LIGHT -> ParticleTypes.END_ROD;
            case DARK -> ParticleTypes.REVERSE_PORTAL;
        };
        player.serverLevel().sendParticles(spark,victim.getX(),victim.getY(.55),victim.getZ(),6,
                Math.min(.45,victim.getBbWidth()*.32),.32,Math.min(.45,victim.getBbWidth()*.32),.045);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void returnTide(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getAmount()<=0 ||
                event.getEntity()==p || p.isAlliedTo(event.getEntity())
                || event.getEntity() instanceof com.tnc.tnc.warrior.TestDummyEntity
                || event.getEntity() instanceof net.minecraft.world.entity.decoration.ArmorStand) return;
        long now=p.serverLevel().getGameTime();
        var link=attack(p,event.getSource());
        if (link==null) return;
        if (link.school().element!=null) {
            if (ElementalAccessoryRules.infer(event.getSource())==null
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
                flash(p,event.getEntity(),link.school().element);
            return;
        }
        if (link.school()==School.FROST && now>=p.getPersistentData().getLong("TncFrostReady")) {
            if (event.getEntity().addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,40,1),p))
                p.getPersistentData().putLong("TncFrostReady",now+120);
        }
        if (link.school()!=School.TIDE || p.getHealth()>=p.getMaxHealth() || p.getPersistentData().getLong(READY)>now) return;
        p.getPersistentData().putLong(READY,now+100);
        p.heal(link.school().power(link.tier())*.5f);
        p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1,p.getZ(),6,.3,.4,.3,.05);
    }
}
