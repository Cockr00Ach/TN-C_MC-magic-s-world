package com.tnc.tnc.life.routes;
import net.minecraft.world.item.ItemStack;

final class TreeTransfer {
    // Merge before allocating. Drain overflow pages first when the crown shrinks.
    static long move(TreeLedger.Tree tree,TreeLedger ledger,int pages,ItemStack item,long amount,boolean commit,boolean put){
        if(item.isEmpty()||pages<1||pages>64||amount<=0)return 0;
        long left=amount;
        for(int pass=0;pass<(put?2:1);pass++){
            for(int p=put?0:63;put?p<pages:p>=0;p+=put?1:-1){
                var c=tree.pages.get(p);
                if(c==null&&pass==0)continue;
                for(int i=0;i<54;i++){
                    var s=c==null?ItemStack.EMPTY:c.getItem(i);
                    if(pass==1?!s.isEmpty():!ItemStack.isSameItemSameTags(s,item))continue;
                    int space=put?Math.min(64,item.getMaxStackSize())-s.getCount():s.getCount();
                    if(space<=0)continue;
                    int n=(int)Math.min(left,space);
                    if(commit){
                        if(c==null)c=tree.page(p,ledger);
                        if(put)c.setItem(i,item.copyWithCount(s.getCount()+n));
                        else c.removeItem(i,n);
                    }
                    left-=n;
                    if(left==0)return amount;
                }
            }
        }
        return amount-left;
    }
}
