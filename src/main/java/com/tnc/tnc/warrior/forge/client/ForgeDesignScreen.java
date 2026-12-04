package com.tnc.tnc.warrior.forge.client;

import com.tnc.tnc.warrior.forge.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The catalog is local to this modpack; the selected registry ID is checked at the hearth. */
public final class ForgeDesignScreen extends Screen {
    private final BlockPos hearth;
    private final ResourceLocation current;
    private final List<Button> rows = new ArrayList<>();
    private final List<net.minecraft.world.item.ItemStack> icons = new ArrayList<>();
    private List<ForgeWeaponCatalog.Entry> filtered = List.of();
    private List<ForgeWeaponCatalog.Group> groups;
    private EditBox search;
    private Button groupButton, back, next;
    private int groupIndex, page, left, panelWidth, top;

    private ForgeDesignScreen(BlockPos hearth, ResourceLocation current) {
        super(Component.literal("选择要锻造的兵器"));
        this.hearth = hearth;
        this.current = current;
    }
    public static void open(BlockPos hearth, ResourceLocation current) {
        Minecraft.getInstance().setScreen(new ForgeDesignScreen(hearth,current));
    }
    @Override protected void init() {
        rows.clear();
        var catalog = ForgeWeaponCatalog.ordered();
        groups = catalog.stream().map(ForgeWeaponCatalog.Entry::group).distinct().toList();
        panelWidth = Math.min(334,width-16);
        int count = Math.max(1,Math.min(8,(height-100)/22));
        top = Math.max(5,(height-(count*22+88))/2);
        left = (width-panelWidth)/2;
        search = addRenderableWidget(new EditBox(font,left,top+19,panelWidth-90,20,Component.literal("搜索兵器")));
        search.setMaxLength(64);
        search.setHint(Component.literal("输入名称或物品 ID"));
        groupButton = addRenderableWidget(Button.builder(Component.empty(),button -> {
            groupIndex=(groupIndex+1)%(groups.size()+1);
            refresh();
        }).bounds(left+panelWidth-86,top+18,86,22).build());
        for (int i=0;i<count;i++) {
            final int slot=i;
            rows.add(addRenderableWidget(Button.builder(Component.empty(),button -> {
                var e=filtered.get(page*rows.size()+slot);
                ForgeNamingNetwork.CHANNEL.sendToServer(new ForgeDesignNetwork.Select(hearth,e.id()));
                onClose();
            }).bounds(left+21,top+45+i*22,panelWidth-21,20).build()));
        }
        int footer=top+49+22*count;
        back=addRenderableWidget(Button.builder(Component.literal("上一页"),b -> turn(-1)).bounds(left,footer,62,20).build());
        next=addRenderableWidget(Button.builder(Component.literal("下一页"),b -> turn(1)).bounds(left+panelWidth-62,footer,62,20).build());
        search.setResponder(value -> refresh());
        setInitialFocus(search);
        refresh();
    }
    private void refresh() {
        var group=groupIndex==0 ? null : groups.get(groupIndex-1);
        String query=search.getValue().strip().toLowerCase(Locale.ROOT);
        filtered=ForgeWeaponCatalog.ordered().stream().filter(e -> group==null || e.group()==group)
                .filter(e -> query.isEmpty() || e.id().toString().contains(query)
                        || e.title().getString().toLowerCase(Locale.ROOT).contains(query)).toList();
        groupButton.setMessage(Component.literal(group==null?"全部类别 ▸":group.title+" ▸"));
        page=0;
        drawPage();
    }
    private void turn(int delta) {
        page=Math.max(0,Math.min(page+delta,pages()-1));
        drawPage();
    }
    private int pages() { return Math.max(1,(filtered.size()+rows.size()-1)/rows.size()); }
    private void drawPage() {
        icons.clear();
        for (int i=0;i<rows.size();i++) {
            var row=rows.get(i);
            int index=page*rows.size()+i;
            row.visible=index<filtered.size();
            if (row.visible) {
                var e=filtered.get(index);
                icons.add(e.newStack());
                String label=(current.equals(e.id())?"✓ ":"")+e.title().getString();
                row.setMessage(Component.literal(font.plainSubstrByWidth(label,panelWidth-34)));
                row.setTooltip(Tooltip.create(Component.literal(e.id()+" · 铁料 ×"+e.pattern().iron)));
            }
        }
        back.active=page>0;
        next.active=page+1<pages();
    }
    @Override public boolean mouseScrolled(double x,double y,double delta) {
        if (delta!=0) turn(delta>0?-1:1);
        return true;
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        renderBackground(g);
        g.drawString(font,title,left,top+2,0xffe5c780,false);
        for (int i=0;i<icons.size();i++)
            g.renderItem(icons.get(i),left+1,top+47+i*22);
        if (filtered.isEmpty()) g.drawCenteredString(font,"没有匹配的兵器",width/2,top+50,0xffbeb4a5);
        g.drawCenteredString(font,filtered.size()+" 件   "+(page+1)+" / "+pages(),
                width/2,top+55+22*rows.size(),0xffdfd7c6);
        super.render(g,mouseX,mouseY,partial);
    }
    @Override public boolean isPauseScreen() { return false; }
}
