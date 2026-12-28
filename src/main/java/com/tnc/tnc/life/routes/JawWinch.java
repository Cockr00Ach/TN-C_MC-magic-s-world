package com.tnc.tnc.life.routes;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.*;

final class JawWinch extends Item {
    JawWinch(){super(new Properties().stacksTo(1));}
    static int mode(RouteNodeEntity n){return Math.floorMod(n.getPersistentData().getInt("JawCam"),3);}
    static String label(int mode){
        return switch(mode){
            case 1 -> "硬颚 · 4 秒 · 36 M";
            case 2 -> "软颚 · 6 秒 · 24 M · 矿渣 +1";
            default -> "原颚 · 6 秒 · 24 M";
        };
    }
    static void adjust(ServerPlayer p,RouteNodeEntity n){
        if(n.kind()!=RouteKind.JAW||!n.mayUse(p)||p.isSpectator())return;
        if(!n.inventory.isEmpty()){
            p.displayClientMessage(Component.literal("先取净原料、成品与矿渣，再调换颚盘"),true);
            return;
        }
        int next=(mode(n)+1)%3;
        var tag=n.getPersistentData();
        tag.putInt("JawCam",next);
        tag.remove("RootStroke");
        n.progress=0;n.job="";n.status=label(next);n.setChanged();
        var l=p.serverLevel();
        l.sendBlockUpdated(n.getBlockPos(),n.getBlockState(),n.getBlockState(),2);
        l.playSound(null,n.getBlockPos(),SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.BLOCKS,.65f,.85f+next*.18f);
        p.displayClientMessage(Component.literal(n.status),true);
    }
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal("§a右击空仓裂颚粉碎机切换，绞盘可重复使用。"));
        for(int i=0;i<3;i++)lines.add(Component.literal("§7"+label(i)));
        lines.add(Component.literal("§7调和釜 · 颚芽培养片 + 藤筋 + 共鸣凝胶 → 异变棘刺 ×2"));
    }
}
