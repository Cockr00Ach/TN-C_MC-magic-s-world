package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tnc.tnc.warrior.forge.BenchMenu;
import com.tnc.tnc.warrior.forge.BenchNetwork;
import com.tnc.tnc.warrior.forge.ForgeMaterial;
import com.tnc.tnc.warrior.forge.ForgeWeaponCatalog;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    private static final int PAPER = 0xffeee5d5, MUTED = 0xffb8b8aa, BRASS = 0xffedc579;
    private static final int ROW_COUNT = 3;
    private static final int INFO_X = 10, INFO_WIDTH = 146;
    private static final int ACTION_X = 162, ACTION_WIDTH = 70;
    private static final int MATERIAL_LABEL_Y = BenchMenu.MATERIAL_Y - 11;

    private enum View { LOADING, WORKERS, ORDERS, DESIGNS }
    private enum ButtonStyle { NEUTRAL, PRIMARY, ROW }

    private final WorkbenchButton[] rows = new WorkbenchButton[ROW_COUNT];
    private List<AbstractWidget> orderControls = List.of(), mounted = List.of();
    private WorkbenchButton choose, materialButton, minus, plus, submit, collect, cancel;
    private ForgeDesignScreen blueprints;
    private WorkbenchButton previous, next, refresh;
    private EditBox search, amount;
    private int quantity = 1;
    private int page, matchCount;
    private BenchMenu.Estimate estimate;
    private boolean picking;
    private View view;
    private ForgeMaterial material = ForgeMaterial.BASE;
    private ForgeWeaponCatalog.Entry design;
    private List<BenchNetwork.Worker> workers = List.of();
    private UUID priorBound;
    private String clippedHover;
    private long hoverStarted;
    private boolean overClippedText;

    public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 240;
        imageHeight = 232;
    }

    @SubscribeEvent public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(BenchNetwork.MENU, BenchScreen::new));
    }

    public static void update(BenchNetwork.State state) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof BenchMenu menu) menu.update(state);
    }

    private WorkbenchButton button(int x, int y, int width, int height, String title, ButtonStyle style, Runnable action) {
        return new WorkbenchButton(leftPos+x, topPos+y, width, height, title, style, action);
    }

    private EditBox input(int x, int y, int width, String label) {
        var box = new EditBox(font,leftPos+x,topPos+y+4,width,12,Component.literal(label));
        box.setBordered(false);
        box.setTextColor(PAPER);
        return box;
    }

    @Override protected void init() {
        super.init();
        blueprints=null;
        mounted = List.of();
        view = null;
        if (design == null) design = ForgeWeaponCatalog.ordered().stream().filter(ForgeDesignScreen::known).findFirst().orElse(null);

        choose = button(8,26,102,17,"选择图样",ButtonStyle.NEUTRAL,() -> {
            picking = true;
            resetPicker();
        });
        materialButton = button(114,26,56,17,"",ButtonStyle.NEUTRAL,() ->
                material = ForgeMaterial.values()[(material.ordinal()+1)%ForgeMaterial.values().length]);
        minus = button(174,26,16,17,"−",ButtonStyle.NEUTRAL,() -> setQuantity(quantity-1));
        plus = button(216,26,16,17,"+",ButtonStyle.NEUTRAL,() -> setQuantity(quantity+1));
        amount = input(198,26,14,"排单数量");
        amount.setMaxLength(2);
        amount.setFilter(value -> value.isEmpty() || value.matches("[0-9]{1,2}") && Integer.parseInt(value) <= 64);
        amount.setResponder(value -> quantity = value.isEmpty() ? 0 : Integer.parseInt(value));
        setQuantity(quantity);

        submit = button(ACTION_X,47,ACTION_WIDTH,16,"排单",ButtonStyle.PRIMARY,() ->
                menu.request(BenchNetwork.Kind.ORDER,null,design.id(),material,quantity));
        collect = button(ACTION_X,68,ACTION_WIDTH,16,"领取成品",ButtonStyle.NEUTRAL,() -> {
            var state = menu.state();
            if (state != null && state.readyOrder() != null)
                menu.request(BenchNetwork.Kind.CLAIM,state.readyOrder(),null,material);
        });
        cancel = button(ACTION_X,87,ACTION_WIDTH,15,"撤回待工单",ButtonStyle.NEUTRAL,() -> {
            var state = menu.state();
            if (state != null && state.cancelOrder() != null)
                menu.request(BenchNetwork.Kind.CANCEL,state.cancelOrder(),null,material);
        });
        help(cancel,"撤回最早尚未开工的一件");
        var unbind = button(196,5,36,15,"解绑",ButtonStyle.NEUTRAL,() ->
                menu.request(BenchNetwork.Kind.UNBIND,null,null,material));
        help(unbind,"领完订单并取空材料后可解绑");
        orderControls = List.of(choose,materialButton,minus,amount,plus,submit,collect,cancel,unbind);

        search = input(13,26,135,"搜索");
        search.setMaxLength(64);
        search.setResponder(value -> page = 0);
        previous = button(155,26,18,17,"‹",ButtonStyle.NEUTRAL,() -> page--);
        next = button(214,26,18,17,"›",ButtonStyle.NEUTRAL,() -> page++);
        refresh = button(196,5,36,15,"刷新",ButtonStyle.NEUTRAL,() ->
                menu.request(BenchNetwork.Kind.REFRESH,null,null,material));
        for (int i=0; i<ROW_COUNT; i++) {
            final int row = i;
            rows[i] = button(8,47+i*19,224,16,"",ButtonStyle.ROW,() -> select(row));
        }
        refreshLayout();
    }

    private static void help(AbstractWidget control, String text) {
        control.setTooltip(Tooltip.create(Component.literal(text)));
        control.setTooltipDelay(450);
    }

    private void setQuantity(int value) {
        amount.setValue(Integer.toString(Math.max(1,Math.min(64,value))));
    }

    private void resetPicker() {
        page = 0;
        search.setValue("");
    }

    private void mount(View nextView) {
        if (view == nextView) return;
        setFocused(null);
        mounted.forEach(this::removeWidget);
        view = nextView;
        // Some container overlays discover widgets from the screen. Register only controls on the current page.
        mounted = switch (view) {
            case LOADING, DESIGNS -> List.of();
            case ORDERS -> orderControls;
            case WORKERS -> List.of(search,previous,next,rows[0],rows[1],rows[2],refresh);
        };
        mounted.forEach(this::addRenderableWidget);
    }

    private void select(int row) {
        int index = page*ROW_COUNT+row;
        if (view == View.WORKERS && index < workers.size()) {
            menu.request(BenchNetwork.Kind.BIND,workers.get(index).id(),null,material);
        }
    }

    private static boolean includes(String text, String query) {
        return text.toLowerCase(Locale.ROOT).contains(query);
    }

    private String fit(String text, int width) {
        return font.width(text) <= width ? text : font.plainSubstrByWidth(text,width-font.width("…"))+"…";
    }

    private void refreshLayout() {
        var state = menu.state();
        if (state == null) {
            blueprints=null;
            mount(View.LOADING);
            return;
        }
        if (!Objects.equals(priorBound,state.bound())) {
            priorBound = state.bound();
            picking = state.bound()!=null;
            resetPicker();
        }
        mount(state.bound() == null ? View.WORKERS : picking ? View.DESIGNS : View.ORDERS);
        if (view==View.DESIGNS) {
            if (blueprints==null) {
                blueprints=new ForgeDesignScreen(design,material,entry->{
                    if(entry!=null)design=entry;
                    picking=false;
                    resetPicker();
                });
                blueprints.init(minecraft,width,height);
            }
            return;
        }
        blueprints=null;
        if (view == View.ORDERS) {
            choose.setMessage(Component.literal(design == null ? "无可用图样" : design.title().getString()+" ›"));
            choose.active = design != null;
            materialButton.setMessage(Component.literal(material.title+" ›"));
            submit.active = design != null && ForgeDesignScreen.known(design) && quantity >= 1 && quantity <= 64;
            submit.setMessage(Component.literal(quantity < 1 ? "输入数量" : "排单 "+quantity+" 件"));
            minus.active = quantity > 1;
            plus.active = quantity < 64;
            estimate = submit.active ? menu.estimate(design,material,quantity) : null;
            collect.active = state.readyOrder() != null;
            cancel.active = state.cancelOrder() != null;
            return;
        }

        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        workers = state.candidates().stream().filter(worker -> includes(worker.name().getString(),query)
                || includes(worker.id().toString(),query)).toList();
        matchCount = workers.size();
        page = Math.max(0,Math.min(page,pageCount()-1));
        previous.active = page > 0;
        next.active = page+1 < pageCount();
        for (int i=0; i<ROW_COUNT; i++) {
            int index = page*ROW_COUNT+i;
            rows[i].active = rows[i].visible = index < matchCount;
            if (rows[i].visible) {
                String label = workers.get(index).name().getString()+"  ·  "+workers.get(index).id().toString().substring(0,6);
                rows[i].setMessage(Component.literal(label));
            }
        }
    }

    private int pageCount() {
        return Math.max(1,(matchCount+ROW_COUNT-1)/ROW_COUNT);
    }

    @Override public boolean mouseScrolled(double x, double y, double scroll) {
        if (blueprints!=null) return blueprints.mouseScrolled(x,y,scroll);
        if (view == View.WORKERS && x >= leftPos+8 && x < leftPos+232
                && y >= topPos+26 && y < topPos+102 && scroll != 0) {
            page += scroll < 0 ? 1 : -1;
            refreshLayout();
            return true;
        }
        return super.mouseScrolled(x,y,scroll);
    }

    // Keep the server container open while the blueprint picker owns input.
    @Override public boolean mouseClicked(double x,double y,int button){
        if(blueprints==null)return super.mouseClicked(x,y,button);
        blueprints.mouseClicked(x,y,button);return true;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(blueprints==null)return super.mouseDragged(x,y,button,dx,dy);
        blueprints.mouseDragged(x,y,button,dx,dy);return true;
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        if(blueprints==null)return super.mouseReleased(x,y,button);
        blueprints.mouseReleased(x,y,button);return true;
    }
    @Override public boolean charTyped(char c,int mods){
        return blueprints!=null?blueprints.charTyped(c,mods):super.charTyped(c,mods);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if(blueprints!=null){blueprints.keyPressed(key,scan,mods);return true;}
        if (getFocused() instanceof EditBox field && key != InputConstants.KEY_ESCAPE && key != InputConstants.KEY_TAB) {
            field.keyPressed(key,scan,mods);
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        refreshLayout();
        if(blueprints!=null){blueprints.render(graphics,mouseX,mouseY,partial);return;}
        overClippedText = false;
        renderBackground(graphics);
        super.render(graphics,mouseX,mouseY,partial);
        if (!overClippedText) clippedHover = null;
        renderTooltip(graphics,mouseX,mouseY);
    }

    private void fill(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(leftPos+x,topPos+y,leftPos+x+width,topPos+y+height,color);
    }

    private void fieldBackground(GuiGraphics graphics, int x, int y, int width, EditBox field) {
        fill(graphics,x,y,width,17,0xff171c19);
        fill(graphics,x,y+16,width,1,field.isFocused() ? BRASS : 0xff555b50);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        fill(graphics,0,0,imageWidth,imageHeight,0xff101513);
        fill(graphics,1,1,imageWidth-2,imageHeight-2,0xff333b36);
        fill(graphics,4,4,imageWidth-8,101,0xff232b26);
        fill(graphics,4,6,2,13,BRASS);
        fill(graphics,8,22,224,1,0xff44493e);
        fill(graphics,8,104,224,1,0xff6b624d);
        if (view == View.ORDERS) {
            fieldBackground(graphics,193,26,20,amount);
            fill(graphics,8,65,148,1,0xff454b3f);
        } else if (view == View.WORKERS || view == View.DESIGNS) {
            fieldBackground(graphics,8,26,143,search);
        }
        for (var slot : menu.slots) {
            fill(graphics,slot.x-1,slot.y-1,18,18,0xff555b50);
            fill(graphics,slot.x,slot.y,16,16,0xff262c28);
        }
    }

    private String stockPreview() {
        return "可做 "+estimate.possible()+"/"+quantity+" 件"
                +(estimate.shortage().isEmpty() ? "" : " · 缺 "+estimate.shortage());
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        var state = menu.state();
        String heading = switch (view) {
            case LOADING -> "矮人工坊";
            case WORKERS -> "选择驻台工匠";
            case DESIGNS -> "选择兵器图样";
            case ORDERS -> "矮人工坊  ·  "+state.workerName().getString();
        };
        label(graphics,heading,10,9,179,BRASS,mouseX,mouseY);
        if (view == View.LOADING) {
            graphics.drawString(font,"正在读取工位…",10,53,MUTED,false);
        } else if (view == View.ORDERS) {
            drawOrders(graphics,state,mouseX,mouseY);
        } else {
            if (search.getValue().isEmpty() && !search.isFocused()) {
                String hint = view == View.DESIGNS ? "搜兵器名称、种类或 ID" : "搜索已雇工匠";
                graphics.drawString(font,hint,13,31,MUTED,false);
            }
            String counter = (page+1)+"/"+pageCount();
            graphics.drawString(font,counter,193-font.width(counter)/2,31,MUTED,false);
            if (matchCount == 0) graphics.drawString(font,view == View.WORKERS && search.getValue().isBlank()
                    ? "暂无可绑定工匠，先雇佣一名矮人" : "没有匹配的结果",10,53,PAPER,false);
        }
        graphics.drawString(font,"材料仓",BenchMenu.SLOT_X,MATERIAL_LABEL_Y,PAPER,false);
        if (state != null) label(graphics,state.feedback().getString(),74,MATERIAL_LABEL_Y,158,BRASS,mouseX,mouseY);
        graphics.drawString(font,"背包",BenchMenu.SLOT_X,BenchMenu.INVENTORY_Y-11,MUTED,false);
    }

    private void drawOrders(GuiGraphics graphics, BenchNetwork.State state, int mouseX, int mouseY) {
        if (estimate != null) {
            label(graphics,"每件  "+estimate.recipe(),INFO_X,47,INFO_WIDTH,PAPER,mouseX,mouseY);
            label(graphics,stockPreview(),INFO_X,57,INFO_WIDTH,estimate.shortage().isEmpty() ? MUTED : BRASS,mouseX,mouseY);
        }
        String product = state.product().getString();
        boolean waitingForMaterials = state.condition().startsWith("待料");
        String status = state.condition()+(product.isEmpty() ? "" : "  ·  "+product);
        label(graphics,status,INFO_X,71,INFO_WIDTH,waitingForMaterials ? BRASS : PAPER,mouseX,mouseY);

        int progress = Math.min(60,Math.max(0,state.seconds()));
        graphics.fill(INFO_X,83,INFO_X+INFO_WIDTH,86,0xff404b41);
        if (progress > 0) graphics.fill(INFO_X,83,INFO_X+INFO_WIDTH*progress/60,86,BRASS);
        String totals = "排队 "+state.waiting()+"  ·  待领 "+state.ready();
        label(graphics,totals,INFO_X,91,108,MUTED,mouseX,mouseY);
        if (!product.isEmpty()) {
            String percent = (100*progress/60)+"%";
            graphics.drawString(font,percent,INFO_X+INFO_WIDTH-font.width(percent),91,MUTED,false);
        }
    }

    private void label(GuiGraphics graphics, String text, int x, int y, int width, int color, int mouseX, int mouseY) {
        graphics.drawString(font,fit(text,width),x,y,color,false);
        showClippedText(text,width,leftPos+x,topPos+y,font.lineHeight,mouseX,mouseY);
    }

    private void showClippedText(String text, int width, int x, int y, int height, int mouseX, int mouseY) {
        if (mouseX < x || mouseX >= x+width || mouseY < y || mouseY >= y+height || font.width(text) <= width
                || !menu.getCarried().isEmpty()) return;
        overClippedText = true;
        long now = Util.getMillis();
        if (!text.equals(clippedHover)) {
            clippedHover = text;
            hoverStarted = now;
        }
        if (now-hoverStarted >= 450) setTooltipForNextRenderPass(font.split(Component.literal(text),176));
    }

    private final class WorkbenchButton extends AbstractButton {
        private final ButtonStyle style;
        private final Runnable action;

        private WorkbenchButton(int x, int y, int width, int height, String title, ButtonStyle style, Runnable action) {
            super(x,y,width,height,Component.literal(title));
            this.style = style;
            this.action = action;
        }

        @Override public void onPress() { action.run(); }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            boolean highlighted = active && isHoveredOrFocused();
            boolean primary = active && style == ButtonStyle.PRIMARY;
            int surface = !active ? 0xff2e352f : primary ? (highlighted ? 0xffffd98e : BRASS)
                    : highlighted ? 0xff48564b : 0xff36423a;
            int edge = primary ? 0xff9b713a : highlighted ? BRASS : 0xff4e584b;
            int textColor = !active ? 0xffa1a597 : primary ? 0xff2c2217 : PAPER;
            int x = getX(), y = getY(), width = getWidth(), height = getHeight();
            graphics.fill(x,y,x+width,y+height,surface);
            if (active) graphics.fill(x,y+height-1,x+width,y+height,edge);
            if (isFocused() && active) graphics.renderOutline(x,y,width,height,edge);

            String full = getMessage().getString();
            String caption = fit(full,width-8);
            int textX = style == ButtonStyle.ROW ? x+6 : x+(width-font.width(caption))/2;
            graphics.drawString(font,caption,textX,y+(height-font.lineHeight)/2,textColor,false);
            showClippedText(full,width-8,x+4,y,height,mouseX,mouseY);
        }
    }
}
