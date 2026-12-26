package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.adventure.AdventureService;
import com.tnc.tnc.npc.CavaNpcEntity;
import com.tnc.tnc.npc.DwarfBromEntity;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid="tnc")
public final class ForgeBlueprints {
    private ForgeBlueprints() {}
    private static final Set<String> STARTING=Set.of(
            "yue_bronze_jian","bronze_greatsword","qimei_staff","bow",
            "ring_pommel_dao","iron_jian_mace","red_tassel_spear","monk_spade",
            "cloudridge_jian","dragon_sword");
    private static final TagKey<EntityType<?>> A=TagKey.create(Registries.ENTITY_TYPE,WarriorForgeContent.id("blueprint_a"));
    private static final TagKey<EntityType<?>> S=TagKey.create(Registries.ENTITY_TYPE,WarriorForgeContent.id("blueprint_s"));
    public static boolean basic(ForgeWeaponCatalog.Entry e){
        return e.rank()==0 || STARTING.contains(e.id().getPath());
    }
    public static int price(int rank){
        return switch(rank){case 1->100;case 2->300;case 3->800;default->0;};
    }
    private static String key(ForgeWeaponCatalog.Entry e){return "forge_plan_"+e.id().getPath();}
    public static boolean knows(ServerPlayer p,ForgeWeaponCatalog.Entry e){
        return e!=null && (basic(e) || AdventureService.profile(p).hasMilestone(key(e)));
    }
    static void sync(ServerPlayer p,int seller){
        var profile=AdventureService.profile(p);
        var ids=ForgeWeaponCatalog.ordered().stream().filter(e->!basic(e) && profile.hasMilestone(key(e)))
                .map(ForgeWeaponCatalog.Entry::id).toList();
        ForgeNamingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->p),
                new ForgeDesignNetwork.Library(ids,seller,profile.coins()));
    }
    static void learn(ServerPlayer p,ForgeWeaponCatalog.Entry e){
        AdventureService.milestone(p,key(e));
        if(e.rank()==1)p.awardRecipesByKey(new ResourceLocation[]{e.id()});
        sync(p,-1);
        p.sendSystemMessage(Component.literal("已学会 "+e.rank()+"级图纸 · ").append(e.title()));
    }
    public static String hint(int r){
        return r<=3?"空手潜行右键卡瓦或布罗姆 · "+price(r)+" 铜":(r==4?"A 级首领掉落 · 30%":"S 级首领掉落 · 25%");
    }
    static boolean require(ServerPlayer p,ForgeWeaponCatalog.Entry e){
        if(knows(p,e))return true;
        if(e!=null)p.displayClientMessage(Component.literal("图纸未学 · "+hint(e.rank())),true);
        return false;
    }
    private static boolean seller(Entity target){
        return target instanceof DwarfBromEntity || target instanceof CavaNpcEntity && !target.getTags().contains(CavaNpcEntity.PREVIEW_SMITH_TAG);
    }
    private static boolean near(ServerPlayer p,Entity target){
        return seller(target) && target.isAlive() && p.isAlive() && !p.isSpectator()
                && p.distanceToSqr(target)<=36 && p.hasLineOfSight(target)
                && !com.tnc.tnc.combat.DownedCombat.isDowned(p);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.EntityInteract event){
        var player=event.getEntity();
        if(event.getHand()!=InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
                || !player.getMainHandItem().isEmpty() || !seller(event.getTarget()))return;
        if(player instanceof ServerPlayer p && near(p,event.getTarget()))sync(p,event.getTarget().getId());
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
    static void buy(ServerPlayer p,int sellerId,ResourceLocation id){
        var e=ForgeWeaponCatalog.find(id);
        if(!near(p,p.serverLevel().getEntity(sellerId)) || e==null || price(e.rank())==0 || knows(p,e))return;
        int cost=price(e.rank());
        if(!AdventureService.profile(p).debit(cost,"铁匠铺图纸 · "+e.title().getString())){
            p.sendSystemMessage(Component.literal("钱袋余额不足，购买图纸需要 "+cost+" 铜。"));return;
        }
        learn(p,e);
        AdventureService.sync(p,false,"");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void drop(LivingDropsEvent event){
        var mob=event.getEntity();
        if(!(event.getSource().getEntity() instanceof ServerPlayer p) || p.isCreative() || p.isSpectator()
                || !mob.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT))return;
        int rank=mob.getType().is(S)?5:mob.getType().is(A)?4:0;
        if(rank==0 || mob.getRandom().nextInt(100)>=(rank==4?30:25))return;
        var options=ForgeWeaponCatalog.ordered().stream().filter(e->e.rank()==rank && !knows(p,e)).toList();
        if(options.isEmpty())return;
        var chosen=options.get(mob.getRandom().nextInt(options.size()));
        var scroll=new ItemStack(WarriorForgeContent.BLUEPRINT);
        scroll.getOrCreateTag().putString("Design",chosen.id().toString());
        var item=new ItemEntity(mob.level(),mob.getX(),mob.getY()+.3,mob.getZ(),scroll);
        item.setGlowingTag(true);
        event.getDrops().add(item);
    }
}
