package com.tnc.tnc.adventure.client;

import com.tnc.tnc.adventure.*;
import com.tnc.tnc.adventure.AdventurePackets.Action;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

public final class BankScreen extends Screen {
    private static final ResourceLocation ART=ResourceLocation.parse("tnc:textures/gui/counter/services.png");
    private static final int GOLD=0xffffd580, IVORY=0xffffedca, MINT=0xff98e6ca;
    private CompoundTag data;
    private int page,left,top,w,h,ticks;
    private EditBox amount;
    private String typed="100", notice="", confirmation="", confirmId="";
    private Action confirmAction, pending;
    private long start=-2000, previous, sent;
    private boolean payout;

    public BankScreen(CompoundTag data){
        super(Component.literal("归航银行 · 米洛"));
        this.data=data;
    }

    private AdventureProfile profile(){return AdventureSavedData.readProfile(data);}
    private long display(AdventureProfile p){return page==0?p.bank.savings:p.coins();}

    public void update(CompoundTag next){
        boolean beforeBroker=data.getBoolean("AtBroker");
        var before=profile();
        data=next;
        var after=profile();
        String response=next.getString("Message");
        if(display(before)!=display(after)){
            previous=display(before);
            start=Util.getMillis();
            payout=(pending==Action.BANK_TAKE && after.bank.savings<before.bank.savings && after.coins()>before.coins())
                || (pending==Action.BANK_WITHDRAW && after.coins()==before.coins()-100);
            if(minecraft.player!=null && pending!=null)
                minecraft.player.playSound(payout?SoundEvents.EXPERIENCE_ORB_PICKUP:SoundEvents.NOTE_BLOCK_PLING.value(),.45f,1.25f);
        }
        if(!response.isEmpty()){
            notice=response;
            confirmation="";
            pending=null;
        }
        if(!response.isEmpty() || before.bank.loan.active()!=after.bank.loan.active()
            || before.bank.arrears()!=after.bank.arrears() || before.level()!=after.level()
            || before.bank.loan.clearAmount(before.bank.onlineTicks)!=after.bank.loan.clearAmount(after.bank.onlineTicks)
            || before.registered()!=after.registered() || beforeBroker!=next.getBoolean("AtBroker")) rebuildWidgets();
    }


    private void send(Action action,String id){
        if(pending!=null)return;
        pending=action;
        sent=Util.getMillis();
        notice="正在核账…";
        AdventurePackets.send(action,id);
    }

    private void key(String label,int x,int y,int width,int height,boolean enabled,boolean lit,Runnable press){
        var key=new AbstractButton(left+x,top+y,width,height,Component.literal(label)){
            @Override public void onPress(){if(pending==null || label.equals("离开"))press.run();}
            @Override protected void updateWidgetNarration(NarrationElementOutput out){defaultButtonNarrationText(out);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float pt){
                int a=getX(),b=getY(),r=a+getWidth(),bottom=b+getHeight();
                boolean hot=active&&isHoveredOrFocused();
                g.fill(a,b+2,r,bottom+2,0xff090f10);
                g.fillGradient(a,b,r,bottom,hot?IVORY:lit?GOLD:0xff987955,0xff55371d);
                g.fillGradient(a+1,b+1,r-1,bottom-1,hot?0xff946632:lit?0xff376559:0xff364345,0xff121e21);
                if(label.equals("购买住宅")){
                    g.blit(ART,a+3,b+3,30,30,512f,0f,128,128,768,128);
                    g.drawString(font,label,a+35,b+7,IVORY,false);
                    g.drawString(font,"住宅目录 ›",a+35,b+20,MINT,false);
                }else g.drawCenteredString(font,label,(a+r)/2,(b+bottom-8)/2,lit?GOLD:active?IVORY:0xff99928a);
            }
        };
        key.active=enabled;
        addRenderableWidget(key);
    }

    @Override protected void init(){
        if(amount!=null)typed=amount.getValue();
        amount=null;
        w=Math.min(434,width-12);h=Math.min(244,height-10);
        left=(width-w)/2;top=(height-h)/2;
        boolean bank=data.getBoolean("AtBroker");
        var p=profile();
        key("离开",w-49,12,34,16,true,false,this::onClose);
        if(!confirmation.isEmpty()){
            key("确认办理",16,h-54,82,20,bank,true,()->send(confirmAction,confirmId));
            key("返回",106,h-54,53,20,true,false,()->{confirmation="";rebuildWidgets();});
            return;
        }
        key("购买住宅",w-105,36,90,36,true,false,()->minecraft.setScreen(new PropertyScreen(data)));
        int step=(w-26)/3;
        for(int i=0;i<3;i++){
            int n=i;
            key(new String[]{"存钱","取钱","借钱"}[i],15+i*step,82,step-4,19,page!=i,page==i,()->{
                page=n;start=-2000;notice="";rebuildWidgets();
            });
        }
        if(page==2){
            if(p.bank.loan.active()){
                long sum=p.bank.loan.clearAmount(p.bank.onlineTicks);
                key("提前结清  "+sum+" 铜",15,111,w-30,20,bank,true,()->{
                    confirmAction=Action.BANK_CLEAR;confirmId="loan";
                    confirmation="结清借款需 "+sum+" 铜，未来费用免除。";
                    rebuildWidgets();
                });
            }else for(int i=0;i<3;i++){
                int v=new int[]{200,500,1000}[i],level=new int[]{5,10,20}[i],parts=new int[]{4,5,10}[i];
                key(v+"铜 Lv."+level,15+i*step,111,step-4,20,bank&&p.registered()&&p.level()>=level&&!p.bank.arrears(),false,()->{
                    confirmAction=Action.BANK_BORROW;confirmId=""+v;
                    confirmation="借入 "+v+" 铜，共还 "+v*11/10+" 铜。每游玩 40 分钟自动还 "+v*11/10/parts+" 铜，共 "+parts+" 次。钱袋优先，存款补足。离线不催款。";
                    rebuildWidgets();
                });
            }
            return;
        }
        amount=new EditBox(font,left+22,top+117,w-211,13,Component.literal("铜币金额"));
        amount.setBordered(false);amount.setTextColor(GOLD);amount.setMaxLength(10);
        amount.setFilter(v->v.matches("[0-9]*"));amount.setValue(typed);addRenderableWidget(amount);
        key("−100",w-162,110,38,20,true,false,()->adjust(-100));
        key("+100",w-120,110,38,20,true,false,()->adjust(100));
        key(page==0?"存入":"取出",w-78,110,63,20,bank,true,()->send(page==0?Action.BANK_SAVE:Action.BANK_TAKE,amount.getValue()));
        int unit=(w-131)/3;
        for(int i=0;i<3;i++){
            int n=i;
            key(new String[]{"1 银","5 银","全部"}[i],15+i*unit,140,unit-4,17,true,false,()->
                amount.setValue(n==0?"100":n==1?"500":Long.toString(page==0?profile().coins():profile().bank.savings)));
        }
        key(page==0?"实体币转钱袋":"兑 1 枚银币",w-116,140,101,17,bank,false,
            ()->send(page==0?Action.BANK_DEPOSIT:Action.BANK_WITHDRAW,page==0?"":"silver"));
    }

    private void adjust(int step){
        long current=amount.getValue().isEmpty()?0:Long.parseLong(amount.getValue());
        amount.setValue(""+Math.max(0,Math.min(AdventureRules.MAX_COINS,current+step)));
    }

    private void drums(GuiGraphics g,long value,long elapsed){
        int pitch=Math.min(23,(w-132)/10),y=top+40;
        int x=left+17;
        g.fill(x-3,y-3,x+10*pitch+2,y+32,0xff080d10);
        for(int i=9;i>=0;i--,value/=10){
            int a=x+i*pitch,mid=a+pitch/2;
            int digit=(int)(value%10);
            double t=Math.max(0,Math.min(1,(elapsed-i*30)/420.0));
            int old=(int)(previous/(long)Math.pow(10,9-i)%10);
            double reel=digit+(old==digit?0:(old-digit-10)*Math.pow(1-t,3));
            int base=(int)Math.floor(reel);
            g.fillGradient(a,y,a+pitch-1,y+14,0xff14191c,0xff554631);
            g.fillGradient(a,y+14,a+pitch-1,y+29,0xff3b3024,0xff111417);
            g.enableScissor(a,y+1,a+pitch-1,y+28);
            for(int j=0;j<2;j++){
                g.pose().pushPose();
                g.pose().translate(mid,y+6+(base+j-reel)*28,0);
                g.pose().scale(1.95f,1.95f,1);
                g.drawCenteredString(font,""+Math.floorMod(base+j,10),0,0,GOLD);
                g.pose().popPose();
            }
            g.disableScissor();
            g.fill(a,y+14,a+pitch-1,y+15,0x49281408);
        }
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        var p=profile();var b=p.bank;
        long elapsed=Util.getMillis()-start;
        int x=left+15,y=top;
        CounterStyle.frame(g,left,top,w,h);
        g.fillGradient(left+11,y+10,left+w-11,y+76,0xff29403c,0xff101b20);
        g.drawString(font,page==0?"存款 · 铜":"钱袋 · 铜",x,y+16,GOLD,false);
        String other=page==0?"钱袋 "+p.coins():"存款 "+b.savings;
        g.drawString(font,other,x+65,y+16,MINT,false);
        g.drawString(font,"归航银行",left+w-102,y+16,IVORY,false);
        drums(g,display(p),elapsed);
        String hint;
        if(!confirmation.isEmpty()){
            hint=confirmation;
        }else if(page==2){
            hint=b.loan.active()?"尚欠 "+b.loan.remaining()+" 铜，每期 "+b.loan.nextAmount()+" 铜，"+(b.loan.overdue(b.onlineTicks)?"本期未付":"约 "+(b.loan.ticksUntilNext(b.onlineTicks)+1199)/1200+" 分钟后扣款。"):
                "协会登记后按等级借款，一次收取 10% 费用。欠付账单时暂停新借款。";
        }else{
            g.fill(x,y+110,left+w-167,y+131,0xff0c1517);
            g.renderOutline(x,y+110,w-182,21,amount.isFocused()?GOLD:0xff997744);
            g.drawString(font,"铜",left+w-182,y+117,GOLD,false);
            hint=page==0?"现实日息 "+data.getInt("BankInterestPercent")+"%，离线计息。上限 1 万铜，借款本金除外。":"取款免手续费，转入钱袋。兑银币从钱袋扣 100 铜。";
            int slot=left+w-66;
            g.fillGradient(slot-43,y+164,slot+43,y+173,0xff03080b,0xff67452b);
            g.renderOutline(slot-43,y+164,86,9,0xffac864e);
            if(payout && elapsed<980){
                for(int i=0;i<5;i++){
                    double t=(elapsed-i*95)/500.;
                    if(t<0||t>1)continue;
                    int a=slot+13*(i-2),c=y+168+(int)(15*t*t);
                    g.fill(a-4,c-3,a+5,c+4,0xff9a561a);
                    g.fill(a-3,c-4,a+4,c+3,GOLD);
                    g.fill(a-1,c-2,a+2,c+2,0xffb97120);
                }
            }
            String income="日息约 "+b.interestPrincipal()*data.getInt("BankInterestPercent")/100+" 铜   ·   日薪 "+(p.registered()?data.getInt("BankWage"):0)+" 铜";
            g.drawString(font,income,x,y+165,MINT,false);
        }
        int line=y+(!confirmation.isEmpty()?89:page==2?145:183);
        for(var s:font.split(Component.literal(hint),w-30)){
            if(line>y+h-35)break;
            g.drawString(font,s,x,line,IVORY,false);line+=12;
        }
        if(notice.isEmpty() && confirmation.isEmpty() && page<2)g.drawString(font,page==0?"米洛  ·  选择金额后，按存入确认":"米洛  ·  银币从右侧出币口送至背包",x,y+h-24,GOLD,false);
        if(!notice.isEmpty())g.drawString(font,font.plainSubstrByWidth(notice,w-32),x,y+h-24,GOLD,false);
        super.render(g,mx,my,partial);
        if(my>=y+h-30&&!notice.isEmpty())g.renderTooltip(font,font.split(Component.literal(notice),w-32),mx,my);
    }

    @Override public void tick(){
        if(amount!=null)amount.tick();
        if(pending!=null && Util.getMillis()-sent>8000){pending=null;notice="回执延迟，请核对余额后再操作。";}
        if(++ticks%20==0)AdventurePackets.send(Action.REQUEST,"");
    }
    @Override public boolean isPauseScreen(){return false;}
}
