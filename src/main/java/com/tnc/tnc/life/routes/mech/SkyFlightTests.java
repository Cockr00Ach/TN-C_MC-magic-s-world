package com.tnc.tnc.life.routes.mech;
import com.tnc.tnc.life.routes.*;
import com.tnc.tnc.adventure.AdventureGameTests;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;

@GameTestHolder("tncflight") @PrefixGameTestTemplate(false)
public class SkyFlightTests {
    @GameTest(template="mirror_test_empty") public static void machChest(GameTestHelper h) throws ReflectiveOperationException {
        if(!MachIntegration.active()){h.succeed();return;}
        var player=AdventureGameTests.player(h);
        var suit=new ItemStack(RouteContent.item("mana_mech"));
        player.setItemSlot(EquipmentSlot.CHEST,suit);
        var drive=MachIntegration.drive();
        var worn=drive.getClass().getMethod("wornStack",net.minecraft.world.entity.player.Player.class);
        h.assertTrue(worn.invoke(null,player)==suit,"MACH recognizes the actual equipped chest");
        h.assertTrue(!MechCombat.activate(player,MechNetwork.Action.OVERDRIVE),"retired overdrive is disabled");
        h.assertTrue(suit.canElytraFly(player)&&suit.elytraFlightTick(player,1),"flight delegates without TN-C charge");
        player.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
        h.assertTrue(((ItemStack)worn.invoke(null,player)).isEmpty(),"equipping is required");
        h.succeed();
    }
    @GameTest(template="mirror_test_empty") public static void charge(GameTestHelper h){
        if(MachIntegration.active()){h.succeed();return;}
        var p=AdventureGameTests.player(h);
        var s=new ItemStack(RouteContent.item("mana_mech"));
        var bank=RouteChargeLedger.get(h.getLevel());
        p.setItemSlot(EquipmentSlot.CHEST,s);
        s.getOrCreateTag().putInt("ChargedMana",12000);
        h.assertTrue(!s.canElytraFly(p),"display alone cannot fly");
        bank.deposit(s,12000,500);
        h.assertTrue(s.getItem() instanceof RouteMechItem,"correct item "+s);
        h.assertTrue(SkyFlight.ready(p,s),"route ready "+bank.amount(s)+" "+p.isCreative());
        h.assertTrue(s.canElytraFly(p),"Forge hook");
        h.assertTrue(s.elytraFlightTick(p,1),"Forge tick");
        h.assertTrue(bank.amount(s)==497,"cruise consumes real charge "+bank.amount(s));
        p.startFallFlying();SkyFlight.thrust(p,true);
        h.assertTrue(SkyFlight.mode(p,s)==2&&s.elytraFlightTick(p,2)&&bank.amount(s)==488,"boost");
        p.setShiftKeyDown(true);
        h.assertTrue(SkyFlight.mode(p,s)==0&&s.elytraFlightTick(p,3)&&bank.amount(s)==487,"brake priority");
        bank.spend(s,486);
        h.assertTrue(!s.elytraFlightTick(p,4)&&bank.amount(s)==0&&p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING),"last charge grants slow fall");
        bank.deposit(s,12000,25);
        p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
        h.assertTrue(!s.canElytraFly(p),"unequip");
        h.succeed();
    }
    @GameTest(template="mirror_test_empty") public static void obstacle(GameTestHelper h){
        var p=AdventureGameTests.player(h);var at=h.absolutePos(new net.minecraft.core.BlockPos(2,14,2));
        p.setPos(Vec3.atBottomCenterOf(at));var step=new Vec3(0,0,4);
        h.assertTrue(SkyFlight.clear(p,step),"open flight path");
        h.getLevel().setBlockAndUpdate(at.south(2),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        h.assertTrue(!SkyFlight.clear(p,step),"wall stops boost");h.succeed();
    }
    @GameTest(template="mirror_test_empty") public static void steering(GameTestHelper h){
        Vec3 v=Vec3.ZERO,look=new Vec3(0,0,1);
        for(int i=0;i<120;i++)v=SkyFlight.steer(v,look,SkyFlight.BOOST);
        h.assertTrue(v.z>5.9&&v.length()<6.01,"maximum speed");
        h.assertTrue(SkyFlight.meteorActive(SkyFlight.BOOST,3.6,false),"ordinary boost reaches meteor");
        h.assertTrue(!SkyFlight.meteorActive(SkyFlight.BOOST,3.4,false)&&SkyFlight.meteorActive(SkyFlight.BOOST,3.4,true),"stable threshold");
        h.assertTrue(!SkyFlight.meteorActive(SkyFlight.BRAKE,9,true),"braking ends the effect");
        h.assertTrue(SkyFlight.hoverMotion(0,90,60).equals(Vec3.ZERO),"hover releases all drift");
        h.assertTrue(SkyFlight.hoverMotion(2|8,0,0).length()<.131,"diagonal hover is speed limited");
        h.assertTrue(SkyFlight.hoverMotion(32,0,65).y<0&&SkyFlight.hoverMotion(32,0,0).y>0,"vertical hover input");
        for(int i=0;i<5;i++)v=SkyFlight.steer(v,look,0);
        h.assertTrue(v.length()<.1,"braking");h.succeed();
    }
}
