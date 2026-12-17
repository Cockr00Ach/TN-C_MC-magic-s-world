package com.tnc.menu;

record Layout(int x, int y, float scale) {
    static Layout fit(int width,int height) {
        float s = Math.min(width/1280f,height/720f);
        return new Layout(Math.round((width-1280*s)/2), Math.round((height-720*s)/2),s);
    }
    int left() { return x+Math.round(485*scale); }
    int right() { return x+Math.round(795*scale); }
    int top(int row) { return y+Math.round((348+48*row)*scale); }
    int bottom(int row) { return y+Math.round((388+48*row)*scale); }
}
