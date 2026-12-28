package com.tnc.tnc.life.routes;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** The seal carries only an address and revision. Contents remain in overworld SavedData. */
final class TreeSeal extends Item {
    static final int VIEW=1, STORE=2, TAKE=4, MANAGE=8, DEFAULT=VIEW|STORE|TAKE;
    private static final int[] MASK={DEFAULT,VIEW,VIEW|STORE,VIEW|TAKE,DEFAULT|MANAGE,0};
    private static final String[] LABEL={"共享存取","仅查看","查看与存入","查看与取出","共享存取与换叶","仅树主","封存移树"};
    TreeSeal(){super(new Properties().stacksTo(1));}
    static boolean permits(TreeLedger.Tree t,ServerPlayer p,int action){
        return t!=null&&!t.sealed&&!p.isSpectator()&&(t.owner.equals(p.getUUID())||
            (t.team&action)==action&&TreeLedger.allowed(p,t.owner));
    }
    private static int mode(ItemStack s){return s.hasTag()?Math.floorMod(s.getTag().getInt("Policy"),LABEL.length):0;}
    private static boolean signed(ItemStack s){return s.hasTag()&&s.getTag().hasUUID("TransferTree");}
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player player,InteractionHand hand){
        var s=player.getItemInHand(hand);
        if(!l.isClientSide&&!signed(s)){
            int next=(mode(s)+1)%LABEL.length;
            s.getOrCreateTag().putInt("Policy",next);
            player.displayClientMessage(Component.literal("树心封印 · "+LABEL[next]+" · 右击树干生效"),true);
        }
        return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
    }
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal(signed(s)?"§6已封存 · 右击原树或尚未开户的新树恢复":"§a"+LABEL[mode(s)]+" · 对空右击切换，对树干使用"));
        lines.add(Component.literal("§7仅树主可用。变更队伍权限、封存和复植会使旧叶失效。"));
    }
    static boolean restore(ServerPlayer p,RouteNodeEntity n,ItemStack s,TreeLedger ledger){
        if(!(s.getItem() instanceof TreeSeal)||!signed(s))return false;
        var data=n.getPersistentData();
        var t=ledger.trees.get(s.getTag().getUUID("TransferTree"));
        if(t==null||!t.sealed||!t.owner.equals(p.getUUID())||!n.mayUse(p)||p.isSpectator()
            ||s.getTag().getInt("Revision")!=t.revision
            ||data.hasUUID("TreeId")&&(!data.getUUID("TreeId").equals(t.id)||!t.pos.equals(n.getBlockPos())||!t.level.equals(TreeLedger.level(p.serverLevel())))){
            p.displayClientMessage(Component.literal("封印失效、并非树主或新树已有库存，未作变更"),true);
            return true;
        }
        t.level=TreeLedger.level(p.serverLevel());t.pos=n.getBlockPos();t.sealed=false;t.revision++;
        data.putUUID("TreeId",t.id);n.setChanged();ledger.setDirty();
        s.removeTagKey("TransferTree");s.removeTagKey("Revision");s.removeTagKey("Policy");
        p.displayClientMessage(Component.literal("树心已复苏 · 请重新绑定随身树叶"),true);
        return true;
    }
    static void apply(ServerPlayer p,RouteNodeEntity n,TreeLedger.Tree t,ItemStack s,TreeLedger ledger){
        if(!n.mayUse(p)||p.isSpectator()||!t.owner.equals(p.getUUID()))return;
        int mode=mode(s);
        if(mode==MASK.length){
            if(RootPort.installed(n)){
                p.displayClientMessage(Component.literal("请先双手空置潜行右击，收回入库口"),true);return;
            }
            t.sealed=true;t.revision++;
            s.getOrCreateTag().putUUID("TransferTree",t.id);s.getOrCreateTag().putInt("Revision",t.revision);
            p.displayClientMessage(Component.literal("已暂停存取 · 用此封印右击原树或未开户的新树"),true);
        }else{
            if(t.team!=MASK[mode]){t.team=MASK[mode];t.revision++;}
            p.displayClientMessage(Component.literal("队伍权限 · "+LABEL[mode]),true);
        }
        ledger.setDirty();
    }
}
