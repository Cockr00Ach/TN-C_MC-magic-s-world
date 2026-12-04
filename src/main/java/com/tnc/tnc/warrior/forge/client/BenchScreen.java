package com.tnc.tnc.warrior.forge.client;

import com.tnc.tnc.warrior.forge.BenchMenu;
import com.tnc.tnc.warrior.forge.BenchNetwork;
import com.tnc.tnc.warrior.forge.ForgeMaterial;
import com.tnc.tnc.warrior.forge.ForgeWeaponCatalog;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    private static final int PAPER = 0xffe7decd, MUTED = 0xffb7b5a7, BRASS = 0xffedc579;
    private static final int ROWS = 3;
    private final List<Button> main = new ArrayList<>(), list = new ArrayList<>();
    private final Button[] rows = new Button[ROWS];
    private Button choose, materialButton, submit, collect, cancel, unbind, back, prev, next, refresh;
    private EditBox search, amount;
    private int quantity=1;
    private BenchMenu.Estimate estimate;
    private boolean picking;
    private int page;
    private ForgeMaterial material = ForgeMaterial.BASE;
    private ForgeWeaponCatalog.Entry design;
    private List<ForgeWeaponCatalog.Entry> matches = List.of();
    private List<BenchNetwork.Worker> workers = List.of();
    private UUID priorBound;

    public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 240;
        imageHeight = 232;
    }

    @SubscribeEvent public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(()->MenuScreens.register(BenchNetwork.MENU,BenchScreen::new));
    }

    public static void update(BenchNetwork.State state) {
        var p = Minecraft.getInstance().player;
        if (p != null && p.containerMenu instanceof BenchMenu view) view.update(state);
    }

    private Button button(int x, int y, int w, int h, String label, Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.literal(label),action)
                .bounds(leftPos+x,topPos+y,w,h).build());
    }

    @Override protected void init() {
        super.init();
        main.clear();
        list.clear();
        if (design == null) design = ForgeWeaponCatalog.ordered().stream().findFirst().orElse(null);
        choose = button(8,23,104,18,"选择图样",b->{picking=true; resetList();});
        materialButton = button(114,23,58,18,"",b->material=ForgeMaterial.values()[(material.ordinal()+1)%ForgeMaterial.values().length]);
        var minus=button(175,23,16,18,"−",b->setQuantity(quantity-1));
        var plus=button(216,23,16,18,"+",b->setQuantity(quantity+1));
        amount=addRenderableWidget(new EditBox(font,leftPos+193,topPos+26,21,13,Component.literal("排单数量")));
        amount.setMaxLength(2);
        amount.setFilter(v->v.isEmpty() || v.matches("[0-9]{1,2}") && Integer.parseInt(v)<=64);
        amount.setResponder(v->quantity=v.isEmpty()?0:Integer.parseInt(v));
        setQuantity(quantity);
        submit = button(165,45,67,17,"排单",b->menu.request(BenchNetwork.Kind.ORDER,null,design.id(),material,quantity));
        collect = button(165,65,67,17,"领取成品",b->{var state=menu.state(); if(state!=null && state.readyOrder()!=null)
            menu.request(BenchNetwork.Kind.CLAIM,state.readyOrder(),null,material);});
        cancel=button(165,85,67,15,"撤回待工单",b->{var state=menu.state(); if (state!=null && state.cancelOrder()!=null)
            menu.request(BenchNetwork.Kind.CANCEL,state.cancelOrder(),null,material);});
        cancel.setTooltip(Tooltip.create(Component.literal("撤回最早尚未开工的一件")));
        unbind = button(197,4,35,15,"解绑",b->menu.request(BenchNetwork.Kind.UNBIND,null,null,material));
        unbind.setTooltip(Tooltip.create(Component.literal("领完订单并取空材料后可解绑")));
        main.addAll(List.of(choose,materialButton,minus,plus,submit,collect,cancel,unbind));
        search = addRenderableWidget(new EditBox(font,leftPos+10,topPos+25,137,14,Component.literal("搜索")));
        search.setMaxLength(64);
        search.setResponder(value->page=0);
        prev = button(152,22,23,19,"‹",b->page=Math.max(0,page-1));
        next = button(209,22,23,19,"›",b->page++);
        back = button(194,4,38,15,"返回",b->{picking=false; resetList();});
        refresh = button(194,4,38,15,"刷新",b->menu.request(BenchNetwork.Kind.REFRESH,null,null,material));
        list.addAll(List.of(prev,next,back,refresh));
        for (int i=0; i<ROWS; i++) {
            final int line=i;
            rows[i]=button(8,44+i*18,224,17,"",b->select(line));
            list.add(rows[i]);
        }
    }

    private void setQuantity(int value) { amount.setValue(Integer.toString(Math.max(1,Math.min(64,value)))); }

    private void resetList() {
        page=0;
        search.setValue("");
        search.setFocused(false);
        setFocused(null);
    }

    private void select(int row) {
        int index=page*ROWS+row;
        if (picking && index<matches.size()) {
            design=matches.get(index);
            picking=false;
            resetList();
        } else if (menu.state()!=null && menu.state().bound()==null && index<workers.size()) {
            menu.request(BenchNetwork.Kind.BIND,workers.get(index).id(),null,material);
        }
    }

    private static boolean includes(String text, String query) {
        return text.toLowerCase(Locale.ROOT).contains(query);
    }

    private String fit(String text, int width) {
        return font.width(text)<=width ? text : font.plainSubstrByWidth(text,width-font.width("…"))+"…";
    }

    private void refreshLayout() {
        var state=menu.state();
        boolean bound=state!=null && state.bound()!=null;
        if (state!=null && !java.util.Objects.equals(priorBound,state.bound())) {
            picking=false; priorBound=state.bound(); resetList();
        }
        boolean selecting=state!=null && (!bound || picking);
        main.forEach(b->b.visible=bound && !picking);
        list.forEach(b->b.visible=selecting);
        search.visible=selecting;
        amount.visible=bound && !picking;
        back.visible=selecting && bound;
        refresh.visible=selecting && !bound;
        if (bound && !picking) {
            choose.setMessage(Component.literal(design==null?"无可用图样":fit("图样  "+design.title().getString(),97)));
            choose.active=design!=null;
            materialButton.setMessage(Component.literal(material.title+" ›"));
            submit.active=design!=null && quantity>=1 && quantity<=64;
            submit.setMessage(Component.literal(quantity<1?"输入数量":"排 "+quantity+" 件"));
            estimate=design==null || quantity<1?null:menu.estimate(design,material,quantity);
            cancel.active=state.cancelOrder()!=null;
            collect.active=state.readyOrder()!=null;
            return;
        }
        if (!selecting) return;
        String query=search.getValue().strip().toLowerCase(Locale.ROOT);
        search.setHint(Component.literal(bound?"搜兵器名称、种类或 ID":"搜索已雇工匠"));
        if (bound) matches=ForgeWeaponCatalog.ordered().stream()
                .filter(e->includes(e.title().getString(),query)||includes(e.id().toString(),query)||includes(e.group().title,query)).toList();
        else workers=state.candidates().stream().filter(w->includes(w.name().getString(),query)||includes(w.id().toString(),query)).toList();
        int count=bound?matches.size():workers.size();
        page=Math.max(0,Math.min(page,Math.max(0,(count-1)/ROWS)));
        prev.active=page>0;
        next.active=(page+1)*ROWS<count;
        for (int i=0;i<ROWS;i++) {
            int index=page*ROWS+i;
            rows[i].visible=index<count;
            if (index<count) {
                String name=bound?matches.get(index).title().getString()+"  ·  "+matches.get(index).group().title
                        :workers.get(index).name().getString()+"  ·  "+workers.get(index).id().toString().substring(0,6);
                rows[i].setMessage(Component.literal(fit(name,214)));
            }
        }
    }

    @Override public boolean mouseScrolled(double x, double y, double scroll) {
        if (search.visible && x>=leftPos && x<leftPos+imageWidth && y>=topPos+22 && y<topPos+100 && scroll!=0) {
            page+=scroll<0?1:-1;
            refreshLayout();
            return true;
        }
        return super.mouseScrolled(x,y,scroll);
    }

    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (search.visible && search.isFocused() && key!=256) {
            search.keyPressed(key,scan,mods);
            return true;
        }
        if (amount.visible && amount.isFocused() && key!=256) {
            amount.keyPressed(key,scan,mods);
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        refreshLayout();
        renderBackground(g);
        super.render(g,mouseX,mouseY,partial);
        renderTooltip(g,mouseX,mouseY);
        var state=menu.state();
        int x=mouseX-leftPos, y=mouseY-topPos;
        if (state!=null && x>=74 && x<imageWidth && y>=106 && y<119 && !state.feedback().getString().isEmpty()) {
            g.renderTooltip(font,state.feedback(),mouseX,mouseY);
        } else if (state!=null && state.bound()!=null && !picking && x>=8 && x<160 && y>=43 && y<66 && estimate!=null) {
            g.renderTooltip(font,Component.literal(y<55?"每件用料  "+estimate.recipe():stockPreview()),mouseX,mouseY);
        } else if (state!=null && state.bound()!=null && !picking && x>=8 && x<160 && y>=65 && y<87) {
            g.renderTooltip(font,Component.literal(state.condition()+"  ").append(state.product()),mouseX,mouseY);
        }
    }

    private void well(GuiGraphics g,int x,int y) {
        g.fill(x-1,y-1,x+17,y+17,0xff555950);
        g.fill(x,y,x+16,y+16,0xff272c29);
    }

    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY) {
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xff101514);
        g.fill(x+1,y+1,x+imageWidth-1,y+imageHeight-1,0xff343a36);
        g.fill(x+3,y+3,x+imageWidth-3,y+102,0xff202623);
        g.fill(x+3,y+3,x+5,y+18,BRASS);
        g.fill(x+7,y+103,x+imageWidth-7,y+104,0xff766448);
        for (var slot:menu.slots) well(g,x+slot.x,y+slot.y);
    }

    private String stockPreview() {
        return "可做 "+estimate.possible()+"/"+quantity+" 件"+(estimate.shortage().isEmpty()?"":" · 缺 "+estimate.shortage());
    }

    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY) {
        var state=menu.state();
        String heading = state==null?"矮人工坊":state.bound()==null?"选择驻台工匠"
                :picking?"选择兵器图样":"矮人工坊  ·  "+state.workerName().getString();
        g.drawString(font,fit(heading,180),10,8,BRASS,false);
        if (state==null) g.drawString(font,"正在读取工位…",10,48,MUTED,false);
        else if (!search.visible) {
            if (estimate!=null) {
                g.drawString(font,fit("每件  "+estimate.recipe(),151),10,45,PAPER,false);
                g.drawString(font,fit(stockPreview(),151),10,56,estimate.shortage().isEmpty()?MUTED:BRASS,false);
            }
            g.drawString(font,fit(state.condition()+"  "+state.product().getString(),148),10,69,PAPER,false);
            int t=Math.min(60,Math.max(0,state.seconds()));
            g.fill(10,82,156,85,0xff485048);
            if (t>0) g.fill(10,82,10+146*t/60,85,BRASS);
            g.drawString(font,"排队 "+state.waiting()+"   待领 "+state.ready()
                    +(state.product().getString().isEmpty()?"":"   进度 "+(100*t/60)+"%"),10,90,MUTED,false);
        } else {
            int count=picking?matches.size():workers.size();
            g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(count+ROWS-1)/ROWS),192,28,MUTED);
            if(count==0) g.drawString(font,state.bound()==null && search.getValue().isBlank()
                    ?"暂无可绑定工匠，先雇佣一名矮人":"没有匹配的结果",10,53,PAPER,false);
        }
        g.drawString(font,"材料仓",BenchMenu.SLOT_X,109,PAPER,false);
        if (state!=null && !state.feedback().getString().isEmpty()) {
            String message=state.feedback().getString();
            g.drawString(font,fit(message,159),74,109,BRASS,false);
        }
        g.drawString(font,"背包",BenchMenu.SLOT_X,142,MUTED,false);
    }
}
