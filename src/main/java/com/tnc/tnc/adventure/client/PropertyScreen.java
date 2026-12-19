package com.tnc.tnc.adventure.client;
import com.tnc.tnc.adventure.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.resources.ResourceLocation;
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
    private static final ResourceLocation RELIEF=ResourceLocation.parse("tnc:textures/gui/realty/skyhaven_relief.png");
    private static final int ATLAS_WIDTH=1781, ATLAS_HEIGHT=1367;
    private record Landmark(int x,int y,int labelX,int labelY) {}
    // Roof positions in the authored Skyhaven relief image.
    private static final Map<String,Landmark> LANDMARKS=Map.of(
        "sweet_cottage",new Landmark(1176,816,-2,-11),
        "lamp_cottage",new Landmark(929,755,-16,7),
        "south_cottage",new Landmark(751,917,-10,10),
        "east_house",new Landmark(1241,852,13,6),
        "book_house",new Landmark(919,672,-16,-21));
    private int mapWidth,mapHeight,ox,oy,rail;
    private final List<HomePin> pins=new ArrayList<>();
    private double zoom=1,targetZoom=1,centerX=ATLAS_WIDTH/2.,centerY=ATLAS_HEIGHT/2.;
    private double targetX=centerX,targetY=centerY;
    private boolean panning;
    private String focus="";

    private void mapInit(boolean bank){
        ox=left+12;oy=top+38;
        mapWidth=w-Math.min(200,Math.max(132,w/4))-32;
        mapHeight=h-66;rail=ox+mapWidth+8;
        int railWidth=left+w-12-rail;
        pins.clear();
        var homes=plots();
        if(homes.stream().noneMatch(t->t.getString("Id").equals(focus)))
            focus=homes.stream().filter(t->!t.hasUUID("Owner")).findFirst().or(()->homes.stream().findFirst()).map(t->t.getString("Id")).orElse("");
        for(var home:homes){
            var point=LANDMARKS.get(home.getString("Id"));
            if(point==null)continue;
            var marker=new HomePin(home,point);
            pins.add(marker);
            addRenderableWidget(marker);
        }
        var home=focusedHome();
        addRenderableWidget(CounterStyle.button(font,"全岛",left+w-133,top+12,44,()->{
            targetZoom=1;targetX=ATLAS_WIDTH/2.;targetY=ATLAS_HEIGHT/2.;
        },true));
        addRenderableWidget(CounterStyle.button(font,data.getBoolean("AtShop")?"返回商行":"返回银行",left+w-85,top+12,70,()->minecraft.setScreen(data.getBoolean("AtShop")?new ShopScreen(data):new BankScreen(data)),true));
        addRenderableWidget(CounterStyle.button(font,"去看房",rail,oy+mapHeight-44,railWidth,()->visit(focus),!focus.isEmpty()&&(bank||data.getBoolean("AtShop"))&&(!home.hasUUID("Owner")||home.getBoolean("Mine"))));
        addRenderableWidget(CounterStyle.button(font,"房契详情 · 购买",rail,oy+mapHeight-20,railWidth,()->{chosen=focus;scroll=0;rebuildWidgets();},!focus.isEmpty()));
        positionPins();
    }

    private final class HomePin extends AbstractButton {
        private final CompoundTag home;
        private final Landmark point;
        HomePin(CompoundTag home,Landmark point){
            super(0,0,21,15,Component.literal(home.getString("Number")+"号"+home.getString("Name")));
            this.home=home;
            this.point=point;
        }
        @Override public void onPress(){
            focus=home.getString("Id");
            targetZoom=Math.max(4.5,zoom);
            targetX=point.x();targetY=point.y();
            rebuildWidgets();
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput out){defaultButtonNarrationText(out);}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
            int x=getX(),y=getY();
            boolean selected=focus.equals(home.getString("Id"));
            boolean hot=isHoveredOrFocused()||selected;
            g.fill(x,y,x+21,y+15,hot?0xff8f5828:home.hasUUID("Owner")?0xff484743:0xff16493f);
            g.renderOutline(x,y,21,15,hot?0xffffdf8d:home.hasUUID("Owner")?0xffa39989:0xff8fdfcb);
            g.drawCenteredString(font,home.getString("Number"),x+10,y+4,0xffffedd2);
            if(isHovered()&&inMap(mx,my))g.renderTooltip(font,getMessage(),mx,my);
        }
    }

    private double fit(){return Math.min((mapWidth-6.)/ATLAS_WIDTH,(mapHeight-6.)/ATLAS_HEIGHT);}
    private int screenX(double x){return ox+mapWidth/2+(int)Math.round((x-centerX)*fit()*zoom);}
    private int screenY(double y){return oy+mapHeight/2+(int)Math.round((y-centerY)*fit()*zoom);}
    private boolean inMap(double x,double y){return x>=ox&&x<ox+mapWidth&&y>=oy&&y<oy+mapHeight;}
    private void positionPins(){
        for(var pin:pins){
            var point=pin.point;
            int x=screenX(point.x())+point.labelX()-10,y=screenY(point.y())+point.labelY()-7;
            pin.setX(x);pin.setY(y);
            pin.visible=inMap(x,y)&&inMap(x+20,y+14);
            pin.active=pin.visible;
        }
    }
    private void constrainCamera(){
        centerX=targetX=Math.max(0,Math.min(ATLAS_WIDTH,centerX));
        centerY=targetY=Math.max(0,Math.min(ATLAS_HEIGHT,centerY));
    }
    @Override public boolean mouseClicked(double x,double y,int key){
        if(chosen.isEmpty()&&key==0&&inMap(x,y)){
            if(super.mouseClicked(x,y,key))return true;
            panning=true;
            targetZoom=zoom;targetX=centerX;targetY=centerY;
            return true;
        }
        return super.mouseClicked(x,y,key);
    }
    @Override public boolean mouseDragged(double x,double y,int key,double dx,double dy){
        if(panning&&key==0){
            centerX-=dx/(fit()*zoom);centerY-=dy/(fit()*zoom);
            constrainCamera();positionPins();
            return true;
        }
        return super.mouseDragged(x,y,key,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int key){
        if(panning&&key==0){panning=false;return true;}
        return super.mouseReleased(x,y,key);
    }
    private void visit(String id){
        send(AdventurePackets.Action.PROPERTY_LOOK,id);
        minecraft.setScreen(null);
    }
    private CompoundTag focusedHome(){
        return plots().stream().filter(p->p.getString("Id").equals(focus)).findFirst().orElseGet(CompoundTag::new);
    }
    private void mapRender(GuiGraphics g,int mx,int my,float dt){
        double easing=1-Math.pow(.70,Math.max(.02,minecraft.getDeltaFrameTime()));
        zoom+=(targetZoom-zoom)*easing;
        centerX+=(targetX-centerX)*easing;centerY+=(targetY-centerY)*easing;
        positionPins();
        CounterStyle.frame(g,left,top,w,h);
        g.drawString(font,"天空岛  /  住宅图志",ox+4,top+18,0xffffdf9b,false);
        g.enableScissor(ox,oy,ox+mapWidth,oy+mapHeight);
        g.fillGradient(ox,oy,ox+mapWidth,oy+mapHeight,0xff213d47,0xff101d25);
        int x0=screenX(0),y0=screenY(0);
        g.blit(RELIEF,x0,y0,screenX(ATLAS_WIDTH)-x0,screenY(ATLAS_HEIGHT)-y0,0f,0f,ATLAS_WIDTH,ATLAS_HEIGHT,ATLAS_WIDTH,ATLAS_HEIGHT);
        for(var pin:pins){
            if(!pin.visible)continue;
            int x=screenX(pin.point.x()),y=screenY(pin.point.y());
            int endX=pin.getX()+10,endY=pin.getY()+7;
            int color=focus.equals(pin.home.getString("Id"))?0xffffd062:0xffd4dec6;
            for(int i=0;i<=24;i++){
                int px=x+(endX-x)*i/24,py=y+(endY-y)*i/24;
                g.fill(px,py,px+1,py+1,color);
            }
            g.renderOutline(x-3,y-3,7,7,color);
        }
        g.disableScissor();
        g.renderOutline(ox,oy,mapWidth,mapHeight,0xffb99563);
        g.drawString(font,"拖动平移  ·  滚轮缩放",ox+4,top+h-19,0xffffe4ae,false);
        var home=focusedHome();
        if(!home.isEmpty()){
            int rw=left+w-12-rail,c=rail+rw/2;
            g.fillGradient(rail,oy,rail+rw,oy+mapHeight-48,0xff324c41,0xff12211e);
            g.renderOutline(rail,oy,rw,mapHeight-48,0xffb99563);
            String name=home.getString("Number")+"号 · "+home.getString("Name");
            g.drawCenteredString(font,font.plainSubstrByWidth(name,rw-8),c,oy+9,0xffffe0a0);
            var point=LANDMARKS.get(focus);
            int ph=Math.min(mapHeight-130,(rw-12)*2/3);
            if(point!=null&&ph>8)
                g.blit(RELIEF,rail+6,oy+26,rw-12,ph,point.x()-66f,point.y()-40f,132,88,ATLAS_WIDTH,ATLAS_HEIGHT);
            int base=oy+mapHeight-94;
            g.drawCenteredString(font,"全款  "+home.getLong("Price")+" 铜",c,base,0xffffcc65);
            g.drawCenteredString(font,"首付  "+home.getLong("Down")+" 铜",c,base+13,0xffa9dfc6);
            String status=home.getBoolean("Mine")?"你的住宅":home.hasUUID("Owner")?"已售出":home.getBoolean("Viewed")?"已看房":"待售 · 可实地看房";
            g.drawCenteredString(font,status,c,base+26,0xffebe1ca);
        }
        super.render(g,mx,my,dt);
    }

    @Override protected void init(){w=Math.min(chosen.isEmpty()?850:440,width-16);h=Math.min(chosen.isEmpty()?540:330,height-16);left=(width-w)/2;top=(height-h)/2;boolean bank=data.getBoolean("AtBroker");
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
    @Override public boolean mouseScrolled(double x,double y,double d){
        if(chosen.isEmpty()&&inMap(x,y)){
            double newZoom=Math.max(1,Math.min(7,targetZoom*Math.pow(1.20,d)));
            double dx=x-ox-mapWidth/2.,dy=y-oy-mapHeight/2.;
            centerX+=dx/fit()*(1/zoom-1/newZoom);
            centerY+=dy/fit()*(1/zoom-1/newZoom);
            zoom=targetZoom=newZoom;
            constrainCamera();positionPins();
            return true;
        }
        if(!chosen.isEmpty()&&limit>0){scroll=Math.max(0,Math.min(limit,scroll-(int)(d*18)));return true;}return super.mouseScrolled(x,y,d);}
    @Override public void tick(){if(++ticks%20==0)send(AdventurePackets.Action.REQUEST,"");}
    @Override public boolean isPauseScreen(){return false;}
}
