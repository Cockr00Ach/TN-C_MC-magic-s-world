package com.tnc.tnc.warrior;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.adventure.AdventureGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.*;

@GameTestHolder("tncwarriorwaves") @PrefixGameTestTemplate(false)
public final class WarriorWaveGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=48)
    public static void bladesSplitAroundCenterAndStopAtBlocks(GameTestHelper h) {
        var p=AdventureGameTests.player(h);
        var at=h.absolutePos(new BlockPos(6,4,2));
        p.setPos(at.getX()+.5,at.getY(),at.getZ()+.5);
        p.setYRot(0);p.setXRot(0);p.setNoGravity(true);p.setInvulnerable(true);
        var level=h.getLevel();
        level.addNewPlayer(p);
        TemperingData.get(p.server).enroll(p.getUUID());
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
        for(int z=0;z<=12;z++)for(int x=-4;x<=4;x++)for(int y=0;y<=3;y++)
            level.setBlock(at.offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        var dummies=new java.util.ArrayList<TestDummyEntity>();
        for(int[] lane:new int[][]{{0,2},{-2,8},{2,8}}){
            var dummy=h.spawn(WarriorEntities.TEST_DUMMY.get(),new BlockPos(6+lane[0],4,2+lane[1]));
            dummy.getPersistentData().putUUID("DummyOwner",p.getUUID());
            dummy.setPos(p.getX()+lane[0],p.getY(),p.getZ()+lane[1]);
            dummies.add(dummy);
        }
        // The positive-X wing hits this block while the center and opposite wing stay clear.
        for(int y=0;y<=3;y++)level.setBlock(at.offset(2,y,6),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
        WarriorWaves.onFinisher(p,WarriorCombos.bySlot(WarriorWeaponFamily.LONGSWORD,3),1);
        h.assertTrue(WarriorWaves.activeCount(p.getUUID())==3,"three moving blades");
        h.runAfterDelay(22,()->{
            try{
                h.assertTrue(dummies.get(0).hitCount()==1,"overlapping blades only hit once");
                h.assertTrue(dummies.get(1).hitCount()==1,"independent wing hits off-axis");
                h.assertTrue(dummies.get(2).hitCount()==0,"wall blocks other wing");
                h.assertTrue(WarriorWaves.activeCount(p.getUUID())==0,"all three paths expire");
                h.succeed();
            }finally{dummies.forEach(TestDummyEntity::discard);p.discard();}
        });
    }

    @GameTest(template="building_test_empty",timeoutTicks=45)
    public static void independentLevelTickMovesDamagesOnceAndExpires(GameTestHelper h) {
        var p=AdventureGameTests.player(h);var at=h.absolutePos(new BlockPos(5,3,3));
        p.setPos(at.getX(),at.getY(),at.getZ());p.setYRot(0);p.setXRot(0);
        p.setNoGravity(true);
        p.setInvulnerable(true); // neighbouring range tests must not knock the caster out of this isolated scenario
        for(int z=0;z<=9;z++)for(int x=-1;x<=1;x++)for(int y=0;y<=3;y++)
            h.getLevel().setBlock(p.blockPosition().offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        h.getLevel().addNewPlayer(p); // moving projectiles resolve their owner through the real entity table
        TemperingData.get(p.server).enroll(p.getUUID());
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TNMod.YUE_BRONZE_JIAN.get()));
        var target=h.spawn(WarriorEntities.TEST_DUMMY.get(),new BlockPos(5,3,6));
        target.getPersistentData().putUUID("DummyOwner",p.getUUID());
        target.setPos(p.getX(),p.getY(),p.getZ()+3);
        h.assertTrue(h.getLevel().getEntity(p.getUUID())==p,"Wave owner is registered in the real level");
        WarriorWaves.onFinisher(p,WarriorCombos.bySlot(WarriorWeaponFamily.LONGSWORD,0),1);
        h.assertTrue(WarriorWaves.activeCount(p.getUUID())==1,"Offensive finisher creates a wave");
        h.runAfterDelay(2,()->System.out.println("WAVE CHECK hits="+target.hitCount()+" active="+WarriorWaves.activeCount(p.getUUID())
                +" owner="+(h.getLevel().getEntity(p.getUUID())==p)+" visible="+p.hasLineOfSight(target)+" player="+p.position()+" target="+target.position()));
        h.runAfterDelay(18,()->{
            try {
                h.assertTrue(target.hitCount()==1,"Real level events hit exactly once; actual="+target.hitCount()+", active="+WarriorWaves.activeCount(p.getUUID()));
                h.assertTrue(WarriorWaves.activeCount(p.getUUID())==0,"Expired waves leave no server state");h.succeed();
            }finally{target.discard();p.discard();}
        });
    }

    @GameTest(template="building_test_empty",timeoutTicks=330)
    public static void thrownCrescentAddsAStackedDestructionWound(GameTestHelper h) {
        var p=AdventureGameTests.player(h);var at=h.absolutePos(new BlockPos(5,3,3));
        p.setPos(at.getX(),at.getY(),at.getZ());p.setYRot(0);p.setXRot(0);p.setNoGravity(true);p.setInvulnerable(true);
        for(int z=0;z<=10;z++)for(int x=-1;x<=1;x++)for(int y=0;y<=3;y++)
            h.getLevel().setBlock(p.blockPosition().offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        h.getLevel().addNewPlayer(p);TemperingData.get(p.server).enroll(p.getUUID());
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TNMod.YUE_BRONZE_JIAN.get()));
        var target=h.spawn(WarriorEntities.TEST_DUMMY.get(),new BlockPos(5,3,6));target.getPersistentData().putUUID("DummyOwner",p.getUUID());
        target.setPos(p.getX(),p.getY(),p.getZ()+3);
        var skill=WarriorCombos.bySlot(WarriorWeaponFamily.LONGSWORD,6);
        WarriorWaves.onFinisher(p,skill,1);
        h.runAfterDelay(12,()->h.assertTrue(WarriorWaves.woundStacks(p,target)==1,"One wound per pass"));
        for(int i=1;i<=5;i++){
            int slot=5+i%2;
            h.runAfterDelay(i*15,()->WarriorWaves.onFinisher(p,WarriorCombos.bySlot(WarriorWeaponFamily.LONGSWORD,slot),1));
        }
        h.runAfterDelay(95,()->{
            h.assertTrue(WarriorWaves.woundStacks(p,target)==5,"Both attacks stack and cap at five");
            h.assertTrue(target.hitCount()>6,"Wounds deal periodic damage independently of refreshes");
        });
        h.runAfterDelay(255,()->h.assertTrue(WarriorWaves.woundStacks(p,target)==5,"Stack refresh extends expiry"));
        h.runAfterDelay(325,()->{
            h.assertTrue(WarriorWaves.woundStacks(p,target)==0,"Wounds expire");
            target.discard();p.discard();h.succeed();
        });
    }

    @GameTest(template="building_test_empty",timeoutTicks=150)
    public static void gateConsumesEnergyAndHitsAtRange(GameTestHelper h){
        var p=AdventureGameTests.player(h);
        var at=h.absolutePos(new BlockPos(5,4,1));
        p.setPos(at.getX()+.5,at.getY(),at.getZ()+.5);p.setYRot(0);p.setXRot(0);
        p.setNoGravity(true);p.setInvulnerable(true);
        // The empty template can still have terrain past its boundary. Keep the test lane clear.
        for(int z=0;z<=11;z++)for(int x=-1;x<=1;x++)for(int y=0;y<=3;y++)
            h.getLevel().setBlock(at.offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
        var data=TemperingData.get(p.server);
        data.setTalent(p.getUUID(),6);data.enroll(p.getUUID());data.set(p.getUUID(),3001);
        p.getPersistentData().putInt(WarriorUltimateService.ENERGY,7);
        var art=WarriorUltimates.forId("minecraft:diamond_sword");
        var alt=WarriorUltimates.secondary(p.getMainHandItem());
        h.assertTrue(alt==WarriorUltimates.Technique.GATE,"T4 swords unlock the gate");
        String keys=alt.art(art).keys();
        var dummy=h.spawn(WarriorEntities.TEST_DUMMY.get(),new BlockPos(5,4,11));
        dummy.setPos(p.getX(),p.getY(),p.getZ()+10);dummy.setNoGravity(true);
        dummy.getPersistentData().putUUID("DummyOwner",p.getUUID());
        for(int i=0;i<10;i++){
            int index=i;
            h.runAfterDelay(1+i*3,()->WarriorUltimateService.input(p,WarriorMove.byKey(keys.charAt(index)),h.getLevel().getGameTime()));
        }
        for(int i=1;i<130;i++)h.runAfterDelay(i,()->WarriorUltimateService.tick(
                new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END,p)));
        h.runAfterDelay(32,()->{
            h.assertTrue(WarriorUltimateService.active(p),"B starts");
            h.assertTrue(WarriorUltimateService.energy(p)==0,"B spends seven bars");
        });
        h.runAfterDelay(108,()->{
            h.assertTrue(dummy.hitCount()==0,"Buildup does not reach ten blocks");
            h.assertTrue(WarriorUltimateService.active(p),"Gate stays active through the last windup");
            h.assertTrue(WarriorComboService.targets(p,14).contains(dummy),"Target in lane: LOS="+p.hasLineOfSight(dummy)+", caster="+p.position()+", dummy="+dummy.position());
        });
        h.runAfterDelay(130,()->{
            h.assertTrue(dummy.hitCount()==1,"The last sword hits once at ten blocks, hits="+dummy.hitCount());
            h.assertTrue(!WarriorUltimateService.active(p),"Cast and immunity end");
            dummy.discard();p.discard();h.succeed();
        });
    }
}
