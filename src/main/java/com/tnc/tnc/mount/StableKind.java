package com.tnc.tnc.mount;

import java.util.EnumSet;
import java.util.Set;

/** Persist stable species IDs, never UI positions or enum ordinals. */
public enum StableKind {
    WOLF("snow_wolf", Habitat.EARTH, 4),
    GOAT("mountain_goat", Habitat.EARTH, 6),
    UNICORN("rainbow_unicorn", Habitat.EARTH, 12),
    HUMMINGBIRD("jade_hummingbird", Habitat.SKY, 4),
    PTEROSAUR("wind_pterosaur", Habitat.SKY, 8),
    GRIFFIN("golden_griffin", Habitat.SKY, 12),
    DOLPHIN("surf_dolphin", Habitat.OCEAN, 4),
    CRAB("reef_crab", Habitat.OCEAN, 8),
    WHALE("tidesong_whale", Habitat.OCEAN, 12);

    public enum Habitat {
        EARTH("earth_badge","大地"), SKY("sky_badge","天空"), OCEAN("ocean_badge","海洋");
        public final String item, label;
        Habitat(String item,String label){this.item=item;this.label=label;}
    }
    public final String id;
    public final Habitat habitat;
    public final int price;
    StableKind(String id, Habitat habitat, int price){this.id=id;this.habitat=habitat;this.price=price;}
    public boolean needsWater(){return this==DOLPHIN || this==WHALE;}
    public static StableKind byId(String id){
        for(var k:values()) if(k.id.equals(id))return k;
        return null;
    }

    static final int DROP_PERCENT=15;
    static boolean drops(int roll){return roll>=0 && roll<DROP_PERCENT;}
    static Habitat habitat(boolean aquatic,boolean airborne){
        return aquatic?Habitat.OCEAN:airborne?Habitat.SKY:Habitat.EARTH;
    }

    static final class Collection {
        final Set<StableKind> owned=EnumSet.noneOf(StableKind.class);
        StableKind selected;
        boolean greeted;
        boolean greet(){
            if(greeted)return false;
            greeted=true;
            owned.add(WOLF);
            if(selected==null)selected=WOLF;
            return true;
        }
        boolean select(StableKind kind){
            if(kind==null || !owned.contains(kind))return false;
            selected=kind;
            return true;
        }
        boolean canBuy(StableKind kind,int count){
            return greeted && kind!=null && !owned.contains(kind) && count>=kind.price;
        }
    }
}
