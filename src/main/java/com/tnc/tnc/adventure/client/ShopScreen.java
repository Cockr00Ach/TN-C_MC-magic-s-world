package com.tnc.tnc.adventure.client;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.adventure.AdventurePackets;
import com.tnc.tnc.adventure.AdventureSavedData;
import com.tnc.tnc.adventure.ShopCatalog;
import com.tnc.tnc.adventure.FurnitureCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ShopScreen extends Screen {
    private CompoundTag data;
    private int left,top,w,h,page,ticks,detailScroll,detailLimit;
    private boolean selling,confirm;
    private String notice="",selected="";
    private String previewId="";
    private ItemStack preview=ItemStack.EMPTY;

    public ShopScreen(CompoundTag data){super(Component.literal("朝夕商行 · 织夏"));this.data=data;}
    public void update(CompoundTag tag){
        data=tag;
        if(!tag.getString("Message").isEmpty()){notice=tag.getString("Message");confirm=false;}
        rebuildWidgets();
    }

    private List<ShopCatalog.Goods> list(){return selling?ShopCatalog.PRODUCE:ShopCatalog.FURNITURE;}
    private int rows(){return Math.max(1,(h-146)/20);}
    private int split(){return left+w*43/100;}
    private int footer(){return top+h-43;}
    private void link(String text,int x,int y,int width,Runnable action){
        addRenderableWidget(CounterStyle.link(font,text,x,y,width,action,true));
    }
    private void changeCategory(boolean selling){
        this.selling=selling;page=0;selected="";confirm=false;detailScroll=0;rebuildWidgets();
    }
    private boolean available(ShopCatalog.Goods goods){
        return selling||data.getCompound("Shop").getList("Available",8).stream()
                .anyMatch(t->t.getAsString().equals(goods.id()));
    }

    @Override protected void init(){
        w=Math.min(444,width-16);h=Math.min(314,height-16);left=(width-w)/2;top=(height-h)/2;
        var items=list();
        page=Math.max(0,Math.min(page,(items.size()-1)/rows()));
        int first=page*rows(),last=Math.min(items.size(),first+rows());
        if(items.subList(first,last).stream().noneMatch(g->g.id().equals(selected))){
            selected=items.get(first).id();confirm=false;detailScroll=0;
        }
        addRenderableWidget(CounterStyle.choice(font,"家具家饰",left+16,top+70,63,18,()->changeCategory(false),!selling));
        addRenderableWidget(CounterStyle.choice(font,"农畜收购",left+83,top+70,63,18,()->changeCategory(true),selling));
        link("房源",left+w-52,top+70,37,()->Minecraft.getInstance().setScreen(new PropertyScreen(data)));
        for(int i=first;i<last;i++){
            var goods=items.get(i);
            addRenderableWidget(CounterStyle.choice(font,goods.name(),left+15,top+94+(i-first)*20,
                    split()-left-21,19,()->{selected=goods.id();confirm=false;detailScroll=0;rebuildWidgets();},selected.equals(goods.id())));
        }
        link("‹",left+15,footer()+1,20,()->changePage(-1));
        link("›",left+68,footer()+1,20,()->changePage(1));
        var goods=ShopCatalog.find(items,selected);
        if(goods!=null&&!goods.id().equals(previewId)){
            previewId=goods.id();
            preview=FurnitureCompat.stack(goods);
        }
        boolean canTrade=data.getBoolean("AtShop")&&available(goods);
        var label=confirm?(selling?"确认出售":"确认购买"):(selling?"出售这批":"购买这件");
        addRenderableWidget(CounterStyle.seal(font,label,split()+13,footer(),62,()->{
            if(confirm){
                AdventurePackets.send(selling?AdventurePackets.Action.SHOP_SELL:AdventurePackets.Action.SHOP_BUY,goods.id());
                confirm=false;
            }else confirm=true;
            rebuildWidgets();
        },canTrade));
        if(confirm)link("取消",split()+77,footer()+1,34,()->{confirm=false;rebuildWidgets();});
        link("离开",left+w-52,footer()+1,36,this::onClose);
    }

    private void changePage(int offset){
        int next=Math.max(0,Math.min(page+offset,(list().size()-1)/rows()));
        if(next!=page){page=next;selected="";confirm=false;detailScroll=0;rebuildWidgets();}
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        CounterStyle.letter(g,font,left,top,w,h,"朝夕商行","织夏",CounterStyle.Crest.SHOP);
        g.fill(split(),top+93,split()+1,footer()-5,0xffb09266);
        var goods=ShopCatalog.find(list(),selected);
        var profile=AdventureSavedData.readProfile(data);
        var shop=data.getCompound("Shop");
        if(goods!=null){
            int x=split()+13,y=top+95,end=footer()-6,span=left+w-17-x;
            CounterIllustrations.emphasis(g,font,goods.name(),x,y,span,1.27f,CounterStyle.INK);
            y+=18;
            int pictureHeight=Math.min(110,Math.max(30,(end-y-25)*68/100));
            CounterIllustrations.showcase(g,preview,goods.item().startsWith("model:"),x,y,span,pictureHeight);
            y+=pictureHeight+6;
            var coin=new ItemStack(TNMod.COPPER_COIN.get());
            CounterIllustrations.item(g,coin,x+8,y+7,15);
            String price=(selling?shop.getCompound("SalePrices").getInt(goods.id()):goods.price())+" 铜";
            CounterIllustrations.emphasis(g,font,price,x+20,y+2,span-20,1.22f,CounterStyle.SEAL_INK);
            long funds=profile.coins()+profile.bank.savings;
            String label=!available(goods)?"尚未解锁":selling
                    ? (goods.id().equals(shop.getString("Featured"))?"今日推荐":"额度 "+Math.max(0,shop.getInt("Quota")-shop.getLong("Sold"))+" 铜")
                    : "余额 "+funds+" 铜";
            int room=span-29-font.width(price);
            if(room>=font.width(label))
                g.drawString(font,label,x+span-font.width(label),y+3,
                        !selling&&funds<goods.price()?CounterStyle.SEAL_INK:CounterStyle.SOFT_INK,false);
            y+=19;
            if(end>y){
                int body=y;
                g.enableScissor(x,body,left+w-13,end);
                detailScroll=Math.min(detailScroll,detailLimit);
                g.pose().pushPose();g.pose().translate(0,-detailScroll,0);
                if(confirm)y=CounterStyle.paragraph(g,font,selling?"确认交出这批货品":"确认后将商品放入背包",x,y,span,CounterStyle.SEAL_INK)+4;
                y=CounterStyle.paragraph(g,font,goods.detail(),x,y,span,CounterStyle.SOFT_INK);
                g.pose().popPose();g.disableScissor();
                detailLimit=Math.max(0,y-end);
            }
        }
        g.drawCenteredString(font,(page+1)+"/"+((list().size()+rows()-1)/rows()),left+51,footer()+6,CounterStyle.SOFT_INK);
        g.drawString(font,font.plainSubstrByWidth(notice,w-32),left+16,top+h-15,CounterStyle.SEAL_INK,false);
        super.render(g,mx,my,partial);
    }

    @Override public boolean mouseScrolled(double x,double y,double delta){
        if(y>=top+92&&y<footer()){
            if(x>=left&&x<split()){changePage(delta<0?1:-1);return true;}
            if(x>=split()&&x<left+w&&detailLimit>0){detailScroll=Math.max(0,Math.min(detailLimit,detailScroll-(int)(delta*16)));return true;}
        }
        return super.mouseScrolled(x,y,delta);
    }
    @Override public void tick(){if(++ticks%20==0)AdventurePackets.send(AdventurePackets.Action.REQUEST,"");}
    @Override public boolean isPauseScreen(){return false;}
}
