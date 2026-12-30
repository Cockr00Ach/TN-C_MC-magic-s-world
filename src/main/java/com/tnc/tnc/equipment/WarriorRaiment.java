package com.tnc.tnc.equipment;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.warrior.WarriorWaveStyle;
import static com.tnc.tnc.warrior.WarriorWaveStyle.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import java.util.*;
import java.util.function.Consumer;

/** Warrior raiment uses the real head and chest slots. Old fitted boots remain readable for save compatibility. */
@Mod.EventBusSubscriber(modid = TNMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WarriorRaiment {
    private static final String SOCKET = "TncFittedBoots";
    private static final UUID HEAD_BONUS = UUID.fromString("04cb275d-d03d-455e-a28c-cefd3c2dbc19");
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public enum School {
        JADE("青衿短打","踏草履","踏风","剑、刀、枪、镰、弓","疾跑或腾空时增伤", SWORD,SABRE,SPEAR,SCYTHE,BOW),
        EMBER("赤缨铁衣","镇石靴","铁壁","重剑、偃月刀、锤、戟、刀","持械时受到生物攻击减伤", GREAT,GUANDAO,HAMMER,HALBERD,SABRE),
        GOOSE("雁翎札甲","逐雁靴","穿云","弓、枪、戟、剑、锤、重剑","敌人生命高于七成时增伤", BOW,SPEAR,HALBERD,SWORD,HAMMER,GREAT),
        TIDE("玄鳞战袍","渡云靴","回潮","镰、刀、枪、偃月刀、弓","命中活物回血，冷却 5 秒", SCYTHE,SABRE,SPEAR,GUANDAO,BOW),
        SUN("白帝明光铠","定岳战靴","断岳","重剑、锤、戟、偃月刀、剑、镰","敌人生命低于四成时增伤", GREAT,HAMMER,HALBERD,GUANDAO,SWORD,SCYTHE),
        FROST("霜牙猎衣","冰脊猎靴","凝霜","刀、枪、镰、弓","命中施加缓慢 II，持续 2 秒，冷却 6 秒",SABRE,SPEAR,SCYTHE,BOW),
        ABYSS("渊海龙衣","惊涛长靴","潮汐","剑、枪、戟、弓","相距至少六格时增伤",SWORD,SPEAR,HALBERD,BOW),
        FORGE("焚狱重铠","熔心铁履","熔锋","重剑、锤、偃月刀、戟","三格内命中增伤",GREAT,HAMMER,GUANDAO,HALBERD),
        ECLIPSE("蚀月冥衣","断誓影靴","背水","剑、刀、重剑、镰","自身生命低于一半时增伤",SWORD,SABRE,GREAT,SCYTHE),
        IRONHEART("玄铁卫甲","沉铁战靴","铁壁","重剑、锤、戟、偃月刀","四格内命中增伤",GREAT,HAMMER,HALBERD,GUANDAO),
        RANGER("赤羽轻铠","猎风短靴","迅猎","弓、枪、剑、刀","敌人生命高于七成时增伤",BOW,SPEAR,SWORD,SABRE),
        DUELIST("流云武服","踏月战靴","迅斩","剑、刀、镰、重剑","疾跑或腾空时增伤",SWORD,SABRE,SCYTHE,GREAT),
        FIRE("烬羽焚天铠","踏焰战靴","焚天",Element.FIRE),
        WATER("沧溟流华袍","分潮履","沧溟",Element.WATER),
        LIGHTNING("紫霆破军甲","惊雷战靴","破军",Element.LIGHTNING),
        WIND("青鸾乘风衣","凌空翎靴","乘风",Element.WIND),
        EARTH("玄岳镇山铠","磐岩重靴","镇山",Element.EARTH),
        LIGHT("日轮天曜甲","逐日金靴","天曜",Element.LIGHT),
        DARK("夜魇残月袍","遁影靴","残月",Element.DARK);

        public final String coat, boots, art, weapons, trigger;
        private final Set<WarriorWaveStyle> styles;
        public final Element element;
        School(String coat,String boots,String art,Element element) {
            this.coat=coat; this.boots=boots; this.art=art; this.element=element;
            weapons="全部战士兵器";
            styles=EnumSet.allOf(WarriorWaveStyle.class);
            trigger="命中附加"+element.cn()+"元素伤害";
        }
        School(String coat,String boots,String art,String weapons,String trigger,WarriorWaveStyle... styles) {
            this.coat=coat; this.boots=boots; this.art=art; this.weapons=weapons; this.trigger=trigger;
            this.styles=Set.of(styles); this.element=null;
        }
        public boolean accepts(WarriorWaveStyle style) { return style!=null && styles.contains(style); }
        public String key() { return name().toLowerCase(Locale.ROOT); }
        public String hatName() { return switch(this) {
            case JADE -> "青衿束发冠";
            case EMBER -> "赤缨兜鍪";
            case GOOSE -> "雁翎游猎盔";
            case TIDE -> "玄鳞覆额";
            case SUN -> "白帝通天冠";
            case FROST -> "霜牙兽首";
            case ABYSS -> "渊海龙冠";
            case FORGE -> "焚狱角盔";
            case ECLIPSE -> "蚀月鬼面";
            case IRONHEART -> "玄铁虎卫盔";
            case RANGER -> "赤羽猎帽";
            case DUELIST -> "流云斗笠";
            case FIRE -> "烬羽凤冠";
            case WATER -> "沧溟潮冠";
            case LIGHTNING -> "紫霆雷冕";
            case WIND -> "青鸾翎冠";
            case EARTH -> "玄岳山盔";
            case LIGHT -> "日轮金冕";
            case DARK -> "夜魇月冠";
        }; }
        public int dropTier() { return switch(this) {
            case FROST -> 4; case ABYSS,FORGE,ECLIPSE -> 5; default -> 0;
        }; }
        public int power(int tier) { return switch(this) {
            case JADE -> 4+2*tier; case EMBER -> 3+tier; case GOOSE -> 5+3*tier;
            case TIDE -> 1+tier; case SUN -> 6+3*tier;
            case FROST -> 0; case ABYSS -> 17; case FORGE -> 14; case ECLIPSE -> 23;
            case IRONHEART -> 3+tier; case RANGER -> 3+2*tier; case DUELIST -> 4+2*tier;
            case FIRE,WATER,LIGHTNING,WIND,EARTH,LIGHT,DARK -> 20;
        }; }
        public String link(int tier) {
            return this==FROST?trigger:trigger + (this==TIDE?" · "+power(tier)*.5+" 生命":" "+power(tier)+"%");
        }
        public String passive(int t) { return switch(this) {
            case JADE,ECLIPSE -> "攻速 +"+(1+t)+"%"; case EMBER,FORGE -> "护甲 +"+(1+t/3);
            case GOOSE,ABYSS -> "移速 +"+(1+t)+"%"; case TIDE,FROST -> "生命上限 +"+(1+t);
            case SUN -> "攻击伤害 +"+(1+t)+"%";
            case IRONHEART,RANGER,DUELIST -> link(t);
            case FIRE,WATER,LIGHTNING,WIND,EARTH,LIGHT,DARK -> link(t);
        }; }
    }
    public record Pattern(School school,int tier) {
        public String id(boolean boot) { return "warrior_"+school.key()+(boot?"_boots_":"_coat_")+tier; }
        public String hatId() { return "warrior_"+school.key()+"_hat_"+tier; }
        public int armor() { return 4+2*tier+((school==School.EMBER || school==School.SUN || school==School.FORGE)?2:0); }
        public int toughness() { return tier-1; }
        String benefit() { return switch(school) {
            case JADE, TIDE,ECLIPSE,RANGER,WATER,WIND -> "移速 +"+(tier+2)+"%";
            case EMBER,FROST,EARTH -> "抗击退 +"+(5+2*tier)+"%";
            case GOOSE,ABYSS,DUELIST,FIRE,LIGHTNING,DARK -> "攻速 +"+tier+"%";
            case SUN,FORGE,IRONHEART,LIGHT -> "护甲韧性 +"+(tier*.5);
        }; }
        Rarity rarity() { return switch (tier) {
            case 1 -> Rarity.COMMON; case 2 -> Rarity.UNCOMMON; case 3 -> Rarity.RARE;
            default -> Rarity.EPIC;
        }; }
        void describe(List<Component> text,int effective,boolean hat) {
            if(school.dropTier()>0) text.add(Component.literal("首领限定 · "+WarriorRaimentDrops.source(school,hat)+" · 25% / 第五次保底").withStyle(ChatFormatting.LIGHT_PURPLE));
            int t=effective==0?tier:effective;
            text.add(Component.literal((effective==0?"同系列两件 · ":"两件已激活 T"+t+" · ")+school.art+" · "+school.passive(t))
                .withStyle(effective==0?ChatFormatting.GRAY:ChatFormatting.GREEN));
            if (school.element!=null) {
                text.add(hint("战士兵器通用 · 近战、剑气与弓箭命中生效"));
                text.add(hint("附伤单独计算同系增伤、穿透与抗性"));
                if(effective==0) text.add(hint("需同时穿戴"+school.coat+"与同系列战帽"));
                return;
            }
            text.add(Component.literal("相合兵器 · "+school.weapons).withStyle(ChatFormatting.GOLD));
            if(!school.passive(t).equals(school.link(t))) text.add(Component.literal(school.link(t)).withStyle(ChatFormatting.AQUA));
            if(effective==0)text.add(hint("衣甲与战帽同系列即可成套，效果按较低阶计算"));
        }
    }
    public static final List<Pattern> PATTERNS = Arrays.stream(School.values())
            .flatMap(s -> java.util.stream.IntStream.rangeClosed(1,5)
                    .filter(t -> s.element!=null ? t==5 : s.dropTier()==0 || t==s.dropTier()).mapToObj(t -> new Pattern(s,t))).toList();
    public static int paired(Pattern body,Pattern companion) {
        return body!=null && companion!=null && body.school==companion.school ? Math.min(body.tier,companion.tier) : 0;
    }

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.ITEM, helper -> {
            for (var d : PATTERNS) {
                Item coat = new Coat(d), hat = new Hat(d), legacyBoot = new Boots(d);
                ITEMS.put(d.id(false),coat); ITEMS.put(d.hatId(),hat); ITEMS.put(d.id(true),legacyBoot);
                helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID,d.id(false)),coat);
                helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID,d.hatId()),hat);
                // Kept registered so existing worlds and fitted coat NBT remain loadable.
                helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID,d.id(true)),legacyBoot);
            }
        });
    }
    @SubscribeEvent public static void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey().equals(TNMod.TNC_TAB.getKey()))
            PATTERNS.forEach(d -> { e.accept(ITEMS.get(d.id(false))); e.accept(ITEMS.get(d.hatId())); });
    }
    static ItemStack stack(Pattern d, boolean boots) { return new ItemStack(ITEMS.get(d.id(boots))); }
    public static ItemStack coatStack(Pattern d) { return new ItemStack(ITEMS.get(d.id(false))); }
    public static ItemStack hatStack(Pattern d) { return new ItemStack(ITEMS.get(d.hatId())); }

    public static Pattern wornHat(ItemStack head) {
        return head.getItem() instanceof Hat h ? h.pattern : null;
    }

    // Only resolve registered boots. Never deserialize arbitrary contents in a render or attribute query.
    public static Pattern fitted(ItemStack coat) {
        var saved = coat.getTagElement(SOCKET);
        if (saved == null || saved.getByte("Count") != 1) return null;
        String id = saved.getString("id");
        if (!id.startsWith("tnc:")) return null;
        return ITEMS.get(id.substring(4)) instanceof Boots b ? b.pattern : null;
    }
    private static ItemStack remove(ItemStack coat) {
        if (fitted(coat)==null) return ItemStack.EMPTY;
        var pair = ItemStack.of(coat.getTagElement(SOCKET).copy());
        coat.removeTagKey(SOCKET);
        return pair;
    }
    private static Component hint(String text) { return Component.literal(text).withStyle(ChatFormatting.GRAY); }
    private static void message(Player p,String text) {
        if (!p.level().isClientSide) p.displayClientMessage(Component.literal(text), true);
    }
    /** Legacy IDs can be redeemed one for one. No newly socketed gear or duplicate set benefits. */
    public static final class Boots extends Item {
        final Pattern pattern;
        Boots(Pattern d) { super(new Properties().stacksTo(1).rarity(d.rarity())); pattern=d; }
        @Override public Component getName(ItemStack stack) { return Component.literal(pattern.school.boots+" · 旧制"); }
        @Override public void appendHoverText(ItemStack s, Level l, List<Component> text, TooltipFlag flag) {
            text.add(hint("手持右键，改制为 T"+pattern.tier+" "+pattern.school.hatName()));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            var held=p.getItemInHand(hand);
            if (p.isSpectator() || held.getCount()!=1) return InteractionResultHolder.fail(held);
            if (!level.isClientSide) {
                var hat=hatStack(pattern);
                if(held.hasTag()) hat.setTag(held.getTag().copy());
                p.setItemInHand(hand,hat);
                message(p,"已改制为"+pattern.school.hatName());
            }
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),level.isClientSide);
        }
    }

    /** New head-slot piece. It replaces the old fitted boot as the second set item. */
    public static final class Hat extends ArmorItem {
        public final Pattern pattern;
        Hat(Pattern d) { super(new Material(d),Type.HELMET,new Properties().rarity(d.rarity())); pattern=d; }
        @Override public Component getName(ItemStack stack) { return Component.literal(pattern.school.hatName()); }
        @Override public String getArmorTexture(ItemStack s,Entity entity,EquipmentSlot slot,String layer) {
            return "tnc:textures/models/armor/"+pattern.id(false)+".png";
        }
        @Override public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
            consumer.accept(new com.tnc.tnc.equipment.client.GearModels.Extension());
        }
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> text,TooltipFlag f) {
            text.add(Component.literal("T"+pattern.tier+" 战士战帽 · 头部栏").withStyle(ChatFormatting.GOLD));
            text.add(hint(pattern.benefit()+" · 配套衣甲 "+pattern.school.coat));
            pattern.describe(text,0,true);
        }

        @Override public Multimap<Attribute,AttributeModifier> getAttributeModifiers(EquipmentSlot slot,ItemStack stack) {
            var base=super.getAttributeModifiers(slot,stack);
            if(slot!=EquipmentSlot.HEAD)return base;
            var result=ImmutableMultimap.<Attribute,AttributeModifier>builder().putAll(base);
            switch(pattern.school) {
                case JADE,TIDE,ECLIPSE,RANGER,WATER,WIND -> result.put(Attributes.MOVEMENT_SPEED,bonus((pattern.tier+2)*.01,true));
                case EMBER,FROST,EARTH -> result.put(Attributes.KNOCKBACK_RESISTANCE,bonus((5+2*pattern.tier)*.01,false));
                case GOOSE,ABYSS,DUELIST,FIRE,LIGHTNING,DARK -> result.put(Attributes.ATTACK_SPEED,bonus(pattern.tier*.01,true));
                case SUN,FORGE,IRONHEART,LIGHT -> result.put(Attributes.ARMOR_TOUGHNESS,bonus(pattern.tier*.5,false));
            }
            return result.build();
        }
        private static AttributeModifier bonus(double value,boolean scale) {
            return new AttributeModifier(HEAD_BONUS,"Warrior headgear",value,scale
                    ? AttributeModifier.Operation.MULTIPLY_BASE : AttributeModifier.Operation.ADDITION);
        }
    }

    public static final class Coat extends ArmorItem {
        public final Pattern pattern;
        Coat(Pattern d) { super(new Material(d),Type.CHESTPLATE,new Properties().rarity(d.rarity())); pattern=d; }
        @Override public Component getName(ItemStack stack) { return Component.literal(pattern.school.coat); }
        @Override public String getArmorTexture(ItemStack s,Entity entity,EquipmentSlot slot,String layer) {
            return "tnc:textures/models/armor/"+pattern.id(false)+".png";
        }
        @Override public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
            consumer.accept(new com.tnc.tnc.equipment.client.GearModels.Extension());
        }
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> text,TooltipFlag f) {
            var boot=fitted(s);
            text.add(Component.literal("T"+pattern.tier+" 战士衣甲 · 全身栏").withStyle(ChatFormatting.GOLD));
            text.add(hint("配套战帽 · "+pattern.school.hatName()));
            pattern.describe(text,0,false);
            if (boot!=null) text.add(hint("手持衣甲潜行右键拆下旧靴，再手持旧靴右键改制为战帽"));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
            var held=p.getItemInHand(hand);
            if (p.isSpectator()) return InteractionResultHolder.fail(held);
            if (p.isShiftKeyDown() && fitted(held)!=null) {
                if (p.getInventory().getFreeSlot()<0) {
                    message(p,"请先留出一个背包空格。");
                    return InteractionResultHolder.fail(held);
                }
                if (!level.isClientSide) {
                    p.getInventory().placeItemBackInInventory(remove(held));
                    message(p,"已卸下战靴。");
                }
                return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
            }
            // New warrior raiment occupies only the real chest slot. Existing leggings and boots are allowed.
            return super.use(level,p,hand);
        }
        // The grid repair recipe looks at only one input and drops all NBT. Use the anvil.
        @Override public boolean isRepairable(ItemStack s) { return false; }
        @Override public boolean isValidRepairItem(ItemStack s,ItemStack ingredient) {
            return fitted(ingredient)==null && super.isValidRepairItem(s,ingredient);
        }
        @Override public <T extends LivingEntity> int damageItem(ItemStack s,int amount,T owner,Consumer<T> broken) {
            // Vanilla rolls Unbreaking after this callback. Rescue boots before a potentially lethal hit.
            if (owner instanceof Player p && !p.level().isClientSide && amount>0 &&
                    amount>=s.getMaxDamage()-s.getDamageValue() && fitted(s)!=null) {
                p.getInventory().placeItemBackInInventory(remove(s));
                message(p,"衣甲濒临破损，已卸下战靴。");
            }
            return amount;
        }
    }

    private record Material(Pattern pattern) implements ArmorMaterial {
        public int getDurabilityForType(ArmorItem.Type type) { return switch(pattern.tier) {
            case 1 -> 480; case 2 -> 900; case 3 -> 1500; case 4 -> 2300; default -> 3600;
        }; }
        public int getDefenseForType(ArmorItem.Type type) {
            return type==ArmorItem.Type.HELMET ? Math.max(1,pattern.armor()/3) : pattern.armor();
        }
        public int getEnchantmentValue() { return 10+2*pattern.tier; }
        public SoundEvent getEquipSound() { return pattern.tier==1?SoundEvents.ARMOR_EQUIP_LEATHER:SoundEvents.ARMOR_EQUIP_IRON; }
        public Ingredient getRepairIngredient() { return Ingredient.of(pattern.tier==1?Items.LEATHER:Items.IRON_INGOT); }
        public String getName() { return "tnc:"+pattern.id(false); }
        public float getToughness() { return pattern.toughness(); }
        public float getKnockbackResistance() { return 0; }
    }
}
