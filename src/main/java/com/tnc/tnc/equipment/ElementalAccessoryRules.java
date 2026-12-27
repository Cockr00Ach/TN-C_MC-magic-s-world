package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.*;
import com.tnc.tnc.magic.water.*;
import com.tnc.tnc.magic.wind.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.LivingEntity;
import java.util.List;

public final class ElementalAccessoryRules {
    public record Totals(int damage,int penetration,int resistance,float toughness,boolean immunity) {}
    static Totals totals(List<ElementalAccessoryContent.Definition> worn,Element element,boolean low) {
        int damage=0,pen=0,res=0;
        float poise=0;
        boolean ward=false;
        for(var d:worn){
            poise+=d.toughness();
            if(d.element()!=element)continue;
            damage+=d.damagePercent()*(low&&d.fate()==ElementalAccessoryContent.Fate.GAMBIT?2:1);
            pen+=d.penetrationPercent();
            res+=d.resistancePercent();
            ward|=d.immunity();
        }
        return new Totals(Math.max(-90,Math.min(250,damage)),Math.max(-50,Math.min(100,pen)),
            Math.max(-90,Math.min(80,res)),Math.max(-.75f,Math.min(.8f,poise)),ward);
    }
    static Totals totals(LivingEntity who,Element e){
        return totals(ElementalAccessoryBridge.equipped(who),e,who.getHealth()*2<=who.getMaxHealth());
    }
    // Resistance is applied by vanilla AFTER LivingHurt. Undo only the part actually pierced.
    static float multiplier(int damage,int pierce,int resistance,int vanilla){
        int used=Math.min(Math.max(0,resistance),Math.max(0,pierce));
        int remaining=Math.min(95,resistance-used+Math.max(0,-pierce));
        float factor=(1+damage*.01f)*(1-remaining*.01f);
        if(vanilla>0&&vanilla<100)factor*=1+Math.min(vanilla,Math.max(0,pierce-used))/(100f-vanilla);
        return factor;
    }
    public interface Source { Element school(); }
    public static final class Typed extends DamageSource implements Source {
        @Override public Element school(){return element;}
        final Element element;
        public Typed(DamageSource source,Element element){
            super(source.typeHolder(),source.getDirectEntity(),source.getEntity());
            this.element=element;
        }
    }
    public static Element infer(DamageSource src){
        if(src instanceof Source typed)return typed.school();
        var direct=src.getDirectEntity();
        if(direct instanceof TNWaterLanceEntity||direct instanceof TNWaterBoltEntity||direct instanceof TNWaterFieldEntity)return Element.WATER;
        if(direct instanceof TNWindBladeEntity||direct instanceof TNTornadoEntity||direct instanceof WindBallEntity
                ||direct instanceof WindVolleyEntity||direct instanceof WindWeaponEntity)return Element.WIND;
        if(direct instanceof EarthAttackEntity)return Element.EARTH;
        if(direct instanceof TNLightningStrikeEntity||direct instanceof TNThunderOrbEntity
                ||direct instanceof com.tnc.tnc.magic.thunderseal.ThunderSealEntity)return Element.LIGHTNING;
        if(direct instanceof TNNightGripEntity||direct!=null&&direct.getClass().getName().equals("com.tnc.tnc.magic.DarkFogCloudEntity"))return Element.DARK;
        if(direct instanceof com.tnc.tnc.light.TNLightBeamEntity)return Element.LIGHT;
        if(direct instanceof com.tnc.tnc.magic.fire.TNFireBoltEntity||direct instanceof com.tnc.tnc.magic.fire.TNFlameDemonField
                ||direct instanceof com.tnc.tnc.magic.fire.TNSolarJudgmentField||src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE))return Element.FIRE;
        if(src.is(DamageTypes.INDIRECT_MAGIC)&&direct!=null&&direct==src.getEntity()
                &&direct instanceof net.minecraft.server.level.ServerPlayer){
            // Pre-typed spell builds used the caster as both entities. Only recognize a known
            // synchronous emitter; a held wand or an unrelated magic hit is not evidence.
            return LegacyEmitters.lookup();
        }
        return src.typeHolder().unwrapKey().map(k->school(k.location().toString())).orElse(null);
    }
    private static final class LegacyEmitters {
        private static final StackWalker WALKER=StackWalker.getInstance();
        static Element lookup(){
            return WALKER.walk(frames->frames.limit(42).map(frame->switch(frame.getClassName()){
                case "com.tnc.tnc.light.TNLightBeamEntity" -> Element.LIGHT;
                case "com.tnc.tnc.magic.TnSpellMechanics" -> Element.WIND;
                case "com.tnc.tnc.magic.fire.TNScorch" -> Element.FIRE;
                case "com.tnc.tnc.magic.EarthAttackEntity" -> Element.EARTH;
                case "com.tnc.tnc.magic.domain.DomainService$Cast" -> Element.FIRE;
                case "com.tnc.tnc.dark.SoulPact" -> Element.DARK;
                default -> null;
            }).filter(java.util.Objects::nonNull).findFirst().orElse(null));
        }
    }
    static Element school(String id){
        return switch(id){
            case "spell_power:fire" -> Element.FIRE;
            case "spell_power:frost","spell_power:water","minecraft:freeze","minecraft:drown" -> Element.WATER;
            case "spell_power:lightning","minecraft:lightning_bolt","tnc:static_echo" -> Element.LIGHTNING;
            case "spell_power:earth" -> Element.EARTH;
            case "spell_power:air" -> Element.WIND;
            case "spell_power:healing","spell_power:light" -> Element.LIGHT;
            case "spell_power:soul","minecraft:wither" -> Element.DARK;
            default -> null;
        };
    }
    private ElementalAccessoryRules(){}
}
