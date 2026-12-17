package com.tnc.tnc.skyweather;

import java.util.Locale;

/** Eight ordinary Minecraft days per phase. No crop or item hooks. */
public enum SkyPhase {
    EARLY_SPRING("初春",0x98be78,0xaed794,0xc7e7ec),
    MID_SPRING("仲春",0x86cf58,0x79c65d,0xb2e4ff),
    LATE_SPRING("暮春",0x74ba48,0x61ae50,0x98dbea),
    EARLY_SUMMER("初夏",0x64b440,0x429844,0x8cdbfc),
    MID_SUMMER("盛夏",0x4c9b37,0x26733c,0x81cafd),
    LATE_SUMMER("夏末",0x92aa3b,0x829331,0xffe9b0),
    EARLY_AUTUMN("初秋",0xb0aa48,0xd3a32e,0xffdfac),
    MID_AUTUMN("仲秋",0xc49846,0xeb722c,0xffc388),
    LATE_AUTUMN("深秋",0xab824d,0xb84427,0xe2b599),
    EARLY_WINTER("初冬",0x9ca993,0xa0a9a4,0xc0d2e2),
    MID_WINTER("隆冬",0xb4cede,0xc4dbec,0xd6e8fa),
    LATE_WINTER("冬末",0xa2b9af,0x91b3ac,0xb1d6ed);

    public static final int DAYS=8;
    static final SkyPhase[] ALL=values();
    public final String label;
    public final int grass, leaves, mist;
    SkyPhase(String name,int grass,int leaves,int mist) {
        label=name; this.grass=grass; this.leaves=leaves; this.mist=mist;
    }
    public String id(){return name().toLowerCase(Locale.ROOT);}
    public boolean winter(){return ordinal()>=EARLY_WINTER.ordinal();}
    public static SkyPhase at(long day){return ALL[Math.floorMod(Math.floorDiv(day,DAYS),ALL.length)];}
    public static int tint(int rgb,int pigment){
        return blend(rgb>>16,pigment>>16)<<16 | blend(rgb>>8,pigment>>8)<<8 | blend(rgb,pigment);
    }
    private static int blend(int a,int b){return ((a&255)+3*(b&255))/4;}
}
