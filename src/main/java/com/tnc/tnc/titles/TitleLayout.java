package com.tnc.tnc.titles;

/** Coordinates in scaled GUI pixels. Leave enough space for the editor even at 320 x 240. */
record TitleLayout(int x,int y,int w,int h,int top,int bottom,int rail,int column,int row,int hero,int step) {
    static TitleLayout fit(int width,int height) {
        int w=Math.min(width-12,526), h=Math.min(height-10,326);
        int x=(width-w)/2, y=(height-h)/2;
        int top=y+(w<375?28:34), bottom=y+h-6, body=bottom-top;
        int hero=body*29/100;
        return new TitleLayout(x,y,w,h,top,bottom,Math.max(34,w/10),Math.max(78,w*23/100),
                body<220?17:21,hero,(body-hero-30)/5);
    }
    int left(){return x+rail+column+6;}
    int right(){return x+w-6;}
    int paper(){return top+hero;}
    int rows(){return (bottom-top)/row;}
    int control(int i){return paper()+4+step*i+(step-15)/2;}
    int footer(){return bottom-24;}
}
