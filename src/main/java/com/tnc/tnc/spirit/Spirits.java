package com.tnc.tnc.spirit;

import com.tnc.tnc.magic.Element;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

public final class Spirits {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"tnc");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS,"tnc");
    static final EnumMap<Element, Species> ALL = new EnumMap<>(Element.class);

    record Species(Element element, float scale, Supplier<Item> request, int amount, String greeting,
                   RegistryObject<EntityType<NaturalSpirit>> type, RegistryObject<Item> crystal) {}

    public static void register(IEventBus bus) {
        // Each scale is 3.6 * 16 divided by the rest height of the rotated geometry.
        define(Element.FIRE, 2.6267f, () -> Items.MAGMA_CREAM, 2, "这片熔海在冷却。帮我找些能留住余温的东西吧。");
        define(Element.WIND, 2.5794f, () -> Items.FEATHER, 6, "我想知道，鸟儿把风藏在了哪里。");
        define(Element.WATER, 2.7645f, () -> Items.KELP, 8, "小鱼刚刚孵化，我想为它们织一片藏身的海草林。");
        define(Element.EARTH, 2.693f, () -> Items.RAW_IRON, 6, "根须探到了空空的岩层。带些矿石回来，填补山脉的缺口吧。");
        define(Element.LIGHTNING, 3.2867f, () -> Items.COPPER_INGOT, 6, "雷光散得太快了，我想借一点铜，把它引回来。");
        define(Element.LIGHT, 2.5532f, () -> Items.SUNFLOWER, 2, "有一种花，一生都在等日出。你见过它吗？");
        define(Element.DARK, 2.7259f, () -> Items.INK_SAC, 3, "月色太亮了。给我一些墨，我想替星星描出夜幕。");
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(Spirits::attributes);
    }

    private static void define(Element element, float scale, Supplier<Item> material, int amount, String greeting) {
        String id = "natural_" + element.id() + "_spirit";
        var type = ENTITIES.register(id, () -> EntityType.Builder.<NaturalSpirit>of(
                (t,level) -> new NaturalSpirit(t,level,element), MobCategory.MISC)
                .sized(2.1f,3.8f).fireImmune().clientTrackingRange(8).build("tnc:" + id));
        RegistryObject<Item> crystal = ITEMS.register(element.id()+"_spirit_crystal", () -> new Crystal(element));
        ALL.put(element,new Species(element,scale,material,amount,greeting,type,crystal));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        ALL.values().forEach(info -> event.put(info.type.get(),Mob.createMobAttributes().build()));
    }

    static CompoundTag data(ServerPlayer player) {
        var root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        var saved = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!saved.contains("tnc:spirits")) saved.put("tnc:spirits",new CompoundTag());
        return saved.getCompound("tnc:spirits");
    }

    private static CompoundTag read(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("tnc:spirits");
    }

    public static int damageBonus(ServerPlayer player, Element school) {
        return read(player).getBoolean(school.id()) ? SpiritRules.DAMAGE : 0;
    }

    public static int regenerate(ServerPlayer player, int base) {
        if (base <= 0) return base;
        var tags = read(player);
        int count = 0;
        for (Element e : Element.values()) if (tags.getBoolean(e.id())) count++;
        if (count == 0) return base;
        long units = SpiritRules.bonus(base,count,tags.getInt("carry"));
        tags.putInt("carry",(int)(units % 100));
        return (int)Math.min(Integer.MAX_VALUE,base + units / 100);
    }

    private static final class Crystal extends Item {
        private final Element element;
        Crystal(Element element) {
            super(new Properties().stacksTo(1).fireResistant());
            this.element = element;
        }
        @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("右键吸收 · 永久生效，每系限一次").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal("魔力恢复 +" + SpiritRules.REGEN + "% · " + element.cn()
                    + "系伤害 +" + SpiritRules.DAMAGE + "%").withStyle(ChatFormatting.AQUA));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack held = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p && !p.isSpectator()) {
                var tags = data(p);
                if (tags.getBoolean(element.id())) {
                    p.displayClientMessage(Component.literal("已经吸收过该系晶石，无法重复增幅。"),true);
                    return InteractionResultHolder.fail(held);
                }
                tags.putBoolean(element.id(),true);
                if (!p.getAbilities().instabuild) held.shrink(1);
                level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1f,1.2f);
                p.sendSystemMessage(Component.literal("已吸收" + element.cn() + "系晶石。永久提升魔力恢复 "
                    + SpiritRules.REGEN + "%、" + element.cn() + "系伤害 " + SpiritRules.DAMAGE + "%。").withStyle(ChatFormatting.AQUA));
            }
            return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
        }
    }
}
