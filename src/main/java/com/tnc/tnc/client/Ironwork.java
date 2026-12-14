package com.tnc.tnc.client;

import net.minecraft.client.gui.GuiGraphics;

/** Pixel trim drawn behind vanilla items, in menu coordinates. */
public final class Ironwork {
    public static final net.minecraft.resources.ResourceLocation BAG =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","textures/gui/wayfarer.png");
    private Ironwork() {}
    private static final int BLACK=0xFF100F15, IRON=0xFF272632, STEEL=0xFF595360,
            COPPER=0xFF93572E, GOLD=0xFFDEAA60, LIGHT=0xFFFFDA91;

    private static final int[] LEATHER={
        0xFF291516,0xFF46201A,0xFF64321F,0xFF87462C,0xFFAC6440,
        0xFFCB9159,0xFF734322,0xFFD49F55,0xFFFFDB8C,0xFF37211D
    };

    private static void strip(GuiGraphics g,int x,int y,String[] rows,boolean mirror) {
        for(int r=0;r<rows.length;r++) {
            String line=rows[r];
            for(int a=0,b;a<line.length();a=b) {
                char c=line.charAt(a);
                b=a+1;
                while(b<line.length() && line.charAt(b)==c)b++;
                if(c=='.')continue;
                int u=mirror?line.length()-b:a;
                g.fill(x+u,y+r,x+u+b-a,y+r+1,LEATHER[c-'0']);
            }
        }
    }

    private static final String[] FLAP={
        "..000000000000000000..",
        ".04555545444454545540.",
        "0433333333333333333340",
        "0386233333333333336780",
        "0376223323323332320670",
        "0322233333333333332220",
        "0322222222222222222220",
        "0211111111111111111120",
        "0455455445544554455440",
        "0322222222222222222230",
        "0100000000000000000010"
    };
    private static final String[] HEM={
        "0311111111111111111130",
        "0445554455445544554440",
        "0323323320670233232230",
        ".01222220687602222210.",
        "..000000026620000000..",
        ".........0000........."
    };
    private static final String[] CLASP={
        "..00000000",
        ".087777766",
        "0876660000",
        "07600.....",
        "0760......",
        "0760......",
        "0860......",
        "060......."
    };

    private static void pouch(GuiGraphics g,int x,int y) {
        // The untouched 16x16 inset coincides with GearSlot's live hitbox.
        g.fill(x,y+3,x+22,y+31,0xFF321918);
        g.fill(x+1,y+4,x+21,y+30,0xFF915332);
        g.fill(x+2,y+10,x+20,y+28,0xFF241416);
        g.fill(x+3,y+11,x+19,y+27,0xFF4D3029);
        g.fill(x+3,y+11,x+19,y+13,0xFF36201F);
        g.fill(x+3,y+13,x+4,y+27,0xFF432822);
        g.fill(x+3,y+26,x+19,y+27,0xFF674335);
        for(int r=12;r<27;r+=4) {
            g.fill(x+1,y+r,x+2,y+r+2,0xFFD49A63);
            g.fill(x+20,y+r,x+21,y+r+2,0xFFBF8051);
        }
        strip(g,x,y,FLAP,false);
        strip(g,x,y+28,HEM,false);
    }

    public static void inventory(GuiGraphics g,int x,int y) {
        // Overlay the stitched pockets and clasps on the travel bag.
        // Anchor both equipment pockets to the original inventory coordinates.
        g.fill(x+6,y+6,x+26,y+79,0xFF5C301F);
        pouch(g,x+5,y+6);
        pouch(g,x+5,y+42);
        for(int row:new int[]{81,139}) {
            strip(g,x+3,y+row,CLASP,false);
            strip(g,x+163,y+row,CLASP,true);
            for(int col=0;col<9;col++) {
                int left=x+8+18*col;
                g.fill(left+6,y+row,left+10,y+row+1,0xFFA46C40);
                g.fill(left+7,y+row,left+9,y+row+1,0xFFE3AE6A);
            }
        }
        for(int side:new int[]{4,170}) {
            for(int dy=91;dy<136;dy+=5)
                g.fill(x+side,y+dy,x+side+1,y+dy+3,0xFFBD8552);
            g.fill(x+side,y+151,x+side+1,y+158,0xFFAC7840);
        }
    }

    /** A clipped, stepped metal channel. Adjacent segments never share a fill pixel. */
    public static void meter(GuiGraphics g,int x,int y,int w,int h,int cells,float ratio,int bright,int mid,int dark) {
        int length=w-6;
        int lit=Math.round(Math.min(1,Math.max(0,ratio))*length);
        g.fill(x+1,y,x+w-1,y+h,BLACK);
        g.fill(x,y+2,x+w,y+h-2,BLACK);
        g.fill(x+2,y+1,x+w-2,y+2,STEEL);
        for(int i=0;i<cells;i++){
            int a=i*length/cells,b=(i+1)*length/cells-1;
            int left=x+3+a,right=x+3+b,end=x+3+Math.min(b,lit);
            g.fill(left,y+2,right,y+h-1,IRON);
            if(end<=left)continue;
            g.fill(left,y+2,end,y+h-1,mid);
            g.fill(left,y+2,end,y+3,bright);
            g.fill(left,y+h-2,end,y+h-1,dark);
            if(end-left>6)g.fill(left,y+3,left+2,y+4,bright);
        }
        for(int edge:new int[]{x+1,x+w-2}) {
            g.fill(edge,y+1,edge+1,y+h-1,COPPER);
            g.fill(edge,y+2,edge+1,y+3,GOLD);
        }
    }
}
