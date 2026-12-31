package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid="tnc")
public final class BloomTrial {
    public static final String WHIP="frenzy_vine", SHOOT="pod_shooter", BOW="dew_crossbow", CAP="echo_cap", COAT="sail_cloak";
    static final List<String> IDS=List.of(WHIP,SHOOT,BOW,CAP,COAT);
    static final SimpleChannel NET=NetworkRegistry.newSimpleChannel(ResourceLocation.parse("tnc:bloom_trial"),()->"5","5"::equals,"5"::equals);
    static ItemStack harvest(Player p){
        var ingredient=p.getOffhandItem();
        String[] materials={"vine_sinew","rainproof_pod","star_dew_fruit","echo_bean_pod","sail_fiber"};
        for(int i=0;i<materials.length;i++){
            if(!ingredient.is(ArcanaContent.item(materials[i])))continue;
            ingredient.shrink(1);
            return new ItemStack(ArcanaContent.item(IDS.get(i)));
        }
        p.displayClientMessage(Component.literal("副手放藤筋、荚壳、星露果、回声豆或帆纤维，再潜行右键"),true);
        return ItemStack.EMPTY;
    }
    public record Strike(){}
    public record Sweep(int player,boolean red){}
    public static void request(){NET.sendToServer(new Strike());}

    @Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Registration {
        @SubscribeEvent public static void items(RegisterEvent e){
            e.register(Registries.ITEM,h->{
                for(int i=0;i<GardenSeeds.ALL.length;i++){
                    var id=GardenSeeds.ALL[i].id();
                    if(!IDS.contains(id))h.register(ResourceLocation.parse("tnc:"+id),i<10?new GardenCombat.Garment(i):new GardenCombat.Weapon(i));
                }
                for(String id:IDS) h.register(ResourceLocation.parse("tnc:"+id),
                    id.equals(CAP)||id.equals(COAT)?new Wear(id.equals(CAP)):new Arm(id));
            });
        }
        @SubscribeEvent public static void creative(net.minecraftforge.event.BuildCreativeModeTabContentsEvent e){
            if(e.getTabKey().equals(com.tnc.tnc.TNMod.TNC_TAB.getKey()))
                {
                    for(String id:IDS)e.accept(ArcanaContent.item(id));
                    for(var seed:GardenSeeds.ALL)if(!IDS.contains(seed.id()))e.accept(ArcanaContent.item(seed.id()));
                }
        }
        @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e){
            e.enqueueWork(()->{
                BloomBreed.register();BloomPower.register();BloomMortar.register();
                NET.messageBuilder(Strike.class,0,NetworkDirection.PLAY_TO_SERVER)
                    .encoder((m,b)->{}).decoder(b->new Strike()).consumerMainThread((m,c)->{
                        var p=c.get().getSender(); if(p!=null)start(p);c.get().setPacketHandled(true);
                    }).add();
                NET.messageBuilder(Sweep.class,1,NetworkDirection.PLAY_TO_CLIENT)
                    .encoder((m,b)->{b.writeInt(m.player);b.writeBoolean(m.red);})
                    .decoder(b->new Sweep(b.readInt(),b.readBoolean())).consumerMainThread((m,c)->{
                        com.tnc.tnc.arcana.client.BloomView.begin(m.player,m.red);c.get().setPacketHandled(true);
                    }).add();
            });
        }
    }
    public static boolean main(ItemStack s){return s.getItem() instanceof Arm a&&!a.id.equals(BOW)||s.getItem() instanceof GardenCombat.Weapon w&&w.index<15;}
    public static class Wear extends ArmorItem {
        final boolean cap;
        Wear(boolean cap){super(cap?ArmorMaterials.IRON:ArmorMaterials.DIAMOND,cap?Type.HELMET:Type.CHESTPLATE,new Properties());this.cap=cap;}
        @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer){
            consumer.accept(new com.tnc.tnc.arcana.client.GardenWardrobe());
        }
        @Override public String getArmorTexture(ItemStack s,Entity entity,EquipmentSlot slot,String type){
            int kind=BloomBreed.kind(s);if(kind>=20)return "tnc:textures/item/asc_"+kind+".png";
            return "tnc:textures/item/"+net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this).getPath()+".png";
        }
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag f){
            lines.add(Component.literal(cap?"三音 · 6 秒内主手魔植第三次命中追加 3 伤":"张帆 · 疾跑 2 秒后移速 +8%"));
        }
    }
    public static class Arm extends Item {
        public final String id;
        Arm(String id){super(new Properties().stacksTo(1));this.id=id;}
        @Override public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state,Level l,net.minecraft.core.BlockPos pos,Player p){return id.equals(BOW);}
        @Override public boolean onLeftClickEntity(ItemStack s,Player p,Entity e){return !id.equals(BOW);}
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag f){
            lines.add(Component.literal(id.equals(WHIP)?"§a左键甩鞭 · 按住连挥 · 转身引导藤梢":id.equals(BOW)?"副手右键 · 星果三连射 · 8 秒冷却":"主手左键连射 · 每四发装填 1 秒"));
            if(id.equals(WHIP))lines.add(Component.literal("6 伤 · 第三次命中后狂化 4 秒，后两鞭 +4，承伤 +20%"));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
            var s=p.getItemInHand(hand);
            if(!id.equals(BOW)||hand!=InteractionHand.OFF_HAND)return InteractionResultHolder.pass(s);
            return BloomPower.cast(p,s);
        }
    }
    static final class Combat {
        VineLash swing;
        int nextArc,combo,until,boost,rageEnd,ready,volley,notes,lastNote,ammo,run,arc;
        boolean counted,red,binding;
        int cloud,guard,shield,still,rest,peace,spirits,charge,sequenceEnd,bites,bind,honey,bodyReady,hatReady;
        float barrier;
        Vec3 mist;
        net.minecraft.resources.ResourceKey<Level> dimension;
    }
    static final Map<ServerPlayer,Combat> states=new WeakHashMap<>();
    static Combat state(ServerPlayer p){return states.computeIfAbsent(p,k->new Combat());}
    static boolean wears(Player p,EquipmentSlot slot,String id){return (slot==EquipmentSlot.MAINHAND||BloomBreed.kind(p.getItemBySlot(slot))<20)&&p.getItemBySlot(slot).is(ArcanaContent.item(id));}
    static boolean enemy(ServerPlayer p,Monster m){
        return m.isAlive()&&!m.isInvulnerable()&&!p.isAlliedTo(m)&&m!=p.getVehicle()&&!(m instanceof DimensionalSpirit)
            &&!m.getPersistentData().hasUUID("CageOwner")&&!com.tnc.tnc.home.TownProtection.denied(p,m.blockPosition())&&p.hasLineOfSight(m);
    }
    static void start(ServerPlayer p){
        var s=p.getMainHandItem();
        if(BloomMortar.deployed(p,s))return;
        if(!BloomBreed.owned(p,s)||!main(s)||!p.isAlive()||p.isSpectator()||p.isUsingItem()||p.getCooldowns().isOnCooldown(s.getItem())||com.tnc.tnc.combat.DownedCombat.isDowned(p))return;
        var a=state(p);
        if(a.charge>0)return;
        boolean binding=GardenCombat.slot(p,EquipmentSlot.MAINHAND)==10;
        if(!binding&&!s.is(ArcanaContent.item(WHIP))||a.binding!=binding)a.swing=null;
        a.binding=binding;if(BloomBreed.kind(s)==41)a.swing=null;
        int variety=BloomBreed.kind(s);
        int row=BloomLink.row(variety);
        if(row==1||row==3||row==4)BloomPower.gesture(p,variety);
        if(BloomTraits.strike(p,a))return;
        if(s.getItem() instanceof GardenCombat.Weapon w&&!a.binding){GardenCombat.strike(p,a,w.index);return;}
        p.getCooldowns().addCooldown(s.getItem(),BloomTraits.interval(p,BloomBreed.kind(s)==47?26:BloomBreed.kind(s)==80?24:VineLash.PERIOD));
        if(a.swing==null)a.swing=new VineLash();
        a.counted=false;
        a.red=!a.binding&&p.tickCount<a.rageEnd&&a.boost>0;
        NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),new Sweep(p.getId(),a.red));
        a.swing.start(a.red);
        p.swing(InteractionHand.MAIN_HAND,true);
    }
    static boolean hit(ServerPlayer p,Combat a,Monster m,int damage,boolean whip){
        boolean first=!a.counted;
        boolean cap=wears(p,EquipmentSlot.HEAD,CAP);
        if(p.tickCount-a.lastNote>120||!cap)a.notes=0;
        float before=m.getHealth();
        if(!m.hurt(p.damageSources().playerAttack(p),BloomTraits.damage(p,m,damage,first)+(first&&a.notes==2?3:0)+(first?BloomPower.extra(p,m):0)))return false;
        if(first){
            a.counted=true;BloomTraits.landed(p,m,Math.max(0,Math.round(before-m.getHealth())));GardenCombat.landed(p,a,m);
            BloomPower.onHit(p,m,Math.max(0,before-m.getHealth()));
            if(cap){a.notes=(a.notes+1)%3;a.lastNote=p.tickCount;}
            if(whip){
                if(a.red)a.boost--;
                if(p.tickCount>=a.ready){
                    if(p.tickCount>a.until)a.combo=0;
                    a.until=p.tickCount+120;
                    if(++a.combo==3){
                        a.combo=0;a.boost=2;a.rageEnd=p.tickCount+80;a.ready=p.tickCount+200;
                        p.serverLevel().sendParticles(ParticleTypes.CRIMSON_SPORE,p.getX(),p.getY()+1,p.getZ(),28,.45,.55,.45,0);
                    }
                }
                p.displayClientMessage(Component.literal(p.tickCount<a.rageEnd?"§c狂化 · 强化余 "+a.boost+" 鞭 · 承伤 +20%":p.tickCount<a.ready?"§7回息 "+((a.ready-p.tickCount+19)/20)+" 秒":"§a蓄棘  "+a.combo+" / 3"),true);
            }
        }
        return true;
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&states.containsKey(p)&&p.tickCount<states.get(p).rageEnd)e.setAmount(e.getAmount()*1.2f);
    }
    @SubscribeEvent public static void logout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            BloomMortar.close(p,"已离线");
            BloomCrown.runs.remove(p);
        }
    }
    static final UUID SPEED=UUID.fromString("e72fa657-9ca0-48da-a169-778109af302b");
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        BloomMortar.tick(p);BloomTraits.tick(p);boolean coat=wears(p,EquipmentSlot.CHEST,COAT);
        if(!coat&&!states.containsKey(p)&&GardenCombat.slot(p,EquipmentSlot.HEAD)<0&&GardenCombat.slot(p,EquipmentSlot.CHEST)<0)return;
        var a=state(p);
        var speed=p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        a.run=coat&&p.isSprinting()?Math.min(40,a.run+1):0;
        if(speed!=null){
            if(a.run==40&&speed.getModifier(SPEED)==null)speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SPEED,"Sail",.08,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
            if(a.run<40)speed.removeModifier(SPEED);
        }
        if(!p.isAlive()||p.isSpectator()||com.tnc.tnc.combat.DownedCombat.isDowned(p)){a.volley=0;a.swing=null;a.charge=0;a.cloud=0;return;}
        if(!wears(p,EquipmentSlot.OFFHAND,BOW))a.volley=0;
        if(!wears(p,EquipmentSlot.HEAD,CAP)||!main(p.getMainHandItem()))a.notes=0;
        if(!coat||!wears(p,EquipmentSlot.HEAD,CAP)||!wears(p,EquipmentSlot.MAINHAND,SHOOT)||!wears(p,EquipmentSlot.OFFHAND,BOW))a.arc=0;

        GardenCombat.update(p,a);
        if(!wears(p,EquipmentSlot.MAINHAND,WHIP))a.combo=0;
        if(!wears(p,EquipmentSlot.MAINHAND,a.binding?"binding_vine":WHIP))a.swing=null;
        if(a.swing==null)return;
        var s=a.swing;int t=s.age;s.advance(p);
        if(s.age>=VineLash.REST)a.swing=null;
        if(t<3||t>=VineLash.PERIOD)return;
        for(var m:p.level().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(10),m->!s.hit.contains(m.getUUID())&&enemy(p,m))){
            var box=m.getBoundingBox().inflate(.14);
            for(int i=56;i>0;i--)if(s.contacts(box,i)){
                s.hit.add(m.getUUID());
                if(hit(p,a,m,a.red?10:BloomBreed.kind(p.getMainHandItem())==80?5:6,!a.binding)){
                    p.serverLevel().sendParticles(i>=49?ParticleTypes.CRIT:ParticleTypes.HAPPY_VILLAGER,m.getX(),m.getY()+m.getBbHeight()*.55,m.getZ(),9,.18,.22,.18,.08);
                }
                break;
            }
        }
    }
}