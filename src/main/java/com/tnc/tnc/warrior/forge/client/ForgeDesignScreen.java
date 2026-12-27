package com.tnc.tnc.warrior.forge.client;

import com.tnc.tnc.warrior.forge.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ForgeDesignScreen extends Screen {
    private static final int GOLD=0xff783d21, PAPER=0xff202f38, MUTED=0xff50473c;
    private static final int[] INK={MUTED,0xff443f36,0xff18624e,0xff225683,0xff693f79,0xff953822};
    private final BlockPos pos;
    private final ResourceLocation current;
    private final boolean bench;
    private final String station;
    private List<ForgeWeaponCatalog.Entry> matches=List.of();
    private ForgeWeaponCatalog.Entry chosen;
    private int x,y,w,h,page,group,rank,slot=-1;
    private int cardW,cardH,cardY,stride;
    private double slide,pressX,start;
    private long lastFrame;
    private boolean held,dragged;
    private final java.util.function.Consumer<ForgeWeaponCatalog.Entry> order;
    private final ForgeMaterial alloy;
    private final Map<ResourceLocation,ItemStack> previews=new HashMap<>();
    private static final int BLUE=0xff254860, SEAL=0xff953822;
    private static final ResourceLocation FOLIO=WarriorForgeContent.id("textures/gui/forge_folio.png");
    private static final ResourceLocation LEAF=WarriorForgeContent.id("textures/gui/forge_leaf.png");
    private static void paper(GuiGraphics g,ResourceLocation art,int x,int y,int w,int h){
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(art,x,y,w,h,0f,0f,1,1,1,1);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }
    ForgeDesignScreen(ForgeWeaponCatalog.Entry selected,ForgeMaterial material,
                      java.util.function.Consumer<ForgeWeaponCatalog.Entry> callback) {
        super(Component.literal("矮人工坊"));
        pos=null;
        current=selected.id();
        station="矮人工坊";
        bench=false;
        order=callback;
        alloy=material;
    }
    private static Set<ResourceLocation> learned=Set.of();
    private int seller=-1;
    private long coins;
    static boolean known(ForgeWeaponCatalog.Entry entry){
        return ForgeBlueprints.basic(entry) || learned.contains(entry.id());
    }
    public static void library(ForgeDesignNetwork.Library msg){
        learned=Set.copyOf(msg.learned());
        if(msg.seller()>=0)Minecraft.getInstance().setScreen(new ForgeDesignScreen(msg));
    }
    private ForgeDesignScreen(ForgeDesignNetwork.Library msg){
        super(Component.literal("铁匠铺图纸"));
        station="铁匠铺 · 钱袋 "+msg.balance()+" 铜";
        seller=msg.seller();
        coins=msg.balance();
        order=null;
        alloy=ForgeMaterial.BASE;
        current=WarriorForgeContent.id("yue_bronze_jian");
        pos=null;
        bench=false;
    }
    private String query="";
    private Button confirm;
    private ItemStack source=ItemStack.EMPTY;

    private ForgeDesignScreen(BlockPos pos,ResourceLocation current) {
        super(Component.literal("石砧工坊"));
        this.pos=pos;
        order=null;
        alloy=ForgeMaterial.BASE;
        this.current=current;
        var state=Minecraft.getInstance().level.getBlockState(pos);
        bench=state.is(WarriorForgeContent.BLANK_BENCH);
        station=state.getBlock().getName().getString();
    }
    public static void open(BlockPos pos,ResourceLocation current) {
        Minecraft.getInstance().setScreen(new ForgeDesignScreen(pos,current));
    }
    private Button button(int dx,int dy,int width,String text,Runnable run) {
        return addRenderableWidget(new Button(x+dx,y+dy,width,18,Component.literal(text),b->run.run(),supplier->supplier.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
                int tone=!active?0xff857b68:isHoveredOrFocused()?SEAL:BLUE;
                if(isHoveredOrFocused() && active)g.fill(getX(),getY()+1,getX()+getWidth(),getY()+17,0x1a914421);
                g.fill(getX()+3,getY()+16,getX()+getWidth()-3,getY()+17,tone);
                centered(g,getMessage().getString(),getX()+getWidth()/2,getY()+5,getWidth()-4,tone);
            }
        });
    }
    private void filter() {
        var groups=ForgeWeaponCatalog.Group.values();
        String key=query.strip().toLowerCase(Locale.ROOT);
        matches=ForgeWeaponCatalog.ordered().stream().filter(e->!bench || e.rank()>0)
                .filter(e->seller<0 || (!known(e) && ForgeBlueprints.price(e.rank())>0))
                .filter(e->group==0 || e.group()==groups[group-1])
                .filter(e->rank==0 || e.rank()==rank)
                .filter(e->key.isEmpty() || (seller<0 && !known(e) ? key.equals("?") || key.equals("？")
                        : e.title().getString().toLowerCase(Locale.ROOT).contains(key)||e.id().toString().contains(key)))
                .sorted(Comparator.comparingInt(e->e.id().equals(current)?-1:e.rank()==0?6:e.rank())).toList();
        page=Math.min(page,Math.max(0,matches.size()-1));
        slide=page;held=false;
    }
    private void turn(int by){
        if(!matches.isEmpty())page=Math.max(0,Math.min(matches.size()-1,page+by));
    }
    private void select(){
        if(matches.isEmpty())return;
        if(seller<0 && !known(matches.get(page))){
            minecraft.player.displayClientMessage(Component.literal(ForgeBlueprints.hint(matches.get(page).rank())),true);
            return;
        }
        if(order!=null){order.accept(matches.get(page));return;}
        chosen=matches.get(page);
        rebuildWidgets();
    }
    private void list(){chosen=null;slot=-1;source=ItemStack.EMPTY;rebuildWidgets();}
    @Override protected void init() {
        w=Math.min(396,width-12);
        h=chosen==null ? Math.min(364,height-6) : 210;
        cardH=h-58;
        cardW=Math.min(Math.min(width-84,248),Math.max(168,cardH*4/5));
        stride=cardW+18;
        x=(width-w)/2;y=(height-h)/2;
        if(chosen!=null) {
            button(10,h-29,64,"‹ 重选",this::list);
            if(seller>=0){
                int price=ForgeBlueprints.price(chosen.rank());
                confirm=button(w-126,h-29,116,"购买并研习 · "+price+" 铜",()->{
                    ForgeNamingNetwork.CHANNEL.sendToServer(new ForgeDesignNetwork.Buy(seller,chosen.id()));
                    onClose();
                });
                confirm.active=coins>=price && !known(chosen);
                return;
            }
            if(bench && chosen.rank()>1) button(w-85,100,74,"选择旧武器",this::cycle);
            confirm=button(w-115,h-29,105,bench?"确认制胚":action(),this::commit);
            return;
        }
        cardY=y+33;
        var box=addRenderableWidget(new EditBox(font,x+15,y+12,w-178,12,Component.literal("兵器名")));
        box.setBordered(false);
        box.setTextColor(BLUE);
        box.setHint(Component.literal("搜索兵器名 / ID").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        box.setValue(query);
        box.setResponder(value->{query=value;page=0;filter();});
        var groups=ForgeWeaponCatalog.Group.values();
        button(w-157,7,79,group==0?"全部兵类 ›":groups[group-1].title+" ›",()->{
            group=(group+1)%(groups.length+1);page=0;rebuildWidgets();});
        button(w-74,7,64,rank==0?"全部等级 ›":rank+"级 ›",()->{
            rank=(rank+1)%6;page=0;rebuildWidgets();});
        filter();
    }
    private String action(){
        return hearth() && !minecraft.player.getMainHandItem().isEmpty()?"确认投炉":"选定图样";
    }
    private boolean hearth(){return minecraft.level.getBlockState(pos).is(WarriorForgeContent.HEARTH);}
    private void cycle(){
        var inv=minecraft.player.getInventory();
        for(int n=1;n<=36;n++){
            int i=(slot+n)%36;
            if(BlankBenchBlock.source(inv.getItem(i),chosen.rank())){
                slot=i;source=inv.getItem(i).copy();return;
            }
        }
        slot=-1;source=ItemStack.EMPTY;
    }
    private void commit(){
        if(bench) ForgeNamingNetwork.CHANNEL.sendToServer(new ForgeDesignNetwork.Make(pos,chosen.id(),slot,source));
        else ForgeNamingNetwork.CHANNEL.sendToServer(new ForgeDesignNetwork.Select(pos,chosen.id()));
        onClose();
    }
    private boolean onDeck(double my){return chosen==null && my>=cardY && my<cardY+cardH;}
    @Override public boolean mouseClicked(double mx,double my,int key){
        if(key==0 && onDeck(my) && !matches.isEmpty()){
            setFocused(null);
            held=true; dragged=false; pressX=mx; start=slide;
            return true;
        }
        return super.mouseClicked(mx,my,key);
    }
    @Override public boolean mouseDragged(double mx,double my,int key,double dx,double dy){
        if(held && key==0){
            dragged|=Math.abs(mx-pressX)>4;
            slide=Math.max(0,Math.min(matches.size()-1,start+(pressX-mx)/stride));
            return true;
        }
        return super.mouseDragged(mx,my,key,dx,dy);
    }
    @Override public boolean mouseReleased(double mx,double my,int key){
        if(held && key==0){
            held=false;
            double delta=pressX-mx;
            if(dragged || Math.abs(delta)>4){
                int steps=(int)Math.round(delta/stride);
                if(steps==0 && Math.abs(delta)>16)steps=delta>0?1:-1;
                turn(steps);
            }else if(onDeck(my)){
                double offset=mx-width/2;
                if(Math.abs(offset)>cardW/2)turn(offset>0?1:-1);
                else if(Math.abs(slide-page)<.25)select();
            }
            return true;
        }
        return super.mouseReleased(mx,my,key);
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta){
        if(chosen==null && !held && delta!=0)turn(delta>0?-1:1);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(chosen!=null && key==256){list();return true;}
        if(order!=null && key==256){order.accept(null);return true;}
        if(chosen==null && !held){
            if(key==257 || key==335){select();return true;}
            if(!(getFocused() instanceof EditBox) && (key==263 || key==262)){
                turn(key==263?-1:1);return true;
            }
        }
        return super.keyPressed(key,scan,mods);
    }
    private void text(GuiGraphics g,String label,int dx,int dy,int color){
        g.drawString(font,label,x+dx,y+dy,color,false);
    }
    private void centered(GuiGraphics g,String label,int cx,int top,int room,int color){
        float scale=Math.min(1f,room/(float)Math.max(1,font.width(label)));
        var pose=g.pose();
        pose.pushPose();
        pose.translate(cx,top+(1-scale)*4,0);
        pose.scale(scale,scale,1);
        g.drawString(font,label,-font.width(label)/2,0,color,false);
        pose.popPose();
    }
    private record Part(ItemStack icon,int count,String hint) {}
    private int pointerX,pointerY;
    private List<Component> materialTip;
    private final Map<Integer,List<ForgeWeaponCatalog.Entry>> donors=new HashMap<>();

    private Part part(Item item,int count,String hint){
        if(item==null || item==Items.AIR)return new Part(new ItemStack(Items.BARRIER),count,"材料未加载 · "+hint);
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
        return new Part(previews.computeIfAbsent(id,key->item.getDefaultInstance()),count,hint);
    }
    private Part donor(int rank){
        var choices=donors.computeIfAbsent(rank,key->ForgeWeaponCatalog.ordered().stream()
                .filter(e->e.rank()==key && known(e)).toList());
        if(choices.isEmpty())return part(Items.BARRIER,1,"缺少"+rank+"级战士武器");
        var sample=choices.get((int)((net.minecraft.Util.getMillis()/2000)%choices.size()));
        return part(sample.item(),1,"任意"+rank+"级战士武器，确认时手动选择并消耗");
    }
    private List<Part> materials(ForgeWeaponCatalog.Entry e){
        List<Part> parts=new ArrayList<>(4);
        int r=e.rank();
        if(bench){
            if(r>1)parts.add(donor(r-1));
            parts.add(part(BlankBenchBlock.metal(r),BlankBenchBlock.metalCount(r),"制胚金属"));
            for(var t:BlankBenchBlock.trophies(r))parts.add(part(t.item(),t.count(),t.boss()+"首领材料合成 · "+t.name()));
        }else if(order!=null){
            ForgeBenchOrders.requirements(e.id(),alloy).forEach((item,n)->parts.add(part(item,n,item==Items.IRON_INGOT && e.rank()==1?"可用一级胚替代，优先扣胚":"每件代工用料 · 放入材料仓")));
        }else{
            var main=minecraft.player.getMainHandItem();
            boolean spirit=WarriorForgeContent.id("spirit_iron").equals(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(main.getItem()));
            if(r==1 && main.is(WarriorForgeContent.CORES[1]))parts.add(part(WarriorForgeContent.CORES[1],1,"代替一级开炉铁锭"));
            else {
                Item metal=spirit?BlankBenchBlock.metal(4):Items.IRON_INGOT;
                parts.add(part(metal,e.pattern().iron,"赤膛炉用料"));
                if(e.blank()!=null)parts.add(part(e.blank(),1,"在制胚台制作"));
                if(spirit && WarriorForgeClient.personalMaterial==ForgeMaterial.RADIANT)
                    parts.add(part(BlankBenchBlock.metal(5),2,"曜纹复合坯追加用料"));
            }
            parts.add(part(ForgeCommission.grip(e.pattern()),1,"装配座使用 · "+ForgeGuidePages.gripRecipe(e.pattern())));
        }
        return parts;
    }
    private void framed(GuiGraphics g,Part part,int left,int top,int width,int height){
        boolean hover=!held && pointerX>=left && pointerX<left+width && pointerY>=top && pointerY<top+height;
        int edge=hover?SEAL:0xff48606a;
        g.fill(left,top,left+width,top+height,hover?0xfff9eac3:0xffd7cbaa);
        g.renderOutline(left,top,width,height,edge);
        g.fill(left+1,top+1,left+width-1,top+2,0xffafa382);
        g.fill(left+2,top+height-2,left+width-1,top+height-1,0xfff6e9c6);
        boolean label=width>height;
        int side=Math.min(16,height-4);
        var pose=g.pose();
        pose.pushPose();
        pose.translate(left+(height-side)/2f,top+(height-side)/2f,0);
        pose.scale(side/16f,side/16f,1);
        g.renderItem(part.icon(),0,0);
        pose.popPose();
        if(label)centered(g,Integer.toString(part.count()),left+(height+width-2)/2,top+height/2-4,width-height-2,edge);
        if(hover)materialTip=List.of(Component.empty().append(part.icon().getHoverName()).append(" ×"+part.count()),
                Component.literal(part.hint()).withStyle(net.minecraft.ChatFormatting.GOLD));
    }
    private void materialRow(GuiGraphics g,ForgeWeaponCatalog.Entry e,int cx,int cy,int room,int height){
        var parts=materials(e);
        if(parts.isEmpty())return;
        int gap=4,cell=Math.min(height+16,(room+gap)/parts.size()-gap);
        int left=cx-(parts.size()*(cell+gap)-gap)/2;
        for(var part:parts){
            framed(g,part,left,cy-height/2,cell,height);
            left+=cell+gap;
        }
    }
    private void card(GuiGraphics g,int index,int cx,float distance){
        var e=matches.get(index);
        float scale=1f-.24f*Math.min(1f,distance);
        int cw=Math.round(cardW*scale),ch=Math.round(cardH*scale);
        int left=cx-cw/2,top=cardY+(cardH-ch)/2;
        paper(g,FOLIO,left,top,cw,ch);
        int room=cw*81/100;
        boolean hidden=seller<0 && !known(e);
        String type=hidden?e.rank()+"级":e.group().title+" · "+(e.rank()==0?"通用":e.rank()+"级");
        centered(g,"兵器谱   "+String.format(Locale.ROOT,"%03d",index+1),cx-cw/4,top+ch*5/100-4,cw/3,BLUE);
        centered(g,type,cx+cw/5,top+ch*5/100-4,cw*39/100,SEAL);
        int c=top+ch*10/100,d=top+ch*76/100;
        var pose=g.pose();
        if(hidden){
            pose.pushPose();
            pose.translate(cx,(c+d)/2,0);
            float scaleMark=(d-c)/17f;
            pose.scale(scaleMark,scaleMark,1);
            g.drawString(font,"?",-font.width("?")/2,-4,BLUE,false);
            pose.popPose();
            centered(g,"???",cx,top+ch*816/1000-4,cw*46/100,PAPER);
            centered(g,ForgeBlueprints.hint(e.rank()),cx,top+ch*92/100-4,room,SEAL);
            return;
        }
        int side=Math.min(room,d-c)-4;
        g.enableScissor(cx-room/2,c,cx+room/2,d);
        pose.pushPose();
        pose.translate(cx,(c+d)/2,0);
        if(e.rank()>0 && e.group()!=ForgeWeaponCatalog.Group.BOW)
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(23));
        pose.scale(side/16f,side/16f,1);
        g.renderItem(previews.computeIfAbsent(e.id(),id->e.newStack()),-8,-8);
        pose.popPose();
        g.disableScissor();
        centered(g,e.title().getString(),cx,top+ch*816/1000-4,cw*46/100,PAPER);
        if(!known(e)){
            String line="图纸售价   "+ForgeBlueprints.price(e.rank())+" 铜";
            centered(g,line,cx,top+ch*92/100-4,room,SEAL);
        }else materialRow(g,e,cx,top+ch*92/100,room,Math.min(22,Math.max(12,ch*11/100)));
    }
    private void deck(GuiGraphics g,int mx,int my){
        long now=net.minecraft.Util.getMillis();
        if(!held)slide+=(page-slide)*(1-Math.exp(-Math.min(100,now-lastFrame)/65.0));
        lastFrame=now;
        if(Math.abs(slide-page)<.001 && !held)slide=page;
        int mid=(int)Math.round(slide),radius=1;
        int from=Math.max(0,mid-radius),to=Math.min(matches.size()-1,mid+radius);
        for(int i=from;i<=to;i++){
            int cx=width/2+(int)Math.round((i-slide)*stride);
            if(cx+cardW/2<0 || cx-cardW/2>width)continue;
            card(g,i,cx,(float)Math.abs(i-slide));
        }
        if(matches.isEmpty()){
            g.drawCenteredString(font,seller>=0?"当前分类没有待购图纸":"没有匹配的兵器，试试其他等级或类别",width/2,cardY+cardH/2,0xffffeac5);return;
        }
        for(int sign:new int[]{-1,1}){
            if(sign<0?page==0:page==matches.size()-1)continue;
            int cx=width/2+sign*(cardW/2+11),cy=cardY+cardH/2;
            boolean hover=onDeck(my) && (mx-width/2)*sign>cardW/2;
            for(int i=-6;i<=6;i++){
                int u=cx+sign*(3-Math.abs(i));
                g.fill(u-2,cy+i-1,u+3,cy+i+2,0xff473221);
            }
            for(int i=-6;i<=6;i++){
                int u=cx+sign*(3-Math.abs(i));
                g.fill(u-1,cy+i,u+2,cy+i+1,hover?0xffffbf60:0xffffefca);
            }
        }
        g.drawCenteredString(font,station+"     "+(mid+1)+" / "+matches.size()+"     左右翻页  ·  点击选定"+(order!=null?"  Esc 返回":""),width/2,cardY+cardH+5,0xffffefd0);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        pointerX=mx;pointerY=my;materialTip=null;
        if(chosen==null){
            paper(g,LEAF,x,y+1,w,29);
            g.fill(x+13,y+23,x+w-165,y+24,0xff8e7758);
            deck(g,mx,my);
        }else{
            paper(g,LEAF,x,y,w,h);
            text(g,station+"   /   "+(seller>=0?"确认购图":bench?"配料制胚":"锻造准备"),15,11,BLUE);
            detail(g);
        }
        super.render(g,mx,my,partial);
        if(chosen!=null && !source.isEmpty() && mx>=x+10 && mx<x+w-90 && my>=y+98 && my<y+120)
            g.renderTooltip(font,source,mx,my);
        else if(materialTip!=null)g.renderComponentTooltip(font,materialTip,mx,my);
    }
    private void detail(GuiGraphics g){
        int r=chosen.rank();
        g.fill(x+10,y+29,x+w-10,y+61,0x20614c2c);
        g.renderItem(chosen.newStack(),x+17,y+37);
        text(g,chosen.title().getString(),42,34,PAPER);
        text(g,(r==0?"通用":r+"级")+"  /  "+chosen.group().title,42,47,INK[r]);
        if(seller>=0){
            int price=ForgeBlueprints.price(r);
            g.renderItem(new ItemStack(WarriorForgeContent.BLUEPRINT),x+14,y+73);
            text(g,"图纸售价   "+price+" 铜",40,77,GOLD);
            text(g,"购买后永久学会此武器的制作方法，可亲手锻造或委托矮人。",15,103,PAPER);
            text(g,"材料和成品需另行制作。",15,122,MUTED);
            text(g,coins>=price?"购买后钱袋余额   "+(coins-price)+" 铜":"钱袋还差 "+(price-coins)+" 铜",15,147,coins>=price?INK[2]:SEAL);
            return;
        }
        if(bench){
            var p=minecraft.player;
            var inv=p.getInventory();
            var metal=BlankBenchBlock.metal(r);
            int count=inv.items.stream().filter(s->s.is(metal)).mapToInt(ItemStack::getCount).sum();
            int want=BlankBenchBlock.metalCount(r);
            framed(g,part(metal,want,"制胚金属"),x+12,y+69,19,19);
            text(g,metal.getDescription().getString()+"  "+count+" / "+want,34,75,count>=want?INK[2]:SEAL);
            if(r>1){
                int line=65;
                for(var t:BlankBenchBlock.trophies(r)) {
                    var item=t.item();
                    int have=item==null || item==net.minecraft.world.item.Items.AIR ? 0 : inv.items.stream()
                            .filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();
                    framed(g,part(item,t.count(),t.boss()+"首领材料合成 · "+t.name()),x+111,y+line,16,16);
                    text(g,t.boss()+" · "+t.name()+"  "+have+"/"+t.count(),131,line+4,have>=t.count()?INK[2]:SEAL);
                    line+=17;
                }
                if(slot>=0 && !ItemStack.matches(inv.getItem(slot),source)){slot=-1;source=ItemStack.EMPTY;}
                framed(g,slot>=0?new Part(source,1,"将消耗此武器"):donor(r-1),x+12,y+99,19,19);
                text(g,slot<0?"请选择一把"+(r-1)+"级战士武器":font.plainSubstrByWidth(source.getHoverName().getString()+" · 槽位 "+(slot+1),w-130),34,105,PAPER);
                text(g,"旧武器及其强化将永久消耗，悬停可检查属性。",12,128,SEAL);
                text(g,"制胚后，开炉另需铁料 ×"+chosen.pattern().iron,12,143,MUTED);
            }else text(g,"一级可直接用铁锭开炉，或在这里预制铁胚。",12,106,MUTED);
            confirm.active=BlankBenchBlock.plan(p,r,slot)!=null;
            framed(g,part(WarriorForgeContent.CORES[r],1,"制胚产物"),x+12,y+155,19,19);
            text(g,"产出   "+r+"级武器胚 ×1",34,162,GOLD);
        }else{
            materialRow(g,chosen,x+w/2,y+76,w-36,22);
            boolean basic=r==1 && minecraft.player.getMainHandItem().is(WarriorForgeContent.CORES[1]);
            text(g,basic?"开炉用料   /   1级武器胚 ×1":"开炉用料   /   铁锭或灵纹铁 ×"+chosen.pattern().iron+chosen.extraCost(),12,93,GOLD);
            text(g,r>1?"先在制胚台消耗任意"+(r-1)+"级战士武器制作武器胚。":r==1?"一级可持预制铁胚代替铁锭。":"通用武器按图样直接使用铁料。",12,108,PAPER);
            text(g,"赤膛炉   ›   风箱   ›   锻砧   ›   淬火槽   ›   装配座",12,125,MUTED);
            text(g,ForgeGuidePages.gripRecipe(chosen.pattern()),12,142,PAPER);
            text(g,hearth()?"持胚或铁料可直接投炉，空手只记录图样。":"选定后携带相应工件右键此工位。",12,160,INK[2]);
        }
    }
    @Override public boolean isPauseScreen(){return false;}
}
