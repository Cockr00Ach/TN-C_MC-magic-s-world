package com.tnc.tnc.titles;

import com.tnc.tnc.magic.TNEffects;
import com.tnc.tnc.skyweather.SkyWeather;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.titles.Title.*;
import static com.tnc.tnc.titles.Titles.*;
import static com.tnc.tnc.titles.TitleCombat.hint;

@Mod.EventBusSubscriber(modid="tnc")
public final class TitleLife {
    private static String id(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    private static String point(ServerPlayer p,BlockPos pos){return p.level().dimension().location()+"/"+pos.asLong();}
    private static String area(ServerPlayer p,BlockPos pos){return point(p,new BlockPos(pos.getX()>>6,0,pos.getZ()>>6));}
    private static String key(BlockState b){return BuiltInRegistries.BLOCK.getKey(b.getBlock()).toString();}
    private static boolean plants(BlockState s){return s.getBlock() instanceof CropBlock;}
    private static final List<Block> CROPS=List.of(Blocks.WHEAT,Blocks.CARROTS,Blocks.POTATOES,Blocks.BEETROOTS);
    public static void guess(ServerPlayer p,String game,boolean won){
        var n=data(p);
        if(!game.equals(n.getString("game"))){progress(p,LUCK,0);progress(p,JINX,0);n.putString("game",game);}
        progress(p,won?JINX:LUCK,0);add(p,won?LUCK:JINX);
    }
    @SubscribeEvent public static void crafted(PlayerEvent.ItemCraftedEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var s=e.getCrafting();var i=s.getItem();String key=id(s);
        if(i instanceof DiggerItem||i instanceof ShearsItem||i instanceof FishingRodItem||i instanceof FlintAndSteelItem)
            unique(p,TOOLS,key);
        if(i instanceof SwordItem||i instanceof ProjectileWeaponItem||i instanceof TridentItem||i instanceof AxeItem
            ||s.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
            ||key.contains("wand")||key.contains("staff"))unique(p,ARMS,key);
        recipe(p,s);
    }
    private static void recipe(ServerPlayer p,ItemStack s){
        if(!s.isEdible()||owned(p,CHEF))return;
        var n=data(p);var dishes=n.getCompound("dishes");String item=id(s);
        int flags=n.getInt("meals");
        if(s.is(ItemTags.FISHES)||item.matches(".*(fish|salmon|cod|sushi|tuna).*"))flags|=1;
        else if(item.matches(".*(beef|meat|chicken|mutton|pork|rabbit|steak|bacon).*"))flags|=2;
        else if(item.matches(".*(potato|carrot|stew|salad|soup|vegetable|cabbage).*"))flags|=4;
        if(dishes.size()<12)dishes.putBoolean(item,true);
        n.put("dishes",dishes);n.putInt("meals",flags);
        progress(p,CHEF,flags==7?dishes.size():Math.min(11,dishes.size()));
    }
    @SubscribeEvent public static void smelt(PlayerEvent.ItemSmeltedEvent e){
        if(e.getEntity() instanceof ServerPlayer p){unique(p,SMELT,id(e.getSmelting()));recipe(p,e.getSmelting());}
    }
    @SubscribeEvent public static void anvil(AnvilRepairEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var in=e.getLeft();var out=e.getOutput();
        if(in.isDamageableItem()&&in.getDamageValue()>in.getMaxDamage()*.9&&out.is(in.getItem())
           &&out.getDamageValue()<=out.getMaxDamage()/2)unique(p,REPAIR,id(in));
    }
    @SubscribeEvent public static void trade(TradeWithVillagerEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var n=data(p);var v=e.getAbstractVillager();var offer=e.getMerchantOffer();
        int kinds=n.getInt("kinds")|(offer.getResult().is(Items.EMERALD)?1:2);
        var trades=n.getCompound("merchants");
        if(trades.size()<10)trades.putBoolean(v.getStringUUID(),true);
        n.put("merchants",trades);n.putInt("kinds",kinds);
        progress(p,TRADE,kinds==3?trades.size():Math.min(9,trades.size()));
        if(has(p,TRADE)){
            String note=v.blockPosition().toShortString()+"  "+offer.getCostA().getHoverName().getString()+" ×"+offer.getCostA().getCount()+" → "+offer.getResult().getHoverName().getString();
            if(!note.equals(n.getString("trade0"))){
                for(int i=4;i>0;i--)n.putString("trade"+i,n.getString("trade"+(i-1)));
                n.putString("trade0",note);
            }
        }
    }
    @SubscribeEvent public static void tamed(AnimalTameEvent e){
        if(e.getTamer() instanceof ServerPlayer p&&e.getAnimal() instanceof AbstractHorse h)unique(p,HORSE,h.getStringUUID());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void breed(BabyEntitySpawnEvent e){
        if(e.getChild()==null)return;
        ServerPlayer first=null;
        for(var parent:List.of(e.getParentA(),e.getParentB())){
            if(parent instanceof Animal a&&a.getLoveCause()!=null){
                var p=a.getLoveCause();
                unique(p,BREED,BuiltInRegistries.ENTITY_TYPE.getKey(parent.getType()).toString());
                if(has(p,BREED))first=p;
            }
        }
        if(first==null && e.getCausedByPlayer() instanceof ServerPlayer p){
            unique(p,BREED,BuiltInRegistries.ENTITY_TYPE.getKey(e.getParentA().getType()).toString());
            if(has(p,BREED))first=p;
        }
        if(first!=null){
            e.getChild().getPersistentData().putBoolean("tnc.raised",true);
            if(first.getRandom().nextFloat()<.4f&&data(first).getLong("feedAt")>now(first)){
                var feed=ItemStack.of(data(first).getCompound("feed"));
                if(!feed.isEmpty()&&e.getParentA() instanceof Animal a&&a.isFood(feed)){
                    first.getInventory().placeItemBackInInventory(feed);data(first).remove("feedAt");
                }
            }
        }
    }
    @SubscribeEvent public static void grow(LivingEvent.LivingTickEvent e){
        if(e.getEntity() instanceof net.minecraft.world.entity.AgeableMob a&&!a.level().isClientSide&&a.getAge()==-24000
                &&a.getPersistentData().getBoolean("tnc.raised"))a.setAge(-15600);
    }
    @SubscribeEvent public static void animal(PlayerInteractEvent.EntityInteract e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!(e.getTarget() instanceof Animal a))return;
        var s=e.getItemStack();
        if(a.isFood(s)&&has(p,BREED)&&!p.isCreative()&&s.getTag()==null&&!s.isEmpty()){
            data(p).put("feed",s.copyWithCount(1).save(new net.minecraft.nbt.CompoundTag()));
            data(p).putLong("feedAt",now(p)+600);
        }
        if(a instanceof AbstractHorse h&&h.getHealth()<h.getMaxHealth()&&h.isFood(s))
            {data(p).putInt("fedHorse",h.getId());data(p).putFloat("horseHP",h.getHealth());}
    }
    @SubscribeEvent public static void fish(ItemFishedEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||owned(p,FISH))return;
        var n=data(p);var b=p.level().getBiome(e.getHookEntity().blockPosition());
        int flag=b.is(BiomeTags.IS_RIVER)?1:b.is(BiomeTags.IS_DEEP_OCEAN)?8:b.is(BiomeTags.IS_BEACH)||b.is(BiomeTags.IS_OCEAN)?4:
            b.unwrapKey().map(k->k.location().getPath().contains("swamp")).orElse(false)?2:0;
        var set=n.getCompound("fishItems");
        for(var s:e.getDrops())if(s.is(ItemTags.FISHES)||id(s).contains("fish")){
            n.putInt("waters",n.getInt("waters")|flag);if(set.size()<6)set.putBoolean(id(s),true);
        }
        n.put("fishItems",set);
        int goal=Math.min(6,BuiltInRegistries.ITEM.getTag(ItemTags.FISHES).map(a->a.size()).orElse(4));
        progress(p,FISH,n.getInt("waters")==15&&set.size()>=goal?6:Math.min(5,set.size()));
    }
    @SubscribeEvent public static void placed(BlockEvent.EntityPlaceEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var b=e.getPlacedBlock();var pos=e.getPos();
        if(plants(b))remember(p,"farm",pos);
        if(b.is(Blocks.LIGHTNING_ROD))remember(p,"rods",pos);
        if(b.is(Blocks.PISTON)||b.is(Blocks.STICKY_PISTON)||b.is(Blocks.DISPENSER)||b.is(Blocks.REDSTONE_LAMP)||b.is(Blocks.NOTE_BLOCK))
            remember(p,"circuits",pos);
        if(b.is(Blocks.TORCH)||b.is(Blocks.WALL_TORCH)){
            var n=data(p);
            for(int i=4;i>0;i--)n.putLong("torch"+i,n.getLong("torch"+(i-1)));
            n.putLong("torch0",pos.asLong());n.putString("torchDim",p.level().dimension().location().toString());
        }
    }
    private static void remember(ServerPlayer p,String key,BlockPos pos){
        var n=data(p);var set=n.getCompound(key);
        if(set.size()>=256)set.remove(set.getAllKeys().iterator().next());
        set.putLong(point(p,pos),pos.asLong());n.put(key,set);
    }
    public static void strike(ServerLevel l,BlockPos pos){
        if(SkyWeather.titleSeason(l)!=1)return;
        for(var p:l.players()){
            var n=data(p);
            if(n.getCompound("rods").contains(point(p,pos))&&!n.getBoolean("struck")){
                add(p,THUNDER);n.putBoolean("struck",true);
            }
            if(has(p,THUNDER)&&pos.closerToCenterThan(p.position(),32))TitleEffects.point(p,pos,"引雷针");
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void broken(BlockEvent.BreakEvent e){
        if(!(e.getPlayer() instanceof ServerPlayer p)||p.isCreative())return;
        var b=e.getState();var pos=e.getPos();var level=p.serverLevel();var n=data(p);
        if(b.is(Tags.Blocks.ORES)){
            unique(p,ORE,key(b).replace("deepslate_",""));
            if(has(p,ORE))for(var side:Direction.values())if(level.getBlockState(pos.relative(side)).is(b.getBlock())){
                hint(p,"✦  附近还有同类矿石");break;
            }
        }
        if(b.getBlock() instanceof CropBlock crop&&crop.isMaxAge(b)){
            var set=n.getCompound("farm");
            if(set.contains(point(p,pos))&&CROPS.contains(crop))unique(p,HARVEST,key(b));
            set.remove(point(p,pos));
            if(has(p,HARVEST)&&p.getRandom().nextFloat()<.2f)Block.popResource(level,pos,new ItemStack(crop.asItem()));
        }
        if(has(p,AUTUMN)&&SkyWeather.titleSeason(level)==2&&b.is(BlockTags.FLOWERS)&&p.getRandom().nextFloat()<.25f)
            Block.popResource(level,pos,new ItemStack(b.getBlock()));
    }
    @SubscribeEvent public static void crop(net.minecraftforge.event.level.BlockEvent.CropGrowEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel l))return;
        var b=l.getBlockState(e.getPos());
        if(b.getBlock() instanceof CropBlock crop&&!crop.isMaxAge(b)&&l.random.nextFloat()<.25f){
            for(var p:l.players())if(has(p,HARVEST)&&e.getPos().closerToCenterThan(p.position(),16)){
                l.setBlockAndUpdate(e.getPos(),crop.getStateForAge(crop.getAge(b)+1));break;
            }
        }
    }

    @SubscribeEvent public static void visit(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p)||e.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND)return;
        var pos=e.getPos();var l=p.serverLevel();var b=l.getBlockState(pos);var n=data(p);
        int phase=SkyWeather.titlePhase(l);
        if(phase>=0&&phase<3&&b.is(BlockTags.FLOWERS)&&l.getBiome(pos).is(BiomeTags.IS_FOREST)){
            int idx=count(p,SPRING);
            unique(p,SPRING,area(p,pos));
            if(count(p,SPRING)>idx){
                n.putString("flower"+idx,b.getBlock().getName().getString()+" "+pos.toShortString());
                hint(p,"已记录花期 · "+count(p,SPRING)+"/3");
            }
        }
        if(phase>=6&&phase<=8&&b.is(BlockTags.LOGS)){
            if(phase==6&&!point(p,pos).equals(n.getString("tree"))){
                n.putString("tree",point(p,pos));n.remove("seen_autumn");progress(p,AUTUMN,0);
            }
            if(point(p,pos).equals(n.getString("tree"))){
                unique(p,AUTUMN,"phase"+phase);hint(p,"已记录叶色 · "+count(p,AUTUMN)+"/3");
            }
        }
        if(l.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest&&!p.isSpectator()
                &&chest.saveWithoutMetadata().contains("LootTable")){
            n.putLong("chestAt",now(p)+1);n.putLong("chestPos",pos.asLong());
        }
        if(has(p,REDSTONE)&&p.isHolding(Items.REDSTONE)&&p.isShiftKeyDown()){
            n.putLong("linePos",pos.asLong());hint(p,"标记线路 "+pos.toShortString());
        }
    }
    @SubscribeEvent public static void opened(PlayerContainerEvent.Open e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var n=data(p);
        if(n.getLong("chestAt")!=now(p)+1)return;
        n.remove("chestAt");var pos=BlockPos.of(n.getLong("chestPos"));
        if(!(p.level().getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest)
                ||chest.saveWithoutMetadata().contains("LootTable"))return;
        if(p.hasEffect(TNEffects.CONCEALMENT.get()))unique(p,STEALTH,area(p,pos));
        if(has(p,LUCK)&&p.getRandom().nextFloat()<.2f)
            p.getInventory().placeItemBackInInventory(new ItemStack(Items.BREAD,3));
        if(has(p,JINX)){
            boolean ok=chest.isEmpty();
            if(!ok&&p.getRandom().nextFloat()<.2f)for(int i=0;i<chest.getContainerSize();i++){
                var item=chest.getItem(i);
                if((item.is(Items.BREAD)||item.is(Items.APPLE)||item.is(Items.COAL))&&!item.hasTag()){
                    chest.removeItem(i,1);ok=true;break;
                }
            }
            if(ok){
                var tag=new ItemStack(Items.PAPER);tag.getOrCreateTag().putBoolean("tnc.jinx",true);
                tag.setHoverName(net.minecraft.network.chat.Component.literal("晦气签"));
                p.getInventory().placeItemBackInInventory(tag);
            }
        }
    }
    @SubscribeEvent public static void use(PlayerInteractEvent.RightClickItem e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var s=e.getItemStack();var n=data(p);
        if(s.is(Items.PAPER)&&s.hasTag()&&s.getTag().getBoolean("tnc.jinx")&&s.getCount()>=3){
            s.shrink(3);
            var banner=new ItemStack(Items.BLACK_BANNER);
            banner.setHoverName(net.minecraft.network.chat.Component.literal("破伞 · 霉运纪念旗"));
            p.getInventory().placeItemBackInInventory(banner);
        }
        if(s.is(Items.COMPASS)&&has(p,WANDER)){
            int i=(n.getInt("camp")+1)%3;
            n.putInt("camp",i);
            if(p.isShiftKeyDown()){
                n.putString("campDim"+i,p.level().dimension().location().toString());
                n.putLong("campPos"+i,p.blockPosition().asLong());hint(p,"已记录营地 "+(i+1));
            }else if(!n.contains("campPos"+i))hint(p,"空营地 "+(i+1)+" · 潜行右键记录");
        }
    }
    @SubscribeEvent public static void share(PlayerInteractEvent.EntityInteract e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!(e.getTarget() instanceof ServerPlayer friend)
            ||!p.isShiftKeyDown()||friend.isSpectator()||p==friend)return;
        var s=e.getItemStack();var n=data(p);
        if(s.is(Items.COMPASS)&&has(friend,WANDER)&&p.isAlliedTo(friend)){
            var other=data(friend);int i=other.getInt("camp"),j=n.getInt("camp");
            if(p.level().dimension().location().toString().equals(other.getString("campDim"+i))){
                n.putLong("campPos"+j,other.getLong("campPos"+i));n.putString("campDim"+j,other.getString("campDim"+i));
                hint(p,"已抄录营地 "+(j+1));
            }
        }
        if(!s.isEdible()||friend.getFoodData().getFoodLevel()>=6||!friend.isAlive())return;
        // Only give ordinary, beneficial food. Never make other players consume potions or custom effects.
        var food=s.getFoodProperties(friend);
        if(food==null||!food.getEffects().isEmpty()||s.hasTag()||s.is(Items.CHORUS_FRUIT)
                ||s.is(Items.SPIDER_EYE)||!ready(friend,"meal_cd",1200))return;
        friend.getFoodData().eat(food.getNutrition(),food.getSaturationModifier());
        if(!p.isCreative())s.shrink(1);
        if(has(p,FOOD)){friend.getFoodData().eat(4,.5f);friend.heal(4);}
        add(p,FOOD);hint(friend,p.getScoreboardName()+" 给你送了食物");
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);e.setCanceled(true);
    }
    @SubscribeEvent public static void eaten(LivingEntityUseItemEvent.Finish e){
        if(e.getEntity() instanceof ServerPlayer p&&has(p,CHEF)&&e.getItem().isEdible()
            &&id(e.getItem()).matches(".*(cooked|baked|stew|soup|pie|bread|salad|roast|steak).*"))
            p.getFoodData().eat(2,.5f);
    }
    private static void home(ServerPlayer p){
        var n=data(p);var l=p.serverLevel();long day=l.getDayTime()/24000;
        if(n.getLong("night")==day+1)return;
        var pos=p.blockPosition();boolean door=false,table=false,light=false;
        for(var x:BlockPos.betweenClosed(pos.offset(-5,-2,-5),pos.offset(5,4,5))){
            var b=l.getBlockState(x);door|=b.is(BlockTags.DOORS);table|=b.is(Blocks.CRAFTING_TABLE);
            light|=b.getLightEmission(l,x)>0;
            if(door&&table&&light){
                progress(p,HOME,n.getLong("night")==day?count(p,HOME)+1:1);
                n.putLong("night",day+1);break;
            }
        }
    }
    private static int walked(ServerPlayer p){
        var stats=p.getStats();var custom=net.minecraft.stats.Stats.CUSTOM;
        return stats.getValue(custom.get(net.minecraft.stats.Stats.WALK_ONE_CM))
            +stats.getValue(custom.get(net.minecraft.stats.Stats.SPRINT_ONE_CM))
            +stats.getValue(custom.get(net.minecraft.stats.Stats.CROUCH_ONE_CM));
    }
    static void tick(ServerPlayer p){
        var n=data(p);var l=p.serverLevel();var pos=p.blockPosition();var a=active(p);
        var old=BlockPos.of(n.getLong("prev"));var dim=l.dimension().location().toString();
        boolean local=dim.equals(n.getString("dim"))&&old.distSqr(pos)<32*32;
        n.putLong("prev",pos.asLong());n.putString("dim",dim);
        if(!owned(p,WANDER)&&p.onGround()){
            String biome=l.getBiome(pos).unwrapKey().map(k->k.location().toString()).orElse("");
            if(!biome.equals(n.getString("biome"))||!local){
                n.putInt("steps",0);n.putString("biome",biome);
            }
            if(!old.equals(pos))n.putInt("steps",n.getInt("steps")+1);
            if(n.getInt("steps")==30)unique(p,WANDER,biome);
        }
        if(n.contains("fedHorse")){
            if(l.getEntity(n.getInt("fedHorse")) instanceof AbstractHorse h&&h.getHealth()>n.getFloat("horseHP"))
                unique(p,HORSE,h.getStringUUID());
            n.remove("fedHorse");
        }
        if(a==HORSE)for(var h:l.getEntitiesOfClass(AbstractHorse.class,p.getBoundingBox().inflate(9)))
            if(h.isBaby()&&h.distanceToSqr(p)>6)h.getNavigation().moveTo(p,1);
        int weather=SkyWeather.titleWeather(l);
        if(weather==0)n.remove("struck");
        if(!owned(p,SNOW)){
            int walked=walked(p);
            if(!local||weather!=4)n.remove("trek");
            else if(l.canSeeSky(pos))n.putInt("trek",n.getInt("trek")+Math.max(0,Math.min(1600,walked-n.getInt("walk"))));
            else if(n.getInt("trek")>=30000&&l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,pos)>0)add(p,SNOW);
            n.putInt("walk",walked);
        }
        if(p.isSleeping()&&!owned(p,HOME))home(p);
        if(!owned(p,REDSTONE)){
            var wires=n.getCompound("circuits");
            for(String k:wires.getAllKeys()){
                var x=BlockPos.of(wires.getLong(k));
                if(!k.startsWith(dim+"/")||!x.closerThan(pos,32)||!l.hasChunkAt(x)||!l.hasNeighborSignal(x))continue;
                var b=l.getBlockState(x);
                if(b.is(Blocks.PISTON)||b.is(Blocks.STICKY_PISTON))unique(p,REDSTONE,"piston");
                if(b.is(Blocks.REDSTONE_LAMP)||b.is(Blocks.NOTE_BLOCK)||b.is(Blocks.DISPENSER))unique(p,REDSTONE,key(b));
            }
        }
        if(p.getVehicle() instanceof Boat boat&&boat.getControllingPassenger()==p){
            for(var rider:boat.getPassengers())if(rider instanceof ServerPlayer other&&other!=p){
                if(boat.isInWater())data(other).putString("sailor",p.getStringUUID());
            }
        }else if(!p.isPassenger()&&p.onGround()&&!p.isInWater()&&n.contains("sailor")){
            for(var q:l.players())if(q.getStringUUID().equals(n.getString("sailor"))&&q.distanceToSqr(p)<144)
                unique(q,BOAT,p.getStringUUID());
            n.remove("sailor");
        }
        if(!owned(p,TORCH)||a==RESCUE||a==TORCH)for(var q:l.players()){
            if(q==p||q.isSpectator()||p.distanceToSqr(q)>32*32||!p.isAlliedTo(q))continue;
            if(a==RESCUE&&q.getHealth()<q.getMaxHealth()*.25f)TitleEffects.point(p,q.blockPosition(),"濒危 "+q.getScoreboardName());
            if(q.distanceToSqr(p)>144)continue;
            if(pos.getY()<l.getSeaLevel()-10&&!l.canSeeSky(pos)&&!l.canSeeSky(q.blockPosition())){
                if(!n.contains("cave")){n.putString("cave",area(p,pos));n.putString("miner",q.getStringUUID());}
            }else if(l.canSeeSky(pos)&&l.canSeeSky(q.blockPosition())&&q.getStringUUID().equals(n.getString("miner"))){
                unique(p,TORCH,n.getString("cave"));n.remove("cave");n.remove("miner");
            }
        }
    }
}
