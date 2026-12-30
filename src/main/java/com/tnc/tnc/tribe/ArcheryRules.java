package com.tnc.tnc.tribe;

/** Pure server-side rules. Target centres are six blocks apart, from north to south. */
final class ArcheryRules {
    enum Turn { PLAYER, AIM, FLIGHT, SCORE }
    static final int SHOTS = 5, GOAL = 5, READY = 60, LIMIT = 90 * 20;
    static int targetZ(int shot) { return -12 + 6 * shot; }

    static int distance(int shot){ return 8+3*shot; }

    // Local face offsets relative to the bullseye. Four clipped corners are open.
    enum Part {
        HEART("标靶"), WHITE("白色羊毛"), GOLD("黄色陶瓦"), RED("红色羊毛"), POST("云杉原木"), HAY("干草捆");
        final String label;
        Part(String label){this.label=label;}
    }
    static Part part(int dz,int dy){
        if(Math.abs(dz)>2||dy>2||dy< -3)return null;
        if(dy==-3)return dz==0?Part.POST:Part.HAY;
        return switch(Math.abs(dz)+Math.abs(dy)){
            case 0 -> Part.HEART;
            case 1 -> Part.WHITE;
            case 2 -> Part.GOLD;
            case 3 -> Part.RED;
            default -> null;
        };
    }
    enum Difficulty {
        EASY("简单",.58,1.0,.42,58,16,false),
        HARD("困难",1,1.35,.91,35,10,true);
        final String label;
        final double speed,bolt,lead;
        final int reload,warning;
        final boolean dodges;
        Difficulty(String label,double speed,double bolt,double lead,int reload,int warning,boolean dodges){
            this.label=label;this.speed=speed;this.bolt=bolt;this.lead=lead;
            this.reload=reload;this.warning=warning;this.dodges=dodges;
        }
    }

    static int rings(int shot, double y, double z) {
        double radius = Math.hypot(y - 4.5, z - (targetZ(shot) + .5));
        return Math.max(0, 10 - (int)(radius * 4));
    }

    static boolean inField(double x, double z, double halfWidth) {
        return Math.abs(x) <= halfWidth && Math.abs(z) <= halfWidth;
    }

    static int result(int score, int rival, boolean mounted, boolean inside, int ticks) {
        if (!mounted || !inside || rival >= GOAL) return -1;
        if (score >= GOAL) return 1;
        return ticks >= READY + LIMIT ? -1 : 0;
    }

    static final class Round {
        int shots, points, rival;
        int record(int rings, int opponent) {
            if (shots >= SHOTS) throw new IllegalStateException("Round complete");
            points += rings;
            rival += opponent;
            return ++shots < SHOTS ? 0 : points > rival ? 1 : -1;
        }
    }
}
