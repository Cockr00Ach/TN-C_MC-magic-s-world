package com.tnc.tnc.journey.client;
import com.tnc.tnc.journey.*;
import com.tnc.tnc.client.ui.ArcaneGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import java.util.*;
public final class JourneyScreen extends Screen {
    private CompoundTag state;private final List<Choice> choices=new ArrayList<>();private int page;private String name;private net.minecraft.client.gui.components.EditBox nameBox;private double scale,left,top;private int canvasHeight=360;
    private Screen previousBoardScreen;
    private int storyScroll, boardTicks;
    private String boardMessage="";
    private long boardMessageUntil;
    private String boardFilter = "all", selectedCommission = "";
    private String nameStatus="";private long nameSentAt;private final int[] affinities=com.tnc.tnc.journey.JourneyProfileRules.defaults();private int talent=com.tnc.tnc.journey.JourneyProfileRules.defaultTalent();
    private record Choice(int x,int y,int w,int h,String label,String action,String id){boolean hit(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}}
    public JourneyScreen(CompoundTag t){super(Component.literal("RouchNao · 旅途与归处"));state=t.copy();name=t.getString("Name");}
    public static void open(CompoundTag t){
        if(t.getString("Page").equals("board_message")){
            var current=Minecraft.getInstance().screen;
            if(current instanceof JourneyScreen screen&&screen.state.getString("Page").equals("board")
                    &&screen.state.getLong("Token")==t.getLong("Token")){
                screen.boardMessage=t.getString("Message");
                screen.boardMessageUntil=net.minecraft.Util.getMillis()+5500;
            }
            return;
        }
        if(t.getString("Page").equals("board_refresh")){
            var current=Minecraft.getInstance().screen;
            if(current instanceof JourneyScreen screen&&screen.state.getString("Page").equals("board")
                    &&screen.state.getLong("Token")==t.getLong("Token")){
                screen.state=t.copy();
                screen.state.putString("Page","board");
            }
            return;
        }
        if(t.getString("Page").equals("commission_route")){
            var dimension=net.minecraft.resources.ResourceLocation.tryParse(t.getString("Dimension"));
            var position=t.contains("Pos",4)?net.minecraft.world.phys.Vec3.atCenterOf(net.minecraft.core.BlockPos.of(t.getLong("Pos"))):null;
            com.tnc.tnc.client.QuestMarkerTarget.commissionWaypoint(dimension,position,t.getString("Label"));
            return;
        }
        if(t.getString("Page").equals("name_result")){var mc=Minecraft.getInstance();if(mc.screen instanceof JourneyScreen screen&&screen.state.getString("Page").equals("profile")&&screen.state.getLong("Token")==t.getLong("Token")){screen.nameSentAt=0;if(t.getBoolean("Success")){JourneyClient.confirmedName();mc.setScreen(null);}else screen.nameStatus=t.getString("Message");}return;}if(t.getBoolean("InitialWelcome")){JourneyClient.queueWelcome(t);return;}if(t.getString("Page").equals("greeting")){JourneyClient.greeting(t);return;}var mc=Minecraft.getInstance();
        var next=new JourneyScreen(t);
        if(t.getString("Page").equals("board")&&mc.screen instanceof JourneyScreen previous
                &&previous.state.getString("Page").equals("board")){
            next.boardFilter=previous.boardFilter;
            next.selectedCommission=previous.selectedCommission;
            next.page=previous.page;
            next.storyScroll=previous.storyScroll;
            next.previousBoardScreen=previous.previousBoardScreen;
        }else if(t.getString("Page").equals("board")&&mc.screen instanceof AdventureJournalScreen){
            next.previousBoardScreen=mc.screen;
        }
        mc.setScreen(next);
    }
    @Override protected void init(){
        canvasHeight=400;
        scale=Math.min(1.3,Math.min((width-16)/600.,(height-16)/(double)canvasHeight));
        left=(width-600*scale)/2;top=(height-canvasHeight*scale)/2;
        if(!state.getString("Page").equals("profile"))return;
        // An unnamed character starts empty, even with legacy server defaults. Keep the draft on resize.
        if(nameBox==null && state.getBoolean("Named")){
            var src=state.getCompound("Affinity");
            for(var element:com.tnc.tnc.magic.Element.values()) affinities[element.ordinal()]=src.getInt(element.id());
            talent=state.getInt("Talent");
        }
        nameBox=new net.minecraft.client.gui.components.EditBox(font,260,356,184,14,Component.literal("角色姓名"));
        nameBox.setMaxLength(20);nameBox.setValue(name);nameBox.setBordered(false);
        nameBox.setResponder(s->name=s);addWidget(nameBox);setInitialFocus(nameBox);
    }
    private void small(GuiGraphics g,int x,int y,String label,String action,double mx,double my){var o=new Choice(x,y,14,14,label,action,"");choices.add(o);boolean hover=o.hit(mx,my);g.fill(x,y,x+14,y+14,hover?0xff39506a:0xff1d2a3a);g.renderOutline(x,y,14,14,hover?0xffe0c9a2:0xff6b7b90);text(g,label,x+7-font.width(label)/2,y+3,0xffdbe2ee);}
    private void text(GuiGraphics g,String s,int x,int y,int c){g.drawString(font,s,x,y,c,false);}
    private void lines(GuiGraphics g,String s,int x,int y,int w,int c,int max){var a=font.split(Component.literal(s),w);for(int i=0;i<Math.min(max,a.size());i++)g.drawString(font,a.get(i),x,y+12*i,c,false);}
    private void button(GuiGraphics g,int x,int y,int w,int h,String title,String action,String id,double mx,double my){var o=new Choice(x,y,w,h,title,action,id);choices.add(o);boolean hover=o.hit(mx,my);g.fill(x,y,x+w,y+h,hover?0xff315256:0xff1b2229);g.renderOutline(x,y,w,h,hover?0xffcde8d5:0xff9e855b);text(g,title,x+(w-font.width(title))/2,y+(h-8)/2,0xffe6daca);}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        renderBackground(g);g.pose().pushPose();g.pose().translate(left,top,0);g.pose().scale((float)scale,(float)scale,1);
        choices.clear();double mx=(mouseX-left)/scale,my=(mouseY-top)/scale;String kind=state.getString("Page");
        if(kind.equals("profile")){
            g.fillGradient(0,0,600,canvasHeight,0xff101c2d,0xff090e19);
            g.renderOutline(0,0,600,canvasHeight,0xff7f735e);g.renderOutline(3,3,594,canvasHeight-6,0xff293644);
            var art=net.minecraft.resources.ResourceLocation.parse("tnc:textures/gui/profile_sanctum.png");
            g.pose().pushPose();g.pose().translate(9,29,0);g.pose().scale(228/1024f,342/1536f,1);g.blit(art,0,0,0,0,1024,1536,1024,1536);g.pose().popPose();
            text(g,"初来此世",253,26,0xffe1c597);
            g.pose().pushPose();g.pose().translate(252,43,0);g.pose().scale(1.5f,1.5f,1);text(g,"刻下你的名字",0,0,0xfff1e9d8);g.pose().popPose();
            text(g,"从此，星海将记住你的旅途。",253,65,0xffa5b2c6);g.fill(253,83,573,84,0xff465060);
            profile(g,mx,my,partial);
        }else if(kind.equals("board")){
            board(g,mx,my);
        }else{
            ArcaneGui.proportionalFrame(g,0,0,600,canvasHeight);
            text(g,"留一盏灯 · 家庭时光",24,29,ArcaneGui.TEXT);
            text(g,"婚姻与孩子沿用凡家物语，旅途与家在这里相连。",24,49,ArcaneGui.CYAN);
            family(g,mx,my);
            text(g,"ESC 返回",24,canvasHeight-23,ArcaneGui.DIM);
        }
        g.pose().popPose();super.render(g,mouseX,mouseY,partial);
    }
    private static final net.minecraft.resources.ResourceLocation COMMISSION_PAPER =
            net.minecraft.resources.ResourceLocation.parse("tnc:textures/gui/commission/pin_notice.png");
    private static final net.minecraft.resources.ResourceLocation COMMISSION_BOARD =
            net.minecraft.resources.ResourceLocation.parse("tnc:textures/gui/commission/oak_board.png");
    private static final net.minecraft.resources.ResourceLocation COMMISSION_ICONS =
            net.minecraft.resources.ResourceLocation.parse("tnc:textures/gui/commission/category_icons.png");

    private static final net.minecraft.resources.ResourceLocation COMMISSION_SKULL =
            net.minecraft.resources.ResourceLocation.parse("tnc:textures/gui/commission/danger_skull.png");
    private static final net.minecraft.resources.ResourceLocation COMMISSION_FONT =
            net.minecraft.resources.ResourceLocation.parse("tnc:notice_script");

    private static final net.minecraft.resources.ResourceLocation NOTICE_CALLIGRAPHY =
            net.minecraft.resources.ResourceLocation.parse("tnc:notice_calligraphy");

    private static Component calligraphy(String value) {
        return Component.literal(value).withStyle(style -> style.withFont(NOTICE_CALLIGRAPHY));
    }

    private static Component noticeInk(String text) {
        return Component.literal(text).withStyle(style -> style.withFont(COMMISSION_FONT));
    }

    private void board(GuiGraphics g, double mx, double my) {
        texture(g, COMMISSION_BOARD, 0, 0, 600, 400, 0, 0, 900, 600, 900, 600);
        g.fillGradient(19, 18, 581, 83, 0xb61a100c, 0x191a100c);
        var all = state.getList("Cards", 10);
        String slots = "普通 "+state.getInt("RegularActive")+"/"+state.getInt("RegularLimit")
                +"  ·  讨伐 "+state.getInt("QuickActive")+"/"+state.getInt("QuickLimit");
        text(g, "云溪界 · 冒险者协会", 23, 15, 0xffd4b58a);
        scaledInk(g, calligraphy("冒险委托栏"), 23, 29, 2.12f, 0xffffecd0);
        String title = state.getString("RankTitle")+" · Lv."+state.getInt("PlayerLevel");
        text(g, title, 575-font.width(title), 25, 0xffd7b882);
        text(g, slots, 575-font.width(slots), 39, 0xffd7b882);
        var selected = all.stream().map(n -> (CompoundTag)n)
                .filter(n -> n.getString("Id").equals(selectedCommission)).findFirst().orElse(null);
        if (selected != null) {
            boardAction(g, 23, 62, 110, 20, "‹ 返回委托墙", "board_back", "", mx, my);
            poster(g, selected, 42, 137, 161, 185, false);
            commissionPage(g, selected, mx, my);
        } else {
            boardTab(g, 23, "今日", "all", mx, my);
            boardTab(g, 85, "首领", "boss", mx, my);
            boardTab(g, 147, "探险", "field", mx, my);
            boardTab(g, 209, "生态", "wild", mx, my);
            boardTab(g, 271, "已接", "active", mx, my);
            boardTab(g, 333, "补给", "supply", mx, my);
            boardTab(g, 395, "讨伐", "quick", mx, my);
            var visible = all.stream().map(n -> (CompoundTag)n).filter(this::inBoardFilter).toList();
            int pages = Math.max(1, (visible.size() + 7) / 8);
            page = Math.min(page, pages - 1);
            var cards = visible.subList(page * 8, Math.min(page * 8 + 8, visible.size()));
            for (int k = 0; k < cards.size(); k++) {
                var card = cards.get(k);
                int x = 26 + k % 4 * 140;
                int y = 90 + k / 4 * 133;
                var choice = new Choice(x, y + 4, 126, 123, "", "board_select", card.getString("Id"));
                choices.add(choice);
                poster(g, card, x, y + (k % 3 - 1) * 2, 126, 132, choice.hit(mx, my));
            }
            if (cards.isEmpty()) text(g, "这一栏还没有委托", 32, 115, 0xffdfc69e);
            if (boardFilter.equals("quick")) {
                int refreshIn = state.getInt("QuickRefreshIn");
                text(g,"换单 "+((refreshIn+59)/60)+" 分钟后",267,374,0xffd7b882);
            }
            boardAction(g, 24, 369, 29, 18, "‹", "prev", "", mx, my);
            text(g, (page + 1) + " / " + pages, 65, 374, 0xffd7b882);
            boardAction(g, 106, 369, 29, 18, "›", "next", "", mx, my);
            if(state.getBoolean("AtBoard"))boardAction(g, 153, 369, 104, 18, "特别档案", "archive", "", mx, my);
            if(previousBoardScreen!=null)boardAction(g, 405, 369, 110, 18, "返回剧情手册", "story_return", "", mx, my);
        }
        text(g, "ESC 返回", 528, 374, 0xffc4ac88);
        if(net.minecraft.Util.getMillis()<boardMessageUntil){
            g.fill(19,352,581,366,0xee302518);
            text(g,font.plainSubstrByWidth(boardMessage,544),28,355,0xfff3dcad);
        }
    }

    private void poster(GuiGraphics g, CompoundTag card, int x, int y, int width, int height, boolean hover) {
        texture(g, COMMISSION_PAPER, x, y, width, height, 0, 0, 320, 400, 320, 400);
        if (hover) g.fill(x + 11, y + 11, x + width - 11, y + height - 13, 0x1affdf9b);
        int center = x + width / 2;
        int iconSize = Math.min(43, width * 27 / 100);
        String rank = rank(card);
        scaledInk(g, noticeInk(rank), x + 18, y + 15, 2.48f, rankColor(rank));
        commissionIcon(g, card, x + width - 14 - iconSize, y + height / 12, iconSize);
        var title = font.split(calligraphy(card.getString("Title")), (int)((width - 22) / 1.45));
        int titleTop = y + height * 2 / 5;
        for (int k = 0; k < Math.min(2, title.size()); k++) {
            var line = title.get(k);
            g.pose().pushPose();
            g.pose().translate(center, titleTop + k * 14, 0);
            g.pose().scale(1.45f, 1.45f, 1);
            g.drawString(font, line, -font.width(line) / 2, 0, 0xff49301c, false);
            g.pose().popPose();
        }
        String copper = card.getInt("Coins") + " 铜";
        large(g, copper, center - (int)(font.width(copper) * .65f), y + height * 2 / 3, 1.3f, 0xff5e371b);
        int badges = y + height - 21;
        g.fill(x + 15, badges - 5, x + width - 15, badges - 4, 0xffad804d);
        int skullCount = danger(card);
        for (int k = 0; k < skullCount; k++) {
            texture(g, COMMISSION_SKULL, x + width - 18 - (skullCount - k) * 11, badges - 3,
                    11, 11, 0, 0, 96, 96, 96, 96);
        }
        if (card.getBoolean("Active") || card.getBoolean("Settled") || card.getBoolean("Unavailable")) {
            text(g, boardStatus(card), x + 16, badges - 2, 0xff8d3526);
        }
    }

    private static String rank(CompoundTag card) {
        int level = card.getInt("Level");
        if (level >= 41) return "SSS";
        if (level >= 36) return "SS";
        if (level >= 30) return "S";
        if (level >= 23) return "A";
        if (level >= 16) return "B";
        if (level >= 10) return "C";
        return level >= 5 ? "D" : level >= 3 ? "E" : "F";
    }

    private static int rankColor(String rank) {
        return switch (rank) {
            case "F" -> 0xff61564a;
            case "E" -> 0xff735036;
            case "D" -> 0xff426239;
            case "C" -> 0xff146760;
            case "B" -> 0xff304b86;
            case "A" -> 0xff8d4228;
            case "S" -> 0xff78501c;
            case "SS" -> 0xff654279;
            case "SSS" -> 0xff862242;
            default -> 0xff49301c;
        };
    }

    private static int danger(CompoundTag card) {
        int level = card.getInt("Level");
        return (level >= 28) ? 3 : (level >= 13 || card.getString("Kind").equals("boss")) ? 2 : 1;
    }

    private void boardTab(GuiGraphics g, int x, String title, String id, double mx, double my) {
        boolean current = boardFilter.equals(id);
        boolean hover = mx >= x && mx < x + 53 && my >= 73 && my < 92;
        if (current) texture(g, COMMISSION_PAPER, x, 72, 53, 21, 0, 172, 320, 104, 320, 400);
        var ink = noticeInk(title);
        int textX = x + (53 - font.width(ink)) / 2;
        g.drawString(font, ink, textX, 77, current ? 0xff4c301d : hover ? 0xffffebc2 : 0xffdac4a0, false);
        if (hover && !current) g.fill(textX, 89, x + 53 - (textX - x), 90, 0xffbd9a68);
        choices.add(new Choice(x, 72, 53, 21, title, "board_filter", id));
    }

    private void boardAction(GuiGraphics g, int x, int y, int w, int h, String label,
                             String action, String id, double mx, double my) {
        var choice = new Choice(x, y, w, h, label, action, id);
        choices.add(choice);
        boolean hover = choice.hit(mx, my);
        boolean onPaper = action.equals("accept") || action.equals("claim") || action.equals("abandon");
        var ink = noticeInk(label);
        int textX = x + (w - font.width(ink)) / 2;
        int textY = y + (h - 12) / 2;
        g.drawString(font, ink, textX, textY,
                onPaper ? (hover ? 0xff9c3a26 : 0xff713925) : (hover ? 0xffffedc8 : 0xffdcc29b), false);
        if (onPaper || hover) {
            g.fill(textX - 3, textY + 13, textX + font.width(ink) + 3, textY + 14,
                    onPaper ? 0xff9f7350 : 0xffbd9a68);
        }
    }

    private boolean inBoardFilter(CompoundTag card) {
        return switch (boardFilter) {
            case "boss" -> card.getString("Kind").equals("boss");
            case "field" -> category(card).equals("探险")||card.getString("Kind").equals("floor");
            case "wild" -> category(card).equals("生态");
            case "active" -> card.getBoolean("Active");
            case "quick" -> card.getBoolean("Quick");
            case "supply" -> category(card).equals("补给");
            default -> true;
        };
    }

    private static String category(CompoundTag card) {
        return switch (card.getString("Kind")) {
            case "boss" -> "首领";
            case "kill" -> "讨伐";
            case "floor" -> "地下城";
            case "observe", "breed", "ride" -> "生态";
            case "item", "delivery" -> "补给";
            default -> "探险";
        };
    }

    private String boardStatus(CompoundTag card) {
        if (card.getBoolean("Unavailable")) return "已下架";
        if (card.getBoolean("Settled")) return "已归档";
        if (card.getBoolean("Active")) return card.getInt("Progress") >= card.getInt("Count") ? "可交付" : "进行中";
        return "可接";
    }

    private static void commissionIcon(GuiGraphics g, CompoundTag card, int x, int y, int size) {
        int slot = switch (card.getString("Kind")) {
            case "boss" -> 0;
            case "kill" -> 1;
            case "observe", "breed" -> 3;
            case "floor" -> 4;
            case "advancement", "item", "delivery" -> 5;
            default -> 2;
        };
        texture(g, COMMISSION_ICONS, x, y, size, size, slot % 3 * 128, slot / 3 * 128, 128, 128, 384, 256);
    }

    private static void texture(GuiGraphics g, net.minecraft.resources.ResourceLocation id,
                                int x, int y, int width, int height, int u, int v,
                                int sourceWidth, int sourceHeight, int atlasWidth, int atlasHeight) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(width / (float)sourceWidth, height / (float)sourceHeight, 1);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(id, 0, 0, u, v, sourceWidth, sourceHeight, atlasWidth, atlasHeight);
        g.pose().popPose();
    }

    private void large(GuiGraphics g, String title, int x, int y, float factor, int color) {
        scaledInk(g, noticeInk(title), x, y, factor, color);
    }

    private void scaledInk(GuiGraphics g, Component title, int x, int y, float factor, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(factor, factor, 1);
        g.drawString(font, title, 0, 0, color, false);
        g.pose().popPose();
    }

    private void commissionPage(GuiGraphics g, CompoundTag card, double mx, double my) {
        texture(g, COMMISSION_PAPER, 237, 90, 352, 271, 0, 0, 320, 400, 320, 400);
        text(g, rank(card) + " 级    ·    " + category(card) + "    ·    " + switch (danger(card)) {
            case 3 -> "高危"; case 2 -> "警戒"; default -> "低危";
        }, 264, 124, 0xff704626);
        scaledInk(g, calligraphy(font.plainSubstrByWidth(card.getString("Title"), 130)), 263, 144, 1.83f, 0xff462b1b);
        commissionIcon(g, card, 510, 122, 46);
        g.fill(263, 181, 563, 182, 0x997e5831);

        text(g, "行程", 263, 194, 0xff725331);
        text(g, "建议 Lv." + card.getInt("Level"), 490, 194, 0xff725331);
        var itinerary=font.split(Component.literal(card.getString("Story")),298);
        storyScroll=Math.min(storyScroll, Math.max(0,itinerary.size()-4));
        for(int i=0;i<4&&i+storyScroll<itinerary.size();i++)
            g.drawString(font,itinerary.get(i+storyScroll),263,209+i*11,0xff2d3b30,false);
        if(itinerary.size()>4) text(g,"滚轮翻阅 "+(storyScroll+1)+"/"+(itinerary.size()-3),466,248,0xff725331);
        if(card.getBoolean("Route")){
            boardAction(g,262,278,104,16,"标记目的地","route",card.getString("Id"),mx,my);
            text(g,font.plainSubstrByWidth(card.getString("Region"),176),373,283,0xff675139);
        }
        String goal = card.getString("Goal");
        if (goal.isBlank()&&(card.getString("Kind").equals("boss") || card.getString("Kind").equals("kill"))) {
            var id = net.minecraft.resources.ResourceLocation.tryParse(card.getString("Target"));
            var target = id == null || !net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(id)
                    ? null : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(id);
            goal = "讨伐 " + (target == null ? card.getString("Target") : target.getDescription().getString());
        }
        if (goal.isBlank() && card.getString("Kind").equals("floor")) goal = "通过地下城楼层";
        if (!goal.isBlank()) text(g, font.plainSubstrByWidth(goal, 216) + "  " + card.getInt("Progress") + "/" + card.getInt("Count"), 263, 257, 0xff2f5149);
        g.fill(263, 276, 563, 277, 0xffab925d);
        String reward = "铜币 "+card.getInt("Coins")+"  ·  冒险经验 "+card.getInt("XP");
        if (card.getBoolean("Quick")) reward += "  ·  声望 1";
        text(g, reward, 263, 301, 0xff725331);
        String id = card.getString("Id");
        if (card.getBoolean("Unavailable")) boardAction(g, 263, 322, 300, 20, "撤销已下架委托", "abandon", id, mx, my);
        else if (card.getBoolean("Active")) {
            if (card.getInt("Progress") >= card.getInt("Count")){
                if(state.getBoolean("AtBoard"))boardAction(g,263,322,300,20,"交付 · 领取报酬","claim",id,mx,my);
                else boardAction(g,263,322,300,20,"待交付 · 标记酒馆委托栏","journal_turnin",id,mx,my);
            }
            else {
                text(g, "委托进行中", 263, 328, 0xff395546);
                boardAction(g, 479, 322, 84, 20, "放弃", "abandon", id, mx, my);
            }
        } else if (card.getBoolean("Settled")) text(g, "首通记录已归档", 263, 328, 0xff395546);
        else if (card.getLong("Wait") > 0) text(g, "下次可接  " + (card.getLong("Wait") + 59) / 60 + " 分钟后", 263, 328, 0xff725331);
        else if (!state.getBoolean("Registered")) text(g, "先向艾琳登记冒险者", 263, 328, 0xff725331);
        else boardAction(g, 263, 322, 300, 20, "接取委托", "accept", id, mx, my);
    }

    private void profile(GuiGraphics g,double mx,double my,float partial){
        if(minecraft.player!=null){g.pose().pushPose();g.pose().translate(0,0,150);net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g,123,295,100,(float)Math.max(-16,Math.min(16,123-mx)),(float)Math.max(-10,Math.min(10,170-my)),minecraft.player);g.pose().popPose();}
        String[] labels={"基础攻击","最大生命","护甲","移动速度"};
        String[] values={format(state.getDouble("Attack")),format(state.getDouble("Health")),format(state.getDouble("Armor")),format(state.getDouble("Speed"))};
        for(int i=0;i<4;i++){int x=253+(i%2)*166,y=98+(i/2)*34;text(g,labels[i],x,y,0xff9baec2);text(g,values[i],x+91,y,0xfff2e6cd);g.fill(x,y+21,x+148,y+22,0x402f435a);}
        text(g,"魔力",253,174,0xffa8ccdf);String mana=state.getInt("Mana")+" / "+state.getInt("MaxMana");text(g,mana,573-font.width(mana),174,0xffe7ecf4);
        g.fill(253,191,573,195,0xff1c2f46);g.fill(253,191,253+(int)(320*Math.min(1,state.getInt("Mana")/(double)Math.max(1,state.getInt("MaxMana")))),195,0xff80b8d3);
        text(g,"元素亲和",253,208,0xffcfb58c);text(g,"共 12 点 · 只有一项能到 6",253+72,208,0xff7f90a9);
        int[] colors={0xff8fcbea,0xffe9a28c,0xffc7b0ed,0xffa8d7cb,0xffcfbc97,0xffeee0a2,0xffb9acce};
        var els=com.tnc.tnc.magic.Element.values();
        for(int i=0;i<els.length&&i<affinities.length;i++){
            var e=els[i];int x=253+(i%2)*160,y=226+(i/2)*20;
            String label=e==com.tnc.tnc.magic.Element.DARK?"暗":e.cn();
            text(g,label,x,y,colors[i%colors.length]);
            text(g,""+affinities[i],x+26,y,0xffdce1ec);
            small(g,x+44,y-3,"-","aff_"+i+"_-1",mx,my);
            small(g,x+60,y-3,"+","aff_"+i+"_1",mx,my);
        }
        text(g,"战士天赋",253,306,0xffcfb58c);text(g,""+talent,319,306,0xffdce1ec);
        small(g,337,303,"-","tal_-1",mx,my);small(g,353,303,"+","tal_1",mx,my);
        var summary=com.tnc.tnc.journey.JourneyProfileRules.summary(affinities,talent);
        var error=com.tnc.tnc.journey.JourneyProfileRules.validate(affinities,talent);
        text(g,error==null?summary:"§c"+error,253,326,error==null?0xff9fb3ca:0xffe08a7a);
        text(g,"你的名字",253,338,0xffb9c6d7);text(g,"最多20字",510,338,0xff7f90a9);
        g.fill(252,351,454,376,0xff111e31);g.fill(252,375,454,376,0xff92b6cd);
        if(nameBox!=null)nameBox.render(g,(int)mx,(int)my,partial);
        var confirm=new Choice(467,351,106,25,nameSentAt==0?"确认并启程":"保存中…","name","");choices.add(confirm);
        boolean hover=confirm.hit(mx,my);g.fillGradient(467,351,573,376,hover?0xff47617d:0xff30445c,hover?0xff293e56:0xff1b2b40);g.renderOutline(467,351,106,25,hover?0xffead2a8:0xff9e8c70);text(g,confirm.label,520-font.width(confirm.label)/2,360,0xfff0e2c9);
        text(g,nameStatus.isEmpty()?"配点与姓名确认后，开始你的旅途。":nameStatus,253,382,0xff9fb3ca);
    }
    private String format(double n){return String.format(Locale.ROOT,n<1?"%.2f":"%.1f",n);}
    private void family(GuiGraphics g,double mx,double my){ArcaneGui.sigil(g,127,181,72,minecraft.level==null?0:minecraft.level.getGameTime(),.5f,true);text(g,state.getString("Spouse"),245,91,ArcaneGui.TEXT);lines(g,state.getString("Line"),245,115,300,ArcaneGui.DIM,3);text(g,"孩子："+state.getInt("Children")+"（在家 "+state.getInt("PresentChildren")+"）  ·  "+(state.getBoolean("Home")?"在家中":"与家人同行"),245,171,ArcaneGui.CYAN);button(g,245,204,304,31,"一起吃饭 · 需要两份同种食物","dinner","",mx,my);button(g,245,251,304,31,"把这里当作家","home","",mx,my);lines(g,"普通右键继续聊天、送礼与育儿；潜行右键伴侣打开此页。",245,301,300,ArcaneGui.DIM,2);}
    private void submitName(){if(nameSentAt!=0)return;String value=nameBox==null?name:nameBox.getValue();if(value.strip().isBlank()){nameStatus="请输入名字后再确认。";return;}var error=com.tnc.tnc.journey.JourneyProfileRules.validate(affinities,talent);if(error!=null){nameStatus=error;return;}var csv=new StringBuilder();for(int i=0;i<affinities.length;i++){if(i>0)csv.append(",");csv.append(affinities[i]);}nameSentAt=System.currentTimeMillis();nameStatus="正在保存…";JourneyNetwork.send(state.getLong("Token"),"create",csv+";"+talent+";"+value);}
    @Override public boolean mouseClicked(double mx,double my,int b){if(b==0){double x=(mx-left)/scale,y=(my-top)/scale;if(nameBox!=null&&nameBox.mouseClicked(x,y,b)){setFocused(nameBox);return true;}for(var o:choices)if(o.hit(x,y)){if(o.action.startsWith("aff_")){var p=o.action.split("_");int idx=Integer.parseInt(p[1]),delta=Integer.parseInt(p[2]);affinities[idx]=Math.max(com.tnc.tnc.journey.JourneyProfileRules.MIN,Math.min(com.tnc.tnc.journey.JourneyProfileRules.MAX,affinities[idx]+delta));return true;}if(o.action.startsWith("tal_")){talent=Math.max(0,Math.min(com.tnc.tnc.journey.JourneyProfileRules.TALENT_MAX,talent+Integer.parseInt(o.action.substring(4))));return true;}if(o.action.equals("board_select")){selectedCommission=o.id;storyScroll=0;}
        else if(o.action.equals("board_back")) selectedCommission="";
        else if(o.action.equals("story_return")) onClose();
        else if(o.action.equals("journal_turnin")) JourneyNetwork.send(0,"journal_locate","board");
        else if(o.action.equals("board_filter")) { boardFilter=o.id;page=0;selectedCommission=""; }
        else if(o.action.equals("prev"))page=Math.max(0,page-1);else if(o.action.equals("next"))page++;else if(o.action.equals("name"))submitName();else JourneyNetwork.send(state.getLong("Token"),o.action,o.id);return true;}}return super.mouseClicked(mx,my,b);}
    private boolean requiresName(){return state.getString("Page").equals("profile")&&!state.getBoolean("Named");}
    @Override public boolean shouldCloseOnEsc(){return !requiresName();}
    @Override public boolean mouseScrolled(double x,double y,double delta){
        double sx=(x-left)/scale,sy=(y-top)/scale;
        if(!selectedCommission.isBlank()&&sx>=237&&sx<=590&&sy>=188&&sy<=262&&delta!=0){
            storyScroll=Math.max(0,storyScroll+(delta<0?1:-1));return true;
        }
        return super.mouseScrolled(x,y,delta);
    }
    @Override public void onClose(){if(previousBoardScreen!=null)minecraft.setScreen(previousBoardScreen);else if(!requiresName())super.onClose();}
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(requiresName()&&(key==256||key==257||key==335))return true;if(key==256&&!selectedCommission.isBlank()&&state.getString("Page").equals("board")){selectedCommission="";return true;}return super.keyPressed(key,scan,modifiers);}
    @Override public void tick(){
        if(nameBox!=null)nameBox.tick();
        if(nameSentAt!=0&&System.currentTimeMillis()-nameSentAt>8000){
            nameSentAt=0;
            nameStatus="未收到响应，请重新尝试。";
        }
        if(state.getString("Page").equals("board")&&++boardTicks%40==0&&minecraft.getConnection()!=null)
            JourneyNetwork.send(state.getLong("Token"),"board_refresh","");
    }
    @Override public boolean isPauseScreen(){return false;}
}
