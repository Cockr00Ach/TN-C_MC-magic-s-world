package com.tnc.tnc.equipment;
import com.tnc.tnc.world.yan.YanPrologue;
import com.tnc.tnc.magic.StoneScene;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.damagesource.*;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class Starless {
    private static Item relic,wand;
    public static Item amulet(){return relic;}
    public static Item focus(){return wand;}
    @Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registry {
        @SubscribeEvent public static void register(RegisterEvent e){
            e.register(ForgeRegistries.Keys.ITEMS,h->{
                relic=new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)){
                    @Override public Component getName(ItemStack stack){return Component.literal("永寂星墟之界·断绝万劫虚妄护符");}
                    @Override public boolean isFoil(ItemStack stack){return true;}
                };
                wand=new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)){
                    @Override public Component getName(ItemStack stack){return Component.literal("五相归寂 · 毁灭光线");}
                    @Override public InteractionResultHolder<ItemStack> use(Level world,Player p,InteractionHand hand){
                        if(p instanceof ServerPlayer player)YanPrologue.beam(player);
                        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),world.isClientSide);
                    }
                };
                h.register(ResourceLocation.fromNamespaceAndPath("tnc","starless_oath"),relic);
                h.register(ResourceLocation.fromNamespaceAndPath("tnc","quietus"),wand);
            });
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST,receiveCanceled=true)
    public static void block(LivingAttackEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        DamageSource d=e.getSource();
        if(!(d.is(DamageTypes.MAGIC)||d.is(DamageTypes.INDIRECT_MAGIC)||d.is(DamageTypes.LIGHTNING_BOLT)
            ||d.is(DamageTypes.DRAGON_BREATH)||d.is(DamageTypes.SONIC_BOOM)||d.is(DamageTypes.WITHER)
            ||d.typeHolder().unwrapKey().map(k->k.location().getNamespace().startsWith("spell_")).orElse(false)
            ||d.getDirectEntity() instanceof com.tnc.tnc.magic.fire.TNFlameHandEntity
            ||(d.getDirectEntity()!=null && (d.getDirectEntity().getClass().getName().startsWith("com.tnc.tnc.magic.")
                ||d.getDirectEntity().getClass().getName().startsWith("net.spell_engine.entity.")))))return;
        if(!(YanPrologue.usingKit(p)||PurityAccessoryBridge.equipped(p,relic)))return;
        e.setCanceled(true);
        StoneScene.follow(p,"duel_shield",0,34);
    }
}
