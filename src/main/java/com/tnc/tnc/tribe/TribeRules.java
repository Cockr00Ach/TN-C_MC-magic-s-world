package com.tnc.tnc.tribe;

public final class TribeRules {
    private TribeRules(){}
    public enum Gift {
        RIDERS(1,"人马的崇敬","你的射术与骑术赢得了人马部落的尊敬和崇拜，接下来你的移动速度和远程伤害将分别提高20%，10%","赢得困难骑射后与赤旌大汗交谈"),
        SEA(2,"人鱼的祝福","为感谢你寻回幼鱼，人鱼一族给予你独属于人鱼的祝福，你将获得永久的水下呼吸和水下夜视能力","送回同一部落的三尾幼鱼"),
        FOREST(4,"森林的友善","你的行为引起了森林的好感，你的最大生命提高20%，自然恢复速度提高50%","巡界并完成同一苗圃的三株照料");
        public final int bit;
        public final String name,description,requirement;
        Gift(int bit,String name,String description,String requirement){
            this.bit=bit;this.name=name;this.description=description;this.requirement=requirement;
        }
        public boolean earned(int flags){return (flags&bit)!=0;}
    }
    public static final int HARD_VICTORY=8;
    public static boolean claimable(int flags){return (flags&HARD_VICTORY)!=0&&!Gift.RIDERS.earned(flags);}
    static int patrolPost(int first,int direction,int step,int posts){return Math.floorMod(first+direction*step,posts);}
    static boolean complete(int mask){return (mask&7)==7;}
    // 7+7+6 and 54+53+53 ticks respectively. Three natural heals in the time of two.
    public static int healInterval(int vanilla,int phase){return (vanilla*2+2-phase)/3;}
}
