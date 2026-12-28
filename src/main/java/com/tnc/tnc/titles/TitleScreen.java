package com.tnc.tnc.titles;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import java.util.*;
import org.lwjgl.glfw.GLFW;
import static com.tnc.tnc.titles.TitleStyle.*;

/** The server owns both slots. Style edits are local until the server confirms a save. */
final class TitleScreen extends Screen {
    private static final ResourceLocation PAPER=ResourceLocation.parse("tnc:textures/gui/commission_parchment.png");
    private static final ResourceLocation SCROLL=ResourceLocation.parse("tnc:textures/gui/title_ink.png");
    private static final ResourceLocation RIDGE=ResourceLocation.parse("tnc:textures/gui/title_landscape.png");
    private static final int GOLD=0xffffd990, MINT=0xff99ebd4, WHITE=0xfffff3d7, DIM=0xffa6b9be;
    private static final int INK=0xff33261f, BROWN=0xff71432c, JADE=0xff175752, RED=0xff983929;
    private static final int[] COLORS={0xffdc88,0xff9570,0xff829e,0xcca4ff,0x7dcaff,0x7eeddb,0xa7e58e,0xfff7e8,0x262235};
    private static final List<String> GROUPS=List.of("全部","已获","战斗","法术","生活","生物","探索","四季","协作","奇遇","部落");
    private CompoundTag data;
    private Title choice;
    private TitleLayout box;
    private int group,first,wait,age,scroll,maxScroll;
    private List<Title> list;
    private Button display,skill,visibility,track,save,smaller,larger,face,frame;
    private EditBox hex;
    private TitleStyle draft;
    private int pending;
    private boolean sizing;
    private final Map<Integer,Button> switches=new HashMap<>();

    TitleScreen(CompoundTag n){
        super(Component.literal("称号册"));
        data=n;wait=n.getInt("wait");
        choice=Title.of(n.getString("show"));
        if(choice==null)choice=Title.of(n.getString("active"));
        if(choice==null)choice=Arrays.stream(Title.values()).filter(this::owned).findFirst().orElse(Title.HORSE);
    }
    @Override public boolean isPauseScreen(){return false;}
    private boolean owned(Title t){return data.getInt(t.id)>=t.goal;}
    private boolean selected(String slot,Title t){return data.getString(slot).equals(t.id);}
    private String label(String k){
        var t=Title.of(data.getString(k));return t==null?"无":t.labelFor(data.getInt(t.id));
    }
    private TitleStyle saved(Title t){
        var n=data.getCompound("styles");
        return n.contains(t.id,4)?TitleStyle.resolve(t,n.getLong(t.id)):TitleStyle.preset(t);
    }

    // Bookmarks, text links and seals have separate silhouettes but retain vanilla focus and narration.
    private enum Kind { TAB,LINK,SEAL,JADE,TOOL,SWATCH }
    private final class Mark extends Button {
        final Kind kind;
        final int value;
        boolean lit;
        Mark(String s,int x,int y,int w,int h,Kind kind,int value,Runnable run){
            super(x,y,w,h,Component.literal(s),b->run.run(),DEFAULT_NARRATION);
            this.kind=kind;this.value=value;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float delta){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            boolean hot=active&&isHoveredOrFocused();
            int color=WHITE;
            if(kind==Kind.SWATCH){
                int q=Math.min(w,h)-3, a=x+(w-q)/2,b=y+(h-q)/2;
                g.fill(a,b,a+q,b+q,0xff000000|value);
                g.renderOutline(a,b,q,q,0x55321f19);
                if(draft.rgb()==value||hot)g.renderOutline(a-2,b-2,q+4,q+4,hot?RED:INK);
                return;
            }
            if(kind==Kind.TAB){
                boolean current=group==value;
                int l=current?x:x+4,r=x+w-(current?0:4);
                if(current||hot||value==1){
                    g.fill(l,y,r,y+h,current?0xff29615e:hot?0xff34515a:0xff203943);
                    if(current){
                        g.fill(l,y,l+2,y+h,GOLD);
                        g.fill(r,y+h/2-2,r+2,y+h/2+2,0xff29615e);
                    }
                }
                color=current?GOLD:value==1?MINT:hot?WHITE:DIM;
            }else if(kind==Kind.LINK){
                color=hot?WHITE:GOLD;
                if(hot)g.fill(x+4,y+h-2,x+w-4,y+h-1,GOLD);
            }else{
                boolean tool=kind==Kind.TOOL;
                int tint=kind==Kind.SEAL?RED:TitleScreen.JADE;
                if(!active)tint=0xff857563;
                if(tool&&!lit){
                    g.fill(x,y,x+w,y+h,hot?0x50fff7cc:0x32fff2c8);
                    g.renderOutline(x,y,w,h,hot?RED:0x85765130);
                    color=active?INK:0xff8c725a;
                }else{
                    g.fill(x+1,y,x+w-1,y+h,tint);
                    g.fill(x,y+1,x+w,y+h-1,tint);
                    if(!tool)g.renderOutline(x+2,y+2,w-4,h-4,0x8becc888);
                    if(hot)g.fill(x,y,x+w,y+h,0x38ffdf99);
                    if(!active)color=0xffe0d4ba;
                }
            }
            var f=TitleScreen.this.font;
            g.drawString(f,getMessage(),x+(w-f.width(getMessage()))/2,y+(h-f.lineHeight)/2+1,color,false);
        }
    }
    private Mark mark(String s,int x,int y,int w,int h,Kind k,Runnable action){
        return addRenderableWidget(new Mark(s,x,y,w,h,k,0,action));
    }
    @Override protected void init(){
        box=TitleLayout.fit(width,height);
        filter();
        var b=box;
        int top=b.top(),bottom=b.bottom(),l=b.left(),r=b.right();
        visibility=mark("",r-72,b.y()+(top-b.y()-16)/2,51,16,Kind.LINK,()->TitleNet.request("hide",""));
        mark("×",r-16,b.y()+(top-b.y()-16)/2,16,16,Kind.LINK,this::onClose);
        for(int i=0;i<GROUPS.size();i++){
            int idx=i, gap=i<2?0:4;
            int y=top+(bottom-top-4)*i/GROUPS.size()+gap;
            int end=top+(bottom-top-4)*(i+1)/GROUPS.size()+gap;
            var tab=addRenderableWidget(new Mark(GROUPS.get(i),b.x()+1,y,b.rail(),end-y-1,Kind.TAB,i,()->{
                group=idx;first=scroll=0;choice=null;rebuildWidgets();
            }));
            tab.active=draft==null;
        }
        if(choice!=null){
            if(draft==null){
                mark("调整外观",r-55,b.paper()-20,52,18,Kind.LINK,()->{
                    draft=saved(choice);rebuildWidgets();
                });
                skill=mark("",l+9,b.footer()+2,65,19,Kind.JADE,()->equip("active"));
                display=mark("",r-72,b.footer()-1,64,23,Kind.SEAL,()->equip("show"));
                track=mark("",r-78,b.footer(),70,21,Kind.JADE,()->equip("track"));
            }else editor();
        }
        buttons();
    }
    private void equip(String slot){
        if(choice!=null)TitleNet.request(slot,selected(slot,choice)?"":choice.id);
    }
    private void filter(){
        list=Arrays.stream(Title.values()).filter(t->group==0||(group==1?owned(t):t.group.equals(GROUPS.get(group)))).toList();
        if(!list.contains(choice))choice=list.isEmpty()?null:list.get(0);
        int at=list.indexOf(choice);
        first=Mth.clamp(first,Math.max(0,at-box.rows()+1),Math.min(Math.max(0,at),Math.max(0,list.size()-box.rows())));
    }
    void update(CompoundTag n){
        data=n;wait=n.getInt("wait");
        if(draft!=null&&(pending>0&&draft.equals(saved(choice))||group==1&&!owned(choice))){
            finish();return;
        }
        if(group==1){
            Title before=choice;
            int oldFirst=first;
            filter();
            if(before==choice)first=Math.min(oldFirst,Math.max(0,list.size()-box.rows()));
            if(before!=choice){scroll=0;rebuildWidgets();return;}
        }
        buttons();
    }
    private void buttons(){
        visibility.setMessage(Component.literal(data.getBoolean("hidden")?"显示头顶":"隐藏头顶"));
        if(choice==null)return;
        if(draft!=null){editorButtons();return;}
        display.visible=skill.visible=owned(choice);
        track.visible=choice.canTrack(data.getInt(choice.id));
        track.setMessage(Component.literal(selected("track",choice)?"取消追踪":"追踪进度"));
        skill.active=choice.usable()&&wait<=0;
        display.setMessage(Component.literal(selected("show",choice)?"取消展示":"设为展示"));
        skill.setMessage(Component.literal(!choice.usable()?"仅供展示":wait>0?"脱战 "+((wait+19)/20)+"s":
            selected("active",choice)?"卸下效果":"启用效果"));
    }
    @Override public void tick(){
        if(draft!=null){
            hex.tick();
            if(pending>0&&--pending==0)editorButtons();
        }
        if(wait>0&&--wait%20==0)buttons();
        if(++age%40==0)TitleNet.request("refresh","");
    }

    private void editor(){
        var b=box;
        int a=b.left()+36,r=b.right()-10,span=r-a;
        face=mark("",a,b.control(0),span/2-3,15,Kind.TOOL,()->alter(draft.toggle(BRUSH)));
        frame=mark("",a+span/2+2,b.control(0),span-span/2-2,15,Kind.TOOL,()->alter(draft.nextFrame()));
        smaller=mark("-",a,b.control(1),19,15,Kind.TOOL,()->alter(draft.resize(-STEP)));
        larger=mark("+",r-19,b.control(1),19,15,Kind.TOOL,()->alter(draft.resize(STEP)));
        switches.clear();
        int i=0;
        for(int flag:new int[]{BOLD,ITALIC,SHADOW,PLATE}){
            String label=switch(flag){case BOLD->"加粗";case ITALIC->"斜体";case SHADOW->"阴影";default->"底衬";};
            int x=a+span*i/4;
            switches.put(flag,mark(label,x,b.control(2),a+span*(i+1)/4-x-2,15,Kind.TOOL,()->alter(draft.toggle(flag))));
            i++;
        }
        for(i=0;i<COLORS.length;i++){
            int c=COLORS[i],x=a+span*i/COLORS.length;
            addRenderableWidget(new Mark(code(c),x,b.control(3),a+span*(i+1)/COLORS.length-x,15,
                Kind.SWATCH,c,()->chooseColor(draft.color(c))));
        }
        hex=addRenderableWidget(new EditBox(font,a+10,b.control(4)+4,52,10,Component.literal("六位颜色代码")));
        hex.setBordered(false);hex.setMaxLength(7);hex.setTextColor(WHITE);
        hex.setFilter(s->s.matches("#?[0-9a-fA-F]{0,6}"));
        hex.setValue(code(draft.rgb()));
        mark("取消",b.left()+8,b.footer()+3,34,16,Kind.TOOL,this::finish);
        mark("恢复默认",b.left()+47,b.footer()+3,51,16,Kind.TOOL,()->chooseColor(preset(choice)));
        save=mark("",r-63,b.footer(),63,21,Kind.SEAL,()->{
            pending=60;editorButtons();TitleNet.customize(choice,draft);
        });
        hex.setResponder(s->{
            String raw=s.startsWith("#")?s.substring(1):s;
            if(raw.length()==6)draft=draft.color(Integer.parseInt(raw,16));
            editorButtons();
        });
    }
    private static String code(int color){return String.format(Locale.ROOT,"%06X",color);}
    private void alter(TitleStyle style){draft=style;editorButtons();}
    private void chooseColor(TitleStyle style){draft=style;hex.setValue(code(style.rgb()));editorButtons();}
    private void finish(){pending=0;sizing=false;draft=null;hex=null;rebuildWidgets();}
    private boolean validColor(){return hex.getValue().replace("#","").length()==6;}
    private void editorButtons(){
        smaller.active=draft.percent()>MIN;larger.active=draft.percent()<MAX;
        face.setMessage(Component.literal(draft.has(BRUSH)?"毛笔字":"像素字"));
        frame.setMessage(Component.literal(draft.frame()==0?"无边饰":draft.left()+"边饰"+draft.right()));
        switches.forEach((flag,button)->((Mark)button).lit=draft.has(flag));
        save.active=pending==0&&owned(choice)&&validColor()&&!saved(choice).equals(draft);
        save.setMessage(Component.literal(!owned(choice)?"仅可试戴":pending>0?"保存中":!validColor()?"色码不全":
            save.active?"保存外观":"已应用"));
    }

    private boolean over(int a,int b){
        return a>=box.x()+box.rail()+3&&a<box.left()-3&&b>=box.top()&&b<box.top()+box.row()*box.rows();
    }
    private void sizeAt(double x){
        int start=box.left()+60, end=box.right()-67;
        int target=MIN+STEP*(int)Math.round((MAX-MIN)/STEP*Mth.clamp((x-start)/(end-start),0.0,1.0));
        alter(draft.resize(target-draft.percent()));
    }
    @Override public boolean mouseDragged(double x,double y,int key,double dx,double dy){
        if(sizing&&draft!=null&&key==0){sizeAt(x);return true;}
        return super.mouseDragged(x,y,key,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int key){
        if(key==0)sizing=false;
        return super.mouseReleased(x,y,key);
    }
    @Override public boolean mouseClicked(double a,double b,int key){
        if(draft!=null&&key==0&&a>=box.left()+58&&a<=box.right()-65&&Math.abs(b-box.control(1)-7)<8){
            sizing=true;sizeAt(a);return true;
        }
        if(draft==null&&key==0&&over((int)a,(int)b)){
            int i=first+((int)b-box.top())/box.row();
            if(i<list.size()){choice=list.get(i);scroll=0;buttons();}
            return true;
        }
        return super.mouseClicked(a,b,key);
    }
    @Override public boolean mouseScrolled(double a,double b,double dy){
        if(draft!=null)return super.mouseScrolled(a,b,dy);
        int step=(int)Math.signum(dy);
        if(a>=box.left()&&b>=box.paper()&&maxScroll>0)scroll=Mth.clamp(scroll-step*22,0,maxScroll);
        else first=Mth.clamp(first-step,0,Math.max(0,list.size()-box.rows()));
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(draft!=null&&key==GLFW.GLFW_KEY_ESCAPE){finish();return true;}
        if(draft==null&&!list.isEmpty()&&(key==GLFW.GLFW_KEY_UP||key==GLFW.GLFW_KEY_DOWN)){
            choice=list.get(Mth.clamp(list.indexOf(choice)+(key==GLFW.GLFW_KEY_UP?-1:1),0,list.size()-1));
            scroll=0;filter();buttons();return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    private void line(GuiGraphics g,String s,int a,int b,int color){g.drawString(font,s,a,b,color,false);}
    private void center(GuiGraphics g,String s,int a,int b,int color){line(g,s,a-font.width(s)/2,b,color);}
    private void header(GuiGraphics g){
        var b=box;
        int x=b.x(),y=b.y(),mid=(y+b.top())/2,r=b.right();
        g.fill(x+3,y+4,x+b.w()+4,y+b.h()+4,0x8805080e);
        g.fillGradient(x,y,x+b.w(),y+b.h(),0xff19313c,0xff0e1b27);
        g.renderOutline(x-1,y-1,b.w()+2,b.h()+2,0xffb89759);
        g.fill(x+6,b.top()-4,r,b.top()-3,0xff907446);
        g.fill(x+8,mid-9,x+23,mid+7,RED);
        g.renderOutline(x+9,mid-8,13,14,0xffdda673);
        line(g,"名",x+11,mid-5,WHITE);
        line(g,"称号册",x+28,mid-5,GOLD);
        long total=Arrays.stream(Title.values()).filter(this::owned).count();
        line(g,total+"/"+Title.values().length,x+62,mid-5,DIM);
        int pos=x+Math.max(97,b.w()/4);
        String show=(data.getBoolean("hidden")?"已隐藏":"展示")+" "+label("show");
        String active="效果 "+label("active");
        line(g,show,pos,mid-5,data.getBoolean("hidden")?DIM:WHITE);
        line(g,active,pos+Math.max(73,b.w()/5),mid-5,MINT);
        g.fill(r-19,mid-6,r-18,mid+5,0xff62716b);
    }
    private void index(GuiGraphics g,int mx,int my){
        var b=box;
        int left=b.x()+b.rail()+4,r=b.left()-5,top=b.top();
        g.fill(left,top,r,b.bottom(),0xff101e29);
        if(list.isEmpty())center(g,"尚未解锁",(left+r)/2,top+11,DIM);
        for(int i=0;i<b.rows()&&i+first<list.size();i++){
            Title t=list.get(first+i);
            int y=top+i*b.row(),cy=y+b.row()/2;
            boolean sel=t==choice;
            if(sel){
                g.fill(left,y,r,y+b.row()-1,0xff305456);
                g.fill(left,y,left+2,y+b.row()-1,GOLD);
            }else if(draft==null&&over(mx,my)&&my>=y&&my<y+b.row())g.fill(left,y,r,y+b.row()-1,0xff273f4a);
            int progress=data.getInt(t.id);
            line(g,t.labelFor(progress),left+6,cy-4,sel?GOLD:owned(t)?WHITE:DIM);
            if(t.concealed(progress)){
                // A closed clasp replaces the counter without revealing the real name length.
                int ink=sel?GOLD:0xffbca272;
                g.renderOutline(r-13,cy-5,6,6,ink);
                g.fill(r-14,cy-1,r-6,cy+5,ink);
                g.fill(r-11,cy+1,r-9,cy+3,0xff172936);
                continue;
            }
            String status=(selected("show",t)?"显":"")+(selected("active",t)?"效":"");
            if(selected("track",t))status="追踪";
            if(!status.isEmpty())line(g,status,r-font.width(status)-5,cy-4,MINT);
            else if(owned(t))g.fill(r-11,cy-2,r-7,cy+2,MINT);
            else {
                g.fill(r-20,cy-1,r-6,cy+1,0xff3c4b52);
                g.fill(r-20,cy-1,r-20+14*progress/t.goal,cy+1,0xffbe9658);
            }
        }
        if(list.size()>b.rows()){
            int h=b.row()*b.rows(),sy=top+h*first/list.size();
            g.fill(r-1,sy,r+1,sy+h*b.rows()/list.size(),GOLD);
        }
        if(draft!=null)g.fill(left,top,r,b.bottom(),0x5112202a);
    }

    private void preview(GuiGraphics g){
        var b=box;int l=b.left(),r=b.right(),y=b.top();
        g.blit(RIDGE,l,y,r-l,b.hero(),0,0,512,144,512,144);
        g.fill(l,b.paper()-21,r,b.paper(),0xb30d1b27);
        if(choice==null){center(g,"去「全部」查看获得条件",(l+r)/2,y+15,WHITE);return;}
        TitleStyle style=draft==null?saved(choice):draft;
        int progress=data.getInt(choice.id);
        Component text=TitleClient.lettering(choice.labelFor(progress),style);
        int w=font.width(text);
        float scale=Math.min((r-l-12f)/(w+5),Math.min(2.05f,(b.hero()-23)/21f)*style.percent()/100f);
        g.pose().pushPose();
        g.pose().translate((l+r)/2f,(y+b.paper()-21)/2f,0);
        g.pose().scale(scale,scale,1);
        if(style.has(PLATE))g.fill(-w/2-3,-7,w/2+3,7,TitleClient.backdrop(style));
        g.drawString(font,text,-w/2,-4,0xff000000|style.rgb(),style.has(SHADOW));
        g.pose().popPose();
        boolean concealed=choice.concealed(progress);
        String status=owned(choice)?"已获得":concealed?"神秘称号":progress+" / "+choice.goal;
        line(g,choice.group,l+9,b.paper()-14,GOLD);
        line(g,status,l+36,b.paper()-14,owned(choice)?MINT:WHITE);
        if(draft!=null)line(g,"外观试戴",r-47,b.paper()-14,WHITE);
        if(!concealed){
            g.fill(l,b.paper()-2,r,b.paper(),0xff79654a);
            g.fill(l,b.paper()-2,l+(r-l)*progress/choice.goal,b.paper(),owned(choice)?MINT:GOLD);
        }
    }
    private void tools(GuiGraphics g){
        var b=box;int x=b.left()+10,r=b.right()-10,a=x+26;
        String[] labels={"字形","大小","笔画","选色","色码"};
        for(int i=0;i<labels.length;i++)line(g,labels[i],x,b.control(i)+4,BROWN);
        int y=b.control(1)+7;
        int end=r-57;
        g.fill(a+24,y,end,y+2,0xffa6895d);
        int sizeX=a+24+(end-a-24)*(draft.percent()-MIN)/(MAX-MIN);
        g.fill(a+24,y,sizeX,y+2,JADE);
        g.fill(sizeX-2,y-4,sizeX+3,y+6,JADE);
        g.fill(sizeX,y-2,sizeX+1,y+4,GOLD);
        center(g,draft.percent()+"%",r-38,y-3,INK);
        y=b.control(4);
        g.fill(a,y,a+65,y+15,0xff1a3137);
        if(!hex.getValue().startsWith("#"))line(g,"#",a+3,y+4,MINT);
        if(!validColor())line(g,"输入六位",a+70,y+4,RED);
        else{
            g.fill(a+70,y+2,a+81,y+13,0xff000000|draft.rgb());
            g.renderOutline(a+70,y+2,11,11,0x80432016);
            line(g,"自定义",a+85,y+4,BROWN);
        }
    }
    private int paragraph(GuiGraphics g,String heading,String s,int y,int tint){
        int left=box.left()+10;
        if(!heading.isEmpty()){
            g.fill(left,y+1,left+2,y+9,tint);
            line(g,heading,left+6,y,tint);y+=13;
        }
        for(var part:font.split(Component.literal(s),box.right()-left-12)){
            g.drawString(font,part,left,y,INK,false);y+=11;
        }
        return y+6;
    }
    private void details(GuiGraphics g){
        var b=box;
        int top=b.paper()+5,bottom=b.footer()-5;
        int progress=data.getInt(choice.id);
        if(choice.concealed(progress)){
            scroll=maxScroll=0;
            int cx=(b.left()+b.right())/2,cy=(top+b.bottom())/2;
            g.renderOutline(cx-5,cy-18,10,10,BROWN);
            g.fill(cx-8,cy-11,cx+8,cy+1,RED);
            g.renderOutline(cx-7,cy-10,14,10,0xffd9ac64);
            g.fill(cx-2,cy-8,cx+2,cy-5,GOLD);
            g.fill(cx-1,cy-5,cx+1,cy-3,GOLD);
            center(g,choice.conditionFor(progress),cx,cy+10,BROWN);
            return;
        }
        if(b.right()-b.left()>=240&&bottom-top>=123){
            g.blit(SCROLL,b.left(),bottom-43,b.right()-b.left(),43,0,0,360,52,360,52);
        }
        g.enableScissor(b.left(),top,b.right(),bottom);
        int y=paragraph(g,"获得条件",choice.conditionFor(progress),top+2-scroll,BROWN);
        y=paragraph(g,"称号效果",choice.effectFor(progress),y,JADE);
        if(choice==Title.CROWN||choice==Title.FORMER){
            String best=choice==Title.CROWN?"全服纪录  "+data.getFloat("record"):data.getString("best");
            if(!best.isBlank())y=paragraph(g,"",best,y,BROWN);
        }else if(choice==Title.TRADE||choice==Title.SPRING){
            for(int i=0;i<5;i++){
                String s=data.getString((choice==Title.TRADE?"trade":"flower")+i);
                if(!s.isBlank())y=paragraph(g,"",s,y,BROWN);
            }
        }
        g.disableScissor();
        maxScroll=Math.max(0,y+scroll-bottom-4);
        scroll=Math.min(scroll,maxScroll);
        if(maxScroll>0){
            int h=bottom-top,bar=h*h/(maxScroll+h),sy=top+(h-bar)*scroll/maxScroll;
            g.fill(b.right()-5,top,b.right()-3,bottom,0x40855428);
            g.fill(b.right()-5,sy,b.right()-3,sy+bar,BROWN);
        }
        if(!owned(choice))line(g,"解锁后可佩戴",b.left()+10,b.footer()+7,BROWN);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        renderBackground(g);
        var b=box;
        header(g);index(g,mx,my);
        g.blit(PAPER,b.left(),b.paper(),b.right()-b.left(),b.bottom()-b.paper(),48,52,160,196,256,304);
        preview(g);
        if(choice!=null){
            if(draft!=null||!choice.concealed(data.getInt(choice.id)))
                g.fill(b.left()+7,b.footer()-4,b.right()-7,b.footer()-3,0x80835a31);
            if(draft!=null)tools(g);else details(g);
        }
        super.render(g,mx,my,pt);
    }
}
