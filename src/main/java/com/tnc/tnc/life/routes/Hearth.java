package com.tnc.tnc.life.routes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import com.tnc.tnc.production.MagicForgeBlockEntity;
import com.tnc.tnc.magic.MagicStone;
import static com.tnc.tnc.life.routes.RouteContent.item;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="tnc")
public final class Hearth {
    static void register(){
        for(String id:List.of("dew_flask","cloudy_flask","dew_broom","mana_crock","blank_seal","dew_seal"))
            RouteContent.GOODS.put(id,RouteContent.ITEMS.register(id,()->id.equals("dew_seal")?new Seal():new Item(new Item.Properties().stacksTo(id.equals("blank_seal")?16:1))));
    }
    static boolean standalone(RouteKind k){return switch(k){case ARTIFICIAL_SUN,WORLD_ROOT,TRAP,SHELL_NUT,GAUGE_FLOWER,SPILLWAY,CALM_BED,MORTAR,MILL,BLOOD,WAX,KILN,CHIME->true;default->false;};}
    static void say(Player p,String msg){p.displayClientMessage(Component.literal(msg),true);}
    static void give(Player p,ItemStack s){if(!p.getInventory().add(s))p.drop(s,false);}
    static void sound(ServerLevel l,BlockPos at,SoundEvent s,float pitch){l.playSound(null,at,s,SoundSource.BLOCKS,.6f,pitch);}
    static class Seal extends Item{
        Seal(){super(new Properties().stacksTo(4));}
        public int getUseDuration(ItemStack s){return 40;}
        public UseAnim getUseAnimation(ItemStack s){return UseAnim.DRINK;}
        public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
            if(!l.isClientSide){var t=p.getPersistentData();t.putDouble("WaxX",p.getX());t.putDouble("WaxY",p.getY());t.putDouble("WaxZ",p.getZ());t.putInt("WaxHit",p.getLastHurtByMobTimestamp());}
            p.startUsingItem(hand);return InteractionResultHolder.consume(p.getItemInHand(hand));
        }
        public void onUseTick(Level l,LivingEntity e,ItemStack s,int left){
            var t=e.getPersistentData();
            if(!l.isClientSide&&(e.hurtTime>0||t.getInt("WaxHit")!=e.getLastHurtByMobTimestamp()||e.distanceToSqr(t.getDouble("WaxX"),t.getDouble("WaxY"),t.getDouble("WaxZ"))>.01))e.stopUsingItem();
        }
        public ItemStack finishUsingItem(ItemStack s,Level l,LivingEntity e){
            if(e instanceof ServerPlayer p&&restore(p,24))s.shrink(1);return s;
        }
    }
    static boolean restore(ServerPlayer p,int amount){
        var m=MagicStone.getOrNull(p);if(m==null)return false;
        int before=m.getMana();m.addMana(amount);
        if(m.getMana()<=before)return false;
        com.tnc.tnc.network.MagicStoneNetwork.syncTo(p);return true;
    }
    static final Map<ServerLevel,Map<Long,Long>> picked=new WeakHashMap<>();
    static final Map<ServerLevel,Long> rain=new WeakHashMap<>();
    @SubscribeEvent public static void weather(net.minecraftforge.event.TickEvent.LevelTickEvent e){
        if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END||!(e.level instanceof ServerLevel l))return;
        long now=l.getGameTime();
        if(l.isRaining())rain.put(l,now);
        if(now%1200==0&&picked.containsKey(l))picked.get(l).values().removeIf(v->v<=now);
    }
    static int dew(ServerLevel l,BlockPos pos){
        if(!l.hasChunkAt(pos))return 0;
        var b=l.getBlockState(pos);
        if(b.is(Blocks.SHROOMLIGHT)||b.is(Blocks.GLOW_LICHEN))return 12;
        return (b.is(BlockTags.FLOWERS)||b.is(Blocks.GRASS)||b.is(Blocks.FERN))&&l.canSeeSky(pos.above())?6:0;
    }
    @SubscribeEvent public static void gather(PlayerInteractEvent.RightClickBlock e){
        var p=e.getEntity();boolean broom=e.getItemStack().is(item("dew_broom"));
        var stack=broom?p.getOffhandItem():e.getItemStack();
        if(!stack.is(Items.GLASS_BOTTLE)&&!stack.is(item("dew_flask")))return;
        var pos=e.getPos();var state=e.getLevel().getBlockState(pos);
        if(!state.is(BlockTags.FLOWERS)&&!state.is(Blocks.FERN)&&!state.is(Blocks.GRASS)&&!state.is(Blocks.SHROOMLIGHT)&&!state.is(Blocks.GLOW_LICHEN))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getLevel() instanceof ServerLevel l))return;
        long now=l.getGameTime();
        if(!l.dimensionType().hasSkyLight()||l.isRaining()||l.getDayTime()%24000>=3600&&now-rain.getOrDefault(l,-99999L)>2400){say(p,"等到日出后三分钟，或雨停后两分钟");return;}
        var seen=picked.computeIfAbsent(l,k->new HashMap<>());
        int before=amount(stack,"Dew"),total=before,r=broom?1:0;
        for(var at:BlockPos.betweenClosed(pos.offset(-r,0,-r),pos.offset(r,0,r))){
            int m=dew(l,at);
            if(m==0||total+m>60||seen.getOrDefault(at.asLong(),-1L)>now||!l.mayInteract(p,at))continue;
            seen.put(at.asLong(),now+3600);total+=m;
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW,at.getX()+.5,at.getY()+.6,at.getZ()+.5,5,.2,.15,.2,.02);
        }
        if(total>before){
            if(stack.is(Items.GLASS_BOTTLE)){
                var bottle=new ItemStack(item("dew_flask"));bottle.getOrCreateTag().putInt("Dew",total);
                stack.shrink(1);if(stack.isEmpty())p.setItemInHand(broom?InteractionHand.OFF_HAND:e.getHand(),bottle);else give(p,bottle);
            }else stack.getOrCreateTag().putInt("Dew",total);
            sound(l,pos,SoundEvents.BOTTLE_FILL,1.3f);
        }
        say(p,"晨露 "+total+" / 60 M");
    }
    static int amount(ItemStack s,String type){
        if(!s.is(item("mana_crock"))&&!s.is(item(type.equals("Dew")?"dew_flask":"cloudy_flask")))return 0;
        return s.hasTag()?Math.min(60,Math.max(0,s.getTag().getInt(type))):0;
    }
    static void drain(ServerPlayer p,InteractionHand h,String key,int count){
        var s=p.getItemInHand(h);int rest=amount(s,key)-count;
        if(rest==0&&!s.is(item("mana_crock")))p.setItemInHand(h,new ItemStack(Items.GLASS_BOTTLE));
        else s.getOrCreateTag().putInt(key,rest);
        say(p,"注入 "+count+" M · 余 "+rest+" M");
    }
    static String liquid(ItemStack s){return amount(s,"Dew")>0?"Dew":"Cloudy";}
    public static boolean forge(ServerPlayer p,MagicForgeBlockEntity f,InteractionHand h){
        var s=p.getItemInHand(h);
        if(s.isEmpty()&&p.isShiftKeyDown()){say(p,f.injectMana(p,f.getBlockPos()));return true;}
        String key=liquid(s);int m=amount(s,key);if(m==0)return false;
        if(!f.formed()){say(p,f.firstIssueMessage());return true;}
        int n=Math.min(m,MagicForgeBlockEntity.MAX_CHARGE-f.charge());
        if(n>0){f.addCharge(n);drain(p,h,key,n);}return true;
    }
    static int yieldOf(ItemStack s){
        if(s.hasTag())return 0;
        if(s.is(Items.WHEAT_SEEDS)||s.is(Items.BEETROOT_SEEDS)||s.is(Items.PUMPKIN_SEEDS)||s.is(Items.MELON_SEEDS))return 2;
        if(s.is(Items.ROTTEN_FLESH)||s.is(Items.DEAD_BUSH))return 4;
        return s.is(Items.AMETHYST_SHARD)?8:0;
    }
    static void crank(ServerLevel l,RouteNodeEntity n){
        var d=n.getPersistentData();var pos=n.getBlockPos();long now=l.getGameTime();
        var p=n.manualPlayer==null?null:l.getServer().getPlayerList().getPlayer(n.manualPlayer);
        var in=n.inventory.getItem(0);int value=yieldOf(in);
        if(value==0||n.mana+value>60||p==null||!n.mayUse(p)||p.distanceToSqr(Vec3.atCenterOf(pos))>16||!p.getMainHandItem().isEmpty()||n.manualUntil<now){
            if(d.contains("Turn")){d.remove("Turn");n.setChanged();l.sendBlockUpdated(pos,n.getBlockState(),n.getBlockState(),2);}return;
        }
        if(!d.contains("Turn")){
            d.putLong("Turn",now);l.sendBlockUpdated(pos,n.getBlockState(),n.getBlockState(),2);
            sound(l,pos,SoundEvents.GRINDSTONE_USE,.75f);
        }
        if(now-d.getLong("Turn")>=40){
            n.inventory.removeItem(0,1);n.receive(value);d.remove("Turn");n.setChanged();
            say(p,"浑浊魔力 "+n.mana+" / 60 M");sound(l,pos,SoundEvents.BOTTLE_FILL,.8f);
        }
    }
    static boolean use(ServerPlayer p,RouteNodeEntity n,InteractionHand h){
        var s=p.getItemInHand(h);var k=n.kind();var d=n.getPersistentData();var inv=n.inventory;var in=inv.getItem(0);
        var l=p.serverLevel();var pos=n.getBlockPos();boolean shift=p.isShiftKeyDown();
        if(s.is(item("mana_crock"))&&amount(p.getOffhandItem(),"Dew")>0&&h==InteractionHand.MAIN_HAND&&p.getOffhandItem().is(item("dew_flask"))){
            int m=Math.min(60-amount(s,"Dew"),amount(p.getOffhandItem(),"Dew"));
            if(m>0){s.getOrCreateTag().putInt("Dew",m+amount(s,"Dew"));drain(p,InteractionHand.OFF_HAND,"Dew",m);}return true;
        }
        if(k==RouteKind.MILL||k==RouteKind.BLOOD){
            if(s.is(Items.GLASS_BOTTLE)||s.is(item("mana_crock"))){
                int old=amount(s,"Cloudy");int m=n.extract(60-old);
                if(m>0){
                    if(s.is(Items.GLASS_BOTTLE)){
                        s.shrink(1);var out=new ItemStack(item("cloudy_flask"));out.getOrCreateTag().putInt("Cloudy",m);
                        if(s.isEmpty())p.setItemInHand(h,out);else give(p,out);
                    }else s.getOrCreateTag().putInt("Cloudy",old+m);
                }
                say(p,"接出 "+m+" M · 剩余 "+n.mana+" M");return true;
            }
            if(k==RouteKind.BLOOD){
                if(shift)d.putInt("Mode",(d.getInt("Mode")+1)%3);
                n.setChanged();say(p,"血契池 · "+new String[]{"关闭","仅本人","成年牲畜与常见敌怪"}[d.getInt("Mode")]+" · "+n.mana+" M · 潜行切换");return true;
            }
            if(shift&&s.isEmpty())give(p,inv.removeItem(0,64));
            else if(yieldOf(s)>0&&(in.isEmpty()||ItemStack.isSameItemSameTags(s,in))&&in.getCount()<in.getMaxStackSize()){
                if(in.isEmpty())inv.setItem(0,s.split(1));else{in.grow(1);s.shrink(1);}
            }
            say(p,"磨腔 "+n.mana+"/60 M · 投料 "+inv.getItem(0).getCount()+" · 空手按住两秒，玻璃瓶接取");n.setChanged();return true;
        }
        if(k==RouteKind.SAWMILL||k==RouteKind.IDOL||k==RouteKind.NIGHTLIGHT||k==RouteKind.WAX){
            String key=k==RouteKind.SAWMILL?liquid(s):"Dew";int m=amount(s,key);
            if(m>0){int add=n.receive(m);if(add>0)drain(p,h,key,add);else say(p,"魔力已满");return true;}
        }
        if(k==RouteKind.SAWMILL&&shift&&s.isEmpty()){
            var magic=MagicStone.getOrNull(p);int m=magic==null?0:Math.min(25,Math.min(magic.getMana(),k.capacity-n.mana));
            if(m>0&&magic.spendMana(m)){n.receive(m);com.tnc.tnc.network.MagicStoneNetwork.syncTo(p);}
            say(p,"锯台 "+n.mana+" M");return true;
        }
        if(k==RouteKind.WAX){
            if(s.is(item("blank_seal"))&&n.spend(30)){s.shrink(1);give(p,new ItemStack(item("dew_seal")));}
            else if(s.is(Items.HONEYCOMB)&&in.isEmpty())inv.setItem(0,s.split(1));
            else if(s.is(item("loom_filament"))&&in.is(Items.HONEYCOMB)){
                inv.removeItem(0,1);s.shrink(1);give(p,new ItemStack(item("blank_seal"),2));sound(l,pos,SoundEvents.PISTON_CONTRACT,1.2f);
            }else if(shift&&s.isEmpty())give(p,inv.removeItem(0,1));
            say(p,"蜂蜜脾 → 魔法丝线 → 空蜡印 · 每枚注露 30 M · 余 "+n.mana+" M");n.setChanged();return true;
        }
        if(k==RouteKind.IDOL){
            if(shift)d.putBoolean("Focus",!d.getBoolean("Focus"));n.setChanged();
            say(p,(d.getBoolean("Focus")?"冥想":"疗愈")+" · "+n.mana+" M · 潜行切换");return true;
        }
        if(k==RouteKind.KILN){
            if(s.isEmpty()&&!inv.getItem(4).isEmpty())give(p,inv.removeItem(4,1));
            else if(d.getInt("Heat")>=60&&inv.getItem(4).isEmpty()&&!s.hasTag()){
                var out=l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,new SimpleContainer(s),l);
                if(out.isPresent()&&(s.is(Items.CLAY_BALL)||s.isEdible())){
                    var result=out.get().assemble(new SimpleContainer(s),l.registryAccess());
                    if(result.isEdible()||result.is(Items.BRICK)){inv.setItem(4,result);s.shrink(1);d.putInt("Heat",0);sound(l,pos,SoundEvents.FIRE_EXTINGUISH,1.5f);}
                }
            }
            say(p,"余热 "+d.getInt("Heat")+"/60 · "+(inv.getItem(4).isEmpty()?"贴排烟顶，放生食或黏土球":"空手取出"));n.setChanged();return true;
        }
        if(k==RouteKind.CHIME){
            if(shift)d.putDouble("Base",Math.max(.01,d.getDouble("Score")));else d.putBoolean("Silent",!d.getBoolean("Silent"));
            say(p,shift?"已记录命中效率":d.getBoolean("Silent")?"风铃静音":"风铃开启");n.setChanged();return true;
        }
        return false;
    }
    public static void heat(ServerLevel l,MagicForgeBlockEntity f,int paid){
        var top=f.getBlockPos().relative(f.front().getOpposite()).above();
        for(var side:Direction.Plane.HORIZONTAL){
            var at=top.relative(side);
            if(l.hasChunkAt(at)&&l.getBlockEntity(at) instanceof RouteNodeEntity n&&n.kind()==RouteKind.KILN&&n.mayUseOwner(f.owner())){
                var t=n.getPersistentData();t.putInt("Heat",Math.min(60,t.getInt("Heat")+paid));n.setChanged();break;
            }
        }
    }
    static void tick(ServerLevel l,RouteNodeEntity n){
        var pos=n.getBlockPos();var t=n.getPersistentData();long now=l.getGameTime(),day=now/24000;
        if(n.kind()==RouteKind.BLOOD&&now%40==0&&n.mana<=112){
            int mode=t.getInt("Mode");if(mode==0)return;
            if(t.getLong("Day")!=day){t.putLong("Day",day);t.putInt("Yield",0);}
            if(t.getInt("Yield")>=120)return;
            for(var e:l.getEntitiesOfClass(LivingEntity.class,new AABB(pos).inflate(0,.25,0))){
                if(mode==1?!(e instanceof ServerPlayer p&&n.mayUse(p)&&!p.isCreative()&&!p.isSpectator()):
                    !Set.of(EntityType.COW,EntityType.PIG,EntityType.SHEEP,EntityType.CHICKEN,EntityType.ZOMBIE,EntityType.SKELETON).contains(e.getType())||e.isBaby()||e.hasCustomName())continue;
                var a=e.getPersistentData();float before=e.getHealth();
                if(before-1<e.getMaxHealth()/2||before<=1||e.getAbsorptionAmount()>0)continue;
                if(a.getLong("BloodDay")!=day){a.putLong("BloodDay",day);a.putFloat("BloodTaken",0);}
                if(a.getFloat("BloodTaken")>5)continue;
                if(!e.hurt(l.damageSources().magic(),1))continue;
                float loss=Math.max(0,before-e.getHealth());if(loss<=0)continue;
                a.putFloat("BloodTaken",a.getFloat("BloodTaken")+loss);a.putLong("NoSpring",now+1200);
                int gain=Math.min(120-t.getInt("Yield"),(int)(8*loss));n.receive(gain);t.putInt("Yield",t.getInt("Yield")+gain);break;
            }
        }
        if(n.kind()==RouteKind.IDOL&&now%80==0){
            var nearby=l.getEntitiesOfClass(ServerPlayer.class,new AABB(pos).inflate(5));
            boolean focus=t.getBoolean("Focus");int price=focus?10:12;
            if(n.mana<price)return;
            for(int i=0;i<nearby.size();i++){
                int j=(i+t.getInt("Next"))%nearby.size();var p=nearby.get(j);var a=p.getPersistentData();
                if(p.isSpectator()||!p.isAlive()||a.getLong("NoSpring")>now||a.getLong("SpringTick")==now||p.tickCount-p.getLastHurtByMobTimestamp()<200)continue;
                if(focus){if(!restore(p,8))continue;}else{if(p.getHealth()>=p.getMaxHealth())continue;p.heal(1);}
                a.putLong("SpringTick",now);n.spend(price);t.putInt("Next",j+1);
                l.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1,p.getZ(),5,.3,.5,.3,0);break;
            }
        }
        if(n.kind()==RouteKind.NIGHTLIGHT){
            boolean night=l.isNight();long cycle=l.getDayTime()/24000+1;
            if(night&&t.getLong("Paid")!=cycle&&n.spend(24))t.putLong("Paid",cycle);
            boolean lit=night&&t.getLong("Paid")==cycle;
            if(n.getBlockState().getValue(RouteNodeBlock.LIT)!=lit)l.setBlock(pos,n.getBlockState().setValue(RouteNodeBlock.LIT,lit),3);
            if(lit)wards.computeIfAbsent(l,k->new HashMap<>()).put(pos,now+25);
        }
        if(n.kind()==RouteKind.CHIME){
            var p=l.getServer().getPlayerList().getPlayer(n.owner);
            if(p!=null&&p.level()==l&&p.distanceToSqr(Vec3.atCenterOf(pos))<144){
                var m=MagicStone.getOrNull(p);if(m!=null&&now>=t.getLong("Until"))t.putInt("Start",m.getMana());
            }
        }
    }
    static final Map<ServerLevel,Map<BlockPos,Long>> wards=new WeakHashMap<>();
    @SubscribeEvent public static void ward(net.minecraftforge.event.entity.living.MobSpawnEvent.PositionCheck e){
        if(e.getSpawnType()!=MobSpawnType.NATURAL||!(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy)||!(e.getEntity().level() instanceof ServerLevel l))return;
        var map=wards.get(l);if(map==null)return;
        map.values().removeIf(x->x<l.getGameTime());
        for(var pos:map.keySet())if(pos.distSqr(e.getEntity().blockPosition())<=64&&l.hasChunkAt(pos)&&l.getBlockState(pos).is(RouteContent.NODES.get("night_ward").get())){
            e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);return;
        }
    }
    @SubscribeEvent public static void hit(net.minecraftforge.event.entity.living.LivingHurtEvent e){
        if(!(e.getSource().getEntity() instanceof ServerPlayer p)||!net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().getType()).getNamespace().equals("dummmmmmy"))return;
        var l=p.serverLevel();var pos=e.getEntity().blockPosition();
        for(var at:BlockPos.betweenClosed(pos.offset(-2,-2,-2),pos.offset(2,2,2))){
            if(!l.hasChunkAt(at)||!(l.getBlockEntity(at) instanceof RouteNodeEntity n)||n.kind()!=RouteKind.CHIME||!n.mayUse(p))continue;
            var d=n.getPersistentData();long now=l.getGameTime();
            if(now>=d.getLong("Until")){d.putLong("Until",now+200);d.putInt("Hits",0);d.putFloat("Damage",0);}
            d.putInt("Hits",d.getInt("Hits")+1);d.putFloat("Damage",d.getFloat("Damage")+e.getAmount());
            var m=MagicStone.getOrNull(p);int cost=m==null?0:Math.max(0,d.getInt("Start")-m.getMana());
            double score=100*d.getFloat("Damage")/Math.max(1,cost);d.putDouble("Score",score);
            if(!d.getBoolean("Silent"))sound(l,at,SoundEvents.AMETHYST_BLOCK_CHIME,score>d.getDouble("Base")*1.1?1.6f:score<d.getDouble("Base")*.9?.6f:1);
            say(p,String.format("十秒 · %d 击 · %.1f 伤害 · 净耗 %d M · 百魔 %s",d.getInt("Hits"),d.getFloat("Damage"),cost,cost==0?"—":String.format("%.1f",score)));break;
        }
    }
}
