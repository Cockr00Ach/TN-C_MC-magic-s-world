package com.tnc.tnc.arcana.client;
import com.tnc.tnc.arcana.*;
import com.tnc.tnc.arcana.BloomLink;
import static com.tnc.tnc.arcana.BloomMap.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

public final class BreedScreen extends Screen {
    private final CompoundTag d;
    private int x,y,page=-1;
    private void local(int px,int py,int w,String title,int next){
        addRenderableWidget(Button.builder(Component.literal(title),b->{page=next;rebuildWidgets();}).bounds(x+px,y+py,w,17).build());
    }
    private BreedScreen(CompoundTag d){super(Component.literal("共生培养罐"));this.d=d;}
    public static void open(CompoundTag tag){
        var mc=Minecraft.getInstance();
        if(tag.getBoolean("Close")){if(mc.screen instanceof BreedScreen)mc.setScreen(null);}
        else mc.setScreen(new BreedScreen(tag));
    }
    @Override public boolean isPauseScreen(){return false;}
    private String s(String k){return d.getString(k);}
    private void btn(int id,int px,int py,int w,String label){
        addRenderableWidget(Button.builder(Component.literal(label),b->{
            if(id<0)onClose();else BloomBreed.send(d.getLong("Token"),id);
        }).bounds(x+px,y+py,w,17).build());
    }
    private int guide=-1,step;
    private void guideButton(int px,int py,int w,String label,Runnable action){
        addRenderableWidget(Button.builder(Component.literal(label),b->{action.run();rebuildWidgets();})
            .bounds(x+px,y+py,w,17).build());
    }
    private void guideControls(){
        guideButton(6,4,56,"起步",()->guide=-1);
        String[] groups={"帽子","胸甲","主手","副手"};
        for(int i=0;i<4;i++){
            int n=i;guideButton(65+i*51,4,49,groups[i],()->guide=n*5);
        }
        btn(-1,272,4,24,"×");
        if(guide<0){
            for(int i=0;i<5;i++){int n=i;guideButton(7+i*58,186,55,new String[]{"寻植","母株","开罐","成长","终花"}[i],()->step=n);}
            if(d.getInt("Track")>=0)guideButton(7,206,288,"取消追踪 · "+names[d.getInt("Track")],()->{BloomBreed.send(0,200);onClose();});
            return;
        }
        for(int i=0;i<5;i++){
            int k=guide/5*5+i;
            String label=((d.getInt("Raised")>>k&1)!=0?"§a◆ ":((d.getInt("Samples")>>k&1)!=0?"§e◇ ":""))+names[k];
            guideButton(7,40+i*23,91,label,()->guide=k);
        }
        guideButton(7,205,288,"追踪原株 · "+names[guide]+" · 手持剪刀",()->{BloomBreed.send(0,201+guide);onClose();});
    }
    private void renderField(GuiGraphics g){
        int samples=Integer.bitCount(d.getInt("Samples")),raised=Integer.bitCount(d.getInt("Raised"));
        line(g,"原料 "+samples+"/20   ·   采收 "+raised+"/20   ·   "+(d.getBoolean("Registered")?"已登记母株":"未登记母株"),151,26,0xff94e3c4);
        if(guide<0){
            if(step==4){
                int mask=d.getInt("Crowns");
                line(g,"终花试炼 · "+Integer.bitCount(mask)+"/6  ·  绑定「扎根 / 终花」",151,44,0xffffcc88);
                fit(g,"觉醒主手满级，集齐四件，潜行按键开始，限时 90 秒",151,59,285);
                fit(g,"命中 8 次，3 个敌人，2 种嫁接，2 次开花",151,73,285);
                fit(g,"换副手限 4 秒，原系结印覆盖旧印，全印开花返 4",151,87,285);
                for(int i=0;i<6;i++)line(g,((mask&(1<<i))!=0?"◆ ":"◇ ")+BloomCrown.TYPES.get(i)+" · "+BloomCrown.GIFTS[i],151,103+13*i,0xff96dbcb);
                return;
            }
            line(g,new String[]{"一  ·  寻植和取样","二  ·  建立母株","三  ·  第一批战植","四  ·  育成方向"}[step],151,46,0xffffdc93);
            for(int i=0;i<6;i++)line(g,BloomField.ENTRY[step*6+i],151,66+i*19,0xfff0e9d5);
            return;
        }
        String[] clue=BloomField.GUIDE[guide].split("[|]");
        var plant=GardenSeeds.ALL[guide];
        g.fill(x+101,y+40,x+295,y+154,0xff203b3a);
        line(g,clue[0],198,47,0xffa9efcb);
        line(g,"取样或其他来源",198,67,0xffc7b47e);
        fit(g,clue[1],198,81,186);
        line(g,"采收",198,100,0xffc7b47e);
        fit(g,clue[2],198,114,186);
        fit(g,"入罐 · "+plant.food(),198,135,186);
        line(g,"◇ 已见原料   ◆ 已采收战植   ·   另备根种 ×1",151,166,0xffedce8a);
        line(g,"只追踪已加载原株 · 水平各 10 格，上下各 3 格",151,184,0xff93c9bd);
    }
    private void fit(GuiGraphics g,String text,int cx,int cy,int width){
        float scale=Math.min(1,width/(float)Math.max(1,font.width(text)));
        g.pose().pushPose();g.pose().translate(x+cx,y+cy,0);g.pose().scale(scale,scale,1);
        g.drawCenteredString(font,text,0,0,0xfff5e7c6);g.pose().popPose();
    }
    private void training(){
        btn(0,6,4,44,"返回");btn(-1,273,4,22,"×");
        int r=d.getInt("Slot")*2;
        for(int i=0;i<2;i++)btn(31+i,9+i*143,51,141,"觉醒 · "+BloomField.PATH[r+i]);
        for(int i=0;i<5;i++)btn(40+i,7+i*58,103,56,BloomField.RARE[i]);
        if(s("Note").isBlank())btn(39,7,204,288,"确认扣料 · 替换该栏原效果");
    }
    private void renderTraining(GuiGraphics g){
        int choice=d.getInt("Select");fit(g,s("Plant"),158,9,207);
        line(g,s("Active"),151,27,0xffa9efcb);
        line(g,"基础战植 "+Integer.bitCount(d.getInt("Raised"))+"/4    合招 "+Integer.bitCount(d.getInt("Links"))+"/3    觉醒需 15 级",151,40,0xffefcca0);
        line(g,"稀有芽  ·  10 级  ·  已见原料 "+Integer.bitCount(d.getInt("Samples"))+"/20",151,78,0xffedce8a);
        for(int i=0;i<5;i++)line(g,BloomField.NEED[i]+" 种",35+i*58,92,0xff99c7bd);
        if(choice!=0){
            int ix=choice>=40?choice-40:d.getInt("Slot")*2+choice-31;
            fit(g,choice>=40?BloomField.EFFECT[ix]:BloomField.BOON[ix],151,132,285);
            line(g,s("Bill"),151,148,0xffffdba0);
        }
        line(g,"普通繁育优先传左株稀有芽 · 同芽必传",151,167,0xff9cd7ca);
        line(g,"单方 50%，同品种同芽失败后保底 · 觉醒不传",151,181,0xff9cd7ca);
        fit(g,s("Note"),151,208,282);
    }


    @Override protected void init(){
        x=width/2-151;y=height/2-115;
        if(d.getBoolean("Field")){guideControls();return;}
        if(d.getBoolean("Train")){training();return;}
        btn(-1,274,4,21,"×");
        local(6,4,48,page<0?"配方":"返回",page<0?0:-1);
        if(page<0)local(225,4,46,"合招",4);
        if(page==4)return;
        if(page>=0){
            for(int i=0;i<10;i++){
                int r=page*10+i;
                btn(100+r,6,24+i*18,290,names[first[r]]+" × "+names[second[r]]+"   →   "+names[20+r]+(r==21?" · 可部署花炮":""));
            }
            for(int i=0;i<4;i++)local(6+73*i,207,70,new String[]{"帽子","衣服","主手","副手"}[i],i);
            return;
        }
        int mode=d.getInt("ModeID");
        String[] tabs={"杂交","进阶","变异","开芽","吞食"};
        for(int i=0;i<5;i++)btn(20+i,6+58*i,72,56,(mode==i?"§a◆ ":"")+tabs[i]);
        if(d.getInt("Count")==0&&mode!=3)return;
        if(mode!=3){
            if(mode<2)btn(30,57,4,45,"育成");
            btn(1,6,24,19,"<");btn(2,127,24,19,">");
            if(mode!=2){btn(3,156,24,19,"<");btn(4,277,24,19,">");}
        }
        if(mode<2){
            btn(7,6,114,92,"主芽 "+s("Primary"));btn(10,100,114,94,"侧芽 "+s("Secondary"));
            btn(9,196,114,100,d.getBoolean("Sign")?"✓ 留纹签":"使用留纹签");
            btn(5,6,206,47,"交换");btn(6,55,206,73,s("Mode"));btn(11,130,206,67,"喂主株");
        }else if(mode!=3){
            btn(11,6,115,68,"喂主株");btn(12,76,115,74,"换表达");
            if(mode==4)btn(15,152,115,143,d.getBoolean("Unlocked")?"供体已解锁 · 重新锁定":"解锁右侧珍藏供体");
            btn(0,6,206,64,"刷新");
        }
        if(d.getBoolean("Fix"))btn(13,6,187,144,s("Save"));
        if(mode<2){btn(12,152,187,70,"换表达");btn(0,224,187,72,"刷新");}
        if(mode!=4||!d.getBoolean("Confirm"))btn(8,201,206,95,d.getBoolean("Confirm")?"确认扣料":"核对并开罐");
    }
    private long pressed;
    private boolean armed(){return d.getInt("ModeID")==4&&d.getBoolean("Confirm");}
    private boolean in(int mx,int my){return mx>=x+201&&mx<x+296&&my>=y+206&&my<y+223;}
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(armed()&&button==0&&in((int)mx,(int)my)){pressed=net.minecraft.Util.getMillis();return true;}
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseReleased(double x,double y,int b){pressed=0;return super.mouseReleased(x,y,b);}
    private void line(GuiGraphics g,String t,int px,int py,int c){g.drawCenteredString(font,t,x+px,y+py,c);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        renderBackground(g);g.fill(x,y,x+302,y+230,0xff102829);
        if(d.getBoolean("Field")||d.getBoolean("Train")){
            if(d.getBoolean("Field"))renderField(g);else renderTraining(g);
            super.render(g,mx,my,dt);return;
        }
        g.fill(x+4,y+22,x+148,y+70,0xff20403c);g.fill(x+154,y+22,x+298,y+70,0xff243947);
        g.fill(x+4,y+94,x+298,y+112,0xff3d3827);
        if(page==4){
            g.fill(x+3,y+22,x+299,y+227,0xff102829);
            int mask=d.getInt("Links"),total=Integer.bitCount(mask);
            line(g,"双手嫁接   /   已掌握 "+total+" 种，共 25 种",151,9,0xffedce8a);
            int hover=-1;
            for(int i=0;i<5;i++){
                line(g,BloomLink.OFF[i],69+i*50,28,0xff94e3c4);
                line(g,BloomLink.MAIN[i],24,46+i*20,0xffedce8a);
                for(int j=0;j<5;j++){
                    int n=i*5+j,xx=45+j*50,yy=40+i*20;
                    boolean over=mx>=x+xx&&mx<x+xx+48&&my>=y+yy&&my<y+yy+18;
                    if(over)hover=n;
                    boolean known=(mask&(1<<n))!=0;
                    g.fill(x+xx,y+yy,x+xx+48,y+yy+18,over?0xff956539:known?0xff295c4b:0xff263e45);
                    line(g,known?"◆":"◇",xx+24,yy+5,known?0xffffde86:0xff99b7bb);
                }
            }
            if(hover>=0){
                line(g,BloomLink.NAMES[hover],151,146,0xffffdf94);
                line(g,BloomLink.DELIVERY[hover/5],151,159,0xff94e3c4);
                line(g,BloomLink.EFFECT[hover%5],151,172,0xffc4e0ff);
            }else{
                line(g,"悬停看招式 · 左侧主手，上方副手",151,146,0xffffdf94);
                line(g,"双手各 5 级 · 潜行施放副手，4 秒内主手命中",151,159,0xff94e3c4);
                line(g,"基础消耗 18 · 冷却 8 秒 · 觉醒可改变",151,172,0xffc4e0ff);
            }
            line(g,"显性芽与另一株休眠芽相同，延至 6 秒并返 6",151,191,0xff94e3c4);
            line(g,total>=10?"已掌握十招 · 每次嫁接命中再返 2":"掌握十招后，每次嫁接命中再返 2",151,206,0xffffdf94);
            line(g,total==25?"百花归根 · 嫁接自然超时返 9":"集齐 25 招 · 嫁接自然超时返 9",151,218,0xffb7cde0);
            super.render(g,mx,my,dt);return;
        }
        if(page>=0){line(g,page==2?"钩索豆荚 · 绑定扎根键对地部署":"点击配方自动选择背包亲本",151,9,0xffedce8a);super.render(g,mx,my,dt);return;}
        fit(g,d.getInt("Fluid")+" mB · "+d.getInt("Count")+" 株",164,9,114);
        for(int i=0;i<2;i++){
            int cx=76+150*i;line(g,i==0?"主株":"供体",cx,29,0xff94e3c4);
            line(g,s(i==0?"L":"R"),cx,44,0xfffaf2d6);line(g,s(i==0?"A":"B"),cx,57,0xffa3cedf);
        }
        line(g,s("Out"),151,99,0xffffdf94);fit(g,s("Rate"),151,136,283);
        line(g,s("Bill"),151,150,0xfff2e1c2);fit(g,s("Cost"),151,163,284);
        fit(g,s("Note"),151,176,284);
        if(d.getInt("ModeID")>=2)line(g,d.getInt("ModeID")==4?"只吞右侧供体 · 每种一次 · 每部位三株":"副手投喂 · 双芽 5 级换表达",151,194,0xff99b4b0);
        if(armed()){
            if(!in(mx,my))pressed=0;
            long elapsed=pressed==0?0:net.minecraft.Util.getMillis()-pressed;
            g.fill(x+201,y+206,x+296,y+223,0xff802833);
            g.fill(x+201,y+206,x+201+(int)Math.min(95,elapsed*95/2000),y+223,0xffda603d);
            line(g,"长按 2 秒吞食",249,211,0xffffffff);
            if(elapsed>=2000){pressed=0;BloomBreed.send(d.getLong("Token"),8);}
        }

        super.render(g,mx,my,dt);
        int k=d.getInt("Kind");
        if(my>=y+93&&my<y+113&&k>=20)g.renderTooltip(font,Component.literal(skills[k-20]),mx,my);
        if(d.getInt("ModeID")<2&&my>=y+114&&my<y+132&&mx<x+195){
            int i=java.util.Arrays.asList(genes).indexOf(s(mx<x+100?"Primary":"Secondary"));
            if(i>=0)g.renderTooltip(font,Component.literal(effects[i]),mx,my);
        }
    }
}
