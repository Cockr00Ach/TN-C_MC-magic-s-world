package com.tnc.tnc.adventure.client;
import com.tnc.tnc.adventure.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Milo's readable property catalogue, separate from money transfers. */
public final class PropertyScreen extends Screen {
    private CompoundTag data;private int left,top,w,h,ticks,scroll,limit;private String chosen="",notice="",confirmation="";private AdventurePackets.Action action;
    public PropertyScreen(CompoundTag data){super(Component.literal("天空岛 · 住宅图志"));this.data=data;}
    public void update(CompoundTag tag){boolean changed=!tag.getCompound("Housing").equals(data.getCompound("Housing"))||tag.getBoolean("AtBroker")!=data.getBoolean("AtBroker")||tag.getBoolean("AtShop")!=data.getBoolean("AtShop");data=tag;if(!tag.getString("Message").isEmpty()){notice=tag.getString("Message");confirmation="";changed=true;}if(changed||!chosen.isEmpty())rebuildWidgets();}
    private List<CompoundTag> plots(){return data.getCompound("Housing").getList("Catalog",10).stream().map(t->(CompoundTag)t).filter(t->t.getString("Kind").equals("HOME")).toList();}
    private CompoundTag selected(){return data.getCompound("Housing").getList("Catalog",10).stream().map(t->(CompoundTag)t).filter(t->t.getString("Id").equals(chosen)).findFirst().orElse(new CompoundTag());}
    private void button(String text,int x,int y,int bw,Runnable r,boolean active){addRenderableWidget(CounterStyle.link(font,text,x,y,bw,r,active));}
    private void send(AdventurePackets.Action a,String id){AdventurePackets.send(a,id);}
    private void prepare(AdventurePackets.Action a,String terms){action=a;confirmation=terms;scroll=0;rebuildWidgets();}
    private static String installmentAmount(long total){long base=total/10;return total%10==0?base+"":base+"或"+(base+1);}
    private int size,ox,oy,rail;
    private String focus="";
    private void mapInit(boolean bank){
        size=Math.min(h-60,w-141);
        ox=left+12;oy=top+36;rail=ox+size+7;
        int rw=left+w-12-rail;
        var homes=plots();
        if(homes.stream().noneMatch(t->t.getString("Id").equals(focus)))
            focus=homes.stream().filter(t->!t.hasUUID("Owner")).findFirst().or(()->homes.stream().findFirst()).map(t->t.getString("Id")).orElse("");
        for(var t:homes){
            var pos=pin(t);
            if(pos==null)continue;
            String id=t.getString("Id");
            var marker=new net.minecraft.client.gui.components.AbstractButton(pos[2]-10,pos[3]-8,20,16,Component.literal(t.getString("Number")+"号"+t.getString("Name"))){
                @Override public void onPress(){focus=id;rebuildWidgets();}
                @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out){defaultButtonNarrationText(out);}
                @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                    int x=getX(),y=getY();
                    boolean hot=isHoveredOrFocused()||focus.equals(id);
                    g.fill(x,y,x+20,y+16,hot?0xff965124:t.hasUUID("Owner")?0xff484743:0xff16493f);
                    g.renderOutline(x,y,20,16,hot?0xffffdf8d:t.hasUUID("Owner")?0xffa39989:0xff8fdfcb);
                    g.drawCenteredString(font,t.getString("Number"),x+10,y+4,0xffffedd2);
                }
            };
            addRenderableWidget(marker);
        }
        var p=focusedHome();
        addRenderableWidget(CounterStyle.button(font,data.getBoolean("AtShop")?"返回商行":"返回银行",left+w-85,top+12,70,()->minecraft.setScreen(data.getBoolean("AtShop")?new ShopScreen(data):new BankScreen(data)),true));
        addRenderableWidget(CounterStyle.button(font,"去看房",rail,oy+size-44,rw,()->visit(focus),!focus.isEmpty()&&(bank||data.getBoolean("AtShop"))&&(!p.hasUUID("Owner")||p.getBoolean("Mine"))));
        addRenderableWidget(CounterStyle.button(font,"房契详情 · 购买",rail,oy+size-20,rw,()->{chosen=focus;scroll=0;rebuildWidgets();},!focus.isEmpty()));
    }
    private void visit(String id){
        send(AdventurePackets.Action.PROPERTY_LOOK,id);
        minecraft.setScreen(null);
    }
    private CompoundTag focusedHome(){
        return plots().stream().filter(p->p.getString("Id").equals(focus)).findFirst().orElseGet(CompoundTag::new);
    }
    private int[] pin(CompoundTag t){
        var plot=com.tnc.tnc.home.PlotCatalog.find(t.getString("Id"));
        if(plot==null)return null;
        // Atlas crop starts at world (-512,-448), authored origin (-260,-260).
        int x=ox+(plot.entry().getX()+252)*size/832;
        int y=oy+(plot.entry().getZ()+188)*size/832;
        int[] shift=switch(plot.id()){
            case "sweet_cottage" -> new int[]{-11,14};
            case "east_house" -> new int[]{16,-12};
            case "lamp_cottage" -> new int[]{9,11};
            case "book_house" -> new int[]{-17,-13};
            default -> new int[]{-12,15};
        };
        return new int[]{x,y,x+shift[0],y+shift[1]};
    }
    private void mapRender(GuiGraphics g,int mx,int my,float dt){
        CounterStyle.frame(g,left,top,w,h);
        g.drawString(font,"天空岛  /  住宅图志",ox+4,top+18,0xffffdf9b,false);
        g.blit(net.minecraft.resources.ResourceLocation.parse("tnc:textures/gui/realty/atlas.png"),ox,oy,size,size,0f,64f,832,832,1024,1024);
        g.renderOutline(ox,oy,size,size,0xffb99563);
        g.drawString(font,"↑ 北",ox+6,oy+6,0xffffdf9b,false);
        g.drawString(font,"青 · 待售    灰 · 已售",ox+5,oy+size-14,0xffffedc5,false);
        for(var t:plots()){
            var a=pin(t);if(a==null)continue;
            for(int i=0;i<=20;i++){
                int x=a[0]+(a[2]-a[0])*i/20,y=a[1]+(a[3]-a[1])*i/20;
                g.fill(x,y,x+1,y+1,0xffffe298);
            }
            g.fill(a[0]-1,a[1]-1,a[0]+2,a[1]+2,0xfffff0b2);
        }
        var p=focusedHome();
        if(!p.isEmpty()){
            int rw=left+w-12-rail,c=rail+rw/2;
            g.fillGradient(rail,oy,rail+rw,oy+size-48,0xff324c41,0xff12211e);
            g.renderOutline(rail,oy,rw,size-48,0xffb99563);
            g.drawCenteredString(font,p.getString("Number")+"号 · "+p.getString("Name"),c,oy+6,0xffffe0a0);
            int ph=Math.min(size-102,(rw-6)*5/8),pw=ph*8/5;
            if(com.tnc.tnc.home.PlotCatalog.find(focus)!=null)
                g.blit(net.minecraft.resources.ResourceLocation.parse("tnc:textures/gui/realty/"+focus+".png"),c-pw/2,oy+18,pw,ph,0f,0f,512,320,512,320);
            int base=oy+size-80;
            g.drawCenteredString(font,"全款  "+p.getLong("Price")+" 铜",c,base,0xffffcc65);
            g.drawCenteredString(font,"首付  "+p.getLong("Down")+" 铜",c,base+14,0xffa9dfc6);
            String status=p.getBoolean("Mine")?"你的住宅":p.hasUUID("Owner")?"已售出":p.getBoolean("Viewed")?"已看房":"待售 · 可实地看房";
            g.drawString(font,notice.isEmpty()?status+"    "+p.getString("Entry"):font.plainSubstrByWidth(notice,w-30),ox,top+h-19,0xffffe4ae,false);
        }
        super.render(g,mx,my,dt);
    }
    @Override protected void init(){w=Math.min(440,width-16);h=Math.min(330,height-16);left=(width-w)/2;top=(height-h)/2;boolean bank=data.getBoolean("AtBroker");
        if(chosen.isEmpty()){mapInit(bank);return;}
        button(data.getBoolean("AtShop")?"返回商行":"返回银行",left+w-86,top+67,70,()->Minecraft.getInstance().setScreen(data.getBoolean("AtShop")?new ShopScreen(data):new BankScreen(data)),true);
        {
            var p=selected();boolean sold=p.hasUUID("Owner");var profile=AdventureSavedData.readProfile(data);
            if(!confirmation.isEmpty()){addRenderableWidget(CounterStyle.seal(font,"确认办理",left+16,top+h-48,86,()->send(action,chosen),bank));button("返回详情",left+105,top+h-47,62,()->{confirmation="";scroll=0;rebuildWidgets();},true);return;}
            int bw=(w-40)/3;button("去看房",left+16,top+h-48,bw,()->visit(chosen),(bank||data.getBoolean("AtShop"))&&(!sold||p.getBoolean("Mine")));
            boolean viewed=p.getBoolean("Viewed");boolean otherOwned=data.getCompound("Housing").getList("Catalog",10).stream().map(t->(CompoundTag)t).anyMatch(a->a.getBoolean("Mine")&&a.getString("Kind").equals(p.getString("Kind")));
            button("全款购买",left+20+bw,top+h-48,bw,()->prepare(AdventurePackets.Action.BUY_HOME,"购买"+p.getString("Number")+"号"+p.getString("Name")+"，支付"+p.getLong("Price")+"铜。"+"空屋交付，可以自由装修。"),bank&&!sold&&!otherOwned&&viewed&&profile.coins()+profile.bank.savings>=p.getLong("Price"));
            button("分期购买",left+24+bw*2,top+h-48,bw,()->{prepare(AdventurePackets.Action.BUY_HOME_INSTALLMENT,"首付"+p.getLong("Down")+"铜，剩余本金加一次10%费用，之后每游玩40分钟还"+installmentAmount(p.getLong("MortgageTotal"))+"铜（整数均摊），共10次，合计"+p.getLong("Total")+"铜。离线不催款，不足不拆房。钱袋优先，存款补足；可提前结清免未来费用。");},bank&&!sold&&!otherOwned&&viewed&&profile.bank.canMortgage(profile)&&profile.coins()+profile.bank.savings>=p.getLong("Down"));
            button("地图",left+16,top+67,48,()->{chosen="";confirmation="";rebuildWidgets();},true);
        }
    }
    private void body(GuiGraphics g,String text,int y){var lines=font.split(Component.literal(text),w-32);int end=top+h-66;limit=Math.max(0,lines.size()*12-(end-y));scroll=Math.min(scroll,limit);g.enableScissor(left+16,y,left+w-16,end);for(int i=0;i<lines.size();i++)g.drawString(font,lines.get(i),left+16,y+i*12-scroll,CounterStyle.SOFT_INK,false);g.disableScissor();if(limit>0)g.drawString(font,"滚轮查看更多",left+w-92,top+h-61,CounterStyle.SOFT_INK,false);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){renderBackground(g);if(chosen.isEmpty()){mapRender(g,mx,my,dt);return;}CounterStyle.letter(g,font,left,top,w,h,"天空岛 · 住宅图志","房契名录",CounterStyle.Crest.HOME);
        {var p=selected();if(!confirmation.isEmpty())body(g,confirmation,top+92);else{g.drawString(font,p.getString("Number")+" · "+p.getString("Name"),left+74,top+72,CounterStyle.INK,false);String text=p.getString("Detail")+"\n\n位置："+p.getString("Entry")+"\n全款："+p.getLong("Price")+"铜。"+"分期首付"+p.getLong("Down")+"铜，10期共还"+p.getLong("MortgageTotal")+"铜，总支出"+p.getLong("Total")+"铜。\n"+(p.getBoolean("Viewed")?"已完成实地看房。":"先去实地看房，再回来决定。")+"\n可购买条件：全款有足够余额；分期需协会登记、Lv10、无欠付账单。";if(p.hasUUID("Owner"))text+="\n"+(p.getBoolean("Mine")?"这是你的产权。":"这处已售出，请挑另一处。");body(g,text,top+94);}}
        if(!notice.isEmpty()){g.drawString(font,font.plainSubstrByWidth(notice,w-32),left+16,top+h-17,CounterStyle.SEAL_INK,false);if(my>top+h-24)g.renderTooltip(font,font.split(Component.literal(notice),Math.min(300,width-24)),mx,my);}super.render(g,mx,my,dt);
    }
    @Override public boolean mouseScrolled(double x,double y,double d){if(!chosen.isEmpty()&&limit>0){scroll=Math.max(0,Math.min(limit,scroll-(int)(d*18)));return true;}return super.mouseScrolled(x,y,d);}
    @Override public void tick(){if(++ticks%20==0)send(AdventurePackets.Action.REQUEST,"");}
    @Override public boolean isPauseScreen(){return false;}
}
