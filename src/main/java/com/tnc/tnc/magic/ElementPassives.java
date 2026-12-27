package com.tnc.tnc.magic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.damagesource.DamageSource;
import com.tnc.tnc.travel.TravelStaff;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;

/** Permanent learning history counts, regardless of which spells are currently bound. */
public final class ElementPassives {
    private ElementPassives() {}
    private static final ResourceLocation[] EARTH=thirdTier(Element.EARTH);
    private static final ResourceLocation[] LIGHTNING=thirdTier(Element.LIGHTNING);
    private static final ResourceLocation[] WATER=thirdTier(Element.WATER);
    private static final ResourceLocation[] WIND=thirdTier(Element.WIND);
    private static final ResourceLocation[] FIRE=thirdTier(Element.FIRE);
    private static final ResourceLocation[] DARK=thirdTier(Element.DARK);
    private static ResourceLocation[] thirdTier(Element element) {
        return SpellCatalog.all().stream().filter(e->e.element()==element && e.tier()==3 && !e.independent())
            .map(SpellCatalog.Entry::id).toArray(ResourceLocation[]::new);
    }
    public static boolean unlocked(MagicStoneData data,Element element) {
        if(data==null || (element!=Element.EARTH && element!=Element.LIGHTNING && element!=Element.DARK && element!=Element.FIRE && element!=Element.WIND && element!=Element.WATER))return false;
        for(var id:element==Element.EARTH?EARTH:element==Element.WATER?WATER:element==Element.WIND?WIND:element==Element.FIRE?FIRE:element==Element.DARK?DARK:LIGHTNING)
            if(data.hasPreviouslyLearned(id))return true;
        return false;
    }
    static boolean qualifies(MagicStoneData data,Element element,Element wand) {
        return wand==element && unlocked(data,element);
    }
    private static Element wand(ServerPlayer player) {
        var stack=player.getMainHandItem();
        if (TravelStaff.of(stack) == null && !com.tnc.tnc.magic.compat.SpellEngineBridge.WAND.equals(
                net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem())))
            stack=player.getOffhandItem();
        var staff=TravelStaff.of(stack);
        return staff==null?null:staff.travelElement();
    }
    public static boolean owns(ServerPlayer player,Element element) {
        return !(player instanceof FakePlayer) && qualifies(MagicStone.get(player).orElse(null),element,wand(player));
    }
    private static final String CAST="TncCastPassive";
    public static void stamp(Entity spell,LivingEntity caster,Element element) {
        spell.getPersistentData().putBoolean(CAST,caster instanceof ServerPlayer p && owns(p,element));
    }
    public static boolean stamped(Entity spell){return spell.getPersistentData().getBoolean(CAST);}
    public static void inherit(Entity child,Entity parent){
        stamp(child,parent.getPersistentData().getBoolean(CAST));
    }
    static void stamp(Entity spell,boolean enabled) {
        spell.getPersistentData().putBoolean(CAST,enabled);
    }
    public static boolean allowed(ServerPlayer p,DamageSource src,Element element){
        if(src instanceof CastDamage hit)return hit.enabled;
        Entity direct=src.getDirectEntity();
        if(direct!=null && direct!=p && direct.getPersistentData().contains(CAST))
            return direct.getPersistentData().getBoolean(CAST);
        return owns(p,element);
    }
    // Deferred effects keep the original damage type and attribution.
    public static final class CastDamage extends DamageSource {
        final boolean enabled;
        public CastDamage(DamageSource src,boolean enabled){
            super(src.typeHolder(),src.getDirectEntity(),src.getEntity());
            this.enabled=enabled;
        }
    }
    public static DamageSource delayed(DamageSource src,Entity spell) {
        return new CastDamage(src,spell.getPersistentData().getBoolean(CAST));
    }
    public static String hint(MagicStoneData data,Element element) {
        if(element!=Element.EARTH && element!=Element.LIGHTNING && element!=Element.DARK && element!=Element.FIRE && element!=Element.WIND && element!=Element.WATER)return "";
        String name=element==Element.WATER?"湿润 · 6 秒内敌人输出降低 10%，每 100 当前魔力额外降低 1%，上限 30%":element==Element.WIND?"岚眼 · 命中有 12% 概率凝聚风球，异元素引爆后聚怪并使异元素伤害提高 30%":element==Element.FIRE?"焚身 · 持续灼伤":element==Element.EARTH?"岩铠杖击 · 山魂续盾":element==Element.DARK?"斩魂 · 生命上限 5% + 当前魔力 1%":"滞电 · 近距传导";
        return unlocked(data,element)?"\n§a被动已解锁 · "+name+"\n§7使用"+element.cn()+"系法杖释放同系法术时生效":
            "\n§6被动未解锁 · "+name+"\n§7学习任意一个"+element.cn()+"系 T3 法术，并用同系法杖施放";
    }
}
