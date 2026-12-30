package com.tnc.tnc.arcana;

import com.tnc.tnc.life.routes.RouteNodeEntity;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import java.util.*;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class BloomVat {
    static final IntegerProperty CELL=IntegerProperty.create("cell",0,44);
    static final ResourceLocation ID=ResourceLocation.parse("tnc:bloom_vat");
    static Core core;
    static Wall wall;
    public static BlockEntityType<Tank> type;
    static BlockBehaviour.Properties props(){
        return BlockBehaviour.Properties.of().strength(-1,3600000).noOcclusion()
            .pushReaction(PushReaction.BLOCK).lightLevel(s->8).sound(SoundType.COPPER);
    }
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.BLOCK,h->{
            h.register(ID,core=new Core());
            h.register(ResourceLocation.parse("tnc:bloom_shell"),wall=new Wall());
        });
        e.register(Registries.BLOCK_ENTITY_TYPE,h->h.register(ID,type=BlockEntityType.Builder.of(Tank::new,core).build(null)));
        e.register(Registries.ITEM,h->{
            h.register(ID,new Kit());
            h.register(ResourceLocation.parse("tnc:bloom_glass"),new Item(new Item.Properties()));
        });
    }
    @SubscribeEvent public static void creative(net.minecraftforge.event.BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey().equals(com.tnc.tnc.TNMod.TNC_TAB.getKey())){
            e.accept(core);e.accept(ArcanaContent.item("bloom_glass"));
        }
    }
    static BlockPos offset(int n){return new BlockPos(n%3-1,n/9,n/3%3-1);}
    static boolean allowed(Level l,BlockPos b,Player p){
        return l.hasChunkAt(b)&&!l.isOutsideBuildHeight(b)&&l.getWorldBorder().isWithinBounds(b)
            &&l.mayInteract(p,b)&&(!(p instanceof ServerPlayer sp)||!com.tnc.tnc.home.TownProtection.denied(sp,b));
    }
    static class Kit extends BlockItem {
        Kit(){super(core,new Item.Properties().stacksTo(1));}
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> tip,TooltipFlag f){
            tip.add(Component.literal("§b底层中心落位 · 3×3×5 净空 · 浅魔池贴底座"));
            tip.add(Component.literal("普通书潜行对空右键 · 寻植手册"));
            tip.add(Component.literal("空手右键杂交 · 手持产物萌发 · 潜行空手拆罐"));
        }
        @Override public InteractionResult place(BlockPlaceContext c){
            var p=c.getPlayer();var l=c.getLevel();var b=c.getClickedPos();
            if(p==null)return InteractionResult.FAIL;
            for(int i=0;i<45;i++){
                var q=b.offset(offset(i));
                if(!allowed(l,q,p)||!l.isEmptyBlock(q)||!l.isUnobstructed(Blocks.STONE.defaultBlockState(),q,net.minecraft.world.phys.shapes.CollisionContext.empty())){
                    if(!l.isClientSide)p.displayClientMessage(Component.literal("§e需要底层中心周围 3×3、高 5 格的可建造净空"),true);
                    return InteractionResult.FAIL;
                }
            }
            return super.place(c);
        }
    }
    static class Core extends Block implements EntityBlock {
        Core(){super(props());}
        @Override public BlockEntity newBlockEntity(BlockPos b,BlockState s){return new Tank(b,s);}
        @Override public void setPlacedBy(Level l,BlockPos b,BlockState s,LivingEntity e,ItemStack stack){
            if(l.isClientSide||!(e instanceof Player p)||!(l.getBlockEntity(b) instanceof Tank t))return;
            t.owner=p.getUUID();
            for(int i=0;i<45;i++)if(i!=4)l.setBlock(b.offset(offset(i)),wall.defaultBlockState().setValue(CELL,i),3);
            t.sync();t.notice(p);
        }
        @Override public InteractionResult use(BlockState s,Level l,BlockPos b,Player p,InteractionHand hand,BlockHitResult hit){
            return interact(l,b,p,hand);
        }
        @Override public void tick(BlockState s,ServerLevel l,BlockPos b,net.minecraft.util.RandomSource rand){
            if(l.getBlockEntity(b) instanceof Tank t)t.run(l);
        }
        @Override public void onRemove(BlockState s,Level l,BlockPos b,BlockState n,boolean moving){
            if(!n.is(this)&&!l.isClientSide){
                for(int i=0;i<45;i++)if(i!=4){
                    var q=b.offset(offset(i));
                    if(l.hasChunkAt(q)&&part(l,q,i))l.removeBlock(q,false);
                }
            }
            super.onRemove(s,l,b,n,moving);
        }
    }
    static boolean part(Level l,BlockPos b,int i){
        var s=l.getBlockState(b);
        return s.is(wall)&&s.getValue(CELL)==i;
    }
    static class Wall extends Block {
        Wall(){super(props());}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(CELL);}
        @Override public InteractionResult use(BlockState s,Level l,BlockPos b,Player p,InteractionHand hand,BlockHitResult hit){
            return interact(l,b.subtract(offset(s.getValue(CELL))),p,hand);
        }
        @Override public void onRemove(BlockState s,Level l,BlockPos b,BlockState next,boolean moving){
            if(!l.isClientSide&&!next.is(this)){
                var origin=b.subtract(offset(s.getValue(CELL)));
                if(l.hasChunkAt(origin)&&l.getBlockState(origin).is(core))l.scheduleTick(origin,core,20);
            }
            super.onRemove(s,l,b,next,moving);
        }
        @Override public ItemStack getCloneItemStack(BlockGetter l,BlockPos b,BlockState s){return new ItemStack(core);}
    }
    public static Tank locate(Level l,BlockPos pos){
        var state=l.getBlockState(pos);
        if(state.is(wall))pos=pos.subtract(offset(state.getValue(CELL)));
        else if(!state.is(core))return null;
        return l.hasChunkAt(pos)&&l.getBlockEntity(pos) instanceof Tank t?t:null;
    }
    static InteractionResult interact(Level l,BlockPos b,Player p,InteractionHand hand){
        if(hand==InteractionHand.MAIN_HAND&&p instanceof ServerPlayer sp&&allowed(l,b,p)&&l.getBlockEntity(b) instanceof Tank t)t.click(sp);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    public static class Tank extends BlockEntity {
        UUID owner;
        CompoundTag job;
        public String label="";
        public int duration=90;
        boolean draw(int cost){
            for(var d:Direction.values()){
                if(d==Direction.UP)continue;
                var b=worldPosition.relative(d,d==Direction.DOWN?1:2);
                if(level.hasChunkAt(b)&&level.getBlockEntity(b) instanceof RouteNodeEntity n&&n.kind().storage()&&n.mayUseOwner(owner)&&n.spend(cost))return true;
            }
            return false;
        }
        public long lastBubble=-1;
        public int liquid,crop=-1,seconds;
        int preview=-1;long confirm;
        public String status="";
        public Tank(BlockPos b,BlockState s){super(type,b,s);}
        @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition).inflate(1,0,1).expandTowards(0,4,0);}
        @Override protected void saveAdditional(CompoundTag n){
            super.saveAdditional(n);if(job!=null)n.put("Breed",job.copy());if(owner!=null)n.putUUID("Owner",owner);
            n.putString("Feed",status);n.putInt("Liquid",liquid);n.putInt("Seconds",seconds);
            if(crop>=0)n.putString("Product",GardenSeeds.ALL[crop].id());
        }
        @Override public void load(CompoundTag n){
            super.load(n);
            job=n.contains("Breed")?n.getCompound("Breed"):null;
            duration=job!=null?job.getInt("Duration"):n.contains("Length")?Math.max(1,n.getInt("Length")):90;
            label=job!=null?(job.getInt("Mode")==2?"刺激分芽":job.getInt("Mode")==4?"吞食":BloomMap.names[job.getInt("Out")]):n.getString("Label");owner=n.hasUUID("Owner")?n.getUUID("Owner"):null;
            status=n.getString("Feed");liquid=Math.max(0,Math.min(8000,n.getInt("Liquid")));seconds=Math.max(0,Math.min(duration,n.getInt("Seconds")));
            crop=-1;for(int i=0;i<GardenSeeds.ALL.length;i++)if(GardenSeeds.ALL[i].id().equals(n.getString("Product")))crop=i;
        }
        @Override public void onLoad(){
            super.onLoad();if(level instanceof ServerLevel sl&&(crop>=0&&seconds<duration||getPersistentData().contains("RealmSeed")))sl.scheduleTick(worldPosition,core,20);
        }
        @Override public CompoundTag getUpdateTag(){var n=saveWithoutMetadata();n.remove("Breed");n.putString("Label",label);n.putInt("Length",duration);return n;}
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
        void sync(){setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
        boolean intact(){
            for(int i=0;i<45;i++)if(i!=4){
                var q=worldPosition.offset(offset(i));
                if(!level.hasChunkAt(q)||!part(level,q,i))return false;
            }
            return true;
        }
        boolean realmCrop(ServerPlayer p,ItemStack held){
            var t=getPersistentData();
            var l=p.serverLevel();
            if(t.contains("RealmSeed")){
                int time=t.getInt("RealmTime");
                if(held.isEmpty()&&time>=60){
                    var seed=ArcanaContent.item(t.getString("RealmSeed"));
                    if(seed==Items.AIR||p.getInventory().getFreeSlot()<0){say(p,"请留一格收获");return true;}
                    t.remove("RealmSeed");t.remove("RealmTime");status="";sync();
                    p.getInventory().placeItemBackInInventory(new ItemStack(seed,2));
                    com.tnc.tnc.life.routes.RouteProgress.award(p,"realm/nursery");
                }else say(p,"界外苗圃 · "+time+"/60 秒 · "+(time>=60?"空手收获":status));
                return true;
            }
            if(!held.is(ArcanaContent.item("vine_culture"))||!ArcanaRealms.barren(l)||job!=null||crop>=0)return false;
            boolean fire=l.dimension()==Level.NETHER;
            var sample=p.getOffhandItem();
            if(held.hasTag()&&held.getTag().getInt("Sprout")>0)return false;
            if(!com.tnc.tnc.life.routes.RealmRoots.awakened(l)){say(p,"点燃本界人造太阳后，方可进行界外试育");return true;}
            if(!sample.is(fire?Items.MAGMA_CREAM:Items.CHORUS_FRUIT)||liquid<1000){
                say(p,"备1000 mB培养液，副手持"+(fire?"岩浆膏":"紫颂果"));return true;
            }
            if(!p.isCreative()){held.shrink(1);sample.shrink(1);liquid-=1000;}
            t.putString("RealmSeed",fire?"ember_briar":"blink_vine");t.putInt("RealmTime",0);
            status="试育开始";sync();l.scheduleTick(worldPosition,core,20);say(p,"试育开始 · 60秒，每秒32 M");return true;
        }
        void run(ServerLevel l){
            var data=getPersistentData();
            if(data.contains("RealmSeed")){
                int elapsed=data.getInt("RealmTime");
                if(elapsed>=60)return;
                if(intact()&&data.getLong("SporePause")<=l.getGameTime()&&draw(32)){
                    data.putInt("RealmTime",++elapsed);
                    status=elapsed==60?"空手收获":"界外试育 "+elapsed+"/60";
                    l.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,worldPosition.getX()+.5,worldPosition.getY()+2,worldPosition.getZ()+.5,6,.6,.9,.6,.04);
                }else status="检查罐体、干扰与32 M/s供给";
                sync();if(elapsed<60)l.scheduleTick(worldPosition,core,20);return;
            }
            if(job!=null&&job.getBoolean("Creative")&&intact()){seconds=duration;status="成熟";sync();return;}
            if(crop<0||seconds>=duration)return;
            String previous=status;status="待供魔 · 检查池位、归属和余量";
            if(getPersistentData().getLong("SporePause")>l.getGameTime())status="孢子干扰 · 暂停供魔";
            else if(!intact())status="§e结构不完整或区块未加载";
            else for(var d:Direction.values()){
                if(d==Direction.UP)continue;
                var b=worldPosition.relative(d,d==Direction.DOWN?1:2);
                if(l.hasChunkAt(b)&&l.getBlockEntity(b) instanceof RouteNodeEntity n&&n.kind().storage()&&n.mayUseOwner(owner)&&n.spend(job==null?4:BloomMap.costRate(job.getInt("Mode")))){
                    seconds++;status=(job==null?4:BloomMap.costRate(job.getInt("Mode")))+" M/s";
                    if(seconds==duration)l.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,worldPosition.getX()+.5,worldPosition.getY()+4,worldPosition.getZ()+.5,20,1,.4,1,.1);
                    break;
                }
            }
            if(!previous.equals(status)||status.endsWith(" M/s"))sync();
            if(seconds<duration)l.scheduleTick(worldPosition,core,20);
        }
        void say(Player p,String s){p.displayClientMessage(Component.literal(s),true);}
        void notice(Player p){
            String job=crop<0?"成熟皿登记 · 水桶配液 · 手持产物选种":new ItemStack(ArcanaContent.item(GardenSeeds.ALL[crop].id())).getHoverName().getString()+" "+seconds+"/90 "+(seconds>=duration?"§a空手采收":status);
            say(p,"§b生长液 "+liquid+"/8000  §f"+job);
        }
        boolean has(Player p,Item item,int count){return p.getInventory().countItem(item)>=count;}
        void take(Player p,Item item,int count){
            if(!p.isCreative()&&count>0)p.getInventory().clearOrCountMatchingItems(s->s.is(item),count,p.inventoryMenu.getCraftSlots());
        }
        public boolean guardSpores(java.util.UUID source){
            if(job==null||seconds>=duration||!source.equals(owner)||!intact())return false;
            var t=getPersistentData();
            if(t.getLong("SporeRest")>level.getGameTime())return true;
            t.putLong("SporeRest",level.getGameTime()+400);
            if(t.getBoolean("Isolation")){
                t.remove("Isolation");status="孢膜已吸收喷吐";
            }else{
                t.putLong("SporePause",level.getGameTime()+200);status="孢子干扰 · 暂停十秒";
            }
            sync();return true;
        }
        void click(ServerPlayer p){
            if(!p.getUUID().equals(owner)){say(p,"§e仅培养罐主人可以操作");return;}
            var held=p.getMainHandItem();
            if(held.is(com.tnc.tnc.life.routes.RouteContent.item("spore_film"))){
                if(!intact()){say(p,"请先修补培养罐");return;}
                if(getPersistentData().getBoolean("Isolation")){say(p,"已有一层隔离孢膜");return;}
                if(!p.isCreative())held.shrink(1);
                getPersistentData().putBoolean("Isolation",true);sync();say(p,"下一次孢子喷吐将被隔离");return;
            }
            if(!intact()){
                for(int i=0;i<45;i++)if(i!=4){
                    var q=worldPosition.offset(offset(i));
                    if(allowed(level,q,p)&&level.isEmptyBlock(q)&&level.isUnobstructed(Blocks.STONE.defaultBlockState(),q,net.minecraft.world.phys.shapes.CollisionContext.empty()))
                        level.setBlock(q,wall.defaultBlockState().setValue(CELL,i),3);
                }
                if(!intact()){say(p,"§e请清空缺损位置，加载所有区块后再修复");return;}
            }
            if(realmCrop(p,held))return;
            if(job!=null){
                if(held.isEmpty()&&seconds>=duration){BloomBreed.collect(p,this,false);return;}
                if(held.is(Items.SHEARS)&&seconds<duration){
                    if(preview==-5&&confirm>=level.getGameTime())BloomBreed.collect(p,this,true);
                    else{preview=-5;confirm=level.getGameTime()+80;say(p,"再次剪切撤单，只退暂存植株，不退耗材");}
                    return;
                }
                say(p,label+" · "+seconds+"/"+duration+" "+(seconds>=duration?"空手领取":status));return;
            }
            if(held.is(Items.SHEARS)&&crop>=0&&seconds<duration){
                if(preview!=-4||confirm<level.getGameTime()){
                    preview=-4;confirm=level.getGameTime()+80;say(p,"§c再次用剪刀撤单，已投入的材料、液体和魔力不退");return;
                }
                seconds=0;crop=-1;preview=-1;status="";sync();say(p,"已撤单");return;
            }
            if(held.isEmpty()){
                if(seconds>=duration&&crop>=0){
                    var result=BloomBreed.stamp(p,new ItemStack(ArcanaContent.item(GardenSeeds.ALL[crop].id())));
                    if(p.getInventory().getFreeSlot()<0){say(p,"请留一格背包");return;}
                    BloomBreed.recordPlant(p,result);if(!p.getInventory().add(result)){say(p,"背包已满，成品保留");return;}
                    seconds=0;crop=-1;preview=-1;status="";sync();say(p,"§a采收完成");return;
                }
                if(crop<0&&p.isShiftKeyDown()){
                    if(preview!=-2||confirm<level.getGameTime()){
                        preview=-2;confirm=level.getGameTime()+80;say(p,"§e再次潜行空手确认拆罐，剩余生长液会排空");return;
                    }
                    level.removeBlock(worldPosition,false);
                    if(!p.isCreative())p.getInventory().placeItemBackInInventory(new ItemStack(core));return;
                }
                if(crop<0)BloomBreed.open(p,this);else notice(p);return;
            }
            if(held.is(Items.WATER_BUCKET)){
                if(liquid>7000){say(p,"补液仓已满");return;}
                if(!p.isCreative()&&(!has(p,Items.BONE_MEAL,1)||!has(p,Items.KELP,1))){say(p,"每桶另需骨粉、海带各 1");return;}
                take(p,Items.BONE_MEAL,1);take(p,Items.KELP,1);
                if(!p.isCreative())p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));
                preview=-1;liquid+=1000;sync();notice(p);return;
            }
            if(crop>=0){notice(p);return;}
            var tag=MotherCase.source(p);
            boolean mother=tag!=null&&p.getUUID().equals(owner);
            var data=p.getPersistentData();
            if(!data.contains(Player.PERSISTED_NBT_TAG))data.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
            var book=data.getCompound(Player.PERSISTED_NBT_TAG);
            if(held.is(ArcanaContent.item("vine_culture"))){
                if(book.getBoolean("tnc_bloom")){say(p,"已登记，不重复消耗培养皿");return;}
                if(!mother||held.getTag()==null||held.getTag().getInt("Sprout")<61){say(p,"需穿戴或装匣本人母株并手持成熟皿");return;}
                if(preview!=-3||confirm<level.getGameTime()){
                    preview=-3;confirm=level.getGameTime()+80;say(p,"§e再次点击永久登记，将消耗整皿，不产活藤");return;
                }
                book.putBoolean("tnc_bloom",true);if(!p.isCreative())held.shrink(1);preview=-1;say(p,"§a已登记母株 · 每批需 20 储魔");return;
            }
            for(int i=0;i<GardenSeeds.ALL.length;i++){
                var seed=GardenSeeds.ALL[i];
                if(!held.is(ArcanaContent.item(seed.product())))continue;
                if(preview!=i||confirm<level.getGameTime()){
                    preview=i;confirm=level.getGameTime()+100;
                    say(p,"§a"+new ItemStack(ArcanaContent.item(seed.id())).getHoverName().getString()+" §f· "+seed.food()+" + 根种 1 · 20 储魔 · 再点确认");return;
                }
                if(liquid<4000){say(p,"§e需 4000 mB 起步 · 水桶配液");return;}
                var root=ArcanaContent.item("mana_root_seed");
                if(!p.isCreative()){
                    if(!book.getBoolean("tnc_bloom")||!mother){say(p,"请穿戴或装匣认主荆棘暴君藤并用成熟皿登记");return;}
                    if(tag.getInt("PlantMana")<20){say(p,"母株储魔不足 20");return;}
                    if(held.getCount()<seed.count()||!has(p,root,1)||!has(p,seed.extra(),seed.quantity())){
                        say(p,"§e手持 "+seed.food()+" 的主材料，背包备齐辅料与蓄魔根种");return;
                    }
                    take(p,root,1);take(p,seed.extra(),seed.quantity());held.shrink(seed.count());
                    tag.putInt("PlantMana",tag.getInt("PlantMana")-20);
                    if(i==0||i==3||i==16)p.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE));
                }
                liquid-=1000;crop=i;seconds=0;preview=-1;status="等待供魔";sync();
                level.scheduleTick(worldPosition,core,20);notice(p);return;
            }
            say(p,"§e手持原植物产物 · 例如藤筋、回声豆、岩纹叶");
        }
    }
}