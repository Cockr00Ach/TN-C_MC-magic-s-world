package com.tnc.tnc.world.fire;

import com.mojang.authlib.GameProfile;
import com.tnc.tnc.boss.fire.FlameTitanEntity;
import com.tnc.tnc.boss.fire.FlameTitanFireballEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static com.tnc.tnc.boss.fire.FlameTitanMotion.*;
import static com.tnc.tnc.world.fire.FlameTitanSanctumLayout.*;

@GameTestHolder("tncfirerefine")
@PrefixGameTestTemplate(false)
public final class FlameTitanGameTests {
    @GameTest(template="building_test_empty",batch="flame_titan",timeoutTicks=200)
    public static void forgeArenaAndCombat(GameTestHelper h) {
        var level=h.getLevel().getServer().getLevel(FlameTitanSanctum.KEY);
        h.assertTrue(level!=null && level.getChunkSource().getGenerator() instanceof FlameTitanSanctumGenerator,"Registered furnace generator");
        for(var pos:new BlockPos[]{ALTAR,ARRIVAL,BOSS,new BlockPos(52,65,14)})level.getChunkAt(pos);
        h.assertTrue(level.getBlockState(ALTAR).is(FlameTitanSanctum.ALTAR),"Missing altar");
        h.assertTrue(level.getHeight(Heightmap.Types.MOTION_BLOCKING,0,30)==65 && level.getBlockState(ARRIVAL).isAir(),"Arrival height");
        h.assertTrue(level.getHeight(Heightmap.Types.MOTION_BLOCKING,52,14)>73,"Basalt spire");
        var encounter=FlameTitanEncounter.get(level);
        h.assertTrue("summoned".equals(encounter.summon(level)),"First awakening");
        h.assertTrue("active".equals(encounter.summon(level)),"Duplicate titan");
        var box=new AABB(BOSS).inflate(64);
        var bosses=level.getEntitiesOfClass(FlameTitanEntity.class,box);
        h.assertTrue(bosses.size()==1,"Registered boss");
        var boss=bosses.get(0);
        ServerPlayer player=survivor(level);
        try {
            // Boss ticks are driven manually. Let vanilla's 60-tick respawn protection elapse too.
            for(int i=0;i<61;i++)player.tick();
            for(int i=0;i<120 && boss.action()!=GRAB;i++)boss.tick();
            h.assertTrue(boss.action()==GRAB,"A nearby survival player triggers grasp");
            for(int i=1;i<=90;i++){
                boss.tick();
                if(i>=19&&i<CATCH)player.setPos(player.position().add(player.getDeltaMovement()));
                if(i==BURN)h.assertTrue(player.getBoundingBox().getCenter().distanceTo(boss.palmPoint(i))<.01,"Hand and server agree");
            }
            h.assertTrue(player.getHealth()<100,"Breath damage: "+player.getHealth());
            h.assertTrue(player.getDeltaMovement().horizontalDistance()>.1,"Release: "+player.getDeltaMovement());
            player.setPos(.5,65,22.5);
            player.setDeltaMovement(Vec3.ZERO);
            boolean slam=false;
            for(int i=0;i<300;i++){
                boss.tick();
                slam|=boss.action()==SLAM;
                if(boss.action()==THROW && boss.actionTick()==RELEASE)break;
            }
            var balls=level.getEntitiesOfClass(FlameTitanFireballEntity.class,box);
            h.assertTrue(slam && balls.size()==1,"Slam followed by a single sun");
            var ball=balls.get(0);
            h.assertTrue(ball.position().distanceTo(world(boss.position(),boss.facing(),orb(RELEASE)))<.001,"Throw starts at raised hand");
            var below=player.blockPosition().below();
            var floor=level.getBlockState(below);
            float hp=player.getHealth();
            player.invulnerableTime=0;
            for(int i=0;i<60 && !ball.isRemoved();i++)ball.tick();
            h.assertTrue(ball.isRemoved() && player.getHealth()<hp,"Ball strikes the player");
            h.assertTrue(level.getBlockState(below).equals(floor),"Blast must preserve floor");
            for(int i=0;i<120 && boss.action()!=VENTS;i++)boss.tick();
            boss.tick();
            var mark=boss.vent(0);
            player.setPos(7.5,65,20.5);
            for(int i=0;i<SPACING;i++)boss.tick();
            h.assertTrue(mark.getX()==0 && boss.vent(1).getX()==7 && boss.vent(0).equals(mark),"Telegraphs do not follow after lock");
            boss.discard();
            h.assertTrue("summoned".equals(encounter.summon(level)),"Rematch");
        } finally {
            level.removePlayerImmediately(player,Entity.RemovalReason.DISCARDED);
            level.getEntitiesOfClass(FlameTitanEntity.class,box).forEach(Entity::discard);
            level.getEntitiesOfClass(FlameTitanFireballEntity.class,box).forEach(Entity::discard);
        }
        h.succeed();
    }
    private static ServerPlayer survivor(ServerLevel level) {
        var p=new ServerPlayer(level.getServer(),level,new GameProfile(UUID.randomUUID(),"TitanTest"));
        p.connection=new ServerGamePacketListenerImpl(p.server,new Connection(PacketFlow.SERVERBOUND),p){
            @Override public void send(Packet<?> packet){}
            @Override public void send(Packet<?> packet,PacketSendListener listener){}
        };
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(false);
        p.setPos(.5,65,15.5);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        level.addNewPlayer(p);
        return p;
    }
}
