package com.tnc.tnc.titles;

/** Appearance data only. Neither a text component nor a font resource may come from the wire. */
record TitleStyle(int rgb, int percent, int flags, int frame) {
    static final int BRUSH=1, BOLD=2, ITALIC=4, SHADOW=8, PLATE=16;
    static final int MIN=75, MAX=150, STEP=5;
    private static final int ALL=BRUSH|BOLD|ITALIC|SHADOW|PLATE;

    TitleStyle {
        if ((rgb & ~0xffffff)!=0 || percent<MIN || percent>MAX || percent%STEP!=0
                || (flags & ~ALL)!=0 || frame<0 || frame>3) throw new IllegalArgumentException("title style");
    }

    boolean has(int flag) { return (flags & flag)!=0; }
    TitleStyle toggle(int flag) { return new TitleStyle(rgb,percent,flags^flag,frame); }
    TitleStyle color(int color) { return new TitleStyle(color,percent,flags,frame); }
    TitleStyle resize(int delta) { return new TitleStyle(rgb,Math.max(MIN,Math.min(MAX,percent+delta)),flags,frame); }
    TitleStyle nextFrame() { return new TitleStyle(rgb,percent,flags,(frame+1)%4); }
    String left() { return switch(frame){case 1 -> "「"; case 2 -> "〈"; case 3 -> "· "; default -> "";}; }
    String right() { return switch(frame){case 1 -> "」"; case 2 -> "〉"; case 3 -> " ·"; default -> "";}; }

    // 24 bits of RGB, 4 size bits, 5 switches and 2 bits for the frame. Zero is a valid style.
    long packed() { return rgb | (long)((percent-MIN)/STEP)<<24 | (long)flags<<28 | (long)frame<<33; }

    static TitleStyle unpack(long bits) {
        if ((bits >>> 35)!=0) return null;
        return new TitleStyle((int)bits & 0xffffff, MIN+STEP*((int)(bits>>>24)&15),
                (int)(bits>>>28)&ALL, (int)(bits>>>33));
    }

    static TitleStyle resolve(Title t, long bits) {
        TitleStyle decoded=unpack(bits);
        return decoded==null ? preset(t) : decoded;
    }

    static TitleStyle preset(Title title) {
        return switch (title) {
            case CROWN ->  new TitleStyle(0xffd461,135,BRUSH|BOLD|SHADOW|PLATE,1);
            case FORMER -> new TitleStyle(0xd6b58e,110,BRUSH|SHADOW,3);
            case LUCK ->   new TitleStyle(0xffb66f,120,BRUSH|BOLD|SHADOW,1);
            case JINX ->   new TitleStyle(0xc9a2e8,95,ITALIC|PLATE,3);
            case LAST, FALL -> new TitleStyle(0xefb99d,105,ITALIC|SHADOW,2);
            case ARMS, BRAVE -> new TitleStyle(0xff956a,120,BRUSH|BOLD|SHADOW,2);
            case COMBO, THROW -> new TitleStyle(0xffb577,110,BOLD|ITALIC|SHADOW,0);
            case ARCHER, BLOCK, QUAKE -> new TitleStyle(0xffca8f,105,BOLD|SHADOW|PLATE,2);
            case MASTERY -> new TitleStyle(0xc8afff,125,BRUSH|SHADOW,1);
            case TIDE -> new TitleStyle(0x8adfff,115,BRUSH|ITALIC|SHADOW,3);
            case STEALTH -> new TitleStyle(0xb1c7e5,90,ITALIC|PLATE,0);
            case HORSE, BREED, WOOD -> new TitleStyle(0xa4e7ae,110,BRUSH|SHADOW,3);
            case BONES -> new TitleStyle(0xe9dac2,105,BOLD|PLATE,2);
            case WANDER, RIDER -> new TitleStyle(0xffdc98,120,BRUSH|ITALIC|SHADOW,0);
            case SPRING, GROVE -> new TitleStyle(0xb9ee86,115,BRUSH|SHADOW,0);
            case THUNDER -> new TitleStyle(0xbdbbff,115,BOLD|ITALIC|SHADOW,2);
            case AUTUMN -> new TitleStyle(0xffae59,110,BRUSH|SHADOW,1);
            case SNOW, FEATHER -> new TitleStyle(0xdaefff,110,BRUSH|PLATE,3);
            case FISH, DIVER, GUIDE -> new TitleStyle(0x79e5e4,105,BRUSH|SHADOW,2);
            case ORE, TOOLS, REDSTONE, REPAIR -> new TitleStyle(0xf6cb96,100,BOLD|SHADOW,0);
            case CHEF, HARVEST, TRADE -> new TitleStyle(0xffdb7d,105,SHADOW|PLATE,1);
            case SMELT, TORCH, HOME -> new TitleStyle(0xffa16e,110,BRUSH|SHADOW,3);
            case FOOD, RESCUE, BOAT -> new TitleStyle(0x80e6d5,100,SHADOW|PLATE,1);
        };
    }
}
