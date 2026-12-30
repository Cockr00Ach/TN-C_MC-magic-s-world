package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.world.level.BlockGetter;
import com.tnc.tnc.production.MagicForgeBlockEntity;
/** The displayed socket and the actual network share the same endpoints. */
public final class RouteConnections {
 private static boolean clearance(BlockGetter level,BlockPos machine,BlockPos peer){
  if(level.getBlockState(machine).getBlock() instanceof RouteNodeBlock b&&Hearth.standalone(b.kind))return false;
  if(level.getBlockState(machine).getBlock() instanceof RouteNodeBlock garden
     &&(garden.kind==RouteKind.DEEP_BANK||garden.kind==RouteKind.ROOT_JUNCTION||garden.kind==RouteKind.ROOT_SATELLITE||garden.kind==RouteKind.ROCK_VINE||garden.kind==RouteKind.SOUL_LOTUS||garden.kind==RouteKind.GROVE_GATE)
     &&level.getBlockState(peer).getBlock() instanceof RouteWireBlock)
   return peer.equals(machine.below())||peer.getY()==machine.getY()&&peer.getZ()==machine.getZ();
  if(level.getBlockState(machine).getBlock() instanceof RouteNodeBlock press&&press.kind==RouteKind.PULSE_PRESS
     &&level.getBlockState(peer).getBlock() instanceof RouteWireBlock)
   return peer.getZ()==machine.getZ()&&peer.getY()<=machine.getY();
  if(peer.getY()<=machine.getY()||!(level.getBlockState(peer).getBlock() instanceof RouteWireBlock))return true;
  if(!(level.getBlockState(machine).getBlock() instanceof RouteNodeBlock node))return true;
  return switch(node.kind){case NEST,JAW,PITCHER,SPRING,DIGEST,LOOM->false;default->true;};
 }
 public static boolean compatible(BlockGetter l,BlockPos a,BlockPos b){if(l instanceof net.minecraft.world.level.LevelReader reader&&!reader.hasChunkAt(b))return false;if(!clearance(l,a,b)||!clearance(l,b,a))return false;var x=l.getBlockEntity(a);var y=l.getBlockEntity(b);if(!(y instanceof RouteNodeEntity)&&!(y instanceof MagicForgeBlockEntity)){return x instanceof RouteNodeEntity n&&com.tnc.tnc.arcana.ArcanaTowerPorts.brickSocket(l,a,b,n.owner);}
  java.util.UUID owner=x instanceof RouteNodeEntity n?n.owner:x instanceof MagicForgeBlockEntity f?f.owner():null;
  java.util.UUID other=y instanceof RouteNodeEntity n?n.owner:y instanceof MagicForgeBlockEntity f?f.owner():null;
  return owner==null||other==null||owner.equals(other);
 }
 public static boolean connects(BlockGetter l,BlockPos a,BlockPos b){if(!compatible(l,a,b))return false;var difference=b.subtract(a);var direction=Direction.getNearest(difference.getX(),difference.getY(),difference.getZ());
  if(l.getBlockState(a).getBlock() instanceof RouteWireBlock&&!l.getBlockState(a).getValue(RouteWireBlock.ARMS.get(direction)))return false;
  return !(l.getBlockState(b).getBlock() instanceof RouteWireBlock)||l.getBlockState(b).getValue(RouteWireBlock.ARMS.get(direction.getOpposite()));
 }
 public static boolean relay(RouteNodeEntity n){return n.kind().wire()||n.kind().supply()&&n.kind()!=RouteKind.PHASE_SHIFTER;}
}
