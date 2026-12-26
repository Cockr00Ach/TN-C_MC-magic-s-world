package com.tnc.tnc.titles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.HashSet;
import static com.tnc.tnc.titles.Title.*;
import static com.tnc.tnc.titles.Titles.*;
import static com.tnc.tnc.titles.TitleCombat.hint;

@Mod.EventBusSubscriber(modid="tnc")
public final class TitleWork {
    // Forge 1.20.1 mapped fields. Reading these timers avoids reloading inventories from NBT.
    private static final class Timers {
        static final Field PROGRESS=field(AbstractFurnaceBlockEntity.class,"f_58318_");
        static final Field TOTAL=field(AbstractFurnaceBlockEntity.class,"f_58319_");
        static final Field FUEL=field(AbstractFurnaceBlockEntity.class,"f_58316_");
        static final Field WAIT=field(FishingHook.class,"f_37090_");
        private static Field field(Class<?> type,String id){
            return ObfuscationReflectionHelper.findField(type,id);
        }
    }

    @SubscribeEvent public static void work(TickEvent.LevelTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof net.minecraft.server.level.ServerLevel l))return;
        HashSet<BlockPos> processed=null;
        for(var p:l.players()){
            if(p.isSpectator()||!p.isAlive())continue;
            try{
                if(has(p,FISH)&&p.fishing!=null){
                    var hook=p.fishing;
                    var n=hook.getPersistentData();
                    int t=Timers.WAIT.getInt(hook);
                    if(t>0&&n.getInt("tnc.wait")==0){
                        t=Math.max(1,Math.round(t*.7f));Timers.WAIT.setInt(hook,t);
                    }
                    if(t==0&&n.getInt("tnc.wait")>0)
                        l.sendParticles(p,ParticleTypes.FISHING,true,hook.getX(),hook.getY()+.1,hook.getZ(),8,.2,0,.2,.03);
                    n.putInt("tnc.wait",t);
                }
                if(l.getGameTime()%4!=0||!has(p,SMELT))continue;
                if(processed==null)processed=new HashSet<>();
                var pos=p.blockPosition();
                var look=p.pick(8,0,false);
                for(int x=(pos.getX()-8)>>4;x<=(pos.getX()+8)>>4;x++)
                for(int z=(pos.getZ()-8)>>4;z<=(pos.getZ()+8)>>4;z++){
                    var chunk=l.getChunkSource().getChunkNow(x,z);
                    if(chunk==null)continue;
                    for(var be:chunk.getBlockEntities().values()){
                        if(!(be instanceof AbstractFurnaceBlockEntity furnace)||!be.getBlockPos().closerThan(pos,8.01))continue;
                        int fuel=Timers.FUEL.getInt(furnace),t=Timers.PROGRESS.getInt(furnace),total=Timers.TOTAL.getInt(furnace);
                        if(fuel>1&&t>0&&t+1<total&&processed.add(be.getBlockPos())){
                            Timers.PROGRESS.setInt(furnace,t+1);Timers.FUEL.setInt(furnace,fuel-1);
                            furnace.setChanged();
                        }
                        if(total>0&&look instanceof net.minecraft.world.phys.BlockHitResult hit&&hit.getBlockPos().equals(be.getBlockPos()))
                            hint(p,"炉内余火约可烧制 "+(fuel+t)/total+" 件");
                    }
                }
            }catch(IllegalAccessException ex){throw new IllegalStateException(ex);}
        }
    }
    // Bounded trail kept in memory only. Do not save hundreds of positions with the player.
    private record Step(BlockPos pos,long expires){}
    private static final java.util.Map<ServerPlayer,java.util.Deque<Step>> TRAILS=new java.util.WeakHashMap<>();
    static void footprints(ServerPlayer p){
        var l=p.serverLevel();var pos=p.blockPosition();
        if(!has(p,SNOW)||!p.onGround()){if(!has(p,SNOW))TRAILS.remove(p);return;}
        var trail=TRAILS.computeIfAbsent(p,k->new java.util.ArrayDeque<>());
        if((l.getBlockState(pos).is(net.minecraft.tags.BlockTags.SNOW)||l.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.SNOW))
            &&(trail.isEmpty()||!trail.getLast().pos.equals(pos)))trail.addLast(new Step(pos,now(p)+900));
        while(!trail.isEmpty()&&(trail.size()>180||trail.getFirst().expires<=now(p)))trail.removeFirst();
        if(p.tickCount%20!=0||trail.isEmpty())return;
        for(var q:l.players())if(q==p||p.isAlliedTo(q)&&q.distanceToSqr(p)<64*64){
            for(var step:trail){
                var x=step.pos;
                if(x.closerThan(q.blockPosition(),24))
                    l.sendParticles(q,ParticleTypes.SNOWFLAKE,true,x.getX()+.5,x.getY()+.3,x.getZ()+.5,1,0,0,0,0);
            }
        }
    }
    @SubscribeEvent public static void changed(net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p)TRAILS.remove(p);
    }
    static void hints(ServerPlayer p){
        var a=active(p);var l=p.serverLevel();var pos=p.blockPosition();var n=data(p);
        if(a==CHEF&&p.pick(6,0,false) instanceof net.minecraft.world.phys.BlockHitResult hit
            &&l.getBlockState(hit.getBlockPos()).is(net.minecraft.tags.BlockTags.CAMPFIRES)){
            for(var recipe:l.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING)){
                var result=recipe.getResultItem(l.registryAccess());
                if(result.isEdible()&&!recipe.getIngredients().isEmpty()&&p.getInventory().items.stream().anyMatch(recipe.getIngredients().get(0))){
                    hint(p,"可烤制 "+result.getHoverName().getString());break;
                }
            }
        }
        if(a==AUTUMN&&p.getMainHandItem().is(net.minecraft.tags.ItemTags.LEAVES)){
            int phase=com.tnc.tnc.skyweather.SkyWeather.titlePhase(l);
            if(phase>=0){
                var next=com.tnc.tnc.skyweather.SkyPhase.values()[(phase+1)%12];
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(next.label+"  ▓▓▓  叶色")
                    .withStyle(s->s.withColor(next.leaves)),true);
            }
        }
        if(a==REDSTONE&&p.isHolding(Items.REDSTONE)&&p.pick(10,0,false) instanceof net.minecraft.world.phys.BlockHitResult hit){
            var x=hit.getBlockPos();
            int best=0;String dir="";
            for(var d:Direction.values()){
                int power=l.getSignal(x.relative(d),d);
                if(power>best){best=power;dir=switch(d){
                    case NORTH->"北";case SOUTH->"南";case EAST->"东";case WEST->"西";case UP->"上";case DOWN->"下";};}
            }
            hint(p,"信号  "+best+"  "+dir);
            if(n.contains("linePos")){
                var start=BlockPos.of(n.getLong("linePos"));
                if(start.closerThan(pos,16))for(var d:Direction.Plane.HORIZONTAL)
                    for(int i=0;i<=16;i++){
                        var cell=start.relative(d,i);
                        if(!cell.closerThan(pos,16)||!l.hasChunkAt(cell))break;
                        var wire=l.getBlockState(cell);
                        if(i>0&&!wire.is(Blocks.REDSTONE_WIRE))break;
                        if(wire.is(Blocks.REDSTONE_WIRE)&&wire.getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER)==0){
                            l.sendParticles(p,ParticleTypes.END_ROD,true,cell.getX()+.5,cell.getY()+.15,cell.getZ()+.5,2,.1,0,.1,0);break;
                        }
                    }
            }
        }
        if(a==TORCH&&p.isHolding(Items.TORCH)&&n.getString("torchDim").equals(l.dimension().location().toString())){
            for(int i=0;i<5&&n.contains("torch"+i);i++){
                var x=BlockPos.of(n.getLong("torch"+i));
                if(!x.closerThan(pos,32)||!l.hasChunkAt(x))continue;
                var block=l.getBlockState(x);
                if(!block.is(Blocks.TORCH)&&!block.is(Blocks.WALL_TORCH))continue;
                for(var q:l.players())if(p==q||p.isAlliedTo(q)&&p.distanceToSqr(q)<=144)
                    l.sendParticles(q,ParticleTypes.END_ROD,true,x.getX()+.5,x.getY()+1,x.getZ()+.5,2,.08,.1,.08,0);
            }
        }
        if(a==BOAT&&p.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat){
            for(var x:BlockPos.spiralAround(pos,5,Direction.EAST,Direction.SOUTH))
                if(l.getBlockState(x.below()).isFaceSturdy(l,x.below(),Direction.UP)&&l.isEmptyBlock(x)&&l.isEmptyBlock(x.above())){
                    TitleEffects.point(p,x,"可上岸");break;
                }
        }
        if((a==DIVER||a==GUIDE||n.getLong("air")>now(p))&&p.isUnderWater()){
            for(int i=1;i<=24;i++)if(l.isEmptyBlock(pos.above(i))){hint(p,"换气点 ↑ "+i+" 格");break;}
        }
    }
}
