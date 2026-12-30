package com.tnc.tnc.equipment;

import com.tnc.tnc.adventure.AdventureGameTests;
import com.tnc.tnc.equipment.WarriorRaiment.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.entity.EquipmentSlot.CHEST;

@GameTestHolder("tncwarriorwaves") @PrefixGameTestTemplate(false)
public final class WarriorRaimentGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void weaponLinksAreConditional(GameTestHelper h) {
        var p=AdventureGameTests.player(h);
        var victim=AdventureGameTests.player(h);
        p.setPos(5,4,1);victim.setPos(5,4,11);
        for (School school:new School[]{School.GOOSE,School.SUN,School.ABYSS,School.ECLIPSE}) {
            var set=new Pattern(school,5);
            p.setItemSlot(CHEST,WarriorRaiment.stack(set,false));
            p.setItemSlot(EquipmentSlot.HEAD,WarriorRaiment.hatStack(set));
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
            p.setHealth(school==School.ECLIPSE?5:20);victim.setHealth(school==School.SUN?4:20);
            var hit=new net.minecraftforge.event.entity.living.LivingHurtEvent(victim,p.damageSources().playerAttack(p),10);
            WarriorRaimentCombat.hurt(hit);
            h.assertTrue(Math.abs(hit.getAmount()-10-school.power(5)*.1)<.001,"weapon link "+school.name());
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));
            hit.setAmount(10);WarriorRaimentCombat.hurt(hit);
            h.assertTrue(hit.getAmount()==10,"weapon swap disables link");
        }
        h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=40)
    public static void sevenElementWeaponHits(GameTestHelper h) {
        var p=AdventureGameTests.player(h);
        var victim=AdventureGameTests.player(h);
        for (var set:WarriorRaiment.PATTERNS) {
            p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
            var element=set.school().element;
            if (element==null) continue;
            h.assertTrue(ElementalAccessoryRegistration.item("relic_"+element.id()+"_heart")!=null,"heart registered");
            p.setItemSlot(CHEST,WarriorRaiment.stack(set,false));
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
            var hit=new LivingHurtEvent(victim,p.damageSources().playerAttack(p),10);
            WarriorRaimentCombat.hurt(hit);
            h.assertTrue(hit.getAmount()==10,"coat alone cannot infuse");
            var pair=WarriorRaiment.hatStack(set);
            p.setItemSlot(EquipmentSlot.HEAD,pair);
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
            WarriorRaimentCombat.hurt(hit);
            h.assertTrue(Math.abs(hit.getAmount()-10*(1+set.tier()*0.04))<.001,"tiered elemental bonus "+element+" T"+set.tier());
            var spell=new LivingHurtEvent(victim,new ElementalAccessoryRules.Typed(hit.getSource(),element),10);
            WarriorRaimentCombat.hurt(spell);
            h.assertTrue(spell.getAmount()==10,"no reinfusion of spells");
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.BOW));
            var arrow=new Arrow(h.getLevel(),p);
            var ranged=new LivingHurtEvent(victim,p.damageSources().arrow(arrow,p),10);
            WarriorRaimentCombat.hurt(ranged);
            h.assertTrue(ranged.getAmount()==10,"no bonus for arrow fired before equipping");
            WarriorRaimentCombat.draw(new EntityJoinLevelEvent(arrow,h.getLevel()));
            WarriorRaimentCombat.hurt(ranged);
            h.assertTrue(Math.abs(ranged.getAmount()-10*(1+set.tier()*0.04))<.001,"tiered ranged bonus "+element+" T"+set.tier());
            var mixed=WarriorRaiment.hatStack(new Pattern(set.school()==School.FIRE?School.WATER:School.FIRE,5));
            p.setItemSlot(EquipmentSlot.HEAD,mixed);
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.BOW));
            ranged.setAmount(10); WarriorRaimentCombat.hurt(ranged);
            h.assertTrue(ranged.getAmount()==10,"mixed hats disable arrow bonus");
            arrow.discard();
        }
        h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void headAndChestSetUsesRealSlots(GameTestHelper h) {
        var p=AdventureGameTests.player(h);
        var coat=new Pattern(School.JADE,5);
        var hat=new Pattern(School.JADE,3);
        p.setItemSlot(CHEST,WarriorRaiment.coatStack(coat));
        p.setItemSlot(EquipmentSlot.HEAD,WarriorRaiment.hatStack(hat));
        h.assertTrue(p.getItemBySlot(CHEST).getItem() instanceof WarriorRaiment.Coat,"coat uses chest slot");
        h.assertTrue(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof WarriorRaiment.Hat,"hat uses head slot");
        h.assertTrue(p.getItemBySlot(EquipmentSlot.FEET).isEmpty(),"feet remain available for accessories");
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
        double speed=p.getAttributeValue(Attributes.ATTACK_SPEED);
        WarriorRaimentCombat.refreshSet(p);
        double linkedSpeed=p.getAttributeValue(Attributes.ATTACK_SPEED);
        WarriorRaimentCombat.refreshSet(p);
        h.assertTrue(linkedSpeed>speed && linkedSpeed==p.getAttributeValue(Attributes.ATTACK_SPEED),"set passive applied once");
        h.assertTrue(WarriorRaimentCombat.linked(p).equals(hat),"weapon link uses lower matching hat tier");
        p.setItemSlot(EquipmentSlot.HEAD,WarriorRaiment.hatStack(new Pattern(School.EMBER,5)));
        WarriorRaimentCombat.refreshSet(p);
        h.assertTrue(speed==p.getAttributeValue(Attributes.ATTACK_SPEED),"passive removed on mismatch");
        h.assertTrue(WarriorRaimentCombat.linked(p)==null,"mixed hat disables set link");
        h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void bossPityAndNativeArmor(GameTestHelper h) {
        var data=new CompoundTag();
        for (int i=0;i<4;i++) h.assertTrue(!WarriorRaimentDrops.roll(data,"hat",1),"four misses");
        h.assertTrue(WarriorRaimentDrops.roll(data,"hat",1),"fifth hat guarantee");
        h.assertTrue(!data.contains("hat"),"hat pity resets");
        var p=AdventureGameTests.player(h);
        for (var d:WarriorRaiment.PATTERNS) {
            var coat=WarriorRaiment.coatStack(d);
            var hat=WarriorRaiment.hatStack(d);
            h.assertTrue(coat.canEquip(CHEST,p) && hat.canEquip(EquipmentSlot.HEAD,p),"real armor slots");
            h.assertTrue(!hat.canEquip(EquipmentSlot.FEET,p),"hat cannot occupy feet");
            h.assertTrue(coat.getAttributeModifiers(CHEST).get(Attributes.ARMOR).stream()
                    .mapToDouble(m->m.getAmount()).sum()==d.armor(),"native chest armor");
        }
        h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void oldBootsOnlyConvertOnce(GameTestHelper h) {
        var p=AdventureGameTests.player(h);
        var d=new Pattern(School.SUN,3);
        var old=WarriorRaiment.stack(d,true);
        old.setHoverName(Component.literal("legacy"));
        var coat=WarriorRaiment.coatStack(d);
        coat.getOrCreateTag().put("TncFittedBoots",old.save(new CompoundTag()));
        p.setItemSlot(CHEST,coat);
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
        h.assertTrue(WarriorRaimentCombat.linked(p)==null,"old socket no longer activates a set");
        p.setItemSlot(CHEST,ItemStack.EMPTY);
        p.setItemInHand(MAIN_HAND,coat);
        p.setShiftKeyDown(true);
        coat.use(p.level(),p,MAIN_HAND);
        h.assertTrue(WarriorRaiment.fitted(coat)==null,"old boots were detached");
        p.setShiftKeyDown(false);
        for(int i=0;i<36;i++) if(p.getInventory().getItem(i).getItem() instanceof Boots) {
            var saved=p.getInventory().removeItemNoUpdate(i);
            p.setItemInHand(MAIN_HAND,saved);
            saved.use(p.level(),p,MAIN_HAND);
            var hat=p.getMainHandItem();
            h.assertTrue(d.equals(WarriorRaiment.wornHat(hat)) && hat.getHoverName().getString().equals("legacy"),"conversion retains pattern and name");
            h.succeed();return;
        }
        h.fail("lost legacy boots");
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void rightClickEquipsBothPieces(GameTestHelper h) {
        var p=AdventureGameTests.player(h);
        var d=new Pattern(School.DUELIST,2);
        for(var piece:java.util.List.of(WarriorRaiment.coatStack(d),WarriorRaiment.hatStack(d))) {
            p.setItemInHand(MAIN_HAND,piece);
            var result=piece.use(p.level(),p,MAIN_HAND);
            h.assertTrue(result.getResult().consumesAction(),"equip by right-click");
            p.setItemInHand(MAIN_HAND,result.getObject());
        }
        h.assertTrue(p.getItemBySlot(CHEST).getItem() instanceof Coat &&
            d.equals(WarriorRaiment.wornHat(p.getItemBySlot(EquipmentSlot.HEAD))),"both pieces equipped");
        h.assertTrue(p.getItemBySlot(EquipmentSlot.LEGS).isEmpty() && p.getItemBySlot(EquipmentSlot.FEET).isEmpty(),"lower slots untouched");
        h.succeed();
    }
}
