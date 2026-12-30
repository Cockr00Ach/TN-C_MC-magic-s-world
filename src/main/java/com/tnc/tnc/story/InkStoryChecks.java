package com.tnc.tnc.story;

import com.tnc.tnc.world.ink.*;
import com.tnc.tnc.dialogue.compat.WhisperingQuestBridge;
import com.tnc.tnc.adventure.SecondCycleGameTests;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.*;

@GameTestHolder("tncsecondcycle")
@PrefixGameTestTemplate(false)
public final class InkStoryChecks {
    private InkStoryChecks(){}
    public static void window(GameTestHelper h,ServerPlayer p){
        var l=p.serverLevel();
        h.assertTrue(l.dimension().equals(com.tnc.tnc.world.yan.YanSanctuary.KEY),"Meditate in Yan sanctuary");
        // Isolated platform in the disposable test world only.
        p.moveTo(.5,190,.5,0,0);
        var floor=new net.minecraft.core.BlockPos(0,189,6);
        l.setBlockAndUpdate(floor,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());

        try {
            SecondCycleQuestRuntime.tick(p);
            h.assertTrue(p.isPassenger(),"Meditation seats the player");
            for(int t=1;t<=248;t++)InkFinale.scene(p,t);
            h.assertFalse(p.isPassenger(),"Player released on opening the window");
            var n=p.getPersistentData().getCompound("TncS2Window");
            h.assertTrue(n.hasUUID("Id"),"A real window was placed");
            var gate=(InkPortalEntity)l.getEntity(n.getUUID("Id"));
            h.assertTrue(gate!=null,"Window UUID resolves");
            SecondCycleQuestRuntime.tick(p);
            var active=ResourceLocation.parse("tnc:main/s2_17");
            h.assertTrue(WhisperingQuestBridge.isQuestActive(p,active),"The window is the checkpoint");
            p.setPos(gate.getX(),gate.getY(),gate.getZ()-3);
            h.assertTrue(InkFinale.ask(p,gate),"Window asks for readiness");
            long token=InkFinale.pendingToken(p);
            InkFinale.choose(p,token,false);
            InkFinale.choose(p,token,true);
            h.assertTrue(p.level()==l&&gate.isAlive(),"Decline and replayed click stay outside");
            h.assertTrue(WhisperingQuestBridge.isQuestActive(p,active),"Declining cannot complete the challenge");
            p.getPersistentData().putBoolean("TncS2InkVictory",true);
            SecondCycleQuestRuntime.tick(p);SecondCycleQuestRuntime.tick(p);
            h.assertTrue(WhisperingQuestBridge.isQuestCompleted(p,active),"Story closes after three phases");
            h.assertTrue(p.getInventory().countItem(net.minecraft.world.item.Items.IRON_NUGGET)==1 &&
                    p.getInventory().countItem(net.minecraft.world.item.Items.PAPER)==4,"No duplicate keepsakes");
            gate.discard();
        } finally {l.removeBlock(floor,false);}
    }
    @GameTest(template="empty",timeoutTicks=240)
    public static void craneParleyAndRetry(GameTestHelper h){
        var l=h.getLevel().getServer().getLevel(InkRealmTravel.INK_REALM);
        var p=SecondCycleGameTests.player(l);
        p.moveTo(.5,80,.5,0,0);
        l.getChunk(0,0);l.getChunk(0,1);
        l.addNewPlayer(p);
        l.setChunkForced(0,1,true);
        l.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.FORCED,new net.minecraft.world.level.ChunkPos(0,1),3,new net.minecraft.world.level.ChunkPos(0,1));
        h.runAfterDelay(40, () -> {
        p.moveTo(.5,80,.5,0,0);
        var e=InkEncounter.get(l);
        var tick=new TickEvent.LevelTickEvent(net.minecraftforge.fml.LogicalSide.SERVER,TickEvent.Phase.END,l,()->true);
        try{
            h.assertTrue(InkEncounter.startStory(p),"Story encounter starts");
            p.getPersistentData().putBoolean("TncS2InkRun",true);
            p.getPersistentData().putBoolean("TncS2Victory",true);
            InkEncounter.tick(tick);
            var crane=(InkCraneBossEntity)l.getEntity(e.bossId());
            h.assertTrue(crane!=null && crane.isNoAi() && crane.isInvulnerable(),"Crane waits for dialogue: "+crane+" intro="+e.introTicks()+" id="+e.bossId()+" ai="+(crane!=null && crane.isNoAi())+" present="+l.players().contains(p));
            h.assertTrue(e.introTicks()==InkFinale.INTRO,"Story introduction has its own duration");
            for(int i=0;i<InkFinale.INTRO;i++)InkEncounter.tick(tick);
            h.assertFalse(crane.isNoAi()||crane.isInvulnerable(),"Crane fights only after the argument");
            var death=new net.minecraftforge.event.entity.living.LivingDeathEvent(p,crane.damageSources().mobAttack(crane));
            InkFinale.defeat(death);
            h.assertTrue(death.isCanceled()&&p.isAlive()&&e.phase()==0&&p.getPersistentData().getBoolean("TncS2InkRetry"),"Retry clears only this trial");
            h.assertTrue(p.getPersistentData().getBoolean("TncS2Victory")&&!p.getPersistentData().getBoolean("TncS2InkVictory"),"No loss of Yan progress and no free victory");
            h.assertTrue(InkEncounter.startStory(p),"Same player can retry immediately");
            p.getPersistentData().remove("TncS2InkRetry");
            p.getPersistentData().putBoolean("TncS2InkRun",true);
            for(int phase=1;phase<=3;phase++){
                for(int i=0;i<700&&(e.bossId()==null||e.introTicks()>0);i++)InkEncounter.tick(tick);
                h.assertTrue(e.phase()==phase && e.bossId()!=null && e.introTicks()==0,"Trial phase "+phase);
                var boss=(net.minecraft.world.entity.Mob)l.getEntity(e.bossId());
                h.assertFalse(p.getPersistentData().getBoolean("TncS2InkVictory"),"No victory before the dragon");
                InkEncounter.death(new net.minecraftforge.event.entity.living.LivingDeathEvent(boss,p.damageSources().playerAttack(p)));
                boss.discard();
            }
            h.assertTrue(e.phase()==0 && p.getPersistentData().getBoolean("TncS2InkVictory"),"Three phases grant the finale");
            h.succeed();
        } finally {e.reset(l);l.removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);l.setChunkForced(0,1,false);l.getChunkSource().removeRegionTicket(net.minecraft.server.level.TicketType.FORCED,new net.minecraft.world.level.ChunkPos(0,1),3,new net.minecraft.world.level.ChunkPos(0,1));}
        });
    }
}
