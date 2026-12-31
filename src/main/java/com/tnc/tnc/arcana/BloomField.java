package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;
import static com.tnc.tnc.arcana.BloomMap.*;
import static com.tnc.tnc.arcana.BloomBreed.*;

public final class BloomField {
    private BloomField(){}
    public static final String[] GUIDE={
        "草甸 · 晨晖盘葵|黎明后 10 秒内的露天向日葵|成株经历黎明，再拿空瓶收蜜",
        "河岸 · 灯愿蒲|傍晚后剪湿地兰花（蓝花美耳草）|成熟后空手收远照果",
        "草甸或石窟 · 回声豆|靠近音符盒依次奏响 C、E、G|成熟空手收豆荚",
        "寒地 · 霜鸣蒿|寒冷群系的蕨或雪层|带两个空瓶采霜露",
        "山脊或寒地 · 星憩蕊|夜间高地绒球葱，带紫晶观察 10 秒再剪|成株放出花灵，等它们夜间返回",
        "针叶林 · 甜浆果丛|普通甜浆果丛，不需要研究|成熟右键采集，备 4 颗",
        "山脊或石窟 · 岩函蕨|无结构引用区块的主世界原石层|成熟空手收岩纹叶",
        "河岸 · 雾织棉|晨间湿蕨，天空光 8 至 11|成株在清晨或雨停后结绒",
        "高山 · 风铃帆草|高于海平面至少 20 格的露天草|成熟空手采纤维",
        "草甸或暖地 · 共生蜜簇|蜜蜂附近 8 格的盛开杜鹃花丛|三次蜂访或使用授粉刷",
        "暖地 · 梯脊藤|用剪刀右键原版藤蔓|留出四格高度，成熟采藤筋",
        "暖地 · 炉息椒|点燃营火或熔岩旁 2 格内的红蘑菇|成熟采暖椒，另备两块腐肉",
        "林地 · 野生夜窗瓠|破坏天空光低于 8 的棕蘑菇，1/8 掉种|土上夜间或弱光种植，另备南瓜",
        "河岸 · 换羽荚|河流或沼泽的湿蕨，避开晨雾条件|成熟收荚壳，另备四支箭",
        "林地 · 影裁花|天空光 8 至 11 的矢车菊|成熟收影绢",
        "海岸 · 盐墨菌|海滩或海洋群系，水边 4 格内棕蘑菇|成熟收盐墨，另备蜘蛛眼",
        "浅水 · 镜潭莲|浮萍下是一格水源，再下为泥土或黏土|拿空瓶采镜露",
        "林地 · 星露藤|夜间露天甜浆果丛|成熟空手采星露果",
        "林地 · 钟眠草|睡醒一分钟内，床旁 3 格内的绒球葱|成株旁两格内真实睡醒再采叶",
        "草甸 · 脉舞铃花|副手持田间调律铃，剪罂粟|首次浇水认主，成熟采舞瓣"
    };
    public static final String[] RARE={"再生芽","霜脉","琥珀髓","回声腔","星核"};
    public static final String[] EFFECT={"首击低于半血时回 3，冷却 12 秒","首次击中缓速敌人加 4，冷却 6 秒","成功格挡返还 5 共鸣","每第四次主手命中向旁敌弹射 4 伤","嫁接命中额外触发 3 点护盾"};
    public static final String[] PATH={"猎眼","晨露","硬壳","轻羽","破阵","续战","快绽","深根"};
    public static final String[] BOON={"攻击高于七成血的敌人加 3 伤","主手每第四击给伤员回 2 血","单次重创达到 8 伤时减 4，冷却 8 秒","疾跑满两秒后移速加 12%","命中消耗 4 共鸣加 3 伤，冷却 2 秒","每第三击回 4 共鸣","副手冷却缩至 6 秒，消耗加 4","副手消耗减 5，冷却延至 10 秒"};
    public static final int[] NEED={4,7,10,13,16};
    public static final String[] ING={"恶魂之泪","雪球","蜂蜜块","回响碎片","末影珍珠"};
    public static final String[] ENTRY={
        "主手普通书，潜行对空右键打开本册","点选目标后手持剪刀，在附近追踪成株","剪刀右键原版样本，普通研究首次十次保底","湿地指下雨或脚下土块侧边接水","魔植成熟用空手或瓶采收，剪刀只取种","产物放背包再开本册即可登记，不扣材料",
        "开启魔力视界，理智高于 80 寻找异界精灵","带未附魔、耐久过半的剑或斧换寄生种","魔力锻造荆棘暴君藤、随身皿和共生培养罐","穿母株，右键接种，背包留皿吸满 60 储魔","留出 3×3×5 空间，浅魔池贴底座外侧","手持成熟皿对罐点两次登记，整皿会消耗",
        "每桶水配骨粉和海带各一，至少加四桶","穿本人母株，手持产物点罐两次","每批消耗根种、20 储魔、1000 mB 和 360 M","90 秒后空手采收，缺魔暂停","空手点空罐，选主株；战利品放副手喂养","双手各 5 级，潜行施放副手后接主手",
        "5 级杂交或变异，10 级同种进阶","收集四种原料开始解锁稀有芽","使用空罐的育成页，选择背包中的主株","15 级、采收四种基础植并掌握三招可觉醒","觉醒可付费改选；稀有芽可遗传，觉醒不传","主副手各一株，配帽子和胸甲激活四件共鸣"
    };
    static int sampleMask(ServerPlayer p){
        var b=book(p);int mask=b.getInt("FieldAlbum");
        for(int i=0;i<20;i++)if((mask&(1<<i))==0&&p.getInventory().countItem(ArcanaContent.item(GardenSeeds.ALL[i].product()))>0)mask|=1<<i;
        if(mask!=b.getInt("FieldAlbum"))b.putInt("FieldAlbum",mask);
        return mask;
    }
    static void open(ServerPlayer p){
        var d=new CompoundTag();var b=book(p);
        d.putBoolean("Field",true);d.putInt("Samples",sampleMask(p));d.putInt("Raised",b.getInt("BloomAlbum"));
        d.putInt("Crowns",b.getInt("CrownBook"));d.putInt("Track",b.getInt("FieldTrack")-1);d.putBoolean("Registered",b.getBoolean("tnc_bloom"));
        d.putInt("Links",b.getInt("BloomLinks"));sendView(p,d);
    }
    static void track(ServerPlayer p,int n){
        if(!p.getMainHandItem().is(Items.BOOK)||!p.isAlive()||p.isSpectator()||n<0||n>20)return;
        book(p).putInt("FieldTrack",n);
        p.displayClientMessage(Component.literal(n==0?"已停止寻植":"§a手持剪刀寻找 "+names[n-1]+" 的原料"),true);
    }
    static final class Search {
        int key,step;BlockPos origin,nearest;net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
    }
    static final Map<ServerPlayer,Search> scans=new WeakHashMap<>();
    static void scan(ServerPlayer p){
        if(!p.getMainHandItem().is(Items.SHEARS)||p.isSpectator()||!p.isAlive()){scans.remove(p);return;}
        int i=book(p).getInt("FieldTrack")-1;if(i<0||i>=20){scans.remove(p);return;}
        var l=p.serverLevel();var s=scans.computeIfAbsent(p,k->new Search());
        if(s.step==0||s.dimension!=l.dimension()||s.key!=i||!s.origin.closerToCenterThan(p.position(),8)){
            s.dimension=l.dimension();s.key=i;s.step=0;s.origin=p.blockPosition();s.nearest=null;
        }
        var block=i==5?Blocks.SWEET_BERRY_BUSH:ForgeRegistries.BLOCKS.getValue(net.minecraft.resources.ResourceLocation.parse("tnc:"+(i==12?"wild_night_gourd":GardenSeeds.ALL[i].block())));
        if(block==null||block==Blocks.AIR)return;
        var q=new BlockPos.MutableBlockPos();
        // 21 x 21 x 7 over 3 seconds. Never request missing chunks.
        for(int end=Math.min(3087,s.step+52);s.step<end;s.step++){
            q.setWithOffset(s.origin,s.step%21-10,s.step/441-3,s.step/21%21-10);
            if(!l.hasChunkAt(q)||!l.getBlockState(q).is(block)||com.tnc.tnc.home.TownProtection.denied(p,q))continue;
            if(s.nearest==null||q.distSqr(s.origin)<s.nearest.distSqr(s.origin))s.nearest=q.immutable();
        }
        if(s.step<3087)return;
        s.step=0;var found=s.nearest;
        if(found!=null&&l.hasChunkAt(found)&&l.getBlockState(found).is(block)&&!com.tnc.tnc.home.TownProtection.denied(p,found)){
            p.displayClientMessage(Component.literal("§a"+names[i]+" 原株  "+found.toShortString()),true);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,false,found.getX()+.5,found.getY()+1,found.getZ()+.5,.2f,.2f,.2f,0,6));
        }else p.displayClientMessage(Component.literal("§7附近未见原株 · "+GUIDE[i].split("[|]")[1]),true);
    }

    public static int rare(ItemStack s){
        int r=s.hasTag()?s.getTag().getInt("GardenRare"):0;return r>=1&&r<=5?r:0;
    }
    public static int path(ItemStack s){
        int r=s.hasTag()?s.getTag().getInt("GardenAwake"):0;return r==1||r==2?r:0;
    }
    static boolean awake(ServerPlayer p,EquipmentSlot slot,int n){
        var s=p.getItemBySlot(slot);
        return path(s)==n&&BloomPower.valid(BloomTraits.at(p,slot),slot)&&level(xp(s))>=15;
    }
    static boolean talent(ServerPlayer p,int n){
        for(var slot:BloomTraits.slots){
            var s=p.getItemBySlot(slot);
            if(rare(s)==n&&BloomPower.valid(BloomTraits.at(p,slot),slot))return true;
        }
        return false;
    }
    static boolean unlocked(int mask,int links,int lv){
        return lv>=15&&Integer.bitCount(mask&0xfffff)>=4&&Integer.bitCount(links&0x1ffffff)>=3;
    }
    static int inherited(int left,int right){return left>0?left:right;}
    static void pass(ServerPlayer p,ItemStack a,ItemStack b,ItemStack child){
        int r=inherited(rare(a),rare(b));if(r==0||kind(child)==86)return;
        var data=book(p);String key="GardenMiss"+kind(child)+"_"+r;
        boolean success=rare(a)==rare(b)||data.getBoolean(key)||p.getRandom().nextBoolean();
        data.putBoolean(key,!success);
        if(success)child.getOrCreateTag().putInt("GardenRare",r);
    }
    static void panel(ServerPlayer p,CompoundTag d){
        d.putInt("Samples",sampleMask(p));d.putInt("Raised",book(p).getInt("BloomAlbum"));
        d.putInt("Links",book(p).getInt("BloomLinks"));
    }
    static void train(ServerPlayer p,BloomVat.Tank t,Menu u,ItemStack a,int key){
        int k=kind(a),lv=level(xp(a));var d=new CompoundTag();panel(p,d);
        if(key==30||key==31||key==32||key>=40&&key<45){
            u.training=key==30?0:key;
            u.trainID=a.getTag().getUUID("PlantID");
        }
        int choice=u.training;
        boolean awaken=choice==31||choice==32;
        boolean bud=choice>=40&&choice<45;
        int index=bud?choice-40:0;
        int cost=awaken?320:160;
        var material=awaken?ArcanaContent.item("star_dew_fruit"):new Item[]{Items.GHAST_TEAR,Items.SNOWBALL,Items.HONEY_BLOCK,Items.ECHO_SHARD,Items.ENDER_PEARL}[index];
        int qty=awaken?2:1;
        var crystal=Items.AMETHYST_SHARD;int count=awaken?4:2;
        String reason="";
        if(!a.getTag().getUUID("PlantID").equals(u.trainID))reason="已换株，请重新选择";
        else if(!awaken&&!bud)reason="选择一项进行预览，确认后才扣料";
        else if(a.getTag().getInt("RestUntil")>clock(p)&&!p.isCreative())reason="整备中";
        else if(bud&&k==86)reason="吞噬花只能觉醒，不能植入稀有芽";
        else if(bud&&rare(a)==index+1||awaken&&path(a)==choice-30)reason="该效果已启用";
        else if(!p.isCreative()){
            if(awaken&&!unlocked(d.getInt("Raised"),d.getInt("Links"),lv))reason="需 15 级、4 种基础战植、3 招";
            else if(bud&&(lv<10||Integer.bitCount(d.getInt("Samples"))<NEED[index]))reason="需 10 级及 "+NEED[index]+" 种原料记录";
            else if(!t.has(p,material,qty)||!t.has(p,crystal,count))reason="材料不足";
        }
        if(key==39&&reason.isEmpty()){
            if(!p.isCreative()&&!t.draw(cost))reason="相邻魔池余量不足";
            else{
                t.take(p,material,qty);t.take(p,crystal,count);
                a.getTag().putInt(awaken?"GardenAwake":"GardenRare",awaken?choice-30:index+1);
                p.getInventory().setChanged();u.training=0;
                reason=awaken?"觉醒完成":"稀有芽已植入";
                BloomPower.fx(p,t.getBlockPos().getCenter().add(0,2,0),net.minecraft.core.particles.ParticleTypes.END_ROD,24,.6);
            }
        }
        d.putBoolean("Train",true);d.putInt("Select",u.training);
        d.putInt("Slot",foodSlot(k));d.putString("Plant",info(p,a));
        d.putString("Active",(path(a)==0?"未觉醒":PATH[foodSlot(k)*2+path(a)-1])+" / "+(rare(a)==0?"无稀有芽":RARE[rare(a)-1]));
        d.putString("Bill",(awaken?"星露果 ×2":ING[index]+" ×1")+"  紫晶碎片 ×"+count+"  "+cost+" M");
        d.putString("Note",reason);u.nonce=p.getRandom().nextLong();u.expiry=p.tickCount+1200;
        d.putLong("Token",u.nonce);sendView(p,d);
    }
}
