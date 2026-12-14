package com.tnc.wonders;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.world.effect.*;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.RegistryObject;

/** Transient collision surfaces. No terrain is changed, even over a player's base. */
public final class ShellDeck extends Entity {
    static final double TOP=12.96;
    static final RegistryObject<EntityType<ShellDeck>> TYPE=Wonders.E.register("shell_deck",
        ()->EntityType.Builder.<ShellDeck>of(ShellDeck::new,MobCategory.MISC).sized(4,.25f).noSave().noSummon().clientTrackingRange(12).updateInterval(1).build("tncwonders:shell_deck"));
    static void register(){}
    Wildling host;
    int slot;
    public ShellDeck(EntityType<? extends ShellDeck> type,Level level){super(type,level);setNoGravity(true);}
    public boolean canBeCollidedWith(){return true;}
    public boolean isPushable(){return false;}
    @Override protected void defineSynchedData(){}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    void align(){setPos(host.getX()+4*(slot%3-1),host.getY()+TOP-.25,host.getZ()+4*(slot/3-1));}
    public void tick(){super.tick();if(level().isClientSide)return;
        if(host==null||!host.isAlive()||host.level()!=level()){discard();return;}align();}
    static void follow(Wildling host,ServerLevel w){
        var tiles=host.tiles;
        for(int i=0;i<9;i++){
            if(tiles[i]==null||tiles[i].isRemoved()){
                var tile=TYPE.get().create(w);if(tile==null)continue;
                tile.host=host;tile.slot=i;tile.align();if(w.addFreshEntity(tile))tiles[i]=tile;
            }
        }
        if(tiles[4]==null)return;
        Vec3 old=host.lastDeck==null?host.position():host.lastDeck;
        Vec3 drift=host.position().subtract(old);host.lastDeck=host.position();
        var bounds=new AABB(old.x-6,old.y+TOP-.09,old.z-6,old.x+6,old.y+TOP+.3,old.z+6);
        for(Player a:w.getEntitiesOfClass(Player.class,bounds)){
            if(a.isSpectator()||a.isPassenger()||a.getY()<bounds.minY||a.getY()>bounds.maxY)continue;
            if(drift.lengthSqr()<1&&drift.lengthSqr()>.000001)a.move(MoverType.PISTON,drift);
            if(host.tickCount%20==0)a.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,150,0,false,false));
            a.fallDistance=0;
        }
    }
}

