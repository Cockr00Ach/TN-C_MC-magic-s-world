package com.tnc.tnc.life.routes;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.tnc.tnc.life.routes.RouteContent.item;

@Mod.EventBusSubscriber(modid="tnc")
public final class RootWorks {
    @SubscribeEvent public static void combat(net.minecraftforge.event.entity.living.LivingDamageEvent e){
        if(e.getAmount()<=0)return;
        if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)
            p.getPersistentData().putLong("RealmCombatUntil",p.level().getGameTime()+200);
        if(e.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer attacker)
            attacker.getPersistentData().putLong("RealmCombatUntil",attacker.level().getGameTime()+200);
    }
    static final class RealmBud extends Item {
        final boolean ember;
        RealmBud(boolean fire){super(new Item.Properties().stacksTo(16));ember=fire;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player actor,InteractionHand hand){
            var stack=actor.getItemInHand(hand);
            if(!(actor instanceof net.minecraft.server.level.ServerPlayer p))return InteractionResultHolder.success(stack);
            if(p.isSpectator()||!p.isAlive()||p.isPassenger()||com.tnc.tnc.combat.DownedCombat.isDowned(p))return InteractionResultHolder.fail(stack);
            if(ember){
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE,1200));
                for(var mob:level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,p.getBoundingBox().inflate(4),m->m.isAlive()&&!m.isAlliedTo(p)&&p.hasLineOfSight(m)))
                    mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,80,3));
            }else{
                var l=p.serverLevel();var from=p.getEyePosition();var dir=p.getLookAngle();
                var end=l.clip(new net.minecraft.world.level.ClipContext(from,from.add(dir.scale(8)),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p)).getLocation();
                boolean moved=false;
                for(double i=from.distanceTo(end)-.5;i>=1.5;i-=.5){
                    var v=p.position().add(dir.scale(i));var at=net.minecraft.core.BlockPos.containing(v);
                    if(!l.hasChunkAt(at)||!l.getWorldBorder().isWithinBounds(at)||!RouteAccess.allowed(l,at,p.getUUID())
                        ||!l.getBlockState(at.below()).isFaceSturdy(l,at.below(),Direction.UP)||!l.getFluidState(at).isEmpty()
                        ||!l.noCollision(p,p.getBoundingBox().move(v.subtract(p.position()))))continue;
                    p.teleportTo(v.x,v.y,v.z);p.fallDistance=0;moved=true;break;
                }
                if(!moved){RealmRoots.say(p,"折跃藤找不到安全的落脚处");return InteractionResultHolder.fail(stack);}
            }
            p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,p.getX(),p.getY()+1,p.getZ(),32,.6,.8,.6,.06);
            if(!p.isCreative())stack.shrink(1);
            p.getCooldowns().addCooldown(this,ember?600:120);
            return InteractionResultHolder.consume(stack);
        }
    }
    static void register(){
        for(String key:java.util.List.of("ember_briar","blink_vine"))
            RouteContent.GOODS.put(key,RouteContent.ITEMS.register(key,()->new RealmBud(key.equals("ember_briar"))));
        RouteContent.GOODS.put("tree_desk",RouteContent.ITEMS.register("tree_desk",()->new Item(new Item.Properties())));
        RouteContent.GOODS.put("jaw_winch",RouteContent.ITEMS.register("jaw_winch",JawWinch::new));
        RouteContent.GOODS.put("tree_seal",RouteContent.ITEMS.register("tree_seal",TreeSeal::new));
        RouteContent.GOODS.put("root_port",RouteContent.ITEMS.register("root_port",RootPort::new));
        RouteContent.GOODS.put("travelling_leaf",RouteContent.ITEMS.register("travelling_leaf",TreeLedger.Leaf::new));
        for(String key:"return_pinion star_aegis lightning_rail wind_brake fiend_core stellar_pinion eclipse_lens solar_heart lunar_crown dawn_spark thin_feed root_humus moon_sail trail_pack root_cell moon_resin spring_leaf tide_bead crown_heart crystal_bore flow_fuse pod_seed piercing_seed snaring_seed mist_seed spore_film pulse_core chime_bobbin pod_bud mutant_thorn arcwood_rod arcwood_blank loom_filament rune_vellum sealed_tile amber_varnish pattern_scroll resonance_gel jaw_sample ironwood_winch wet_iron_grit wet_gold_grit pure_iron_crystal pure_gold_crystal warm_slag living_alloy singing_foil ore_dew acid_sac ember_glaze reflux_dew".split(" ")){
            RouteContent.GOODS.put(key,RouteContent.ITEMS.register(key,()->key.equals("reflux_dew")?new Tonic():key.equals("tide_bead")||key.equals("moon_sail")?new GardenRelic(key):new Item(new Item.Properties().stacksTo(key.equals("root_cell")||key.equals("trail_pack")?1:64))));
        }
    }
    static final class Tonic extends Item {
        Tonic(){super(new Item.Properties().stacksTo(16));}
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
            var stack=p.getItemInHand(h);
            if(!l.isClientSide){
                if(p.getPersistentData().getInt("tncReflux")>0||com.tnc.tnc.magic.MagicStone.getOrNull(p)==null)return InteractionResultHolder.fail(stack);
                p.getPersistentData().putInt("tncReflux",200);
                if(!p.getAbilities().instabuild)stack.shrink(1);
                p.getCooldowns().addCooldown(this,200);
            }
            return InteractionResultHolder.sidedSuccess(stack,l.isClientSide);
        }
    }
    @SubscribeEvent public static void drink(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||e.player.level().isClientSide)return;
        var data=e.player.getPersistentData();
        int left=data.getInt("tncReflux");
        if(left<=0)return;
        data.putInt("tncReflux",left-1);
        if(left%20==0&&e.player instanceof net.minecraft.server.level.ServerPlayer p){
            var m=com.tnc.tnc.magic.MagicStone.getOrNull(p);
            if(m!=null)m.addMana(6);
        }
    }
    private record Batch(String result,int count,int cost,int seconds,int first,int second,int third,ItemStack extra){}
    private static ItemStack out(String id){return new ItemStack(item(id));}
    private static boolean clearWater(ServerLevel l,RouteNodeEntity n){
        for(var d:Direction.Plane.HORIZONTAL){
            var p=n.getBlockPos().relative(d);
            if(l.hasChunkAt(p)&&l.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER))return true;
        }
        return false;
    }
    private static Batch recipe(ServerLevel l,RouteNodeEntity n){
        var a=n.inventory.getItem(0);var b=n.inventory.getItem(1);var c=n.inventory.getItem(2);
        switch(n.kind()){
            case PAPER_PRESS:
                if(a.is(item("paper_bark"))&&b.is(item("page_fern_fiber")))return new Batch("rune_vellum",4,16,4,1,1,0,ItemStack.EMPTY);
                n.status="纸皮配旋页丝";break;
            case JAW:
                int cam=JawWinch.mode(n);
                if(a.is(Items.RAW_IRON)||a.is(Items.RAW_GOLD))
                    return new Batch(a.is(Items.RAW_IRON)?"wet_iron_grit":"wet_gold_grit",3,cam==1?36:24,cam==1?4:6,2,0,0,cam==2?out("warm_slag"):ItemStack.EMPTY);
                n.status=new String[]{"原颚","硬颚","软颚"}[cam]+" · 首槽粗铁或粗金 ×2";break;
            case PITCHER:
                if(!l.getBlockState(n.getBlockPos().below()).is(Blocks.MAGMA_BLOCK)){n.status="底座下缺岩浆块";break;}
                if(!clearWater(l,n)){n.status="侧面需要清水";break;}
                if((a.is(item("wet_iron_grit"))||a.is(item("wet_gold_grit")))&&b.is(item("ore_dew"))){
                    boolean loop=n.inventory.getItem(3).is(item("acid_sac"))&&n.getPersistentData().getInt("AcidCycle")==3;
                    return new Batch(a.is(item("wet_iron_grit"))?"pure_iron_crystal":"pure_gold_crystal",3,loop?64:48,12,3,loop?0:1,0,out("warm_slag"));
                }
                n.status="湿矿砂×3、蚀矿蜜露×1，第四槽可装闭路酸囊";break;
            case BLEND:
                if(a.is(item("foldleaf_film"))&&b.is(item("ore_dew"))&&c.isEmpty())
                    return new Batch("spore_film",1,80,8,2,1,0,ItemStack.EMPTY);
                if(a.is(item("jaw_sample"))&&b.is(item("vine_sinew"))&&c.is(item("resonance_gel")))
                    return new Batch("mutant_thorn",2,80,8,1,1,1,ItemStack.EMPTY);
                if(a.is(item("amber_varnish"))&&b.is(item("botanical_mana_filament"))){
                    int dew=n.getPersistentData().getInt("DewCharge");
                    if(dew<240){n.status="集露盏直接供魔 "+dew+"/240 M";break;}
                    return new Batch("resonance_gel",4,240,12,2,2,0,ItemStack.EMPTY);
                }
                if(a.is(item("hearth_pepper_fruit"))&&b.is(item("honey_powder"))&&c.is(Items.POTION)&&PotionUtils.getPotion(c)==Potions.WATER)
                    return new Batch("ore_dew",4,20,4,1,1,1,new ItemStack(Items.GLASS_BOTTLE));
                if(a.is(item("hearth_pepper_fruit"))&&b.is(Items.ROTTEN_FLESH))
                    return new Batch("jaw_sample",1,120,8,2,4,0,ItemStack.EMPTY);
                n.status="灵漆＋草木丝，或暖椒＋蜜粉＋水瓶，或暖椒＋腐肉";break;
            case STILL:
                if(a.is(item("elixir_flow"))&&b.is(item("dewgrass_thread")))return new Batch("reflux_dew",1,80,8,1,1,0,ItemStack.EMPTY);
                n.status="放入续魔灵酊和露丝";break;
            default:break;
        }
        return null;
    }
    private static boolean fits(ItemStack slot,ItemStack out){
        return out.isEmpty()||slot.isEmpty()||ItemStack.isSameItemSameTags(slot,out)&&slot.getCount()+out.getCount()<=slot.getMaxStackSize();
    }
    private static void put(RouteNodeEntity n,int slot,ItemStack out){
        if(out.isEmpty())return;
        var old=n.inventory.getItem(slot);
        if(old.isEmpty())n.inventory.setItem(slot,out);else old.grow(out.getCount());
    }
    static void tick(ServerLevel l,RouteNodeEntity n){
        if(n.kind()==RouteKind.SPRING){spring(l,n);return;}
        if(n.kind()==RouteKind.DIGEST){digest(n);return;}
        Batch b=recipe(l,n);
        if(b==null)return;
        if(!n.job.equals(b.result)){n.job=b.result;n.progress=0;}
        var inv=n.inventory;
        if(inv.getItem(0).getCount()<b.first||inv.getItem(1).getCount()<b.second||inv.getItem(2).getCount()<b.third){
            n.status="用量不足 · 依次需要 "+b.first+" / "+b.second+" / "+b.third;return;
        }
        var made=new ItemStack(item(b.result),b.count);
        if(!fits(inv.getItem(4),made)||!fits(inv.getItem(5),b.extra)){n.status="成品或副产物槽已满";return;}
        if(n.mana-com.tnc.tnc.arcana.ArcanaBeacon.reserved(n)<b.cost){n.status="等待 "+b.cost+" M";return;}
        var t=n.getPersistentData();
        t.putLong("RootStroke",l.getGameTime());
        t.putInt("RootFrame",n.progress);
        n.status=(n.kind()==RouteKind.JAW?new String[]{"原颚 ","硬颚 ","软颚 "}[JawWinch.mode(n)]:"生长加工 ")+(++n.progress)+"/"+b.seconds;
        if(n.kind()==RouteKind.JAW&&(n.progress==3||n.progress==5))
            l.playSound(null,n.getBlockPos(),net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE,net.minecraft.sounds.SoundSource.BLOCKS,.45f,.7f);
        if(n.kind()==RouteKind.PITCHER&&n.progress%2==0)
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.COMPOSTER,n.getBlockPos().getX()+.5,n.getBlockPos().getY()+.75,n.getBlockPos().getZ()+.5,4,.12,.06,.12,.01);
        if(n.progress<b.seconds)return;
        if(!n.spend(b.cost)){n.progress=b.seconds-1;return;}
        if(n.kind()==RouteKind.BLEND)t.putInt("DewCharge",Math.max(0,t.getInt("DewCharge")-b.cost));
        if(n.kind()==RouteKind.PITCHER&&inv.getItem(3).is(item("acid_sac")))t.putInt("AcidCycle",(t.getInt("AcidCycle")+1)%4);
        inv.getItem(0).shrink(b.first);inv.getItem(1).shrink(b.second);inv.getItem(2).shrink(b.third);
        put(n,4,made);put(n,5,b.extra);n.progress=0;n.job="";n.status="完成 · "+made.getHoverName().getString();
        n.setChanged();
    }
    static final int[] INPUTS={0,1,2,3,5,6,7,8,9};
    record Hold(ItemStack stack,int count,long since){}
    static int yieldOf(ItemStack s){
        if(s.is(item("thin_feed"))||s.is(item("root_humus")))return 0;
        if(s.isEmpty()||s.hasTag()||s.serializeNBT().contains("ForgeCaps"))return 0;
        return s.is(Items.COBBLESTONE)?1:s.is(Items.ROTTEN_FLESH)?3:s.is(Items.BONE)?4:0;
    }
    private static void digest(RouteNodeEntity n){if(!RelicChamber.release(n))digestAt(n,n.getLevel().getGameTime());}
    static void digestAt(RouteNodeEntity n,long now){
        int wait=201,processed=0;
        var t=n.getPersistentData();
        int first=Math.floorMod(t.getInt("DigestHead"),INPUTS.length);
        n.status="放入普通材料 · 可撤销十秒";
        for(int i=0;i<INPUTS.length;i++){
            int index=(first+i)%INPUTS.length,slot=INPUTS[index];
            var s=n.inventory.getItem(slot);
            int value=yieldOf(s);
            if(value==0){n.holds.remove(slot);continue;}
            Hold h=n.holds.get(slot);
            if(h==null||h.stack()!=s||h.count()!=s.getCount()||now<h.since()){
                h=new Hold(s,s.getCount(),now);
                n.holds.put(slot,h);
            }
            long age=now-h.since();
            if(age<200){wait=Math.min(wait,200-(int)age);continue;}
            if(processed>0)continue;
            int count=Math.min(s.getCount(),Math.min(8,n.kind().capacity-n.mana)/value);
            if(count<=0){n.status="余量不足 · 请导出魔力";continue;}
            int total=t.getInt("Glaze")+count*value;
            if(total>=256&&!fits(n.inventory.getItem(4),out("ember_glaze"))){n.status="请取出陶釉";continue;}
            if(total>=256)put(n,4,out("ember_glaze"));
            t.putInt("Glaze",total%256);
            t.putInt("DigestHead",(index+1)%INPUTS.length);
            s.shrink(count);
            if(s.isEmpty())n.holds.remove(slot);
            else n.holds.put(slot,new Hold(s,s.getCount(),h.since()));
            processed=n.receive(count*value);
            n.status="反刍 · "+processed+" M";
        }
        if(wait<=200)n.status="下一批 · "+((wait+19)/20)+" 秒后消化";
    }
    private static void spring(ServerLevel l,RouteNodeEntity n){
        if(!com.tnc.tnc.arcana.ArcanaRealms.powered(l,n.getBlockPos()))return;
        var t=n.getPersistentData();
        var near=l.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class,new net.minecraft.world.phys.AABB(n.getBlockPos()).inflate(2),p->p.isInWater()&&!p.isSpectator());
        for(int i=0;i<near.size();i++){
            int index=Math.floorMod(t.getInt("BathTurn")+i,near.size());
            var m=com.tnc.tnc.magic.MagicStone.getOrNull(near.get(index));
            if(m!=null&&m.getMana()<m.getMaxMana()&&n.spend(4)){m.addMana(3);t.putInt("BathTurn",index+1);return;}
        }
    }
}
