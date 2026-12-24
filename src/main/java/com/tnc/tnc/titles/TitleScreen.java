package com.tnc.tnc.titles;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
import org.lwjgl.glfw.GLFW;

/** The server owns both slots. A client selection is only a preview until acknowledged. */
final class TitleScreen extends Screen {
    private static final int GOLD=0xfff7d490, MINT=0xff87e7c6, WHITE=0xffeff4ed, DIM=0xffa1b4be;
    private static final List<String> GROUPS=List.of("全部","已获","战斗","法术","生活","生物","探索","四季","协作","奇遇","部落");
    private CompoundTag data;
    private Title choice;
    private int x,y,w,h,split,group,first,rows,wait,age;
    private List<Title> list;
    private Button display,skill,visibility,track;

    TitleScreen(CompoundTag n){
        super(Component.literal("称号册"));
        data=n;wait=n.getInt("wait");
        choice=Optional.ofNullable(Title.of(n.getString("active"))).orElse(Title.HORSE);
    }
    @Override public boolean isPauseScreen(){return false;}
    private boolean owned(Title t){return data.getInt(t.id)>=t.goal;}
    private boolean selected(String slot,Title t){return data.getString(slot).equals(t.id);}
    private String label(String k){
        var t=Title.of(data.getString(k));return t==null?"无":t.label;
    }
    private Button button(String label,int left,int top,int size,Runnable action){
        return addRenderableWidget(Button.builder(Component.literal(label),b->action.run())
            .bounds(left,top,size,18).build());
    }
    @Override protected void init(){
        w=Math.min(width-12,460);h=Math.min(height-10,318);
        x=(width-w)/2;y=(height-h)/2;split=w*37/100;rows=Math.max(1,(h-79)/17);
        int tw=(w-12)/GROUPS.size();
        for(int i=0;i<GROUPS.size();i++){
            int idx=i;
            button(GROUPS.get(i),x+6+tw*i,y+28,tw-1,()->{group=idx;first=0;choice=null;filter();});
        }
        int bottom=y+h-24,bw=(w-58)/4;
        display=button("",x+6,bottom,bw,()->equip("show"));
        skill=button("",x+9+bw,bottom,bw,()->equip("active"));
        visibility=button("",x+12+2*bw,bottom,bw,()->TitleNet.request("hide",""));
        track=button("",x+15+3*bw,bottom,bw,()->equip("track"));
        button("关闭",x+w-39,bottom,33,this::onClose);
        filter();
    }
    private void equip(String slot){
        if(choice!=null)TitleNet.request(slot,selected(slot,choice)?"":choice.id);
    }
    private void filter(){
        list=Arrays.stream(Title.values()).filter(t->group==0||(group==1?owned(t):t.group.equals(GROUPS.get(group)))).toList();
        if(!list.contains(choice))choice=list.isEmpty()?null:list.get(0);
        int at=list.indexOf(choice);
        first=Mth.clamp(first,Math.max(0,at-rows+1),Math.max(0,at));
        buttons();
    }
    void update(CompoundTag n){
        data=n;wait=n.getInt("wait");
        if(group==1)filter();else buttons();
    }
    private void buttons(){
        display.active=choice!=null&&owned(choice);
        track.active=choice!=null&&!owned(choice)&&!choice.tribe();
        track.setMessage(Component.literal(choice!=null&&selected("track",choice)?"取消追踪":"追踪进度"));
        skill.active=display.active&&choice.usable()&&wait<=0;
        display.setMessage(Component.literal(choice!=null&&selected("show",choice)?"取消展示":"设为展示"));
        skill.setMessage(Component.literal(wait>0?"脱战 "+((wait+19)/20)+"s":
            choice!=null&&selected("active",choice)?"卸下效果":"启用效果"));
        visibility.setMessage(Component.literal(data.getBoolean("hidden")?"显示头顶":"隐藏头顶"));
    }
    @Override public void tick(){
        if(wait>0&&--wait%20==0)buttons();
        if(++age%40==0)TitleNet.request("refresh","");
    }
    private boolean over(int a,int b){return a>=x+6&&a<x+split&&b>=y+52&&b<y+52+17*rows;}
    @Override public boolean mouseClicked(double a,double b,int key){
        if(key==0&&over((int)a,(int)b)){
            int i=first+((int)b-y-52)/17;
            if(i<list.size()){choice=list.get(i);buttons();}
            return true;
        }
        return super.mouseClicked(a,b,key);
    }
    @Override public boolean mouseScrolled(double a,double b,double dy){
        first=Mth.clamp(first-(int)Math.signum(dy),0,Math.max(0,list.size()-rows));return true;
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(!list.isEmpty()&&(key==GLFW.GLFW_KEY_UP||key==GLFW.GLFW_KEY_DOWN)){
            choice=list.get(Mth.clamp(list.indexOf(choice)+(key==GLFW.GLFW_KEY_UP?-1:1),0,list.size()-1));
            filter();return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    private void line(GuiGraphics g,String s,int a,int b,int color){g.drawString(font,s,a,b,color,false);}
    private int paragraph(GuiGraphics g,String s,int top,int color){
        for(var part:font.split(Component.literal(s),w-split-24)){
            g.drawString(font,part,x+split+12,top,color,false);top+=11;
        }
        return top;
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        renderBackground(g);
        g.fill(x-1,y-1,x+w+1,y+h+1,0xff987947);
        g.fillGradient(x,y,x+w,y+h,0xff172934,0xff101820);
        long total=Arrays.stream(Title.values()).filter(this::owned).count();
        line(g,"称号册  "+total+"/"+Title.values().length,x+8,y+10,GOLD);
        String slots="展示 "+label("show")+(data.getBoolean("hidden")?"（已隐藏）":"")+"   效果 "+label("active");
        line(g,slots,x+w-8-font.width(slots),y+10,MINT);
        int tx=x+6+group*((w-12)/GROUPS.size());
        g.fill(tx,y+46,tx+(w-12)/GROUPS.size()-1,y+48,GOLD);
        int l=x+split+12,top=y+52;
        g.fill(x+split+3,top,x+w-6,y+h-29,0xff0c161e);
        if(list.isEmpty())line(g,"尚未解锁",x+11,top+6,DIM);
        for(int i=0;i<rows&&i+first<list.size();i++){
            Title t=list.get(first+i);int yy=top+i*17;
            boolean sel=t==choice;
            g.fill(x+6,yy,x+split,yy+16,sel?0xff365760:over(mx,my)&&my>=yy&&my<yy+17?0xff243d48:0xff192831);
            if(sel)g.fill(x+6,yy,x+8,yy+16,GOLD);
            line(g,t.label,x+11,yy+4,owned(t)?WHITE:DIM);
            String status=(selected("show",t)?"显":"")+(selected("active",t)?"效":"");
            if(selected("track",t))status="追踪";
            if(status.isEmpty())status=owned(t)?"已获":"未获";
            line(g,status,x+split-font.width(status)-5,yy+4,owned(t)?MINT:DIM);
        }
        if(list.size()>rows){
            int sy=top+rows*17*first/list.size();
            g.fill(x+split,sy,x+split+2,sy+rows*17*rows/list.size(),GOLD);
        }
        if(choice!=null){
            Title t=choice;int progress=data.getInt(t.id);
            line(g,t.label,l,top+7,GOLD);
            String state=owned(t)?"已获得":t.tribe()?"部落任务待开放":t.goal==1?"未获得":progress+" / "+t.goal;
            line(g,state,x+w-12-font.width(state),top+7,owned(t)?MINT:DIM);
            int right=x+w-12;
            g.fill(l,top+21,right,top+23,0xff34454b);
            g.fill(l,top+21,l+(right-l)*progress/t.goal,top+23,MINT);
            int b=paragraph(g,"§6获得  §r"+t.condition,top+29,WHITE);
            b=paragraph(g,"§b效果  §r"+t.effect,b+6,WHITE);
            if(t==Title.CROWN||t==Title.FORMER)paragraph(g,t==Title.CROWN?"纪录 "+data.getFloat("record"):font.plainSubstrByWidth(data.getString("best"),w-split-24),b+5,DIM);
            else if(t==Title.TRADE||t==Title.SPRING){
                for(int i=0;i<5&&b+16<y+h-31;i++){
                    String note=data.getString((t==Title.TRADE?"trade":"flower")+i);
                    if(!note.isEmpty()){
                        line(g,font.plainSubstrByWidth(note,w-split-24),l,b+5,DIM);b+=11;
                    }
                }
            }
            else if(b+17<y+h-31)paragraph(g,"展示和效果可以分别选择",y+h-45,DIM);
        }
        super.render(g,mx,my,pt);
    }
}
