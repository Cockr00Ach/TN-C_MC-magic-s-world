package com.tnc.tnc.dark;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import java.util.UUID;

@GameTestHolder("tncsoul")
@PrefixGameTestTemplate(false)
public final class SoulPursuitGameTests {
    @GameTest(template="sealed_arena",timeoutTicks=220)
    public static void paidAnimalSoulHuntsWithoutOrders(GameTestHelper h){
        var world=h.getLevel();
        // A new wild target would legitimately interrupt the return-to-owner assertion.
        if(world.getServer() instanceof GameTestServer)
            world.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false,world.getServer());
        var owner=new ServerPlayer(world.getServer(),world,new GameProfile(UUID.randomUUID(),"SoulTest")){
            @Override public void tick(){}
        };
        owner.connection=new ServerGamePacketListenerImpl(world.getServer(),new Connection(PacketFlow.SERVERBOUND),owner){
            @Override public void send(Packet<?> p){}
            @Override public void send(Packet<?> p,PacketSendListener listener){}
        };
        owner.setPos(h.absoluteVec(new Vec3(5.5,2,10.5)));
        world.addNewPlayer(owner);
        var data=new CompoundTag();
        var book=new CompoundTag();
        var cow=new CompoundTag();
        cow.putInt("rank",1);
        cow.putDouble("hp",10);
        cow.putDouble("speed",.2);
        cow.putDouble("attack",2);
        cow.putDouble("attackSpeed",1);
        book.put("minecraft:cow",cow);
        data.put("TncSoulBook",book);
        data.putBoolean("TncSoulHistory1",true);
        data.putInt("TncSoulEnergy",125);
        owner.getPersistentData().put(Player.PERSISTED_NBT_TAG,data);
        SoulPact.cast(owner,1,25);
        var group=world.getEntitiesOfClass(TNDarkSummonEntity.class,owner.getBoundingBox().inflate(6),
            s->owner.getUUID().equals(s.owner()));
        h.assertTrue(group.size()==6 && data.getInt("TncSoulEnergy")==0,"paid roster including companion");
        var soul=group.stream().filter(s->s.soul()==EntityType.COW)
            .max(java.util.Comparator.comparingDouble(s->s.getX())).orElseThrow();
        for(var s:group)if(s!=soul)s.discard();
        var start=soul.position();
        var friend=h.spawn(EntityType.SHEEP,new BlockPos(10,2,10));
        friend.setNoAi(true);
        friend.setNoGravity(true);
        var target=h.spawn(EntityType.HUSK,new BlockPos(16,2,10));
        target.setNoAi(true);
        target.setNoGravity(true);
        float health=target.getHealth();
        h.runAfterDelay(68,()->{
            h.assertTrue(soul.isAlive() && soul.distanceToSqr(start)>16,"paid soul did not approach: "+start+" -> "+soul.position());
            h.assertTrue(target.getHealth()<health,"hostile not damaged");
            h.assertTrue(friend.getHealth()==friend.getMaxHealth(),"attacked neutral bystander");
            target.discard();
        });
        h.runAfterDelay(130,()->{
            h.assertTrue(soul.isAlive() && soul.distanceTo(owner)<4,"soul did not return: "+soul.position()+" to "+owner.position());
            var angel=h.spawn(com.tnc.tnc.magic.TNOrbEntities.FIGHTING_ANGEL.get(),new BlockPos(10,3,10));
            angel.setOwner(owner.getUUID());
            angel.setTier(3);
            angel.setLifetime(100);
            h.assertTrue(!angel.isValidLightTarget(soul),"angel considered its owner's soul hostile");
            soul.discard();
            var foe=h.spawn(EntityType.HUSK,new BlockPos(16,2,10));
            foe.setNoAi(true);
            foe.setNoGravity(true);
            angel.setTarget(foe);
            h.runAfterDelay(47,()->{
                h.assertTrue(foe.getHealth()<foe.getMaxHealth(),"angel failed to release its spear");
                angel.discard();
                // Legacy books have no fighter bit. Verify the real paid slots, not the bonus imp.
                owner.getPersistentData().remove("TncSoulContract");
                data.putInt("TncSoulEnergy",125);
                var zombie=cow.copy();
                zombie.putDouble("attack",7);
                book.put("minecraft:zombie",zombie);
                var weak=cow.copy();
                weak.putDouble("attack",3);
                book.put("minecraft:husk",weak);
                SoulPact.cast(owner,1,25);
                var roster=world.getEntitiesOfClass(TNDarkSummonEntity.class,owner.getBoundingBox().inflate(6),
                    s->owner.getUUID().equals(s.owner()) && s.soul()!=null);
                h.assertTrue(roster.size()==5 && roster.stream().allMatch(s->s.soul()==EntityType.ZOMBIE),
                    "high-damage zombie should win against weaker hostile and passive souls");
                h.assertTrue(data.getInt("TncSoulEnergy")==0,"wrong cost for five souls");
                world.removePlayerImmediately(owner,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
                h.succeed();
            });
        });
    }
}
