package com.tnc.tnc.adventure.client;

import com.tnc.tnc.adventure.AdventureProfile;
import com.tnc.tnc.adventure.ContractCatalog;
import com.tnc.tnc.adventure.InventoryTransaction;
import com.tnc.tnc.journey.CommissionRanks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

final class CounterIllustrations {
    static final ResourceLocation SEALS = texture("guild_seals");
    private static final ResourceLocation DIAGRAM = texture("crafting_diagram");
    private static final ResourceLocation DISPLAY = texture("furniture_display");
    private static final int[] RANK_METAL = {0xffa6cdb3,0xff91d5de,0xffa8c6fc,0xffffd890,0xffe1b9ff,0xffffb2ce,0xff97eac3};
    private static final int[] RANK_WAX = {0xff354e43,0xff284c57,0xff314a76,0xff674523,0xff523b69,0xff673647,0xff30574b};

    private CounterIllustrations() {}

    private static ResourceLocation texture(String name){
        return ResourceLocation.fromNamespaceAndPath("tnc","textures/gui/counter/"+name+".png");
    }

    static void emphasis(GuiGraphics g,Font font,String title,int x,int y,int maxWidth,float scale,int ink){
        var caption=Component.literal(title).withStyle(ChatFormatting.BOLD);
        float factor=Math.min(scale,maxWidth/(float)Math.max(1,font.width(caption)));
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(factor,factor,1);
        g.drawString(font,caption,0,0,ink,false);
        g.pose().popPose();
    }

    static void item(GuiGraphics g,ItemStack stack,int cx,int cy,float size){
        if(stack.isEmpty())return;
        g.pose().pushPose();
        g.pose().translate(cx-size/2,cy-size/2,0);
        g.pose().scale(size/16,size/16,1);
        g.renderItem(stack,0,0);
        g.pose().popPose();
    }

    static void ranks(GuiGraphics g,Font font,AdventureProfile profile,int x,int y,int width,int height){
        int rank=profile.rank(),next=rank+1;
        int rail=Math.max(104,(int)(width*.38));
        int cardEnd=x+rail, right=cardEnd+16, end=x+width;
        int cardHeight=Math.max(78,Math.min(height,132)), sealSize=Math.min(cardHeight-42,77);
        int rim=RANK_METAL[rank], wax=RANK_WAX[rank];
        g.fillGradient(x,y,cardEnd,y+cardHeight,wax,0xff2b2925);
        g.renderOutline(x,y,rail,cardHeight,0xff8e6f4d);
        g.renderOutline(x+3,y+3,rail-6,cardHeight-6,rim);
        g.blit(SEALS,x+(rail-sealSize)/2,y+5,sealSize,sealSize,rank*128f,0f,128,128,1024,128);
        String title=CommissionRanks.title(rank);
        int ty=y+sealSize+5;
        int titleWidth=(int)(font.width(Component.literal(title).withStyle(ChatFormatting.BOLD))*2.3f);
        emphasis(g,font,title,x+(rail-titleWidth)/2,ty,rail-12,2.3f,rim);
        g.drawCenteredString(font,"协会职称",x+rail/2,ty+24,0xffe9d1a7);
        if(next>CommissionRanks.maxRank()){
            emphasis(g,font,"已达最高职称",right,y+12,end-right,1.5f,CounterStyle.INK);
            progress(g,font,right,y+52,end-right,"冒险等级",profile.level(),profile.level(),rim,wax);
            progress(g,font,right,y+76,end-right,"声望",profile.reputation(),profile.reputation(),rim,wax);
            return;
        }
        emphasis(g,font,"晋升 · "+CommissionRanks.title(next),right,y+11,end-right,1.52f,RANK_WAX[next]);
        progress(g,font,right,y+36,end-right,"冒险等级",profile.level(),CommissionRanks.requiredLevel(next),rim,wax);
        progress(g,font,right,y+62,end-right,"协会声望",profile.reputation(),CommissionRanks.requiredReputation(next),rim,wax);
        if(cardHeight>=107){
            int step=(end-right-8)/CommissionRanks.maxRank();
            int track=y+102;
            g.fill(right+4,track,right+4+step*CommissionRanks.maxRank(),track+1,0xffac8d62);
            for(int i=0;i<=CommissionRanks.maxRank();i++){
                int dot=right+4+i*step;
                int color=i<=rank?RANK_WAX[i]:0xffb89b72;
                diamond(g,dot,track,i==rank?5:3,color);
            }
        }
    }

    static void progress(GuiGraphics g,Font font,int x,int y,int width,String label,int value,int required,int bright,int dark){
        g.drawString(font,label,x,y,CounterStyle.SOFT_INK,false);
        String count=value+" / "+required;
        g.drawString(font,count,x+width-font.width(count),y,CounterStyle.INK,false);
        g.fill(x,y+12,x+width,y+20,0xff4c3a2b);
        g.fill(x+1,y+13,x+width-1,y+19,0xffb39b75);
        int filled=(int)((width-2)*Math.min(1,required<=0?1:value/(double)required));
        if(filled>0)g.fillGradient(x+1,y+13,x+1+filled,y+19,bright,dark);
        for(int step=1;step<5;step++){
            int notch=x+step*width/5;
            g.fill(notch,y+13,notch+1,y+15,0x84624a33);
        }
        if(value>=required)diamond(g,x+width-2,y+16,3,bright);
    }

    private static void diamond(GuiGraphics g,int x,int y,int size,int color){
        for(int dy=-size;dy<=size;dy++){
            int half=size-Math.abs(dy);
            g.fill(x-half,y+dy,x+half+1,y+dy+1,color);
        }
    }

    static List<Component> recipe(GuiGraphics g,Font font,ItemStack result,List<ContractCatalog.Material> materials,
                                  int x,int y,int size,int mx,int my){
        g.blit(DIAGRAM,x,y,size,size,0f,0f,512,512,512,512);
        int cx=x+size/2,cy=y+size/2;
        item(g,result,cx,cy,size*.31f);
        List<Component> tooltip=List.of();
        double angleOffset=materials.size()==2?Math.PI:Math.PI*-.5;
        var player=Minecraft.getInstance().player;
        int half=size<112?9:11;
        for(int i=0;i<materials.size();i++){
            var material=materials.get(i);
            double angle=angleOffset+i*Math.PI*2/materials.size();
            int px=cx+(int)Math.round(Math.cos(angle)*size*.344),py=cy+(int)Math.round(Math.sin(angle)*size*.344);
            var matched=ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(material.id()));
            var stack=material.tag()?new ItemStack(Items.OAK_LOG):matched==null?ItemStack.EMPTY:new ItemStack(matched);
            int amount=player==null?0:InventoryTransaction.count(player.getInventory(),material);
            boolean ready=amount>=material.count();
            int border=ready?0xffa2c9b1:0xffdeb479;
            g.fill(px-half,py-half,px+half,py+half,0xff241d17);
            g.renderOutline(px-half,py-half,2*half,2*half,border);
            item(g,stack,px,py-1,size<112?12:16);
            String quantity="×"+material.count();
            int tw=font.width(quantity);
            g.fill(px+half-tw-2,py+half-4,px+half+1,py+half+6,ready?0xff2c5546:0xff68482f);
            g.drawString(font,quantity,px+half-tw-1,py+half-3,0xfffff2d3,false);
            if(mx>=px-half&&mx<=px+half&&my>=py-half&&my<=py+half+5){
                tooltip=List.of(material.tag()?Component.literal("符合配方的原木"):stack.getHoverName(),
                        Component.literal("背包 "+amount+" / "+material.count()).withStyle(ready?ChatFormatting.DARK_GREEN:ChatFormatting.GOLD));
            }
        }
        return tooltip;
    }

    static void showcase(GuiGraphics g,ItemStack stack,boolean furniture,int x,int y,int w,int h){
        if(w<20||h<20)return;
        g.blit(DISPLAY,x,y,w,h,0f,0f,384,240,384,240);
        g.enableScissor(x+4,y+3,x+w-4,y+h-4);
        int tilt=furniture?h*46/100:h*51/100;
        item(g,stack,x+w/2,y+tilt,Math.min(w*.57f,h*(furniture?.92f:.63f)));
        g.disableScissor();
    }
}
