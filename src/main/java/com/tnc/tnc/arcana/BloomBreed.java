package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.network.*;
import net.minecraftforge.registries.ForgeRegistries;
import static com.tnc.tnc.arcana.BloomMap.*;
import static com.tnc.tnc.arcana.BloomTrial.NET;

public final class BloomBreed {
    public record View(CompoundTag data){}
    public record Act(long nonce,int key){}
    public static void send(long nonce,int key){NET.sendToServer(new Act(nonce,key));}
    static void register(){
        NET.messageBuilder(View.class,2,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->b.writeNbt(m.data)).decoder(b->new View(b.readNbt()))
            .consumerMainThread((m,c)->{com.tnc.tnc.arcana.client.BreedScreen.open(m.data);c.get().setPacketHandled(true);}).add();
        NET.messageBuilder(Act.class,3,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b)->{b.writeLong(m.nonce);b.writeInt(m.key);}).decoder(b->new Act(b.readLong(),b.readInt()))
            .consumerMainThread((m,c)->{var p=c.get().getSender();if(p!=null)act(p,m);c.get().setPacketHandled(true);}).add();
    }
    static CompoundTag book(ServerPlayer p){
        var d=p.getPersistentData();
        if(!d.contains(Player.PERSISTED_NBT_TAG))d.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return d.getCompound(Player.PERSISTED_NBT_TAG);
    }
    public static int kind(ItemStack s){
        if(s.isEmpty())return -1;
        var k=ForgeRegistries.ITEMS.getKey(s.getItem());
        if(k==null||!k.getNamespace().equals("tnc"))return -1;
        if(k.getPath().equals("frenzy_vine"))return 40;
        for(int i=0;i<20;i++)if(ids[i].equals(k.getPath())){
            int n=s.hasTag()?s.getTag().getInt("Hybrid"):0;
            return n>=20&&n<87&&carrier[n]==i?n:i;
        }
        return -1;
    }
    static int clock(ServerPlayer p){return p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME));}
    static int xp(ItemStack s){return s.hasTag()?s.getTag().getInt("Nourish"):0;}
    static String gene(ItemStack s,boolean side){
        String k=side?"BudB":"BudA";
        if(kind(s)==86)return "";
        if(s.hasTag()&&s.getTag().contains(k))return s.getTag().getString(k);
        return side?"":seed[carrier[kind(s)]];
    }
    static boolean owned(ServerPlayer p,ItemStack s){
        return kind(s)>=0&&s.getCount()==1&&(!s.hasTag()||!s.getTag().hasUUID("Grower")||p.getUUID().equals(s.getTag().getUUID("Grower")));
    }
    static ItemStack stamp(ServerPlayer p,ItemStack s){
        var n=s.getOrCreateTag();
        if(!n.hasUUID("PlantID"))n.putUUID("PlantID",UUID.randomUUID());
        n.putUUID("Grower",p.getUUID());
        if(!n.contains("BudA"))n.putString("BudA",gene(s,false));
        return s;
    }
    static final class Menu {
        final BlockPos pos;
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension; long nonce; int expiry;
        final List<UUID> list=new ArrayList<>();
        int left,right=1; boolean keep,sign,confirm;
        int training;UUID trainID;
        int mode,warnTick,source,target,receipt=-1,saveSlot;
        String message="";
        Menu(BlockPos pos){this.pos=pos;}
    }
    static final Map<ServerPlayer,Menu> menus=new WeakHashMap<>();
    static void open(ServerPlayer p,BloomVat.Tank t){
        for(var s:p.getInventory().items)if(owned(p,s)&&s.hasTag()&&s.getTag().hasUUID("Grower"))recordPlant(p,s);
        var ui=new Menu(t.getBlockPos());ui.dimension=p.level().dimension();
        for(int i=0;i<36;i++){
            var s=p.getInventory().getItem(i);
            if(i!=p.getInventory().selected&&owned(p,s)&&!BloomMortar.deployed(p,s)){
                var id=stamp(p,s).getTag().getUUID("PlantID");
                if(!ui.list.contains(id))ui.list.add(id);
            }
        }
        menus.put(p,ui);
        show(p,t,ui,0);
    }
    static ItemStack find(ServerPlayer p,UUID id){
        ItemStack found=ItemStack.EMPTY;
        for(int i=0;i<41;i++){
            var s=p.getInventory().getItem(i);
            if(owned(p,s)&&s.hasTag()&&s.getTag().hasUUID("PlantID")&&s.getTag().getUUID("PlantID").equals(id)){
                if(BloomMortar.deployed(p,s)||!found.isEmpty()||i>=36||i==p.getInventory().selected)return ItemStack.EMPTY;
                found=s;
            }
        }
        return found;
    }
    static void act(ServerPlayer p,Act a){
        if(a.key>=200&&a.key<=220){BloomField.track(p,a.key-200);return;}
        var u=menus.get(p);
        if(u==null||u.dimension!=p.level().dimension()||u.nonce!=a.nonce||p.tickCount>u.expiry||!p.isAlive()||p.isSpectator()||!p.getMainHandItem().isEmpty()
            ||!u.pos.closerToCenterThan(p.position(),6)||!(p.level().getBlockEntity(u.pos) instanceof BloomVat.Tank t)
            ||!p.getUUID().equals(t.owner)||!BloomVat.allowed(p.level(),u.pos,p)||t.crop>=0||t.getPersistentData().contains("RealmSeed")||!t.intact())return;
        u.nonce=0;
        show(p,t,u,a.key);
    }
    static String info(ServerPlayer p,ItemStack s){
        int rest=Math.max(0,s.getTag().getInt("RestUntil")-clock(p));
        return names[kind(s)]+" "+s.getTag().getUUID("PlantID").toString().substring(0,3)+" L"+level(xp(s))+" "+xp(s)+"点"+(rest>0?" 整备"+((rest+19)/20)+"秒":"");
    }
    static String buds(ItemStack s){
        String a=gene(s,false),b=gene(s,true);
        if(kind(s)==86)return appetite(s);
        return (s.hasTag()&&s.getTag().getBoolean("Side")?"":"◆")+a+(b.isEmpty()?"":" / "+(s.getTag().getBoolean("Side")?"◆":"")+b);
    }
    static boolean inherits(boolean locked,boolean guaranteed,boolean roll){return locked||guaranteed||roll;}
    static String pity(int k,String g){return "BudPity_"+k+"_"+g;}
    static void show(ServerPlayer p,BloomVat.Tank t,Menu u,int key){
        var d=new CompoundTag();
        int count=u.list.size();
        boolean pay=key==8&&u.confirm;
        u.confirm=key==8&&!pay;
        if(key>=20&&key<=24){
            u.mode=key-20;u.saveSlot=u.target=u.source=0;u.sign=false;u.keep=false;
        }
        if(key>=100&&key<140)u.mode=0;
        d.putInt("ModeID",u.mode);
        if(count>0||u.mode==3){
            if(count>0&&(key==1||key==2))u.left=Math.floorMod(u.left+(key==1?-1:1),count);
            if(count>0&&(key==3||key==4))u.right=Math.floorMod(u.right+(key==3?-1:1),count);
            if(key==5&&count>1){int tmp=u.left;u.left=u.right;u.right=tmp;}
            if(key==6)u.keep=!u.keep;
            if(key==7)u.source++;
            if(key==13)u.saveSlot=(u.saveSlot+1)%3;
            if(key>=100&&key<140){
                int row=key-100,ia=-1,ib=-1;
                for(int i=0;i<count;i++){
                    int n=baseKind(kind(find(p,u.list.get(i))));
                    if(n==first[row])ia=i;
                    if(n==second[row])ib=i;
                }
                if(ia>=0&&ib>=0){u.left=ia;u.right=ib;u.keep=false;u.source=u.target=u.saveSlot=0;u.sign=false;}
                else u.message="缺少背包亲本 "+names[first[row]]+" × "+names[second[row]];
            }
            if(key==9)u.sign=!u.sign;
            if(key==10){u.target++;u.sign=false;}
            if(key>=1&&key<7){u.source=u.saveSlot=0;u.target=0;u.sign=false;}
            var a=u.mode==3?emptySeed(p):find(p,u.list.get(u.left));
            var b=u.mode==3?a:find(p,u.list.get(u.right%count));
            if(a.isEmpty()||b.isEmpty()){t.say(p,"背包已变动，请重新开罐");menus.remove(p);return;}
            if(u.mode!=3&&key>=30&&key<=44){
                u.confirm=false;BloomField.train(p,t,u,a,key);return;
            }
            u.training=0;
            var na=a.getTag();var nb=b.getTag();
            int ka=kind(a),kb=kind(b),mix=mix(baseKind(ka),baseKind(kb));
            if(key==15&&u.mode==4&&a!=b){nb.putBoolean("MealOK",!nb.getBoolean("MealOK"));}
            if(u.mode!=3&&(key==11||key==12)){
                u.message=key==11?feed(p,t,a):express(p,t,a);
                show(p,t,u,0);return;
            }
            if(u.mode>=2){
                if(special(p,t,u,a,b,d,pay))return;
            }else{
            boolean evolve=u.mode==1;
            if(evolve)mix=ka<20?60+ka:-1;
            boolean keep=!evolve&&(u.keep||mix<0);
            int out=keep||mix<0?ka:mix;
            var primaries=new ArrayList<>(List.of(gene(a,false)));
            for(String g:List.of(gene(a,true),book(p).getString("Line1_"+out),book(p).getString("Line2_"+out)))
                if(!g.isEmpty()&&!primaries.contains(g))primaries.add(g);
            String primary=primaries.get(Math.floorMod(u.source,primaries.size()));
            if(key==7){u.sign=false;u.target=0;}
            boolean canFix=!evolve&&ka==kb&&a!=b&&level(xp(a))>=10&&level(xp(b))>=10
                &&(gene(a,false).equals(primary)||gene(a,true).equals(primary))&&(gene(b,false).equals(primary)||gene(b,true).equals(primary));
            if(!canFix)u.saveSlot=0;
            d.putBoolean("Fix",canFix);
            d.putString("Save",u.saveSlot==0?"不定系":"定系 "+u.saveSlot+" · 覆盖 "+book(p).getString("Line"+u.saveSlot+"_"+out));
            var opts=new ArrayList<>(List.of(""));
            for(boolean side:new boolean[]{false,true}){
                String g=gene(b,side);
                if(!g.equals(primary)&&!opts.contains(g))opts.add(g);
            }
            String secondary=opts.get(Math.floorMod(u.target,opts.size()));
            boolean lucky=book(p).getBoolean(pity(out,secondary));
            if(secondary.isEmpty()||lucky)u.sign=false;
            int mana=evolve?50:keep?20:40,fluid=evolve?2000:keep?1000:1500;
            var costs=new LinkedHashMap<Item,Integer>();
            if(evolve)costs.put(ArcanaContent.item("spirit_iron"),2);else costs.put(ArcanaContent.item("mana_root_seed"),1);
            if(!keep&&!evolve||u.sign)costs.put(Items.AMETHYST_SHARD,(keep||evolve?0:2)+(u.sign?2:0));
            if(u.sign){costs.put(ArcanaContent.item("paper_bark"),1);costs.put(ArcanaContent.item("shadow_silk"),1);}
            String problem="";
            var n=MotherCase.source(p);
            if(ka==86||kb==86)problem="吞噬花不能繁育，请切到吞食";
            else if(evolve&&(ka!=kb||ka>=20))problem="进阶需要两株同名基础种";
            else if(evolve&&!p.isCreative()&&Math.min(xp(a),xp(b))<180)problem="进阶需要双亲均达 10 级";
            else if(a==b)problem="需要两个不同个体，请切换右侧亲本";
            else if(!p.isCreative()){
                if(level(xp(a))<5||level(xp(b))<5)problem="双亲均需 5 级 · 60 养分";
                else if(Math.max(na.getInt("RestUntil"),nb.getInt("RestUntil"))>clock(p))problem="亲本整备中，稍后刷新";
                else if(!book(p).getBoolean("tnc_bloom"))problem="先用成熟皿登记母株";
                else if(n==null||!n.hasUUID("RootedOwner")||!p.getUUID().equals(n.getUUID("RootedOwner"))||n.getInt("PlantMana")<mana)problem="穿戴或装匣本人荆棘暴君藤并补足储魔";
                else if(t.liquid<3000+fluid)problem="生长液至少 "+(3000+fluid)+" mB";
                else for(var e:costs.entrySet())if(!t.has(p,e.getKey(),e.getValue())){problem="缺少 "+e.getKey().getDescription().getString()+" ×"+e.getValue();break;}
            }
            if(pay&&problem.isEmpty()&&u.receipt==out){
                var job=new CompoundTag();
                job.put("Left",a.save(new CompoundTag()));job.put("Right",b.save(new CompoundTag()));
                job.putInt("Line",u.saveSlot);job.putInt("Out",out);job.putString("Main",primary);job.putString("Side",secondary);
                job.putBoolean("Lock",u.sign);job.putInt("Duration",evolve?240:keep?90:180);job.putInt("Mode",u.mode);
                job.putBoolean("Creative",p.isCreative());
                if(!p.isCreative()){
                    for(var e:costs.entrySet())t.take(p,e.getKey(),e.getValue());
                    t.liquid-=fluid;n.putInt("PlantMana",n.getInt("PlantMana")-mana);
                }
                a.shrink(1);b.shrink(1);p.getInventory().setChanged();
                t.job=job;t.duration=job.getInt("Duration");t.label=names[out];t.seconds=0;t.crop=carrier[out];t.status="等待供魔";t.preview=-1;t.sync();
                p.level().scheduleTick(t.getBlockPos(),BloomVat.core,20);
                menus.remove(p);d.putBoolean("Close",true);sendView(p,d);t.say(p,"已开始培养 "+names[out]);return;
            }
            u.receipt=out;
            d.putInt("Kind",out);d.putString("L",info(p,a));d.putString("R",info(p,b));
            d.putString("A",buds(a));d.putString("B",buds(b));
            d.putString("Mode",evolve?"同类进阶":mix<0?"仅可留种":keep?"保形留种":"定向杂交");
            d.putString("Out",names[out]+" · "+schools[out]+" · "+new String[]{"帽子","胸甲","主手","副手"}[carrier[out]/5]);
            d.putString("Primary",primary);d.putString("Secondary",secondary.isEmpty()?"不传":secondary);
            d.putString("Rate",secondary.isEmpty()?"只传主芽":lucky?"保底 100%":u.sign?"留纹签 100%":"50% · 失败下次必得");
            int rare=BloomField.inherited(BloomField.rare(a),BloomField.rare(b));
            if(rare>0){
                boolean safe=BloomField.rare(a)==BloomField.rare(b)||book(p).getBoolean("GardenMiss"+out+"_"+rare);
                d.putString("Rate",d.getString("Rate")+" · "+BloomField.RARE[rare-1]+(safe?" 必传":" 50%"));
            }
            d.putString("Bill",mana+" 储魔 · "+fluid+" mB · "+(evolve?"240 秒 / 2880 M":keep?"90 秒 / 720 M":"180 秒 / 1440 M"));
            d.putString("Cost",(evolve?"灵纹铁 ×2":"根种 ×1"+(keep?"":"  紫晶 ×2"))+(u.sign?"  留纹签[纸皮、影绢、紫晶×2]":""));
            d.putString("Note",!u.message.isEmpty()?u.message:problem.isEmpty()?"双亲归还 · 整备 120 在线秒":problem);
            d.putBoolean("Confirm",u.confirm&&problem.isEmpty());u.confirm=d.getBoolean("Confirm");
            d.putBoolean("Sign",u.sign);
        }
        }else d.putString("Note","将亲本放入背包，主手留空");
        u.message="";u.nonce=p.getRandom().nextLong();u.expiry=p.tickCount+1200;
        d.putInt("Links",book(p).getInt("BloomLinks")&0x1ffffff);
        d.putLong("Token",u.nonce);d.putInt("Count",count);d.putInt("Fluid",t.liquid);sendView(p,d);
    }
    static void sendView(ServerPlayer p,CompoundTag d){NET.send(PacketDistributor.PLAYER.with(()->p),new View(d));}
    static String feed(ServerPlayer p,BloomVat.Tank t,ItemStack a){
        var b=book(p);long day=p.serverLevel().getServer().overworld().getGameTime()/24000;
        int used=b.getLong("FedDay")==day?b.getInt("FedToday"):0;
        int budget=Math.min(100,Math.min(240-used,1160-xp(a)));
        if(budget<=0)return "已满级或今日已喂满 240 点";
        var f=p.getOffhandItem();
        int unit=f.is(com.tnc.tnc.life.routes.RouteContent.item("root_humus"))?8:f.is(Items.GHAST_TEAR)?20:f.is(Items.BLAZE_ROD)||f.is(Items.ENDER_PEARL)?8:
            f.is(Items.GUNPOWDER)||f.is(Items.SPIDER_EYE)?3:f.is(Items.STRING)||f.is(Items.BONE)||f.is(Items.ROTTEN_FLESH)?1:0;
        if(!p.isCreative()&&(unit==0||unit>budget))return "副手放战利品 · 每点耗 1 M，超额不扣";
        int count=p.isCreative()?0:Math.min(f.getCount(),budget/unit);
        int gain=p.isCreative()?budget:unit*count;
        if(!p.isCreative()&&!t.draw(gain))return "浅魔池需 "+gain+" M";
        if(!p.isCreative())f.shrink(count);
        a.getTag().putInt("Nourish",xp(a)+gain);recordPlant(p,a);b.putLong("FedDay",day);b.putInt("FedToday",used+gain);
        return "主株养分 +"+gain+" · 今日投喂 "+(used+gain)+"/240";
    }
    static String express(ServerPlayer p,BloomVat.Tank t,ItemStack a){
        var n=a.getTag();
        if(kind(a)==86||gene(a,true).isEmpty()||level(xp(a))<5)return "需要双芽且达到 5 级";
        if(n.getBoolean("Switched")&&!p.isCreative()){
            var item=ArcanaContent.item("star_dew_fruit");
            if(!t.has(p,item,1)||!t.draw(80))return "再次切换需星露果 ×1 和 80 M";
            t.take(p,item,1);
        }
        n.putBoolean("Side",!n.getBoolean("Side"));n.putBoolean("Switched",true);
        return "已表达 "+gene(a,n.getBoolean("Side"));
    }
    static void collect(ServerPlayer p,BloomVat.Tank t,boolean cancel){
        var j=t.job;
        if(j.getInt("Mode")>=2){finishSpecial(p,t,cancel);return;}
        int slots=0;
        for(var s:p.getInventory().items)if(s.isEmpty())slots++;
        if(slots<(cancel?2:3)){t.say(p,"请先腾出 "+(cancel?2:3)+" 个背包空位");return;}
        var left=ItemStack.of(j.getCompound("Left"));var right=ItemStack.of(j.getCompound("Right"));
        if(!owned(p,left)||!owned(p,right)){t.say(p,"亲本数据异常，已暂停");return;}
        int k=j.getInt("Out");String msg="已撤单，亲本已归还";
        if(!cancel){
            var child=stamp(p,new ItemStack(ArcanaContent.item(k==40?"frenzy_vine":ids[carrier[k]])));
            var n=child.getTag();
            if(k>=20){n.putInt("Hybrid",k);child.setHoverName(Component.literal(names[k]));}
            n.putString("BudA",j.getString("Main"));
            n.putUUID("ParentA",left.getTag().getUUID("PlantID"));n.putUUID("ParentB",right.getTag().getUUID("PlantID"));
            n.putString("Lineage",names[kind(left)]+" × "+names[kind(right)]);
            String g=j.getString("Side"),key=pity(k,g);
            msg="采收 "+names[k];if(j.getInt("Line")>0)book(p).putString("Line"+j.getInt("Line")+"_"+k,j.getString("Main"));
            if(!g.isEmpty()){
                boolean success=inherits(j.getBoolean("Lock"),book(p).getBoolean(key),p.getRandom().nextBoolean());
                if(success)n.putString("BudB",g);
                book(p).putBoolean(key,!success);
                msg+=success?" · 侧芽 "+g:" · 单芽，下次同品种 "+g+" 必得";
            }
            for(var s:List.of(left,right))s.getTag().putInt("RestUntil",clock(p)+2400);
            BloomField.pass(p,left,right,child);
            if(BloomField.rare(child)>0)msg+=" · "+BloomField.RARE[BloomField.rare(child)-1];
            recordPlant(p,child);p.getInventory().add(child);
        }
        p.getInventory().add(left);p.getInventory().add(right);
        t.job=null;t.duration=90;t.label="";t.crop=-1;t.seconds=0;t.status="";t.preview=-1;t.sync();t.say(p,msg);
    }
    static ItemStack emptySeed(ServerPlayer p){return stamp(p,new ItemStack(ArcanaContent.item(ids[11])));}
    static void recordPlant(ServerPlayer p,ItemStack s){
        int k=kind(s);if(k<0)return;
        var b=book(p);
        if(k<20)b.putInt("BloomAlbum",b.getInt("BloomAlbum")|(1<<k));
        else if(k<60)b.putBoolean("Crossed",true);
        else if(k<80)b.putBoolean("Evolved",true);
        if(level(xp(s))>=15)b.putBoolean("Veteran",true);
        b.putBoolean("GardenSeen"+k,true);
    }
    static String missing(CompoundTag b){
        int mask=b.getInt("BloomAlbum");
        if(Integer.bitCount(mask)<8)return "基础图鉴 "+Integer.bitCount(mask)+"/8";
        for(int i=0;i<4;i++)if((mask&(31<<(5*i)))==0)return "缺少部位 "+new String[]{"帽子","胸甲","主手","副手"}[i];
        if(!b.getBoolean("Crossed"))return "需采收一个杂交品种";
        if(!b.getBoolean("Evolved"))return "需采收一个同类进阶品种";
        return b.getBoolean("Veteran")?"":"需有一株达到 15 级";
    }
    public static int meals(ItemStack s,int slot){return s.hasTag()?Math.max(0,Math.min(3,s.getTag().getInt("Meals"+slot))):0;}
    public static int size(ItemStack s){int n=0;for(int i=0;i<4;i++)n+=meals(s,i);return n;}
    public static int sets(ItemStack s){int n=3;for(int i=0;i<4;i++)n=Math.min(n,meals(s,i));return n;}
    static String appetite(ItemStack s){return "帽"+meals(s,0)+" 衣"+meals(s,1)+" 主"+meals(s,2)+" 副"+meals(s,3);}
    static String growth(ItemStack s){return (2+meals(s,0)*.5)+"格  血+"+meals(s,1)+"  "+(2+2*meals(s,2))+"伤  "+(30-2*meals(s,3))/20f+"秒";}
    static void digest(ItemStack s,int k){
        int slot=foodSlot(k);s.getTag().putInt("Meals"+slot,meals(s,slot)+1);
        s.getTag().putBoolean("Eaten"+k,true);
    }
    static String mealCheck(ItemStack a,ItemStack b){
        int k=kind(b);
        if(kind(a)!=86)return "左侧必须选择吞噬花";
        if(k==86||k<0)return "不能吞噬同类";
        if(a.getTag().getBoolean("Eaten"+k))return "这个品种已经吃过";
        if(meals(a,foodSlot(k))>=3)return "该部位已经吃满 3 株";
        return b.getTag().getBoolean("MealOK")?"":"供体已珍藏，需要手动解锁";
    }
    static boolean special(ServerPlayer p,BloomVat.Tank t,Menu u,ItemStack a,ItemStack b,CompoundTag d,boolean pay){
        int ka=kind(a),kb=kind(b),mode=u.mode;
        boolean mutate=mode==2,open=mode==3,eat=mode==4;
        int out=mutate?mutant(ka):86;
        var book=book(p);
        String problem="",note="",cost="";
        int duration=mutate?120:open?300:10,fluid=mutate?1000:open?2500:0,mana=mutate?30:open?60:0;
        var req=new LinkedHashMap<Item,Integer>();
        Item refund=null;
        if(!eat)req.put(ArcanaContent.item("mana_root_seed"),open?2:1);
        if(mutate){
            if(out<0)problem="仅限缚足藤、瓜锤、星荚、蒲冠、雾袍、莲盾";
            else{
                int misses=book.getInt("Miss"+out),limit=pityLimit(out);
                note=(misses+1>=limit?"保底必成":100/limit+"%")+" · 第 "+(misses+1)+"/"+limit+" 批 · 失败同名苗";
                if(book.hasUUID("Pending"+out))problem="同目标已有任务，请先采收或撤单";
                switch(out){
                    case 80->{req.put(Items.WARPED_FUNGUS,1);req.put(Items.ENDER_PEARL,1);}
                    case 81,82->{
                        var potion=ArcanaContent.item(out==81?"gigantism_elixir":"flame_twist_elixir");
                        if(t.has(p,potion,1)){req.put(potion,1);refund=Items.GLASS_BOTTLE;}
                        else if(out==81){req.put(Items.SLIME_BALL,4);req.put(Items.FEATHER,4);}
                        else{req.put(Items.BLAZE_POWDER,2);req.put(Items.CHARCOAL,4);}
                    }
                    case 83->{req.put(Items.ECHO_SHARD,1);req.put(ArcanaContent.item("salt_ink"),1);}
                    case 84->{req.put(Items.WATER_BUCKET,1);req.put(ArcanaContent.item("frost_dew"),1);refund=Items.BUCKET;}
                    case 85->{req.put(Items.AMETHYST_SHARD,4);req.put(ArcanaContent.item("shadow_silk"),1);}
                }
            }
            if(problem.isEmpty()&&!p.isCreative()&&xp(a)<60)problem="基础种必须达到 5 级";
        }else if(open){
            req.put(ArcanaContent.item("void_parasitic_seed"),1);req.put(Items.ENDER_PEARL,2);
            if(!p.isCreative())problem=missing(book);
            note="幼株 · 咬击 2 伤 / 2 格 · 每部位可吞 3 株";
        }else{
            problem=mealCheck(a,b);
            if(problem.isEmpty()&&!p.isCreative()&&xp(b)<60)problem="供体须达到 5 级";
            d.putBoolean("Unlocked",b.getTag().getBoolean("MealOK"));
            if(ka==86&&kb!=86){
                var next=a.copy();digest(next,kb);
                note="吞后 "+growth(next);cost="当前 "+growth(a);
            }
            if(pay&&p.tickCount-u.warnTick<38){problem="需按住确认 2 秒";pay=false;}
        }
        var n=MotherCase.source(p);
        if(!p.isCreative()&&problem.isEmpty()){
            if(!open&&(eat?b:a).getTag().getInt("RestUntil")>clock(p))problem="亲本处于整备期";
            else if(!eat&&(!book.getBoolean("tnc_bloom")||n==null||!n.hasUUID("RootedOwner")||!n.getUUID("RootedOwner").equals(p.getUUID())||n.getInt("PlantMana")<mana))problem="需登记并穿戴或装匣本人母株，补足储魔";
            else if(!eat&&t.liquid<3000+fluid)problem="生长液至少 "+(3000+fluid)+" mB";
            else for(var e:req.entrySet())if(!t.has(p,e.getKey(),e.getValue())){problem="缺少 "+e.getKey().getDescription().getString()+" ×"+e.getValue();break;}
        }
        if(pay&&problem.isEmpty()&&u.receipt==out){
            var job=new CompoundTag();
            if(!open)job.put("Left",a.save(new CompoundTag()));
            if(eat)job.put("Right",b.save(new CompoundTag()));
            job.putInt("Out",out);job.putInt("Mode",mode);job.putInt("Duration",duration);
            job.putBoolean("Creative",p.isCreative());
            if(mutate){
                var token=UUID.randomUUID();job.putUUID("Token",token);book.putUUID("Pending"+out,token);
            }
            if(!p.isCreative()){
                for(var e:req.entrySet())t.take(p,e.getKey(),e.getValue());
                if(!eat){n.putInt("PlantMana",n.getInt("PlantMana")-mana);t.liquid-=fluid;}
                if(refund!=null)p.getInventory().placeItemBackInInventory(new ItemStack(refund));
            }
            if(!open)a.shrink(1);if(eat)b.shrink(1);
            p.getInventory().setChanged();t.job=job;t.duration=duration;t.seconds=0;t.crop=carrier[out];
            t.label=mutate?"刺激分芽":open?"吞噬花开芽":"吞食 · "+names[kb];
            t.status="等待供魔";t.preview=-1;t.sync();p.level().scheduleTick(t.getBlockPos(),BloomVat.core,20);
            menus.remove(p);d.putBoolean("Close",true);sendView(p,d);t.say(p,t.label);return true;
        }
        if(eat&&u.confirm)u.warnTick=p.tickCount;
        u.receipt=out;
        d.putInt("Kind",Math.max(0,out));
        d.putString("L",open?"已收集 "+Integer.bitCount(book.getInt("BloomAlbum"))+" / 20":info(p,a));
        d.putString("R",eat?info(p,b):open?"成长里程碑":"保留两芽");
        d.putString("A",open?"基础品种":buds(a));d.putString("B",eat?buds(b):open?(missing(book).isEmpty()?"已解锁":missing(book)):"归还原株");
        d.putString("Out",eat?"永久吞食 "+names[kb]+" · 确认后不可恢复":out<0?"此株没有变异路线":names[out]);
        d.putString("Rate",note);
        d.putString("Bill",(eat?"":mana+" 储魔 · "+fluid+" mB · ")+duration+" 秒 / "+duration*costRate(mode)+" M");
        for(var e:req.entrySet())cost+=e.getKey().getDescription().getString()+"×"+e.getValue()+" ";
        d.putString("Cost",cost);
        d.putString("Note",!u.message.isEmpty()?u.message:problem.isEmpty()?(eat?"撤单可退回，成熟采收后永久消耗":"准备就绪"):problem);
        u.confirm=u.confirm&&problem.isEmpty();d.putBoolean("Confirm",u.confirm);
        return false;
    }
    static void finishSpecial(ServerPlayer p,BloomVat.Tank t,boolean cancel){
        var j=t.job;int k=j.getInt("Out"),mode=j.getInt("Mode");
        boolean mutate=mode==2,open=mode==3,eat=mode==4;
        int need=mutate?(cancel?1:2):open?(cancel?0:1):cancel?2:1;
        if(p.getInventory().items.stream().filter(ItemStack::isEmpty).count()<need){t.say(p,"请腾出 "+need+" 格");return;}
        var a=ItemStack.of(j.getCompound("Left"));var b=ItemStack.of(j.getCompound("Right"));
        if(!open&&!owned(p,a)||eat&&!owned(p,b)){t.say(p,"亲本异常，已暂停");return;}
        var book=book(p);String msg="已撤单";
        if(mutate){
            if(!book.hasUUID("Pending"+k)||!j.getUUID("Token").equals(book.getUUID("Pending"+k))){t.say(p,"任务号不同，停止结算");return;}
            book.remove("Pending"+k);
        }
        if(!cancel){
            if(eat){
                if(!mealCheck(a,b).isEmpty()){t.say(p,"供体异常");return;}
                digest(a,kind(b));msg="吞食完成 · "+growth(a);
            }else{
                int result=k;
                if(mutate){
                    int misses=book.getInt("Miss"+k),limit=pityLimit(k);
                    boolean success=misses+1>=limit||p.getRandom().nextInt(limit)==0;
                    book.putInt("Miss"+k,success?0:misses+1);
                    if(!success)result=kind(a);
                    a.getTag().putInt("RestUntil",clock(p)+2400);
                }
                var s=new ItemStack(ArcanaContent.item(ids[carrier[result]]));var n=s.getOrCreateTag();
                if(result>=20){n.putInt("Hybrid",result);s.setHoverName(Component.literal(names[result]));}
                if(mutate){
                    n.putString("BudA",gene(a,false));n.putString("BudB",gene(a,true));
                    n.putString("Lineage","刺激 · "+names[kind(a)]);n.putUUID("ParentA",a.getTag().getUUID("PlantID"));
                }
                stamp(p,s);recordPlant(p,s);p.getInventory().add(s);
                msg=(result==k?"成功 · ":"未变异 · ")+names[result];
            }
        }
        if(!open)p.getInventory().add(a);
        if(eat&&cancel){b.getTag().remove("MealOK");p.getInventory().add(b);}
        t.job=null;t.duration=90;t.label="";t.crop=-1;t.seconds=0;t.status="";t.preview=-1;t.sync();t.say(p,msg);
    }

}
