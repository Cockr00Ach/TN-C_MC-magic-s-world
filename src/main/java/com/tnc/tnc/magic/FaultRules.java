package com.tnc.tnc.magic;
public final class FaultRules {
    public static double offset(int i){return Math.sin(i*.97)*.68+Math.sin(77+i*9.72)*.72;}
    public static double descent(double tick){double u=Math.min(1,Math.max(0,tick/104.));return u*(.28+.72*u);}
    public static double rise(double tick){double u=Math.min(1,Math.max(0,tick/64.));return u*u*(3-2*u);}
    public static final int COLLAPSE=136;
}