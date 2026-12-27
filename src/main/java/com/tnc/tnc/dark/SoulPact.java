package com.tnc.tnc.dark;

import com.tnc.tnc.magic.*;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import com.tnc.tnc.travel.TravelStaff;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="tnc")
public final class SoulPact {
    public static final UUID BLOOD=UUID.fromString("57cfa3eb-1f03-42db-b897-88d85275cc73");
    public static final UUID SHADE=UUID.fromString("57cfa3eb-1f03-42db-b897-88d85275cc74");
    private static final String BOOK="TncSoulBook", CONTRACT="TncSoulContract";
    private static final String LOCK="TncSoulExhaustion";
    private static final String ENERGY="TncSoulEnergy";
    static int held(Player p) {
        for(var hand:net.minecraft.world.InteractionHand.values()) {
            var staff=TravelStaff.of(p.getItemInHand(hand));
            if(staff!=null && staff.travelElement()==Element.DARK)return staff.travelTier();
        }
        return 0;
    }
    private static CompoundTag saved(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }
    private static int balance(ServerPlayer p) {
        return Math.min(saved(p).getInt(ENERGY),SoulRules.capacity(held(p)));
    }
    private static void gain(ServerPlayer p,int rank) {
        var data=saved(p);
        int old=data.getInt(ENERGY), value=SoulRules.value(rank);
        data.putInt(ENERGY,old+Math.min(value,Math.max(0,SoulRules.capacity(held(p))-old)));
        var lock=data.getCompound(LOCK);
        if(data.contains(LOCK)){
            int need=SoulRules.required(lock.getInt("tier"));
            lock.putInt("energy",Math.min(need,lock.getInt("energy")+value));
            recovering(p,true,true);
        }
    }
    private static void exhaust(ServerPlayer p,int tier) {
        var lock=new CompoundTag();
        lock.putInt("tier",tier);
        lock.putLong("until",p.server.overworld().getGameTime()+SoulRules.LOCK_TICKS);
        p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).put(LOCK,lock);
        p.sendSystemMessage(Component.literal("§5魂契破碎 · §f全体战死，召唤封锁 30 秒。需重新收集 "+SoulRules.required(tier)+" 点魂能，封锁期间也计数。"));
    }
    private static boolean recovering(ServerPlayer p,boolean kill,boolean show) {
        var saved=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if(!saved.contains(LOCK))return false;
        var lock=saved.getCompound(LOCK);
        int energy=lock.getInt("energy");
        int tier=Math.max(1,lock.getInt("tier")), required=SoulRules.required(tier);
        long now=p.server.overworld().getGameTime(), until=lock.getLong("until");
        if(SoulRules.recovered(now,until,energy,tier)) {
            saved.remove(LOCK);
            p.displayClientMessage(Component.literal("§d魂契修复 · 暗系召唤已恢复"),true);
            return false;
        }
        if(show || kill || (now>=until && !lock.getBoolean("elapsed"))) {
            if(now>=until)lock.putBoolean("elapsed",true);
            long seconds=Math.max(0,(until-now+19)/20);
            String timer=seconds>0?"封锁 "+seconds+" 秒":"计时结束";
            p.displayClientMessage(Component.literal("§5魂契破碎 · §f"+timer+" · 灵魂能量 "+energy+"/"+required
                +(energy<required?" · 亲手击杀恢复":"")),true);
        }
        return true;
    }
    private static final String[] STATS={"hp","attack","armor","toughness","speed","resistance","attackSpeed"};
    private static final Attribute[] ATTRS={Attributes.MAX_HEALTH,Attributes.ATTACK_DAMAGE,Attributes.ARMOR,
        Attributes.ARMOR_TOUGHNESS,Attributes.MOVEMENT_SPEED,Attributes.KNOCKBACK_RESISTANCE,Attributes.ATTACK_SPEED};
    private static CompoundTag book(ServerPlayer p) {
        var data=p.getPersistentData();
        if(!data.contains(Player.PERSISTED_NBT_TAG))data.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        var saved=data.getCompound(Player.PERSISTED_NBT_TAG);
        if(!saved.contains(BOOK))saved.put(BOOK,new CompoundTag());
        return saved.getCompound(BOOK);
    }
    private static void marker(LivingEntity mob,UUID id,double value) {
        var a=mob.getAttribute(Attributes.ARMOR);
        if(a==null)return;
        a.removeModifier(id);
        if(value>=0)a.addTransientModifier(new AttributeModifier(id,"Shadow state",value*1e-7,AttributeModifier.Operation.ADDITION));
    }
    public static boolean black(LivingEntity e) {
        var a=e.getAttribute(Attributes.ARMOR);
        return a!=null && a.getModifier(SHADE)!=null;
    }
    public static float fraction(Player p) {
        var a=p.getAttribute(Attributes.ARMOR);
        var m=a==null?null:a.getModifier(BLOOD);
        return m==null?-1:(float)(m.getAmount()*1e7);
    }
    private static boolean eligible(LivingEntity v) {
        return v instanceof Mob && !(v instanceof TNDarkSummonEntity)
            && !(v instanceof net.minecraft.world.entity.npc.Npc)
            && !(v instanceof TamableAnimal pet && pet.isTame())
            && !v.getClass().getName().startsWith("com.tnc.tnc.npc.")
            && !(v instanceof com.tnc.tnc.light.TNFightingAngelEntity)
            && !(v instanceof com.tnc.tnc.light.TNAngelEntity);
    }
    public static DamageSource dark(LivingEntity owner) {
        var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,ResourceLocation.parse("spell_power:soul"));
        return owner.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolder(key)
            .map(h->new DamageSource(h,owner,owner)).orElseGet(()->owner.damageSources().indirectMagic(owner,owner));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void execute(LivingDamageEvent event) {
        var v=event.getEntity();
        var src=event.getSource();
        if(!(src.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer || event.getAmount()<=0
            || !eligible(v) || p.isAlliedTo(v) || com.tnc.tnc.world.yan.YanPrologue.active(p))return;
        var direct=src.getDirectEntity();
        if(!(direct instanceof TNNightGripEntity || (net.minecraftforge.fml.ModList.get().isLoaded("spell_engine") && direct instanceof DarkFogCloudEntity) ||
            src.typeHolder().unwrapKey().map(k->"spell_power:soul".equals(k.location().toString())).orElse(false)))return;
        var stone=MagicStone.get(p).orElse(null);
        if(stone==null || !ElementPassives.allowed(p,src,Element.DARK) ||
            v.getHealth()-event.getAmount()>SoulRules.threshold(v.getMaxHealth(),stone.getMana()))return;
        marker(v,SHADE,0);
        p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount()+1,()->{
            if(v.isAlive())marker(v,SHADE,-1);
        }));
        event.setAmount(Math.max(event.getAmount(),v.getHealth()));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent e) {
        var v=e.getEntity();
        if(v instanceof TNDarkSummonEntity s && s.soul()!=null && v.level() instanceof ServerLevel world) {
            if(world.getEntity(s.owner()) instanceof ServerPlayer p)lost(p,s);
            return;
        }
        if(!(e.getSource().getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer || !eligible(v)
            || p.isAlliedTo(v) || com.tnc.tnc.world.yan.YanPrologue.active(p))return;
        collect(p,v,true);

    }
    private static void collect(ServerPlayer p,LivingEntity v,boolean notify) {
        var key=ForgeRegistries.ENTITY_TYPES.getKey(v.getType());
        if(key==null)return;
        var saved=book(p);
        var data=new CompoundTag();
        String cls=v.getClass().getName();
        int rank=v instanceof net.minecraft.world.entity.animal.Animal && !StoneRites.boss(v)?1:SoulRules.rank(v.getMaxHealth(),StoneRites.boss(v),cls.startsWith("com.tnc.tnc.boss.") && v.getMaxHealth()>=100);
        data.putInt("rank",rank);
        data.putBoolean("fighter",v instanceof net.minecraft.world.entity.monster.Enemy
            || v instanceof net.minecraft.world.entity.monster.RangedAttackMob
            || v instanceof net.minecraft.world.entity.animal.IronGolem
            || v instanceof Mob m && m.getTarget()!=null || cls.startsWith("com.tnc.tnc.boss."));
        for(int i=0;i<ATTRS.length;i++) {
            var a=v.getAttribute(ATTRS[i]);
            data.putDouble(STATS[i],a==null?(i==1?2:i==6?1:0):a.getValue());
        }
        if(notify)gain(p,rank);
        boolean fresh=!saved.contains(key.toString());
        saved.put(key.toString(),data);
        if(notify && (fresh || black(v)))p.displayClientMessage(Component.literal("§5收魂 · §f").append(v.getType().getDescription())
            .append(" §7〔T"+rank+"〕 · 已收录 "+saved.size()+" 种"),true);
        if(black(v))p.serverLevel().sendParticles(ParticleTypes.SQUID_INK,v.getX(),v.getY()+v.getBbHeight()*.5,v.getZ(),22,.32,.48,.32,.05);
    }
    private static void importKills(ServerPlayer p) {
        var tag=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if(tag.getBoolean("TncSoulHistory1"))return;
        var saved=book(p);
        for(var type:ForgeRegistries.ENTITY_TYPES.getValues()) {
            if(!net.minecraft.stats.Stats.ENTITY_KILLED.contains(type)
                || p.getStats().getValue(net.minecraft.stats.Stats.ENTITY_KILLED.get(type))<=0
                || saved.contains(type.builtInRegistryHolder().key().location().toString()))continue;
            // No entity is added to the level. Old statistics only know type, not individual gear.
            try {
                if(type.create(p.serverLevel()) instanceof Mob sample && eligible(sample))collect(p,sample,false);
            } catch(RuntimeException ex) {
                com.mojang.logging.LogUtils.getLogger().warn("Cannot import soul {}",type,ex);
            }
        }
        p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).putBoolean("TncSoulHistory1",true);
    }
    private static List<String> pool(ServerPlayer p,int tier) {
        var book=book(p);
        return book.getAllKeys().stream().filter(k->book.getCompound(k).getInt("rank")<=tier
            && ForgeRegistries.ENTITY_TYPES.containsKey(ResourceLocation.parse(k))).toList();
    }
    public static boolean ready(ServerPlayer p,int tier) {
        if(recovering(p,false,true))return false;
        boolean active=p.getPersistentData().contains(CONTRACT);
        if(!active)importKills(p);
        if(!active){
            var souls=book(p);
            int min=pool(p,tier).stream().mapToInt(k->SoulRules.cost(souls.getCompound(k).getInt("rank"))).min().orElse(0);
            if(min>0){
                int need=min*SoulRules.count(tier);
                if(balance(p)>=need)return true;
                p.displayClientMessage(Component.literal("§d魂能不足 · "+balance(p)+" / "+need+" · 击杀生物积攒魂能"),true);
                return false;
            }
        }
        p.displayClientMessage(Component.literal(active?"§5黑血契约尚未结束":"§7没有可用的魂灵 · 亲手击杀一只僵尸或动物"),true);
        return false;
    }
    private static SoulRules.Candidate candidate(String id,CompoundTag stats){
        // Existing soul books predate the fighter flag. Never instantiate mobs while picking.
        var type=ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.parse(id));
        boolean fighter=stats.contains("fighter") ? stats.getBoolean("fighter")
            : type!=null && (type.getCategory()==MobCategory.MONSTER || type==EntityType.IRON_GOLEM
                || type==EntityType.SNOW_GOLEM || stats.getInt("rank")==5);
        return new SoulRules.Candidate(id,stats.getInt("rank"),fighter,stats.getDouble("attack"));
    }
    public static void cast(ServerPlayer p,int tier,int seconds) {
        if(!ready(p,tier))return;
        var level=p.serverLevel();
        var book=book(p);
        var choices=pool(p,tier).stream().map(k->candidate(k,book.getCompound(k))).toList();
        var pact=new CompoundTag();
        var members=new CompoundTag();
        int count=SoulRules.count(tier);
        int cheapest=choices.stream().mapToInt(c->SoulRules.cost(c.rank())).min().orElseThrow();
        int available=balance(p), spent=0;
        pact.putInt("tier",tier);
        for(int i=0;i<count;i++) {
            int budget=SoulRules.budget(available-spent,count-i,cheapest);
            String key=SoulRules.select(choices,budget,members.isEmpty(),p.getRandom()::nextInt).id();
            var stats=book.getCompound(key);
            var s=TNOrbEntities.DARK_IMP.get().create(level);
            if(s==null)continue;
            s.setOwner(p.getUUID());
            s.setLifetime(seconds*20);
            s.soul(key);
            for(int j=0;j<ATTRS.length;j++) {
                var a=s.getAttribute(ATTRS[j]);
                if(a!=null)a.setBaseValue(.8*stats.getDouble(STATS[j]));
            }
            s.setHealth(s.getMaxHealth());
            double angle=i*2*Math.PI/count+p.getYRot()*Math.PI/180;
            double r=2+s.getBbWidth()*.6;
            s.moveTo(p.getX()+Math.cos(angle)*r,p.getY()+.3,p.getZ()+Math.sin(angle)*r,p.getYRot(),0);
            if(level.addFreshEntity(s)){
                members.putBoolean(s.getStringUUID(),true);
                spent+=SoulRules.cost(stats.getInt("rank"));
            }
        }
        if(members.isEmpty())return;
        var companion=TNDarkSummonChain.companion(p,tier,seconds);
        if(companion!=null)pact.putUUID("companion",companion.getUUID());
        saved(p).putInt(ENERGY,saved(p).getInt(ENERGY)-spent);
        pact.put("members",members);
        pact.putInt("total",members.size());
        pact.putFloat("initial",p.getHealth());
        pact.putLong("until",level.getGameTime()+seconds*20);
        p.getPersistentData().put(CONTRACT,pact);
        marker(p,BLOOD,1);
        var message=Component.literal("§5黑血契约 · "+members.size()+" 魂");
        if(companion!=null)message.append(" + §d").append(companion.getType().getDescription());
        p.displayClientMessage(message.append("§5 · 消耗 "+spent+" 魂能 · "+seconds+" 秒"),true);
        level.playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,net.minecraft.sounds.SoundSource.PLAYERS,1,.55f);
    }
    private static void lost(ServerPlayer p,TNDarkSummonEntity s) {
        var pact=p.getPersistentData().getCompound(CONTRACT);
        var members=pact.getCompound("members");
        if(!members.contains(s.getStringUUID()) || p.level().getGameTime()>=pact.getLong("until"))return;
        members.remove(s.getStringUUID());
        int killed=pact.getInt("killed")+1;
        pact.putInt("killed",killed);
        if(members.isEmpty()) {
            if(SoulRules.wiped(pact.getInt("total"),killed))exhaust(p,Math.max(1,pact.getInt("tier")));
            end(p);
        }
        else marker(p,BLOOD,(double)members.size()/pact.getInt("total"));
    }
    static boolean companionBound(ServerPlayer p,TNDarkSummonEntity s) {
        var pact=p.getPersistentData().getCompound(CONTRACT);
        return pact.hasUUID("companion") && pact.getUUID("companion").equals(s.getUUID());
    }
    static boolean bound(ServerPlayer p,TNDarkSummonEntity s) {
        return p.getPersistentData().getCompound(CONTRACT).getCompound("members").contains(s.getStringUUID());
    }
    private static void end(ServerPlayer p) {
        var data=p.getPersistentData();
        if(!data.contains(CONTRACT))return;
        var pact=data.getCompound(CONTRACT);
        data.remove(CONTRACT);
        marker(p,BLOOD,-1);
        if(pact.hasUUID("companion") && p.serverLevel().getEntity(pact.getUUID("companion"))
                instanceof TNDarkSummonEntity companion)companion.discard();
        for(String uuid:pact.getCompound("members").getAllKeys())
            if(p.serverLevel().getEntity(UUID.fromString(uuid)) instanceof TNDarkSummonEntity s)s.discard();
        if(p.isAlive()) {
            float restored=SoulRules.health(p.getMaxHealth(),pact.getInt("total"),pact.getInt("killed"));
            if(p.level().getGameTime()<pact.getLong("until") && pact.getInt("killed")<pact.getInt("total"))
                restored=Math.min(restored,Math.max(1,pact.getFloat("initial")));
            p.setHealth(restored);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void protect(LivingAttackEvent e) {
        if(e.getEntity() instanceof ServerPlayer p && p.getPersistentData().contains(CONTRACT)
            && !e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) && !e.getSource().is(DamageTypes.GENERIC_KILL))e.setCanceled(true);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p))return;
        if(p.tickCount%4==0)SoulSync.update(p,saved(p),ENERGY,LOCK);
        if(p.tickCount%20==0)recovering(p,false,false);
        var data=p.getPersistentData();
        if(!data.contains(CONTRACT))return;
        var pact=data.getCompound(CONTRACT);
        if(!p.isAlive() || p.level().getGameTime()>=pact.getLong("until")){end(p);return;}
        if(p.tickCount%10==0) {
            var ids=pact.getCompound("members").getAllKeys();
            if(ids.stream().noneMatch(k->p.serverLevel().getEntity(UUID.fromString(k)) instanceof TNDarkSummonEntity s && s.isAlive()))end(p);
            else if(fraction(p)<0)marker(p,BLOOD,(double)ids.size()/pact.getInt("total"));
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)end(p);}
    @SubscribeEvent public static void transfer(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)end(p);}
}
