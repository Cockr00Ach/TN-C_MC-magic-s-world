package com.tnc.tnc.magic.fire;
public final class FireGround {
    private FireGround(){}
    public static int radius(int rank){return rank==4?11:8;}
    public static int duration(int rank){return rank==4?200:160;}
}
