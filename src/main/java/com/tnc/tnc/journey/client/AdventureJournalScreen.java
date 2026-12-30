package com.tnc.tnc.journey.client;

import com.tnc.tnc.journey.CommissionRanks;
import com.tnc.tnc.journey.JourneyNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AdventureJournalScreen extends Screen {
    private enum Page {
        STORY("剧情", "旅途正文", 0xff86523c, 3),
        FIELD("引导", "云溪研习", 0xff3c6d67, 4),
        COMMISSIONS("委托", "我的委托", 0xff906035, 0),
        RANK("职称", "协会职称", 0xff8f612a, 5),
        TITLES("称号", "旅人铭记", 0xff675276, 7);

        final String tab, heading;
        final int ink, engraving;
        Page(String tab, String heading, int ink, int engraving) {
            this.tab = tab;
            this.heading = heading;
            this.ink = ink;
            this.engraving = engraving;
        }
    }

    private record Action(String label, Runnable run) {}
    private record Entry(String id, String title, String subtitle, String story, String objective,
                         String footer, String icon, Action action, int progress, int total) {}
    private record Hit(int x, int y, int w, int h, Runnable callback) {
        boolean contains(double px, double py) { return px>=x && py>=y && px<x+w && py<y+h; }
    }

    private static final ResourceLocation FOLIO=ResourceLocation.parse("tnc:textures/gui/library/folio.png");
    private static final ResourceLocation ENGRAVINGS=ResourceLocation.parse("tnc:textures/gui/library/engravings.png");
    private static final ResourceLocation CALLIGRAPHY=ResourceLocation.parse("tnc:notice_calligraphy");
    private static final String[] RANK_ICONS = {"adventure_handbook","warrior_forge_hammer","water_wand_2",
            "fire_wand_3","wind_wand_4","light_wand_5","astral_wand_core"};
    private static final String[] LESSON_ICONS = {"minecraft:spyglass","minecraft:bell","tnc:dew_collector","tnc:mana_lantern"};
    private static final int WIDTH=620, HEIGHT=392, ROWS=7, BODY_LINES=8;
    private static final int INK=0xff34271c, SUBTLE=0xff695640, GOLD=0xffe9ce94;
    private final Screen previous, whisper;
    private final List<Hit> hits=new ArrayList<>();
    private Page page=Page.STORY;
    private CompoundTag data;
    private List<Entry> entries=List.of();
    private List<WhisperJournal.Task> whisperTasks=List.of();
    private String selected="";
    private int listOffset, bodyOffset, ticks;
    private double scale,left,top;
    private String note="";
    private long noteUntil;

    AdventureJournalScreen(Screen previous, Screen whisper) {
        super(Component.literal("冒险手册"));
        this.previous=previous;
        this.whisper=whisper;
    }

    public static void receive(CompoundTag packet) {
        var minecraft=Minecraft.getInstance();
        if(packet.getString("Page").equals("journal_notice")){
            if(minecraft.screen instanceof AdventureJournalScreen journal) journal.feedback(packet.getString("Message"));
            return;
        }
        if (packet.getString("Page").equals("journal_open") && !(minecraft.screen instanceof AdventureJournalScreen)) {
            var journal=new AdventureJournalScreen(minecraft.screen,null);
            journal.accept(packet);
            minecraft.setScreen(journal);
        } else if (minecraft.screen instanceof AdventureJournalScreen journal) {
            journal.accept(packet);
        }
    }

    private void accept(CompoundTag packet) {
        data=packet;
        if (page!=Page.STORY) rebuild();
    }

    @Override protected void init() {
        scale=Math.min(1.4,Math.min((width-12d)/WIDTH,(height-12d)/HEIGHT));
        left=(width-WIDTH*scale)/2;
        top=(height-HEIGHT*scale)/2;
        whisperTasks=WhisperJournal.tasks();
        rebuild();
        ticks=0;
    }

    @Override public void tick() {
        if (minecraft.player==null || minecraft.getConnection()==null) return;
        if (ticks%40==0) JourneyNetwork.send(0,"journal_book","");
        if (ticks++%10==0 && (page==Page.STORY || page==Page.FIELD || page==Page.RANK)) {
            var current=WhisperJournal.tasks();
            if (!current.equals(whisperTasks)) {
                whisperTasks=current;
                rebuild();
            }
        }
    }

    private void switchTo(Page next) {
        page=next;
        selected="";
        listOffset=bodyOffset=0;
        note="";
        rebuild();
    }

    private void rebuild() {
        var items=new ArrayList<Entry>();
        switch (page) {
            case STORY -> whisperTasks.stream().filter(WhisperJournal.Task::main).forEach(task->items.add(story(task)));
            case FIELD -> {
                if (data!=null) {
                    var lessons=data.getList("Lessons",10);
                    for (int i=0;i<lessons.size();i++) {
                        var t=lessons.getCompound(i);
                        String id=t.getString("Id");
                        boolean done=t.getBoolean("Done"), available=t.getBoolean("Available");
                        items.add(new Entry(id,t.getString("Title"),t.getString("Teacher"),t.getString("Story"),
                                done?"研习已完成":available?"去找"+t.getString("Teacher"):"先完成前一课",
                                "云溪界 · "+t.getString("Place"), LESSON_ICONS[i],
                                available?locate("标记导师",id):null,0,0));
                    }
                }
                whisperTasks.stream().filter(task->!task.main()&&!task.warriorTitle()).forEach(task->items.add(story(task)));
            }
            case COMMISSIONS -> {
                if (data!=null) for (var tag:data.getList("Commissions",10)) items.add(commission((CompoundTag)tag));
            }
            case RANK -> {
                if (data==null) break;
                if (data.getBoolean("WarriorEnrolled")) {
                    var titles=whisperTasks.stream().filter(WhisperJournal.Task::warriorTitle).toList();
                    titles.stream().filter(t->!t.done()).forEach(t->items.add(story(t)));
                    int[] costs={200,1000,3000,10000};
                    String[] stages={"root","forged","battle","legend"};
                    for(int i=Math.max(0,data.getInt("WarriorRank"));i<costs.length;i++) {
                        String suffix="_"+stages[i];
                        if(titles.stream().anyMatch(t->t.id().getPath().endsWith(suffix))) continue;
                        int points=data.getInt("Tempering");
                        items.add(new Entry("warrior:"+stages[i],"石砧战士 · 第"+(i+1)+"阶",
                                points<costs[i]?"磨砺中":"等待登记","完成入门登记和上一阶试炼。达到磨砺门槛后，追踪报到任务，找晋级铁砧长领取试炼。",
                                "磨砺 "+points+" / "+costs[i],"石砧协会 · 晋级铁砧长",
                                "kubejs:warrior_badge_"+stages[i],null,0,0));
                    }
                    titles.stream().filter(WhisperJournal.Task::done).forEach(t->items.add(story(t)));
                }
                boolean registered=data.getBoolean("Registered");
                int current=data.getInt("Rank");
                for (int rank=0;rank<=CommissionRanks.maxRank();rank++) {
                    var title=CommissionRanks.title(rank)+"冒险者";
                    int level=CommissionRanks.requiredLevel(rank), reputation=CommissionRanks.requiredReputation(rank);
                    String state=registered&&rank==current ? "我的当前职称"
                            : rank<current&&registered ? "已通过" : rank==current+1&&registered ? "下一阶" : "协会授予";
                    String requirement=rank==0?"向艾琳办理冒险者登记":"冒险 Lv."+level+"  ·  声望 "+reputation;
                    String desc=registered&&rank==current ?
                            "协会依据你已完成的审核授予职称。酒馆根据你的职称安排相应难度的委托。"
                            : "达到相应条件后，到酒馆的协会接待员艾琳处办理。";
                    items.add(new Entry("rank"+rank,title,state,desc,requirement,
                            "我的进度   Lv."+data.getInt("Level")+"   ·   声望 "+data.getInt("Reputation"),
                            "tnc:"+RANK_ICONS[rank],locate("标记艾琳","guild"),0,0));
                }
                if (selected.isEmpty()) selected="rank"+Math.min(CommissionRanks.maxRank(),Math.max(0,current));
            }
            case TITLES -> {
                if (data!=null) for (var tag:data.getList("Titles",10)) {
                    var t=(CompoundTag)tag;
                    items.add(new Entry(t.getString("Title"),t.getString("Title"),t.getString("Place"),
                            t.getString("Story"),"已获得","",t.getString("Icon"),null,0,0));
                }
            }
        }
        entries=List.copyOf(items);
        if (entries.stream().noneMatch(entry->entry.id.equals(selected))) {
            selected=entries.isEmpty()?"":entries.get(0).id;
            bodyOffset=0;
        }
        listOffset=Math.min(listOffset,Math.max(0,entries.size()-ROWS));
    }

    private Entry story(WhisperJournal.Task task) {
        String status=task.done()?"已完成":task.tracking()?"追踪中":task.active()?"进行中":"可开始";
        Action action=task.active()&&!task.done()?new Action(task.tracking()?"取消追踪":"追踪",
                ()->{if(WhisperJournal.track(task)) feedback(task.tracking()?"已请求取消追踪":"已设为当前追踪");}):null;
        return new Entry(task.id().toString(),task.title(),status,task.story(),task.objective(),task.npc(),
                task.icon()==null?"minecraft:book":task.icon().toString(),action,0,0);
    }

    private Entry commission(CompoundTag card) {
        String id=card.getString("Id"), kind=card.getString("Kind");
        boolean archived=card.getBoolean("Archived"), unavailable=card.getBoolean("Unavailable");
        int total=card.getInt("Count"), progress=archived?total:card.getInt("Progress");
        boolean ready=!archived&&!unavailable&&total>0&&progress>=total;
        String state=archived?"已交付":unavailable?"已撤下":ready?"待交付":"进行中";
        int grade=grade(card.getInt("Level"));
        String objective=card.getString("Goal");
        if (objective.isBlank()) objective=switch (kind) {
            case "floor" -> "完成对应的地下城楼层";
            case "boss","kill" -> "讨伐指定目标";
            case "observe" -> "在安全距离观察目标";
            case "structure","biome","stream" -> "抵达指定地点";
            case "delivery" -> "集齐委托所需材料";
            default -> "完成委托要求";
        };
        if (ready) objective="回酒馆的冒险委托栏交付";
        String icon=switch (kind) {
            case "boss","kill" -> "tnc:bronze_greatsword";
            case "delivery" -> "tnc:food_pouch";
            case "observe","breed","ride" -> "tnc:pasture_book";
            default -> "tnc:dungeon_handbook";
        };
        Action action=ready?locate("标记交付地点","board"):!archived&&!unavailable&&card.getBoolean("Route")
                ?locate("标记目的地",id):null;
        String region=card.getString("Region");
        if (!ready && !region.isBlank()) objective=objective+"\n地点 · "+region;
        return new Entry(id,card.getString("Title"),state+(unavailable?"":"    "+new String[]{"F","E","D","C","B","A","S","SS","SSS"}[grade]+" 级"),
                card.getString("Story"),objective,unavailable?"":card.getInt("Coins")+" 铜   ·   "+card.getInt("XP")+" 冒险经验",
                icon,action,progress,total);
    }

    private static int grade(int level) {
        if (level>=41) return 8;
        if (level>=36) return 7;
        if (level>=30) return 6;
        if (level>=23) return 5;
        if (level>=16) return 4;
        if (level>=10) return 3;
        return level>=5 ? 2 : level>=3 ? 1 : 0;
    }

    private Action locate(String label, String id) {
        return new Action(label,()->{
            JourneyNetwork.send(0,"journal_locate",id);
            feedback("正在查询路标…");
        });
    }

    private void feedback(String message) {
        note=message;
        noteUntil=net.minecraft.Util.getMillis()+3500;
    }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
        renderBackground(g);
        double mx=(mouseX-left)/scale, my=(mouseY-top)/scale;
        g.pose().pushPose();
        g.pose().translate(left,top,0);
        g.pose().scale((float)scale,(float)scale,1);
        hits.clear();

        g.fillGradient(2,4,WIDTH-2,55,0xff1c342d,0xff11231e);
        g.renderOutline(2,4,WIDTH-4,51,0xff987245);
        g.fill(13,53,WIDTH-13,54,0xffc3a06a);
        text(g,"WHISPER  /  旅途记录",22,14,GOLD);
        lettering(g,"冒险手册",21,29,1.52f,0xfff7e8c1,120);
        for (Page tab: Page.values()) {
            int x=337+tab.ordinal()*50;
            button(g,x,20,45,21,tab.tab,tab==page,()->switchTo(tab),mx,my,true);
        }

        g.blit(FOLIO,0,53,254,339,0f,0f,512,680,1024,680);
        g.blit(FOLIO,254,53,366,339,512f,0f,512,680,1024,680);
        g.fill(253,74,254,365,0x55905c2d);
        renderIndex(g,mx,my);
        renderArticle(g,mx,my);
        renderTrail(g,mx,my);
        g.pose().popPose();
    }

    private void renderIndex(GuiGraphics g,double mx,double my) {
        text(g,page.tab,39,82,page.ink);
        lettering(g,page.heading,38,97,1.52f,INK,155);
        g.fill(38,117,226,118,0x886f4b29);
        for (int row=0;row<ROWS && row+listOffset<entries.size();row++) {
            var entry=entries.get(row+listOffset);
            int y=126+29*row;
            Hit hit=new Hit(38,y,190,26,()->{selected=entry.id;bodyOffset=0;note="";});
            hits.add(hit);
            boolean active=entry.id.equals(selected);
            if (active || hit.contains(mx,my)) {
                g.fill(38,y,228,y+26,active?0x68945424:0x26724927);
                if (active) g.fill(38,y,40,y+26,page.ink);
            }
            item(g,entry.icon,44,y+4,1);
            text(g,fit(entry.title,125),66,y+5,INK);
            text(g,fit(entry.subtitle,142),66,y+15,SUBTLE);
            if (active) text(g,"›",218,y+10,page.ink);
            g.fill(43,y+26,224,y+27,0x397d5c32);
        }
        if (entries.size()>ROWS) {
            button(g,41,334,40,16,"上一页",false,()->moveList(-ROWS),mx,my,false);
            button(g,182,334,42,16,"下一页",false,()->moveList(ROWS),mx,my,false);
            text(g,(listOffset+1)+"–"+Math.min(entries.size(),listOffset+ROWS)+" / "+entries.size(),102,339,SUBTLE);
        }
        if (page==Page.COMMISSIONS)
            button(g,41,354,105,16,"浏览委托栏",false,WhisperCommissionTab::open,mx,my,false);
        else if (page==Page.STORY)
            button(g,41,354,105,16,"Whisper 原任务页",false,()->WhisperCommissionTab.openNative(whisper),mx,my,false);
    }

    private void renderArticle(GuiGraphics g,double mx,double my) {
        var entry=entries.stream().filter(it->it.id.equals(selected)).findFirst().orElse(null);
        int art=page.engraving;
        g.blit(ENGRAVINGS,519,78,56,56,(art%4)*256f,(art/4)*256f,256,256,1024,512);
        if (entry==null) {
            String caption=switch (page) {
                case STORY -> "旅途等待落笔";
                case FIELD -> "研习指引";
                case COMMISSIONS -> "还没有委托记录";
                case RANK -> "协会记录";
                case TITLES -> "还没有获得称号";
            };
            String detail=switch (page) {
                case STORY -> "推进酒馆剧情后，已开始的故事会收入这里。也可打开左下方的 Whisper 原任务页。";
                case COMMISSIONS -> "从酒馆的冒险委托栏领一份委托，便可以在这里看进度、查路线。";
                case TITLES -> "完成现场研习、交付委托或在云溪安家，旅途中的称号会记录在这一页。";
                default -> "正在读取你的旅途记录…";
            };
            lettering(g,caption,280,111,1.65f,INK,216);
            paragraph(g,detail,280,153,250,4,0,INK);
            return;
        }
        text(g,fit(entry.subtitle,219),280,82,page.ink);
        lettering(g,entry.title,278,99,1.69f,INK,226);
        g.fill(280,125,570,126,0x95604a2b);
        paragraph(g,entry.story,280,142,280,BODY_LINES,bodyOffset,INK);
        int hidden=Math.max(0,split(entry.story,280).size()-BODY_LINES);
        if (hidden>0) text(g,"滚轮阅读  "+(Math.min(hidden,bodyOffset)+1)+"/"+(hidden+1),474,238,SUBTLE);
        int panelY=254;
        g.fill(280,panelY,572,326,0x23936b35);
        g.fill(280,panelY,282,326,page.ink);
        text(g,page==Page.RANK?"办理条件":page==Page.TITLES?"称号记录":"当前目标",292,panelY+8,page.ink);
        paragraph(g,entry.objective,292,panelY+22,268,2,0,INK);
        if (entry.total>0) {
            int bar=Math.min(258,258*Math.min(entry.total,entry.progress)/entry.total);
            g.fill(293,306,552,309,0x488c6a3f);
            g.fill(293,306,293+bar,309,page.ink);
            text(g,entry.progress+" / "+entry.total,493,314,SUBTLE);
        }
        if (!entry.footer.isBlank()) text(g,fit(entry.footer,200),292,314,SUBTLE);
        if (entry.action!=null)
            button(g,280,339,96,22,entry.action.label,false,entry.action.run,mx,my,true);
    }

    private void renderTrail(GuiGraphics g,double mx,double my) {
        var label=com.tnc.tnc.client.QuestMarkerTarget.commissionTrailLabel();
        if (!label.isBlank()) button(g,516,340,55,19,"清除路标",false,locate("清除路标","clear").run,mx,my,false);
        if (net.minecraft.Util.getMillis()<noteUntil) {
            text(g,fit(note,292),280,366,SUBTLE);
        } else if (!label.isBlank()) {
            var lead=com.tnc.tnc.client.QuestMarkerTarget.commissionTrailPending()?"待定位 · ":"已保存 · ";
            text(g,fit(lead+label,292),280,366,SUBTLE);
        }
    }

    private void item(GuiGraphics g,String key,int x,int y,float zoom) {
        var id=ResourceLocation.tryParse(key);
        var item=id==null?null:ForgeRegistries.ITEMS.getValue(id);
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(zoom,zoom,1);
        g.renderItem(new ItemStack(item==null||item==Items.AIR?Items.BOOK:item),0,0);
        g.pose().popPose();
    }

    private void button(GuiGraphics g,int x,int y,int w,int h,String label,boolean active,
                        Runnable callback,double mx,double my,boolean dark) {
        var hit=new Hit(x,y,w,h,callback);
        hits.add(hit);
        boolean hover=hit.contains(mx,my);
        int border=active||hover?0xffdfbc78:dark?0xff947046:0xff9e7a4a;
        g.fill(x,y,x+w,y+h,active?0xffdfba76:dark?(hover?0xff466756:0xff254239):(hover?0xffe1bb7e:0x57b48a50));
        g.renderOutline(x,y,w,h,border);
        g.drawString(font,label,x+(w-font.width(label))/2,y+(h-font.lineHeight)/2+1,dark&&!active?0xfff9e7c5:INK,false);
    }

    private void lettering(GuiGraphics g,String value,int x,int y,float size,int color,int available) {
        var styled=Component.literal(value).withStyle(style->style.withFont(CALLIGRAPHY));
        float fit=Math.min(size,(float)available/Math.max(1,font.width(styled)));
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(fit,fit,1);
        g.drawString(font,styled,0,0,color,false);
        g.pose().popPose();
    }

    private void text(GuiGraphics g,String value,int x,int y,int color) {
        g.drawString(font,value,x,y,color,false);
    }

    private String fit(String value,int pixels) {
        return font.width(value)<=pixels?value:font.plainSubstrByWidth(value,pixels-8)+"…";
    }

    private List<FormattedCharSequence> split(String value,int width) {
        return font.split(Component.literal(value),width);
    }

    private void paragraph(GuiGraphics g,String value,int x,int y,int w,int lines,int offset,int color) {
        var wrapped=split(value,w);
        int start=Math.min(offset,Math.max(0,wrapped.size()-lines));
        for (int row=0;row<lines && start+row<wrapped.size();row++)
            g.drawString(font,wrapped.get(start+row),x,y+row*12,color,false);
    }

    private void moveList(int delta) {
        listOffset=Math.max(0,Math.min(Math.max(0,entries.size()-ROWS),listOffset+delta));
    }

    @Override public boolean mouseClicked(double x,double y,int button) {
        if (button!=0) return super.mouseClicked(x,y,button);
        double px=(x-left)/scale, py=(y-top)/scale;
        for (Hit hit:List.copyOf(hits)) if (hit.contains(px,py)) {
            hit.callback.run();
            return true;
        }
        return super.mouseClicked(x,y,button);
    }

    @Override public boolean mouseScrolled(double x,double y,double direction) {
        double px=(x-left)/scale, py=(y-top)/scale;
        if (py<118 || py>334 || px<37 || px>574 || direction==0) return false;
        int step=direction<0?1:-1;
        if (px<234) moveList(step);
        else if (px>=280) entries.stream().filter(entry->entry.id.equals(selected)).findFirst().ifPresent(entry->
                bodyOffset=Math.max(0,Math.min(Math.max(0,split(entry.story,280).size()-BODY_LINES),bodyOffset+step)));
        return true;
    }

    @Override public boolean keyPressed(int key,int scanCode,int modifiers) {
        if (key==262 || key==263) {
            var tabs=Arrays.asList(Page.values());
            switchTo(tabs.get(Math.floorMod(page.ordinal()+(key==262?1:-1),tabs.size())));
            return true;
        }
        return super.keyPressed(key,scanCode,modifiers);
    }

    @Override public void onClose() {
        if (minecraft!=null) minecraft.setScreen(previous);
    }

    @Override public boolean isPauseScreen() { return false; }
}
