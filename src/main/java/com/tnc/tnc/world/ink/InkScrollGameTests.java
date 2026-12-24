package com.tnc.tnc.world.ink;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;

@GameTestHolder("tncink") @PrefixGameTestTemplate(false)
public final class InkScrollGameTests {
    @GameTest(batch="ink_scroll_echoes",template="ink_crane_empty",timeoutTicks=95)
    public static void dragonEchoesAndMemorial(GameTestHelper h){
        InkCombatTestIsolation.prepare(h);
        var dragon=h.spawn(InkBossRegistration.INK_CELESTIAL_DRAGON,new BlockPos(0,95,36));
        dragon.setNoAi(true);dragon.setGroundedForObservation(false);
        var victim=h.spawn(EntityType.PIG,new BlockPos(0,80,0));
        victim.setNoGravity(true);victim.setNoAi(true);
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);victim.setHealth(200);
        var crane=InkCranePhantomEntity.echo(dragon,victim,victim.position().add(15,2,0));
        var tiger=InkTigerEffectEntity.echo(dragon,victim,victim.position().add(-25,1,0));
        h.assertTrue(crane!=null&&crane.ownedBy(dragon)&&tiger!=null&&tiger.ownedBy(dragon),"echo ownership");
        var scroll=new InkScroll();var tag=new CompoundTag();
        scroll.fallen(dragon,2,Vec3.ZERO);scroll.save(tag);
        h.assertTrue(!tag.contains("scrollX"),"early memorial");
        scroll.fallen(dragon,3,new Vec3(-123,40,53));scroll.save(tag);
        var restored=new InkScroll();restored.load(tag);var saved=new CompoundTag();restored.save(saved);
        h.assertTrue(saved.getDouble("scrollX")==-123&&saved.getDouble("scrollZ")==53,"memorial roundtrip");
        h.runAtTickTime(36,()->h.assertTrue(victim.getHealth()<200&&victim.getHealth()>=190,"crane must strike first"));
        h.runAtTickTime(77,()->{
            h.assertTrue(victim.getHealth()<190,"second echo failed to hit");
            dragon.discard();victim.discard();h.succeed();
        });
    }
}
