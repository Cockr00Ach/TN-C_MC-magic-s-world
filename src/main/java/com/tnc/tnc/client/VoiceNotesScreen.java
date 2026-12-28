package com.tnc.tnc.client;

import com.tnc.tnc.client.ui.ArcaneGui;
import com.tnc.tnc.library.LibraryRehearsal;
import com.tnc.tnc.magic.MagicStone;
import com.tnc.tnc.magic.MagicStoneData;
import com.tnc.tnc.magic.free.ElementalRuntime;
import com.tnc.tnc.network.MagicStoneActionPacket;
import com.tnc.tnc.network.MagicStoneNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import com.tnc.tnc.library.LibraryCatalog;

public final class VoiceNotesScreen extends Screen {
    private static final net.minecraft.resources.ResourceLocation PAPER =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","textures/gui/library/folio.png");
    private record Leaf(String volume, LibraryCatalog.Entry text) {}
    private static final java.util.Map<String,Leaf> BOOKS = index();
    private static java.util.Map<String,Leaf> index(){
        var result=new java.util.LinkedHashMap<String,Leaf>();
        for(String v:LibraryCatalog.volumes()) if(!v.equals("tutorial") && LibraryCatalog.usesVoice(v))
            for(var e:LibraryCatalog.entries(v)) result.putIfAbsent(e.spell(),new Leaf(v,e));
        for(var element:com.tnc.tnc.magic.Element.values())
            for(var e:LibraryCatalog.entries("tutorial",element.id())) result.putIfAbsent(e.spell(),new Leaf("tutorial",e));
        return result;
    }
    private int bottom,rows,scroll,limit;
    private boolean first=true;
    private final Screen parent;
    private String draft;
    private List<String> collection=List.of(), slots=List.of();
    private AbstractButton recordButton;
    private EditBox entry;
    private int page,slot,left,top,panel,gutter;
    public VoiceNotesScreen(Screen parent,String prepared){
        super(Component.literal("魔法笔记"));
        this.parent=parent;
        draft=prepared==null?"":prepared;
    }
    private void choose(String text){
        entry.setValue(text);
        entry.moveCursorToStart();
        scroll=0;
    }
    @Override protected void init(){
        var data=MagicStone.getOrNull(minecraft.player);
        collection=data==null?List.of():data.voiceCollection();
        slots=slotSnapshot(data);
        panel=Math.min(840,width-12);
        int h=Math.min(530,height-10);
        top=(height-h)/2;bottom=top+h;
        left=(width-panel)/2;
        gutter=left+panel*3/10;
        int end=left+panel-12;
        rows=Math.max(1,(h-106)/19);
        page=Math.min(page,Math.max(0,(collection.size()-1)/rows));
        if(first && draft.isBlank()&&!collection.isEmpty())draft=collection.get(0);
        first=false;
        int bar=bottom-31, field=left+13;
        entry=addRenderableWidget(new EditBox(font,field+4,bar+4,end-field-199,14,Component.literal("调配咒词")));
        entry.setBordered(false);
        entry.setMaxLength(128);
        entry.setValue(draft);
        entry.setResponder(value->{draft=value;scroll=0;if(recordButton!=null)recordButton.active=collection.contains(draft);});
        for(int i=page*rows;i<Math.min(collection.size(),(page+1)*rows);i++){
            var phrase=collection.get(i);
            button(left+12,top+31+i%rows*19,gutter-left-18,phrase,()->choose(phrase));
        }
        button(left+12,bottom-73,18,"‹",()->changePage(-1));
        button(gutter-24,bottom-73,18,"›",()->changePage(1));
        int step=(panel-24)/9;
        for(int i=0;i<9;i++){
            int n=i;
            button(left+12+i*step,bottom-52,step-2,(i+1)+" "+(slots.get(i).isBlank()?"·":slots.get(i)),()->{
                slot=n;rebuildWidgets();
            }).active=n!=slot;
        }
        button(end-190,bar,44,"收藏",()->send(MagicStoneActionPacket.Action.COLLECT_VOICE_NOTE));
        button(end-144,bar,40,"移除",()->send(MagicStoneActionPacket.Action.REMOVE_VOICE_NOTE));
        button(end-102,bar,30,"读槽",()->choose(slots.get(slot)));
        button(end-70,bar,38,"装入"+(slot+1),()->send(MagicStoneActionPacket.Action.SET_VOICE_NOTE));
        button(end-30,bar,30,"合卷",this::onClose);
        recordButton=button(end-113,top+12,50,"录音",()->{if(collection.contains(draft))minecraft.setScreen(new com.tnc.tnc.magic.free.client.EchoScreen(this,draft));});recordButton.active=collection.contains(draft);
        button(end-61,top+12,26,"↑",()->scroll=Math.max(0,scroll-5));
        button(end-32,top+12,26,"↓",()->scroll=Math.min(limit,scroll+5));
    }
    private record Row(net.minecraft.util.FormattedCharSequence text,int ink){}
    private void paragraph(List<Row> rows,String text,int color,int w){
        for(var line:font.split(Component.literal(text),w)) rows.add(new Row(line,color));
    }
    private String key(String text){
        if(text.contains("{voice}"))for(var mapping:minecraft.options.keyMappings)
            if(mapping.getName().equals("key.tnc.free_magic_chant"))
                return text.replace("{voice}",mapping.isUnbound()?"吟唱键":mapping.getTranslatedKeyMessage().getString());
        return text;
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){
        if(x<gutter)changePage(delta>0?-1:1);
        else scroll=Math.max(0,Math.min(limit,scroll+(delta>0?-3:3)));
        return true;
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        ArcaneGui.proportionalFrame(g,left,top,panel,bottom-top);
        int end=left+panel-12;
        g.drawString(font,"魔法笔记",left+14,top+16,ArcaneGui.GOLD);
        g.drawCenteredString(font,(page+1)+" / "+Math.max(1,(collection.size()+rows-1)/rows),(left+gutter)/2,bottom-69,ArcaneGui.DIM);
        if(collection.isEmpty())g.drawString(font,"卷页空白",left+13,top+38,ArcaneGui.DIM);
        g.drawString(font,"Alt + 1–9",gutter+6,top+16,ArcaneGui.CYAN);
        g.fill(left+12,bottom-32,end-195,bottom-15,0xff101923);
        g.fill(left+12,bottom-16,end-195,bottom-15,ArcaneGui.GOLD);
        int py=top+30,ph=bottom-56-py,pw=end-gutter;
        g.blit(PAPER,gutter,py,pw,ph,512f,22f,500,632,1024,680);
        int pad=Math.max(13,pw/16),x=gutter+pad,w=pw-2*pad;
        var leaf=BOOKS.get(draft.strip());
        int teal=0xff176376,ink=0xff39261d,brown=0xff795031;
        var body=new java.util.ArrayList<Row>();
        String title="调配手记";
        var player=minecraft.player;
        if(leaf!=null){
            var e=leaf.text();
            title=LibraryCatalog.title(leaf.volume())+"  ·  "+e.title();
            if(!leaf.volume().equals("tutorial")) paragraph(body,LibraryRehearsal.capacity(player,leaf.volume(),e.spell()),brown,w);
            paragraph(body,"收藏后可录入自己的读音与附加词。",brown,w);
            paragraph(body,"§l咏唱词",teal,w);
            paragraph(body,e.spell(),teal,w);
            paragraph(body,"§l施法",teal,w);
            paragraph(body,key(e.use()),ink,w);
            paragraph(body,"§l旁注",teal,w);
            paragraph(body,key(e.notes()),ink,w);
        }else if(!draft.isBlank()){
            paragraph(body,draft,teal,w);
            paragraph(body,LibraryRehearsal.read(player,ElementalRuntime.context(player).id(),draft),ink,w);
            paragraph(body,LibraryRehearsal.modifiers(player,draft),brown,w);
        }else paragraph(body,"翻开书库的元素术典，选「记入笔记」。也可在下方写入自己的咒句，选中一格，再按「装入」。",brown,w);
        g.drawString(font,font.plainSubstrByWidth("§l"+title,w),x,py+10,brown,false);
        g.fill(x,py+23,x+w,py+24,0x857f5c32);
        g.fill(x,py+23,x+w/7,py+24,teal);
        int step=ph>198?14:11;
        int visible=Math.max(1,(ph-36)/step);
        limit=Math.max(0,body.size()-visible);scroll=Math.min(scroll,limit);
        for(int i=0;i<visible&&scroll+i<body.size();i++){
            var r=body.get(i+scroll);g.drawString(font,r.text(),x,py+29+i*step,r.ink(),false);
        }
        if(limit>0){
            int y=py+29+(ph-51)*scroll/limit;
            g.fill(x+w+3,y,x+w+5,y+12,teal);
        }
        super.render(g,mx,my,partial);
    }
    private void changePage(int offset) {
        page = Math.max(0, Math.min((collection.size() - 1) / rows, page + offset));
        rebuildWidgets();
    }

    private void send(MagicStoneActionPacket.Action action) {
        MagicStoneNetwork.CHANNEL.sendToServer(new MagicStoneActionPacket(action, draft, slot));
    }

    private static List<String> slotSnapshot(MagicStoneData data) {
        return data == null ? List.of() : java.util.stream.IntStream.range(0, MagicStoneData.VOICE_SLOTS)
                .mapToObj(data::voiceNote).toList();
    }

    @Override public void tick() {
        var data = MagicStone.getOrNull(minecraft.player);
        if (data != null && (!collection.equals(data.voiceCollection()) || !slots.equals(slotSnapshot(data)))) rebuildWidgets();
    }

    private AbstractButton button(int x, int y, int width, String label, Runnable action) {
        return addRenderableWidget(new AbstractButton(x, y, width, 16, Component.literal(label)) {
            @Override public void onPress() { action.run(); }
            @Override protected void updateWidgetNarration(NarrationElementOutput output) {
                defaultButtonNarrationText(output);
            }
            @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
                boolean hover = active && (isHoveredOrFocused() || label.equals(draft));
                graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(),
                        hover ? 0xFF574329 : active ? 0xFF302820 : 0xFF47351E);
                graphics.fill(getX(), (getY() + getHeight()) - 1, getX() + getWidth(), (getY() + getHeight()), ArcaneGui.GOLD);
                graphics.drawCenteredString(font, font.plainSubstrByWidth(label, getWidth() - 4),
                        getX() + getWidth() / 2, getY() + 4, ArcaneGui.TEXT);
            }
        });
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
