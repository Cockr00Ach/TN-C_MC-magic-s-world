package com.tnc.tnc.dark;

final class SoulRules {
    static final int LOCK_TICKS=30*20;
    static boolean recovered(long now,long until,int energy,int tier) {
        return now>=until && energy>=required(tier);
    }
    private static final int[] CAP={1000,1000,5000,15000,50000,100000};
    private static final int[] VALUE={0,5,20,50,250,1000};
    private static final int[] REQUIRED={0,25,60,150,500,1000};
    static int capacity(int tier){return CAP[tier];}
    static int value(int rank){return VALUE[rank];}
    static int cost(int rank){return 5*value(rank);}
    static int required(int tier){return REQUIRED[Math.max(1,tier)];}
    static int budget(int balance,int slots,int cheapest){return balance-(slots-1)*cheapest;}
    record Candidate(String id,int rank,boolean fighter,double attack) {
        double damage(){return Double.isFinite(attack) && attack>0 ? attack : 2;}
    }
    // Reserve the minimum for every remaining slot. The lead summon is the strongest
    // affordable fighter, then vary the group within its top damage band.
    static Candidate select(java.util.List<Candidate> choices,int budget,boolean lead,
                            java.util.function.IntUnaryOperator roll){
        boolean fighters=false;
        double peak=0;
        for(var c:choices){
            if(cost(c.rank)>budget)continue;
            if(!fighters && c.fighter){fighters=true;peak=0;}
            if(c.fighter==fighters)peak=Math.max(peak,c.damage());
        }
        double minimum=peak*(lead?1:.85);
        int sum=0;
        Candidate selected=null;
        for(var c:choices){
            if(cost(c.rank)>budget || c.fighter!=fighters || c.damage()<minimum)continue;
            int w=weight(c.rank);
            sum+=w;
            if(roll.applyAsInt(sum)<w)selected=c;
        }
        return java.util.Objects.requireNonNull(selected,"Insufficient soul budget");
    }
    static boolean wiped(int total,int killed) {
        return total>0 && killed==total;
    }
    static int count(int tier) {
        return switch(tier) {
            case 1 -> 5;
            case 2,3 -> 3;
            case 4,5 -> 2;
            default -> throw new IllegalArgumentException("Invalid soul tier "+tier);
        };
    }
    static int rank(double hp,boolean boss,boolean elemental) {
        return elemental?5:boss||hp>=100?4:hp>=40?3:hp>20?2:1;
    }
    static float threshold(float maxHp,int mana) {
        return .05f*maxHp+.01f*Math.max(mana,0);
    }
    static float health(float max,int count,int killed) {
        return Math.min(max,Math.max(2f,max*(count-killed)/Math.max(1,count)));
    }
    static int weight(int rank) {return 1<<(2*(rank-1));}
}
