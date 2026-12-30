package com.tnc.tnc.arcana;

import static com.tnc.tnc.arcana.BloomMap.*;

/** Shared by the field journal, item tips and server. No client state is trusted. */
public final class BloomLink {
    private BloomLink(){}
    public static final String[] MAIN={"藤鞭","花颚","瓜锤","荚炮","花剪"};
    public static final String[] OFF={"墨雾","镜莲","星弩","眠铃","舞藤"};
    public static final String[] DELIVERY={
        "藤鞭缚住首敌和附近一敌 1 秒",
        "花颚按实际伤害恢复自身，至多 3 血",
        "瓜锤余震半径扩大 1 格，额外震伤 2",
        "荚炮从落点向最近旁敌弹射 4 伤",
        "花剪命中加 2 伤，背击改为加 6 伤"
    };
    public static final String[] EFFECT={
        "原地留毒，每秒 3 伤，共 3 次",
        "自身与附近一名受伤队友各得 4 盾",
        "钉住目标位置，0.6 秒后落星造成 6 伤",
        "落点周围定身 1.5 秒，首领仅缓速",
        "拉拢周围敌人，再次收紧并造成 3 伤"
    };
    public static final String[] NAMES={
        "棘雾牢笼","镜棘回环","缚星索","长眠之结","千藤合围",
        "腐蜜之吻","琥珀花房","噬星颚","夜合香","捕食花心",
        "瘴雨重砧","琉璃震壳","陨星二重奏","冻土之鼓","塌陷果核",
        "飞散毒荚","流光镜种","双星齐落","寂静花火","旋涡孢子",
        "蚀影剪","返照刃","星轨切口","眠月斩","收割之舞"
    };
    public static int row(int k){
        if(k<0||k>=carrier.length||foodSlot(k)!=2)return -1;
        return switch(k){case 41->3;case 43->2;default->carrier[k]-10;};
    }
    public static int column(int k){
        if(k<0||k>=carrier.length||foodSlot(k)!=3)return -1;
        return carrier[k]-15;
    }
    public static int index(int a,int b){
        int r=row(a),c=column(b);
        return r<0||c<0?-1:r*5+c;
    }
    static boolean matched(String active,String dormant){
        return !dormant.isBlank()&&active.equals(dormant);
    }
    static int rebate(int known,boolean linked){
        return (linked?6:0)+(Integer.bitCount(known)>=10?2:0);
    }
    static int ready(int mainXp,int offXp){return Math.min(level(mainXp),level(offXp));}
    static final class Window {
        int index=-1,end;
        boolean linked;
        java.util.UUID left,right;
        void arm(int combo,int tick,boolean match,java.util.UUID a,java.util.UUID b){
            index=combo;end=tick+(match?120:80);linked=match;left=a;right=b;
        }
        boolean live(int tick,int combo,java.util.UUID a,java.util.UUID b){
            if(index<0)return false;
            if(tick>=end||combo!=index||!left.equals(a)||!right.equals(b)){index=-1;return false;}
            return true;
        }
        int take(){int i=index;index=-1;return i;}
    }
}
