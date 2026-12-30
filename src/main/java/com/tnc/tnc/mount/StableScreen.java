package com.tnc.tnc.mount;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import static com.tnc.tnc.mount.StableKind.Habitat;

final class StableScreen extends Screen {
    private static final int W=310,H=216;
    private static final int INK=0xff3d2b22, JADE=0xff145751, GOLD=0xffffd187, PALE=0xffffefd0;
    private CompoundTag data;
    private final int npc;
    private final boolean trade;
    private Habitat tab=Habitat.EARTH;
    private final List<StableKind> visible=new ArrayList<>();
    private int x,y;

    StableScreen(CompoundTag state){
        super(Component.literal(state.getInt("npc")>=0?"驭兽师":"坐骑袋"));
        npc=state.getInt("npc");trade=npc>=0;data=state;
        var k=StableKind.byId(state.getString("selected"));
        if(!trade && k!=null)tab=k.habitat;
    }
    static void accept(CompoundTag state){
        if(state==null)return;
        Minecraft mc=Minecraft.getInstance();
        if(state.getBoolean("close")){
            if(mc.screen instanceof StableScreen)mc.setScreen(null);
        }else if(!state.getBoolean("open")){
            if(mc.screen instanceof StableScreen s && s.npc==state.getInt("npc")){
                s.data=state;s.rebuildWidgets();
            }
        }else if(state.getInt("npc")>=0){
            mc.setScreen(new BeastmasterDialogue(state,false));
        }else mc.setScreen(new StableScreen(state));
    }
    @Override public boolean isPauseScreen(){return false;}
    private void button(int left,int top,int w,String label,boolean enabled,Runnable action){
        Button b=Button.builder(Component.literal(label),ignored->action.run())
            .bounds(x+left,y+top,w,18).build();
        b.active=enabled;
        addRenderableWidget(b);
    }
    private void send(String op,StableKind kind){StableNetwork.send(npc,op,kind);}
    private String name(StableKind k){return Component.translatable("entity.tnc."+k.id).getString();}
    private boolean selected(StableKind k){return k.id.equals(data.getString("selected"));}
    @Override protected void init(){
        x=(width-W)/2;y=(height-H)/2;
        button(W-24,6,18,"×",true,this::onClose);
        for(Habitat h:Habitat.values()){
            int offset=9+98*h.ordinal();
            button(offset+20,34,74,h.label+"  "+data.getInt(h.item),true,()->{tab=h;rebuildWidgets();});
        }
        visible.clear();
        for(StableKind k:StableKind.values()){
            if(k.habitat!=tab)continue;
            int top=67+34*visible.size();
            visible.add(k);
            boolean owned=data.getBoolean(k.id);
            if(trade){
                button(229,top,68,owned?"已拥有":"兑换",!owned&&data.getInt(tab.item)>=k.price,()->send("buy",k));
            }else if(owned){
                button(178,top,52,selected(k)?"当前":"选用",!selected(k),()->send("select",k));
                boolean out=selected(k)&&data.getBoolean("outside");
                button(235,top,62,out?"收回":"召出",true,()->send(out?"recall":"call",k));
            }
        }
        if(trade&&!data.getBoolean("bag"))button(225,188,72,"补领坐骑袋",true,()->send("replace",null));
        if(!trade && data.getBoolean("outside"))button(225,188,72,"收回坐骑",true,()->send("recall",null));
    }
    private void text(GuiGraphics g,String s,int dx,int dy,int color,int limit){
        g.drawString(font,font.plainSubstrByWidth(s,limit),x+dx,y+dy,color,false);
    }
    private void panel(GuiGraphics g,int left,int top,int w,int h,int fill){
        g.fill(x+left,y+top,x+left+w,y+top+h,fill);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        renderBackground(g);
        panel(g,-2,-2,W+4,H+4,0xff261e1a);
        panel(g,0,0,W,H,0xffe9c78d);
        panel(g,2,2,W-4,H-4,0xfff4e6c7);
        panel(g,2,2,W-4,26,0xff143941);
        text(g,trade?"驭兽师   /   徽章兑换":"坐骑袋   /   我的伙伴",11,10,GOLD,135);
        String picked=data.getString("selected");
        if(!picked.isEmpty())text(g,(data.getBoolean("outside")?"同行  ":"选用  ")+name(StableKind.byId(picked)),165,10,PALE,116);
        catalogue(g);
        super.render(g,mx,my,pt);
    }
    private void catalogue(GuiGraphics g){
        for(Habitat h:Habitat.values()){
            int left=9+h.ordinal()*98;
            g.renderItem(new ItemStack(Beastmaster.currency(h)),x+left,y+35);
            if(h==tab)panel(g,left,54,94,2,JADE);
        }
        for(int i=0;i<visible.size();i++){
            StableKind k=visible.get(i);int top=61+34*i;
            boolean owned=data.getBoolean(k.id);
            panel(g,9,top,292,30,selected(k)?0xffcae0cf:0xffead7b3);
            panel(g,9,top,3,30,selected(k)?JADE:0xffbd854c);
            text(g,name(k),18,top+5,INK,144);
            String note=k.needsWater()?"在开阔水面召出":k==StableKind.CRAB?"水陆两栖":tab==Habitat.SKY?"空中飞行":"陆地骑乘";
            text(g,note,18,top+17,JADE,112);
            if(trade){
                text(g,k.price+" 枚"+tab.label+"徽章",129,top+11,INK,98);
            }else if(!owned)text(g,"可向驭兽师兑换",204,top+11,0xff795b40,94);
        }
        String hint=switch(tab){
            case EARTH -> "击杀陆地生物，例如牛、羊或僵尸";
            case SKY -> "击杀飞行生物，例如蝙蝠、幻翼或恶魂";
            case OCEAN -> "击杀水生生物，例如鳕鱼、鱿鱼或守卫者";
        };
        text(g,trade?hint+"，有 "+StableKind.DROP_PERCENT+"% 概率掉落。":"召出会自动换骑。空手右击骑乘，手持袋子右击收回。",12,169,INK,288);
        String note=data.getString("note");
        if(note.isEmpty())note=trade?"已拥有的伙伴无需再次兑换。":"每次可带一只伙伴出行。";
        text(g,note,12,193,JADE,211);
    }
}
