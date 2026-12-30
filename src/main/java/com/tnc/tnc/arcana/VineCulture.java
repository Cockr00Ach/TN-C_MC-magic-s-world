package com.tnc.tnc.arcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import java.util.*;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class VineCulture {
    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.ITEM, h -> {
            h.register(ResourceLocation.parse("tnc:mother_case"), new MotherCase());
            h.register(ResourceLocation.parse("tnc:vine_culture"), new Dish());
            h.register(ResourceLocation.parse("tnc:living_lash"), new Tendril());
        });
    }
    @SubscribeEvent public static void creative(net.minecraftforge.event.BuildCreativeModeTabContentsEvent e) {
        if(e.getTabKey().equals(com.tnc.tnc.TNMod.TNC_TAB.getKey())){
            e.accept(ArcanaContent.item("vine_culture"));
            e.accept(ArcanaContent.item("mother_case"));
            e.accept(ArcanaContent.item("living_lash"));
        }
    }

    static class Dish extends Item {
        Dish(){super(new Properties().stacksTo(1));}
        int growth(ItemStack s){return s.hasTag()?s.getTag().getInt("Sprout"):0;}
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag flag){
            int n=growth(s);
            lines.add(Component.literal(n==0?"穿戴或装匣本人荆棘暴君藤，右键接种":n>=61?"§a已成熟 · 右键采收活藤，潜行右键按副手诱引物分芽":"§a"+(n<=20?"生根":n<=40?"抽蔓":"生刺")+" · "+(n-1)+" / 60"));
            lines.add(Component.literal("随身培养，每秒从母株汲取 1 点储魔"));
        }
        @Override public void inventoryTick(ItemStack s,Level l,Entity entity,int slot,boolean held){
            int n=growth(s);
            if(l.isClientSide||n<1||n>=61||entity.tickCount%20!=0||!(entity instanceof Player p))return;
            var tag=MotherCase.source(p);
            if(tag==null)return;
            if(tag.getInt("PlantMana")<1)return;
            tag.putInt("PlantMana",tag.getInt("PlantMana")-1);
            s.getOrCreateTag().putInt("Sprout",n+1);
            if(n==60)p.displayClientMessage(Component.literal("§a藤刺已展开，手持培养皿右键采收"),true);
        }
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
            var s=p.getItemInHand(hand);
            if(!l.isClientSide){
                int n=growth(s);
                if(n>=61){
                    if(hand==InteractionHand.MAIN_HAND&&p.isShiftKeyDown()){
                        var result=BloomTrial.harvest(p);
                        return InteractionResultHolder.consume(result.isEmpty()?s:result);
                    }
                    l.playSound(null,p.blockPosition(),SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.PLAYERS,1,1);
                    return InteractionResultHolder.consume(new ItemStack(ArcanaContent.item("living_lash")));
                }
                if(MotherCase.source(p)==null)
                    p.displayClientMessage(Component.literal("请穿戴或随身装匣本人荆棘暴君藤"),true);
                else if(n==0){
                    s.getOrCreateTag().putInt("Sprout",1);
                    p.displayClientMessage(Component.literal("接种成功 · 保持穿戴或携带母株匣，培养皿留在背包中"),true);
                }else p.displayClientMessage(Component.literal("已汲取 "+(n-1)+" / 60 点储魔"),true);
            }
            return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
        }
    }

    public static class Tendril extends Item {
        Tendril(){super(new Properties().durability(512));}
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag f){
            lines.add(Component.literal("§a按住右键挥藤 · 转身可引导藤梢"));
            lines.add(Component.literal("藤身 7 · 棘尖 11 · 每次挥击对同一怪物只生效一次"));
        }
        @Override public int getUseDuration(ItemStack s){return 16;}
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
            p.startUsingItem(hand);
            if(!l.isClientSide)l.playSound(null,p.blockPosition(),SoundEvents.FISHING_BOBBER_THROW,SoundSource.PLAYERS,.8f,.75f);
            return InteractionResultHolder.consume(p.getItemInHand(hand));
        }
        @Override public void releaseUsing(ItemStack s,Level l,LivingEntity e,int time){
            if(e instanceof Player p)p.getCooldowns().addCooldown(this,8);
        }
        @Override public ItemStack finishUsingItem(ItemStack s,Level l,LivingEntity e){
            releaseUsing(s,l,e,0);
            return s;
        }
        private static final Map<Player,Swing> swings=new WeakHashMap<>();
        @Override public void onUseTick(Level l,LivingEntity e,ItemStack stack,int left){
            if(l.isClientSide||!(e instanceof Player p))return;
            int t=16-left;
            if(t==0)swings.put(p,new Swing());
            var swing=swings.computeIfAbsent(p,k->new Swing());
            swing.advance(p,t);
            if(t<3||t>=VineLash.PERIOD)return;
            var tip=swing.points;
            for(var mob:l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(10),
                m->!(m instanceof DimensionalSpirit)&&m.isAlive()&&!p.isAlliedTo(m)&&!m.getPersistentData().hasUUID("CageOwner")&&m!=p.getVehicle()&&!swing.hit.contains(m.getUUID()))){
                var box=mob.getBoundingBox().inflate(.14);
                for(int i=tip.length-1;i>0;i--){
                    if(!swing.contacts(box,i))continue;
                    if(!p.hasLineOfSight(mob))break;
                    swing.hit.add(mob.getUUID());
                    if(mob.hurt(p.damageSources().playerAttack(p),i>=49?11:7)){
                        l.playSound(null,mob.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.8f,1.1f);
                        if(!swing.worn){
                            swing.worn=true;
                            stack.hurtAndBreak(1,p,a->a.broadcastBreakEvent(a.getUsedItemHand()));
                            if(stack.isEmpty())return;
                        }
                    }
                    break;
                }
            }
        }
    }

    public static class Swing extends VineLash {
        boolean worn;
        public void advance(Player player,int tick){
            if(tick==0&&age>0)return;
            advance(player);
        }
    }
}
