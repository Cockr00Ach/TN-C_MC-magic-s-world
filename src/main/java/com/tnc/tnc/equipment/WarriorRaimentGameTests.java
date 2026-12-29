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
            var boots=WarriorRaiment.stack(set,true);
            p.setItemInHand(MAIN_HAND,boots);boots.use(p.level(),p,MAIN_HAND);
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
            var element=set.school().element;
            if (element==null) continue;
            h.assertTrue(ElementalAccessoryRegistration.item("relic_"+element.id()+"_heart")!=null,"heart registered");
            p.setItemSlot(CHEST,WarriorRaiment.stack(set,false));
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
            var hit=new LivingHurtEvent(victim,p.damageSources().playerAttack(p),10);
            WarriorRaimentCombat.hurt(hit);
            h.assertTrue(hit.getAmount()==10,"coat alone cannot infuse");
            var pair=WarriorRaiment.stack(set,true);
            p.setItemInHand(MAIN_HAND,pair); pair.use(p.level(),p,MAIN_HAND);
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));
            WarriorRaimentCombat.hurt(hit);
            h.assertTrue(Math.abs(hit.getAmount()-12)<.001,"one 20% bonus "+element);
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
            h.assertTrue(Math.abs(ranged.getAmount()-12)<.001,"ranged bonus "+element);
            var mixed=WarriorRaiment.stack(new Pattern(set.school()==School.FIRE?School.WATER:School.FIRE,5),true);
            p.setItemInHand(MAIN_HAND,mixed);mixed.use(p.level(),p,MAIN_HAND);
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.BOW));
            ranged.setAmount(10); WarriorRaimentCombat.hurt(ranged);
            h.assertTrue(ranged.getAmount()==10,"mixed boots disable arrow bonus");
            arrow.discard();
        }
        h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void exchangeAndDetach(GameTestHelper h) {
        var p=AdventureGameTests.player(h);
        var coat=new Pattern(School.JADE,5);
        var pair=new Pattern(School.JADE,3);
        var original=WarriorRaiment.stack(pair,true).setHoverName(Component.literal("kept"));
        p.setItemInHand(MAIN_HAND,original);
        original.use(p.level(),p,MAIN_HAND);
        h.assertTrue(p.getItemInHand(MAIN_HAND)==original,"no coat, no charge");
        p.setItemSlot(CHEST,WarriorRaiment.stack(coat,false));
        original.use(p.level(),p,MAIN_HAND);
        var worn=p.getItemBySlot(CHEST);
        h.assertTrue(p.getMainHandItem().isEmpty() && p.getItemBySlot(EquipmentSlot.FEET).isEmpty(),"only chest stores boots");
        h.assertTrue(worn.getAttributeModifiers(CHEST).containsKey(Attributes.ATTACK_SPEED),"paired passive");
        h.assertTrue(!worn.getAttributeModifiers(EquipmentSlot.FEET).containsKey(Attributes.ATTACK_SPEED),"no lower slot bonus");
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.DIAMOND_SWORD));
        h.assertTrue(pair.equals(WarriorRaimentCombat.linked(p)),"sword takes lower set tier");
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));
        h.assertTrue(WarriorRaimentCombat.linked(p)==null,"unarmed cannot trigger");
        var other=WarriorRaiment.stack(new Pattern(School.EMBER,5),true);
        p.setItemInHand(MAIN_HAND,other);
        other.use(p.level(),p,MAIN_HAND);
        h.assertTrue(ItemStack.matches(original,p.getMainHandItem()),"swap returns named pair with original NBT");
        var swapped=p.getItemBySlot(CHEST);
        h.assertTrue(!swapped.getAttributeModifiers(CHEST).containsKey(Attributes.ATTACK_SPEED),"mixed set loses passive");
        h.assertTrue(swapped.getAttributeModifiers(CHEST).containsKey(Attributes.KNOCKBACK_RESISTANCE),"boot still works");
        p.setItemSlot(CHEST,ItemStack.EMPTY);
        p.setItemInHand(MAIN_HAND,swapped);
        p.setShiftKeyDown(true);
        swapped.use(p.level(),p,MAIN_HAND);
        h.assertTrue(WarriorRaiment.fitted(swapped)==null && p.getInventory().countItem(other.getItem())==1,"detach returns exactly one");
        h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void bossPityAndNativeArmor(GameTestHelper h) {
        var data=new CompoundTag();
        for (int i=0;i<4;i++) h.assertTrue(!WarriorRaimentDrops.roll(data,"coat",1),"four misses");
        h.assertTrue(!WarriorRaimentDrops.roll(data,"boots",1),"independent boot roll");
        h.assertTrue(WarriorRaimentDrops.roll(data,"coat",2) && !data.contains("coat"),"fifth guarantees and resets");
        h.assertTrue(WarriorRaimentDrops.roll(data,"boots",0) && !data.contains("boots"),"early win resets");
        var p=AdventureGameTests.player(h);
        for (var d:WarriorRaiment.PATTERNS) {
            var coat=WarriorRaiment.stack(d,false);
            var pair=WarriorRaiment.stack(d,true);
            h.assertTrue(coat.canEquip(CHEST,p) && !pair.canEquip(EquipmentSlot.FEET,p),"keeps the original slots");
            h.assertTrue(coat.getAttributeModifiers(CHEST).get(Attributes.ARMOR).stream()
                    .mapToDouble(m->m.getAmount()).sum()==d.armor(),"native armor");
            p.setItemSlot(CHEST,coat);p.setItemInHand(MAIN_HAND,pair);
            pair.use(p.level(),p,MAIN_HAND);
            var copy=ItemStack.of(p.getItemBySlot(CHEST).save(new CompoundTag()));
            h.assertTrue(WarriorRaiment.fitted(copy).equals(d),"equipped boots survive serialization");
        }
        h.succeed();
    }
}
