package com.tnc.tnc.adventure.client;

import com.tnc.tnc.adventure.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import java.util.*;
import net.minecraft.world.item.ItemStack;
import com.tnc.tnc.journey.CommissionRanks;

/** Each worker opens only their own counter. The handbook is a separate personal view. */
public final class AdventureScreen extends Screen {
    private CompoundTag data;
    private final ServicePanel panel;
    private final int tab;
    private int page,left,top,panelWidth,panelHeight,ticks,element,armChoice,gearCategory,tier=1,gearTier=1;
    private String notice="";
    private int bodyScroll,scrollLimit,bodyLastY;
    private String orderConfirmation="";
    private List<ContractCatalog.Contract> visible=List.of();
    public AdventureScreen(CompoundTag tag){super(Component.literal(ServicePanel.fromRole(tag.getString("ServiceRole")).title()));data=tag;panel=ServicePanel.fromRole(tag.getString("ServiceRole"));tab=panel.tab();}
    private ElementWands.Design design(){return ElementWands.ALL.get(element*5+tier-1);}
    private com.tnc.tnc.equipment.MageGear.Design gear(){
        String style=gearCategory==2?"divine":new String[]{"bastion","astral","runic","wanderer"}[armChoice];
        boolean hat=gearCategory==1||(gearCategory==2&&armChoice==1);
        return com.tnc.tnc.equipment.MageGear.find(style+(hat?"_hat_":"_outfit_")+(gearCategory==2?5:gearTier));
    }
    public static void accept(CompoundTag tag,boolean open) {
        PropertyTourButton.visible=tag!=null&&tag.getBoolean("HouseVisit");
        if(tag==null)return;var mc=Minecraft.getInstance();
        if(open&&ServicePanel.fromRole(tag.getString("ServiceRole"))==ServicePanel.BANK)mc.setScreen(new BankScreen(tag));
        else if(open&&ServicePanel.fromRole(tag.getString("ServiceRole"))==ServicePanel.SHOP)mc.setScreen(new ShopScreen(tag));
        else if(open)mc.setScreen(new AdventureScreen(tag));
        else if(mc.screen instanceof PropertyScreen property)property.update(tag);
        else if(mc.screen instanceof ShopScreen shop)shop.update(tag);
        else if(mc.screen instanceof BankScreen bank)bank.update(tag);
        else if(mc.screen instanceof TownStoryScreen stories)stories.update(tag);
        else if(mc.screen instanceof AdventureScreen screen) {
            screen.data=tag;if(!tag.getString("Message").isEmpty())screen.notice=tag.getString("Message");screen.rebuildWidgets();
        }
    }
    private AdventureProfile profile(){return AdventureSavedData.readProfile(data);}
    private void button(String title,int x,int y,int width,Runnable action,boolean active){
        addRenderableWidget(CounterStyle.button(font,title,x,y,width,action,active));
    }
    private void send(AdventurePackets.Action action,String id){AdventurePackets.send(action,id);}
    @Override protected void init() {
        panelWidth=Math.min(500,width-20);panelHeight=Math.min(330,height-20);left=(width-panelWidth)/2;top=(height-panelHeight)/2;
        if (letterCounter()) { initLetter(); return; }
        boolean local=data.getBoolean("AtService");var p=profile();
        if(panel==ServicePanel.PROFILE) {
            button("委托旧单记录",left+20,top+panelHeight-66,110,()->{var copy=data.copy();copy.putString("ServiceRole",ServicePanel.ARCHIVE.role());Minecraft.getInstance().setScreen(new AdventureScreen(copy));},true);
        } else if(tab==1) {
            var active=active();
            local=data.getBoolean("AtBoard");
            button("打开酒馆委托栏",left+18,top+76,165,()->send(AdventurePackets.Action.OPEN_BOARD,""),local&&p.registered());
            visible=ContractCatalog.ALL.stream().filter(c->active.contains(c.id())||(c.teaching()&&!p.hasMilestone("teaching_paid")))
                    .sorted(Comparator.comparingInt(c->active.contains(c.id())?0:1)).toList();
            int rows=rows();page=Math.max(0,Math.min(page,(visible.size()-1)/rows));
            for(int i=page*rows;i<Math.min(visible.size(),(page+1)*rows);i++) {
                var c=visible.get(i);boolean accepted=active.contains(c.id());
                button(accepted?"旧单交付":"教学接取",left+panelWidth-83,top+135+(i-page*rows)*36,65,()->send(accepted?AdventurePackets.Action.DELIVER:AdventurePackets.Action.ACCEPT,c.id()),local);
            }
            button("上一页",left+18,top+panelHeight-51,65,()->{page--;rebuildWidgets();},page>0);
            button("下一页",left+90,top+panelHeight-51,65,()->{page++;rebuildWidgets();},(page+1)*rows<visible.size());
        } else if(tab==3) {
            var house=data.getCompound("Housing");
            boolean bank=data.getBoolean("AtBroker");int by=top+panelHeight-92;
            button("存入实体币",left+20,by,90,()->send(AdventurePackets.Action.BANK_DEPOSIT,""),bank);
            button("取铜",left+116,by,48,()->send(AdventurePackets.Action.BANK_WITHDRAW,"copper"),bank);
            button("取银",left+170,by,48,()->send(AdventurePackets.Action.BANK_WITHDRAW,"silver"),bank);
            button("取金",left+224,by,48,()->send(AdventurePackets.Action.BANK_WITHDRAW,"gold"),bank);
            button("确认购买 · 30银",left+20,top+panelHeight-66,140,()->send(AdventurePackets.Action.BUY_HOME,""),data.getBoolean("AtBroker")&&!house.hasUUID("Owner")&&p.coins()+p.bank.savings>=3000);
        }
        button("关闭",left+panelWidth-64,top+12,48,this::onClose,true);
    }
    private boolean letterCounter() {
        return panel==ServicePanel.GUILD||panel==ServicePanel.WANDS||panel==ServicePanel.ARMOR;
    }

    private boolean wandCounter(){return panel==ServicePanel.WANDS;}
    private String orderedId(){return data.getString("SmithDesign");}
    private boolean hasOrder(){return data.getLong("SmithReady")>=0;}
    private boolean orderHere(){return wandCounter()==(EquipmentOrders.find(orderedId())==null);}
    private long remainingSeconds(){
        return Math.max(0,(data.getLong("SmithReady")-data.getLong("ActiveTicks")+19)/20);
    }
    private int wandRank(){return ElementWands.rankFor(tier);}
    private static final List<String> ELEMENTS=List.of("水","火","雷","风","土","光","暗");
    private static final List<String> GEAR_CATEGORIES=List.of("全身身甲","魔法帽","遗物修复");

    private List<String> gearChoices(){
        return switch(gearCategory){
            case 1 -> List.of("守望宽檐","观星尖帽","回响法冠","行旅兜帽");
            case 2 -> List.of("神袍遗物","星冠遗物");
            default -> List.of("壁垒战甲","星织长袍","秘纹锁甲","远行外衣");
        };
    }

    private record Work(String id,String name,ItemStack icon,int level,long fee,int seconds,List<ContractCatalog.Material> materials) {}

    private Work selectedWork(){
        if(wandCounter()){
            var wand=design();
            return new Work(wand.id(),wand.name(),ElementWands.stack(wand),CommissionRanks.requiredLevel(wandRank()),
                    !data.getBoolean("Crafted")&&tier==1?0:wand.fee(),wand.seconds(),wand.materials());
        }
        var gear=gear();var recipe=EquipmentOrders.find(gear.id());
        return new Work(recipe.id(),gear.name(),new ItemStack(recipe.item()),recipe.level(),
                !data.getBoolean("ArmorCrafted")&&recipe.level()==1?0:recipe.fee(),recipe.seconds(),recipe.materials());
    }

    private String orderedName(){
        var equipment=EquipmentOrders.find(orderedId());
        if(equipment!=null)return new ItemStack(equipment.item()).getHoverName().getString();
        var wand=ElementWands.find(orderedId());
        return wand==null?"基础法杖":wand.name();
    }

    private void control(String text,int x,int y,int size,Runnable action){
        addRenderableWidget(CounterStyle.link(font,text,x,y,size,action,true));
    }

    private void stepper(String name,int x,int y,int w,Runnable previous,Runnable next){
        control("‹",x,y,17,previous);
        addRenderableWidget(CounterStyle.link(font,name,x+17,y,w-34,()->{},false));
        control("›",x+w-17,y,17,next);
    }

    private void select(Runnable operation){
        orderConfirmation="";operation.run();bodyScroll=0;rebuildWidgets();
    }

    private int letterFooter(){return top+panelHeight-42;}
    private int lettersTop(){return top+(panel==ServicePanel.GUILD||hasOrder()||!orderConfirmation.isEmpty()?74:99);}

    private void initLetter(){
        int y=letterFooter();
        var p=profile();
        int sealWidth=Math.min(98,panelWidth/3-6);
        if(panel==ServicePanel.GUILD){
            int rank=p.rank()+1;
            boolean eligible=rank<=CommissionRanks.maxRank()&&p.level()>=CommissionRanks.requiredLevel(rank)
                    &&p.reputation()>=CommissionRanks.requiredReputation(rank);
            if(!p.registered()||rank<=CommissionRanks.maxRank()){
                var action=p.registered()?AdventurePackets.Action.PROMOTE:AdventurePackets.Action.REGISTER;
                addRenderableWidget(CounterStyle.seal(font,p.registered()?"申请晋升":"签署登记",left+17,y,
                        sealWidth,()->send(action,""),data.getBoolean("AtService")&&(!p.registered()||eligible)));
            }
            control("归航札记",left+20+sealWidth,y+1,52,()->Minecraft.getInstance().setScreen(new TownStoryScreen(data)));
            control("冒险委托",left+74+sealWidth,y+1,53,com.tnc.tnc.journey.client.WhisperCommissionTab::open);
        }else{
            var work=selectedWork();
            boolean near=data.getBoolean(wandCounter()?"AtSmith":"AtArmorer");
            if(hasOrder()){
                orderConfirmation="";
                if(orderHere())addRenderableWidget(CounterStyle.seal(font,remainingSeconds()>0?"制作中":"领取成品",
                        left+17,y,sealWidth,()->send(AdventurePackets.Action.CLAIM,""),near&&remainingSeconds()==0));
            }else if(!orderConfirmation.isEmpty()){
                addRenderableWidget(CounterStyle.seal(font,"确认下单",left+17,y,sealWidth,()->{
                    send(AdventurePackets.Action.ORDER,work.id());
                    orderConfirmation="";
                    rebuildWidgets();
                },near&&p.registered()&&(!wandCounter()||p.rank()>=wandRank())&&p.level()>=work.level()&&p.coins()>=work.fee()));
                control("返回选型",left+22+sealWidth,y+1,57,()->select(()->{}));
            }else{
                int topControl=top+72;
                int step=(panelWidth-36)/(wandCounter()?2:3);
                int x=left+18;
                if(wandCounter()){
                    stepper(ELEMENTS.get(element)+"系",x,topControl,step,
                            ()->select(()->element=Math.floorMod(element-1,7)),()->select(()->element=(element+1)%7));
                    stepper(tier+"阶",x+step,topControl,step,
                            ()->select(()->tier=Math.floorMod(tier-2,5)+1),()->select(()->tier=tier%5+1));
                }else{
                    stepper(GEAR_CATEGORIES.get(gearCategory),x,topControl,step,
                            ()->select(()->{gearCategory=Math.floorMod(gearCategory-1,3);armChoice=0;}),
                            ()->select(()->{gearCategory=(gearCategory+1)%3;armChoice=0;}));
                    var choices=gearChoices();
                    stepper(choices.get(armChoice),x+step,topControl,step,
                            ()->select(()->armChoice=Math.floorMod(armChoice-1,choices.size())),
                            ()->select(()->armChoice=(armChoice+1)%choices.size()));
                    if(gearCategory!=2)stepper(com.tnc.tnc.equipment.MageGear.RANKS[gearTier],x+step*2,topControl,step,
                            ()->select(()->gearTier=Math.floorMod(gearTier-2,4)+1),
                            ()->select(()->gearTier=gearTier%4+1));
                }
                addRenderableWidget(CounterStyle.seal(font,gearCategory==2&&!wandCounter()?"查看修复单":"核对订单",
                        left+17,y,sealWidth,()->select(()->orderConfirmation=work.id()),true));
            }
        }
        control("离开",left+panelWidth-54,y+1,36,this::onClose);
    }

    private void renderLetter(GuiGraphics g,int mx,int my,float partial){
        var profile=profile();
        boolean guild=panel==ServicePanel.GUILD;
        var work=guild?null:selectedWork();
        var emblem=guild?new ItemStack(com.tnc.tnc.TNMod.HANDBOOK.get()):work.icon();
        CounterStyle.letter(g,font,left,top,panelWidth,panelHeight,
                guild?"冒险者协会":wandCounter()?"潮生制杖屋":"炉石铁匠铺",
                guild?"艾琳":wandCounter()?"莉娅":"铎恩",guild?CounterStyle.Crest.GUILD:wandCounter()?CounterStyle.Crest.WAND:CounterStyle.Crest.FORGE);
        int x=left+19,y=lettersTop(),end=letterFooter()-5,w=panelWidth-39;
        List<Component> tooltip=List.of();
        scrollLimit=0;
        if(guild&&profile.registered()){
            CounterIllustrations.ranks(g,font,profile,x,y,w,end-y);
        }else if(guild){
            int badge=Math.min(68,end-y-6);
            CounterIllustrations.showcase(g,emblem,false,x,y,badge*5/4,badge);
            int rx=x+badge*5/4+16;
            CounterIllustrations.emphasis(g,font,"冒险者登记",rx,y+8,x+w-rx,1.65f,CounterStyle.INK);
            int ny=CounterStyle.paragraph(g,font,"请艾琳签发名册，登记后即可接取协会委托。",rx,y+30,x+w-rx,CounterStyle.SOFT_INK);
            g.drawString(font,"办理免费",rx,ny+5,CounterStyle.SEAL_INK,false);
        }else if(hasOrder()){
            int badge=Math.min(90,end-y-6);
            var equipment=EquipmentOrders.find(orderedId());
            var wand=ElementWands.find(orderedId());
            var output=equipment!=null?new ItemStack(equipment.item()):wand==null?emblem:ElementWands.stack(wand);
            CounterIllustrations.showcase(g,output,false,x,y,badge*5/4,badge);
            int rx=x+badge*5/4+16;
            CounterIllustrations.emphasis(g,font,orderedName(),rx,y+10,x+w-rx,1.54f,CounterStyle.INK);
            if(!orderHere()){
                CounterStyle.paragraph(g,font,wandCounter()?"到炉石铁匠铺领取":"到潮生制杖屋领取",
                        rx,y+35,x+w-rx,CounterStyle.SEAL_INK);
            }else{
                int seconds=Math.max(1,equipment!=null?equipment.seconds():wand!=null?wand.seconds():20);
                int remaining=(int)remainingSeconds();
                CounterIllustrations.progress(g,font,rx,y+35,x+w-rx,
                        remaining==0?"可领取":"制作进度 · "+remaining+"秒",Math.max(0,seconds-remaining),
                        seconds,0xffbbdcc1,0xff527361);
            }
        }else{
            tooltip=drawOrder(g,profile,work,x,y,w,end,mx,my);
        }
        if(!notice.isEmpty()){
            g.drawString(font,font.plainSubstrByWidth(notice,w),x,top+panelHeight-15,CounterStyle.SEAL_INK,false);
            if(mx>=x&&mx<x+w&&my>=top+panelHeight-17)
                tooltip=List.of(Component.literal(font.plainSubstrByWidth(notice,Math.min(280,width-24))));
        }
        super.render(g,mx,my,partial);
        if(!tooltip.isEmpty())g.renderComponentTooltip(font,tooltip,mx,my);
    }

    private List<Component> drawOrder(GuiGraphics g,AdventureProfile profile,Work work,int x,int y,int w,int end,int mx,int my){
        int size=Math.min(Math.min(w*48/100,158),end-y-5);
        int rx=x+size+15, rw=x+w-rx;
        var tooltip=CounterIllustrations.recipe(g,font,work.icon(),work.materials(),x,y+1,size,mx,my);
        boolean confirmation=!orderConfirmation.isEmpty();
        g.drawString(font,confirmation?"订单核对":(wandCounter()?"制杖图式":"铸器图式"),
                rx,y+2,CounterStyle.SEAL_INK,false);
        CounterIllustrations.emphasis(g,font,work.name(),rx,y+17,rw,1.56f,CounterStyle.INK);
        g.fill(rx,y+36,x+w,y+37,0xffb19362);
        var coin=new ItemStack(com.tnc.tnc.TNMod.COPPER_COIN.get());
        CounterIllustrations.item(g,coin,rx+9,y+51,18);
        g.drawString(font,work.fee()==0?"免人工费":work.fee()+" 铜",rx+24,y+46,CounterStyle.SEAL_INK,false);
        String time=work.seconds()+" 秒";
        g.drawString(font,time,x+w-font.width(time),y+46,CounterStyle.SOFT_INK,false);
        if(end-y>69){
            String requirement=wandCounter()?CommissionRanks.title(wandRank())+" · 法强 +"+ElementWands.power(tier):"冒险 Lv."+work.level();
            if(!profile.registered())requirement="先向艾琳登记";
            else if((wandCounter()&&profile.rank()<wandRank())||profile.level()<work.level())requirement+=" · 尚未达到";
            else if(profile.coins()<work.fee())requirement="钱袋余额不足";
            int ink=profile.registered()&&(!wandCounter()||profile.rank()>=wandRank())&&profile.level()>=work.level()&&profile.coins()>=work.fee()?CounterStyle.SOFT_INK:0xff974a32;
            g.drawString(font,requirement,rx,y+63,ink,false);
        }
        if(wandCounter()&&end-y>=96){
            g.drawString(font,"承载 "+(tier==1?"一":"1～"+tier)+" 阶已学法术",rx,y+81,CounterStyle.SOFT_INK,false);
        }
        return tooltip;
    }

    private Set<String> active(){var ids=new HashSet<String>();for(var c:data.getList("Contracts",10))ids.add(((CompoundTag)c).getString("ID"));return ids;}
    private int rows(){return Math.max(1,(panelHeight-192)/36);}
    private String materialName(ContractCatalog.Material material){
        if(material.tag())return material.id().equals("minecraft:logs")?"任意原木":"匹配材料";
        var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.parse(material.id()));
        return item==null?"所需材料":new net.minecraft.world.item.ItemStack(item).getHoverName().getString();
    }
    private String enemyName(String id){
        var entity=net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(net.minecraft.resources.ResourceLocation.parse(id));
        return entity==null?"目标敌人":entity.getDescription().getString();
    }
    private void text(GuiGraphics g,String text,int x,int y,int color){g.drawString(font,text,x,y,color,false);}
    private int paragraph(GuiGraphics g,String s,int y,int color){for(var line:font.split(Component.literal(s),panelWidth-40)){g.drawString(font,line,left+20,y,color,false);y+=12;}bodyLastY=Math.max(bodyLastY,y);return y;}
    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        renderBackground(g);
        if(letterCounter()){renderLetter(g,mx,my,partial);return;}
        CounterStyle.frame(g,left,top,panelWidth,panelHeight);
        text(g,panel.title(),left+16,top+14,0xF7E8CF);
        text(g,panel.subtitle(),left+20,top+49,0x8cc8c8);
        var p=profile();
        String hoveredDetail=null;
        int bodyStart=top+(tab==1?101:78),bodyEnd=top+panelHeight-(tab==3?99:tab==1?60:76);
        bodyLastY=bodyStart;bodyScroll=Math.min(bodyScroll,scrollLimit);
        g.enableScissor(left+12,bodyStart,left+panelWidth-12,Math.max(bodyStart+1,bodyEnd));g.pose().pushPose();g.pose().translate(0,-bodyScroll,0);
        if(tab==0) {
            int y=top+82;int lv=p.level();long next=lv>=100?0:AdventureRules.levelCost(lv),earned=p.xp()-AdventureRules.xpAtLevel(lv);
            text(g,"Lv."+lv+"   "+com.tnc.tnc.journey.CommissionRanks.title(p.rank())+"冒险者",left+20,y,0xe5d6ba);y+=20;
            text(g,lv>=100?"冒险成长已满级":"本级经验 "+earned+" / "+next+"   ·   声望 "+p.reputation(),left+20,y,0xc8bba6);y+=18;
            int bar=panelWidth-40;g.fill(left+20,y,left+20+bar,y+5,0xff151b22);g.fill(left+20,y,left+20+(int)(bar*(lv>=100?1:earned/(double)next)),y+5,0xFF408B92);y+=17;
            text(g,"余额  "+AdventureRules.money(p.coins()),left+20,y,0xc8bba6);y+=20;
            y=paragraph(g,"这是你的个人冒险档案。存取与购房请找银行，制作与提货请找相应匠人。",y,0xb5aa98);
            y=paragraph(g,data.getString("Directions"),y+8,0x8cc8c8);
            y+=10;for(var entry:data.getList("Ledger",8)){text(g,entry.getAsString(),left+20,y,0xb5aa98);y+=12;}
            bodyLastY=Math.max(bodyLastY,y);
        } else if(tab==1) {
            paragraph(g,"下方保留已接的旧单与教学委托。新委托请在冒险手册查看。",top+103,0xb5aa98);
            int rows=rows();var active=active();
            for(int i=page*rows;i<Math.min(visible.size(),(page+1)*rows);i++) {
                var c=visible.get(i);int y=top+136+(i-page*rows)*36;
                text(g,c.title(),left+20,y,0xe5d6ba);
                int required=c.kills()>0?c.kills():c.materials().stream().mapToInt(ContractCatalog.Material::count).sum();
                String line=active.contains(c.id())?"进行中 "+data.getCompound("Counts").getInt(c.id())+" / "+required:"经验 "+c.xp()+" · 声望 "+c.reputation()+" · "+c.coins()+"铜";
                text(g,line,left+20,y+13,0xb5aa98);
                bodyLastY=Math.max(bodyLastY,y+30);
                if(mx>=left+16&&mx<left+panelWidth-88&&my+bodyScroll>=y&&my+bodyScroll<y+32){
                    String detail=c.kills()>0?"接单后击杀 "+enemyName(c.enemy())+" × "+c.kills()+"。完成后回馆结算。":c.materials().stream().map(m->materialName(m)+" × "+m.count()).reduce((a,b)->a+"，"+b).orElse("")+"。提交消耗材料，返还碗/瓶。";
                    hoveredDetail=detail;
                }
            }
        } else if(tab==3) {
            var house=data.getCompound("Housing");int y=paragraph(g,"南街三层空屋 · 30银（3000铜）",top+82,0xe5d6ba);
            y=paragraph(g,house.getBoolean("Preparing")?house.getString("Status"):house.getBoolean("Mine")?"你的住宅：装修与物品长期保留。":house.hasUUID("Owner")?"本存档房源已售出，其他玩家无需付款。":"先看房，找归航银行米洛确认全款购买。分期与借贷尚未开放。",y+8,0xb5aa98);
            y=paragraph(g,"入口："+house.getString("Entry"),y+8,0x8cc8c8);
            y=paragraph(g,"装修边界："+house.getString("Boundary"),y+8,0xb5aa98);
            paragraph(g,"账户余额："+AdventureRules.money(p.coins())+"。银行存取与钱袋共用余额；实体币不重复记账。",y+8,0xb5aa98);
        }
        g.pose().popPose();g.disableScissor();scrollLimit=Math.max(0,bodyLastY-bodyEnd+4);
        if(tab==1)text(g,"原生栏已完成 "+data.getInt("NativeBounties")+" 次",left+170,top+panelHeight-46,0xb5aa98);
        if(scrollLimit>0)text(g,"滚轮查看更多",left+panelWidth-90,bodyEnd+2,0xb5aa98);
        if(!notice.isEmpty()){
            String shortNotice=font.plainSubstrByWidth(notice,panelWidth-40);text(g,shortNotice,left+20,top+panelHeight-20,0xd8a27b);
            if(mx>=left+20&&mx<=left+panelWidth-20&&my>=top+panelHeight-24&&my<top+panelHeight)g.renderTooltip(font,font.split(Component.literal(notice),Math.min(320,width-40)),mx,my);
        }
        super.render(g,mx,my,partial);
        if(hoveredDetail!=null)g.renderTooltip(font,font.split(Component.literal(hoveredDetail),Math.min(260,width-20)),mx,my);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){if(x>=left&&x<=left+panelWidth&&y>=top+72&&y<(letterCounter()?letterFooter():top+panelHeight-76)&&scrollLimit>0){bodyScroll=Math.max(0,Math.min(scrollLimit,bodyScroll-(int)(delta*18)));return true;}return super.mouseScrolled(x,y,delta);}
    @Override public void tick(){if(++ticks%20==0)send(AdventurePackets.Action.REQUEST,"");}
    @Override public boolean isPauseScreen(){return false;}
}
